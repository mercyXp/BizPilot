package com.inventra.android.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.SessionPreferences
import com.inventra.android.data.remote.SupabaseProvider
import com.inventra.android.data.seed.DemoDataSeeder
import com.inventra.android.data.sync.SyncCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val supabase: SupabaseClient,
    private val sessionPreferences: SessionPreferences,
    private val demoDataSeeder: DemoDataSeeder,
    private val syncCoordinator: SyncCoordinator
) : ViewModel() {

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    val isSupabaseConfigured: Boolean = SupabaseProvider.isConfigured

    init {
        viewModelScope.launch {
            demoDataSeeder.ensureSeededIfEmpty()
            syncCoordinator.schedulePeriodicSync()
            syncCoordinator.refreshSyncBadge()
        }

        viewModelScope.launch {
            combine(
                supabase.auth.sessionStatus,
                sessionPreferences.prefs
            ) { status, prefs ->
                _isDarkMode.value = prefs.isDarkMode
                val authed = status is SessionStatus.Authenticated
                if (authed) {
                    val user = supabase.auth.currentUserOrNull()
                    if (user != null) {
                        val name = user.email?.substringBefore("@")
                            ?.replaceFirstChar { it.uppercase() }
                            ?: prefs.userName
                        sessionPreferences.setUserProfile(
                            userId = user.id,
                            name = name,
                            email = user.email ?: prefs.userEmail,
                            role = prefs.userRole
                        )
                    }
                }
                authed || prefs.isOfflineDemoMode
            }.collect { loggedIn ->
                _isLoggedIn.value = loggedIn
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                if (!SupabaseProvider.isConfigured) {
                    sessionPreferences.setUserProfile(
                        userId = "local-${email.hashCode()}",
                        name = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                        email = email,
                        role = "Store Owner"
                    )
                    sessionPreferences.setOfflineDemoMode(true)
                    demoDataSeeder.ensureSeededIfEmpty()
                    return@launch
                }
                supabase.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
                demoDataSeeder.ensureSeededIfEmpty()
                syncCoordinator.syncAll()
            } catch (e: Exception) {
                _error.value = e.message ?: "Sign in failed. Check credentials or try Offline Mode."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun signUpWithEmail(fullName: String, email: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                if (!SupabaseProvider.isConfigured) {
                    sessionPreferences.setUserProfile(
                        userId = "local-${email.hashCode()}",
                        name = fullName.ifBlank { "Aaron Mwamba" },
                        email = email,
                        role = "Store Owner"
                    )
                    sessionPreferences.setOfflineDemoMode(true)
                    demoDataSeeder.ensureSeededIfEmpty()
                    return@launch
                }
                supabase.auth.signUpWith(Email) {
                    this.email = email
                    this.password = password
                }
                sessionPreferences.setUserProfile(
                    userId = "pending",
                    name = fullName.ifBlank { email.substringBefore("@") },
                    email = email,
                    role = "Store Owner"
                )
                demoDataSeeder.ensureSeededIfEmpty()
            } catch (e: Exception) {
                _error.value = e.message ?: "Sign up failed"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun signInWithGoogle() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                if (!SupabaseProvider.isConfigured) {
                    _error.value = "Set SUPABASE_ANON_KEY in local.properties for Google OAuth, or use Offline Mode below."
                    return@launch
                }
                supabase.auth.signInWith(Google)
            } catch (e: Exception) {
                _error.value = e.message ?: "Google sign in failed"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun continueOfflineDemo() {
        viewModelScope.launch {
            _isLoading.value = true
            demoDataSeeder.ensureSeededIfEmpty()
            sessionPreferences.setOfflineDemoMode(true)
            _isLoading.value = false
        }
    }

    fun toggleDarkMode(dark: Boolean) {
        viewModelScope.launch {
            sessionPreferences.setDarkMode(dark)
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                if (SupabaseProvider.isConfigured) {
                    supabase.auth.signOut()
                }
            } catch (_: Exception) {
            }
            sessionPreferences.setOfflineDemoMode(false)
        }
    }

    fun clearError() {
        _error.value = null
    }
}
