package com.mcallzbl.screenshotsorter.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
){
    private object Keys{
        val SELECTED_DIR_URI: Preferences.Key<String> = stringPreferencesKey("selected_dir_uri")
    }

    val selectedDirUri: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.SELECTED_DIR_URI]
    }

    suspend fun setSelectedDirUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) prefs.remove(Keys.SELECTED_DIR_URI) else prefs[Keys.SELECTED_DIR_URI] = uri
        }
    }
}

