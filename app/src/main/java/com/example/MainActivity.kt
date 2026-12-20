package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.FirestoreParlourDataSource
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.repository.ParlourRepository
import com.example.ui.components.AppUpdateBottomSheetHost
import com.example.ui.navigation.ParlourNavGraph
import com.example.ui.theme.KhushiBeautyTheme
import com.example.ui.viewmodel.ParlourViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KhushiBeautyTheme {
                KhushiAppRoot()
            }
        }
    }
}

@Composable
fun KhushiAppRoot() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val firebaseAuth = remember {
        runCatching { Firebase.auth }.getOrNull()
    }

    val currentUser by remember(firebaseAuth) {
        firebaseAuth?.authStateFlow() ?: flowOf(null)
    }.collectAsStateWithLifecycle(
        initialValue = runCatching { firebaseAuth?.currentUser }.getOrNull()
    )

    val parlourViewModel: ParlourViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repository = ParlourRepository.getInstance().apply {
                    initPersistence(app.applicationContext)
                }
                ParlourViewModel(repository)
            }
        }
    )

    // Silently restore existing Google session in background without blocking Customer Home
    LaunchedEffect(firebaseAuth, credentialManager) {
        if (firebaseAuth != null && credentialManager != null && firebaseAuth.currentUser == null) {
            runCatching {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = coroutineScope
                )
            }
        }
    }

    // Keep public services live for guests, and attach private user sync when signed in with Google
    LaunchedEffect(currentUser?.uid, firebaseAuth) {
        if (firebaseAuth == null) return@LaunchedEffect
        try {
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val dataSource = FirestoreParlourDataSource(db, firebaseAuth)
            val repo = ParlourRepository.getInstance()
            val user = currentUser
            if (user != null) {
                repo.attachFirestore(
                    dataSource = dataSource,
                    userDisplayName = user.displayName,
                    userEmail = user.email,
                    userPhoneNumber = user.phoneNumber
                )
            } else {
                repo.attachPublicServicesSync(dataSource)
            }
        } catch (e: Exception) {
            Log.w("KhushiAppRoot", "Firestore sync skipped on startup: ${e.message}")
        }
    }

    ParlourNavGraph(
        viewModel = parlourViewModel,
        onGoogleSignOut = {
            // Keep the live Firebase Google Cloud sync session permanently connected once linked
            // so Customer, Staff, Admin & Super Admin never have to re-connect Cloud Sync again.
            ParlourRepository.getInstance().logout()
        }
    )

    // Automatically check GitHub Releases on app open and show Update Now / Remind Later bottom sheet
    AppUpdateBottomSheetHost(viewModel = parlourViewModel)
}
