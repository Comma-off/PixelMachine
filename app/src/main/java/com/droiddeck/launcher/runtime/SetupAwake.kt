package com.droiddeck.launcher.runtime

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import com.droiddeck.launcher.core.DeviceSupport
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Keeps the processor and Wi-Fi running while setup downloads or installs something; a foreground service alone lets both
 * sleep once the phone locks. The app's screens also stay lit while [active] is true.
 */
object SetupAwake {
    private const val TAG = "SetupAwake"
    private const val LIMIT_MS = 3 * 60 * 60_000L

    private val state = MutableStateFlow(false)
    val active: StateFlow<Boolean> = state
    private var holds = 0
    private var wake: PowerManager.WakeLock? = null
    private var wifi: WifiManager.WifiLock? = null

    /** Holds until the returned function is called; calling it again does nothing. */
    @Synchronized fun hold(context: Context): () -> Unit {
        if (holds++ == 0) lock(context.applicationContext)
        state.value = true
        val released = AtomicBoolean()
        return { if (released.compareAndSet(false, true)) release() }
    }

    @Synchronized private fun release() {
        if (--holds > 0) return
        state.value = false
        wake?.let { runCatching { if (it.isHeld) it.release() } }
        wifi?.let { runCatching { if (it.isHeld) it.release() } }
        wake = null
        wifi = null
        Log.i(TAG, "released")
    }

    @SuppressLint("WifiManagerPotentialLeak")
    private fun lock(app: Context) {
        runCatching {
            wake = (app.getSystemService(Context.POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PixelMachine:setup")
                .apply { setReferenceCounted(false); acquire(LIMIT_MS) }
        }.onFailure { Log.w(TAG, "no wake lock: $it") }
        if (DeviceSupport.lowLatencyWifiSafe()) runCatching {
            @Suppress("DEPRECATION")
            val mode = if (Build.VERSION.SDK_INT >= 34) WifiManager.WIFI_MODE_FULL_LOW_LATENCY else WifiManager.WIFI_MODE_FULL_HIGH_PERF
            wifi = (app.getSystemService(Context.WIFI_SERVICE) as WifiManager).createWifiLock(mode, "PixelMachine:setup")
                .apply { setReferenceCounted(false); acquire() }
        }.onFailure { Log.w(TAG, "no Wi-Fi lock: $it") }
        Log.i(TAG, "held")
    }
}
