package com.safarigroup.mtwara.ui.places

import android.content.Intent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.safarigroup.mtwara.data.model.GeoPoint
import com.safarigroup.mtwara.data.model.Place
import com.safarigroup.mtwara.data.model.RouteTarget
import com.safarigroup.mtwara.ui.MainViewModel
import com.safarigroup.mtwara.ui.components.Avatar
import com.safarigroup.mtwara.ui.components.TypeBadge
import com.safarigroup.mtwara.ui.rememberContainer
import com.safarigroup.mtwara.ui.theme.color
import com.safarigroup.mtwara.util.Geo
import kotlinx.coroutines.launch

@Composable
fun PlaceDetailScreen(placeId: String, mainVm: MainViewModel, onBack: () -> Unit, onShowRoute: (RouteTarget) -> Unit) {
    val c = rememberContainer()
    val context = LocalContext.current
    val place by produceState<Place?>(null, placeId) { value = c.placeRepository.getPlace(placeId) }
    val me by c.locationRepository.current.collectAsStateWithLifecycle()
    val favorites by c.settingsRepository.favoritePlaceIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val groups by mainVm.groups.collectAsStateWithLifecycle()
    val profile by mainVm.profile.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    var shareDialog by remember { mutableStateOf(false) }
    var sharedTo by remember { mutableStateOf<String?>(null) }

    val p = place
    if (p == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val isFavorite = p.id in favorites
    val distance = me?.let { Geo.distanceMeters(it, GeoPoint(p.lat, p.lng)) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().height(320.dp)) {
                AsyncImage(
                    model = p.photoUrl, contentDescription = p.name, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant).graphicsLayer {
                        translationY = scroll.value * 0.5f
                        alpha = 1f - (scroll.value / 900f).coerceIn(0f, 0.6f)
                    },
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, MaterialTheme.colorScheme.background))))
            }
            Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding()) {
                TypeBadge(p.type.label, p.type.color())
                Spacer(Modifier.height(8.dp))
                Text(p.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    InfoPill(Icons.Default.NearMe, distance?.let { Geo.formatDistance(it) + " away" } ?: "Distance: enable location")
                    InfoPill(Icons.Default.Place, "%.3f, %.3f".format(p.lat, p.lng))
                }
                Spacer(Modifier.height(16.dp))
                Text("About", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(p.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { onShowRoute(RouteTarget(p.name, p.lat, p.lng, p.id)) },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Icon(Icons.Default.Directions, null); Spacer(Modifier.width(8.dp)); Text("Show Route")
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { shareDialog = true }, modifier = Modifier.weight(1f).height(50.dp)) {
                        Icon(Icons.Default.Groups, null); Spacer(Modifier.width(6.dp)); Text("Share to group")
                    }
                    OutlinedButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${p.name}, Mtwara: https://www.openstreetmap.org/?mlat=${p.lat}&mlon=${p.lng}#map=14/${p.lat}/${p.lng}")
                        }
                        context.startActivity(Intent.createChooser(send, "Share place"))
                    }, modifier = Modifier.weight(1f).height(50.dp)) {
                        Icon(Icons.Default.Share, null); Spacer(Modifier.width(6.dp)); Text("Share")
                    }
                }
                sharedTo?.let {
                    Spacer(Modifier.height(8.dp))
                    Text("Shared to $it ✓", color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(32.dp))
            }
        }
        Surface(
            shape = CircleShape, color = Color.Black.copy(alpha = 0.4f),
            modifier = Modifier.statusBarsPadding().padding(12.dp),
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
        }
        Surface(
            shape = CircleShape, color = Color.Black.copy(alpha = 0.4f),
            modifier = Modifier.statusBarsPadding().align(Alignment.TopEnd).padding(12.dp),
        ) {
            IconButton(onClick = { scope.launch { c.settingsRepository.toggleFavoritePlace(p.id) } }) {
                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                    if (isFavorite) "Remove from saved" else "Save place",
                    tint = if (isFavorite) Color(0xFFFF6B81) else Color.White,
                )
            }
        }
    }

    if (shareDialog) {
        AlertDialog(
            onDismissRequest = { shareDialog = false },
            title = { Text("Share ${p.name} to…") },
            text = {
                Column {
                    if (groups.isNullOrEmpty()) Text("Join a trip group first.")
                    groups.orEmpty().forEach { g ->
                        ListItem(
                            headlineContent = { Text(g.name) },
                            leadingContent = { Avatar(g.name, g.id, 36.dp) },
                            modifier = Modifier.clickable {
                                shareDialog = false
                                val me = profile ?: return@clickable
                                scope.launch {
                                    runCatching { c.chatRepository.sendLocation(g.id, me, p.lat, p.lng, p.id, p.name) }
                                        .onSuccess { sharedTo = g.name }
                                }
                            },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { shareDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun InfoPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}
