package com.safarigroup.mtwara.ui.chats

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safarigroup.mtwara.AppContainer
import com.safarigroup.mtwara.data.model.ChatMessage
import com.safarigroup.mtwara.data.model.Place
import com.safarigroup.mtwara.data.model.TripGroup
import com.safarigroup.mtwara.data.model.UserProfile
import com.safarigroup.mtwara.data.repo.MediaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)
class ChatViewModel(private val c: AppContainer, val groupId: String) : ViewModel() {

    val group: StateFlow<TripGroup?> = c.groupRepository.observeGroup(groupId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val messages: StateFlow<List<ChatMessage>?> = c.chatRepository.observeMessages(groupId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val places: StateFlow<List<Place>> = c.placeRepository.observePlaces()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val searchQuery = MutableStateFlow("")
    val searchResults: StateFlow<List<ChatMessage>> = searchQuery.debounce(200)
        .flatMapLatest { q -> if (q.isBlank()) flowOf(emptyList()) else c.chatRepository.search(groupId, q) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val audioState = c.audioPlayer.state

    var uploading by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)

    data class PendingMedia(
        val sender: UserProfile,
        val imageUri: Uri? = null,
        val voiceFile: File? = null,
        val voiceDurationMs: Long = 0,
    )
    var failedMedia by mutableStateOf<PendingMedia?>(null)
        private set

    private var typingJob: Job? = null
    private var lastTypingSent = 0L

    init {
        c.chatRepository.syncFromFirestore(groupId).launchIn(viewModelScope)
    }

    fun sendText(me: UserProfile, text: String) {
        if (text.isBlank()) return
        stopTyping(me)
        viewModelScope.launch { runCatching { c.chatRepository.sendText(groupId, me, text) }.onFailure(::fail) }
    }

    fun edit(messageId: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch { runCatching { c.chatRepository.editMessage(groupId, messageId, text) }.onFailure(::fail) }
    }

    fun delete(messageId: String) {
        viewModelScope.launch { runCatching { c.chatRepository.deleteMessage(groupId, messageId) }.onFailure(::fail) }
    }

    fun sendImage(me: UserProfile, uri: Uri) {
        failedMedia = null
        uploading = "Sending photo…"
        viewModelScope.launch {
            runCatching { c.chatRepository.sendImage(groupId, me, uri) }
                .onFailure {
                    failedMedia = PendingMedia(me, imageUri = uri)
                    fail(it)
                }
            uploading = null
        }
    }

    fun sendVoice(me: UserProfile, file: File, durationMs: Long) {
        failedMedia = null
        uploading = "Sending voice message…"
        viewModelScope.launch {
            runCatching { c.chatRepository.sendVoice(groupId, me, file, durationMs) }
                .onFailure {
                    failedMedia = PendingMedia(me, voiceFile = file, voiceDurationMs = durationMs)
                    fail(it)
                }
            uploading = null
        }
    }

    fun retryMedia() {
        val pending = failedMedia ?: return
        failedMedia = null
        when {
            pending.imageUri != null -> sendImage(pending.sender, pending.imageUri)
            pending.voiceFile != null -> sendVoice(pending.sender, pending.voiceFile, pending.voiceDurationMs)
        }
    }

    fun discardMedia() {
        failedMedia?.voiceFile?.delete()
        failedMedia = null
    }

    fun markGroupRead(uid: String) = c.chatRepository.markGroupRead(groupId, uid)

    fun shareMyLocation(me: UserProfile) {
        viewModelScope.launch {
            val loc = c.locationRepository.currentLocation()
            if (loc == null) {
                error = "Location needed to find your group"
                return@launch
            }
            runCatching { c.chatRepository.sendLocation(groupId, me, loc.lat, loc.lng, null, "${me.name}'s live position") }
                .onFailure(::fail)
        }
    }

    fun sharePlace(me: UserProfile, place: Place) {
        viewModelScope.launch {
            runCatching { c.chatRepository.sendLocation(groupId, me, place.lat, place.lng, place.id, place.name) }
                .onFailure(::fail)
        }
    }

    fun markSeen(me: String, list: List<ChatMessage>) {
        val unseen = list.filter { it.senderId != me && me !in it.seenBy && !it.pending }.map { it.id }
        c.chatRepository.markSeen(groupId, me, unseen)
    }

    fun onTyping(me: UserProfile) {
        val now = System.currentTimeMillis()
        if (now - lastTypingSent > 3000) {
            lastTypingSent = now
            runCatching { c.groupRepository.setTyping(groupId, me.uid, me.name, true) }
        }
        typingJob?.cancel()
        typingJob = viewModelScope.launch {
            delay(4000)
            stopTyping(me)
        }
    }

    private fun stopTyping(me: UserProfile) {
        typingJob?.cancel()
        if (lastTypingSent != 0L) {
            lastTypingSent = 0L
            runCatching { c.groupRepository.setTyping(groupId, me.uid, me.name, false) }
        }
    }

    fun toggleAudio(message: ChatMessage) {
        val url = message.mediaUrl ?: return
        if (!MediaRepository.isMediaUrl(url)) return c.audioPlayer.toggle(message.id, url)
        viewModelScope.launch {
            runCatching { c.mediaRepository.file(url) }
                .onSuccess { c.audioPlayer.toggle(message.id, it.absolutePath) }
                .onFailure(::fail)
        }
    }

    fun tickAudio() = c.audioPlayer.tick()

    fun cycleAudioSpeed() = c.audioPlayer.cycleSpeed()

    fun leave(me: String, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { c.groupRepository.leaveGroup(groupId, me) }.onSuccess { onDone() }.onFailure(::fail)
        }
    }

    suspend fun memberNames(): Map<String, String> =
        runCatching { c.authRepository.namesFor(group.value?.memberIds.orEmpty()) }.getOrDefault(emptyMap())

    private fun fail(t: Throwable) {
        error = t.localizedMessage ?: "Something went wrong"
    }

    override fun onCleared() {
        c.audioPlayer.stop()
    }
}
