package com.safarigroup.mtwara

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.safarigroup.mtwara.ui.MainViewModel
import com.safarigroup.mtwara.ui.navigation.AppRoot
import com.safarigroup.mtwara.ui.theme.SafariTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SafariApp).container
        setContent {
            val mainVm: MainViewModel = viewModel { MainViewModel(container) }
            val theme by mainVm.themeMode.collectAsStateWithLifecycle()
            SafariTheme(mode = theme) {
                AppRoot(mainVm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as SafariApp).container.locationRepository.refreshPermission()
    }
}
