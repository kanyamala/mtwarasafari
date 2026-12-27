package com.safarigroup.mtwara.data.repo

import android.content.Context
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.safarigroup.mtwara.data.local.PlaceDao
import com.safarigroup.mtwara.data.local.PlaceEntity
import com.safarigroup.mtwara.data.model.Place
import com.safarigroup.mtwara.data.model.PlaceType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await






class PlaceRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val dao: PlaceDao,
    private val scope: CoroutineScope,
) {
    fun observePlaces(): Flow<List<Place>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun getPlace(id: String): Place? = dao.get(id)?.toModel()

    fun syncFromFirestore(): Flow<Int> = callbackFlow {
        val reg = db.collection(PLACES).addSnapshotListener { snap, _ ->
            if (snap != null) {
                val places = snap.documents.mapNotNull { it.toPlace() }
                trySend(places.size)
                
                if (places.isNotEmpty()) scope.launch { dao.replaceAll(places.map(PlaceEntity::from)) }
            }
        }
        awaitClose { reg.remove() }
    }

    



    suspend fun seedIfEmpty() {
        val existing = db.collection(PLACES).limit(1).get().await()
        if (!existing.isEmpty) return
        val json = context.assets.open("places_seed.json").bufferedReader().use { it.readText() }
        val type = object : TypeToken<List<Map<String, Any>>>() {}.type
        val items: List<Map<String, Any>> = Gson().fromJson(json, type)
        val batch = db.batch()
        items.forEach { item ->
            val id = item["id"] as String
            batch.set(db.collection(PLACES).document(id), item - "id")
        }
        batch.commit().await()
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toPlace(): Place? {
        val lat = getDouble("lat") ?: return null
        val lng = getDouble("lng") ?: return null
        return Place(
            id = id,
            name = getString("name") ?: return null,
            type = PlaceType.from(getString("type")),
            description = getString("description").orEmpty(),
            lat = lat,
            lng = lng,
            photoUrl = getString("photoUrl").orEmpty(),
            keywords = (get("keywords") as? List<String>).orEmpty(),
        )
    }

    companion object {
        const val PLACES = "places"

        
        fun findMentions(text: String, places: List<Place>): List<Place> {
            if (text.isBlank()) return emptyList()
            val lower = text.lowercase()
            return places.filter { place ->
                (listOf(place.name) + place.keywords).any { key ->
                    val k = key.lowercase().trim()
                    k.length >= 4 && Regex("\\b${Regex.escape(k)}\\b").containsMatchIn(lower)
                }
            }.distinctBy { it.id }.take(3)
        }
    }
}
