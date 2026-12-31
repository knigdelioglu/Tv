package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.example.model.ActiveMediaKind
import com.example.model.CategoryCatalog
import com.example.model.Channel
import com.example.model.RadioStation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale

enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR,
}

@Immutable
data class PlayerUiState(
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val errorMessage: String? = null,
    val errorDetail: String? = null,
    val isMuted: Boolean = false,
    val isPlaying: Boolean = false,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val activeChannelId: String? = null,
    val activeMediaKind: ActiveMediaKind = ActiveMediaKind.TV,
    val activeTitle: String = "",
    val activeSubtitle: String = "",
)

/**
 * Process-scoped holder so MainActivity and MediaPlaybackService seamlessly share
 * the same live ExoPlayer instance during background audio & PiP transitions.
 */
object PlayerHostHolder {
    @Volatile
    private var instance: IptvPlayerController? = null

    fun get(context: Context): IptvPlayerController {
        return instance ?: synchronized(this) {
            instance ?: IptvPlayerController(context.applicationContext).also { instance = it }
        }
    }

    fun peek(): IptvPlayerController? = instance
}

@OptIn(UnstableApi::class)
class IptvPlayerController(context: Context) {

    private val appContext = context.applicationContext

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            /* minBufferMs = */ 12_000,
            /* maxBufferMs = */ 35_000,
            /* bufferForPlaybackMs = */ 1_500,
            /* bufferForPlaybackAfterRebufferMs = */ 3_000,
        )
        .build()

    private val trackSelector = DefaultTrackSelector(appContext).apply {
        parameters = buildUponParameters()
            .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
            .setMaxVideoBitrate(Int.MAX_VALUE)
            .clearViewportSizeConstraints()
            .setForceHighestSupportedBitrate(true)
            .setExceedRendererCapabilitiesIfNecessary(false)
            .build()
    }

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext)
        .setTrackSelector(trackSelector)
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            /* handleAudioFocus = */ true,
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var currentChannel: Channel? = null
    private var currentRadio: RadioStation? = null
    private var pausedByLifecycle = false
    private var isReleased = false

    @Volatile
    var onExternalNext: (() -> Unit)? = null

    @Volatile
    var onExternalPrevious: (() -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.update {
                        it.copy(
                            status = PlaybackStatus.BUFFERING,
                            errorMessage = null,
                            errorDetail = null,
                        )
                    }
                }
                Player.STATE_READY -> {
                    val playing = exoPlayer.isPlaying || exoPlayer.playWhenReady
                    _state.update {
                        it.copy(
                            status = if (playing) PlaybackStatus.PLAYING else PlaybackStatus.PAUSED,
                            isPlaying = playing,
                            errorMessage = null,
                            errorDetail = null,
                        )
                    }
                }
                Player.STATE_ENDED -> {
                    _state.update {
                        it.copy(
                            status = PlaybackStatus.ERROR,
                            isPlaying = false,
                            errorMessage = "Canlı yayın akışı sona erdi veya kesildi.",
                            errorDetail = "Tekrar deneyebilir ya da sonraki yayına geçebilirsiniz.",
                        )
                    }
                }
                Player.STATE_IDLE -> {
                    _state.update { current ->
                        if (current.status == PlaybackStatus.ERROR) current
                        else current.copy(status = PlaybackStatus.IDLE, isPlaying = false)
                    }
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { current ->
                val nextStatus = when {
                    current.status == PlaybackStatus.ERROR -> PlaybackStatus.ERROR
                    isPlaying -> PlaybackStatus.PLAYING
                    exoPlayer.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
                    exoPlayer.playbackState == Player.STATE_READY -> PlaybackStatus.PAUSED
                    else -> current.status
                }
                current.copy(isPlaying = isPlaying, status = nextStatus)
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _state.update {
                it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val (message, detail) = mapErrorToTurkish(error)
            _state.update {
                it.copy(
                    status = PlaybackStatus.ERROR,
                    isPlaying = false,
                    errorMessage = message,
                    errorDetail = detail,
                )
            }
        }
    }

    init {
        exoPlayer.addListener(playerListener)
    }

    fun playChannel(channel: Channel) {
        if (isReleased) return
        currentChannel = channel
        currentRadio = null
        pausedByLifecycle = false

        val subtitle = "${CategoryCatalog.labelFor(channel.primaryCategory)} • Canlı TV"
        _state.update {
            it.copy(
                status = PlaybackStatus.BUFFERING,
                errorMessage = null,
                errorDetail = null,
                activeChannelId = channel.id,
                activeMediaKind = ActiveMediaKind.TV,
                activeTitle = channel.name,
                activeSubtitle = subtitle,
                videoWidth = 0,
                videoHeight = 0,
            )
        }

        val httpFactory = buildHttpDataSourceFactory(
            httpReferrer = channel.httpReferrer,
            userAgent = channel.userAgent,
        )
        val mediaSourceFactory = DefaultMediaSourceFactory(httpFactory)

        val metadata = MediaMetadata.Builder()
            .setTitle(channel.name)
            .setArtist(subtitle)
            .apply {
                channel.logoUrl?.takeIf { it.isNotBlank() }?.let {
                    setArtworkUri(Uri.parse(it))
                }
            }
            .build()

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(channel.streamUrl)
            .setMediaId(channel.id)
            .setMediaMetadata(metadata)

        val lowerUrl = channel.streamUrl.lowercase(Locale.US)
        if (lowerUrl.contains(".m3u8")) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

        val mediaSource = mediaSourceFactory.createMediaSource(mediaItemBuilder.build())
        exoPlayer.stop()
        exoPlayer.setMediaSource(mediaSource)
        exoPlayer.volume = if (_state.value.isMuted) 0f else 1f
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun playRadio(station: RadioStation) {
        if (isReleased) return
        currentRadio = station
        currentChannel = null
        pausedByLifecycle = false

        val subtitle = if (station.isReligious) {
            "Dini Radyo • ${station.genreLabelTr}"
        } else {
            "Türk Radyo • ${station.genreLabelTr}"
        }

        _state.update {
            it.copy(
                status = PlaybackStatus.BUFFERING,
                errorMessage = null,
                errorDetail = null,
                activeChannelId = station.id,
                activeMediaKind = ActiveMediaKind.RADIO,
                activeTitle = station.name,
                activeSubtitle = subtitle,
                videoWidth = 0,
                videoHeight = 0,
            )
        }

        val httpFactory = buildHttpDataSourceFactory(
            httpReferrer = null,
            userAgent = DEFAULT_USER_AGENT,
        )
        val mediaSourceFactory = DefaultMediaSourceFactory(httpFactory)

        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setArtist(subtitle)
            .apply {
                station.logoUrl?.takeIf { it.isNotBlank() }?.let {
                    setArtworkUri(Uri.parse(it))
                }
            }
            .build()

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(station.streamUrl)
            .setMediaId(station.id)
            .setMediaMetadata(metadata)

        val lowerUrl = station.streamUrl.lowercase(Locale.US)
        if (lowerUrl.contains(".m3u8")) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

        val mediaSource = mediaSourceFactory.createMediaSource(mediaItemBuilder.build())
        exoPlayer.stop()
        exoPlayer.setMediaSource(mediaSource)
        exoPlayer.volume = if (_state.value.isMuted) 0f else 1f
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun retry() {
        currentRadio?.let {
            playRadio(it)
            return
        }
        currentChannel?.let {
            playChannel(it)
        }
    }

    fun toggleMute() {
        if (isReleased) return
        val nextMuted = !_state.value.isMuted
        exoPlayer.volume = if (nextMuted) 0f else 1f
        _state.update { it.copy(isMuted = nextMuted) }
    }

    fun togglePlayPause() {
        if (isReleased) return
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            _state.update { it.copy(status = PlaybackStatus.PAUSED, isPlaying = false) }
        } else {
            if (_state.value.status == PlaybackStatus.ERROR) {
                retry()
            } else {
                exoPlayer.playWhenReady = true
                exoPlayer.play()
            }
        }
    }

    fun stopPlayback() {
        if (isReleased) return
        pausedByLifecycle = false
        currentChannel = null
        currentRadio = null
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _state.update {
            it.copy(
                status = PlaybackStatus.IDLE,
                isPlaying = false,
                errorMessage = null,
                errorDetail = null,
                activeChannelId = null,
            )
        }
    }

    fun onHostStop() {
        if (isReleased) return
        if (exoPlayer.playWhenReady || exoPlayer.isPlaying) {
            pausedByLifecycle = true
            exoPlayer.pause()
        }
    }

    fun onHostStart() {
        if (isReleased) return
        if (pausedByLifecycle && (currentChannel != null || currentRadio != null)) {
            pausedByLifecycle = false
            exoPlayer.playWhenReady = true
            exoPlayer.play()
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        exoPlayer.removeListener(playerListener)
        exoPlayer.stop()
        exoPlayer.release()
    }

    private fun buildHttpDataSourceFactory(
        httpReferrer: String?,
        userAgent: String?,
    ): DefaultHttpDataSource.Factory {
        val headers = LinkedHashMap<String, String>()
        httpReferrer?.takeIf { it.isNotBlank() }?.let { referrer ->
            headers["Referer"] = referrer
        }

        val resolvedUserAgent = userAgent?.takeIf { it.isNotBlank() }
            ?: DEFAULT_USER_AGENT

        return DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(CONNECT_TIMEOUT_MS)
            .setReadTimeoutMs(READ_TIMEOUT_MS)
            .setUserAgent(resolvedUserAgent)
            .apply {
                if (headers.isNotEmpty()) {
                    setDefaultRequestProperties(headers)
                }
            }
    }

    private fun mapErrorToTurkish(error: PlaybackException): Pair<String, String> {
        val cause = error.cause
        if (cause is HttpDataSource.InvalidResponseCodeException) {
            val code = cause.responseCode
            val message = when (code) {
                401 -> "Yetkilendirme gerekli (HTTP 401)."
                403 -> "Yayın erişimi engellendi (HTTP 403)."
                404, 410 -> "Yayın bağlantısı bulunamadı (HTTP $code)."
                in 500..599 -> "Yayın sunucusu yanıt vermiyor (HTTP $code)."
                else -> "Yayın sunucusu hata döndürdü (HTTP $code)."
            }
            val detail = when (code) {
                403 -> "Bu yayın bölge kısıtlamalı veya erişime kapatılmış olabilir."
                404, 410 -> "Yayın adresi değişmiş veya geçici olarak kapalı olabilir."
                in 500..599 -> "Sunucu tarafında geçici bir kesinti yaşanıyor."
                else -> "Tekrar deneyebilir veya başka bir yayına geçebilirsiniz."
            }
            return message to detail
        }

        if (cause is SocketTimeoutException ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
        ) {
            return "Bağlantı zaman aşımına uğradı." to
                "Yayın sunucusu beklenen sürede yanıt vermedi."
        }

        if (cause is UnknownHostException ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
        ) {
            return "Yayın sunucusuna bağlanılamadı." to
                "İnternet bağlantınızı kontrol edin veya yayın adresi çevrimdışı olabilir."
        }

        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED ->
                "Şifresiz yayın bağlantısına izin verilmedi." to
                    "HTTP akışı cihaz güvenlik politikası nedeniyle engellendi."
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
                "Yayın formatı çözümlenemedi." to
                    "Akış bağlantısı bozuk veya desteklenmeyen bir yayın biçimi içeriyor."
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED ->
                "Medya çözücü hatası oluştu." to
                    "Cihaz bu yayının video veya ses kodeğini oynatamadı."
            else ->
                "Yayın açılamadı." to
                    "Bağlantı ölü veya geçici olarak kullanılamıyor olabilir (${error.errorCodeName})."
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    }
}
