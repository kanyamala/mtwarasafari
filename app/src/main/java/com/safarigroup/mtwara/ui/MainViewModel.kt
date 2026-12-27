package com.safarigroup.mtwara.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import com.safarigroup.mtwara.AppContainer
import com.safarigroup.mtwara.SafariApp
import com.safarigroup.mtwara.data.model.TripGroup
import com.safarigroup.mtwara.data.model.UserProfile
import com.safarigroup.mtwara.data.repo.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Composable
fun rememberContainer(): AppContainer = (LocalContext.current.applicationContext as SafariApp).container


@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(private val c: AppContainer) : ViewModel() {

    val user: StateFlow<FirebaseUser?> = c.authRepository.observeUser()
        .stateIn(viewModelScope, SharingStarted.Eagerly, c.authRepository.currentUser)

    val profile: StateFlow<UserProfile?> = user
        .flatMapLatest { u -> if (u == null) flowOf(null) else c.authRepository.observeProfile(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    
    val groups: StateFlow<List<TripGroup>?> = user
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else c.groupRepository.observeMyGroups(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    
    val unreadCounts: StateFlow<Map<String, Int>> = user
        .flatMapLatest { u -> if (u == null) flowOf(emptyMap()) else c.groupRepository.observeUnreadCounts(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val onboardingDone: StateFlow<Boolean?> = c.settingsRepository.onboardingDone
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val themeMode: StateFlow<ThemeMode> = c.settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val shareLocation: StateFlow<Boolean> = c.settingsRepository.shareLocation
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val online: StateFlow<Boolean> = c.connectivity.isOnline
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        
        user.map { it != null }.distinctUntilChanged()
            .flatMapLatest { signedIn ->
                if (!signedIn) emptyFlow() else {
                    viewModelScope.launch { runCatching { c.placeRepository.seedIfEmpty() } }
                    c.placeRepository.syncFromFirestore()
                }
            }
            .launchIn(viewModelScope)

        
        combine(
            profile, groups, shareLocation, c.locationRepository.permissionGranted,
        ) { p, g, share, granted ->
            if (p != null && share && granted && !g.isNullOrEmpty()) p to g.map { it.id } else null
        }
            .distinctUntilChanged()
            .flatMapLatest { target ->
                if (target == null) emptyFlow()
                else c.locationRepository.updates().onEach { loc ->
                    runCatching { c.groupRepository.shareMyLocation(target.second, target.first, loc.lat, loc.lng) }
                }
            }
            .launchIn(viewModelScope)
    }

    fun finishOnboarding() = viewModelScope.launch { c.settingsRepository.setOnboardingDone() }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { c.settingsRepository.setThemeMode(mode) }
    fun setShareLocation(enabled: Boolean) = viewModelScope.launch { c.settingsRepository.setShareLocation(enabled) }
    fun refreshPermission() = c.locationRepository.refreshPermission()
    fun signOut() {
        c.audioPlayer.stop()
        c.authRepository.signOut()
    }
}
