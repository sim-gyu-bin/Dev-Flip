package app.devflip

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Build
import android.os.UserManager
import android.provider.Settings.Global
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

private val Setting.key: String get() = when (this) {
    Setting.DEVELOPER -> Global.DEVELOPMENT_SETTINGS_ENABLED
    Setting.USB -> Global.ADB_ENABLED
    Setting.AWAKE -> Global.STAY_ON_WHILE_PLUGGED_IN
}

internal class DevModeController(
    private val context: Context,
    private val store: PreferencesRepository,
) {
    private val resolver = context.contentResolver
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val users = context.getSystemService(UserManager::class.java)

    private fun granted() = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
        PackageManager.PERMISSION_GRANTED

    private fun raw(setting: Setting): Int? = try {
        Global.getString(resolver, setting.key)?.toIntOrNull()
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private val boot by lazy {
        try {
            Global.getInt(resolver, Global.BOOT_COUNT, -1)
        } catch (_: SecurityException) {
            -1
        }
    }

    private suspend fun debugFlag(setting: Setting): Boolean? {
        val value = raw(setting) ?: return null
        val readable = Build.VERSION.SDK_INT >= 37 && boot >= 0 && store.observedOne(setting, boot, value)
        return debugValue(value, Build.VERSION.SDK_INT, readable)
    }

    suspend fun snapshot(options: Preferences): DevModeState {
        val state = DevModeState(
            granted = granted(),
            developer = debugFlag(Setting.DEVELOPER),
            usb = debugFlag(Setting.USB),
            awake = raw(Setting.AWAKE)?.let { it and USB_POWER != 0 },
        )
        return state.copy(active = state.mode(options))
    }

    private fun write(setting: Setting, enable: Boolean): Boolean {
        // Read-modify-write: do not clear another charger's stay-awake flag.
        val value = when (setting) {
            Setting.AWAKE -> raw(setting)?.withUsbPower(enable) ?: return false
            else -> if (enable) 1 else 0
        }
        return try {
            Global.putInt(resolver, setting.key, value)
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    suspend fun apply(enable: Boolean, options: Preferences): DevModeState {
        val before = snapshot(options)
        if (!before.granted) return before.copy(result = Outcome.DENIED)
        if (enable && users.hasUserRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES)) {
            return before.copy(result = Outcome.PARTIAL)
        }
        val steps = options.steps(enable)
        var accepted = true
        for (step in steps) {
            if (keyguard.isDeviceLocked || keyguard.isKeyguardLocked) {
                return snapshot(options).copy(result = Outcome.LOCKED)
            }
            if (before.read(step) == enable) continue
            if (!write(step, enable)) {
                accepted = false
                // Never open a debugging channel after a rejected master switch. On OFF,
                // continue disabling debugging even if another step was rejected.
                if (enable && step == Setting.DEVELOPER) break
            }
        }
        delay(250) // One bounded read-back after asynchronous system setting observers run.
        val after = snapshot(options)
        return after.copy(result = after.verify(steps, enable, accepted))
    }

    val changes = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        for (setting in Setting.entries) {
            try {
                resolver.registerContentObserver(Global.getUriFor(setting.key), false, observer)
            } catch (_: SecurityException) {
                // Some builds restrict observation. Resume and explicit refresh still read state.
            }
        }
        trySend(Unit)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.conflate()
}
