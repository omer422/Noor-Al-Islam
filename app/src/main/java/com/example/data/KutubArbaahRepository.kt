package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object KutubArbaahRepository {

    private data class ThaqalaynHadithRaw(
        val id: Int,
        val book: String,
        val category: String,
        val categoryId: String,
        val chapter: String,
        val arabicText: String,
        val englishText: String,
        val narrator: String,
        val grading: String,
        val resolvedGrade: ResolvedHadithGrade?
    )

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val apiService: KutubArbaahApiService by lazy {
        Retrofit.Builder()
            .baseUrl(KutubArbaahApiService.THAQALAYN_BASE_URL)
            .client(okHttpClient)
            .build()
            .create(KutubArbaahApiService::class.java)
    }

    private val kafiVolumeCache = ConcurrentHashMap<Int, List<ThaqalaynHadithRaw>>()
    private val openItiBookCache = ConcurrentHashMap<Int, List<OpenItiNarration>>()
    private val syncedBookCache = ConcurrentHashMap<Int, HadithBookMeta>()
    private val chapterCache = ConcurrentHashMap<String, List<HadithItem>>()

    private val kafiVolumeMutexes = (1..8).associateWith { Mutex() }
    private val openItiMutexes = (7..10).associateWith { Mutex() }

    @Volatile
    private var thaqalaynAllBooksMap: Map<String, String>? = null
    private val allBooksMutex = Mutex()

    fun isSupportedBook(bookId: Int): Boolean = bookId in 7..10

    suspend fun getSyncedBookMetadata(fallbackBook: HadithBookMeta): HadithBookMeta {
        if (!isSupportedBook(fallbackBook.id)) return fallbackBook
        syncedBookCache[fallbackBook.id]?.let { return it }

        return withContext(Dispatchers.IO) {
            when (fallbackBook.id) {
                7 -> fallbackBook // Kafi's 35 canonical chapters already map 1:1 to Volumes 1-8
                8 -> syncVolumeBookMetadata(fallbackBook, KutubArbaahApiService.faqihOpenItiUrls)
                9 -> syncTahdhibMetadata(fallbackBook)
                10 -> syncVolumeBookMetadata(fallbackBook, KutubArbaahApiService.istibsarOpenItiUrls)
                else -> fallbackBook
            }
        }
    }

    suspend fun getChapterHadiths(
        bookId: Int,
        chapterNumber: Int,
        chapterTitleEn: String,
        chapterTitleAr: String = ""
    ): Result<List<HadithItem>> {
        if (!isSupportedBook(bookId)) {
            return Result.failure(IllegalArgumentException("Unsupported Kutub al-Arba'ah book ID: $bookId"))
        }

        val cacheKey = "kutub_${bookId}_${chapterNumber}_${chapterTitleAr.hashCode()}"
        chapterCache[cacheKey]?.let { return Result.success(it) }

        return withContext(Dispatchers.IO) {
            runCatching {
                val items = when (bookId) {
                    7 -> loadKafiChapter(chapterNumber, chapterTitleEn)
                    8 -> loadVolumeBookChapter(
                        bookId = 8,
                        collectionName = "Man La Yahduruhu al-Faqih",
                        refPrefix = "Faqih",
                        volumeNumber = chapterNumber,
                        chapterTitleEn = chapterTitleEn,
                        openItiUrls = KutubArbaahApiService.faqihOpenItiUrls,
                        thaqalaynMatchKeyword = "faqih"
                    )
                    9 -> loadTahdhibChapter(chapterNumber, chapterTitleEn, chapterTitleAr)
                    10 -> loadVolumeBookChapter(
                        bookId = 10,
                        collectionName = "Al-Istibsar",
                        refPrefix = "Istibsar",
                        volumeNumber = chapterNumber,
                        chapterTitleEn = chapterTitleEn,
                        openItiUrls = KutubArbaahApiService.istibsarOpenItiUrls,
                        thaqalaynMatchKeyword = "istibsar"
                    )
                    else -> emptyList()
                }

                if (items.isEmpty()) {
                    error("Unable to load narrations for chapter $chapterNumber. Please check your connection and retry.")
                }

                chapterCache[cacheKey] = items
                items
            }
        }
    }

    private suspend fun loadKafiChapter(
        chapterNumber: Int,
        chapterTitleEn: String
    ): List<HadithItem> {
        val mapping = KutubArbaahChaptersCatalog.kafiMappings[chapterNumber]
            ?: error("Unknown Kitab al-Kafi chapter $chapterNumber")

        val matchedAcrossVolumes = mutableListOf<ThaqalaynHadithRaw>()
        for (vol in mapping.volumeNumbers) {
            val volList = getOrFetchKafiVolume(vol)
            if (volList.isNotEmpty()) {
                val kwMatched = matchKafiByKeywords(volList, mapping)
                matchedAcrossVolumes.addAll(kwMatched)
            }
        }

        val finalThaqalayn = if (matchedAcrossVolumes.isNotEmpty()) {
            matchedAcrossVolumes
        } else {
            val primaryVolList = getOrFetchKafiVolume(mapping.primaryVolume)
            if (primaryVolList.isNotEmpty()) {
                matchKafiBySlot(primaryVolList, mapping)
            } else {
                emptyList()
            }
        }

        if (finalThaqalayn.isNotEmpty()) {
            return finalThaqalayn.mapIndexed { idx, raw ->
                val displayId = if (raw.id > 0) raw.id else idx + 1
                val topicInfo = buildString {
                    if (raw.chapter.isNotBlank()) append(raw.chapter)
                    else append(chapterTitleEn)
                    if (raw.grading.isNotBlank()) append(" · ${raw.grading}")
                }
                val narratorDisplay = raw.narrator.ifBlank {
                    raw.chapter.ifBlank { "Kitab al-Kafi Vol. ${mapping.primaryVolume}" }
                }
                HadithItem(
                    id = (7 * 100 + chapterNumber) * 100_000 + idx + 1,
                    collection = "Kitab al-Kafi",
                    reference = "Al-Kafi Vol. ${mapping.primaryVolume} #$displayId",
                    narrator = narratorDisplay,
                    arabic = raw.arabicText,
                    text = raw.englishText,
                    textUrdu = "",
                    topic = topicInfo,
                    grade = raw.resolvedGrade?.grade,
                    gradeAttribution = raw.resolvedGrade?.attribution.orEmpty()
                )
            }
        }

        // OpenITI fallback if Thaqalayn API is unreachable
        val openItiAll = getOrFetchOpenItiBook(7, KutubArbaahApiService.kafiOpenItiUrls)
        val volumeScoped = openItiAll.filter { it.volumeNumber in mapping.volumeNumbers }
            .ifEmpty { openItiAll }
        val filtered = filterByArabicKeywords(volumeScoped, mapping.keywords)
            .ifEmpty { filterByArabicKeywords(openItiAll, mapping.keywords) }
            .ifEmpty { openItiAll.filter { it.volumeNumber == mapping.primaryVolume } }
        return mapOpenItiToHadithItems(
            bookId = 7,
            chapterNumber = chapterNumber,
            collectionName = "Kitab al-Kafi",
            refPrefix = "Al-Kafi",
            chapterTitleEn = chapterTitleEn,
            entries = filtered
        )
    }

    private fun matchKafiByKeywords(
        volumeList: List<ThaqalaynHadithRaw>,
        mapping: KutubArbaahChaptersCatalog.KafiBookMapping
    ): List<ThaqalaynHadithRaw> {
        if (mapping.primaryVolume == 8) return volumeList

        return volumeList.filter { item ->
            val catLower = item.category.lowercase()
            val bookLower = item.book.lowercase()
            mapping.keywords.any { kw ->
                val kwLow = kw.lowercase()
                catLower.contains(kwLow) || bookLower.contains(kwLow)
            }
        }
    }

    private fun matchKafiBySlot(
        volumeList: List<ThaqalaynHadithRaw>,
        mapping: KutubArbaahChaptersCatalog.KafiBookMapping
    ): List<ThaqalaynHadithRaw> {
        if (mapping.primaryVolume == 8) return volumeList
        val groupedByCategory = LinkedHashMap<String, MutableList<ThaqalaynHadithRaw>>()
        for (item in volumeList) {
            val key = item.category.ifBlank { item.categoryId.ifBlank { item.book } }
            groupedByCategory.getOrPut(key) { mutableListOf() }.add(item)
        }
        val categories = groupedByCategory.values.toList()
        return categories.getOrNull(mapping.slotInVolume) ?: emptyList()
    }

    private suspend fun getOrFetchKafiVolume(volumeNumber: Int): List<ThaqalaynHadithRaw> {
        kafiVolumeCache[volumeNumber]?.let { return it }
        val mutex = kafiVolumeMutexes[volumeNumber] ?: Mutex()
        return mutex.withLock {
            kafiVolumeCache[volumeNumber]?.let { return@withLock it }

            val slug = "Al-Kafi-Volume-$volumeNumber-Kulayni"
            val fromV2 = runCatching {
                val raw = apiService.fetchRaw(KutubArbaahApiService.thaqalaynBookUrl(slug)).string()
                parseThaqalaynJsonArray(raw)
            }.getOrNull().orEmpty()

            if (fromV2.isNotEmpty()) {
                kafiVolumeCache[volumeNumber] = fromV2
                return@withLock fromV2
            }

            // Fallback: paginated v3 endpoint
            val fromV3 = runCatching {
                val collected = mutableListOf<ThaqalaynHadithRaw>()
                var page = 1
                while (page <= 15) {
                    val raw = apiService.fetchRaw(
                        KutubArbaahApiService.thaqalaynV3PageUrl(slug, page = page, limit = 500)
                    ).string()
                    val chunk = parseThaqalaynJsonArray(raw)
                    if (chunk.isEmpty()) break
                    collected.addAll(chunk)
                    if (chunk.size < 500) break
                    page++
                }
                collected
            }.getOrNull().orEmpty()

            if (fromV3.isNotEmpty()) {
                kafiVolumeCache[volumeNumber] = fromV3
                return@withLock fromV3
            }

            emptyList()
        }
    }

    private suspend fun loadVolumeBookChapter(
        bookId: Int,
        collectionName: String,
        refPrefix: String,
        volumeNumber: Int,
        chapterTitleEn: String,
        openItiUrls: List<String>,
        thaqalaynMatchKeyword: String
    ): List<HadithItem> {
        // Check dynamically if Thaqalayn hosts a bilingual volume for this book
        val thaqalaynSlug = findThaqalaynVolumeSlug(thaqalaynMatchKeyword, volumeNumber)
        if (thaqalaynSlug != null) {
            val collected = mutableListOf<ThaqalaynHadithRaw>()
            val primaryEntries = runCatching {
                val raw = apiService.fetchRaw(KutubArbaahApiService.thaqalaynBookUrl(thaqalaynSlug)).string()
                parseThaqalaynJsonArray(raw)
            }.getOrNull().orEmpty()
            collected.addAll(primaryEntries)

            // For Man La Yahduruhu al-Faqih Vol 4, Thaqalayn splits Al-Mashyakha into Volume 5
            if (bookId == 8 && volumeNumber == 4) {
                val vol5Slug = findThaqalaynVolumeSlug(thaqalaynMatchKeyword, 5)
                if (vol5Slug != null) {
                    val vol5Entries = runCatching {
                        val raw = apiService.fetchRaw(KutubArbaahApiService.thaqalaynBookUrl(vol5Slug)).string()
                        parseThaqalaynJsonArray(raw)
                    }.getOrNull().orEmpty()
                    collected.addAll(vol5Entries)
                }
            }

            if (collected.isNotEmpty()) {
                return collected.mapIndexed { idx, raw ->
                    val displayId = if (raw.id > 0) raw.id else idx + 1
                    HadithItem(
                        id = (bookId * 100 + volumeNumber) * 100_000 + idx + 1,
                        collection = collectionName,
                        reference = "$refPrefix Vol. $volumeNumber #$displayId",
                        narrator = raw.narrator.ifBlank { raw.chapter.ifBlank { collectionName } },
                        arabic = raw.arabicText,
                        text = raw.englishText,
                        textUrdu = "",
                        topic = raw.chapter.ifBlank { chapterTitleEn },
                        grade = raw.resolvedGrade?.grade,
                        gradeAttribution = raw.resolvedGrade?.attribution.orEmpty()
                    )
                }
            }
        }

        val allEntries = getOrFetchOpenItiBook(bookId, openItiUrls)
        val volEntries = allEntries.filter {
            if (volumeNumber == 4) it.volumeNumber >= 4 else it.volumeNumber == volumeNumber
        }.ifEmpty {
            val chunks = allEntries.chunked((allEntries.size / 4).coerceAtLeast(1))
            chunks.getOrNull(volumeNumber - 1).orEmpty()
        }

        return mapOpenItiToHadithItems(
            bookId = bookId,
            chapterNumber = volumeNumber,
            collectionName = collectionName,
            refPrefix = "$refPrefix Vol. $volumeNumber",
            chapterTitleEn = chapterTitleEn,
            entries = volEntries
        )
    }

    private suspend fun loadTahdhibChapter(
        chapterNumber: Int,
        chapterTitleEn: String,
        chapterTitleAr: String
    ): List<HadithItem> {
        // Thaqalayn hosts Volumes 1-4 of Tahdhib al-Ahkam (Purification, Prayer, Zakat, Fasting)
        // with verified Arabic, English, and Ali Akbar al-Ghaffari / Behbudi scholarly gradings.
        val thaqalaynTahdhib = tryLoadTahdhibFromThaqalayn(
            chapterNumber = chapterNumber,
            chapterTitleEn = chapterTitleEn,
            chapterTitleAr = chapterTitleAr
        )
        if (thaqalaynTahdhib.isNotEmpty()) {
            return thaqalaynTahdhib
        }

        val allEntries = getOrFetchOpenItiBook(9, KutubArbaahApiService.tahdhibOpenItiUrls)
        if (allEntries.isEmpty()) return emptyList()

        val synced = syncedBookCache[9] ?: buildSyncedTahdhibMetadata(
            HadithBooksCatalog.getBook(9),
            allEntries
        ).also { syncedBookCache[9] = it }

        val targetArNorm = OpenItiHadithParser.normalizeArabic(chapterTitleAr)

        // First: exact match against the tapped Arabic book title
        val exactMatch = if (targetArNorm.isNotBlank()) {
            allEntries.filter { OpenItiHadithParser.normalizeArabic(it.bookTitle) == targetArNorm }
        } else {
            emptyList()
        }

        // Second: keyword match using the canonical Arabic book keywords
        val finalList = exactMatch.ifEmpty {
            val keywords = KutubArbaahChaptersCatalog.tahdhibKeywordMap[chapterNumber].orEmpty()
            filterByArabicKeywords(allEntries, keywords)
        }.ifEmpty {
            val syncedChapter = synced.chapters.firstOrNull { it.chapterNumber == chapterNumber }
            val syncedNorm = syncedChapter?.titleAr?.let { OpenItiHadithParser.normalizeArabic(it) }.orEmpty()
            if (syncedNorm.isNotBlank()) {
                allEntries.filter { OpenItiHadithParser.normalizeArabic(it.bookTitle) == syncedNorm }
            } else {
                emptyList()
            }
        }.ifEmpty {
            val chunks = allEntries.chunked((allEntries.size / 20).coerceAtLeast(1))
            chunks.getOrNull(chapterNumber - 1).orEmpty()
        }

        return mapOpenItiToHadithItems(
            bookId = 9,
            chapterNumber = chapterNumber,
            collectionName = "Tahdhib al-Ahkam",
            refPrefix = "Tahdhib",
            chapterTitleEn = chapterTitleEn,
            entries = finalList
        )
    }

    private suspend fun syncVolumeBookMetadata(
        fallbackBook: HadithBookMeta,
        openItiUrls: List<String>
    ): HadithBookMeta {
        val entries = runCatching { getOrFetchOpenItiBook(fallbackBook.id, openItiUrls) }
            .getOrNull().orEmpty()
        if (entries.isEmpty()) return fallbackBook

        var runningStart = 1
        val updatedChapters = fallbackBook.chapters.map { ch ->
            val realCount = entries.count {
                if (ch.chapterNumber == 4) it.volumeNumber >= 4 else it.volumeNumber == ch.chapterNumber
            }
            val finalCount = if (realCount > 0) realCount else ch.hadithCount
            val start = runningStart
            val end = start + finalCount - 1
            runningStart = end + 1
            ch.copy(
                hadithCount = finalCount,
                hadithRange = if (start == end) "$start" else "$start–$end"
            )
        }
        val total = updatedChapters.sumOf { it.hadithCount }
        return fallbackBook.copy(
            hadithCount = if (total > 0) total else fallbackBook.hadithCount,
            chapters = updatedChapters
        ).also { syncedBookCache[fallbackBook.id] = it }
    }

    private suspend fun syncTahdhibMetadata(fallbackBook: HadithBookMeta): HadithBookMeta {
        val entries = runCatching {
            getOrFetchOpenItiBook(9, KutubArbaahApiService.tahdhibOpenItiUrls)
        }.getOrNull().orEmpty()
        if (entries.isEmpty()) return fallbackBook
        return buildSyncedTahdhibMetadata(fallbackBook, entries)
            .also { syncedBookCache[9] = it }
    }

    private fun buildSyncedTahdhibMetadata(
        fallbackBook: HadithBookMeta,
        entries: List<OpenItiNarration>
    ): HadithBookMeta {
        val groupedByBook = LinkedHashMap<String, Pair<String, Int>>()
        for (entry in entries) {
            val rawTitle = entry.bookTitle.ifBlank { "كتاب الطهارة" }
            val norm = OpenItiHadithParser.normalizeArabic(rawTitle)
            val prev = groupedByBook[norm]
            groupedByBook[norm] = if (prev == null) {
                rawTitle to 1
            } else {
                prev.first to (prev.second + 1)
            }
        }

        if (groupedByBook.size < 8) return fallbackBook

        var runningStart = 1
        val discoveredChapters = groupedByBook.values.mapIndexed { index, (arTitle, count) ->
            val chNum = index + 1
            val enTitle = translateTahdhibBookTitle(arTitle, chNum)
            val start = runningStart
            val end = start + count - 1
            runningStart = end + 1
            HadithChapterMeta(
                id = 9000 + chNum,
                chapterNumber = chNum,
                titleEn = "$chNum. $enTitle",
                titleAr = arTitle,
                hadithCount = count,
                hadithRange = if (start == end) "$start" else "$start–$end",
                hadiths = emptyList()
            )
        }

        val total = discoveredChapters.sumOf { it.hadithCount }
        return fallbackBook.copy(
            chapterCount = discoveredChapters.size,
            hadithCount = if (total > 0) total else fallbackBook.hadithCount,
            chapters = discoveredChapters
        )
    }

    private fun translateTahdhibBookTitle(arTitle: String, index: Int): String {
        val norm = OpenItiHadithParser.normalizeArabic(arTitle)
        return when {
            norm.contains("الطهار") -> "The Book of Purification (Al-Taharah)"
            norm.contains("الصلا") -> "The Book of Prayer (Al-Salah)"
            norm.contains("الزكا") || norm.contains("الخمس") -> "The Book of Zakat & Khums"
            norm.contains("الصيام") || norm.contains("الصوم") -> "The Book of Fasting (Al-Siyam)"
            norm.contains("الحج") -> "The Book of Pilgrimage (Al-Hajj)"
            norm.contains("المزار") || norm.contains("الزيار") -> "The Book of Visitation (Al-Mazar)"
            norm.contains("الجهاد") -> "The Book of Jihad"
            norm.contains("الديون") || norm.contains("الكفالا") -> "The Book of Debts & Guarantees"
            norm.contains("المكاسب") || norm.contains("التجار") || norm.contains("البيوع") -> "The Book of Commerce (Al-Makasib)"
            norm.contains("النكاح") -> "The Book of Marriage (Al-Nikah)"
            norm.contains("الطلاق") -> "The Book of Divorce (Al-Talaq)"
            norm.contains("العتق") || norm.contains("العتاق") -> "The Book of Emancipation of Slaves"
            norm.contains("الايمان") || norm.contains("النذور") -> "The Book of Oaths, Vows & Expiations"
            norm.contains("الصيد") || norm.contains("الذبائح") -> "The Book of Hunting & Slaughtering"
            norm.contains("الاطعم") || norm.contains("الاشرب") -> "The Book of Foods & Drinks"
            norm.contains("الوصايا") -> "The Book of Wills (Al-Wasaya)"
            norm.contains("الفرائض") || norm.contains("المواريث") -> "The Book of Inheritance (Al-Mawarith)"
            norm.contains("القضاء") || norm.contains("الشهادا") -> "The Book of Judiciary & Testimonies"
            norm.contains("الحدود") -> "The Book of Legal Punishments (Al-Hudud)"
            norm.contains("الديات") -> "The Book of Blood Money (Al-Diyat)"
            norm.contains("الرهن") || norm.contains("الرهون") -> "The Book of Pledges (Al-Rahn)"
            norm.contains("الشركه") || norm.contains("المضاربه") -> "The Book of Partnerships"
            norm.contains("الوديعه") || norm.contains("العاريه") -> "The Book of Deposits & Loans"
            norm.contains("الشفعه") -> "The Book of Pre-emption (Al-Shuf'ah)"
            norm.contains("الصلح") -> "The Book of Settlements (Al-Sulh)"
            norm.contains("المشيخ") -> "Al-Mashyakha (Chains of Narration)"
            else -> "Book $index · $arTitle"
        }
    }

    private suspend fun getOrFetchOpenItiBook(
        bookId: Int,
        urls: List<String>
    ): List<OpenItiNarration> {
        openItiBookCache[bookId]?.let { return it }
        val mutex = openItiMutexes[bookId] ?: Mutex()
        return mutex.withLock {
            openItiBookCache[bookId]?.let { return@withLock it }

            var rawBody: String? = null
            for (url in urls) {
                val fetched = runCatching { apiService.fetchRaw(url).string() }.getOrNull()
                if (!fetched.isNullOrBlank() && fetched.length > 5000 && !fetched.trimStart().startsWith("<!DOCTYPE", ignoreCase = true)) {
                    rawBody = fetched
                    break
                }
            }

            if (rawBody == null) return@withLock emptyList()

            val parsed = OpenItiHadithParser.parse(rawBody)
            if (parsed.isNotEmpty()) {
                openItiBookCache[bookId] = parsed
            }
            parsed
        }
    }

    private suspend fun findThaqalaynVolumeSlug(keyword: String, volumeNumber: Int): String? {
        val map = allBooksMutex.withLock {
            thaqalaynAllBooksMap ?: runCatching {
                val raw = apiService.fetchRaw(KutubArbaahApiService.THAQALAYN_ALL_BOOKS_URL).string()
                val arr = JSONArray(raw)
                val built = HashMap<String, String>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("bookId", "").trim()
                    val name = obj.optString("BookName", obj.optString("bookName", "")).trim()
                    if (id.isNotEmpty()) {
                        built[id.lowercase()] = id
                        if (name.isNotEmpty()) built[name.lowercase()] = id
                    }
                }
                built
            }.getOrNull().also { thaqalaynAllBooksMap = it }
        } ?: return null

        val kwLow = keyword.lowercase()
        return map.entries.firstOrNull { (k, _) ->
            k.contains(kwLow) && (k.contains("volume-$volumeNumber") || k.contains("volume $volumeNumber") || k.contains("vol $volumeNumber"))
        }?.value
    }

    private fun parseThaqalaynJsonArray(raw: String): List<ThaqalaynHadithRaw> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()

        val arr: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("results")
                    ?: root.optJSONArray("hadiths")
                    ?: root.optJSONArray("data")
                    ?: return emptyList()
            }
            else -> return emptyList()
        }

        val list = ArrayList<ThaqalaynHadithRaw>(arr.length())
        var previousGrade: ResolvedHadithGrade? = null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val arabic = ArabicTextSanitizer.sanitizeArabic(
                obj.optString("arabicText", obj.optString("arabic", ""))
            )
            val english = obj.optString("englishText", obj.optString("english", "")).trim()
            if (arabic.isBlank() && english.isBlank()) continue

            val category = obj.optString("category", obj.optString("bookName", "")).trim()
            val categoryId = obj.optString("categoryId", "").trim()
            val book = obj.optString("book", obj.optString("bookId", "")).trim()
            val chapter = obj.optString("chapter", obj.optString("chapterName", "")).trim()
            val majlisi = obj.optString("majlisiGrading", "").trim()
            val behbudi = if (obj.isNull("behbudiGrading")) "" else obj.optString("behbudiGrading", "").trim()
            val mohseni = if (obj.isNull("mohseniGrading")) "" else obj.optString("mohseniGrading", "").trim()

            val fullEntries = mutableListOf<ScholarGradeEntry>()
            val gradingsArr = obj.optJSONArray("gradingsFull")
            if (gradingsArr != null) {
                for (gIdx in 0 until gradingsArr.length()) {
                    val gObj = gradingsArr.optJSONObject(gIdx) ?: continue
                    val authorObj = gObj.optJSONObject("author")
                    val scholarName = authorObj?.optString("name_en", "")
                        ?.takeIf { it.isNotBlank() }
                        ?: authorObj?.optString("name_ar", "").orEmpty()
                    val gradeAr = if (gObj.isNull("grade_ar")) "" else gObj.optString("grade_ar", "").trim()
                    val gradeEn = if (gObj.isNull("grade_en")) "" else gObj.optString("grade_en", "").trim()
                    if (gradeAr.isNotEmpty() || gradeEn.isNotEmpty()) {
                        fullEntries.add(
                            ScholarGradeEntry(
                                scholar = scholarName.trim(),
                                gradeText = gradeAr,
                                gradeEn = gradeEn
                            )
                        )
                    }
                }
            }

            val resolvedGrade = HadithGradeResolver.resolveShiaGrades(
                gradingsFull = fullEntries,
                majlisiGrading = majlisi,
                behbudiGrading = behbudi,
                mohseniGrading = mohseni,
                previousGrade = previousGrade
            )
            if (resolvedGrade != null) {
                previousGrade = resolvedGrade
            }

            val gradeSummary = majlisi.ifBlank {
                fullEntries.firstOrNull {
                    it.gradeText.isNotBlank() && it.gradeText != "لم يخرجه"
                }?.let { "${it.scholar}: ${it.gradeText}" }.orEmpty()
            }
            val id = obj.optInt("id", i + 1)
            val narrator = extractThaqalaynNarrator(english)

            list.add(
                ThaqalaynHadithRaw(
                    id = id,
                    book = book,
                    category = category,
                    categoryId = categoryId,
                    chapter = chapter,
                    arabicText = arabic,
                    englishText = english,
                    narrator = narrator,
                    grading = gradeSummary,
                    resolvedGrade = resolvedGrade
                )
            )
        }
        return list
    }

    private suspend fun tryLoadTahdhibFromThaqalayn(
        chapterNumber: Int,
        chapterTitleEn: String,
        chapterTitleAr: String
    ): List<HadithItem> {
        val normAr = OpenItiHadithParser.normalizeArabic(chapterTitleAr)
        val enLow = chapterTitleEn.lowercase()

        val (targetVolumes, categoryFilter) = when {
            normAr.contains("الطهار") || enLow.contains("purification") ->
                listOf(1) to null
            normAr.contains("الصلا") || enLow.contains("prayer") ->
                listOf(2, 3) to null
            normAr.contains("الزكا") || enLow.contains("zakat") ->
                listOf(4) to "zakat"
            normAr.contains("الصيام") || normAr.contains("الصوم") || enLow.contains("fasting") ->
                listOf(4) to "fasting"
            else -> return emptyList()
        }

        val collected = mutableListOf<ThaqalaynHadithRaw>()
        for (vol in targetVolumes) {
            val slug = findThaqalaynVolumeSlug("tahdhib", vol)
                ?: "Tahdhib-al-Ahkam-Volume-$vol-Tusi"
            val entries = runCatching {
                val raw = apiService.fetchRaw(KutubArbaahApiService.thaqalaynBookUrl(slug)).string()
                parseThaqalaynJsonArray(raw)
            }.getOrNull().orEmpty()

            val filtered = if (categoryFilter != null) {
                entries.filter { it.category.lowercase().contains(categoryFilter) }
                    .ifEmpty { entries }
            } else {
                entries
            }
            collected.addAll(filtered)
        }

        if (collected.isEmpty()) return emptyList()

        return collected.mapIndexed { idx, raw ->
            val displayId = if (raw.id > 0) raw.id else idx + 1
            HadithItem(
                id = (9 * 100 + chapterNumber) * 100_000 + idx + 1,
                collection = "Tahdhib al-Ahkam",
                reference = "Tahdhib #$displayId",
                narrator = raw.narrator.ifBlank { raw.chapter.ifBlank { "Tahdhib al-Ahkam" } },
                arabic = raw.arabicText,
                text = raw.englishText,
                textUrdu = "",
                topic = raw.chapter.ifBlank { chapterTitleEn },
                grade = raw.resolvedGrade?.grade,
                gradeAttribution = raw.resolvedGrade?.attribution.orEmpty()
            )
        }
    }

    private fun extractThaqalaynNarrator(englishText: String): String {
        val idx = englishText.indexOf("has narrated", ignoreCase = true)
        if (idx in 4..80) {
            return englishText.substring(0, idx).trim()
        }
        val colonIdx = englishText.indexOf(':')
        if (colonIdx in 5..70) {
            val prefix = englishText.substring(0, colonIdx).trim()
            if (prefix.startsWith("Narrated", ignoreCase = true)) {
                return prefix.removePrefix("Narrated").trim()
            }
        }
        return ""
    }

    private fun filterByArabicKeywords(
        entries: List<OpenItiNarration>,
        keywords: List<String>
    ): List<OpenItiNarration> {
        if (keywords.isEmpty()) return emptyList()
        val normKeywords = keywords.map { OpenItiHadithParser.normalizeArabic(it) }
        return entries.filter { entry ->
            val bookNorm = OpenItiHadithParser.normalizeArabic(entry.bookTitle)
            normKeywords.any { kw -> bookNorm.contains(kw) }
        }
    }

    private fun mapOpenItiToHadithItems(
        bookId: Int,
        chapterNumber: Int,
        collectionName: String,
        refPrefix: String,
        chapterTitleEn: String,
        entries: List<OpenItiNarration>
    ): List<HadithItem> {
        return entries.mapIndexed { idx, entry ->
            val refNum = entry.referenceNumber ?: (idx + 1).toString()
            val subChapter = entry.chapterTitle.ifBlank { entry.bookTitle.ifBlank { collectionName } }
            HadithItem(
                id = (bookId * 100 + chapterNumber) * 100_000 + idx + 1,
                collection = collectionName,
                reference = "$refPrefix #$refNum",
                narrator = subChapter,
                arabic = entry.arabicText,
                text = "",
                textUrdu = "",
                topic = chapterTitleEn
            )
        }
    }
}
