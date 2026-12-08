package uk.ac.tees.mad.billalert.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import uk.ac.tees.mad.billalert.data.model.Bill

private val Context.billCacheDataStore by preferencesDataStore("bill_cache")

class LocalBillCache(private val context: Context) {

    private val BILLS_KEY = stringPreferencesKey("cached_bills")
    private val json = Json { ignoreUnknownKeys = true }

    // Observe cached bills as a Flow
    val billsFlow: Flow<List<Bill>> = context.billCacheDataStore.data.map { prefs ->
        val raw = prefs[BILLS_KEY] ?: return@map emptyList()
        try { json.decodeFromString<List<Bill>>(raw) } catch (_: Exception) { emptyList() }
    }

    suspend fun saveBills(bills: List<Bill>) {
        context.billCacheDataStore.edit { prefs ->
            prefs[BILLS_KEY] = json.encodeToString(bills)
        }
    }

    suspend fun clear() {
        context.billCacheDataStore.edit { it.remove(BILLS_KEY) }
    }
}