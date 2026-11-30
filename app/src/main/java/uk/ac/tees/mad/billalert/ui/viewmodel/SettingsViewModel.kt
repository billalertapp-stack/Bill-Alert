package uk.ac.tees.mad.billalert.ui.viewmodel

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uk.ac.tees.mad.billalert.core.Constants
import uk.ac.tees.mad.billalert.core.SupabaseClientProvider

private val Context.dataStore by preferencesDataStore(Constants.DATASTORE_NAME)

data class SettingsUiState(
    val notificationsEnabled: Boolean = true,
    val isLoggedOut: Boolean          = false,
    val isLoading: Boolean            = false
)

class SettingsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val NOTIFICATIONS_KEY = booleanPreferencesKey(Constants.KEY_NOTIFICATIONS_ENABLED)

    fun loadPreferences(context: Context) {
        viewModelScope.launch {
            context.dataStore.data
                .map { prefs -> prefs[NOTIFICATIONS_KEY] ?: true }
                .collect { enabled ->
                    _uiState.update { it.copy(notificationsEnabled = enabled) }
                }
        }
    }

    fun toggleNotifications(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            context.dataStore.edit { prefs ->
                prefs[NOTIFICATIONS_KEY] = enabled
            }
            _uiState.update { it.copy(notificationsEnabled = enabled) }
        }
    }

    fun clearLocalCache(context: Context) {
        viewModelScope.launch {
            context.dataStore.edit { it.clear() }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                SupabaseClientProvider.client.auth.signOut()
            } catch (_: Exception) { }
            _uiState.update { it.copy(isLoading = false, isLoggedOut = true) }
        }
    }
}