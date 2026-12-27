package com.safarigroup.mtwara.ui.places

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.safarigroup.mtwara.data.model.GeoPoint
import com.safarigroup.mtwara.data.model.Place
import com.safarigroup.mtwara.data.model.PlaceType
import com.safarigroup.mtwara.ui.components.EmptyState
import com.safarigroup.mtwara.ui.components.SkeletonList
import com.safarigroup.mtwara.ui.components.TypeBadge
import com.safarigroup.mtwara.ui.rememberContainer
import com.safarigroup.mtwara.ui.theme.color
import com.safarigroup.mtwara.ui.theme.placeIcon
import com.safarigroup.mtwara.util.Geo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacesScreen(onOpenPlace: (String) -> Unit) {
    val c = rememberContainer()
    val places by c.placeRepository.observePlaces().collectAsStateWithLifecycle(initialValue = null)
    val me by c.locationRepository.current.collectAsStateWithLifecycle()
    val favorites by c.settingsRepository.favoritePlaceIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val scope = rememberCoroutineScope()
    var type by rememberSaveable { mutableStateOf<PlaceType?>(null) }
    var sortByDistance by rememberSaveable { mutableStateOf(false) }
    var maxKm by rememberSaveable { mutableFloatStateOf(MAX_KM) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf("") }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { if (c.locationRepository.hasPermission()) c.locationRepository.currentLocation() }

    val shown = remember(places, type, sortByDistance, maxKm, savedOnly, favorites, text, me) {
        val all = places.orEmpty()
            .filter { type == null || it.type == type }
            .filter { !savedOnly || it.id in favorites }
            .filter { text.isBlank() || it.name.contains(text, true) || it.keywords.any { k -> k.contains(text, true) } }
            .map { it to me?.let { m -> Geo.distanceMeters(m, GeoPoint(it.lat, it.lng)) } }
            .filter { (_, d) -> maxKm >= MAX_KM || d == null || d / 1000 <= maxKm }
        if (sortByDistance && me != null) all.sortedBy { it.second } else all.sortedBy { it.first.name }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = {
            Column {
                Text("Explore Mtwara", fontWeight = FontWeight.Bold)
                Text("${places?.size ?: 0} places from the Safari database", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        })
        OutlinedTextField(
            value = text, onValueChange = { text = it },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            placeholder = { Text("Search places") }, singleLine = true,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(selected = type == null, onClick = { type = null }, label = { Text("All") },
                    leadingIcon = { if (type == null) Icon(Icons.Default.Check, null, Modifier.size(18.dp)) })
            }
            item {
                FilterChip(
                    selected = savedOnly, onClick = { savedOnly = !savedOnly },
                    label = { Text("Saved") },
                    leadingIcon = {
                        Icon(
                            if (savedOnly) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            null, Modifier.size(18.dp),
                            tint = if (savedOnly) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }
            items(PlaceType.entries) { t ->
                FilterChip(
                    selected = type == t, onClick = { type = if (type == t) null else t },
                    label = { Text(t.label) },
                    leadingIcon = { Icon(t.placeIcon(), null, Modifier.size(18.dp), tint = t.color()) },
                )
            }
        }
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = sortByDistance, onClick = { sortByDistance = !sortByDistance },
                enabled = me != null,
                label = { Text(if (sortByDistance) "Nearest first" else "A to Z") },
                leadingIcon = { Icon(if (sortByDistance) Icons.Default.NearMe else Icons.Default.SortByAlpha, null, Modifier.size(18.dp)) },
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        me == null -> "Distance filter needs your location"
                        maxKm >= MAX_KM -> "Any distance"
                        else -> "Within ${maxKm.toInt()} km"
                    },
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(value = maxKm, onValueChange = { maxKm = it }, valueRange = 5f..MAX_KM, enabled = me != null)
            }
        }
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    runCatching { c.placeRepository.seedIfEmpty() }
                    if (c.locationRepository.hasPermission()) c.locationRepository.currentLocation()
                    delay(600)
                    refreshing = false
                }
            },
            modifier = Modifier.weight(1f),
        ) {
            when {
                places == null -> SkeletonList(itemHeight = 200.dp, count = 3)
                shown.isEmpty() -> EmptyState(Icons.Default.Explore, "No places match", "Try another type or a bigger distance.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(shown, key = { it.first.id }) { (place, dist) ->
                        PlaceCard(
                            place = place,
                            distanceMeters = dist,
                            favorite = place.id in favorites,
                            onFavorite = { scope.launch { c.settingsRepository.toggleFavoritePlace(place.id) } },
                            modifier = Modifier.animateItem(),
                        ) { onOpenPlace(place.id) }
                    }
                }
            }
        }
    }
}

private const val MAX_KM = 200f

@Composable
fun PlaceCard(
    place: Place,
    distanceMeters: Double?,
    favorite: Boolean = false,
    onFavorite: () -> Unit = {},
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(24.dp)) {
        Box(Modifier.fillMaxWidth().height(190.dp)) {
            AsyncImage(
                model = place.photoUrl, contentDescription = place.name, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))))
            TypeBadge(place.type.label, place.type.color(), Modifier.align(Alignment.TopStart).padding(12.dp))
            Row(
                Modifier.align(Alignment.TopEnd).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                distanceMeters?.let {
                    Box(Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.55f))) {
                        Text(Geo.formatDistance(it), color = Color.White, style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
                IconButton(onClick = onFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (favorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        if (favorite) "Remove from saved" else "Save place",
                        tint = if (favorite) MaterialTheme.colorScheme.error else Color.White,
                    )
                }
            }
            Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                Text(place.name, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(place.description, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
