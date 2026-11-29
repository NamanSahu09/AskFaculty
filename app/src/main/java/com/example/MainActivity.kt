package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.AskFacultyRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.navigation.MainAppNavigation
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AskFacultyTheme
import com.example.ui.theme.ProvideResponsiveMetrics
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private const val PREFS_NAME = "askfaculty_prefs"
private const val KEY_THEME_MODE = "theme_mode"

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedModeName = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        val initialThemeMode = AppThemeMode.entries.firstOrNull { it.name == savedModeName }
            ?: AppThemeMode.SYSTEM

        setContent {
            var themeMode by remember { mutableStateOf(initialThemeMode) }

            val onToggleThemeMode: () -> Unit = {
                val nextMode = themeMode.next()
                themeMode = nextMode
                prefs.edit().putString(KEY_THEME_MODE, nextMode.name).apply()
            }

            AskFacultyTheme(themeMode = themeMode) {
                ProvideResponsiveMetrics(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        val repository = remember { AskFacultyRepository(this@MainActivity) }
                        val auth = remember { Firebase.auth }
                        val currentUser by auth.authStateFlow()
                            .collectAsStateWithLifecycle(initialValue = auth.currentUser)

                        val user = currentUser
                        if (user == null) {
                            AuthScreen(
                                repository = repository,
                                themeMode = themeMode,
                                onToggleThemeMode = onToggleThemeMode
                            )
                        } else {
                            MainAppNavigation(
                                currentUserId = user.uid,
                                repository = repository,
                                themeMode = themeMode,
                                onToggleThemeMode = onToggleThemeMode
                            )
                        }
                    }
                }
            }
        }
    }
}
