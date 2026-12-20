package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class OfflineUnavailableException : IllegalStateException("Internet is not available.")

object NetworkStatus {
    fun isInternetAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

object QuranRepository {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val versesAdapter by lazy {
        moshi.adapter<List<QuranVerse>>(
            Types.newParameterizedType(List::class.java, QuranVerse::class.java)
        )
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val apiService: QuranApiService by lazy {
        Retrofit.Builder()
            .baseUrl(QuranApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(QuranApiService::class.java)
    }

    private val surahCache = ConcurrentHashMap<Int, List<QuranVerse>>().apply {
        put(1, SurahCatalog.alFatihahVerses)
    }

    private fun savedVersesFile(context: Context, surahNumber: Int): File {
        val dir = File(context.applicationContext.filesDir, "quran_saved_verses")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "surah_$surahNumber.json")
    }

    suspend fun getSurahVerses(context: Context, surahNumber: Int): Result<List<QuranVerse>> {
        surahCache[surahNumber]?.let { cached ->
            return Result.success(cached)
        }

        return withContext(Dispatchers.IO) {
            val savedFile = savedVersesFile(context, surahNumber)
            if (savedFile.exists() && savedFile.length() > 16L) {
                val diskVerses = runCatching {
                    versesAdapter.fromJson(savedFile.readText()).orEmpty()
                }.getOrDefault(emptyList())
                if (diskVerses.isNotEmpty()) {
                    val sanitized = if (surahNumber != 1 && surahNumber != 9) {
                        diskVerses.map { v ->
                            if (v.ayahNumber == 1) v.copy(arabic = stripLeadingBismillah(v.arabic)) else v
                        }
                    } else {
                        diskVerses
                    }
                    surahCache[surahNumber] = sanitized
                    return@withContext Result.success(sanitized)
                }
            }

            if (!NetworkStatus.isInternetAvailable(context)) {
                return@withContext Result.failure(OfflineUnavailableException())
            }

            fetchAndParseSurahVerses(surahNumber)
        }
    }

    suspend fun saveSurahVersesOffline(context: Context, surahNumber: Int) {
        if (surahNumber == 1) return
        withContext(Dispatchers.IO) {
            val verses = surahCache[surahNumber] ?: fetchAndParseSurahVerses(surahNumber).getOrNull()
            if (!verses.isNullOrEmpty()) {
                runCatching {
                    savedVersesFile(context, surahNumber).writeText(versesAdapter.toJson(verses))
                }
            }
        }
    }

    fun deleteSavedSurahVerses(context: Context, surahNumber: Int) {
        if (surahNumber == 1) return
        runCatching {
            savedVersesFile(context, surahNumber).delete()
        }
    }

    private suspend fun fetchAndParseSurahVerses(surahNumber: Int): Result<List<QuranVerse>> {
        return runCatching {
            val response = apiService.getSurahEditions(surahNumber)
            val editionByIdentifier = response.data.associateBy { it.edition.identifier }
            val arabicEdition = editionByIdentifier["quran-uthmani"]
                ?: response.data.firstOrNull()
                ?: error("Surah text unavailable")

            val langEditions = CuratedContent.translationLanguages.associate { lang ->
                val ayahsMap = editionByIdentifier[lang.edition]?.ayahs
                    ?.associate { it.numberInSurah to it.text }
                    ?: emptyMap()
                lang.code to ayahsMap
            }

            val verses = arabicEdition.ayahs.map { arabicAyah ->
                val num = arabicAyah.numberInSurah
                val cleanedArabic = if (num == 1 && surahNumber != 1 && surahNumber != 9) {
                    stripLeadingBismillah(arabicAyah.text)
                } else {
                    arabicAyah.text.trimStart('\uFEFF')
                }
                val translations = buildMap {
                    CuratedContent.translationLanguages.forEach { lang ->
                        val translated = langEditions[lang.code]?.get(num).orEmpty()
                        if (translated.isNotEmpty()) {
                            put(lang.code, translated)
                        }
                    }
                }
                QuranVerse(
                    ayahNumber = num,
                    arabic = cleanedArabic,
                    translations = translations
                )
            }

            surahCache[surahNumber] = verses
            verses
        }
    }

    private fun stripLeadingBismillah(text: String): String {
        val normalized = text
            .replace('\uFEFF', ' ')
            .replace('\u00A0', ' ')
            .trimStart()
        val parts = normalized.split(WHITESPACE_REGEX, limit = 5)
        if (parts.size == 5) {
            val firstFourWords = parts.subList(0, 4).joinToString(" ")
            val skeleton = firstFourWords
                .replace(ARABIC_MARKS_REGEX, "")
                .replace('\u0671', '\u0627')
                .replace('\u0623', '\u0627')
                .replace('\u0625', '\u0627')
                .replace('\u0622', '\u0627')
            if (skeleton == "بسم الله الرحمن الرحيم") {
                val remainder = parts[4].trimStart()
                if (remainder.isNotEmpty()) {
                    return remainder
                }
            }
        }
        return normalized
    }

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val ARABIC_MARKS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200B-\\u200F]")
}
