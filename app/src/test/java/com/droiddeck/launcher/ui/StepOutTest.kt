package com.droiddeck.launcher.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
class StepOutTest {
    private val pill = Rect(400f, 100f, 500f, 140f)

    @Test fun aLeftMenuWithRoomStaysLeft() {
        assertEquals(StepSide.Left, fitStepSide(StepSide.Left, Rect(1900f, 20f, 1980f, 80f), hostWidth = 2400f, wanted = 840f))
    }

    @Test fun aLeftMenuNearTheLeftEdgeOpensRight() {
        assertEquals(StepSide.Right, fitStepSide(StepSide.Left, Rect(300f, 20f, 420f, 80f), hostWidth = 1080f, wanted = 840f))
    }

    @Test fun aRightMenuNearTheRightEdgeOpensLeft() {
        assertEquals(StepSide.Left, fitStepSide(StepSide.Right, Rect(900f, 20f, 1000f, 80f), hostWidth = 1080f, wanted = 840f))
    }

    @Test fun aSqueezedMenuKeepsItsSideWhenTheOtherSideIsNarrower() {
        assertEquals(StepSide.Left, fitStepSide(StepSide.Left, Rect(600f, 20f, 700f, 80f), hostWidth = 1080f, wanted = 840f))
    }

    @Test fun theOutlineReachFollowsTheChosenSide() {
        val wide = Rect(600f, 20f, 700f, 80f)
        assertEquals(600f to 300f, stepReach(StepSide.Left, wide, hostWidth = 1080f, width = 400))
        assertEquals(700f to 1000f, stepReach(StepSide.Right, wide, hostWidth = 1080f, width = 400))
    }

    @Test fun theOutlineReachStaysInsideTheHost() {
        val near = Rect(100f, 20f, 200f, 80f)
        assertEquals(100f to 0f, stepReach(StepSide.Left, near, hostWidth = 1080f, width = 400))
        assertEquals(200f to 1080f, stepReach(StepSide.Right, near, hostWidth = 1080f, width = 1200))
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test fun aCardMarkIsTakenOnceAndOnlyForItsGame() {
        StoresMotion.markCard(CardMark("gog:1", pill, 10f, null))
        assertNull(StoresMotion.takeCard("gog:2"))
        StoresMotion.markCard(CardMark("gog:1", pill, 10f, null))
        assertNotNull(StoresMotion.takeCard("gog:1"))
        assertNull(StoresMotion.takeCard("gog:1"))
    }
}
