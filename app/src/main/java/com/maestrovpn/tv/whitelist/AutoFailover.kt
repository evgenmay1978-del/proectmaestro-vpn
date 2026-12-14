package com.maestrovpn.tv.whitelist

import android.os.SystemClock
import com.maestrovpn.tv.bg.EngineDiag
import com.maestrovpn.tv.utils.CommandTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.ArrayDeque

/**
 * Reactive, zero-overhead failover for the `auto` urltest group (app-only; never touches server
 * `interval: 3m` or routers).
 *
 * When the active node is healthy, this triggers zero urlTests and zero reconnects. It only fires
 * `urlTest("auto")` in two concrete failure cases:
 *  1. Real network handoff (e.g. `wlan0` <-> `rmnet_data0`), debounced by [NETWORK_SWITCH_DELAY_MS],
 *     so a node blocked on mobile carrier does not stall traffic for up to 3 minutes.
 *  2. Burst of >= [ERROR_THRESHOLD] outbound dial errors (`connection refused`, `i/o timeout`,
 *     `unexpected EOF`) within [ERROR_WINDOW_MS], rate-limited by [COOLDOWN_MS] to prevent flapping.
 */
internal object AutoFailover {
    internal const val ERROR_WINDOW_MS = 10_000L
    internal const val ERROR_THRESHOLD = 3
    internal const val COOLDOWN_MS = 30_000L
    internal const val NETWORK_SWITCH_DELAY_MS = 1_500L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val recentErrors = ArrayDeque<Long>()
    private var lastTriggerMs = 0L
    private var lastInterface: String? = null
    private var pendingNetworkJob: Job? = null

    internal fun isFailoverError(level: Int, text: String): Boolean {
        if (level > 2) return false
        if (text.contains("operation was canceled", ignoreCase = true)) return false
        val isOutbound = text.contains("outbound/urltest[auto]") ||
            text.contains("outbound/vless[") ||
            text.contains("outbound/socks[")
        if (!isOutbound) return false
        return text.contains("connection refused", ignoreCase = true) ||
            text.contains("i/o timeout", ignoreCase = true) ||
            text.contains("unexpected EOF", ignoreCase = true)
    }

    internal fun recordErrorAndShouldTrigger(nowMs: Long): Boolean = synchronized(lock) {
        while (recentErrors.isNotEmpty() && nowMs - recentErrors.first() > ERROR_WINDOW_MS) {
            recentErrors.removeFirst()
        }
        recentErrors.addLast(nowMs)
        if (recentErrors.size < ERROR_THRESHOLD) return false
        if (lastTriggerMs != 0L && nowMs - lastTriggerMs < COOLDOWN_MS) return false
        recentErrors.clear()
        lastTriggerMs = nowMs
        return true
    }

    internal fun recordInterfaceChange(interfaceName: String, nowMs: Long): String? = synchronized(lock) {
        if (interfaceName.isBlank()) return null
        val previous = lastInterface
        lastInterface = interfaceName
        if (previous == null || previous == interfaceName) return null
        if (lastTriggerMs != 0L && nowMs - lastTriggerMs < NETWORK_SWITCH_DELAY_MS) return null
        recentErrors.clear()
        lastTriggerMs = nowMs
        return "$previous->$interfaceName"
    }

    fun onEngineLog(level: Int, text: String) {
        if (!isFailoverError(level, text)) return
        val now = runCatching { SystemClock.elapsedRealtime() }.getOrElse { System.currentTimeMillis() }
        if (!recordErrorAndShouldTrigger(now)) return
        triggerUrlTest("errors", delayMs = 0L)
    }

    fun onInterfaceChanged(interfaceName: String) {
        val now = runCatching { SystemClock.elapsedRealtime() }.getOrElse { System.currentTimeMillis() }
        val transition = recordInterfaceChange(interfaceName, now) ?: return
        triggerUrlTest("network:$transition", delayMs = NETWORK_SWITCH_DELAY_MS)
    }

    fun reset() {
        synchronized(lock) {
            recentErrors.clear()
            lastTriggerMs = 0L
            lastInterface = null
            pendingNetworkJob?.cancel()
            pendingNetworkJob = null
        }
    }

    private fun triggerUrlTest(reason: String, delayMs: Long) {
        val job = scope.launch {
            if (delayMs > 0L) delay(delayMs)
            EngineDiag.log("failover", "urlTest(auto) reason=$reason")
            runCatching { CommandTarget.standaloneClient().urlTest("auto") }
                .onFailure { EngineDiag.log("failover", "urlTest failed: " + it.javaClass.simpleName) }
        }
        if (delayMs > 0L) {
            synchronized(lock) {
                pendingNetworkJob?.cancel()
                pendingNetworkJob = job
            }
        }
    }
}
