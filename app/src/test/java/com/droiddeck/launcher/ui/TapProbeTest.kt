package com.droiddeck.launcher.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-port", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TapProbeTest {
    @get:Rule val compose = createRobolectricComposeRule()
    private fun save(s: String) = java.io.File("build/preview-renders/probe.txt").run { parentFile!!.mkdirs(); appendText("PROBE $s\n") }

    @Test fun zoomRow() {
        val value = mutableStateOf(1f)
        val log = StringBuilder("row")
        compose.setContent { DroidDeckTheme { Box(Modifier.width(300.dp)) { GameZoomRow(value.value, { Modifier }) { value.value = it } } } }
        val slider = compose.onNodeWithTag("game-zoom-slider")
        for (x in listOf(2f, 5f, 8f, 11f, 14f, 17f, 20f, 30f)) {
            slider.performTouchInput { click(center) }; compose.waitForIdle(); val mid = value.value
            slider.performTouchInput { click(Offset(x, center.y)) }; compose.waitForIdle()
            log.append(" x$x:$mid>${value.value}")
        }
        for (x in listOf(2f, 8f, 14f, 20f)) {
            slider.performTouchInput { click(center) }; compose.waitForIdle()
            slider.performTouchInput { click(Offset(width - x, center.y)) }; compose.waitForIdle()
            log.append(" right$x:${value.value}")
        }
        save(log.toString())
    }

    @Test fun plain() {
        for (pad in listOf(0, 40)) {
        }
        val value = mutableFloatStateOf(0.5f)
        val log = StringBuilder("plain padded 40")
        compose.setContent { DroidDeckTheme { Box(Modifier.width(360.dp).padding(horizontal = 40.dp)) { Slider(value.floatValue, { value.floatValue = it }, Modifier.testTag("s")) } } }
        for (x in listOf(2f, 5f, 8f, 11f, 14f, 17f, 20f, 30f)) {
            compose.onNodeWithTag("s").performTouchInput { click(center) }; compose.waitForIdle()
            compose.onNodeWithTag("s").performTouchInput { click(Offset(x, center.y)) }; compose.waitForIdle()
            log.append(" x$x:${value.floatValue}")
        }
        save(log.toString())
    }
}
