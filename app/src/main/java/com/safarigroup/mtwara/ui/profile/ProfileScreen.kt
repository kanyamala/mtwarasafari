package com.safarigroup.mtwara.ui.profile

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safarigroup.mtwara.data.model.Role
import com.safarigroup.mtwara.data.repo.ThemeMode
import com.safarigroup.mtwara.ui.MainViewModel
import com.safarigroup.mtwara.ui.components.Avatar
import com.safarigroup.mtwara.ui.rememberContainer
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(mainVm: MainViewModel) {
    val c = rememberContainer()
    val profile by mainVm.profile.collectAsStateWithLifecycle()
    val groups by mainVm.groups.collectAsStateWithLifecycle()
    val theme by mainVm.themeMode.collectAsStateWithLifecycle()
    val share by mainVm.shareLocation.collectAsStateWithLifecycle()
    val granted by c.locationRepository.permissionGranted.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var editName by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { mainVm.refreshPermission() }
    var uploadingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val uid = profile?.uid ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            uploadingPhoto = true
            photoError = null
            runCatching {
                val bytes = c.mediaRepository.compressImage(uri)
                val url = c.cloudinaryRepository.uploadImage(bytes, "avatar_${uid}_${System.currentTimeMillis()}")
                c.authRepository.updatePhotoUrl(url)
            }.onFailure { photoError = it.localizedMessage ?: "Could not upload photo" }
            uploadingPhoto = false
        }
    }

    val p = profile ?: return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Avatar(p.name, p.uid, 96.dp, photoUrl = p.photoUrl)
                if (uploadingPhoto) {
                    CircularProgressIndicator(
                        Modifier.align(Alignment.Center).size(36.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = {
                        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.align(Alignment.BottomEnd).size(36.dp),
                ) {
                    Icon(Icons.Default.PhotoCamera, "Change photo", tint = MaterialTheme.colorScheme.primary)
                }
            }
            photoError?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = { editName = true }) { Icon(Icons.Default.Edit, "Edit name") }
            }
            Text(p.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(if (p.role == Role.GUIDE) "Tour guide" else "Traveller", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge)
        }
        Card {
            ListItem(
                headlineContent = { Text("Trip groups") },
                supportingContent = { Text(groups.orEmpty().joinToString { it.name }.ifBlank { "None yet" }) },
                leadingContent = { Icon(Icons.Default.Groups, null) },
                trailingContent = { Text("${groups?.size ?: 0}", style = MaterialTheme.typography.titleLarge) },
            )
        }
        Card {
            ListItem(
                headlineContent = { Text("Share my live location") },
                supportingContent = {
                    Text(if (granted) "Your group sees you on the map while the app is open" else "Location needed to find your group")
                },
                leadingContent = { Icon(Icons.Default.LocationOn, null) },
                trailingContent = {
                    if (granted) Switch(checked = share, onCheckedChange = { mainVm.setShareLocation(it) })
                    else Button(onClick = {
                        permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }) { Text("Grant") }
                },
            )
            HorizontalDivider()
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DarkMode, null)
                    Spacer(Modifier.padding(start = 16.dp))
                    Text("Theme", style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { i, m ->
                        SegmentedButton(
                            selected = theme == m, onClick = { mainVm.setThemeMode(m) },
                            shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                        ) { Text(m.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    }
                }
            }
        }
        Card {
            ListItem(
                headlineContent = { Text("Safari Group Mtwara") },
                supportingContent = { Text("Trip chat + Mapbox map for exploring Mtwara together. Version 1.0") },
                leadingContent = { Icon(Icons.Default.Info, null) },
            )
        }
        OutlinedButton(onClick = { confirmSignOut = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.AutoMirrored.Filled.Logout, null)
            Spacer(Modifier.padding(start = 8.dp))
            Text("Sign out")
        }
        Spacer(Modifier.height(24.dp))
    }

    if (editName) {
        var name by remember { mutableStateOf(p.name) }
        AlertDialog(
            onDismissRequest = { editName = false },
            title = { Text("Your name") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    editName = false
                    scope.launch { runCatching { c.authRepository.updateName(name.trim()) } }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editName = false }) { Text("Cancel") } },
        )
    }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out?") },
            confirmButton = { TextButton(onClick = { confirmSignOut = false; mainVm.signOut() }) { Text("Sign out") } },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } },
        )
    }
}
