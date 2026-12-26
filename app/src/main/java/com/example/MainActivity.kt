package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.NotificationHelper
import com.example.data.FamilyRepository
import com.example.data.signOutFromGoogle
import com.example.ui.components.GirlsWallpaperBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChildHomeScreen
import com.example.ui.screens.FamilySetupScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.ParentLockScreen
import com.example.ui.theme.JawaEmmaTheme
import com.example.ui.viewmodel.ChildViewModel
import com.example.ui.viewmodel.ParentViewModel
import com.example.ui.viewmodel.SessionViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Extends FragmentActivity (required for androidx.biometric.BiometricPrompt with hardware CryptoObject).
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        setContent {
            JawaEmmaTheme(isParentMode = false) {
                JawaEmmaRootApp()
            }
        }
    }
}

@Composable
private fun JawaEmmaRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Gracefully continue either way */ }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        return
    }

    val doSignOut: () -> Unit = {
        signOutFromGoogle(credentialManager, scope) {
            currentUser = null
        }
    }

    // Key composition AND every ViewModel by uid so switching Google accounts never leaks state
    key(user.uid) {
        val sessionVm: SessionViewModel = viewModel(
            key = "session_${user.uid}",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    SessionViewModel(FamilyRepository(db), user.uid)
                }
            }
        )

        val linkState by sessionVm.memberLinkState.collectAsStateWithLifecycle()

        when (val state = linkState) {
            is UiState.Loading -> {
                GirlsWallpaperBackground {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                GirlsWallpaperBackground {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize().padding(32.dp)
                    ) {
                        Spacer(Modifier.height(120.dp))
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = doSignOut) { Text("تسجيل الخروج والمحاولة بحساب آخر") }
                    }
                }
            }
            is UiState.Success -> {
                val link = state.data
                when {
                    link == null -> {
                        FamilySetupScreen(
                            viewModel = sessionVm,
                            userDisplayName = user.displayName ?: "مستخدم",
                            userEmail = user.email.orEmpty(),
                            onSignOut = doSignOut
                        )
                    }
                    link.role == "parent" -> {
                        val parentVm: ParentViewModel = viewModel(
                            key = "parent_${user.uid}_${link.familyId}",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    ParentViewModel(FamilyRepository(db), link.familyId, user.uid)
                                }
                            }
                        )
                        val isUnlocked by parentVm.isUnlocked.collectAsStateWithLifecycle()
                        JawaEmmaTheme(isParentMode = true) {
                            if (!isUnlocked) {
                                ParentLockScreen(viewModel = parentVm, onSignOut = doSignOut)
                            } else {
                                ParentDashboardScreen(viewModel = parentVm, onSignOut = doSignOut)
                            }
                        }
                    }
                    link.role == "jawa" || link.role == "emma" -> {
                        // Strict isolation: Father dashboard NEVER renders or instantiates on a daughter's device
                        val childVm: ChildViewModel = viewModel(
                            key = "child_${user.uid}_${link.familyId}_${link.role}",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    ChildViewModel(FamilyRepository(db), link.familyId, link.role, user.uid)
                                }
                            }
                        )
                        JawaEmmaTheme(isParentMode = false) {
                            ChildHomeScreen(viewModel = childVm, onSignOut = doSignOut)
                        }
                    }
                    else -> {
                        FamilySetupScreen(
                            viewModel = sessionVm,
                            userDisplayName = user.displayName ?: "مستخدم",
                            userEmail = user.email.orEmpty(),
                            onSignOut = doSignOut
                        )
                    }
                }
            }
        }
    }
}
