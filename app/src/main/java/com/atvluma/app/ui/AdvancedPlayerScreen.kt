package com.atvluma.app.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.net.Uri
import android.media.AudioManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.util.Rational
import android.util.TypedValue
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.CaptionStyleCompat
import com.atvluma.app.data.addons.AddonSubtitleRepository
import com.atvluma.app.data.addons.ExternalSubtitle
import com.atvluma.app.data.addons.AddonDetailRepository
import com.atvluma.app.data.library.LibraryDatabase
import com.atvluma.app.data.library.LibraryEntry
import com.atvluma.app.ui.theme.LumaGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.Locale
import kotlin.math.max

object PlaybackSession {
    @Volatile var player: ExoPlayer? = null
    @Volatile var isInPictureInPicture: Boolean = false
    @Volatile var isPlaying: Boolean = false
}

private data class PlayerTrackChoice(
    val label: String,
    val group: Tracks.Group,
    val trackIndex: Int
)

@OptIn(UnstableApi::class)
@Composable
fun AdvancedPlayerScreen(request: PlaybackRequest, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    val subtitleRepository = remember(context) { AddonSubtitleRepository(context) }
    val detailRepository = remember(context) { AddonDetailRepository(context) }
    val library = remember(context) { LibraryDatabase(context) }
    val scope = rememberCoroutineScope()
    var currentRequest by remember(request) { mutableStateOf(request) }
    val currentRequestState by rememberUpdatedState(currentRequest)
    var showNextEpisode by remember { mutableStateOf(false) }
    var loadingNextEpisode by remember { mutableStateOf(false) }
    var nextEpisodeError by remember { mutableStateOf<String?>(null) }
    val httpFactory = remember(request.requestHeaders) {
        DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setDefaultRequestProperties(request.requestHeaders)
    }
    val exoPlayer = remember(request.streamUrl, request.requestHeaders) {
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(dataSourceFactory)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(request.streamUrl))
                if (request.resumePositionMs > 0L) seekTo(request.resumePositionMs)
                prepare()
                playWhenReady = true
            }
    }
    var playing by remember { mutableStateOf(true) }
    var buffering by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableFloatStateOf(1f) }
    var aspectMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var aspectLabel by remember { mutableStateOf("Ajustar") }
    var audioMenu by remember { mutableStateOf(false) }
    var subtitleMenu by remember { mutableStateOf(false) }
    var speedMenu by remember { mutableStateOf(false) }
    var settingsMenu by remember { mutableStateOf(false) }
    var subtitleSize by remember { mutableFloatStateOf(22f) }
    var subtitleOffsetSeconds by remember { mutableIntStateOf(0) }
    var tracks by remember { mutableStateOf(Tracks.EMPTY) }
    var externalSubtitles by remember { mutableStateOf<List<ExternalSubtitle>>(emptyList()) }
    var selectedExternalSubtitle by remember { mutableStateOf<ExternalSubtitle?>(null) }
    var pendingEmbeddedSubtitleLabel by remember { mutableStateOf<String?>(null) }
    var subtitleLoading by remember { mutableStateOf(true) }
    var subtitleError by remember { mutableStateOf<String?>(null) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableFloatStateOf(0f) }
    var isPip by remember { mutableStateOf(false) }
    var externalSubtitleApplied by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var gestureIndicator by remember { mutableStateOf<String?>(null) }
    var subtitleGold by remember { mutableStateOf(true) }
    val audioManager = remember(context) { context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager }
    val controlsMenuOpen by remember {
        derivedStateOf { audioMenu || subtitleMenu || speedMenu || settingsMenu }
    }
    val focusRequester = remember { FocusRequester() }
    val originalOrientation = remember(activity) { activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    val originalBrightness = remember(activity) { activity?.window?.attributes?.screenBrightness ?: -1f }
    val originalSystemUi = remember(activity) { activity?.window?.decorView?.systemUiVisibility ?: 0 }

    BackHandler(enabled = true) {
        when {
            controlsLocked -> controlsLocked = false
            settingsMenu -> settingsMenu = false
            speedMenu -> speedMenu = false
            subtitleMenu -> subtitleMenu = false
            audioMenu -> audioMenu = false
            else -> onBack()
        }
    }

    DisposableEffect(exoPlayer, activity) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                PlaybackSession.isPlaying = isPlaying
                if (!isPlaying) {
                    val active = currentRequestState
                    val positionNow = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val durationNow = exoPlayer.duration.coerceAtLeast(0L)
                    if (positionNow > 0L && durationNow > 0L) scope.launch {
                        library.saveProgress(progressEntry(active, positionNow, durationNow))
                    }
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                buffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED && (currentRequestState.nextEpisodes.isNotEmpty() || currentRequestState.nextEpisodeId != null)) showNextEpisode = true
                if (playbackState == Player.STATE_READY) {
                    duration = exoPlayer.duration.coerceAtLeast(0L)
                    buffering = false
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playerError = error.message ?: "No se pudo reproducir esta fuente."
            }
            override fun onTracksChanged(currentTracks: Tracks) { tracks = currentTracks }
        }
        exoPlayer.addListener(listener)
        PlaybackSession.player = exoPlayer
        PlaybackSession.isPlaying = exoPlayer.isPlaying
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity?.window?.let { window ->
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowInsetsControllerCompat(window, window.decorView).hide(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
            )
            WindowInsetsControllerCompat(window, window.decorView).systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        onDispose {
            exoPlayer.removeListener(listener)
            if (PlaybackSession.player === exoPlayer) {
                PlaybackSession.player = null
                PlaybackSession.isPlaying = false
            }
            val active = currentRequestState
            val positionNow = exoPlayer.currentPosition.coerceAtLeast(0L)
            val durationNow = exoPlayer.duration.coerceAtLeast(0L)
            if (positionNow > 0L && durationNow > 0L) runCatching {
                library.saveProgressBlocking(progressEntry(active, positionNow, durationNow))
            }
            exoPlayer.release()
            activity?.requestedOrientation = originalOrientation
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.window?.let { window -> window.attributes = window.attributes.apply { screenBrightness = originalBrightness } }
            activity?.window?.decorView?.systemUiVisibility = originalSystemUi
            activity?.let { WindowCompat.setDecorFitsSystemWindows(it.window, true) }
            PlaybackSession.isInPictureInPicture = false
        }
    }

    LaunchedEffect(showControls, playing, controlsMenuOpen, showNextEpisode, isPip, scrubbing) {
        if (!showControls || !playing || controlsMenuOpen || showNextEpisode || isPip || scrubbing) return@LaunchedEffect
        delay(3_000)
        showControls = false
    }

    LaunchedEffect(exoPlayer) {
        while (isActive) {
            if (!scrubbing) position = exoPlayer.currentPosition.coerceAtLeast(0L)
            duration = exoPlayer.duration.takeIf { it > 0L } ?: 0L
            if (duration > 0L && (currentRequestState.nextEpisodes.isNotEmpty() || currentRequestState.nextEpisodeId != null) && position >= (duration * 0.9f).toLong()) showNextEpisode = true
            playing = exoPlayer.isPlaying
            isPip = PlaybackSession.isInPictureInPicture
            delay(400)
        }
    }

    LaunchedEffect(exoPlayer) {
        while (isActive) {
            delay(10_000)
            val active = currentRequestState
            val positionNow = exoPlayer.currentPosition.coerceAtLeast(0L)
            val durationNow = exoPlayer.duration.coerceAtLeast(0L)
            if (positionNow > 0L && durationNow > 0L) {
                runCatching { library.saveProgress(progressEntry(active, positionNow, durationNow)) }
            }
        }
    }

    LaunchedEffect(currentRequest.mediaType, currentRequest.episodeId, currentRequest.mediaId) {
        subtitleLoading = true
        subtitleError = null
        externalSubtitles = runCatching {
            subtitleRepository.load(currentRequest.mediaType, currentRequest.episodeId ?: currentRequest.mediaId)
        }.onFailure { subtitleError = it.message }.getOrDefault(emptyList())
        subtitleLoading = false
    }

    LaunchedEffect(selectedExternalSubtitle, subtitleOffsetSeconds, currentRequest.streamUrl) {
        val selected = selectedExternalSubtitle
        if (selected == null) {
            if (externalSubtitleApplied) {
                val wasPlaying = exoPlayer.isPlaying
                val resumeAt = exoPlayer.currentPosition
                exoPlayer.setMediaItem(MediaItem.fromUri(currentRequest.streamUrl))
                exoPlayer.prepare()
                exoPlayer.seekTo(resumeAt)
                exoPlayer.playWhenReady = wasPlaying
                externalSubtitleApplied = false
            }
            return@LaunchedEffect
        }
        val wasPlaying = exoPlayer.isPlaying
        val resumeAt = exoPlayer.currentPosition
        runCatching {
            val original = subtitleRepository.download(selected)
            val shifted = shiftSubtitleTimestamps(original, subtitleOffsetSeconds * 1000)
            val extension = if (selected.mimeType == "text/vtt") "vtt" else "srt"
            val file = File(context.cacheDir, "luma-subtitle-${selected.hashCode()}-$subtitleOffsetSeconds.$extension")
            file.writeText(shifted, Charsets.UTF_8)
            val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(file))
                .setMimeType(selected.mimeType)
                .setLanguage(selected.language ?: "und")
                .setLabel(selected.label ?: selected.language ?: "Subtítulo")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            val item = MediaItem.Builder().setUri(currentRequest.streamUrl)
                .setSubtitleConfigurations(listOf(subtitleConfig)).build()
            exoPlayer.setMediaItem(item)
            exoPlayer.prepare()
            exoPlayer.seekTo(resumeAt)
            exoPlayer.playWhenReady = wasPlaying
            externalSubtitleApplied = true
        }.onFailure { subtitleError = it.message ?: "No se pudo cargar el subtítulo." }
    }

    LaunchedEffect(tracks, pendingEmbeddedSubtitleLabel) {
        val label = pendingEmbeddedSubtitleLabel ?: return@LaunchedEffect
        val choice = trackChoices(tracks, C.TRACK_TYPE_TEXT).firstOrNull { it.label == label }
        if (choice != null) {
            selectTrack(exoPlayer, choice, C.TRACK_TYPE_TEXT)
            pendingEmbeddedSubtitleLabel = null
        }
    }

    val audioChoices = remember(tracks) { trackChoices(tracks, C.TRACK_TYPE_AUDIO) }
    val textChoices = remember(tracks) { trackChoices(tracks, C.TRACK_TYPE_TEXT) }

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .focusRequester(focusRequester).focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.MediaPlayPause -> { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play(); showControls = true; true }
                    Key.MediaPlay -> { exoPlayer.play(); showControls = true; true }
                    Key.MediaPause -> { exoPlayer.pause(); showControls = true; true }
                    Key.Enter, Key.DirectionCenter -> {
                        if (!showControls) showControls = true
                        else if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        true
                    }
                    Key.DirectionUp -> { showControls = true; audioMenu = true; true }
                    Key.DirectionDown -> { showControls = true; subtitleMenu = true; true }
                    Key.DirectionLeft -> {
                        if (!showControls) showControls = true
                        else exoPlayer.seekTo(max(0L, exoPlayer.currentPosition - 10_000L))
                        true
                    }
                    Key.DirectionRight -> {
                        if (!showControls) showControls = true
                        else exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
                        true
                    }
                    Key.Back, Key.Escape -> {
                        when {
                            controlsLocked -> controlsLocked = false
                            settingsMenu -> settingsMenu = false
                            speedMenu -> speedMenu = false
                            subtitleMenu -> subtitleMenu = false
                            audioMenu -> audioMenu = false
                            else -> onBack()
                        }
                        true
                    }
                    else -> { if (!controlsLocked) showControls = true; false }
                }
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize()
                .pointerInput(controlsLocked) {
                detectTapGestures(
                    onTap = { if (!controlsLocked) showControls = !showControls },
                    onDoubleTap = { offset ->
                        if (!controlsLocked) {
                            val forward = offset.x >= size.width / 2f
                            val target = if (forward) exoPlayer.currentPosition + 10_000L else max(0L, exoPlayer.currentPosition - 10_000L)
                            exoPlayer.seekTo(target)
                            seekFeedback = if (forward) "+10 s" else "−10 s"
                            showControls = true
                            scope.launch { delay(750); seekFeedback = null }
                        }
                    }
                )
            }
                .pointerInput(controlsLocked) {
                var dragAccumulator = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        if (!controlsLocked) {
                            dragAccumulator += dragAmount
                            if (kotlin.math.abs(dragAccumulator) >= 12f) {
                                val increase = dragAccumulator < 0f
                                if (change.position.x < size.width / 2f) {
                                    val attrs = activity?.window?.attributes
                                    if (attrs != null) {
                                        val current = if (attrs.screenBrightness < 0f) 0.5f else attrs.screenBrightness
                                        attrs.screenBrightness = (current + if (increase) 0.035f else -0.035f).coerceIn(0.05f, 1f)
                                        activity.window.attributes = attrs
                                        gestureIndicator = "BRILLO " + (attrs.screenBrightness * 100).toInt() + "%"
                                    }
                                } else {
                                    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    val nextVolume = (currentVolume + if (increase) 1 else -1).coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVolume, 0)
                                    gestureIndicator = "VOLUMEN " + (nextVolume * 100 / maxVolume) + "%"
                                }
                                dragAccumulator = 0f
                                scope.launch { delay(900); gestureIndicator = null }
                            }
                            change.consume()
                        }
                    }
                )
            },
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    player = exoPlayer
                    resizeMode = aspectMode
                    keepScreenOn = true
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = aspectMode
                view.subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleSize)
                view.subtitleView?.setApplyEmbeddedStyles(false)
                view.subtitleView?.setStyle(CaptionStyleCompat(
                    if (subtitleGold) AndroidColor.rgb(243, 210, 138) else AndroidColor.rgb(245, 245, 247),
                    AndroidColor.argb(128, 0, 0, 0), AndroidColor.TRANSPARENT,
                    CaptionStyleCompat.EDGE_TYPE_OUTLINE, AndroidColor.BLACK, null
                ))
            }
        )

        if (!isPip && !PlaybackSession.isInPictureInPicture) {
            seekFeedback?.let { feedback ->
                Surface(Modifier.align(Alignment.Center), color = Color.Black.copy(alpha = .72f), shape = RoundedCornerShape(18.dp)) {
                    Text(feedback, color = LumaGold, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp))
                }
            }
            gestureIndicator?.let { indicator ->
                Surface(Modifier.align(Alignment.Center), color = Color.Black.copy(alpha = .78f), shape = RoundedCornerShape(18.dp)) {
                    Text(indicator, color = LumaGold, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(18.dp))
                }
            }
            if (controlsLocked) {
                IconButton(onClick = { controlsLocked = false; showControls = true }, modifier = Modifier.align(Alignment.TopEnd).padding(18.dp)) {
                    Icon(Icons.Default.LockOpen, "Desbloquear controles", tint = LumaGold)
                }
            }
            if ((showControls || !playing || buffering || controlsMenuOpen) && !controlsLocked) {
            Column(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .20f))) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Volver", tint = Color.White) }
                    Column(Modifier.weight(1f)) {
                        Text(currentRequest.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(request.mediaType.uppercase(Locale.ROOT), color = LumaGold, fontSize = 10.sp)
                    }
                    IconButton(onClick = { controlsLocked = true; showControls = false }) {
                        Icon(Icons.Default.Lock, "Bloquear pantalla", tint = LumaGold)
                    }
                    IconButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val params = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9))
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) params.setAutoEnterEnabled(true)
                            activity?.enterPictureInPictureMode(params.build())
                        }
                    }) { Icon(Icons.Default.PictureInPictureAlt, "Picture in picture", tint = Color.White) }
                    Box {
                        IconButton(onClick = { settingsMenu = true }) { Icon(Icons.Default.Settings, "Ajustes", tint = Color.White) }
                        DropdownMenu(settingsMenu, { settingsMenu = false }) {
                            DropdownMenuItem(text = { Text("Ajustar") }, onClick = { aspectMode = AspectRatioFrameLayout.RESIZE_MODE_FIT; aspectLabel = "Ajustar"; settingsMenu = false })
                            DropdownMenuItem(text = { Text("Rellenar") }, onClick = { aspectMode = AspectRatioFrameLayout.RESIZE_MODE_FILL; aspectLabel = "Rellenar"; settingsMenu = false })
                            DropdownMenuItem(text = { Text("Zoom") }, onClick = { aspectMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM; aspectLabel = "Zoom"; settingsMenu = false })
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (buffering) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally), color = LumaGold)
                playerError?.let { Text(it, color = Color(0xFFFFB4A9), modifier = Modifier.padding(16.dp)) }
                Column(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = .80f)).padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Slider(
                        value = (if (scrubbing) scrubPosition else position.toFloat()).coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
                        onValueChange = { showControls = true; scrubbing = true; scrubPosition = it },
                        onValueChangeFinished = { exoPlayer.seekTo(scrubPosition.toLong()); position = scrubPosition.toLong(); scrubbing = false },
                        valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = LumaGold, activeTrackColor = LumaGold)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(if (scrubbing) scrubPosition.toLong() else position), color = Color.White, fontSize = 11.sp)
                        Text("-${formatTime((duration - if (scrubbing) scrubPosition.toLong() else position).coerceAtLeast(0L))}", color = Color.White, fontSize = 11.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { exoPlayer.seekTo(max(0L, exoPlayer.currentPosition - 10_000L)) }) { Icon(Icons.Default.Replay10, "Retroceder 10 segundos", tint = Color.White) }
                        IconButton(onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }) {
                            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Play/Pause", tint = LumaGold, modifier = Modifier.size(38.dp))
                        }
                        IconButton(onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) }) { Icon(Icons.Default.Forward10, "Adelantar 10 segundos", tint = Color.White) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            TextButton(onClick = { audioMenu = true }) { Text("Audio", color = Color.White) }
                            DropdownMenu(audioMenu, { audioMenu = false }) {
                                if (audioChoices.isEmpty()) DropdownMenuItem(text = { Text("Sin pistas alternativas") }, onClick = { audioMenu = false })
                                audioChoices.forEach { choice ->
                                    DropdownMenuItem(text = { Text(choice.label) }, onClick = { selectTrack(exoPlayer, choice, C.TRACK_TYPE_AUDIO); audioMenu = false })
                                }
                            }
                        }
                        Box {
                            TextButton(onClick = { subtitleMenu = true }) { Text("Subtítulos", color = Color.White) }
                            DropdownMenu(subtitleMenu, { subtitleMenu = false }) {
                                DropdownMenuItem(text = { Text("Desactivados") }, onClick = {
                                    pendingEmbeddedSubtitleLabel = null
                                    selectedExternalSubtitle = null
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                        .clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                                    subtitleMenu = false
                                })
                                textChoices.forEach { choice ->
                                    DropdownMenuItem(text = { Text("Integrado · ${choice.label}") }, onClick = {
                                        if (externalSubtitleApplied) pendingEmbeddedSubtitleLabel = choice.label
                                        else selectTrack(exoPlayer, choice, C.TRACK_TYPE_TEXT)
                                        selectedExternalSubtitle = null
                                        subtitleMenu = false
                                    })
                                }
                                if (externalSubtitles.isNotEmpty()) Divider()
                                externalSubtitles.forEach { subtitle ->
                                    DropdownMenuItem(text = { Text("Externo · ${subtitle.label}") }, onClick = {
                                        pendingEmbeddedSubtitleLabel = null
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).build()
                                        selectedExternalSubtitle = subtitle
                                        subtitleMenu = false
                                    })
                                }
                                if (subtitleLoading) DropdownMenuItem(text = { Text("Buscando subtítulos...") }, onClick = { subtitleMenu = false })
                                if (!subtitleError.isNullOrBlank()) DropdownMenuItem(text = { Text("Error: $subtitleError") }, onClick = { subtitleMenu = false })
                            }
                        }
                        Box {
                            TextButton(onClick = { speedMenu = true }) { Text("${speed}x", color = Color.White) }
                            DropdownMenu(speedMenu, { speedMenu = false }) {
                                listOf(.5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { value ->
                                    DropdownMenuItem(text = { Text("${value}x") }, onClick = {
                                        speed = value
                                        exoPlayer.setPlaybackSpeed(value)
                                        speedMenu = false
                                    })
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(aspectLabel, color = Color.LightGray, fontSize = 10.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { subtitleGold = !subtitleGold }) { Text(if (subtitleGold) "Dorado" else "Blanco", color = if (subtitleGold) LumaGold else Color.White, fontSize = 10.sp) }
                            Text("Subtítulos", color = Color.LightGray, fontSize = 10.sp)
                            TextButton(onClick = { subtitleOffsetSeconds = (subtitleOffsetSeconds - 1).coerceAtLeast(-30) }) { Text("−", color = Color.White) }
                            Text("${subtitleOffsetSeconds}s", color = LumaGold, fontSize = 11.sp)
                            TextButton(onClick = { subtitleOffsetSeconds = (subtitleOffsetSeconds + 1).coerceAtMost(30) }) { Text("+", color = Color.White) }
                            TextButton(onClick = { subtitleSize = 18f }) { Text("Peq", color = if (subtitleSize == 18f) LumaGold else Color.White, fontSize = 10.sp) }
                            TextButton(onClick = { subtitleSize = 22f }) { Text("Normal", color = if (subtitleSize == 22f) LumaGold else Color.White, fontSize = 10.sp) }
                            TextButton(onClick = { subtitleSize = 28f }) { Text("Grande", color = if (subtitleSize == 28f) LumaGold else Color.White, fontSize = 10.sp) }
                        }
                    }
                }
            }
            }
        }
    }

    if (showNextEpisode && (currentRequest.nextEpisodes.isNotEmpty() || currentRequest.nextEpisodeId != null) && !isPip) {
        Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Bottom) {
            nextEpisodeError?.let { Text(it, color = Color(0xFFFFB4A9), fontSize = 10.sp) }
            Button(
                onClick = {
                    if (!loadingNextEpisode) scope.launch {
                        loadingNextEpisode = true
                        nextEpisodeError = null
                        runCatching {
                            val nextInfo = currentRequest.nextEpisodes.firstOrNull()
                            val nextId = nextInfo?.id ?: currentRequest.nextEpisodeId ?: error("No hay siguiente episodio.")
                            val result = detailRepository.streamResults(currentRequest.mediaType, nextId)
                                .first { batch -> batch.streams.any { !it.url.isNullOrBlank() } }
                            val stream = result.streams.first { !it.url.isNullOrBlank() }
                            val nextUrl = stream.url ?: error("El siguiente episodio no tiene una fuente directa.")
                            val previous = currentRequest
                            val nextRequest = previous.copy(
                                streamUrl = nextUrl,
                                title = currentRequest.nextEpisodeTitle ?: "Siguiente episodio",
                                episodeId = nextId,
                                season = nextInfo?.season,
                                episode = nextInfo?.episode,
                                requestHeaders = playerRequestHeaders(stream.behaviorHints),
                                nextEpisodeId = currentRequest.nextEpisodes.drop(1).firstOrNull()?.id,
                                nextEpisodeTitle = currentRequest.nextEpisodes.drop(1).firstOrNull()?.title,
                                nextEpisodes = currentRequest.nextEpisodes.drop(1),
                                resumePositionMs = 0L
                            )
                            library.deleteProgress(previous.mediaType, previous.mediaId, previous.episodeId)
                            httpFactory.setDefaultRequestProperties(nextRequest.requestHeaders)
                            selectedExternalSubtitle = null
                            pendingEmbeddedSubtitleLabel = null
                            externalSubtitleApplied = false
                            currentRequest = nextRequest
                            exoPlayer.setMediaItem(MediaItem.fromUri(nextUrl))
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                            position = 0L
                            showNextEpisode = false
                        }.onFailure { nextEpisodeError = it.message ?: "No se pudo cargar el siguiente episodio." }
                        loadingNextEpisode = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black),
                enabled = !loadingNextEpisode
            ) {
                if (loadingNextEpisode) CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                else Text("Siguiente episodio  ›", fontWeight = FontWeight.Bold)
            }
        }
    }

    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
}

