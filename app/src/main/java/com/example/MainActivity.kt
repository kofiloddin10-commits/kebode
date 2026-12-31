package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.remote.RemoteInputManager
import com.example.data.repository.KeyLinkRepository
import com.example.data.repository.SettingsDataStore
import com.example.ui.auth.AuthScreen
import com.example.ui.navigation.KeyLinkApp
import com.example.ui.theme.KeyLinkTheme
import com.example.viewmodel.KeyLinkViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KeyLinkRoot()
        }
    }
}

@Composable
private fun KeyLinkRoot() {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        KeyLinkTheme(darkTheme = true) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        key(user.uid) {
            val appContext = context.applicationContext
            val viewModel: KeyLinkViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val db = FirebaseFirestore.getInstance(
                            appContext.getString(R.string.firestore_database_id)
                        )
                        KeyLinkViewModel(
                            currentUserId = user.uid,
                            currentUserEmail = user.email.orEmpty(),
                            emailVerified = user.isEmailVerified,
                            repository = KeyLinkRepository(db),
                            settingsStore = SettingsDataStore(appContext),
                            remoteManager = RemoteInputManager(appContext)
                        )
                    }
                }
            )
            val localSettings by viewModel.localSettings.collectAsStateWithLifecycle()
            KeyLinkTheme(darkTheme = localSettings.darkTheme) {
                KeyLinkApp(
                    viewModel = viewModel,
                    userEmail = user.email.orEmpty()
                )
            }
        }
    }
}
