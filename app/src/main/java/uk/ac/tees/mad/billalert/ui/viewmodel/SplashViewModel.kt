package uk.ac.tees.mad.billalert.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import uk.ac.tees.mad.billalert.core.SupabaseClientProvider

sealed class SplashUiState {
    data object Loading : SplashUiState()
    data object Authenticated : SplashUiState()
    data object Unauthenticated : SplashUiState()
}

class SplashViewModel : ViewModel() {

    companion object {
        private const val TAG = "AUTH_DEBUG"
    }

    private val _uiState = MutableStateFlow<SplashUiState>(SplashUiState.Loading)
    val uiState: StateFlow<SplashUiState> = _uiState

    init {
        observeAuthStatus()
        checkSession()
    }

    private fun observeAuthStatus() {
        viewModelScope.launch {
            try {
                SupabaseClientProvider.client.auth.sessionStatus.collect {
                    Log.d(TAG, "Session Status = $it")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error observing auth state", e)
            }
        }
    }

    private fun checkSession() {
        viewModelScope.launch {

            delay(1500)

            try {

                Log.d(TAG, "========== SPLASH CHECK ==========")

                val auth = SupabaseClientProvider.client.auth

                val user = auth.currentUserOrNull()
                val session = auth.currentSessionOrNull()

                Log.d(TAG, "Current User    : $user")
                Log.d(TAG, "Current Session : $session")

                if (session != null) {

                    Log.d(TAG, "ACCESS TOKEN:")
                    Log.d(TAG, session.accessToken)

                    Log.d(TAG, "REFRESH TOKEN:")
                    Log.d(TAG, session.refreshToken)

                    Log.d(TAG, "USER ID:")
                    Log.d(TAG, session.user?.id ?: "NULL")
                }

                _uiState.value =
                    if (session != null) {
                        Log.d(TAG, "User is authenticated")
                        SplashUiState.Authenticated
                    } else {
                        Log.d(TAG, "Session is NULL")
                        SplashUiState.Unauthenticated
                    }

            } catch (e: Exception) {

                Log.e(TAG, "Session check failed", e)

                _uiState.value = SplashUiState.Unauthenticated
            }
        }
    }
}