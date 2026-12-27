package com.safarigroup.mtwara.data.repo

import android.net.Uri
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.safarigroup.mtwara.data.local.MessageDao
import com.safarigroup.mtwara.data.local.MessageEntity
import com.safarigroup.mtwara.data.model.ChatMessage
import com.safarigroup.mtwara.data.model.MessageType
import com.safarigroup.mtwara.data.model.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File

class ChatRepository(
    private val db: FirebaseFirestore,
    private val media: MediaRepository,
    private val cloudinary: CloudinaryRepository,
    private val dao: MessageDao,
    private val scope: CoroutineScope,
) {
    private fun messages(groupId: String) =
        db.collection(GroupRepository.GROUPS).document(groupId).collection(MESSAGES)

    
    fun observeMessages(groupId: String): Flow<List<ChatMessage>> =
        dao.observeGroup(groupId).map { list -> list.map { it.toModel() } }

    
    fun search(groupId: String, query: String): Flow<List<ChatMessage>> =
        dao.search(groupId, query.trim()).map { list -> list.map { it.toModel() } }

    fun syncFromFirestore(groupId: String): Flow<Unit> = callbackFlow {
        val reg = messages(groupId).orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val list = snap.documents.map { MessageEntity.from(it.toMessage(groupId)) }
                    scope.launch { dao.sync(groupId, list) }
                    trySend(Unit)
                }
            }
        awaitClose { reg.remove() }
    }

    suspend fun sendText(groupId: String, sender: UserProfile, text: String) {
        send(groupId, sender, mapOf("type" to MessageType.TEXT.name, "text" to text.trim()), text.trim())
    }

    suspend fun sendImage(groupId: String, sender: UserProfile, uri: Uri) {
        val doc = messages(groupId).document()
        val url = cloudinary.uploadImage(media.compressImage(uri), doc.id)
        send(groupId, sender, mapOf("type" to MessageType.IMAGE.name, "mediaUrl" to url), "Photo", doc.id)
    }

    suspend fun sendVoice(groupId: String, sender: UserProfile, file: File, durationMs: Long) {
        val doc = messages(groupId).document()
        val bytes = file.readBytes()
        require(bytes.size <= MediaRepository.MAX_BYTES) { "Voice message is too long (max about 4 minutes)" }
        val url = cloudinary.uploadAudio(bytes, doc.id)
        send(
            groupId, sender,
            mapOf("type" to MessageType.VOICE.name, "mediaUrl" to url, "durationMs" to durationMs),
            "Voice message", doc.id,
        )
        file.delete()
    }

    suspend fun sendLocation(
        groupId: String, sender: UserProfile, lat: Double, lng: Double, placeId: String?, placeName: String?,
    ) {
        send(
            groupId, sender,
            mapOf(
                "type" to MessageType.LOCATION.name,
                "lat" to lat, "lng" to lng,
                "placeId" to placeId,
                "placeName" to (placeName ?: "${sender.name}'s location"),
            ),
            "Location: ${placeName ?: "shared location"}",
        )
    }

    suspend fun editMessage(groupId: String, messageId: String, newText: String) {
        messages(groupId).document(messageId)
            .update(mapOf("text" to newText.trim(), "edited" to true)).await()
    }

    suspend fun deleteMessage(groupId: String, messageId: String) {
        val mediaUrl = messages(groupId).document(messageId).get().await().getString("mediaUrl")
        if (MediaRepository.isMediaUrl(mediaUrl)) media.delete(groupId, messageId)
        messages(groupId).document(messageId)
            .update(mapOf("deleted" to true, "text" to "", "mediaUrl" to null)).await()
    }

    
    fun markGroupRead(groupId: String, uid: String) {
        db.collection(AuthRepository.USERS).document(uid)
            .collection(AuthRepository.UNREAD).document(groupId)
            .set(mapOf("count" to 0, "updatedAt" to System.currentTimeMillis()), SetOptions.merge())
    }

    fun markSeen(groupId: String, uid: String, messageIds: List<String>) {
        if (messageIds.isEmpty()) return
        markGroupRead(groupId, uid)
        val batch = db.batch()
        messageIds.take(400).forEach { id ->
            batch.update(messages(groupId).document(id), "seenBy", FieldValue.arrayUnion(uid))
        }
        batch.commit()
    }

    private suspend fun send(
        groupId: String,
        sender: UserProfile,
        fields: Map<String, Any?>,
        preview: String,
        id: String? = null,
    ) {
        val doc = if (id != null) messages(groupId).document(id) else messages(groupId).document()
        val data = fields + mapOf(
            "senderId" to sender.uid,
            "senderName" to sender.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "edited" to false,
            "deleted" to false,
            "seenBy" to listOf(sender.uid),
        )
        val groupRef = db.collection(GroupRepository.GROUPS).document(groupId)
        val memberIds = runCatching {
            groupRef.get(Source.CACHE).await().get("memberIds") as? List<String>
        }.getOrNull().orEmpty()
        val batch = db.batch()
        batch.set(doc, data)
        batch.update(
            groupRef,
            mapOf(
                "lastMessage" to "${sender.name}: $preview",
                "lastMessageAt" to System.currentTimeMillis(),
            )
        )
        memberIds.filter { it != sender.uid }.forEach { memberId ->
            batch.set(
                db.collection(AuthRepository.USERS).document(memberId)
                    .collection(AuthRepository.UNREAD).document(groupId),
                mapOf(
                    "count" to FieldValue.increment(1),
                    "updatedAt" to System.currentTimeMillis(),
                    "groupId" to groupId,
                ),
                SetOptions.merge(),
            )
        }
        
        batch.commit()
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toMessage(groupId: String): ChatMessage = ChatMessage(
        id = id,
        groupId = groupId,
        senderId = getString("senderId").orEmpty(),
        senderName = getString("senderName").orEmpty(),
        type = runCatching { MessageType.valueOf(getString("type") ?: "TEXT") }.getOrDefault(MessageType.TEXT),
        text = getString("text").orEmpty(),
        mediaUrl = getString("mediaUrl"),
        durationMs = getLong("durationMs") ?: 0L,
        lat = getDouble("lat"),
        lng = getDouble("lng"),
        placeId = getString("placeId"),
        placeName = getString("placeName"),
        createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: System.currentTimeMillis(),
        edited = getBoolean("edited") ?: false,
        deleted = getBoolean("deleted") ?: false,
        seenBy = (get("seenBy") as? List<String>).orEmpty(),
        pending = metadata.hasPendingWrites(),
    )

    companion object {
        const val MESSAGES = "messages"
    }
}
