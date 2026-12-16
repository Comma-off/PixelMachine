package com.droiddeck.launcher.session

import com.droiddeck.launcher.gpu.TensorSoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PowerVrSteamUiTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Before fun clear() { context.getSharedPreferences("session", 0).edit().clear().commit() }

    @Test fun automaticLightensSteamWhereTheProcessorDrawsIt() {
        assertEquals(listOf("DD_STEAM_UI_LITE=1", "DD_STEAM_DOWNLOAD_PAUSE=1"), SessionPrefs.steamUiEnvironment(context, onProcessor = true))
        assertEquals(emptyList<String>(), SessionPrefs.steamUiEnvironment(context, onProcessor = false))
    }

    @Test fun aChoiceWinsOverAutomatic() {
        SessionPrefs.setSteamUiLite(context, SessionPrefs.STEAM_UI_OFF)
        assertEquals(listOf("DD_STEAM_UI_LITE=0", "DD_STEAM_DOWNLOAD_PAUSE=1"), SessionPrefs.steamUiEnvironment(context, onProcessor = true))
    }

    @Test fun theTensorG6DrawsSteamOnTheGpuUnlessTurnedOff() {
        assertEquals(true, SessionPrefs.steamGpuDrawingShown(context, true, TensorSoc.G6))
        assertEquals(false, SessionPrefs.steamGpuDrawingShown(context, true, TensorSoc.G5))
        assertEquals(false, SessionPrefs.steamGpuDrawingShown(context, true, null))
        SessionPrefs.setSteamGpuCompositing(context, false)
        assertEquals(false, SessionPrefs.steamGpuDrawingShown(context, true, TensorSoc.G6))
    }

    @Test fun onlyThePowerVrTensorsHoldTheRateDown() {
        assertEquals(60, TensorSoc.G5.refreshMax())
        assertEquals(60, TensorSoc.G6.refreshMax())
        assertNull(TensorSoc.G4.refreshMax())
    }
}
