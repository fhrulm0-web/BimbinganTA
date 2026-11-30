package com.bimbinganta.android.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bimbinganta.android.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.bimbinganDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bimbinganta_prefs",
)

interface SessionPreferences {
    val tokenFlow: Flow<String?>
    val baseUrlFlow: Flow<String>

    suspend fun getToken(): String?
    suspend fun setToken(token: String?)
    suspend fun getBaseUrl(): String
    suspend fun setBaseUrl(url: String)
    suspend fun clearSession()
}

class DataStoreSessionPreferences(private val context: Context) : SessionPreferences {

    private val tokenKey = stringPreferencesKey("auth_token")
    private val baseUrlKey = stringPreferencesKey("api_base_url")

    override val tokenFlow: Flow<String?> = context.bimbinganDataStore.data.map { prefs ->
        prefs[tokenKey]?.takeIf { it.isNotBlank() }
    }

    override val baseUrlFlow: Flow<String> = context.bimbinganDataStore.data.map { prefs ->
        normalizeBaseUrl(prefs[baseUrlKey] ?: BuildConfig.API_BASE_URL)
    }

    override suspend fun getToken(): String? = tokenFlow.first()

    override suspend fun setToken(token: String?) {
        context.bimbinganDataStore.edit { prefs ->
            if (token.isNullOrBlank()) {
                prefs.remove(tokenKey)
            } else {
                prefs[tokenKey] = token
            }
        }
    }

    override suspend fun getBaseUrl(): String = baseUrlFlow.first()

    override suspend fun setBaseUrl(url: String) {
        val cleaned = normalizeBaseUrl(url)
        context.bimbinganDataStore.edit { prefs ->
            prefs[baseUrlKey] = cleaned
        }
    }

    override suspend fun clearSession() {
        context.bimbinganDataStore.edit { prefs ->
            prefs.remove(tokenKey)
        }
    }

    companion object {
        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return BuildConfig.API_BASE_URL.trimEnd('/')
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
        }
    }
}
