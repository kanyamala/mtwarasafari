package com.safarigroup.mtwara.ui.chats

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.safarigroup.mtwara.data.model.ChatMessage
import com.safarigroup.mtwara.data.model.MessageType
import com.safarigroup.mtwara.data.model.Place
import com.safarigroup.mtwara.ui.theme.avatarColor
import com.safarigroup.mtwara.util.AudioPlayer
import com.safarigroup.mtwara.util.TimeFormat

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    message: ChatMessage,
    mine: Boolean,
    canDelete: Boolean,
    showSender: Boolean,
    mentions: List<Place>,
    highlighted: Boolean,
    audio: AudioPlayer.State,
    onToggleAudio: () -> Unit,
    onCycleAudioSpeed: () -> Unit,
    onOpenImage: (String) -> Unit,
    onRoute: (name: String, lat: Double, lng: Double, placeId: String?) -> Unit,
    onOpenPlace: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val bg = when {
        highlighted -> MaterialTheme.colorScheme.secondaryContainer
        mine -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val fg = if (mine && !highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(
        topStart = 18.dp, topEnd = 18.dp,
        bottomStart = if (mine) 18.dp else 4.dp, bottomEnd = if (mine) 4.dp else 18.dp,
    )

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Box {
            Surface(
                color = bg, shape = shape, shadowElevation = 1.dp,
                modifier = Modifier.widthIn(max = 300.dp).combinedClickable(
                    onClick = { if (message.type == MessageType.IMAGE && message.mediaUrl != null) onOpenImage(message.mediaUrl) },
                    onLongClick = {
                        if (!message.deleted) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menu = true
                        }
                    },
                ),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (showSender && !mine) {
                        Text(message.senderName, color = avatarColor(message.senderId),
                            style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(2.dp))
                    }
                    if (message.deleted) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Block, null, Modifier.size(16.dp), tint = fg.copy(alpha = 0.6f))
                            Spacer(Modifier.width(6.dp))
                            Text("This message was deleted", color = fg.copy(alpha = 0.7f), fontStyle = FontStyle.Italic)
                        }
                    } else when (message.type) {
                        MessageType.TEXT -> {
                            Text(highlightMentions(message.text, mentions, fg), color = fg, style = MaterialTheme.typography.bodyLarge)
                            mentions.forEach { place ->
                                AssistChip(
                                    onClick = { onRoute(place.name, place.lat, place.lng, place.id) },
                                    label = { Text("${place.name} · Route") },
                                    leadingIcon = { Icon(Icons.Default.Directions, null, Modifier.size(18.dp)) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (mine) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer,
                                        labelColor = fg, leadingIconContentColor = fg,
                                    ),
                                    border = null,
                                )
                            }
                        }
                        MessageType.IMAGE -> AsyncImage(
                            model = message.mediaUrl, contentDescription = "Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.sizeIn(minWidth = 200.dp).width(240.dp).height(240.dp)
                                .clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.1f)),
                        )
                        MessageType.VOICE -> VoiceContent(message, audio, fg, onToggleAudio, onCycleAudioSpeed)
                        MessageType.LOCATION -> LocationContent(message, fg, mine, onRoute, onOpenPlace)
                    }
                    Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                        if (message.edited && !message.deleted) {
                            Text("edited · ", style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.7f))
                        }
                        Text(TimeFormat.time(message.createdAt), style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.7f))
                        if (mine) {
                            Spacer(Modifier.width(4.dp))
                            val seen = message.seenBy.any { it != message.senderId }
                            Icon(
                                when {
                                    message.pending -> Icons.Default.Schedule
                                    seen -> Icons.Default.DoneAll
                                    else -> Icons.Default.Done
                                },
                                contentDescription = if (seen) "Seen" else "Sent",
                                modifier = Modifier.size(15.dp),
                                tint = if (seen) Color(0xFF9BE3FF) else fg.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (message.type == MessageType.TEXT) {
                    DropdownMenuItem(text = { Text("Copy") }, leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                        onClick = { clipboard.setText(AnnotatedString(message.text)); menu = false })
                }
                if (mine && message.type == MessageType.TEXT) {
                    DropdownMenuItem(text = { Text("Edit") }, leadingIcon = { Icon(Icons.Default.Edit, null) },
                        onClick = { menu = false; onEdit() })
                }
                if (canDelete) {
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; onDelete() },
                    )
                }
                DropdownMenuItem(text = { Text("Sent ${TimeFormat.dayLabel(message.createdAt)} ${TimeFormat.time(message.createdAt)}") },
                    leadingIcon = { Icon(Icons.Default.Info, null) }, onClick = { menu = false }, enabled = false)
            }
        }
    }
}

