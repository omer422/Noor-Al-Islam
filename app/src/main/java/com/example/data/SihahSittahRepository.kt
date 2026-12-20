package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject
import retrofit2.Retrofit
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class SihahSittahBookSpec(
    val bookId: Int,
    val slug: String,
    val displayTitle: String,
    val referencePrefix: String
)

object SihahSittahRepository {

    private val bookSpecs: Map<Int, SihahSittahBookSpec> = mapOf(
        1 to SihahSittahBookSpec(1, "bukhari", "Sahih al-Bukhari", "Bukhari"),
        2 to SihahSittahBookSpec(2, "muslim", "Sahih Muslim", "Muslim"),
        3 to SihahSittahBookSpec(3, "abudawud", "Sunan Abu Dawud", "Abu Dawud"),
        4 to SihahSittahBookSpec(4, "tirmidhi", "Jami at-Tirmidhi", "Tirmidhi"),
        5 to SihahSittahBookSpec(5, "nasai", "Sunan al-Nasa'i", "Nasa'i"),
        6 to SihahSittahBookSpec(6, "ibnmajah", "Sunan ibn Majah", "Ibn Majah"),
        11 to SihahSittahBookSpec(11, "malik", "Al-Muwatta", "Muwatta")
    )

    fun isSupportedBook(bookId: Int): Boolean = bookSpecs.containsKey(bookId)

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val apiService: SihahSittahApiService by lazy {
        Retrofit.Builder()
            .baseUrl(SihahSittahApiService.BASE_URL)
            .client(okHttpClient)
            .build()
            .create(SihahSittahApiService::class.java)
    }

    private val chapterCache = ConcurrentHashMap<String, List<HadithItem>>()
    private val syncedBookCache = ConcurrentHashMap<Int, HadithBookMeta>()

    @Volatile
    private var cachedInfoJson: JSONObject? = null

