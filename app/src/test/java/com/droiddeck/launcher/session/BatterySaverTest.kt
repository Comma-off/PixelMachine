package com.droiddeck.launcher.session

import android.content.Context
import android.os.Build
import com.droiddeck.launcher.gpu.TensorSoc
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BatterySaverTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val soc = Build.SOC_MODEL
    private val panel = 2856 to 1280

    @Before fun clear() {
        context.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After fun restore() = ReflectionHelpers.setStaticField(Build::class.java, "SOC_MODEL", soc)

    private fun chip(model: String) = ReflectionHelpers.setStaticField(Build::class.java, "SOC_MODEL", model)

    private fun steam(portrait: Boolean = false) =
        SessionDisplay.resolveChoice(panel, SessionPrefs.resolutionChoice(context, "steam", panel, portrait), portrait)

    @Test fun powerVrTensorsDrawSteamAt720pUntilAnotherSizeIsPicked() {
        chip("Tensor G6")
        assertEquals(TensorSoc.G6, TensorSoc.current())
        assertEquals(1606 to 720, steam())
        assertEquals(720 to 1606, steam(portrait = true))
        SessionPrefs.setResolutionChoice(context, "steam", SessionDisplay.MATCH_SCREEN)
        assertEquals(panel, steam())
    }

    @Test fun otherChipsStillFillThePanel() {
        chip("Tensor G4")
        assertEquals(panel, steam())
    }

    @Test fun theSaverLowersALargerPictureAndLeavesASmallerOne() {
        chip("Tensor G6")
        SessionPrefs.setResolutionChoice(context, "steam", "1080p")
        SessionPrefs.setBatterySaver(context, true)
        assertEquals(1606 to 720, steam())
        SessionPrefs.setResolutionChoice(context, "steam", "960x540")
        assertEquals(960 to 540, steam())
        SessionPrefs.setResolutionChoice(context, "steam", "1080p")
        SessionPrefs.setBatterySaver(context, false)
        assertEquals("1080p", SessionPrefs.resolutionChoice(context, "steam", panel))
    }

    @Test fun theSaverHoldsDirectXGamesAndLightensSteam() {
        assertTrue(SessionPrefs.batterySaverEnvironment(context).isEmpty())
        SessionPrefs.setBatterySaver(context, true)
        assertEquals(listOf("DXVK_FRAME_RATE=30", "VKD3D_FRAME_RATE=30"), SessionPrefs.batterySaverEnvironment(context))
        assertTrue("DD_STEAM_UI_LITE=1" in SessionPrefs.steamUiEnvironment(context, onProcessor = false))
        SessionPrefs.setSteamUiLite(context, SessionPrefs.STEAM_UI_OFF)
        assertTrue("DD_STEAM_UI_LITE=0" in SessionPrefs.steamUiEnvironment(context, onProcessor = false))
    }
}
