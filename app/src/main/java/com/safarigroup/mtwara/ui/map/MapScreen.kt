package com.safarigroup.mtwara.ui.map

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.Style
import com.mapbox.maps.ViewAnnotationAnchor
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.plugin.PuckBearing
import com.mapbox.maps.plugin.locationcomponent.createDefault2DPuck
import com.mapbox.maps.plugin.locationcomponent.location
import com.mapbox.maps.viewannotation.annotationAnchor
import com.mapbox.maps.viewannotation.geometry
import com.mapbox.maps.viewannotation.viewAnnotationOptions
import com.safarigroup.mtwara.data.model.MemberLocation
import com.safarigroup.mtwara.data.model.Place
import com.safarigroup.mtwara.data.model.RouteTarget
import com.safarigroup.mtwara.data.repo.TravelMode
import com.safarigroup.mtwara.ui.MainViewModel
import com.safarigroup.mtwara.ui.components.Avatar
import com.safarigroup.mtwara.ui.components.OfflineBanner
import com.safarigroup.mtwara.ui.components.TypeBadge
import com.safarigroup.mtwara.ui.rememberContainer
import com.safarigroup.mtwara.ui.theme.color
import com.safarigroup.mtwara.ui.theme.placeIcon
import com.safarigroup.mtwara.util.Geo
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.launch

