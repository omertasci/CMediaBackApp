package com.cmedia.backapp.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cmedia.backapp.scheduler.ScheduledJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object AppPrefs {
    private val Context.dataStore by preferencesDataStore(name = "prefs")

    private val KEY_SHARED_TREE_URI = stringPreferencesKey("shared_tree_uri")
    private val KEY_PORT = stringPreferencesKey("port") // stored as string for simplicity
    private val KEY_SCHEDULED_JOBS = stringPreferencesKey("scheduled_jobs")

    fun sharedTreeUriFlow(context: Context): Flow<String?> =
        context.dataStore.data.map { it[KEY_SHARED_TREE_URI] }

    fun portFlow(context: Context): Flow<Int> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_PORT]?.toIntOrNull() ?: 8080
        }

    suspend fun setSharedTreeUri(context: Context, uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) prefs.remove(KEY_SHARED_TREE_URI) else prefs[KEY_SHARED_TREE_URI] = uri
        }
    }

    suspend fun setPort(context: Context, port: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PORT] = port.toString()
        }
    }

    suspend fun getScheduledJobs(context: Context): List<ScheduledJob> {
        val json = context.dataStore.data.first()[KEY_SCHEDULED_JOBS]
        return if (json.isNullOrEmpty()) {
            emptyList()
        } else {
            try {
                Json.decodeFromString<List<ScheduledJob>>(json)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun setScheduledJobs(context: Context, jobs: List<ScheduledJob>) {
        val json = Json.encodeToString(jobs)
        context.dataStore.edit { prefs ->
            prefs[KEY_SCHEDULED_JOBS] = json
        }
    }
}
