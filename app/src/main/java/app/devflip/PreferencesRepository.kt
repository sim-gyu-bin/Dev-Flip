package app.devflip

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.first

private val Context.settings by preferencesDataStore(name = "options")

internal class PreferencesRepository(context: Context) {
    private val store = context.settings
    private val keys = Option.entries.associateWith { booleanPreferencesKey(it.name) }

    // Store only evidence that the OS exposed a genuine 1, never the last requested mode.
    // A reboot (including an OS update) invalidates this evidence for each key independently.
    suspend fun observedOne(setting: Setting, boot: Int, raw: Int): Boolean {
        val key = intPreferencesKey("readable_${setting.name}")
        return try {
            if (store.data.first()[key] == boot) return true
            if (raw == 1) store.edit { it[key] = boot }
            raw == 1
        } catch (_: IOException) {
            false
        }
    }

    suspend fun load(): Preferences {
        val values = store.data.first()
        return Preferences(
            usbOn = values[keys.getValue(Option.USB_ON)] ?: true,
            awakeOn = values[keys.getValue(Option.AWAKE_ON)] ?: true,
            awakeOff = values[keys.getValue(Option.AWAKE_OFF)] ?: true,
            haptics = values[keys.getValue(Option.HAPTICS)] ?: true,
        )
    }

    suspend fun update(option: Option, enabled: Boolean) {
        store.edit { it[keys.getValue(option)] = enabled }
    }
}
