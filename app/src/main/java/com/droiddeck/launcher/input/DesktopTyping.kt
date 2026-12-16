package com.droiddeck.launcher.input

import com.droiddeck.launcher.agent.AgentInput
import com.droiddeck.launcher.session.SessionService
import com.droiddeck.launcher.session.SessionState
import com.droiddeck.launcher.wayland.WaylandCompositor

/**
 * Typing into the Linux desktop. Its text helper presses keys on KWin's X server, which only X11 programs hear; Konsole and
 * the rest of Plasma are Wayland programs. Keys pressed on the compositor reach both, as a keyboard's do. Text with no key
 * of its own (accents, emoji) still goes through the helper. Both travel on the compositor's one input queue, in order.
 */
internal object DesktopTyping {
    private const val LEFT_SHIFT = 42
    private val CONTROLS = mapOf('\r' to 28, '\n' to 28, '\b' to 14, '\t' to 15, '\u007f' to 111)

    val inDesktop: Boolean get() = SessionState.mode == SessionService.MODE_DESKTOP

    /** Text for whatever the session shows: keys on the desktop, text everywhere else. */
    fun sendToSession(text: String) = if (inDesktop) send(text) else WaylandCompositor.textInputCommit(text)

    fun send(text: String) = send(text, { code, state -> WaylandCompositor.nativeSendKeyOrdered(code, state) }, WaylandCompositor::textInputCommit)

    fun send(text: String, key: (code: Int, state: Int) -> Unit, commit: (String) -> Unit) {
        val rest = StringBuilder()
        fun flush() {
            if (rest.isNotEmpty()) commit(rest.toString())
            rest.setLength(0)
        }
        for (char in text) {
            val typed = CONTROLS[char]?.let { it to false } ?: AgentInput.keyFor(char)
            if (typed == null) {
                rest.append(char)
                continue
            }
            val (code, shift) = typed
            flush()
            if (shift) key(LEFT_SHIFT, 1)
            key(code, 1)
            key(code, 0)
            if (shift) key(LEFT_SHIFT, 0)
        }
        flush()
    }
}
