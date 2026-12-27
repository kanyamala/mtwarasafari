package com.safarigroup.mtwara.ui.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safarigroup.mtwara.AppContainer
import com.safarigroup.mtwara.data.model.GeoPoint
import com.safarigroup.mtwara.data.model.MemberLocation
import com.safarigroup.mtwara.data.model.Place
import com.safarigroup.mtwara.data.model.RouteInfo
import com.safarigroup.mtwara.data.model.RouteTarget
import com.safarigroup.mtwara.data.model.TripGroup
import com.safarigroup.mtwara.data.repo.SearchResult
import com.safarigroup.mtwara.data.repo.TravelMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchHit(val title: String, val subtitle: String, val lat: Double, val lng: Double, val placeId: String?)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MapViewModel(private val c: AppContainer, groups: StateFlow<List<TripGroup>?>, profile: StateFlow<com.safarigroup.mtwara.data.model.UserProfile?>) : ViewModel() {

    val places: StateFlow<List<Place>> = c.placeRepository.observePlaces()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val myLocation: StateFlow<GeoPoint?> = c.locationRepository.current
    val permissionGranted: StateFlow<Boolean> = c.locationRepository.permissionGranted

    val members: StateFlow<List<MemberLocation>> = combine(groups, profile) { g, p -> g.orEmpty().map { it.id } to p?.uid }
        .flatMapLatest { (ids, uid) ->
            if (ids.isEmpty()) flowOf(emptyList())
            else combine(ids.map { c.groupRepository.observeMemberLocations(it) }) { arrays ->
                arrays.toList().flatten().filter { it.uid != uid }.groupBy { it.uid }.map { (_, v) -> v.maxBy { it.updatedAt } }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val query = MutableStateFlow("")
    val hits: StateFlow<List<SearchHit>> = query.debounce(250)
        .flatMapLatest { q -> if (q.isBlank()) flowOf(emptyList()) else places.map { search(q, it) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    var selectedPlace by mutableStateOf<Place?>(null)
    var target by mutableStateOf<RouteTarget?>(null)
        private set
    var route by mutableStateOf<RouteInfo?>(null)
        private set
    var routeLoading by mutableStateOf(false)
        private set
    var mode by mutableStateOf(TravelMode.DRIVING)
        private set
    var message by mutableStateOf<String?>(null)

    private var routeJob: Job? = null

    init {
        c.pendingRoute.onEach { t ->
            if (t != null) {
                c.pendingRoute.value = null
                showRoute(t)
            }
        }.launchIn(viewModelScope)
        if (c.locationRepository.hasPermission()) refreshLocation()
    }

    private suspend fun search(q: String, local: List<Place>): List<SearchHit> {
        val needle = q.trim().lowercase()
        val fromDb = local.filter { p ->
            p.name.lowercase().contains(needle) || p.keywords.any { it.lowercase().contains(needle) }
        }.map { SearchHit(it.name, it.type.label + " · from Safari places", it.lat, it.lng, it.id) }
        val remote: List<SearchResult> = runCatching { c.mapboxRepository.search(q) }.getOrDefault(emptyList())
        return fromDb + remote.filter { r -> fromDb.none { it.title.equals(r.name, true) } }
            .map { SearchHit(it.name, it.address, it.lat, it.lng, null) }
    }

    fun refreshLocation() {
        c.locationRepository.refreshPermission()
        viewModelScope.launch { c.locationRepository.currentLocation() }
    }

    fun showRoute(t: RouteTarget) {
        target = t
        selectedPlace = t.placeId?.let { id -> places.value.firstOrNull { it.id == id } }
        computeRoute()
    }

    fun changeMode(m: TravelMode) {
        mode = m
        computeRoute()
    }

    private fun computeRoute() {
        val t = target ?: return
        routeJob?.cancel()
        routeJob = viewModelScope.launch {
            routeLoading = true
            val from = myLocation.value ?: c.locationRepository.currentLocation()
            if (from == null) {
                route = null
                routeLoading = false
                message = "Location needed to find your group"
                return@launch
            }
            route = c.mapboxRepository.route(from, GeoPoint(t.lat, t.lng), mode)
            routeLoading = false
        }
    }

    fun clearRoute() {
        routeJob?.cancel()
        target = null
        route = null
    }
}
