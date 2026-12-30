package app.devflip

data class Preferences(
    val usbOn: Boolean = true,
    val awakeOn: Boolean = true,
    val awakeOff: Boolean = true,
    val haptics: Boolean = true,
)

enum class Option { USB_ON, AWAKE_ON, AWAKE_OFF, HAPTICS }
enum class Outcome { IDLE, APPLIED, PARTIAL, UNVERIFIED, LOCKED, DENIED }

data class DevModeState(
    val granted: Boolean = false,
    val developer: Boolean? = null,
    val usb: Boolean? = null,
    val awake: Boolean? = null,
    val busy: Boolean = false,
    val result: Outcome = Outcome.IDLE,
    val active: Boolean? = null,
)

internal enum class Setting { DEVELOPER, USB, AWAKE }

internal fun Preferences.steps(enable: Boolean): List<Setting> = buildList {
    if (enable) {
        add(Setting.DEVELOPER)
        if (usbOn) add(Setting.USB)
        if (awakeOn) add(Setting.AWAKE)
    } else {
        if (awakeOff) add(Setting.AWAKE)
        add(Setting.USB)
        add(Setting.DEVELOPER)
    }
}

// On builds that redact these two flags, a read of 0 is indistinguishable from OFF.
internal fun debugValue(raw: Int?, sdk: Int, observedOne: Boolean = false): Boolean? = when (raw) {
    1 -> true
    0 -> if (sdk >= 37 && !observedOne) null else false
    else -> null
}

internal const val USB_POWER = 2 // BatteryManager.BATTERY_PLUGGED_USB
internal fun Int.withUsbPower(enable: Boolean): Int =
    if (enable) this or USB_POWER else this and USB_POWER.inv()

internal fun DevModeState.read(setting: Setting): Boolean? = when (setting) {
    Setting.DEVELOPER -> developer
    Setting.USB -> usb
    Setting.AWAKE -> awake
}

internal fun DevModeState.mode(options: Preferences): Boolean? = developer?.takeIf { enabled ->
    options.steps(enabled).all { read(it) == enabled }
}

internal fun DevModeState.verify(steps: List<Setting>, enable: Boolean, accepted: Boolean): Outcome = when {
    !granted -> Outcome.DENIED
    !accepted || steps.any { read(it) == !enable } -> Outcome.PARTIAL
    steps.any { read(it) == null } -> Outcome.UNVERIFIED
    else -> Outcome.APPLIED
}