private fun trackChoices(tracks: Tracks, type: Int): List<PlayerTrackChoice> =
    tracks.groups.flatMap { group ->
        if (group.type != type) emptyList()
        else (0 until group.length).filter { group.isTrackSupported(it) }.map { index ->
            val format = group.getTrackFormat(index)
            val language = format.language?.takeIf { it.isNotBlank() && it != "und" }
            val label = format.label?.takeIf { it.isNotBlank() } ?: language ?: format.sampleMimeType ?: "Pista ${index + 1}"
            PlayerTrackChoice(label, group, index)
        }
    }

private fun selectTrack(exoPlayer: ExoPlayer, choice: PlayerTrackChoice, type: Int) {
    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
        .setTrackTypeDisabled(type, false)
        .setOverrideForType(TrackSelectionOverride(choice.group.mediaTrackGroup, listOf(choice.trackIndex)))
        .build()
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000L
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}

private fun shiftSubtitleTimestamps(source: String, offsetMs: Int): String {
    if (offsetMs == 0) return source
    val pattern = Regex("""(?<!\\d)(?:(\\d{2}):)?(\\d{2}):(\\d{2})([,.])(\\d{3})(?!\\d)""")
    return pattern.replace(source) { match ->
        val hours = match.groupValues[1].takeIf { it.isNotEmpty() }?.toLong() ?: 0L
        val minutes = match.groupValues[2].toLong()
        val seconds = match.groupValues[3].toLong()
        val millis = match.groupValues[5].toLong()
        val total = (hours * 3_600_000L + minutes * 60_000L + seconds * 1_000L + millis + offsetMs).coerceAtLeast(0L)
        val h = total / 3_600_000L
        val m = (total % 3_600_000L) / 60_000L
        val s = (total % 60_000L) / 1_000L
        val ms = total % 1_000L
        if (match.groupValues[1].isNotEmpty() || h > 0) "%02d:%02d:%02d%s%03d".format(h, m, s, match.groupValues[4], ms)
        else "%02d:%02d%s%03d".format(m, s, match.groupValues[4], ms)
    }
}

