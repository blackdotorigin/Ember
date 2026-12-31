package com.ember.streaks.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ember.streaks.domain.model.AppSnapshot
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

interface HabitRepository {
    val snapshotFlow: Flow<AppSnapshot>
    suspend fun saveSnapshot(snapshot: AppSnapshot)
}

private val Context.emberDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ember_streaks_store",
)

class DataStoreHabitRepository(
    private val context: Context,
) : HabitRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val snapshotFlow: Flow<AppSnapshot> = context.emberDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val raw = preferences[SNAPSHOT_KEY] ?: return@map AppSnapshot()
            runCatching {
                json.decodeFromString(AppSnapshot.serializer(), raw)
            }.getOrDefault(AppSnapshot())
        }

    override suspend fun saveSnapshot(snapshot: AppSnapshot) {
        val encoded = json.encodeToString(AppSnapshot.serializer(), snapshot)
        context.emberDataStore.edit { preferences ->
            preferences[SNAPSHOT_KEY] = encoded
        }
    }

    companion object {
        private val SNAPSHOT_KEY = stringPreferencesKey("app_snapshot_v1")
    }
}
