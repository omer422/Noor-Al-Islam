package com.example.data

import android.content.Context
import android.net.Uri
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class QuranAudioRepository(context: Context) {

    private val appContext = context.applicationContext
    private val audioRootDir = File(appContext.filesDir, "quran_audio")

    private val moshi: Moshi = Moshi.Builder().build()
    private val timestampsAdapter = moshi.adapter<List<AyahTimestamp>>(
        Types.newParameterizedType(List::class.java, AyahTimestamp::class.java)
    )

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val apiService: QuranAudioApiService = Retrofit.Builder()
        .baseUrl(QuranAudioApiService.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(QuranAudioApiService::class.java)

    private val trackCache = ConcurrentHashMap<Pair<Int, Int>, SurahAudioTrack>()
    private val downloadJobs = ConcurrentHashMap<Pair<Int, Int>, Job>()

    private val _downloadStates = MutableStateFlow<Map<Pair<Int, Int>, SurahDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<Pair<Int, Int>, SurahDownloadState>> = _downloadStates.asStateFlow()

    init {
        CoroutineScope(Dispatchers.IO).launch {
            scanDownloadedFiles()
        }
    }

    private fun surahAudioFile(reciterId: Int, surahNumber: Int): File {
        val dir = File(audioRootDir, "reciter_$reciterId")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "surah_$surahNumber.mp3")
    }

    private fun surahTimestampsFile(reciterId: Int, surahNumber: Int): File {
        val dir = File(audioRootDir, "reciter_$reciterId")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "surah_${surahNumber}_timestamps.json")
    }

    private fun scanDownloadedFiles() {
        if (!audioRootDir.exists()) return
        val scanned = buildMap<Pair<Int, Int>, SurahDownloadState> {
            audioRootDir.listFiles()?.forEach { reciterDir ->
                if (!reciterDir.isDirectory || !reciterDir.name.startsWith("reciter_")) return@forEach
                val reciterId = reciterDir.name.removePrefix("reciter_").toIntOrNull() ?: return@forEach
                reciterDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.name.startsWith("surah_") && file.name.endsWith(".mp3") && file.length() > 1024L) {
                        val surahNum = file.name.removePrefix("surah_").removeSuffix(".mp3").toIntOrNull()
                        if (surahNum != null) {
                            put(reciterId to surahNum, SurahDownloadState.Downloaded(file.length()))
                        }
                    }
                }
            }
        }
        if (scanned.isNotEmpty()) {
            _downloadStates.update { current -> scanned + current }
        }
    }

    suspend fun resolveTrack(reciter: QuranReciter, surahNumber: Int): Result<SurahAudioTrack> {
        return withContext(Dispatchers.IO) {
            val key = reciter.id to surahNumber
            val localAudio = surahAudioFile(reciter.id, surahNumber)
            if (localAudio.exists() && localAudio.length() > 1024L) {
                val localTimestamps = readLocalTimestamps(reciter.id, surahNumber).ifEmpty {
                    // Best-effort backfill timestamps if offline audio lacked timestamp JSON
                    fetchRemoteTrack(reciter, surahNumber)?.timestamps?.also { fetched ->
                        if (fetched.isNotEmpty()) writeLocalTimestamps(reciter.id, surahNumber, fetched)
                    }.orEmpty()
                }
                return@withContext Result.success(
                    SurahAudioTrack(
                        surahNumber = surahNumber,
                        reciterId = reciter.id,
                        audioUri = Uri.fromFile(localAudio).toString(),
                        timestamps = localTimestamps,
                        isLocalOffline = true
                    )
                )
            }

            if (!NetworkStatus.isInternetAvailable(appContext)) {
                return@withContext Result.failure(OfflineUnavailableException())
            }

            trackCache[key]?.let { cached ->
                return@withContext Result.success(cached)
            }

            val remote = fetchRemoteTrack(reciter, surahNumber)
            if (remote != null) {
                trackCache[key] = remote
                return@withContext Result.success(remote)
            }

            val fallbackUrl = reciter.islamicNetworkSlug?.let { slug ->
                "https://cdn.islamic.network/quran/audio-surah/128/$slug/$surahNumber.mp3"
            }
            if (fallbackUrl != null) {
                val fallbackTrack = SurahAudioTrack(
                    surahNumber = surahNumber,
                    reciterId = reciter.id,
                    audioUri = fallbackUrl,
                    timestamps = emptyList(),
                    isLocalOffline = false
                )
                return@withContext Result.success(fallbackTrack)
            }

            Result.failure(OfflineUnavailableException())
        }
    }

    private suspend fun fetchRemoteTrack(reciter: QuranReciter, surahNumber: Int): SurahAudioTrack? {
        return runCatching {
            val response = apiService.getChapterRecitation(reciter.id, surahNumber)
            val audioUrl = response.audio_file.audio_url.trim()
            if (audioUrl.isEmpty()) error("Empty audio URL")
            val parsedTimestamps = response.audio_file.timestamps.mapNotNull { dto ->
                val ayahNum = dto.verse_key.substringAfter(":").toIntOrNull() ?: return@mapNotNull null
                AyahTimestamp(
                    ayahNumber = ayahNum,
                    fromMs = dto.timestamp_from,
                    toMs = dto.timestamp_to
                )
            }.sortedBy { it.fromMs }

            SurahAudioTrack(
                surahNumber = surahNumber,
                reciterId = reciter.id,
                audioUri = audioUrl,
                timestamps = parsedTimestamps,
                isLocalOffline = false
            )
        }.getOrNull()
    }

    private fun readLocalTimestamps(reciterId: Int, surahNumber: Int): List<AyahTimestamp> {
        val file = surahTimestampsFile(reciterId, surahNumber)
        if (!file.exists()) return emptyList()
        return runCatching {
            timestampsAdapter.fromJson(file.readText()).orEmpty().sortedBy { it.fromMs }
        }.getOrDefault(emptyList())
    }

    private fun writeLocalTimestamps(reciterId: Int, surahNumber: Int, timestamps: List<AyahTimestamp>) {
        if (timestamps.isEmpty()) return
        runCatching {
            val file = surahTimestampsFile(reciterId, surahNumber)
            file.writeText(timestampsAdapter.toJson(timestamps))
        }
    }

    fun startDownload(reciter: QuranReciter, surahNumber: Int, scope: CoroutineScope) {
        val key = reciter.id to surahNumber
        if (downloadJobs[key]?.isActive == true) return
        val existingFile = surahAudioFile(reciter.id, surahNumber)
        if (existingFile.exists() && existingFile.length() > 1024L) {
            scope.launch(Dispatchers.IO) {
                QuranRepository.saveSurahVersesOffline(appContext, surahNumber)
            }
            _downloadStates.update { it + (key to SurahDownloadState.Downloaded(existingFile.length())) }
            return
        }

        if (!NetworkStatus.isInternetAvailable(appContext)) {
            _downloadStates.update {
                it + (key to SurahDownloadState.Failed("Internet is not available. Connect to save this Surah for offline listening."))
            }
            return
        }

        val job = scope.launch(Dispatchers.IO) {
            _downloadStates.update { it + (key to SurahDownloadState.Downloading(0f)) }
            val tempFile = File(existingFile.parentFile, "${existingFile.name}.part")
            try {
                val track = fetchRemoteTrack(reciter, surahNumber)
                    ?: reciter.islamicNetworkSlug?.let { slug ->
                        SurahAudioTrack(
                            surahNumber = surahNumber,
                            reciterId = reciter.id,
                            audioUri = "https://cdn.islamic.network/quran/audio-surah/128/$slug/$surahNumber.mp3",
                            timestamps = emptyList(),
                            isLocalOffline = false
                        )
                    }
                    ?: error("Internet is not available.")

                val request = Request.Builder().url(track.audioUri).build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Unable to download right now.")
                    }
                    val body = response.body ?: error("Unable to download right now.")
                    val totalBytes = body.contentLength()
                    var downloadedBytes = 0L
                    var lastProgress = -1f
                    var lastReportTime = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                val now = System.currentTimeMillis()
                                val progress = if (totalBytes > 0L) {
                                    (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                                } else {
                                    0.5f
                                }
                                if ((progress - lastProgress >= 0.02f || now - lastReportTime >= 180L) && progress != lastProgress) {
                                    lastProgress = progress
                                    lastReportTime = now
                                    _downloadStates.update { it + (key to SurahDownloadState.Downloading(progress)) }
                                }
                            }
                            output.flush()
                        }
                    }
                }

                if (existingFile.exists()) existingFile.delete()
                if (!tempFile.renameTo(existingFile)) {
                    tempFile.copyTo(existingFile, overwrite = true)
                    tempFile.delete()
                }
                writeLocalTimestamps(reciter.id, surahNumber, track.timestamps)
                QuranRepository.saveSurahVersesOffline(appContext, surahNumber)
                _downloadStates.update { it + (key to SurahDownloadState.Downloaded(existingFile.length())) }
            } catch (t: Throwable) {
                tempFile.delete()
                if (t is kotlinx.coroutines.CancellationException) {
                    _downloadStates.update { it - key }
                } else {
                    val msg = if (!NetworkStatus.isInternetAvailable(appContext) || t is java.io.IOException) {
                        "Internet is not available. Connect to save this Surah for offline listening."
                    } else {
                        "Unable to save Surah right now. Please try again."
                    }
                    _downloadStates.update {
                        it + (key to SurahDownloadState.Failed(msg))
                    }
                }
            } finally {
                downloadJobs.remove(key)
            }
        }
        downloadJobs[key] = job
    }

    fun cancelDownload(reciterId: Int, surahNumber: Int) {
        val key = reciterId to surahNumber
        downloadJobs.remove(key)?.cancel()
        _downloadStates.update { it - key }
    }

    fun deleteDownload(reciterId: Int, surahNumber: Int) {
        val key = reciterId to surahNumber
        downloadJobs.remove(key)?.cancel()
        surahAudioFile(reciterId, surahNumber).delete()
        surahTimestampsFile(reciterId, surahNumber).delete()
        _downloadStates.update { state ->
            val updated = state - key
            val hasAnyReciterSavedForSurah = updated.any { (k, v) ->
                k.second == surahNumber && v is SurahDownloadState.Downloaded
            }
            if (!hasAnyReciterSavedForSurah) {
                QuranRepository.deleteSavedSurahVerses(appContext, surahNumber)
            }
            updated
        }
    }
}