private fun progressEntry(request: PlaybackRequest, positionMs: Long, durationMs: Long) = LibraryEntry(
    mediaType = request.mediaType,
    mediaId = request.mediaId,
    episodeId = request.episodeId,
    title = request.title,
    poster = request.poster,
    backdrop = request.backdrop,
    streamUrl = request.streamUrl,
    requestHeaders = request.requestHeaders,
    positionMs = positionMs,
    durationMs = durationMs,
    season = request.season,
    episode = request.episode,
    nextEpisodeId = request.nextEpisodeId,
    nextEpisodeTitle = request.nextEpisodeTitle,
    nextEpisodes = request.nextEpisodes,
    updatedAt = System.currentTimeMillis()
)

private fun playerRequestHeaders(hints: org.json.JSONObject): Map<String, String> {
    val result = linkedMapOf<String, String>()
    val proxy = hints.optJSONObject("proxyHeaders")
    listOf(proxy, proxy?.optJSONObject("request"), proxy?.optJSONObject("headers")).forEach { source ->
        if (source != null) {
            val keys = source.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key.equals("User-Agent", true) || key.equals("Referer", true) ||
                    key.equals("Origin", true) || key.equals("Cookie", true)) {
                    source.optString(key).takeIf { it.isNotBlank() }?.let { result[key] = it }
                }
            }
        }
    }
    return result
}
