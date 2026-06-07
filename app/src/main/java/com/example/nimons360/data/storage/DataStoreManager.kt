package com.example.nimons360.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private const val PREF_NAME = "nimons_preferences"
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = PREF_NAME)

class DataStoreManager(context: Context) {

    companion object {
        private val TOKEN_KEY = stringPreferencesKey("token")
        private val SHARE_LOCATION_KEY = booleanPreferencesKey("share_location")
    }

    private val appContext = context.applicationContext

    suspend fun saveToken(token: String) {
        appContext.dataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
    }

    fun getToken(): Flow<String?> {
        return appContext.dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { preferences ->
                preferences[TOKEN_KEY]
            }
    }

    suspend fun clearToken() {
        appContext.dataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
        }
    }

    fun getShareLocation(): Flow<Boolean> {
        return appContext.dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { preferences ->
                preferences[SHARE_LOCATION_KEY] ?: true
            }
    }

    suspend fun saveShareLocation(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[SHARE_LOCATION_KEY] = enabled
        }
    }
}
