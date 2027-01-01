package com.minusplayer.app.ui

import android.app.Activity
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

@Composable
fun PlayerScreen(
    player: Player?,
    modifier: Modifier = Modifier,
    onToggleFullscreen: () -> Unit = {},
    onExitFullscreen: () -> Unit = {},
    onOpenSubtitleFile: () -> Unit = {}
) {
    val context = LocalContext.current
    var position by remember(player) { mutableLongStateOf(player?.currentPosition ?: 0L) }
    var duration by remember(player) { mutableLongStateOf(player?.duration ?: 0L) }
    var bufferedPosition by remember(player) { mutableLongStateOf(player?.bufferedPosition ?: 0L) }
    var isPlaying by remember(player) { mutableStateOf(player?.isPlaying == true) }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var menuExpanded by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var volume by remember(player) { mutableFloatStateOf(player?.volume ?: 1f) }
    var playbackError by remember(player) { mutableStateOf<androidx.media3.common.PlaybackException?>(null) }
    var currentTracks by remember(player) { mutableStateOf(player?.currentTracks) }
    var audioDialog by remember { mutableStateOf(false) }
    var subtitleDialog by remember { mutableStateOf(false) }
    var resizeMode by rememberSaveable { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var subtitleOffsetMs by remember(player) { mutableLongStateOf(0L) }
    var brightnessOverride by remember { mutableStateOf<Float?>(null) }
    var levelIndicatorText by remember { mutableStateOf<String?>(null) }

    val focusRequester = remember { FocusRequester() }

    fun wakeControls() {
        controlsVisible = true
        interactionTick++
    }

    DisposableEffect(player) {
        if (player == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onTracksChanged(tracks: Tracks) {
                    currentTracks = tracks
                }

                override fun onEvents(player: Player, events: Player.Events) {
                    position = player.currentPosition.coerceAtLeast(0L)
                    duration = player.duration.coerceAtLeast(0L)
                    bufferedPosition = player.bufferedPosition.coerceAtLeast(0L)
                    isPlaying = player.isPlaying
                    volume = player.volume
                    currentTracks = player.currentTracks
                    if (events.contains(Player.EVENT_PLAYER_ERROR)) {
                        playbackError = player.playerError
                    } else if (player.playerError == null) {
                        playbackError = null
                    }
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                brightnessOverride?.let {
                    val activity = context as? Activity
                    activity?.window?.let { window ->
                        val lp = window.attributes
                        lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                        window.attributes = lp
                    }
                }
            }
        }
    }

    LaunchedEffect(player) {
        while (player != null) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            bufferedPosition = player.bufferedPosition.coerceAtLeast(0L)
            isPlaying = player.isPlaying
            volume = player.volume
            currentTracks = player.currentTracks
            playbackError = player.playerError
            delay(250L)
        }
    }

    LaunchedEffect(levelIndicatorText) {
        if (levelIndicatorText != null) {
            delay(1500L)
            levelIndicatorText = null
        }
    }

    LaunchedEffect(player, isPlaying, interactionTick) {
        if (player != null && isPlaying && playbackError == null && !audioDialog && !subtitleDialog) {
            delay(3000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val hasAudioTracks = currentTracks?.groups?.any { it.type == C.TRACK_TYPE_AUDIO } == true
    val hasSubtitleTracks = currentTracks?.groups?.any { it.type == C.TRACK_TYPE_TEXT } == true

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .pointerInput(player, audioDialog, subtitleDialog, menuExpanded) {
                if (player == null || audioDialog || subtitleDialog || menuExpanded) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Move) {
                            wakeControls()
                        }
                        if (event.type == PointerEventType.Press &&
                            event.buttons.isSecondaryPressed
                        ) {
                            menuExpanded = true
                            wakeControls()
                        }
                        if (event.type == PointerEventType.Scroll) {
                            val change = event.changes.firstOrNull() ?: continue
                            val scrollDelta = change.scrollDelta
                            if (scrollDelta.y != 0f) {
                                val positionX = change.position.x
                                val isLeftHalf = positionX < (size.width / 2f)
                                if (isLeftHalf) {
                                    val delta = if (scrollDelta.y < 0f) 0.05f else -0.05f
                                    val newVol = (player.volume + delta).coerceIn(0f, 1f)
                                    player.volume = newVol
                                    volume = newVol
                                    levelIndicatorText = "Volume: ${(newVol * 100).toInt()}%"
                                } else {
                                    val activity = context as? Activity
                                    activity?.window?.let { window ->
                                        val lp = window.attributes
                                        val currentBrightness = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                        val delta = if (scrollDelta.y < 0f) 0.05f else -0.05f
                                        val newBrightness = (currentBrightness + delta).coerceIn(0.01f, 1f)
                                        lp.screenBrightness = newBrightness
                                        window.attributes = lp
                                        brightnessOverride = newBrightness
                                        levelIndicatorText = "Brightness: ${(newBrightness * 100).toInt()}%"
                                    }
                                }
                                change.consume()
                                wakeControls()
                            }
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { wakeControls() },
                    onDoubleTap = {
                        onToggleFullscreen()
                        wakeControls()
                    },
                )
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || player == null) return@onPreviewKeyEvent false

                when (event.key) {
                    Key.Spacebar -> {
                        if (!event.isCtrlPressed && !event.isAltPressed) {
                            if (player.isPlaying) player.pause() else player.play()
                            wakeControls()
                            true
                        } else false
                    }
                    Key.DirectionLeft -> {
                        player.seekTo((player.currentPosition - 5000L).coerceAtLeast(0L))
                        wakeControls()
                        true
                    }
                    Key.DirectionRight -> {
                        player.seekTo(player.currentPosition + 5000L)
                        wakeControls()
                        true
                    }
                    Key.DirectionUp -> {
                        player.volume = (player.volume + 0.05f).coerceAtMost(1f)
                        volume = player.volume
                        wakeControls()
                        true
                    }
                    Key.DirectionDown -> {
                        player.volume = (player.volume - 0.05f).coerceAtLeast(0f)
                        volume = player.volume
                        wakeControls()
                        true
                    }
                    Key.PageUp -> {
                        player.volume = (player.volume + 0.10f).coerceAtMost(1f)
                        volume = player.volume
                        wakeControls()
                        true
                    }
                    Key.PageDown -> {
                        player.volume = (player.volume - 0.10f).coerceAtLeast(0f)
                        volume = player.volume
                        wakeControls()
                        true
                    }
                    Key.J -> {
                        player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                        wakeControls()
                        true
                    }
                    Key.K -> {
                        if (player.isPlaying) player.pause() else player.play()
                        wakeControls()
                        true
                    }
                    Key.L -> {
                        player.seekTo(player.currentPosition + 10_000L)
                        wakeControls()
                        true
                    }
                    Key.Home -> {
                        player.seekTo(0L)
                        wakeControls()
                        true
                    }
                    Key.End -> {
                        if (player.duration > 0L) player.seekTo(player.duration)
                        wakeControls()
                        true
                    }
                    Key.LeftBracket -> {
                        player.setPlaybackSpeed((player.playbackParameters.speed - 0.1f).coerceAtLeast(0.25f))
                        wakeControls()
                        true
                    }
                    Key.RightBracket -> {
                        player.setPlaybackSpeed((player.playbackParameters.speed + 0.1f).coerceAtMost(3f))
                        wakeControls()
                        true
                    }
                    Key.Escape -> {
                        onExitFullscreen()
                        wakeControls()
                        true
                    }
                    Key.M -> {
                        player.volume = if (player.volume == 0f) 1f else 0f
                        volume = player.volume
                        wakeControls()
                        true
                    }
                    Key.F -> {
                        onToggleFullscreen()
                        wakeControls()
                        true
                    }
                    Key.F11 -> {
                        onToggleFullscreen()
                        wakeControls()
                        true
                    }
                    Key.Enter -> {
                        if (event.isAltPressed) {
                            onToggleFullscreen()
                            wakeControls()
                            true
                        } else false
                    }
                    Key.Menu -> {
                        menuExpanded = true
                        wakeControls()
                        true
                    }
                    else -> false
                }
            }
    ) {
        if (player == null) {
            Text(
                "Open a video to start playback",
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(player) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            val originalSpeed = player.playbackParameters.speed
                            player.setPlaybackSpeed(2f)
                            wakeControls()
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                player.setPlaybackSpeed(originalSpeed)
                            }
                        }
                    },
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        useController = false
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    }
                },
                update = { view ->
                    view.player = player
                    view.resizeMode = resizeMode
                }
            )
        }

        levelIndicatorText?.let { text ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp),
                color = Color(0xCC000000),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = text,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (playbackError != null && player != null) {
            PlaybackErrorOverlay(
                error = playbackError!!,
                onRetry = {
                    playbackError = null
                    player.prepare()
                    player.play()
                    wakeControls()
                },
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (controlsVisible && player != null && playbackError == null) {
            PlayerOverlayControls(
                player = player,
                position = position,
                duration = duration,
                bufferedPosition = bufferedPosition,
                volume = volume,
                resizeMode = resizeMode,
                onInteraction = ::wakeControls,
                onVolumeChanged = {
                    player.volume = it
                    volume = it
                },
                onResizeModeChanged = { resizeMode = it },
                onToggleFullscreen = onToggleFullscreen,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        if (player != null) {
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (isPlaying) "Pause" else "Play") },
                    leadingIcon = {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        if (isPlaying) player.pause() else player.play()
                        menuExpanded = false
                        wakeControls()
                    }
                )
                if (hasAudioTracks) {
                    DropdownMenuItem(
                        text = { Text("Audio track") },
                        leadingIcon = { Icon(Icons.Default.Audiotrack, null) },
                        onClick = {
                            menuExpanded = false
                            audioDialog = true
                            wakeControls()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Load subtitle file") },
                    leadingIcon = { Icon(Icons.Default.ClosedCaption, null) },
                    onClick = {
                        menuExpanded = false
                        onOpenSubtitleFile()
                        wakeControls()
                    }
                )
                if (hasSubtitleTracks) {
                    DropdownMenuItem(
                        text = { Text("Subtitles") },
                        leadingIcon = { Icon(Icons.Default.ClosedCaption, null) },
                        onClick = {
                            menuExpanded = false
                            subtitleDialog = true
                            wakeControls()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Speed 1.0×") },
                    onClick = {
                        player.setPlaybackSpeed(1f)
                        menuExpanded = false
                        wakeControls()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Speed 1.5×") },
                    onClick = {
                        player.setPlaybackSpeed(1.5f)
                        menuExpanded = false
                        wakeControls()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Speed 2.0×") },
                    onClick = {
                        player.setPlaybackSpeed(2f)
                        menuExpanded = false
                        wakeControls()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (volume == 0f) "Unmute" else "Mute") },
                    leadingIcon = {
                        Icon(
                            if (volume == 0f) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        player.volume = if (player.volume == 0f) 1f else 0f
                        volume = player.volume
                        menuExpanded = false
                        wakeControls()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Fullscreen") },
                    leadingIcon = {
                        Icon(Icons.Default.Fullscreen, contentDescription = null)
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFullscreen()
                        wakeControls()
                    }
                )
            }
        }

        if (audioDialog && player != null) {
            TrackPickerDialog(
                title = "Audio track",
                type = C.TRACK_TYPE_AUDIO,
                tracks = currentTracks ?: Tracks.EMPTY,
                allowOff = false,
                subtitleOffsetMs = subtitleOffsetMs,
                onDismiss = { audioDialog = false },
                onSelect = { group, index ->
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index))
                        .build()
                    audioDialog = false
                    wakeControls()
                },
                onUpdateSubtitleOffset = {}
            )
        }


        if (subtitleDialog && player != null) {
            TrackPickerDialog(
                title = "Subtitles",
                type = C.TRACK_TYPE_TEXT,
                tracks = currentTracks ?: Tracks.EMPTY,
                allowOff = true,
                subtitleOffsetMs = subtitleOffsetMs,
                onDismiss = { subtitleDialog = false },
                onOff = {
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                    subtitleDialog = false
                    wakeControls()
                },
                onSelect = { group, index ->
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index))
                        .build()
                    subtitleDialog = false
                    wakeControls()
                },
                onUpdateSubtitleOffset = { newOffset ->
                    subtitleOffsetMs = newOffset
                    val current = player.currentMediaItem ?: return@TrackPickerDialog
                    val localConfig = current.localConfiguration ?: return@TrackPickerDialog
                    val offsetUs = newOffset * 1000L
                    val updatedSubtitles = localConfig.subtitleConfigurations.map { subConfig ->
                        subConfig.buildUpon()
                            .setStartOffsetUs(offsetUs)
                            .build()
                    }
                    val updated = current.buildUpon()
                        .setSubtitleConfigurations(updatedSubtitles)
                        .build()
                    val position = player.currentPosition.coerceAtLeast(0L)
                    val wasPlaying = player.playWhenReady
                    player.setMediaItem(updated, position)
                    player.prepare()
                    player.playWhenReady = wasPlaying
                    if (wasPlaying) player.play()
                }
            )
        }
    }
}

private data class TrackChoice(
    val group: Tracks.Group,
    val index: Int,
    val format: Format
)

@Composable
private fun TrackPickerDialog(
    title: String,
    type: @C.TrackType Int,
    tracks: Tracks,
    allowOff: Boolean,
    subtitleOffsetMs: Long,
    onDismiss: () -> Unit,
    onOff: () -> Unit = {},
    onSelect: (Tracks.Group, Int) -> Unit,
    onUpdateSubtitleOffset: (Long) -> Unit
) {
    val choices = buildList {
        tracks.groups
            .filter { it.type == type }
            .forEach { group ->
                for (index in 0 until group.length) {
                    if (group.isTrackSupported(index)) {
                        add(TrackChoice(group, index, group.getTrackFormat(index)))
                    }
                }
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            ) {
                if (type == C.TRACK_TYPE_TEXT) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Delay: ${subtitleOffsetMs}ms",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                TextButton(onClick = { onUpdateSubtitleOffset(subtitleOffsetMs - 500L) }) { Text("-500") }
                                TextButton(onClick = { onUpdateSubtitleOffset(subtitleOffsetMs - 100L) }) { Text("-100") }
                                TextButton(onClick = { onUpdateSubtitleOffset(0L) }) { Text("Reset") }
                                TextButton(onClick = { onUpdateSubtitleOffset(subtitleOffsetMs + 100L) }) { Text("+100") }
                                TextButton(onClick = { onUpdateSubtitleOffset(subtitleOffsetMs + 500L) }) { Text("+500") }
                            }
                        }
                    }
                }

                if (allowOff) {
                    item {
                        TextButton(
                            onClick = onOff,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Off", modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                items(choices) { choice ->
                    TextButton(
                        onClick = { onSelect(choice.group, choice.index) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(
                                trackLabel(choice.format),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2
                            )
                            if (choice.group.isTrackSelected(choice.index)) {
                                Text(
                                    "Currently selected",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                if (choices.isEmpty() && type != C.TRACK_TYPE_TEXT) {
                    item { Text("No supported tracks found.") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

private fun trackLabel(format: Format): String {
    val language = format.language
        ?.takeIf { it.isNotBlank() && !it.equals("und", ignoreCase = true) }
        ?.let { "[$it] " }
        .orEmpty()
    val label = format.label?.takeIf { it.isNotBlank() }
    val codec = format.sampleMimeType
        ?.substringAfterLast('/')
        ?.uppercase()
    val channels = if (format.channelCount > 0) " • ${format.channelCount}ch" else ""
    return listOfNotNull(
        language + (label ?: codec ?: "Track"),
        if (label != null && codec != null) codec else null
    ).joinToString(" • ") + channels
}

@Composable
private fun PlaybackErrorOverlay(
    error: androidx.media3.common.PlaybackException,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.padding(24.dp),
        color = Color(0xEE111111),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Playback failed",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.size(8.dp))
            Text(
                playbackErrorMessage(error),
                color = Color.LightGray,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.size(16.dp))
            Button(onClick = onRetry) {
                Text("Retry")
            }
        }
    }
}

private fun playbackErrorMessage(error: androidx.media3.common.PlaybackException): String =
    when (error.errorCode) {
        androidx.media3.common.PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ->
            "The device could not initialize a decoder for this media."
        androidx.media3.common.PlaybackException.ERROR_CODE_DECODING_FAILED ->
            "The media decoder failed while playing this file."
        androidx.media3.common.PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ->
            "The media container appears to be invalid or unsupported."
        androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
            "The media file could not be found."
        else ->
            error.message?.takeIf { it.isNotBlank() } ?: "The media could not be played."
    }

@Composable
private fun PlayerOverlayControls(
    player: Player,
    position: Long,
    duration: Long,
    bufferedPosition: Long,
    volume: Float,
    resizeMode: Int,
    onInteraction: () -> Unit,
    onVolumeChanged: (Float) -> Unit,
    onResizeModeChanged: (Int) -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    var scrubPosition by remember(player) { mutableFloatStateOf(position.toFloat()) }
    var scrubbing by remember(player) { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        color = Color(0xE6111111),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    formatTime(if (scrubbing) scrubPosition.toLong() else position),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    if (duration > 0) {
                        LinearProgressIndicator(
                            progress = { (bufferedPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Slider(
                            value = position.toFloat().coerceIn(0f, duration.toFloat()),
                            onValueChange = {
                                scrubbing = true
                                scrubPosition = it
                                onInteraction()
                            },
                            onValueChangeFinished = {
                                player.seekTo(scrubPosition.toLong())
                                scrubbing = false
                                onInteraction()
                            },
                            valueRange = 0f..duration.toFloat(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.Transparent
                            )
                        )
                    } else {
                        Slider(
                            value = 0f,
                            onValueChange = {},
                            valueRange = 0f..1f,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false
                        )
                    }
                }

                Text(
                    formatTime(duration),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    player.seekToPreviousMediaItem()
                    onInteraction()
                }) {
                    Icon(Icons.Default.SkipPrevious, "Previous", tint = Color.White)
                }
                IconButton(onClick = {
                    if (player.isPlaying) player.pause() else player.play()
                    onInteraction()
                }) {
                    Icon(
                        if (player.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        "Play/Pause",
                        tint = Color.White
                    )
                }
                IconButton(onClick = {
                    player.seekToNextMediaItem()
                    onInteraction()
                }) {
                    Icon(Icons.Default.SkipNext, "Next", tint = Color.White)
                }

                Spacer(Modifier.weight(1f))

                val resizeModeLabel = when (resizeMode) {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT -> "Fit"
                    AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Fill"
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Crop"
                    else -> "Fit"
                }
                TextButton(onClick = {
                    val nextMode = when (resizeMode) {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    onResizeModeChanged(nextMode)
                    onInteraction()
                }) {
                    Text(resizeModeLabel, color = Color.White, style = MaterialTheme.typography.labelMedium)
                }

                IconButton(onClick = {
                    onVolumeChanged((volume - 0.1f).coerceAtLeast(0f))
                    onInteraction()
                }) {
                    Icon(Icons.Default.VolumeDown, "Volume down", tint = Color.White)
                }
                Text(
                    "${(volume * 100).toInt()}%",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
                IconButton(onClick = {
                    onVolumeChanged((volume + 0.1f).coerceAtMost(1f))
                    onInteraction()
                }) {
                    Icon(Icons.Default.VolumeUp, "Volume up", tint = Color.White)
                }
                IconButton(onClick = {
                    onToggleFullscreen()
                    onInteraction()
                }) {
                    Icon(Icons.Default.Fullscreen, "Fullscreen", tint = Color.White)
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms < 0L) return "00:00"
    val totalSeconds = ms / 1000L
    val seconds = totalSeconds % 60L
    val minutes = (totalSeconds / 60L) % 60L
    val hours = totalSeconds / 3600L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
