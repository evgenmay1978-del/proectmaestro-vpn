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
 * Reactive, zero-overhead failover for the `auto` and `Автовыбор` urltest groups (app-only; never
 * touches server `interval: 3m` or routers).
 *
 * When the active node is healthy, this triggers zero urlTests and zero reconnects. When the active
 * node fails on `auto` or `Автовыбор` (burst of dial errors or network handoff), waiting for the
 * scheduled 3m urlTest stalls traffic and DoT DNS for up to 3 minutes, and `urlTest("auto")` alone
 * takes ~6-7 s while sing-box waits for dead upstream nodes to time out.
 *
 * To eliminate that stall:
 *  1. Immediately switch `select` to the fastest already-known healthy node from the active urltest
 *     group (or the alternate urltest group), excluding the failing node and nodes that failed in
 *     the last [FAILED_BAN_MS].
 *  2. Run `urlTest(targetGroup)` in the background while traffic already flows over the fallback.
 *  3. Observe group updates until the group moves off the failing node, then quietly return
 *     `select` to `targetGroup` (only while our own fallback is still active, never over a manual
 *     selection). If the fallback node itself fails, pick the next healthy candidate.
 */
internal object AutoFailover {
    internal const val ERROR_WINDOW_MS = 10_000L
    internal const val ERROR_THRESHOLD = 3
    internal const val COOLDOWN_MS = 30_000L
    internal const val NETWORK_SWITCH_DELAY_MS = 1_500L
    internal const val FAILED_BAN_MS = 60_000L

    private const val GROUP_AUTO = "auto"
    private const val GROUP_OWN_AUTO = "Автовыбор"

    private val outboundTagRegex = Regex("""outbound/[a-z0-9_-]+\[([^\]]+)\]""")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val recentErrors = ArrayDeque<Long>()
    private val recentlyFailed = HashMap<String, Long>()
    private var lastTriggerMs = 0L
    private var lastInterface: String? = null
    private var pendingNetworkJob: Job? = null

    private var selectSelected: String? = null
    private var autoSelected: String? = null
    private var ownAutoSelected: String? = null
    private var selectMembers: Set<String> = emptySet()
    private var autoCandidates: List<Pair<String, Int>> = emptyList()
    private var ownAutoCandidates: List<Pair<String, Int>> = emptyList()

    // State of the fallback pin that this object itself placed on `select`. Cleared as soon as
    // the user picks another node or `select` returns to the urltest group.
    private var ownFallbackTarget: String? = null
    private var ownFallbackTag: String? = null
    private var ownFallbackFailedTag: String? = null
    private var ownFallbackApplied = false
    private var ownFallbackRestoreRequested = false

    internal fun isFailoverError(level: Int, text: String): Boolean {
        if (level > 2) return false
        if (text.contains("operation was canceled", ignoreCase = true)) return false
        val isOutbound = text.contains("outbound/urltest[$GROUP_AUTO]") ||
            text.contains("outbound/urltest[$GROUP_OWN_AUTO]") ||
            text.contains("outbound/vless[") ||
            text.contains("outbound/hysteria2[") ||
            text.contains("outbound/socks[")
        if (!isOutbound) return false
        return text.contains("connection refused", ignoreCase = true) ||
            text.contains("i/o timeout", ignoreCase = true) ||
            text.contains("unexpected EOF", ignoreCase = true)
    }

    internal fun extractFailedTag(text: String): String? {
        val tag = outboundTagRegex.find(text)?.groupValues?.getOrNull(1) ?: return null
        return tag.takeIf { it != GROUP_AUTO && it != "select" && it != GROUP_OWN_AUTO }
    }

    /**
     * Updates the cached group state and returns the urltest group tag when `select` should be
     * returned to it, or null when no restoration is needed.
     */
    internal fun onGroupsUpdated(
        selectSelected: String?,
        autoSelected: String?,
        selectMembers: Set<String>,
        autoCandidates: List<Pair<String, Int>>,
        ownAutoSelected: String? = null,
        ownAutoCandidates: List<Pair<String, Int>> = emptyList(),
        clockMs: Long = nowMs(),
    ): String? = synchronized(lock) {
        // Expire stale failures here too: group updates are the only trigger for restoring select.
        recentlyFailed.entries.removeAll { clockMs - it.value > FAILED_BAN_MS }
        this.selectSelected = selectSelected
        this.autoSelected = autoSelected
        this.ownAutoSelected = ownAutoSelected
        this.selectMembers = selectMembers
        this.autoCandidates = autoCandidates.filter { it.second > 0 }.sortedBy { it.second }
        this.ownAutoCandidates = ownAutoCandidates.filter { it.second > 0 }.sortedBy { it.second }

        val pendingTarget = ownFallbackTarget ?: return null
        val pendingFallback = ownFallbackTag ?: return null
        when (selectSelected) {
            null -> null
            pendingFallback -> {
                ownFallbackApplied = true
                val groupSelected = if (pendingTarget == GROUP_OWN_AUTO) ownAutoSelected else autoSelected
                val movedOffFailed = groupSelected != null &&
                    groupSelected != ownFallbackFailedTag &&
                    groupSelected !in recentlyFailed
                if (movedOffFailed && !ownFallbackRestoreRequested) {
                    ownFallbackRestoreRequested = true
                    pendingTarget
                } else {
                    null
                }
            }
            pendingTarget -> {
                if (ownFallbackApplied) clearOwnFallbackLocked()
                null
            }
            else -> {
                // The user picked another node manually: never restore over it.
                clearOwnFallbackLocked()
                null
            }
        }
    }

