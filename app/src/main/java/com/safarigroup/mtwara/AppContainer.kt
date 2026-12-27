package com.safarigroup.mtwara

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.safarigroup.mtwara.data.local.AppDatabase
import com.safarigroup.mtwara.data.model.RouteTarget
import com.safarigroup.mtwara.data.repo.AuthRepository
import com.safarigroup.mtwara.data.repo.ChatRepository
import com.safarigroup.mtwara.data.repo.CloudinaryRepository
import com.safarigroup.mtwara.data.repo.GroupRepository
import com.safarigroup.mtwara.data.repo.LocationRepository
import com.safarigroup.mtwara.data.repo.MediaRepository
import com.safarigroup.mtwara.data.repo.MapboxRepository
import com.safarigroup.mtwara.data.repo.PlaceRepository
import com.safarigroup.mtwara.data.repo.SettingsRepository
import com.safarigroup.mtwara.util.AudioPlayer
import com.safarigroup.mtwara.util.ConnectivityObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow


class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val database = AppDatabase.create(context)

    val authRepository = AuthRepository(auth, firestore)
    val groupRepository = GroupRepository(firestore)
    val mediaRepository = MediaRepository(context, firestore)
    val cloudinaryRepository = CloudinaryRepository()
    val chatRepository = ChatRepository(firestore, mediaRepository, cloudinaryRepository, database.messageDao(), appScope)
    val placeRepository = PlaceRepository(context, firestore, database.placeDao(), appScope)
    val locationRepository = LocationRepository(context)
    val mapboxRepository = MapboxRepository()
    val settingsRepository = SettingsRepository(context)
    val connectivity = ConnectivityObserver(context)
    val audioPlayer = AudioPlayer()

    
    val pendingRoute = MutableStateFlow<RouteTarget?>(null)
}
