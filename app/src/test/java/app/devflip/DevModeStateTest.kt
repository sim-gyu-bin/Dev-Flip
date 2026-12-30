package app.devflip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DevModeStateTest {
    private val all = Preferences()
    private val on = DevModeState(granted = true, developer = true, usb = true, awake = true)

    @Test fun usbPowerRoundTripPreservesOtherChargers() {
        assertEquals(13, 15.withUsbPower(false))
        assertEquals(15, 13.withUsbPower(true))
        assertEquals(2, 0.withUsbPower(true))
        assertEquals(0, 2.withUsbPower(false))
    }

    @Test fun hiddenFlagsDoNotProveDebuggingIsOff() {
        assertEquals(false, debugValue(0, 36))
        assertNull(debugValue(0, 37))
        assertEquals(true, debugValue(1, 37))
        assertNull(debugValue(null, 31))
        val hidden = DevModeState(granted = true, awake = false)
        assertNull(hidden.mode(all))
        assertEquals(Outcome.UNVERIFIED, hidden.verify(all.steps(false), false, true))
    }

    @Test fun visibleFlagsAllowOffAndNextToggleWithoutTreatingHiddenUsbAsOff() {
        val off = debugValue(0, 37, observedOne = true)
        val state = DevModeState(granted = true, developer = off, usb = off, awake = false)
        assertEquals(false, state.mode(all))
        assertEquals(Outcome.APPLIED, state.verify(all.steps(false), false, true))
        assertNull(state.copy(usb = debugValue(0, 37)).mode(all))
        assertNull(debugValue(null, 37, observedOne = true))
    }

    @Test fun readBackAndPermissionOutrankProviderAcceptance() {
        val steps = all.steps(true)
        assertEquals(Outcome.APPLIED, on.verify(steps, true, true))
        assertEquals(Outcome.PARTIAL, on.copy(usb = false).verify(steps, true, true))
        assertEquals(Outcome.PARTIAL, on.copy(usb = null).verify(steps, true, false))
        assertEquals(Outcome.DENIED, on.copy(granted = false).verify(steps, true, true))
        assertNull(on.copy(awake = false).mode(all))
    }

    @Test fun optOutDoesNotPreventUsbShutdown() {
        val options = all.copy(usbOn = false, awakeOn = false, awakeOff = false)
        assertEquals(true, on.copy(usb = false, awake = null).mode(options))
        assertNull(on.copy(developer = false).mode(options))
        assertEquals(false, on.copy(developer = false, usb = false).mode(options))
        assertEquals(listOf(Setting.DEVELOPER), options.steps(true))
        assertEquals(listOf(Setting.USB, Setting.DEVELOPER), options.steps(false))
    }

    @Test fun shutdownClosesUsbBeforeTheMasterSwitch() {
        assertEquals(listOf(Setting.DEVELOPER, Setting.USB, Setting.AWAKE), all.steps(true))
        assertEquals(listOf(Setting.AWAKE, Setting.USB, Setting.DEVELOPER), all.steps(false))
    }
}