    /** Records a successful immediate fallback selected by [triggerFailover]. */
    internal fun onOwnFallbackSelected(targetGroup: String, fallbackTag: String, failedTag: String?) {
        synchronized(lock) {
            if (targetGroup != GROUP_AUTO && targetGroup != GROUP_OWN_AUTO) return
            ownFallbackTarget = targetGroup
            ownFallbackTag = fallbackTag
            ownFallbackFailedTag = failedTag
            ownFallbackApplied = false
            ownFallbackRestoreRequested = false
        }
    }

    private fun clearOwnFallbackLocked() {
        ownFallbackTarget = null
        ownFallbackTag = null
        ownFallbackFailedTag = null
        ownFallbackApplied = false
        ownFallbackRestoreRequested = false
    }

    private fun activeGroupLocked(): String? {
        val selected = selectSelected ?: return null
        if (selected == GROUP_AUTO || selected == GROUP_OWN_AUTO) return selected
        val target = ownFallbackTarget
        if (target != null && ownFallbackTag != null && selected == ownFallbackTag) return target
        return null
    }

    internal fun pickImmediateFallback(failedTag: String?, nowMs: Long): String? = synchronized(lock) {
        val activeGroup = activeGroupLocked() ?: return null
        recentlyFailed.entries.removeAll { nowMs - it.value > FAILED_BAN_MS }
        val activeNode = if (activeGroup == GROUP_OWN_AUTO) ownAutoSelected else autoSelected
        val candidates = if (activeGroup == GROUP_OWN_AUTO) ownAutoCandidates else autoCandidates
        val altGroup = if (activeGroup == GROUP_OWN_AUTO) GROUP_AUTO else GROUP_OWN_AUTO

        if (!failedTag.isNullOrBlank()) recentlyFailed[failedTag] = nowMs
        if (!activeNode.isNullOrBlank() && activeNode != activeGroup) recentlyFailed[activeNode] = nowMs

        val best = candidates.firstOrNull { (tag, delay) ->
            delay > 0 &&
                tag != GROUP_AUTO &&
                tag != "select" &&
                tag != GROUP_OWN_AUTO &&
                tag != failedTag &&
                tag != activeNode &&
                tag !in recentlyFailed &&
                (selectMembers.isEmpty() || tag in selectMembers)
        }?.first
        if (best != null) return best
        return altGroup.takeIf { it in selectMembers }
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
        val now = nowMs()
        val failedTag = extractFailedTag(text)
        if (!recordErrorAndShouldTrigger(now)) return
        triggerFailover("errors", failedTag, delayMs = 0L, nowMs = now)
    }

    fun onInterfaceChanged(interfaceName: String) {
        val now = nowMs()
        val transition = recordInterfaceChange(interfaceName, now) ?: return
        triggerFailover("network:$transition", failedTag = null, delayMs = NETWORK_SWITCH_DELAY_MS, nowMs = now)
    }

    /** Returns `select` to [targetGroup] after the urltest group recovered. */
    internal fun restoreSelect(targetGroup: String) {
        scope.launch {
            runCatching {
                CommandTarget.standaloneClient().selectOutbound("select", targetGroup)
                EngineDiag.log("failover", "restored select -> $targetGroup")
            }.onFailure {
                onRestoreFailed(targetGroup)
                EngineDiag.log("failover", "restore select -> $targetGroup failed: " + it.javaClass.simpleName)
            }
        }
    }

    /** Allows the next group update to retry a failed restore command. */
    internal fun onRestoreFailed(targetGroup: String) {
        synchronized(lock) {
            if (ownFallbackTarget == targetGroup) ownFallbackRestoreRequested = false
        }
    }

    fun reset() {
        synchronized(lock) {
            recentErrors.clear()
            recentlyFailed.clear()
            lastTriggerMs = 0L
            lastInterface = null
            selectSelected = null
            autoSelected = null
            ownAutoSelected = null
            selectMembers = emptySet()
            autoCandidates = emptyList()
            ownAutoCandidates = emptyList()
            clearOwnFallbackLocked()
            pendingNetworkJob?.cancel()
            pendingNetworkJob = null
        }
    }

    private fun triggerFailover(reason: String, failedTag: String?, delayMs: Long, nowMs: Long) {
        val job = scope.launch {
            if (delayMs > 0L) delay(delayMs)
            val targetGroup = synchronized(lock) { activeGroupLocked() } ?: GROUP_AUTO
            val fallback = pickImmediateFallback(failedTag, nowMs)
            if (fallback != null) {
                runCatching {
                    CommandTarget.standaloneClient().selectOutbound("select", fallback)
                    onOwnFallbackSelected(targetGroup, fallback, failedTag)
                    EngineDiag.log("failover", "instant select -> $fallback (group=$targetGroup, reason=$reason, failed=$failedTag)")
                }.onFailure {
                    EngineDiag.log("failover", "instant select failed: " + it.javaClass.simpleName)
                }
            }
            EngineDiag.log("failover", "urlTest($targetGroup) reason=$reason")
            runCatching { CommandTarget.standaloneClient().urlTest(targetGroup) }
                .onFailure { EngineDiag.log("failover", "urlTest($targetGroup) failed: " + it.javaClass.simpleName) }
        }
        if (delayMs > 0L) {
            synchronized(lock) {
                pendingNetworkJob?.cancel()
                pendingNetworkJob = job
            }
        }
    }

    private fun nowMs(): Long = runCatching { SystemClock.elapsedRealtime() }.getOrElse { System.currentTimeMillis() }
}
