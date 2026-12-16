package com.droiddeck.launcher.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TapProbeTest {
    @get:Rule val compose = createRobolectricComposeRule()

    @Test fun tabs() {
        val selected = mutableIntStateOf(0)
        val log = StringBuilder("PROBE")
        compose.setContent { DroidDeckTheme { SegmentedTabs(listOf(0 to "First", 1 to "Second"), selected.intValue) { log.append(" pick$it"); selected.intValue = it } } }
        compose.mainClock.advanceTimeBy(1_000)
        log.append(" first=").append(compose.onNodeWithText("First").fetchSemanticsNode().boundsInRoot).append(" second=").append(compose.onNodeWithText("Second").fetchSemanticsNode().boundsInRoot)
        repeat(3) {
            compose.onNodeWithText("Second").performClick()
            log.append(" |after$it=${selected.intValue}")
            compose.waitForIdle()
            log.append(" idle=${selected.intValue}")
            compose.mainClock.advanceTimeBy(1_000)
            log.append(" later=${selected.intValue}")
        }
        java.io.File("build/preview-renders/probe.txt").apply { parentFile!!.mkdirs(); appendText(log.toString() + "\n") }
    }

    @Test fun slider() {
        val value = mutableStateOf(1f)
        val log = StringBuilder("PROBE")
        compose.setContent { DroidDeckTheme { Box(Modifier.width(300.dp)) { GameZoomRow(value.value, { Modifier }) { log.append(" zoom$it"); value.value = it } } } }
        val slider = compose.onNodeWithTag("game-zoom-slider")
        slider.performTouchInput { click(center) }; log.append(" |mid")
        slider.performTouchInput { swipe(center, Offset(width - 2f, center.y)) }; log.append(" |swiped")
        slider.performTouchInput { click(Offset(2f, center.y)) }; log.append(" |left2")
        compose.mainClock.advanceTimeBy(1_000)
        slider.performTouchInput { click(Offset(2f, center.y)) }; log.append(" |left2 after a second")
        slider.performTouchInput { click(Offset(20f, center.y)) }; log.append(" |left20")
        java.io.File("build/preview-renders/probe.txt").apply { parentFile!!.mkdirs(); appendText(log.toString() + "\n") }
    }
}
