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
 *  3. Once `urlTest(targetGroup)` finishes and the group has moved off the failing node, quietly
 *     return `select` to `targetGroup` (only if the user has not manually picked something else).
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

    internal fun onGroupsUpdated(
        selectSelected: String?,
        autoSelected: String?,
        selectMembers: Set<String>,
        autoCandidates: List<Pair<String, Int>>,
        ownAutoSelected: String? = null,
        ownAutoCandidates: List<Pair<String, Int>> = emptyList(),
    ) {
        synchronized(lock) {
            this.selectSelected = selectSelected
            this.autoSelected = autoSelected
            this.ownAutoSelected = ownAutoSelected
            this.selectMembers = selectMembers
            this.autoCandidates = autoCandidates.filter { it.second > 0 }.sortedBy { it.second }
            this.ownAutoCandidates = ownAutoCandidates.filter { it.second > 0 }.sortedBy { it.second }
        }
    }

    internal fun pickImmediateFallback(failedTag: String?, nowMs: Long): String? = synchronized(lock) {
        val activeGroup = when (selectSelected) {
            GROUP_AUTO, GROUP_OWN_AUTO -> selectSelected
            else -> return null
        }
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
            pendingNetworkJob?.cancel()
            pendingNetworkJob = null
        }
    }

    private fun triggerFailover(reason: String, failedTag: String?, delayMs: Long, nowMs: Long) {
        val job = scope.launch {
            if (delayMs > 0L) delay(delayMs)
            val targetGroup = synchronized(lock) {
                when (selectSelected) {
                    GROUP_AUTO, GROUP_OWN_AUTO -> selectSelected
                    else -> null
                }
            } ?: GROUP_AUTO
            val fallback = pickImmediateFallback(failedTag, nowMs())
            var switchedToFallback = false
            if (fallback != null) {
                runCatching {
                    CommandTarget.standaloneClient().selectOutbound("select", fallback)
                    switchedToFallback = true
                    EngineDiag.log("failover", "instant select -> $fallback (group=$targetGroup, reason=$reason, failed=$failedTag)")
                }.onFailure {
                    EngineDiag.log("failover", "instant select failed: " + it.javaClass.simpleName)
                }
            }
            EngineDiag.log("failover", "urlTest($targetGroup) reason=$reason")
            runCatching { CommandTarget.standaloneClient().urlTest(targetGroup) }
                .onFailure { EngineDiag.log("failover", "urlTest($targetGroup) failed: " + it.javaClass.simpleName) }
            if (switchedToFallback) {
                // Give onGroups a brief moment to reflect the new urltest selection.
                delay(500L)
                val shouldReturn = synchronized(lock) {
                    val userStillOnFallback = selectSelected == fallback || selectSelected == targetGroup
                    val groupSelected = if (targetGroup == GROUP_OWN_AUTO) ownAutoSelected else autoSelected
                    val movedOffFailed = groupSelected != null &&
                        groupSelected != failedTag &&
                        groupSelected !in recentlyFailed
                    userStillOnFallback && movedOffFailed
                }
                if (shouldReturn) {
                    runCatching {
                        CommandTarget.standaloneClient().selectOutbound("select", targetGroup)
                        EngineDiag.log("failover", "restored select -> $targetGroup")
                    }
                }
            }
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
