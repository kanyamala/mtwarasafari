package com.safarigroup.mtwara.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.safarigroup.mtwara.data.model.RouteTarget
import com.safarigroup.mtwara.ui.MainViewModel
import com.safarigroup.mtwara.ui.auth.AuthScreen
import com.safarigroup.mtwara.ui.chats.ChatScreen
import com.safarigroup.mtwara.ui.chats.ChatsScreen
import com.safarigroup.mtwara.ui.components.OfflineBanner
import com.safarigroup.mtwara.ui.map.MapScreen
import com.safarigroup.mtwara.ui.onboarding.OnboardingScreen
import com.safarigroup.mtwara.ui.places.PlaceDetailScreen
import com.safarigroup.mtwara.ui.places.PlacesScreen
import com.safarigroup.mtwara.ui.profile.ProfileScreen
import com.safarigroup.mtwara.ui.rememberContainer

object Routes {
    const val CHATS = "chats"
    const val MAP = "map"
    const val PLACES = "places"
    const val PROFILE = "profile"
    const val CHAT = "chat/{groupId}"
    const val PLACE = "place/{placeId}"
    fun chat(groupId: String) = "chat/$groupId"
    fun place(placeId: String) = "place/$placeId"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab(Routes.CHATS, "Chats", Icons.AutoMirrored.Outlined.Chat, Icons.AutoMirrored.Filled.Chat),
    Tab(Routes.MAP, "Map", Icons.Outlined.Map, Icons.Filled.Map),
    Tab(Routes.PLACES, "Places", Icons.Outlined.Explore, Icons.Filled.Explore),
    Tab(Routes.PROFILE, "Profile", Icons.Outlined.Person, Icons.Filled.Person),
)

private enum class RootState { LOADING, ONBOARDING, AUTH, MAIN }

@Composable
fun AppRoot(mainVm: MainViewModel) {
    val onboardingDone by mainVm.onboardingDone.collectAsStateWithLifecycle()
    val user by mainVm.user.collectAsStateWithLifecycle()
    val state = when {
        onboardingDone == null -> RootState.LOADING
        onboardingDone == false -> RootState.ONBOARDING
        user == null -> RootState.AUTH
        else -> RootState.MAIN
    }
    AnimatedContent(
        targetState = state,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "root",
    ) { s ->
        when (s) {
            RootState.LOADING -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            RootState.ONBOARDING -> OnboardingScreen(onDone = {
                mainVm.refreshPermission()
                mainVm.finishOnboarding()
            })
            RootState.AUTH -> AuthScreen()
            RootState.MAIN -> MainScaffold(mainVm)
        }
    }
}

@Composable
private fun MainScaffold(mainVm: MainViewModel) {
    val nav = rememberNavController()
    val container = rememberContainer()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val online by mainVm.online.collectAsStateWithLifecycle()
    val showBottomBar = tabs.any { it.route == currentRoute }

    fun openRoute(target: RouteTarget) {
        container.pendingRoute.value = target
        nav.navigateToTab(Routes.MAP)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { nav.navigateToTab(tab.route) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.icon, tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (currentRoute != Routes.MAP) {
                Box(Modifier.statusBarsPadding()) { OfflineBanner(!online) }
            }
            NavHost(nav, startDestination = Routes.CHATS, modifier = Modifier.weight(1f)) {
                composable(Routes.CHATS) {
                    ChatsScreen(mainVm = mainVm, onOpenChat = { nav.navigate(Routes.chat(it)) })
                }
                composable(Routes.MAP) {
                    MapScreen(mainVm = mainVm, offline = !online, onOpenPlace = { nav.navigate(Routes.place(it)) })
                }
                composable(Routes.PLACES) {
                    PlacesScreen(onOpenPlace = { nav.navigate(Routes.place(it)) })
                }
                composable(Routes.PROFILE) {
                    ProfileScreen(mainVm = mainVm)
                }
                composable(Routes.CHAT, arguments = listOf(navArgument("groupId") { type = NavType.StringType })) { entry ->
                    ChatScreen(
                        groupId = entry.arguments?.getString("groupId").orEmpty(),
                        mainVm = mainVm,
                        onBack = { nav.popBackStack() },
                        onOpenRoute = ::openRoute,
                        onOpenPlace = { nav.navigate(Routes.place(it)) },
                    )
                }
                composable(Routes.PLACE, arguments = listOf(navArgument("placeId") { type = NavType.StringType })) { entry ->
                    PlaceDetailScreen(
                        placeId = entry.arguments?.getString("placeId").orEmpty(),
                        mainVm = mainVm,
                        onBack = { nav.popBackStack() },
                        onShowRoute = ::openRoute,
                    )
                }
            }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
