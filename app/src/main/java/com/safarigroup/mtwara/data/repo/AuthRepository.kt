package com.safarigroup.mtwara.data.repo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.safarigroup.mtwara.data.model.Role
import com.safarigroup.mtwara.data.model.UserProfile
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) {
    val currentUser: FirebaseUser? get() = auth.currentUser

    fun observeUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val reg = db.collection(USERS).document(uid).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                trySend(
                    UserProfile(
                        uid = uid,
                        name = snap.getString("name").orEmpty(),
                        email = snap.getString("email").orEmpty(),
                        role = runCatching { Role.valueOf(snap.getString("role") ?: "MEMBER") }
                            .getOrDefault(Role.MEMBER),
                        photoUrl = snap.getString("photoUrl").orEmpty(),
                    )
                )
            } else if (snap != null) {
                trySend(null)
            }
        }
        awaitClose { reg.remove() }
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun signUp(name: String, email: String, password: String, role: Role) {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Sign up failed")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await()
        db.collection(USERS).document(user.uid).set(
            mapOf("name" to name.trim(), "email" to email.trim(), "role" to role.name, "photoUrl" to "")
        ).await()
    }

    suspend fun updateName(name: String) {
        val uid = auth.currentUser?.uid ?: return
        db.collection(USERS).document(uid).update("name", name.trim()).await()
    }

    suspend fun updatePhotoUrl(url: String) {
        val uid = auth.currentUser?.uid ?: return
        db.collection(USERS).document(uid).update("photoUrl", url).await()
    }

    suspend fun namesFor(uids: List<String>): Map<String, String> {
        if (uids.isEmpty()) return emptyMap()
        return uids.chunked(10).flatMap { chunk ->
            db.collection(USERS)
                .whereIn(com.google.firebase.firestore.FieldPath.documentId(), chunk)
                .get().await().documents
                .map { it.id to (it.getString("name") ?: "Member") }
        }.toMap()
    }

    fun signOut() = auth.signOut()

    companion object {
        const val USERS = "users"
        const val UNREAD = "unread"
    }
}
