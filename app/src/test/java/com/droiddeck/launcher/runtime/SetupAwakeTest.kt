package com.droiddeck.launcher.runtime

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowPowerManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class SetupAwakeTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun theProcessorStaysAwakeUntilTheLastInstallEnds() {
        val first = SetupAwake.hold(context)
        val second = SetupAwake.hold(context)
        val lock = ShadowPowerManager.getLatestWakeLock()
        assertTrue(lock.isHeld)
        first()
        first()
        assertTrue("one install is still running", lock.isHeld)
        assertTrue(SetupAwake.active.value)
        second()
        assertFalse(lock.isHeld)
        assertFalse(SetupAwake.active.value)
    }

    @Test fun aPackageInstallHoldsIt() {
        val release = RuntimeInstallService.holdForPackage(context, "Desktop")
        assertTrue(SetupAwake.active.value)
        release()
        assertEquals(false, SetupAwake.active.value)
    }
}
