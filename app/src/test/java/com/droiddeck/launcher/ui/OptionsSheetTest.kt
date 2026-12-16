package com.droiddeck.launcher.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import com.droiddeck.launcher.session.SessionPrefs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w640dp-h360dp-land")
class OptionsSheetTest {
    @get:Rule val compose = createRobolectricComposeRule()

    @Test fun anOpenSwipeUpMenuFollowsTheLauncherPreferenceWithoutLosingItsTab() {
        val prefs = SessionPrefs.sessionPrefs(RuntimeEnvironment.getApplication())
        val key = LauncherTabLayout.PREF_KEY
        prefs.edit().putString(key, LauncherTabLayout.AUTO.id).commit()
        try {
            compose.mainClock.autoAdvance = false
            val open = androidx.compose.runtime.mutableStateOf(false)
            compose.setContent {
                DroidDeckTheme {
                    OptionsSheet(
                        "steam", "Play", listOf("steam" to "Steam", "controls" to "Controls", "display" to "Display"),
                        open.value, { open.value = it }, returnFocus = androidx.compose.ui.focus.FocusRequester(),
                    ) { Text("Page: $it") }
                }
            }
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_000)
            compose.runOnIdle { open.value = true }
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_000)
            compose.onNodeWithTag("tab-menu").assertDoesNotExist()
            compose.onNodeWithText("Controls").performClick()
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_000)
            compose.onNodeWithText("Page: controls").assertExists()

            compose.runOnIdle { prefs.edit().putString(key, LauncherTabLayout.DROPDOWN.id).commit() }
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_000)
            compose.onNodeWithTag("tab-menu").assertTextEquals("Controls")
            compose.onNodeWithText("Page: controls").assertExists()

            compose.runOnIdle { prefs.edit().putString(key, LauncherTabLayout.TABS.id).commit() }
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_000)
            compose.onNodeWithTag("tab-menu").assertDoesNotExist()
            compose.onNodeWithText("Controls").assertIsSelected()
        } finally {
            prefs.edit().remove(key).commit()
        }
    }
}
