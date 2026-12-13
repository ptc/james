package dev.ptc.james.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.ptc.james.domain.model.FolderAssignment
import dev.ptc.james.domain.model.ThemeMode
import dev.ptc.james.domain.repository.AssignmentRepository
import kotlinx.coroutines.flow.first

// DataStore-Instanz der App (Datei "james_settings.preferences_pb" im App-Speicher)
private val Context.assignmentDataStore: DataStore<Preferences> by preferencesDataStore(name = "james_settings")

private val KEY_ROOT_PATH = stringPreferencesKey("root_path")
private val KEY_ASSIGNMENTS = stringPreferencesKey("assignments")
private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
private val KEY_JAMES_CONFIG = booleanPreferencesKey("james_config_enabled")

/**
 * DataStore-basierte Implementierung des [AssignmentRepository].
 */
class AssignmentRepositoryImpl(private val context: Context) : AssignmentRepository {

    private val store get() = context.assignmentDataStore

    override suspend fun getRootPath(): String? = store.data.first()[KEY_ROOT_PATH]

    override suspend fun setRootPath(path: String) {
        store.edit { it[KEY_ROOT_PATH] = path }
    }

    override suspend fun getAssignments(): List<FolderAssignment> =
        AssignmentCodec.decode(store.data.first()[KEY_ASSIGNMENTS])

    override suspend fun setAssignments(assignments: List<FolderAssignment>) {
        store.edit { it[KEY_ASSIGNMENTS] = AssignmentCodec.encode(assignments) }
    }

    override suspend fun getThemeMode(): ThemeMode =
        ThemeMode.fromKey(store.data.first()[KEY_THEME_MODE])

    override suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[KEY_THEME_MODE] = mode.key }
    }

    override suspend fun getJamesConfigEnabled(): Boolean =
        store.data.first()[KEY_JAMES_CONFIG] ?: true // Default: an

    override suspend fun setJamesConfigEnabled(enabled: Boolean) {
        store.edit { it[KEY_JAMES_CONFIG] = enabled }
    }
}
