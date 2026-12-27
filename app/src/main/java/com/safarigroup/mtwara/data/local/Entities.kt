package com.safarigroup.mtwara.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.safarigroup.mtwara.data.model.ChatMessage
import com.safarigroup.mtwara.data.model.MessageType
import com.safarigroup.mtwara.data.model.Place
import com.safarigroup.mtwara.data.model.PlaceType

@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val description: String,
    val lat: Double,
    val lng: Double,
    val photoUrl: String,
    val keywords: String,
) {
    fun toModel() = Place(
        id = id,
        name = name,
        type = PlaceType.from(type),
        description = description,
        lat = lat,
        lng = lng,
        photoUrl = photoUrl,
        keywords = keywords.split('|').filter { it.isNotBlank() },
    )

    companion object {
        fun from(p: Place) = PlaceEntity(
            p.id, p.name, p.type.name, p.description, p.lat, p.lng, p.photoUrl, p.keywords.joinToString("|"),
        )
    }
}

@Entity(tableName = "messages", indices = [Index("groupId"), Index("createdAt")])
data class MessageEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val senderId: String,
    val senderName: String,
    val type: String,
    val text: String,
    val mediaUrl: String?,
    val durationMs: Long,
    val lat: Double?,
    val lng: Double?,
    val placeId: String?,
    val placeName: String?,
    val createdAt: Long,
    val edited: Boolean,
    val deleted: Boolean,
    val seenBy: String,
    val pending: Boolean,
) {
    fun toModel() = ChatMessage(
        id = id,
        groupId = groupId,
        senderId = senderId,
        senderName = senderName,
        type = runCatching { MessageType.valueOf(type) }.getOrDefault(MessageType.TEXT),
        text = text,
        mediaUrl = mediaUrl,
        durationMs = durationMs,
        lat = lat,
        lng = lng,
        placeId = placeId,
        placeName = placeName,
        createdAt = createdAt,
        edited = edited,
        deleted = deleted,
        seenBy = seenBy.split('|').filter { it.isNotBlank() },
        pending = pending,
    )

    companion object {
        fun from(m: ChatMessage) = MessageEntity(
            m.id, m.groupId, m.senderId, m.senderName, m.type.name, m.text, m.mediaUrl, m.durationMs,
            m.lat, m.lng, m.placeId, m.placeName, m.createdAt, m.edited, m.deleted,
            m.seenBy.joinToString("|"), m.pending,
        )
    }
}
