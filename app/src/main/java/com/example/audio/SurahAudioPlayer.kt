package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.AyahTimestamp
import com.example.data.QuranReciter
import com.example.data.QuranReciterCatalog
import com.example.data.SurahAudioTrack
import com.example.data.SurahMeta
import com.example.data.findAyahAtPosition
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AudioPlaybackState(
    val activeSurahNumber: Int = 0,
    val activeReciterId: Int = QuranReciterCatalog.defaultReciter.id,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val activeAyahNumber: Int? = null,
    val timestamps: List<AyahTimestamp> = emptyList(),
    val isLocalOffline: Boolean = false,
    val hasActiveSession: Boolean = false,
    val errorMessage: String? = null
)

class SurahAudioPlayer(
    context: Context,
    private val scope: CoroutineScope,
    private val onSurahEnded: (surahNumber: Int) -> Unit
) {
    private val appContext = context.applicationContext
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { current ->
                val pos = controller?.currentPosition?.coerceAtLeast(0L) ?: current.currentPositionMs
                val dur = controller?.duration?.takeIf { it > 0L } ?: current.durationMs
                val activeAyah = if (isPlaying || pos > 0L) {
                    findAyahAtPosition(current.timestamps, pos)
                } else {
                    current.activeAyahNumber
                }
                current.copy(
                    isPlaying = isPlaying,
                    currentPositionMs = pos,
                    durationMs = dur,
                    activeAyahNumber = activeAyah
                )
            }
            if (isPlaying) startTicker() else stopTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val ctrl = controller
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.update { it.copy(isBuffering = true, errorMessage = null) }
                }

                Player.STATE_READY -> {
                    val dur = ctrl?.duration?.takeIf { it > 0L } ?: _state.value.durationMs
                    val pos = ctrl?.currentPosition?.coerceAtLeast(0L) ?: _state.value.currentPositionMs
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            durationMs = dur,
                            currentPositionMs = pos,
                            activeAyahNumber = if (it.isPlaying || pos > 0L) {
                                findAyahAtPosition(it.timestamps, pos)
                            } else {
                                it.activeAyahNumber
                            },
                            errorMessage = null
                        )
                    }
                }

                Player.STATE_ENDED -> {
                    stopTicker()
                    val finishedSurah = _state.value.activeSurahNumber
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            currentPositionMs = it.durationMs
                        )
                    }
                    if (finishedSurah > 0) {
                        onSurahEnded(finishedSurah)
                    }
                }

                Player.STATE_IDLE -> {
                    _state.update { it.copy(isBuffering = false) }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            stopTicker()
            val message = if (!com.example.data.NetworkStatus.isInternetAvailable(appContext) ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
            ) {
                "Internet is not available. Please go to your Saved Surahs to listen offline."
            } else {
                "Unable to play recitation right now. Try again or listen to your Saved Surahs."
            }
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = message
                )
            }
        }
    }

    private suspend fun ensureController(): MediaController = withContext(Dispatchers.Main) {
        controller?.takeIf { it.isConnected }?.let { return@withContext it }

        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, SurahPlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        controllerFuture = future

        val connected = suspendCancellableCoroutine { cont ->
            future.addListener(
                {
                    try {
                        cont.resume(future.get())
                    } catch (t: Throwable) {
                        cont.resumeWithException(t)
                    }
                },
                ContextCompat.getMainExecutor(appContext)
            )
            cont.invokeOnCancellation {
                MediaController.releaseFuture(future)
            }
        }

        connected.removeListener(playerListener)
        connected.addListener(playerListener)
        controller = connected
        connected
    }

    suspend fun loadAndPlay(
        track: SurahAudioTrack,
        surah: SurahMeta,
        reciter: QuranReciter,
        startPositionMs: Long = 0L,
        speed: Float = _state.value.playbackSpeed,
        autoPlay: Boolean = true
    ) {
        withContext(Dispatchers.Main) {
            _state.update {
                it.copy(
                    activeSurahNumber = surah.number,
                    activeReciterId = reciter.id,
                    timestamps = track.timestamps,
                    isLocalOffline = track.isLocalOffline,
                    hasActiveSession = true,
                    isBuffering = autoPlay,
                    playbackSpeed = speed,
                    currentPositionMs = startPositionMs.coerceAtLeast(0L),
                    durationMs = track.timestamps.lastOrNull()?.toMs ?: 0L,
                    activeAyahNumber = if (autoPlay || startPositionMs > 0L) {
                        findAyahAtPosition(track.timestamps, startPositionMs)
                    } else {
                        null
                    },
                    errorMessage = null
                )
            }

            try {
                val ctrl = ensureController()
                val extras = Bundle().apply {
                    putInt("surahNumber", surah.number)
                    putInt("reciterId", reciter.id)
                }
                val metadata = MediaMetadata.Builder()
                    .setTitle("Surah ${surah.englishName}")
                    .setArtist("${reciter.name} · ${reciter.style}")
                    .setAlbumTitle("Al-Quran · ${surah.arabicName}")
                    .setExtras(extras)
                    .build()

                val mediaItem = MediaItem.Builder()
                    .setMediaId("surah_${surah.number}_reciter_${reciter.id}")
                    .setUri(Uri.parse(track.audioUri))
                    .setMediaMetadata(metadata)
                    .build()

                ctrl.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
                ctrl.setPlaybackSpeed(speed)
                ctrl.prepare()
                if (autoPlay) {
                    ctrl.play()
                } else {
                    ctrl.pause()
                }
            } catch (t: Throwable) {
                val msg = if (!com.example.data.NetworkStatus.isInternetAvailable(appContext)) {
                    "Internet is not available. Please go to your Saved Surahs to listen offline."
                } else {
                    "Unable to play recitation right now. Try again or go to your Saved Surahs."
                }
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = msg
                    )
                }
            }
        }
    }

    fun updateTimestamps(timestamps: List<AyahTimestamp>) {
        _state.update { current ->
            val ayah = if (current.isPlaying || current.currentPositionMs > 0L) {
                findAyahAtPosition(timestamps, current.currentPositionMs)
            } else {
                current.activeAyahNumber
            }
            current.copy(timestamps = timestamps, activeAyahNumber = ayah)
        }
    }

    fun togglePlayPause() {
        scope.launch(Dispatchers.Main) {
            val ctrl = controller ?: return@launch
            if (ctrl.isPlaying) {
                ctrl.pause()
            } else {
                if (ctrl.playbackState == Player.STATE_ENDED) {
                    ctrl.seekTo(0L)
                }
                _state.update { it.copy(errorMessage = null) }
                ctrl.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        scope.launch(Dispatchers.Main) {
            val ctrl = controller ?: return@launch
            val dur = ctrl.duration.takeIf { it > 0L } ?: _state.value.durationMs
            val clamped = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
            ctrl.seekTo(clamped)
            _state.update {
                it.copy(
                    currentPositionMs = clamped,
                    activeAyahNumber = findAyahAtPosition(it.timestamps, clamped)
                )
            }
        }
    }

    fun seekBy(deltaMs: Long) {
        val currentPos = controller?.currentPosition ?: _state.value.currentPositionMs
        seekTo(currentPos + deltaMs)
    }

    fun seekToFraction(fraction: Float) {
        val dur = controller?.duration?.takeIf { it > 0L } ?: _state.value.durationMs
        if (dur <= 0L) return
        seekTo((dur * fraction.coerceIn(0f, 1f)).toLong())
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        _state.update { it.copy(playbackSpeed = clamped) }
        scope.launch(Dispatchers.Main) {
            controller?.setPlaybackSpeed(clamped)
        }
    }

    fun setLoadingError(message: String) {
        stopTicker()
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = message
            )
        }
    }

    fun setBuffering(buffering: Boolean) {
        _state.update { it.copy(isBuffering = buffering, errorMessage = null) }
    }

    fun stop() {
        stopTicker()
        scope.launch(Dispatchers.Main) {
            controller?.let { ctrl ->
                ctrl.pause()
                ctrl.stop()
                ctrl.clearMediaItems()
            }
            _state.update {
                AudioPlaybackState(playbackSpeed = it.playbackSpeed)
            }
        }
    }

    fun release() {
        stopTicker()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val ctrl = controller
                if (ctrl != null && ctrl.isPlaying) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { current ->
                        current.copy(
                            currentPositionMs = pos,
                            durationMs = dur,
                            activeAyahNumber = findAyahAtPosition(current.timestamps, pos)
                        )
                    }
                }
                delay(150L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }
}
