package com.safarigroup.mtwara.ui.chats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Login
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safarigroup.mtwara.data.model.Role
import com.safarigroup.mtwara.data.model.TripGroup
import com.safarigroup.mtwara.ui.MainViewModel
import com.safarigroup.mtwara.ui.components.Avatar
import com.safarigroup.mtwara.ui.components.EmptyState
import com.safarigroup.mtwara.ui.components.SkeletonList
import com.safarigroup.mtwara.ui.rememberContainer
import com.safarigroup.mtwara.util.TimeFormat
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(mainVm: MainViewModel, onOpenChat: (String) -> Unit) {
    val c = rememberContainer()
    val groups by mainVm.groups.collectAsStateWithLifecycle()
    val profile by mainVm.profile.collectAsStateWithLifecycle()
    val unread by mainVm.unreadCounts.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var showCreate by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }
    val isGuide = profile?.role == Role.GUIDE
    val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Trip Groups", fontWeight = FontWeight.Bold)
                        profile?.let {
                            Text(
                                "Karibu, ${it.name.substringBefore(' ')} 👋",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { showJoin = true }) {
                        Icon(Icons.Default.Login, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Join")
                    }
                },
                scrollBehavior = scroll,
            )
        },
        floatingActionButton = {
            if (isGuide) {
                ExtendedFloatingActionButton(
                    onClick = { showCreate = true },
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text("New trip") },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val list = groups
        val sorted = remember(list, unread) {
            list.orEmpty().sortedWith(
                compareByDescending<TripGroup> { (unread[it.id] ?: 0) > 0 }
                    .thenByDescending { it.lastMessageAt }
            )
        }
        when {
            list == null -> SkeletonList()
            list.isEmpty() -> EmptyState(
                icon = Icons.Default.Groups,
                title = "No trip groups yet",
                message = if (isGuide) "Create a trip group and share its code with your travellers."
                else "Ask your guide for the 6-letter group code to join the trip chat.",
                modifier = Modifier.padding(padding),
            ) {
                if (isGuide) Button(onClick = { showCreate = true }) { Text("Create trip group") }
                else Button(onClick = { showJoin = true }) { Text("Join with code") }
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = padding.calculateTopPadding() + 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(sorted, key = { it.id }) { group ->
                    GroupCard(group, profile?.uid.orEmpty(), unread[group.id] ?: 0, Modifier.animateItem()) { onOpenChat(group.id) }
                }
            }
        }
    }

    if (showCreate && profile != null) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            icon = { Icon(Icons.Default.GroupAdd, null) },
            title = { Text("New trip group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Trip name, e.g. Msimbati Day Trip") }, singleLine = true)
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description (optional)") })
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    showCreate = false
                    scope.launch {
                        runCatching { c.groupRepository.createGroup(name, desc, profile!!) }
                            .onSuccess(onOpenChat)
                            .onFailure { snackbar.showSnackbar(it.localizedMessage ?: "Could not create group") }
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }

    if (showJoin && profile != null) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoin = false },
            icon = { Icon(Icons.Default.Login, null) },
            title = { Text("Join a trip group") },
            text = {
                OutlinedTextField(
                    code, { code = it.uppercase().take(6) },
                    label = { Text("6-letter code from your guide") }, singleLine = true,
                )
            },
            confirmButton = {
                Button(enabled = code.length == 6, onClick = {
                    showJoin = false
                    scope.launch {
                        runCatching { c.groupRepository.joinGroup(code, profile!!.uid) }
                            .onSuccess(onOpenChat)
                            .onFailure { snackbar.showSnackbar(it.localizedMessage ?: "Could not join") }
                    }
                }) { Text("Join") }
            },
            dismissButton = { OutlinedButton(onClick = { showJoin = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun GroupCard(group: TripGroup, myUid: String, unread: Int, modifier: Modifier, onClick: () -> Unit) {
    val typing = group.typing.filter { (uid, t) -> uid != myUid && System.currentTimeMillis() - t.at < 6000 }.values
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(group.name, group.id, 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(group.name, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (unread > 0) {
                        Spacer(Modifier.width(6.dp))
                        Badge { Text(if (unread > 99) "99+" else unread.toString()) }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(TimeFormat.listLabel(group.lastMessageAt), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    if (typing.isNotEmpty()) "${typing.first().name} is typing…" else group.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (typing.isNotEmpty()) MaterialTheme.colorScheme.primary
                    else if (unread > 0) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (unread > 0 && typing.isEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${group.memberIds.size} members · Guide ${group.guideName} · Code ${group.code}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                )
            }
        }
    }
}
