package com.droiddeck.launcher.input

import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopTypingTest {
    private fun typed(text: String): List<String> {
        val out = ArrayList<String>()
        DesktopTyping.send(text, { code, state -> out += (if (state == 1) "+" else "-") + code }, { out += "text:$it" })
        return out
    }

    @Test fun lettersAndEnterAreKeyPresses() {
        assertEquals(listOf("+38", "-38", "+31", "-31", "+28", "-28"), typed("ls\r"))
        assertEquals(listOf("+14", "-14"), typed("\b"))
    }

    @Test fun capitalsAndSymbolsHoldShift() {
        assertEquals(listOf("+42", "+30", "-30", "-42"), typed("A"))
        assertEquals(listOf("+42", "+43", "-43", "-42", "+41", "-41"), typed("|`"))
    }

    @Test fun textWithoutAKeyKeepsItsPlace() {
        assertEquals(listOf("+30", "-30", "text:\u00f5\u00e4", "+48", "-48"), typed("a\u00f5\u00e4b"))
    }
}
