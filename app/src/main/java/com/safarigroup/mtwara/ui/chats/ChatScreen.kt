package com.safarigroup.mtwara.ui.chats

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.safarigroup.mtwara.data.model.ChatMessage
import com.safarigroup.mtwara.data.model.MessageType
import com.safarigroup.mtwara.data.model.Role
import com.safarigroup.mtwara.data.model.RouteTarget
import com.safarigroup.mtwara.data.repo.PlaceRepository
import com.safarigroup.mtwara.ui.MainViewModel
import com.safarigroup.mtwara.ui.components.Avatar
import com.safarigroup.mtwara.ui.components.EmptyState
import com.safarigroup.mtwara.ui.rememberContainer
import com.safarigroup.mtwara.util.AudioRecorder
import com.safarigroup.mtwara.util.TimeFormat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    groupId: String,
    mainVm: MainViewModel,
    onBack: () -> Unit,
    onOpenRoute: (RouteTarget) -> Unit,
    onOpenPlace: (String) -> Unit,
) {
    val c = rememberContainer()
    val context = LocalContext.current
    val vm: ChatViewModel = viewModel(key = groupId) { ChatViewModel(c, groupId) }
    val me by mainVm.profile.collectAsStateWithLifecycle()
    val group by vm.group.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val places by vm.places.collectAsStateWithLifecycle()
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val audio by vm.audioState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var searching by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<ChatMessage?>(null) }
    var viewerUrl by remember { mutableStateOf<String?>(null) }
    var attachMenu by remember { mutableStateOf(false) }
    var placePicker by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var highlightId by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<ChatMessage?>(null) }

    val isGuide = me?.uid != null && me?.uid == group?.guideId || me?.role == Role.GUIDE && me?.uid == group?.guideId
    val items = remember(messages) { buildChatItems(messages.orEmpty()) }
    val firstUnreadId = remember(messages, me?.uid) {
        val myUid = me?.uid ?: return@remember null
        messages.orEmpty().firstOrNull { it.senderId != myUid && myUid !in it.seenBy && !it.deleted && !it.pending }?.id
    }
    val atBottom by remember { derivedStateOf { listState.canScrollForward == false } }

    LaunchedEffect(vm.error) {
        vm.error?.let { snackbar.showSnackbar(it); vm.error = null }
    }
    LaunchedEffect(messages?.size) {
        val list = messages ?: return@LaunchedEffect
        if (list.isNotEmpty() && highlightId == null) listState.animateScrollToItem(items.lastIndex.coerceAtLeast(0))
        me?.uid?.let { vm.markSeen(it, list) }
    }
    LaunchedEffect(me?.uid, groupId) {
        me?.uid?.let { vm.markGroupRead(it) }
    }
    LaunchedEffect(audio.playing) {
        while (audio.playing) { vm.tickAudio(); delay(200) }
    }
    LaunchedEffect(highlightId) {
        if (highlightId != null) { delay(2500); highlightId = null }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) me?.let { vm.sendImage(it, uri) }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        c.locationRepository.refreshPermission()
        if (res.values.any { it }) me?.let { vm.shareMyLocation(it) }
        else scope.launch { snackbar.showSnackbar("Location needed to find your group") }
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) scope.launch { snackbar.showSnackbar("Microphone permission is needed for voice messages") }
        else scope.launch { snackbar.showSnackbar("Hold the mic button to record") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = { if (searching) { searching = false; vm.searchQuery.value = "" } else onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = {
                    if (searching) {
                        TextField(
                            value = query, onValueChange = { vm.searchQuery.value = it },
                            placeholder = { Text("Search messages…") }, singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        val g = group
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { showInfo = true }) {
                            Avatar(g?.name ?: "", groupId, 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(g?.name ?: "Trip group", maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium)
                                val now by produceState(System.currentTimeMillis()) { while (true) { delay(1500); value = System.currentTimeMillis() } }
                                val typing = g?.typing?.filter { (uid, t) -> uid != me?.uid && now - t.at < 6000 }?.values.orEmpty()
                                Text(
                                    if (typing.isNotEmpty()) "${typing.joinToString { it.name.substringBefore(' ') }} typing…"
                                    else "${g?.memberIds?.size ?: 0} members · Code ${g?.code.orEmpty()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (typing.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (searching) {
                        IconButton(onClick = { vm.searchQuery.value = "" }) { Icon(Icons.Default.Close, "Clear") }
                    } else {
                        IconButton(onClick = { searching = true }) { Icon(Icons.Default.Search, "Search chat") }
                        IconButton(onClick = { showInfo = true }) { Icon(Icons.Default.Info, "Group info") }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())
                .background(MaterialTheme.colorScheme.background).imePadding().navigationBarsPadding()
        ) {
            if (searching) {
                SearchResults(query, results) { msg ->
                    searching = false
                    vm.searchQuery.value = ""
                    highlightId = msg.id
                    val index = items.indexOfFirst { it is ChatItem.Msg && it.message.id == msg.id }
                    if (index >= 0) scope.launch { listState.animateScrollToItem(index) }
                }
                return@Column
            }
            Box(Modifier.weight(1f)) {
                if (messages?.isEmpty() == true) {
                    EmptyState(Icons.Default.Forum, "Say jambo! 👋",
                        "Send the first message, share a photo or a meeting point with your trip group.")
                }
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)) {
                    items(items, key = { it.key }) { item ->
                        when (item) {
                            is ChatItem.Day -> DateHeader(item.millis)
                            is ChatItem.Msg -> {
                                val m = item.message
                                val mine = m.senderId == me?.uid
                                Column {
                                    if (m.id == firstUnreadId) UnreadDivider()
                                    MessageBubble(
                                        message = m,
                                        mine = mine,
                                        canDelete = mine || isGuide,
                                        showSender = item.showSender,
                                        mentions = if (m.type == MessageType.TEXT) PlaceRepository.findMentions(m.text, places) else emptyList(),
                                        highlighted = highlightId == m.id,
                                        audio = audio,
                                        onToggleAudio = { vm.toggleAudio(m) },
                                        onCycleAudioSpeed = vm::cycleAudioSpeed,
                                        onOpenImage = { viewerUrl = it },
                                        onRoute = { name, lat, lng, pid -> onOpenRoute(RouteTarget(name, lat, lng, pid)) },
                                        onOpenPlace = onOpenPlace,
                                        onEdit = { editing = m; input = m.text },
                                        onDelete = { confirmDelete = m },
                                    )
                                }
                            }
                        }
                    }
                }
                if (!atBottom) {
                    SmallFloatingActionButton(
                        onClick = { scope.launch { listState.animateScrollToItem(items.lastIndex.coerceAtLeast(0)) } },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, "Jump to latest")
                    }
                }
            }
            vm.failedMedia?.let { pending ->
                Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (pending.imageUri != null) "Photo didn't send" else "Voice message didn't send",
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        TextButton(onClick = vm::retryMedia) {
                            Text("Retry", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        TextButton(onClick = vm::discardMedia) {
                            Text("Discard", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
            UploadingBar(vm.uploading)
            AnimatedVisibility(editing != null) {
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Edit, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Editing: ${editing?.text.orEmpty()}", maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    IconButton(onClick = { editing = null; input = "" }) { Icon(Icons.Default.Close, "Cancel edit") }
                }
            }
            Composer(
                text = input,
                onTextChange = { input = it; me?.let(vm::onTyping) },
                onSend = {
                    val e = editing
                    if (e != null) vm.edit(e.id, input) else me?.let { vm.sendText(it, input) }
                    input = ""; editing = null
                },
                onAttach = { attachMenu = true },
                attachMenu = {
                    DropdownMenu(expanded = attachMenu, onDismissRequest = { attachMenu = false }) {
                        DropdownMenuItem(text = { Text("Photo") }, leadingIcon = { Icon(Icons.Default.Image, null) }, onClick = {
                            attachMenu = false
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        })
                        DropdownMenuItem(text = { Text("My current location") }, leadingIcon = { Icon(Icons.Default.MyLocation, null) }, onClick = {
                            attachMenu = false
                            if (c.locationRepository.hasPermission()) me?.let { vm.shareMyLocation(it) }
                            else locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        })
                        DropdownMenuItem(text = { Text("A place in Mtwara") }, leadingIcon = { Icon(Icons.Default.Place, null) }, onClick = {
                            attachMenu = false; placePicker = true
                        })
                    }
                },
                hasMicPermission = { ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED },
                requestMic = { micPermission.launch(Manifest.permission.RECORD_AUDIO) },
                onVoice = { file, duration -> me?.let { vm.sendVoice(it, file, duration) } },
                onVoiceTooShort = { scope.launch { snackbar.showSnackbar("Hold to record, release to send") } },
                editing = editing != null,
            )
        }
    }

    viewerUrl?.let { ImageViewer(it) { viewerUrl = null } }

    confirmDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete message?") },
            text = { Text("It will be replaced with \"This message was deleted\" for everyone.") },
            confirmButton = { TextButton(onClick = { vm.delete(m.id); confirmDelete = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }

    if (placePicker) {
        AlertDialog(
            onDismissRequest = { placePicker = false },
            title = { Text("Share a meeting point") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(places, key = { it.id }) { p ->
                        ListItem(
                            headlineContent = { Text(p.name) },
                            supportingContent = { Text(p.type.label) },
                            leadingContent = { Icon(Icons.Default.Place, null, tint = MaterialTheme.colorScheme.secondary) },
                            modifier = Modifier.clickable { placePicker = false; me?.let { vm.sharePlace(it, p) } },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { placePicker = false }) { Text("Close") } },
        )
    }

    if (showInfo) {
        val g = group
        val names by produceState(emptyMap<String, String>(), g?.memberIds) { value = vm.memberNames() }
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text(g?.name ?: "Trip group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!g?.description.isNullOrBlank()) Text(g?.description.orEmpty())
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text("Invite code", style = MaterialTheme.typography.labelMedium)
                            Text(g?.code.orEmpty(), style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                    Text("Members", style = MaterialTheme.typography.titleMedium)
                    LazyColumn(Modifier.heightIn(max = 240.dp)) {
                        items(g?.memberIds.orEmpty()) { uid ->
                            val n = names[uid] ?: "…"
                            ListItem(
                                headlineContent = { Text(n) },
                                supportingContent = { if (uid == g?.guideId) Text("Guide") },
                                leadingContent = { Avatar(n, uid, 36.dp) },
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("Close") } },
            dismissButton = {
                if (me?.uid != g?.guideId) OutlinedButton(onClick = { showInfo = false; me?.uid?.let { vm.leave(it, onBack) } }) {
                    Text("Leave group", color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Composable
private fun UnreadDivider() {
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
            Text("New messages", style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp))
        }
    }
}

@Composable
private fun SearchResults(query: String, results: List<ChatMessage>, onClick: (ChatMessage) -> Unit) {
    if (query.isBlank()) {
        EmptyState(Icons.Default.Search, "Search this chat", "Find messages, places and people in this trip's history. Works offline too.")
        return
    }
    if (results.isEmpty()) {
        EmptyState(Icons.Default.Search, "No results", "Nothing matches \"$query\".")
        return
    }
    LazyColumn {
        items(results, key = { it.id }) { m ->
            ListItem(
                headlineContent = { Text(m.senderName) },
                supportingContent = { Text(if (m.type == MessageType.LOCATION) "📍 ${m.placeName}" else m.text, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                trailingContent = { Text("${TimeFormat.dayLabel(m.createdAt)}\n${TimeFormat.time(m.createdAt)}", style = MaterialTheme.typography.labelSmall) },
                leadingContent = { Avatar(m.senderName, m.senderId, 40.dp) },
                modifier = Modifier.clickable { onClick(m) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun Composer(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    attachMenu: @Composable () -> Unit,
    hasMicPermission: () -> Boolean,
    requestMic: () -> Unit,
    onVoice: (java.io.File, Long) -> Unit,
    onVoiceTooShort: () -> Unit,
    editing: Boolean,
) {
    val context = LocalContext.current
    val recorder = remember { AudioRecorder(context) }
    var recording by remember { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }
    var startedAt by remember { mutableLongStateOf(0L) }
    val cancelDistance = with(LocalDensity.current) { 120.dp.toPx() }

    Surface(tonalElevation = 3.dp) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (recording) {
                val pulse by rememberInfiniteTransition(label = "rec").animateFloat(
                    0.3f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "pulse",
                )
                val now by produceState(System.currentTimeMillis(), recording) { while (true) { delay(200); value = System.currentTimeMillis() } }
                Row(Modifier.weight(1f).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).alpha(pulse).background(Color.Red, CircleShape))
                    Spacer(Modifier.width(10.dp))
                    Text(TimeFormat.duration(now - startedAt), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(16.dp))
                    Text(
                        if (cancelling) "Release to cancel" else "◀ Slide to cancel",
                        color = if (cancelling) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Box {
                    IconButton(onClick = onAttach) { Icon(Icons.Default.AddCircle, "Attach", tint = MaterialTheme.colorScheme.primary) }
                    attachMenu()
                }
                TextField(
                    value = text, onValueChange = onTextChange,
                    placeholder = { Text("Message") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 5,
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
            }
            val showSend = text.isNotBlank() || editing
            Surface(
                shape = CircleShape,
                color = if (recording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(if (recording) 60.dp else 50.dp).then(
                    if (showSend) Modifier.clickable(onClick = onSend)
                    else Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            if (!hasMicPermission()) { requestMic(); return@awaitEachGesture }
                            if (!recorder.start()) return@awaitEachGesture
                            recording = true; cancelling = false; startedAt = System.currentTimeMillis()
                            var cancelled = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                cancelling = down.position.x - change.position.x > cancelDistance
                                if (!change.pressed) { cancelled = cancelling; break }
                            }
                            recording = false; cancelling = false
                            if (cancelled) recorder.cancel()
                            else recorder.stop()?.let { (file, duration) -> onVoice(file, duration) } ?: onVoiceTooShort()
                        }
                    }
                ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (showSend) Icons.AutoMirrored.Filled.Send else Icons.Default.Mic,
                        if (showSend) "Send" else "Hold to record voice message",
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

sealed class ChatItem(val key: String) {
    class Day(val millis: Long) : ChatItem("day_$millis")
    class Msg(val message: ChatMessage, val showSender: Boolean) : ChatItem(message.id)
}

private fun buildChatItems(messages: List<ChatMessage>): List<ChatItem> {
    val out = ArrayList<ChatItem>()
    var prev: ChatMessage? = null
    messages.forEach { m ->
        if (prev == null || !TimeFormat.sameDay(prev!!.createdAt, m.createdAt)) {
            out += ChatItem.Day(m.createdAt)
            prev = null
        }
        out += ChatItem.Msg(m, showSender = prev?.senderId != m.senderId)
        prev = m
    }
    return out
}