private fun highlightMentions(text: String, mentions: List<Place>, color: Color): AnnotatedString {
    if (mentions.isEmpty()) return AnnotatedString(text)
    val keys = mentions.flatMap { listOf(it.name) + it.keywords }.filter { it.length >= 4 }
    val regex = Regex(keys.joinToString("|") { "\\b${Regex.escape(it)}\\b" }, RegexOption.IGNORE_CASE)
    return buildAnnotatedString {
        var last = 0
        regex.findAll(text).forEach { m ->
            append(text.substring(last, m.range.first))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color)) { append(m.value) }
            last = m.range.last + 1
        }
        append(text.substring(last))
    }
}

@Composable
private fun VoiceContent(message: ChatMessage, audio: AudioPlayer.State, fg: Color, onToggle: () -> Unit, onCycleSpeed: () -> Unit) {
    val active = audio.messageId == message.id
    val progress = if (active && audio.durationMs > 0) audio.positionMs / audio.durationMs.toFloat() else 0f
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.width(230.dp)) {
        Surface(shape = CircleShape, color = fg.copy(alpha = 0.15f), modifier = Modifier.size(42.dp)) {
            IconButton(onClick = onToggle) {
                Icon(if (active && audio.playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Play voice message", tint = fg)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Waveform(seed = message.id, progress = progress, color = fg)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (active && audio.positionMs > 0) TimeFormat.duration(audio.positionMs.toLong()) else TimeFormat.duration(message.durationMs),
                    style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.8f),
                )
                Spacer(Modifier.width(6.dp))
                TextButton(onClick = onCycleSpeed) {
                    Text("${audio.speed}x", style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.8f))
                }
            }
        }
    }
}

@Composable
private fun Waveform(seed: String, progress: Float, color: Color) {
    val bars = remember(seed) {
        val rnd = java.util.Random(seed.hashCode().toLong())
        List(28) { 0.25f + rnd.nextFloat() * 0.75f }
    }
    Row(Modifier.height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        bars.forEachIndexed { i, h ->
            val played = i / bars.size.toFloat() <= progress && progress > 0f
            Box(
                Modifier.width(3.dp).fillMaxHeight(h).clip(RoundedCornerShape(2.dp))
                    .background(if (played) color else color.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
private fun LocationContent(
    message: ChatMessage, fg: Color, mine: Boolean,
    onRoute: (String, Double, Double, String?) -> Unit,
    onOpenPlace: (String) -> Unit,
) {
    val lat = message.lat ?: return
    val lng = message.lng ?: return
    val name = message.placeName ?: "Shared location"
    Column(Modifier.width(240.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (mine) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primaryContainer,
        ) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.LocationOn, null, tint = Color.White) }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(name, color = fg, style = MaterialTheme.typography.titleMedium)
                    Text("%.4f, %.4f".format(lat, lng), color = fg.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(onClick = { onRoute(name, lat, lng, message.placeId) }) {
                Icon(Icons.Default.Directions, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Route")
            }
            message.placeId?.let { id ->
                TextButton(onClick = { onOpenPlace(id) }) { Text("Details", color = fg) }
            }
        }
    }
}

@Composable
fun DateHeader(millis: Long) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50)) {
            Text(TimeFormat.dayLabel(millis), style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        }
    }
}

@Composable
fun ImageViewer(url: String, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val state = rememberTransformableState { zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, 5f)
        offset = if (scale == 1f) androidx.compose.ui.geometry.Offset.Zero else offset + pan
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(
                model = url, contentDescription = "Photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().transformable(state).graphicsLayer {
                    scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y
                },
            )
            IconButton(onClick = onDismiss, modifier = Modifier.statusBarsPadding().padding(8.dp)) {
                Icon(Icons.Default.Close, "Close", tint = Color.White)
            }
        }
    }
}

@Composable
fun UploadingBar(text: String?) {
    if (text == null) return
    Column(Modifier.fillMaxWidth()) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
    }
}
