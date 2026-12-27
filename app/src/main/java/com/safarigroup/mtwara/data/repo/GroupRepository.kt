package com.safarigroup.mtwara.data.repo

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.safarigroup.mtwara.data.model.MemberLocation
import com.safarigroup.mtwara.data.model.TripGroup
import com.safarigroup.mtwara.data.model.TypingInfo
import com.safarigroup.mtwara.data.model.UserProfile
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class GroupRepository(private val db: FirebaseFirestore) {

    private val groups get() = db.collection(GROUPS)

    fun observeMyGroups(uid: String): Flow<List<TripGroup>> = callbackFlow {
        val reg = groups.whereArrayContains("memberIds", uid).addSnapshotListener { snap, _ ->
            if (snap != null) {
                trySend(snap.documents.map { it.toGroup() }.sortedByDescending { it.lastMessageAt })
            }
        }
        awaitClose { reg.remove() }
    }

    
    fun observeUnreadCounts(uid: String): Flow<Map<String, Int>> = callbackFlow {
        val reg = db.collection(AuthRepository.USERS).document(uid)
            .collection(AuthRepository.UNREAD)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    trySend(
                        snap.documents
                            .mapNotNull { d -> d.getLong("count")?.toInt()?.takeIf { it > 0 }?.let { d.id to it } }
                            .toMap()
                    )
                }
            }
        awaitClose { reg.remove() }
    }

    fun observeGroup(groupId: String): Flow<TripGroup?> = callbackFlow {
        val reg = groups.document(groupId).addSnapshotListener { snap, _ ->
            if (snap != null) trySend(if (snap.exists()) snap.toGroup() else null)
        }
        awaitClose { reg.remove() }
    }

    suspend fun createGroup(name: String, description: String, guide: UserProfile): String {
        val doc = groups.document()
        val now = System.currentTimeMillis()
        doc.set(
            mapOf(
                "name" to name.trim(),
                "description" to description.trim(),
                "code" to generateCode(),
                "guideId" to guide.uid,
                "guideName" to guide.name,
                "memberIds" to listOf(guide.uid),
                "lastMessage" to "Group created by ${guide.name}",
                "lastMessageAt" to now,
            )
        ).await()
        return doc.id
    }

    
    suspend fun joinGroup(code: String, uid: String): String {
        val match = groups.whereEqualTo("code", code.trim().uppercase()).limit(1).get().await()
        val doc = match.documents.firstOrNull() ?: error("No trip group found with code ${code.uppercase()}")
        doc.reference.update("memberIds", FieldValue.arrayUnion(uid)).await()
        return doc.id
    }

    suspend fun leaveGroup(groupId: String, uid: String) {
        groups.document(groupId).update("memberIds", FieldValue.arrayRemove(uid)).await()
        groups.document(groupId).collection(LOCATIONS).document(uid).delete().await()
    }

    fun setTyping(groupId: String, uid: String, name: String, typing: Boolean) {
        val value: Any = if (typing) mapOf("name" to name, "at" to System.currentTimeMillis()) else FieldValue.delete()
        groups.document(groupId).update("typing.$uid", value)
    }

    fun observeMemberLocations(groupId: String): Flow<List<MemberLocation>> = callbackFlow {
        val reg = groups.document(groupId).collection(LOCATIONS).addSnapshotListener { snap, _ ->
            if (snap != null) {
                trySend(snap.documents.mapNotNull { d ->
                    val lat = d.getDouble("lat") ?: return@mapNotNull null
                    val lng = d.getDouble("lng") ?: return@mapNotNull null
                    MemberLocation(d.id, d.getString("name") ?: "Member", lat, lng, d.getLong("updatedAt") ?: 0L)
                })
            }
        }
        awaitClose { reg.remove() }
    }

    suspend fun shareMyLocation(groupIds: List<String>, user: UserProfile, lat: Double, lng: Double) {
        if (groupIds.isEmpty()) return
        val batch = db.batch()
        val data = mapOf("name" to user.name, "lat" to lat, "lng" to lng, "updatedAt" to System.currentTimeMillis())
        groupIds.forEach { gid ->
            batch.set(groups.document(gid).collection(LOCATIONS).document(user.uid), data, SetOptions.merge())
        }
        batch.commit().await()
    }

    private fun generateCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { alphabet.random() }.joinToString("")
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toGroup(): TripGroup {
        val typingRaw = get("typing") as? Map<String, Map<String, Any?>> ?: emptyMap()
        return TripGroup(
            id = id,
            name = getString("name").orEmpty(),
            description = getString("description").orEmpty(),
            code = getString("code").orEmpty(),
            guideId = getString("guideId").orEmpty(),
            guideName = getString("guideName").orEmpty(),
            memberIds = (get("memberIds") as? List<String>).orEmpty(),
            lastMessage = getString("lastMessage").orEmpty(),
            lastMessageAt = getLong("lastMessageAt") ?: 0L,
            typing = typingRaw.mapValues { (_, v) ->
                TypingInfo(v["name"] as? String ?: "Someone", (v["at"] as? Number)?.toLong() ?: 0L)
            },
        )
    }

    companion object {
        const val GROUPS = "groups"
        const val LOCATIONS = "locations"
    }
}
