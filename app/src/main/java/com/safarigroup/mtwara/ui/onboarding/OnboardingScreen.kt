package com.safarigroup.mtwara.ui.onboarding

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class Page(val icon: ImageVector, val title: String, val text: String, val colors: List<Color>)

private val pages = listOf(
    Page(
        Icons.Default.Forum, "Chat with your trip group",
        "Text, photos, voice notes and shared locations. Everyone on the trip stays in one place.",
        listOf(Color(0xFF0E7C86), Color(0xFF39A9B3)),
    ),
    Page(
        Icons.Default.TravelExplore, "Explore Mtwara",
        "Discover Mikindani, Msimbati Beach, Mnazi Bay and more, with routes, distance and travel time.",
        listOf(Color(0xFFF08A24), Color(0xFFF5B461)),
    ),
    Page(
        Icons.Default.MyLocation, "Never lose your group",
        "Allow location so your guide and friends can see where you are and you can find the meeting point.",
        listOf(Color(0xFF2E7D32), Color(0xFF66BB6A)),
    ),
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onDone()
    }
    val page = pages[pager.currentPage]
    val top by animateColorAsState(page.colors[0], label = "top")
    val bottom by animateColorAsState(page.colors[1], label = "bottom")

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, bottom)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDone) { Text("Skip", color = Color.White) }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
                val p = pages[index]
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f), modifier = Modifier.size(180.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.25f), modifier = Modifier.size(130.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(p.icon, null, tint = Color.White, modifier = Modifier.size(64.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(40.dp))
                    Text(p.title, style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        p.text, style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center,
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                pages.indices.forEach { i ->
                    val w by animateDpAsState(if (i == pager.currentPage) 28.dp else 8.dp, label = "dot")
                    Box(
                        Modifier.padding(4.dp).height(8.dp).width(w).clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = if (i == pager.currentPage) 1f else 0.45f))
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            val last = pager.currentPage == pages.lastIndex
            Button(
                onClick = {
                    if (last) {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    } else {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(56.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color.White, contentColor = top,
                ),
            ) {
                Text(if (last) "Allow location & start" else "Next", style = MaterialTheme.typography.titleMedium)
            }
            if (last) {
                TextButton(onClick = onDone, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Not now", color = Color.White)
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