    private suspend fun getInfoJsonOrNull(): JSONObject? {
        cachedInfoJson?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val raw = runCatching { apiService.getInfoMin().string() }
                    .recoverCatching { apiService.getInfoFull().string() }
                    .getOrNull() ?: return@runCatching null
                val parsed = JSONObject(raw)
                cachedInfoJson = parsed
                parsed
            }.getOrNull()
        }
    }

    /**
     * Syncs the exact chapter/section list for any Sihah Sittah book (IDs 1..6) from info.json
     * while preserving local Arabic titles and static fallback chapters if offline.
     */
    suspend fun getSyncedBookMetadata(fallbackBook: HadithBookMeta): HadithBookMeta {
        val spec = bookSpecs[fallbackBook.id] ?: return fallbackBook
        syncedBookCache[fallbackBook.id]?.let { return it }

        val infoJson = getInfoJsonOrNull() ?: return fallbackBook
        val rootBook = infoJson.optJSONObject(spec.slug) ?: return fallbackBook
        val metaObj = rootBook.optJSONObject("metadata") ?: rootBook
        val sectionsObj = metaObj.optJSONObject("sections") ?: metaObj.optJSONObject("section")
            ?: return fallbackBook
        val detailsObj = metaObj.optJSONObject("section_details") ?: metaObj.optJSONObject("section_detail")

        val existingByNum = fallbackBook.chapters.associateBy { it.chapterNumber }
        val parsedSections = mutableListOf<HadithChapterMeta>()

        val keys = sectionsObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val secNum = key.trim().toIntOrNull() ?: continue
            val rawTitle = sectionsObj.optString(key, "").trim()
            val detail = detailsObj?.optJSONObject(key)

            val first = detail?.optDouble("hadithnumber_first", Double.NaN)
                ?.takeIf { !it.isNaN() }
                ?: detail?.optDouble("hadith_start_number", Double.NaN)
            val last = detail?.optDouble("hadithnumber_last", Double.NaN)
                ?.takeIf { !it.isNaN() }
                ?: detail?.optDouble("hadith_end_number", Double.NaN)
            val explicitTotal = detail?.optInt("total_hadith", 0) ?: 0

            val hasValidRange = first != null && !first.isNaN() &&
                last != null && !last.isNaN() &&
                last >= first && last > 0.0

            val rangeCount = if (hasValidRange) {
                (last!!.toInt() - first!!.toInt().coerceAtLeast(1) + 1)
            } else {
                0
            }

            val existing = existingByNum[secNum]
            val finalCount = when {
                explicitTotal > 0 -> explicitTotal
                rangeCount > 0 -> rangeCount
                else -> existing?.hadithCount ?: 0
            }

            if (rawTitle.isBlank() && finalCount <= 0) continue
            if (secNum == 0 && rawTitle.isBlank()) continue

            val rangeLabel = if (hasValidRange) {
                val startInt = first!!.toInt().coerceAtLeast(1)
                val endInt = last!!.toInt().coerceAtLeast(startInt)
                if (startInt == endInt) "$startInt" else "$startInt–$endInt"
            } else {
                existing?.hadithRange.orEmpty()
            }

            val titleEn = when {
                rawTitle.isNotBlank() && !rawTitle.startsWith("$secNum.") -> "$secNum. $rawTitle"
                rawTitle.isNotBlank() -> rawTitle
                else -> existing?.titleEn ?: "$secNum. Chapter $secNum"
            }

            val titleAr = existing?.titleAr?.takeIf { it.isNotBlank() }
                ?: if (secNum == 0) "المقدمة" else "كتاب $secNum"

            parsedSections.add(
                HadithChapterMeta(
                    id = fallbackBook.id * 1000 + secNum,
                    chapterNumber = secNum,
                    titleEn = titleEn,
                    titleAr = titleAr,
                    hadithCount = finalCount.coerceAtLeast(existing?.hadithCount ?: 0),
                    hadithRange = rangeLabel,
                    hadiths = emptyList()
                )
            )
        }

        if (parsedSections.isEmpty()) return fallbackBook

        val sorted = parsedSections.sortedBy { it.chapterNumber }
        val totalHadiths = sorted.sumOf { it.hadithCount }
        val synced = fallbackBook.copy(
            chapterCount = sorted.size,
            hadithCount = if (totalHadiths > 0) totalHadiths else fallbackBook.hadithCount,
            chapters = sorted
        )
        syncedBookCache[fallbackBook.id] = synced
        return synced
    }

    private suspend fun fetchEditionSectionSafe(
        edition: String,
        chapterNumber: Int
    ): List<HadithEntryRaw> {
        val rawBody = runCatching {
            apiService.getSectionMin(edition, chapterNumber).string()
        }.recoverCatching {
            apiService.getSectionFull(edition, chapterNumber).string()
        }.getOrNull() ?: return emptyList()

        return runCatching {
            val root = JSONObject(rawBody)
            val arr = root.optJSONArray("hadiths") ?: return@runCatching emptyList()
            val list = ArrayList<HadithEntryRaw>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("text", "").trim()
                if (text.isBlank()) continue
                val numObj = obj.opt("hadithnumber")
                val numStr = if (numObj == null || numObj == JSONObject.NULL) {
                    null
                } else {
                    numObj.toString().trim().takeIf { it.isNotEmpty() }
                }
                val gradesArr = obj.optJSONArray("grades")
                val gradesList = if (gradesArr != null && gradesArr.length() > 0) {
                    val parsedGrades = ArrayList<ScholarGradeEntry>(gradesArr.length())
                    for (gIdx in 0 until gradesArr.length()) {
                        val gObj = gradesArr.optJSONObject(gIdx) ?: continue
                        val scholar = gObj.optString("name", "").trim()
                        val gradeVal = gObj.optString("grade", "").trim()
                        if (gradeVal.isNotEmpty()) {
                            parsedGrades.add(ScholarGradeEntry(scholar = scholar, gradeText = gradeVal))
                        }
                    }
                    parsedGrades
                } else {
                    emptyList()
                }
                list.add(HadithEntryRaw(hadithnumber = numStr, text = text, grades = gradesList))
            }
            list
        }.getOrDefault(emptyList())
    }

    suspend fun getChapterHadiths(
        bookId: Int,
        chapterNumber: Int,
        chapterTitleEn: String
    ): Result<List<HadithItem>> {
        val spec = bookSpecs[bookId]
            ?: return Result.failure(IllegalArgumentException("Unsupported book ID: $bookId"))

        val cacheKey = "${spec.slug}_$chapterNumber"
        chapterCache[cacheKey]?.let { cached ->
            return Result.success(cached)
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                coroutineScope {
                    val araDeferred = async {
                        fetchEditionSectionSafe("ara-${spec.slug}", chapterNumber)
                    }
                    val engDeferred = async {
                        fetchEditionSectionSafe("eng-${spec.slug}", chapterNumber)
                    }
                    val urdDeferred = async {
                        fetchEditionSectionSafe("urd-${spec.slug}", chapterNumber)
                    }

                    val araList = araDeferred.await()
                    val engList = engDeferred.await()
                    val urdList = urdDeferred.await()

                    val primaryList = when {
                        araList.isNotEmpty() -> araList
                        engList.isNotEmpty() -> engList
                        else -> urdList
                    }

                    if (primaryList.isEmpty()) {
                        error("Unable to fetch narrations for ${spec.displayTitle} chapter $chapterNumber. Please check your connection.")
                    }

                    val araGrouped = araList.groupBy { normalizeHadithKey(it.hadithnumber) }
                    val engGrouped = engList.groupBy { normalizeHadithKey(it.hadithnumber) }
                    val urdGrouped = urdList.groupBy { normalizeHadithKey(it.hadithnumber) }

                    val seenOccurrences = HashMap<String, Int>()

                    val items = primaryList.mapIndexed { index, primaryEntry ->
                        val numKey = normalizeHadithKey(primaryEntry.hadithnumber)
                        val occurrence = if (numKey != null) {
                            val current = seenOccurrences[numKey] ?: 0
                            seenOccurrences[numKey] = current + 1
                            current
                        } else {
                            0
                        }

                        val arabicEntry = resolveEntry(
                            numKey = numKey,
                            occurrence = occurrence,
                            index = index,
                            grouped = araGrouped,
                            list = araList,
                            primarySize = primaryList.size
                        )
                        val englishEntry = resolveEntry(
                            numKey = numKey,
                            occurrence = occurrence,
                            index = index,
                            grouped = engGrouped,
                            list = engList,
                            primarySize = primaryList.size
                        )
                        val urduEntry = resolveEntry(
                            numKey = numKey,
                            occurrence = occurrence,
                            index = index,
                            grouped = urdGrouped,
                            list = urdList,
                            primarySize = primaryList.size
                        )

                        val engText = englishEntry?.text.orEmpty()
                        val displayNum = numKey ?: (index + 1).toString()
                        val combinedGrades = when {
                            arabicEntry?.grades?.isNotEmpty() == true -> arabicEntry.grades
                            englishEntry?.grades?.isNotEmpty() == true -> englishEntry.grades
                            urduEntry?.grades?.isNotEmpty() == true -> urduEntry.grades
                            else -> emptyList()
                        }
                        val resolvedGrade = HadithGradeResolver.resolveSunniGrades(bookId, combinedGrades)

                        HadithItem(
                            id = (bookId * 100 + chapterNumber) * 100_000 + index + 1,
                            collection = spec.displayTitle,
                            reference = "${spec.referencePrefix} #$displayNum",
                            narrator = extractNarrator(engText, spec.displayTitle),
                            arabic = ArabicTextSanitizer.sanitizeArabic(arabicEntry?.text.orEmpty()),
                            text = engText,
                            textUrdu = ArabicTextSanitizer.sanitizeUrdu(urduEntry?.text.orEmpty()),
                            topic = chapterTitleEn,
                            grade = resolvedGrade?.grade,
                            gradeAttribution = resolvedGrade?.attribution.orEmpty()
                        )
                    }.filter { it.arabic.isNotBlank() || it.text.isNotBlank() || it.textUrdu.isNotBlank() }

                    if (items.isEmpty()) {
                        error("No narrations found for ${spec.displayTitle} chapter $chapterNumber")
                    }

                    chapterCache[cacheKey] = items
                    items
                }
            }
        }
    }

    private fun resolveEntry(
        numKey: String?,
        occurrence: Int,
        index: Int,
        grouped: Map<String?, List<HadithEntryRaw>>,
        list: List<HadithEntryRaw>,
        primarySize: Int
    ): HadithEntryRaw? {
        if (numKey != null) {
            val matches = grouped[numKey]
            if (!matches.isNullOrEmpty()) {
                return matches.getOrNull(occurrence) ?: matches.first()
            }
        }
        return if (numKey == null || list.size == primarySize) {
            list.getOrNull(index)
        } else {
            null
        }
    }

    private fun normalizeHadithKey(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val asDouble = trimmed.toDoubleOrNull()
        return if (asDouble != null && asDouble % 1.0 == 0.0 && !trimmed.contains('.')) {
            trimmed
        } else if (asDouble != null && asDouble % 1.0 == 0.0) {
            asDouble.toInt().toString()
        } else {
            trimmed
        }
    }

    private fun extractNarrator(englishText: String, fallbackCollection: String): String {
        val colonIdx = englishText.indexOf(':')
        if (colonIdx in 5..75) {
            val prefix = englishText.substring(0, colonIdx).trim()
            if (prefix.startsWith("Narrated", ignoreCase = true)) {
                return prefix.removePrefix("Narrated").trim()
            }
            if (prefix.startsWith("It was narrated from", ignoreCase = true) ||
                prefix.startsWith("It is narrated on the authority of", ignoreCase = true)
            ) {
                return prefix
            }
        }
        return fallbackCollection
    }
}
