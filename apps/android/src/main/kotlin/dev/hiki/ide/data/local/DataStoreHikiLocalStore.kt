package dev.hiki.ide.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.hiki.ide.data.ProjectSummary
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.hikiDataStore: DataStore<Preferences> by preferencesDataStore(name = "hiki")

/** [HikiLocalStore] backed by Preferences DataStore. */
class DataStoreHikiLocalStore private constructor(
    private val dataStore: DataStore<Preferences>,
) : HikiLocalStore {

    constructor(context: Context) : this(context.applicationContext.hikiDataStore)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val preferences: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override val projects: Flow<List<ProjectSummary>> = preferences.map { stored ->
        stored[PROJECTS]?.let(::decodeProjects).orEmpty()
    }

    override val settings: Flow<UserSettings> = preferences.map { it.toUserSettings() }

    override fun note(projectId: String): Flow<String> =
        preferences.map { it[noteKey(projectId)].orEmpty() }

    override suspend fun replaceProjects(projects: List<ProjectSummary>) {
        dataStore.edit { it[PROJECTS] = json.encodeToString(projects) }
    }

    override suspend fun upsertProject(project: ProjectSummary) {
        dataStore.edit { stored ->
            val updated = stored[PROJECTS].let(::decodeProjects).filterNot { it.id == project.id } + project
            stored[PROJECTS] = json.encodeToString(updated)
        }
    }

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        dataStore.edit { stored ->
            val updated = transform(stored.toUserSettings())
            stored[THEME_MODE] = updated.themeMode.name
            stored[DYNAMIC_COLOR] = updated.dynamicColor
            stored[EXPRESSIVE_MOTION] = updated.expressiveMotion
        }
    }

    override suspend fun setNote(projectId: String, text: String) {
        dataStore.edit { stored ->
            if (text.isEmpty()) stored.remove(noteKey(projectId)) else stored[noteKey(projectId)] = text
        }
    }

    private fun decodeProjects(value: String?): List<ProjectSummary> =
        value?.let { runCatching { json.decodeFromString<List<ProjectSummary>>(it) }.getOrNull() }.orEmpty()

    private fun Preferences.toUserSettings(): UserSettings = UserSettings(
        themeMode = this[THEME_MODE]
            ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
            ?: ThemeMode.System,
        dynamicColor = this[DYNAMIC_COLOR] ?: true,
        expressiveMotion = this[EXPRESSIVE_MOTION] ?: true,
    )

    private companion object {
        val PROJECTS = stringPreferencesKey("projects")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val EXPRESSIVE_MOTION = booleanPreferencesKey("expressive_motion")

        fun noteKey(projectId: String) = stringPreferencesKey("note_$projectId")
    }
}
