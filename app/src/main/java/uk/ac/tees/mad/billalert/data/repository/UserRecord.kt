package uk.ac.tees.mad.billalert.data.repository

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable
import uk.ac.tees.mad.billalert.core.Constants
import uk.ac.tees.mad.billalert.core.SupabaseClientProvider

@Serializable
data class UserRecord(val id: String, val email: String)

class UserRepository {
    private val client = SupabaseClientProvider.client

    suspend fun createUserRecord() {
        val user = client.auth.currentUserOrNull() ?: return
        try {
            client.postgrest[Constants.TABLE_USERS].insert(
                UserRecord(id = user.id, email = user.email ?: "")
            )
        } catch (_: Exception) {
            // Row may already exist — ignore duplicate key errors
        }
    }
}