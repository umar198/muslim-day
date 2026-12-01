package com.muslimplanner.feature.quran

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val current: Recitation? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val shuffle: Boolean = false,
    val repeatOne: Boolean = false,
    val speed: Float = 1.0f,
    val deviceVolume: Float = 0.8f,
    val cachedIds: Set<String> = emptySet(),
    val downloadProgress: Pair<Int, Int>? = null,
    val error: String? = null,
)

@HiltViewModel
class RecitationPlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val _state = MutableStateFlow(PlayerUiState(deviceVolume = readVolumeFraction()))
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var bundledFiles: Set<String> = emptySet()
    private var controller: MediaController? = null
    private val pending = mutableListOf<(MediaController) -> Unit>()
    private val future = MediaController.Builder(
        context,
        SessionToken(context, ComponentName(context, RecitationPlaybackService::class.java)),
    ).buildAsync()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync()
        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(error = "Не удалось воспроизвести аудио (${error.errorCodeName}).") }
        }
    }

    init {
        viewModelScope.launch {
            bundledFiles = withContext(Dispatchers.IO) {
                runCatching { context.assets.list("recitations")?.toSet().orEmpty() }.getOrDefault(emptySet())
            }
            val bundledIds = RecitationCatalog.all
                .filter { "surah_${it.surahNumber}.ogg" in bundledFiles }
                .mapTo(mutableSetOf(), Recitation::mediaId)
            _state.update { it.copy(cachedIds = bundledIds) }
        }
        future.addListener({
            val c = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = c
            c.volume = 1.0f
            c.addListener(listener)
            pending.forEach { it(c) }
            pending.clear()
            sync()
        }, ContextCompat.getMainExecutor(context))
        viewModelScope.launch {
            while (isActive) {
                delay(TICK_MS)
                if (controller?.isPlaying == true) sync()
            }
        }
    }

    fun play(recitation: Recitation, queue: List<Recitation>, shuffle: Boolean = false) = withController { c ->
        ensureAudibleStreamVolume()
        c.volume = 1.0f
        val items = queue.map { it.toMediaItem(bundledFiles) }
        c.shuffleModeEnabled = shuffle
        c.setMediaItems(items, queue.indexOf(recitation).coerceAtLeast(0), 0)
        c.prepare()
        c.play()
        _state.update { it.copy(error = null, deviceVolume = readVolumeFraction()) }
    }

    fun togglePlay() = withController { c ->
        if (c.isPlaying) {
            c.pause()
        } else {
            ensureAudibleStreamVolume()
            c.volume = 1.0f
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            if (c.playbackState == Player.STATE_ENDED) c.seekToDefaultPosition()
            c.play()
            _state.update { it.copy(deviceVolume = readVolumeFraction()) }
        }
    }

    fun setDeviceVolume(fraction: Float) {
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f && am.isStreamMute(AudioManager.STREAM_MUSIC)) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
        }
        am.setStreamVolume(AudioManager.STREAM_MUSIC, (clamped * max).roundToInt(), 0)
        _state.update { it.copy(deviceVolume = clamped) }
    }

    fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs) }
    fun skipBy(deltaMs: Long) = withController { it.seekTo((it.currentPosition + deltaMs).coerceAtLeast(0)) }
    fun next() = withController { it.seekToNextMediaItem() }
    fun previous() = withController { it.seekToPrevious() }
    fun toggleShuffle() = withController { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    fun toggleRepeat() = withController {
        it.repeatMode = if (it.repeatMode == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
    }

    fun cycleSpeed() = withController { c ->
        val nextSpeed = when (_state.value.speed) {
            1.0f -> 1.15f
            1.15f -> 1.3f
            1.3f -> 0.85f
            else -> 1.0f
        }
        c.setPlaybackSpeed(nextSpeed)
        _state.update { it.copy(speed = nextSpeed) }
    }

    fun downloadForOffline(items: List<Recitation> = RecitationCatalog.shortSurahs) {
        // All 43 surahs are bundled offline in assets; refresh cached IDs.
        val allIds = items.mapTo(mutableSetOf(), Recitation::mediaId)
        _state.update { it.copy(cachedIds = it.cachedIds + allIds) }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    private fun ensureAudibleStreamVolume() {
        val am = audioManager ?: return
        if (am.isStreamMute(AudioManager.STREAM_MUSIC)) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
        }
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (current < (max * 0.35f).roundToInt()) {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, (max * 0.75f).roundToInt(), 0)
        }
    }

    private fun readVolumeFraction(): Float {
        val am = audioManager ?: return 0.8f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return (am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max).coerceIn(0f, 1f)
    }

    private fun withController(action: (MediaController) -> Unit) {
        controller?.let(action) ?: pending.add(action)
    }

    private fun sync() {
        val c = controller ?: return
        val current = RecitationCatalog.byMediaId(c.currentMediaItem?.mediaId)
        _state.update {
            it.copy(
                current = current,
                isPlaying = c.isPlaying,
                isBuffering = c.playbackState == Player.STATE_BUFFERING,
                positionMs = c.currentPosition.coerceAtLeast(0),
                durationMs = c.duration.takeIf { d -> d > 0 } ?: ((current?.durationSeconds ?: 0) * 1000L),
                hasNext = c.hasNextMediaItem(),
                hasPrevious = c.hasPreviousMediaItem(),
                shuffle = c.shuffleModeEnabled,
                repeatOne = c.repeatMode == Player.REPEAT_MODE_ONE,
                speed = c.playbackParameters.speed,
                deviceVolume = readVolumeFraction(),
            )
        }
    }

    override fun onCleared() {
        controller?.removeListener(listener)
        MediaController.releaseFuture(future)
    }

    private companion object {
        const val TICK_MS = 400L
    }
}

private fun Recitation.toMediaItem(bundledFiles: Set<String>): MediaItem {
    val uri = if ("surah_$surahNumber.ogg" in bundledFiles) assetUri else audioUrl
    return MediaItem.Builder()
        .setMediaId(mediaId)
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle("$surahNumber. $nameRu")
                .setArtist(RecitationCatalog.RECITER_NAME)
                .setAlbumTitle("Священный Коран · $nameAr")
                .setIsPlayable(true)
                .build(),
        )
        .build()
}
