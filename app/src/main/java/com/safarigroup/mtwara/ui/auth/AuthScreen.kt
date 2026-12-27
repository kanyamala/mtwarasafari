package com.safarigroup.mtwara.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.safarigroup.mtwara.AppContainer
import com.safarigroup.mtwara.data.model.Role
import com.safarigroup.mtwara.ui.rememberContainer
import kotlinx.coroutines.launch

class AuthViewModel(private val c: AppContainer) : ViewModel() {
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var notice by mutableStateOf<String?>(null)
        private set

    fun submit(signUp: Boolean, name: String, email: String, password: String, confirm: String, role: Role) {
        error = when {
            email.isBlank() || !email.contains("@") -> "Enter a valid email"
            password.length < 6 -> "Password must be at least 6 characters"
            signUp && name.isBlank() -> "Enter your name"
            signUp && password != confirm -> "Passwords do not match"
            else -> null
        }
        if (error != null) return
        notice = null
        loading = true
        viewModelScope.launch {
            runCatching {
                if (signUp) c.authRepository.signUp(name, email, password, role)
                else c.authRepository.signIn(email, password)
            }.onFailure { error = it.localizedMessage ?: "Something went wrong" }
            loading = false
        }
    }

    fun forgotPassword(email: String) {
        error = if (email.isBlank() || !email.contains("@")) "Enter a valid email" else null
        if (error != null) return
        notice = null
        viewModelScope.launch {
            runCatching { c.authRepository.sendPasswordReset(email) }
                .onSuccess { notice = "Password reset link sent to $email" }
                .onFailure { error = it.localizedMessage ?: "Could not send reset email" }
        }
    }
}

@Composable
fun AuthScreen() {
    val c = rememberContainer()
    val vm: AuthViewModel = viewModel { AuthViewModel(c) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(Role.MEMBER) }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    val signUp = tab == 1

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.background), endY = 1400f)
        )
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.2f), modifier = Modifier.size(96.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Hiking, null, tint = Color.White, modifier = Modifier.size(52.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Safari Group Mtwara", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text("Travel together. Explore together.", color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(28.dp))
            Card(
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                        Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Sign in") })
                        Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Create account") })
                    }
                    AnimatedVisibility(signUp) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            OutlinedTextField(
                                value = name, onValueChange = { name = it },
                                label = { Text("Full name") },
                                leadingIcon = { Icon(Icons.Default.Person, null) },
                                singleLine = true, modifier = Modifier.fillMaxWidth(),
                            )
                            Text("I am a…", style = MaterialTheme.typography.labelLarge)
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                Role.entries.forEachIndexed { i, r ->
                                    SegmentedButton(
                                        selected = role == r,
                                        onClick = { role = r },
                                        shape = SegmentedButtonDefaults.itemShape(i, Role.entries.size),
                                    ) { Text(if (r == Role.GUIDE) "Tour guide" else "Traveller") }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = email, onValueChange = { email = it },
                        label = { Text("Email") },
                        leadingIcon = { Icon(Icons.Default.Email, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = password, onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Show password")
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    AnimatedVisibility(signUp && password.isNotEmpty()) {
                        val good = password.length >= 6 && password.any { it.isLetter() } && password.any { it.isDigit() }
                        Text(
                            if (good) "Good password" else "Use 6+ characters with a letter and number",
                            color = if (good) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    AnimatedVisibility(signUp) {
                        OutlinedTextField(
                            value = confirm, onValueChange = { confirm = it },
                            label = { Text("Confirm password") },
                            leadingIcon = { Icon(Icons.Default.Lock, null) },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    vm.notice?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
                    Button(
                        onClick = { vm.submit(signUp, name, email, password, confirm, role) },
                        enabled = !vm.loading,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        if (vm.loading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text(if (signUp) "Create account" else "Sign in", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = { vm.forgotPassword(email) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Forgot password?", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
