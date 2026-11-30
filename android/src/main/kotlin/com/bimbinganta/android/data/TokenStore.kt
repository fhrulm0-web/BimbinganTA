package com.bimbinganta.android.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.bimbinganDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bimbinganta_local_prefs",
)

interface SessionPreferences {
    val activeStudentIdFlow: Flow<String?>

    suspend fun getActiveStudentId(): String?
    suspend fun setActiveStudentId(studentId: String?)
    suspend fun clearSession()
}

class DataStoreSessionPreferences(private val context: Context) : SessionPreferences {

    private val activeStudentKey = stringPreferencesKey("active_student_id")

    override val activeStudentIdFlow: Flow<String?> = context.bimbinganDataStore.data.map { prefs ->
        prefs[activeStudentKey]?.takeIf { it.isNotBlank() }
    }

    override suspend fun getActiveStudentId(): String? = activeStudentIdFlow.first()

    override suspend fun setActiveStudentId(studentId: String?) {
        context.bimbinganDataStore.edit { prefs ->
            if (studentId.isNullOrBlank()) {
                prefs.remove(activeStudentKey)
            } else {
                prefs[activeStudentKey] = studentId
            }
        }
    }

    override suspend fun clearSession() {
        context.bimbinganDataStore.edit { prefs ->
            prefs.remove(activeStudentKey)
        }
    }
}
