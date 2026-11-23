package id.bri.mitrapemberdaya.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "mitra_prefs")

/** Preferensi ringan: flag seed sekali jalan & id mitra yang sedang login (mock). */
@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val seedDoneKey = booleanPreferencesKey("seed_done")
    private val loggedInPartnerKey = longPreferencesKey("logged_in_partner_id")

    private val authTokenKey = stringPreferencesKey("auth_token")

    // TODO production: simpan token terenkripsi (Keystore), bukan DataStore polos.
    suspend fun getAuthToken(): String? =
        context.dataStore.data.map { it[authTokenKey] }.first()

    suspend fun setAuthToken(token: String?) {
        context.dataStore.edit { prefs ->
            if (token == null) prefs.remove(authTokenKey) else prefs[authTokenKey] = token
        }
    }

    suspend fun isSeedDone(): Boolean =
        context.dataStore.data.map { it[seedDoneKey] ?: false }.first()

    suspend fun setSeedDone(done: Boolean) {
        context.dataStore.edit { it[seedDoneKey] = done }
    }

    val loggedInPartnerIdFlow: Flow<Long?> =
        context.dataStore.data.map { it[loggedInPartnerKey] }

    suspend fun getLoggedInPartnerId(): Long? =
        context.dataStore.data.map { it[loggedInPartnerKey] }.first()

    suspend fun setLoggedInPartnerId(id: Long?) {
        context.dataStore.edit { prefs ->
            if (id == null) prefs.remove(loggedInPartnerKey) else prefs[loggedInPartnerKey] = id
        }
    }
}
