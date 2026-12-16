package com.droiddeck.launcher.gpu

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceInfoTest {
    @Test fun onlyPowerVrDriversBelowVulkan14AreOld() {
        assertEquals(true, DeviceInfo.oldPowerVrDriver("1.3.277"))
        assertEquals(false, DeviceInfo.oldPowerVrDriver("1.4.317"))
        assertEquals(false, DeviceInfo.oldPowerVrDriver(null))
        assertEquals(false, DeviceInfo.oldPowerVrDriver("unknown"))
    }

    @Test fun builtinLabelsDistinguishPowerVrFromTurnipAndGenericSystemVulkan() {
        assertEquals("System PowerVR", DeviceInfo.builtinDriverLabel(powerVr = true, runtime = true))
        assertEquals("System PowerVR", DeviceInfo.builtinDriverLabel(powerVr = true, runtime = false))
        assertEquals("the runtime's own Turnip", DeviceInfo.builtinDriverLabel(powerVr = false, runtime = true))
        assertEquals("System Vulkan", DeviceInfo.builtinDriverLabel(powerVr = false, runtime = false))
    }
}
