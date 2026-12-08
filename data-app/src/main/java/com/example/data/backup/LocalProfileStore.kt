package com.example.data.backup

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Persists [LocalProfile] in the content DataStore. That store is cleared by "Alle Lerndaten löschen"
 * and carried by the backup, so the profile follows the learner's data without any extra wiring.
 */
object LocalProfileStore {

    private val NAME = stringPreferencesKey(LocalProfile.KEY_NAME)
    private val INITIALS = stringPreferencesKey(LocalProfile.KEY_INITIALS)
    private val CREATED_AT = longPreferencesKey(LocalProfile.KEY_CREATED_AT)

    fun fromPreferences(prefs: Preferences): LocalProfile =
        LocalProfile.fromValues(prefs[NAME], prefs[INITIALS], prefs[CREATED_AT])

    fun flow(context: Context): Flow<LocalProfile> =
        context.applicationContext.contentDataStore.data
            .catch { emit(emptyPreferences()) }
            .map { fromPreferences(it) }
            .distinctUntilChanged()

    suspend fun load(context: Context): LocalProfile = flow(context).first()

    /** Saves name and initials; the creation day is set on the first save and never moves. */
    suspend fun save(context: Context, name: String, initials: String, nowMs: Long = System.currentTimeMillis()): LocalProfile {
        var result = LocalProfile.EMPTY
        context.applicationContext.contentDataStore.edit { prefs ->
            val updated = LocalProfile.saved(fromPreferences(prefs), name, initials, nowMs)
            prefs[NAME] = updated.displayName
            prefs[INITIALS] = updated.avatarInitials
            prefs[CREATED_AT] = updated.createdAtMs
            result = updated
        }
        return result
    }

    /** Removes the profile keys (the full wipe clears the whole store as well). */
    suspend fun delete(context: Context) {
        context.applicationContext.contentDataStore.edit { prefs ->
            prefs.remove(NAME)
            prefs.remove(INITIALS)
            prefs.remove(CREATED_AT)
        }
    }
}
