package com.safarigroup.mtwara.data.model

enum class Role { GUIDE, MEMBER }

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: Role = Role.MEMBER,
    val photoUrl: String = "",
)

data class TripGroup(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val code: String = "",
    val guideId: String = "",
    val guideName: String = "",
    val memberIds: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastMessageAt: Long = 0L,
    val typing: Map<String, TypingInfo> = emptyMap(),
)

data class TypingInfo(val name: String, val at: Long)

enum class MessageType { TEXT, IMAGE, VOICE, LOCATION }

data class ChatMessage(
    val id: String,
    val groupId: String,
    val senderId: String,
    val senderName: String,
    val type: MessageType,
    val text: String = "",
    val mediaUrl: String? = null,
    val durationMs: Long = 0L,
    val lat: Double? = null,
    val lng: Double? = null,
    val placeId: String? = null,
    val placeName: String? = null,
    val createdAt: Long = 0L,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val seenBy: List<String> = emptyList(),
    val pending: Boolean = false,
)

enum class PlaceType(val label: String) {
    BEACH("Beach"),
    HISTORICAL("Historical"),
    NATURE("Nature"),
    CITY("City");

    companion object {
        fun from(value: String?): PlaceType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CITY
    }
}

data class Place(
    val id: String,
    val name: String,
    val type: PlaceType,
    val description: String,
    val lat: Double,
    val lng: Double,
    val photoUrl: String,
    val keywords: List<String> = emptyList(),
)

data class MemberLocation(
    val uid: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val updatedAt: Long,
)

data class GeoPoint(val lat: Double, val lng: Double)


data class RouteTarget(
    val name: String,
    val lat: Double,
    val lng: Double,
    val placeId: String? = null,
)

data class RouteInfo(
    val points: List<GeoPoint>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val approximate: Boolean = false,
)