@Composable
fun MapScreen(mainVm: MainViewModel, offline: Boolean, onOpenPlace: (String) -> Unit) {
    val c = rememberContainer()
    val vm: MapViewModel = viewModel {
        MapViewModel(c, mainVm.groups, mainVm.profile)
    }
    val places by vm.places.collectAsStateWithLifecycle()
    val members by vm.members.collectAsStateWithLifecycle()
    val me by vm.myLocation.collectAsStateWithLifecycle()
    val granted by vm.permissionGranted.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val hits by vm.hits.collectAsStateWithLifecycle()
    val groups by mainVm.groups.collectAsStateWithLifecycle()
    val profile by mainVm.profile.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    var askedOnce by remember { mutableStateOf(false) }
    var shareTarget by remember { mutableStateOf<RouteTarget?>(null) }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val viewport = rememberMapViewportState {
        setCameraOptions {
            center(Point.fromLngLat(Geo.MTWARA.lng, Geo.MTWARA.lat))
            zoom(10.0)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        askedOnce = true
        vm.refreshLocation()
    }

    fun fly(lat: Double, lng: Double, zoom: Double = 13.5) {
        viewport.flyTo(CameraOptions.Builder().center(Point.fromLngLat(lng, lat)).zoom(zoom).build())
    }

    LaunchedEffect(Unit) {
        if (!vm.permissionGranted.value) {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }
    LaunchedEffect(vm.message) {
        vm.message?.let { snackbar.showSnackbar(it); vm.message = null }
    }
    LaunchedEffect(vm.route) {
        val r = vm.route ?: return@LaunchedEffect
        val pts = r.points.map { Point.fromLngLat(it.lng, it.lat) }
        if (pts.size >= 2) {
            val lats = r.points.map { it.lat }
            val lngs = r.points.map { it.lng }
            val center = Point.fromLngLat((lngs.min() + lngs.max()) / 2, (lats.min() + lats.max()) / 2)
            val span = maxOf(lats.max() - lats.min(), lngs.max() - lngs.min()).coerceAtLeast(0.005)
            val zoom = (Math.log(360.0 / span) / Math.log(2.0) - 1.2).coerceIn(5.0, 15.0)
            viewport.flyTo(
                CameraOptions.Builder().center(center).zoom(zoom)
                    .padding(EdgeInsets(160.0, 60.0, 320.0, 60.0)).build()
            )
        }
    }
    LaunchedEffect(vm.target) {
        val t = vm.target ?: return@LaunchedEffect
        if (vm.route == null) fly(t.lat, t.lng)
    }

    Box(Modifier.fillMaxSize()) {
        MapboxMap(
            modifier = Modifier.fillMaxSize(),
            mapViewportState = viewport,
            style = { MapStyle(style = if (dark) Style.DARK else Style.OUTDOORS) },
            onMapClickListener = { focus.clearFocus(); vm.selectedPlace = null; true },
        ) {
            MapEffect(granted) { mapView ->
                mapView.location.updateSettings {
                    enabled = granted
                    locationPuck = createDefault2DPuck(withBearing = true)
                    puckBearingEnabled = true
                    puckBearing = PuckBearing.HEADING
                    pulsingEnabled = true
                }
            }
            vm.route?.let { r ->
                PolylineAnnotation(points = r.points.map { Point.fromLngLat(it.lng, it.lat) }) {
                    lineColor = Color(0xFF0E7C86)
                    lineWidth = 7.0
                    lineOpacity = 0.9
                }
            }
            places.forEach { place ->
                ViewAnnotation(
                    options = viewAnnotationOptions {
                        geometry(Point.fromLngLat(place.lng, place.lat))
                        annotationAnchor { anchor(ViewAnnotationAnchor.BOTTOM) }
                        allowOverlap(true)
                    },
                ) {
                    PlaceMarker(place, selected = vm.selectedPlace?.id == place.id) {
                        vm.selectedPlace = place
                        fly(place.lat, place.lng, 13.0)
                    }
                }
            }
            members.forEach { m ->
                ViewAnnotation(
                    options = viewAnnotationOptions {
                        geometry(Point.fromLngLat(m.lng, m.lat))
                        allowOverlap(true)
                    },
                ) { MemberMarker(m) }
            }
            vm.target?.takeIf { it.placeId == null }?.let { t ->
                ViewAnnotation(
                    options = viewAnnotationOptions {
                        geometry(Point.fromLngLat(t.lng, t.lat))
                        annotationAnchor { anchor(ViewAnnotationAnchor.BOTTOM) }
                        allowOverlap(true)
                    },
                ) {
                    Icon(Icons.Default.Place, t.name, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(44.dp))
                }
            }
        }

        
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp)) {
            OfflineBanner(offline)
            Surface(shape = RoundedCornerShape(28.dp), shadowElevation = 6.dp, tonalElevation = 2.dp) {
                TextField(
                    value = query,
                    onValueChange = { vm.query.value = it },
                    placeholder = { Text("Search places or address, e.g. Msimbati") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = ""; focus.clearFocus() }) { Icon(Icons.Default.Close, "Clear") }
                    },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AnimatedVisibility(hits.isNotEmpty() && query.isNotBlank()) {
                Card(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    LazyColumn(Modifier.heightIn(max = 300.dp)) {
                        items(hits) { hit ->
                            ListItem(
                                headlineContent = { Text(hit.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text(hit.subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingContent = { Icon(Icons.Default.Place, null, tint = MaterialTheme.colorScheme.secondary) },
                                modifier = Modifier.clickable {
                                    focus.clearFocus()
                                    vm.query.value = ""
                                    fly(hit.lat, hit.lng)
                                    val p = hit.placeId?.let { id -> places.firstOrNull { it.id == id } }
                                    if (p != null) vm.selectedPlace = p
                                    else vm.showRoute(RouteTarget(hit.title, hit.lat, hit.lng))
                                },
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
            if (!granted) {
                Spacer(Modifier.height(8.dp))
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOff, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(12.dp))
                        Text("Location needed to find your group", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Button(onClick = {
                            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        }) { Text(if (askedOnce) "Allow" else "Grant") }
                    }
                }
            }
            if (!c.mapboxRepository.hasToken) {
                Spacer(Modifier.height(8.dp))
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Text("Mapbox token missing: add MAPBOX_ACCESS_TOKEN to local.properties to load map tiles.",
                        style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(10.dp))
                }
            }
        }

        
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp)) {
            FloatingActionButton(
                onClick = {
                    if (!granted) permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    else { vm.refreshLocation(); me?.let { fly(it.lat, it.lng, 14.5) } }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.align(Alignment.End),
            ) { Icon(Icons.Default.MyLocation, "My location", tint = MaterialTheme.colorScheme.primary) }
            Spacer(Modifier.height(10.dp))

            val target = vm.target
            AnimatedVisibility(target != null, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
                RouteCard(vm, onOpenPlace, onShare = { shareTarget = vm.target })
            }
            val sel = vm.selectedPlace
            AnimatedVisibility(target == null && sel != null, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
                sel?.let { p ->
                    PlaceSheet(
                        place = p,
                        distance = me?.let { Geo.formatDistance(Geo.distanceMeters(it, com.safarigroup.mtwara.data.model.GeoPoint(p.lat, p.lng))) },
                        onRoute = { vm.showRoute(RouteTarget(p.name, p.lat, p.lng, p.id)) },
                        onDetails = { onOpenPlace(p.id) },
                        onClose = { vm.selectedPlace = null },
                    )
                }
            }
            if (target == null && sel == null && places.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(places, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(50), shadowElevation = 3.dp,
                            modifier = Modifier.clickable { vm.selectedPlace = p; fly(p.lat, p.lng, 13.0) },
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(p.type.placeIcon(), null, tint = p.type.color(), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(p.name, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))

        shareTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { shareTarget = null },
                title = { Text("Share ${target.name} to…") },
                text = {
                    if (groups.isNullOrEmpty()) {
                        Text("Join a trip group first.")
                    } else {
                        LazyColumn(Modifier.heightIn(max = 360.dp)) {
                            items(groups.orEmpty(), key = { it.id }) { g ->
                                ListItem(
                                    headlineContent = { Text(g.name) },
                                    leadingContent = { Avatar(g.name, g.id, 36.dp) },
                                    modifier = Modifier.clickable {
                                        shareTarget = null
                                        val sender = profile ?: return@clickable
                                        scope.launch {
                                            runCatching {
                                                c.chatRepository.sendLocation(g.id, sender, target.lat, target.lng, target.placeId, target.name)
                                            }.onSuccess { snackbar.showSnackbar("Shared to ${g.name}") }
                                        }
                                    },
                                )
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { shareTarget = null }) { Text("Cancel") } },
            )
        }
    }
}


@Composable
private fun RouteCard(vm: MapViewModel, onOpenPlace: (String) -> Unit, onShare: () -> Unit) {
    val t = vm.target ?: return
    val r = vm.route
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Directions, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Route to", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(t.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onShare) { Icon(Icons.Default.Share, "Share route to chat") }
                IconButton(onClick = vm::clearRoute) { Icon(Icons.Default.Close, "Close route") }
            }
            Spacer(Modifier.height(8.dp))
            when {
                vm.routeLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp)); Text("Finding the best route…")
                }
                r != null -> Row(verticalAlignment = Alignment.Bottom) {
                    Text(Geo.formatDistance(r.distanceMeters), style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text("  ·  ", style = MaterialTheme.typography.headlineMedium)
                    Text(Geo.formatDuration(r.durationSeconds), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                else -> Text("Location needed to find your group", color = MaterialTheme.colorScheme.error)
            }
            if (r?.approximate == true) {
                Text("Approximate (straight line). Connect to the internet with a Mapbox token for road routes.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TravelMode.entries.forEach { m ->
                    FilterChip(
                        selected = vm.mode == m, onClick = { vm.changeMode(m) },
                        label = { Text(m.label) },
                        leadingIcon = { Icon(m.icon(), null, Modifier.size(18.dp)) },
                    )
                }
                Spacer(Modifier.weight(1f))
                t.placeId?.let { id -> OutlinedButton(onClick = { onOpenPlace(id) }) { Text("Info") } }
            }
        }
    }
}

private fun TravelMode.icon(): ImageVector = when (this) {
    TravelMode.DRIVING -> Icons.Default.DirectionsCar
    TravelMode.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
    TravelMode.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
}

@Composable
private fun PlaceSheet(place: Place, distance: String?, onRoute: () -> Unit, onDetails: () -> Unit, onClose: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onDetails), shape = RoundedCornerShape(24.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = place.photoUrl, contentDescription = place.name, contentScale = ContentScale.Crop,
                modifier = Modifier.size(88.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                TypeBadge(place.type.label, place.type.color())
                Text(place.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(place.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    distance?.let { Text(it, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f)) }
                        ?: Spacer(Modifier.weight(1f))
                    Button(onClick = onRoute) {
                        Icon(Icons.Default.Directions, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Route")
                    }
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.Top)) { Icon(Icons.Default.Close, "Close") }
        }
    }
}

@Composable
private fun PlaceMarker(place: Place, selected: Boolean, onClick: () -> Unit) {
    val color = place.type.color()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        if (selected) {
            Surface(shape = RoundedCornerShape(8.dp), shadowElevation = 2.dp) {
                Text(place.name, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
            }
            Spacer(Modifier.height(2.dp))
        }
        Surface(
            shape = CircleShape, color = color, shadowElevation = 4.dp,
            border = BorderStroke(2.dp, Color.White),
            modifier = Modifier.size(if (selected) 44.dp else 34.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(place.type.placeIcon(), place.name, tint = Color.White, modifier = Modifier.size(if (selected) 24.dp else 18.dp))
            }
        }
    }
}

@Composable
private fun MemberMarker(m: MemberLocation) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, border = BorderStroke(3.dp, Color.White), shadowElevation = 4.dp) {
            Avatar(m.name, m.uid, 36.dp)
        }
        Surface(shape = RoundedCornerShape(6.dp), color = Color.Black.copy(alpha = 0.6f)) {
            Text(m.name.substringBefore(' '), color = Color.White, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}
