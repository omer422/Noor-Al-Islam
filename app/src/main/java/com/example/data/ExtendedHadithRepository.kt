package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object ExtendedHadithRepository {

    private const val AHMED_BASE_URL =
        "https://cdn.jsdelivr.net/gh/AhmedBaset/hadith-json@main/db/by_chapter/the_9_books/ahmed/"
    private const val RIYAD_BASE_URL =
        "https://cdn.jsdelivr.net/gh/AhmedBaset/hadith-json@main/db/by_chapter/other_books/riyad_assalihin/"
    private const val WASAIL_OPENITI_URL =
        "https://raw.githubusercontent.com/OpenITI/1125AH/master/data/1104IbnHasanHurrCamili/1104IbnHasanHurrCamili.WasailShica/1104IbnHasanHurrCamili.WasailShica.Shia001217Vols-ara1"
    private const val BIHAR_OPENITI_URL =
        "https://raw.githubusercontent.com/OpenITI/1125AH/master/data/1111Majlisi/1111Majlisi.BiharAnwar/1111Majlisi.BiharAnwar.Shia001432Vols-ara1"

    private val pageVolumeRegex = Regex("""PageV(\d{2,3})P\d+[AB]?""")

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val memoryCache = ConcurrentHashMap<String, List<HadithItem>>()
    private val contentLengthCache = ConcurrentHashMap<String, Long>()

    fun isSupportedBook(bookId: Int): Boolean = bookId in 12..15

    suspend fun getChapterHadiths(
        context: Context,
        bookId: Int,
        chapterNumber: Int,
        chapterTitleEn: String
    ): Result<List<HadithItem>> {
        if (!isSupportedBook(bookId)) {
            return Result.failure(IllegalArgumentException("Unsupported extended book ID: $bookId"))
        }

        val cacheKey = "ext_${bookId}_$chapterNumber"
        memoryCache[cacheKey]?.let { return Result.success(it) }

        return withContext(Dispatchers.IO) {
            runCatching {
                val items = when (bookId) {
                    12 -> loadAhmedBasetChapter(
                        context = context,
                        bookId = 12,
                        collectionName = "Musnad Ahmad ibn Hanbal",
                        refPrefix = "Musnad Ahmad",
                        baseUrl = AHMED_BASE_URL,
                        spec = ExtendedHadithCatalog.musnadAhmadChapters
                            .firstOrNull { it.chapterNumber == chapterNumber }
                            ?: error("Unknown Musnad Ahmad chapter $chapterNumber")
                    )

                    15 -> loadAhmedBasetChapter(
                        context = context,
                        bookId = 15,
                        collectionName = "Riyad as-Salihin",
                        refPrefix = "Riyad as-Salihin",
                        baseUrl = RIYAD_BASE_URL,
                        spec = ExtendedHadithCatalog.riyadChapters
                            .firstOrNull { it.chapterNumber == chapterNumber }
                            ?: error("Unknown Riyad as-Salihin chapter $chapterNumber")
                    )

                    13 -> loadOpenItiVolume(
                        context = context,
                        bookId = 13,
                        collectionName = "Wasa'il al-Shi'ah",
                        refPrefix = "Wasa'il",
                        url = WASAIL_OPENITI_URL,
                        volumeNumber = chapterNumber,
                        chapterTitleEn = chapterTitleEn
                    )

                    14 -> loadOpenItiVolume(
                        context = context,
                        bookId = 14,
                        collectionName = "Bihar al-Anwar",
                        refPrefix = "Bihar",
                        url = BIHAR_OPENITI_URL,
                        volumeNumber = chapterNumber,
                        chapterTitleEn = chapterTitleEn
                    )

                    else -> emptyList()
                }

                if (items.isEmpty()) {
                    error("Unable to load narrations for $chapterTitleEn. Please check your connection and retry.")
                }

                memoryCache[cacheKey] = items
                items
            }
        }
    }

    private fun cacheFile(context: Context, bookId: Int, chapterNumber: Int, ext: String): File {
        val dir = File(context.applicationContext.filesDir, "hadith_extended_cache")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "book_${bookId}_ch_${chapterNumber}.$ext")
    }

    private fun loadAhmedBasetChapter(
        context: Context,
        bookId: Int,
        collectionName: String,
        refPrefix: String,
        baseUrl: String,
        spec: ExtendedHadithCatalog.RemoteJsonChapterSpec
    ): List<HadithItem> {
        val diskFile = cacheFile(context, bookId, spec.chapterNumber, "json")
        val rawJson = if (diskFile.exists() && diskFile.length() > 64L) {
            diskFile.readText()
        } else {
            val req = Request.Builder()
                .url("$baseUrl${spec.fileName}")
                .header("User-Agent", "NoorAlIslam/1.0")
                .build()
            val body = okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code} loading $collectionName")
                resp.body?.string().orEmpty()
            }
            if (body.length > 64) {
                runCatching { diskFile.writeText(body) }
            }
            body
        }

        if (rawJson.isBlank()) return emptyList()
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("hadiths") ?: return emptyList()
        val items = ArrayList<HadithItem>(arr.length())

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val arabic = ArabicTextSanitizer.sanitizeArabic(obj.optString("arabic", ""))
            val enObj = obj.optJSONObject("english")
            val narrator = enObj?.optString("narrator", "")?.trim().orEmpty()
            val enText = enObj?.optString("text", "")?.trim().orEmpty()
            if (arabic.isBlank() && enText.isBlank()) continue

            val idInBook = obj.optInt("idInBook", i + 1).takeIf { it > 0 } ?: (i + 1)
            val displayRef = if (bookId == 12) {
                "$refPrefix #$idInBook (${spec.titleEn.substringAfter(". ").substringBefore(" (")})"
            } else {
                "$refPrefix #$idInBook"
            }

            items.add(
                HadithItem(
                    id = bookId * 1_000_000 + spec.chapterNumber * 10_000 + i + 1,
                    collection = collectionName,
                    reference = displayRef,
                    narrator = narrator,
                    arabic = arabic,
                    text = enText,
                    textUrdu = "",
                    topic = spec.titleEn,
                    grade = null,
                    gradeAttribution = ""
                )
            )
        }
        return items
    }

    /**
     * Fetches only a single volume slice of a massive OpenITI anthology (e.g. 21.8 MB Wasa'il or
     * 98.3 MB Bihar al-Anwar) using HTTP Range binary search and caches the volume slice locally.
     */
    private fun loadOpenItiVolume(
        context: Context,
        bookId: Int,
        collectionName: String,
        refPrefix: String,
        url: String,
        volumeNumber: Int,
        chapterTitleEn: String
    ): List<HadithItem> {
        val diskFile = cacheFile(context, bookId, volumeNumber, "v2.txt")
        val rawSlice = if (diskFile.exists() && diskFile.length() > 64L) {
            diskFile.readText()
        } else {
            val slice = fetchOpenItiVolumeSlice(url, volumeNumber)
            if (slice.length > 64) {
                runCatching { diskFile.writeText(slice) }
            }
            slice
        }

        if (rawSlice.isBlank()) return emptyList()
        val parsedAll = OpenItiHadithParser.parse(rawSlice)
        val volumeEntries = parsedAll.filter { it.volumeNumber == volumeNumber }
            .ifEmpty { parsedAll }

        return volumeEntries.mapIndexed { idx, entry ->
            val refNum = entry.referenceNumber ?: "${idx + 1}"
            val topic = buildString {
                if (entry.bookTitle.isNotBlank()) append(entry.bookTitle)
                else append(chapterTitleEn)
                if (entry.chapterTitle.isNotBlank() && entry.chapterTitle != entry.bookTitle) {
                    append(" · ")
                    append(entry.chapterTitle)
                }
            }
            HadithItem(
                id = bookId * 1_000_000 + volumeNumber * 10_000 + idx + 1,
                collection = collectionName,
                reference = "$refPrefix Vol. $volumeNumber #$refNum",
                narrator = entry.chapterTitle.ifBlank { entry.bookTitle.ifBlank { chapterTitleEn } },
                arabic = entry.arabicText,
                text = "",
                textUrdu = "",
                topic = topic,
                grade = null,
                gradeAttribution = ""
            )
        }
    }

    private fun fetchOpenItiVolumeSlice(url: String, targetVol: Int): String {
        val totalBytes = getContentLength(url)
        if (totalBytes <= 0L) error("Unable to inspect archive size")

        val startApprox = if (targetVol <= 1) {
            0L
        } else {
            findVolumeBoundaryByte(url, totalBytes, targetVol)
        }
        val endApprox = findVolumeBoundaryByte(url, totalBytes, targetVol + 1)

        val safeStart = (startApprox - 4096L).coerceAtLeast(0L)
        val maxVolBytes = 6L * 1024L * 1024L // Guardrail for mobile heap
        val safeEnd = (endApprox + 4096L)
            .coerceAtMost(totalBytes - 1L)
            .coerceAtMost(safeStart + maxVolBytes)
            .coerceAtLeast(safeStart)

        val rawSlice = fetchByteRange(url, safeStart, safeEnd)
        return trimToNarrationBoundaries(
            slice = rawSlice,
            trimStart = safeStart > 0L,
            trimEnd = safeEnd < totalBytes - 1L
        )
    }

    /**
     * Ensures HTTP Range slices never begin or end in the middle of a narration or Arabic word.
     */
    private fun trimToNarrationBoundaries(
        slice: String,
        trimStart: Boolean,
        trimEnd: Boolean
    ): String {
        var result = slice
        if (trimStart) {
            val firstHeader = result.indexOf("\n###")
            val firstPara = result.indexOf("\n# ")
            val cutIdx = listOf(firstHeader, firstPara)
                .filter { it >= 0 }
                .minOrNull()
            if (cutIdx != null && cutIdx < result.length / 2) {
                result = result.substring(cutIdx + 1)
            }
        }
        if (trimEnd) {
            val lastHeader = result.lastIndexOf("\n###")
            val lastPara = result.lastIndexOf("\n# ")
            val cutIdx = maxOf(lastHeader, lastPara)
            if (cutIdx > result.length / 2) {
                result = result.substring(0, cutIdx)
            }
        }
        return result
    }

    private fun getContentLength(url: String): Long {
        contentLengthCache[url]?.let { return it }
        val req = Request.Builder()
            .url(url)
            .head()
            .header("User-Agent", "NoorAlIslam/1.0")
            .build()
        val len = okHttpClient.newCall(req).execute().use { resp ->
            resp.header("Content-Length")?.toLongOrNull() ?: -1L
        }
        if (len > 0L) {
            contentLengthCache[url] = len
        }
        return len
    }

    private fun findVolumeBoundaryByte(url: String, totalBytes: Long, targetVol: Int): Long {
        var lo = 0L
        var hi = totalBytes - 1L
        while (hi - lo > 65_536L) {
            val mid = (lo + hi) ushr 1
            val chunk = fetchByteRange(url, mid, (mid + 16_384L).coerceAtMost(totalBytes - 1L))
            val vols = pageVolumeRegex.findAll(chunk)
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .toList()
            if (vols.isEmpty()) {
                lo = mid + 1L
                continue
            }
            val maxFound = vols.max()
            val minFound = vols.min()
            when {
                maxFound < targetVol -> lo = mid + 1L
                minFound >= targetVol -> hi = mid
                else -> return (mid - 8_192L).coerceAtLeast(0L)
            }
        }
        return lo
    }

    private fun fetchByteRange(url: String, startInclusive: Long, endInclusive: Long): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "NoorAlIslam/1.0")
            .header("Range", "bytes=$startInclusive-$endInclusive")
            .build()
        return okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 206) {
                error("HTTP ${resp.code} loading volume slice")
            }
            val bytes = resp.body?.bytes() ?: ByteArray(0)
            // Avoid broken UTF-8 multibyte character at the start/end of range slice
            val startIdx = findUtf8Boundary(bytes, 0)
            val endIdx = trimTrailingPartialUtf8(bytes)
            if (endIdx <= startIdx) "" else String(bytes, startIdx, endIdx - startIdx, Charsets.UTF_8)
        }
    }

    private fun findUtf8Boundary(bytes: ByteArray, from: Int): Int {
        var i = from
        while (i < bytes.size && (bytes[i].toInt() and 0xC0) == 0x80) {
            i++
        }
        return i
    }

    private fun trimTrailingPartialUtf8(bytes: ByteArray): Int {
        var end = bytes.size
        var count = 0
        while (end > 0 && count < 4) {
            val b = bytes[end - 1].toInt() and 0xFF
            if (b < 0x80) return end
            if ((b and 0xC0) == 0xC0) {
                val expectedLen = when {
                    (b and 0xE0) == 0xC0 -> 2
                    (b and 0xF0) == 0xE0 -> 3
                    (b and 0xF8) == 0xF0 -> 4
                    else -> 1
                }
                return if (bytes.size - (end - 1) < expectedLen) end - 1 else bytes.size
            }
            end--
            count++
        }
        return bytes.size
    }
}
