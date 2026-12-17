package com.maestrovpn.tv.compose.screen.tvhome

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maestrovpn.tv.compose.model.countryNameForFlag
import com.maestrovpn.tv.compose.model.isJflServerTag
import com.maestrovpn.tv.compose.premium.CountryFlagBadge
import com.maestrovpn.tv.compose.premium.DarkButton
import com.maestrovpn.tv.compose.premium.DarkFaint
import com.maestrovpn.tv.compose.premium.DarkGoldLight
import com.maestrovpn.tv.compose.premium.DarkGreen
import com.maestrovpn.tv.compose.premium.DarkIconTile
import com.maestrovpn.tv.compose.premium.DarkMenuDivider
import com.maestrovpn.tv.compose.premium.DarkMuted
import com.maestrovpn.tv.compose.premium.DarkPanel2
import com.maestrovpn.tv.compose.premium.DarkPanelCorner
import com.maestrovpn.tv.compose.premium.DarkScreenSubtitle
import com.maestrovpn.tv.compose.premium.DarkScreenTitle
import com.maestrovpn.tv.compose.premium.DarkSegmented
import com.maestrovpn.tv.compose.premium.DarkText
import com.maestrovpn.tv.compose.premium.approvedMobilePanel
import com.maestrovpn.tv.compose.premium.darkCard
import com.maestrovpn.tv.whitelist.OwnServers
import com.maestrovpn.tv.whitelist.SubXhttpRuntime
import kotlinx.coroutines.delay
import java.util.Locale

internal const val OTHER_COUNTRY_GROUP = "Другие"
private val AUTO_SERVICE_TAGS = setOf("auto", "urltest", "select")

internal data class PhoneServerEntry(
    val tag: String,
    val flag: String,
    val countryName: String,
    val nodeTitle: String,
    val detail: String,
    val ping: Int?,
    val unavailable: Boolean,
)

internal data class PhoneCountryGroup(
    val key: String,
    val flag: String,
    val entries: List<PhoneServerEntry>,
    val bestPing: Int?,
    val hasSelected: Boolean,
)

/**
 * Builds country-grouped server entries for the phone Servers tab.
 *
 * Rules:
 * - Service auto tags (`auto`, `urltest`, `select`) are omitted from country groups when not in CDN
 *   mode because «Автовыбор сервера» is already pinned at the top.
 * - Grouping uses the canonical Russian country name from the flag so all providers/nodes of one
 *   country merge into a single collapsible country card instead of fragmenting into "(FI-1)",
 *   "Германия #1", etc.
 * - Inside a multi-node country, each child gets a distinct scannable label («Сервер 1»,
 *   «Сервер 2 · Торрент», city name, etc.) instead of repeating the country name on every line.
 * - Entries inside a group are sorted by latency ascending (available → probing → unavailable).
 * - Country groups are sorted by best latency ascending, then alphabetically, with «Другие» last.
 */
internal fun buildPhoneCountryGroups(
    tags: List<String>,
    selected: String?,
    showCdnServers: Boolean,
    runtimeLabels: Map<String, String> = emptyMap(),
    delays: Map<String, Int> = emptyMap(),
    types: Map<String, String> = emptyMap(),
    isSubXhttp: (String) -> Boolean = SubXhttpRuntime::isSubXhttpTag,
    subXhttpDelay: (String) -> Int? = { SubXhttpRuntime.cachedDelay(it)?.toInt() },
    subXhttpAttempted: (String) -> Boolean = SubXhttpRuntime::probeAttempted,
): List<PhoneCountryGroup> {
    val filtered = if (showCdnServers) {
        tags
    } else {
        tags.filterNot { it.trim().lowercase(Locale.ROOT) in AUTO_SERVICE_TAGS }
    }

    data class RawItem(
        val tag: String,
        val server: PhoneServer,
        val groupKey: String,
        val ping: Int?,
        val unavailable: Boolean,
    )

    val rawItems = filtered.map { tag ->
        val subXhttp = isSubXhttp(tag)
        val server = phoneServer(tag, runtimeLabels[tag], types[tag], subXhttp)
        val groupKey = if (server.flag.isNotEmpty()) {
            countryNameForFlag(server.flag) ?: server.name
        } else {
            OTHER_COUNTRY_GROUP
        }
        val ping = delays[tag] ?: if (subXhttp) subXhttpDelay(tag) else null
        val unavailable = subXhttp && subXhttpAttempted(tag) && ping == null
        RawItem(tag = tag, server = server, groupKey = groupKey, ping = ping, unavailable = unavailable)
    }

    return rawItems.groupBy { it.groupKey }
        .entries
        .map { (groupKey, items) ->
            val sortedItems = items.sortedWith(
                compareBy<RawItem>(
                    { it.unavailable },
                    { it.ping ?: Int.MAX_VALUE },
                    { it.tag },
                ),
            )
            val entries = labelCountryEntries(groupKey, sortedItems.map { item ->
                PhoneServerEntry(
                    tag = item.tag,
                    flag = item.server.flag,
                    countryName = groupKey,
                    nodeTitle = item.server.name,
                    detail = item.server.detail,
                    ping = item.ping,
                    unavailable = item.unavailable,
                )
            })
            val flag = sortedItems.firstOrNull { it.server.flag.isNotEmpty() }?.server?.flag.orEmpty()
            val bestPing = entries.mapNotNull { it.ping }.minOrNull()
            val hasSelected = selected != null && entries.any { it.tag == selected }
            PhoneCountryGroup(
                key = groupKey,
                flag = flag,
                entries = entries,
                bestPing = bestPing,
                hasSelected = hasSelected,
            )
        }
        .sortedWith(
            compareBy<PhoneCountryGroup>(
                { it.key == OTHER_COUNTRY_GROUP },
                { it.bestPing ?: Int.MAX_VALUE },
                { it.key },
            ),
        )
}

private fun labelCountryEntries(
    groupKey: String,
    entries: List<PhoneServerEntry>,
): List<PhoneServerEntry> {
    if (entries.size <= 1) return entries
    val baseTitles = entries.mapIndexed { index, entry ->
        if (groupKey == OTHER_COUNTRY_GROUP) {
            entry.nodeTitle.ifBlank { "Сервер ${index + 1}" }
        } else {
            val cityOrSub = extractPlaceSubtitle(entry.nodeTitle, groupKey)
            val qualifier = extractNodeQualifier(entry.tag)
            when {
                cityOrSub != null && qualifier != null && !cityOrSub.contains(qualifier, ignoreCase = true) ->
                    "$cityOrSub · $qualifier"
                cityOrSub != null -> cityOrSub
                qualifier != null -> "Сервер ${index + 1} · $qualifier"
                else -> "Сервер ${index + 1}"
            }
        }
    }
    // Disambiguate any duplicate titles within the same country (e.g. two "Нью-Йорк" nodes).
    val counts = baseTitles.groupingBy { it }.eachCount()
    val seen = mutableMapOf<String, Int>()
    return entries.mapIndexed { index, entry ->
        val base = baseTitles[index]
        val finalTitle = if ((counts[base] ?: 0) > 1) {
            val n = (seen[base] ?: 0) + 1
            seen[base] = n
            "$base #$n"
        } else {
            base
        }
        entry.copy(nodeTitle = finalTitle)
    }
}

private fun extractPlaceSubtitle(name: String, countryKey: String): String? {
    val prefix = "$countryKey · "
    if (!name.startsWith(prefix)) return null
    val rest = name.removePrefix(prefix).trim()
    if (rest.isEmpty() || rest.equals(countryKey, ignoreCase = true)) return null
    return rest
}

private fun extractNodeQualifier(tag: String): String? {
    val lower = tag.lowercase(Locale.ROOT)
    return when {
        "torrent" in lower || "торрент" in lower -> "Торрент"
        "резерв" in lower || "backup" in lower -> "Резерв"
        else -> null
    }
}

@Composable
internal fun PhoneServersPage(
    tags: List<String>,
    ordinary: List<String>,
    jflTags: List<String>,
    selected: String?,
    showCdnServers: Boolean,
    hasSubProfile: Boolean,
    cellular: Boolean,
    runtimeLabels: Map<String, String>,
    delays: Map<String, Int>,
    types: Map<String, String>,
    listState: LazyListState,
    onToggleCdn: (Boolean) -> Unit,
    onSelectProtocol: (String) -> Unit,
    onOpenJflPicker: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var probeTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tags) {
        while (true) {
            SubXhttpRuntime.refreshDelays(tags)
            probeTick++
            delay(3_000)
        }
    }

    var expandedCountries by rememberSaveable { mutableStateOf(listOf<String>()) }

    val groups = remember(tags, selected, showCdnServers, runtimeLabels, delays, types, probeTick) {
        buildPhoneCountryGroups(
            tags = tags,
            selected = selected,
            showCdnServers = showCdnServers,
            runtimeLabels = runtimeLabels,
            delays = delays,
            types = types,
        )
    }

    val autoSelected = selected == null || selected.lowercase(Locale.ROOT) in AUTO_SERVICE_TAGS
    val bestGroup = remember(groups) { groups.firstOrNull { it.bestPing != null } }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "header") {
            Column(Modifier.fillMaxWidth()) {
                DarkScreenTitle("Серверы")
                DarkScreenSubtitle("Нажмите на страну, чтобы выбрать сервер. Быстрые — сверху.")
            }
        }

        item(key = "segmented") {
            DarkSegmented(
                options = listOf("Обычный VPN", "CDN"),
                selectedIndex = if (showCdnServers) 1 else 0,
                onSelect = { index -> onToggleCdn(index == 1) },
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
            )
        }

        if (!showCdnServers) {
            item(key = "auto") {
                AutoSelectRow(
                    selected = autoSelected,
                    bestCountry = bestGroup?.key,
                    bestPing = bestGroup?.bestPing,
                    onClick = {
                        val choice = ordinary.firstOrNull { it == "auto" || it == "urltest" }
                            ?: ordinary.firstOrNull { !OwnServers.isOwnTag(it) }
                            ?: ordinary.firstOrNull()
                        if (choice != null) onSelectProtocol(choice)
                    },
                )
            }
        }

        if (!showCdnServers && jflTags.isNotEmpty()) {
            item(key = "jfl") {
                PhoneServerRow(
                    server = PhoneServer(
                        flag = "",
                        name = "JFL",
                        detail = jflTags.size.toString() + " " + jflServerWord(jflTags.size),
                    ),
                    active = isJflServerTag(selected),
                    selectable = true,
                ) { onOpenJflPicker() }
            }
        }

        if (groups.isEmpty()) {
            item(key = "empty") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .darkCard()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (!hasSubProfile) "Войдите в аккаунт, чтобы загрузить серверы"
                        else if (showCdnServers && !cellular) "Для CDN включите мобильную сеть"
                        else "Список серверов пока недоступен",
                        color = DarkMuted,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            items(groups, key = { it.key }) { group ->
                if (group.entries.size == 1) {
                    val only = group.entries.first()
                    SingleServerCard(
                        title = if (group.key == OTHER_COUNTRY_GROUP) only.nodeTitle else group.key,
                        flag = group.flag,
                        entry = only,
                        selected = selected == only.tag,
                        onClick = { onSelectProtocol(only.tag) },
                    )
                } else {
                    val isExpanded = group.key in expandedCountries
                    CountryAccordionCard(
                        group = group,
                        selectedTag = selected,
                        expanded = isExpanded,
                        onToggleExpand = {
                            expandedCountries = if (isExpanded) {
                                expandedCountries - group.key
                            } else {
                                expandedCountries + group.key
                            }
                        },
                        onSelectTag = onSelectProtocol,
                    )
                }
            }
        }

        if (showCdnServers) {
            item(key = "cdn_hint") {
                Text(
                    "CDN работает в мобильной сети. Для Wi-Fi выберите обычный VPN.",
                    color = DarkFaint,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
            }
        }

        item(key = "refresh") {
            DarkButton(
                "Обновить список",
                onRefresh,
                Modifier.fillMaxWidth().padding(top = 4.dp),
                icon = Icons.Default.Refresh,
            )
        }
    }
}

@Composable
private fun AutoSelectRow(
    selected: Boolean,
    bestCountry: String?,
    bestPing: Int?,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .approvedMobilePanel(selected = selected)
            .clip(RoundedCornerShape(DarkPanelCorner))
            .heightIn(min = 58.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DarkIconTile(Icons.Default.Public)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                "Автовыбор сервера",
                color = DarkText,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (bestCountry != null && bestPing != null) {
                    "Сейчас лучший: $bestCountry · $bestPing мс"
                } else {
                    "Подберёт самый быстрый автоматически"
                },
                color = DarkMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            if (selected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
            null,
            tint = if (selected) DarkGreen else DarkGoldLight,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun SingleServerCard(
    title: String,
    flag: String,
    entry: PhoneServerEntry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .approvedMobilePanel(selected = selected)
            .clip(RoundedCornerShape(DarkPanelCorner))
            .alpha(if (entry.unavailable) 0.48f else 1f)
            .heightIn(min = 58.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CountryFlagBadge(flag = flag, icon = Icons.Default.Public, size = 36.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                title,
                color = DarkText,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                entry.detail,
                color = DarkMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ServerPingText(ping = entry.ping, unavailable = entry.unavailable)
        Spacer(Modifier.width(8.dp))
        Icon(
            if (selected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
            null,
            tint = if (selected) DarkGreen else DarkGoldLight,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun CountryAccordionCard(
    group: PhoneCountryGroup,
    selectedTag: String?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectTag: (String) -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "country-chevron",
    )
    val countText = "${group.entries.size} ${jflServerWord(group.entries.size)}"
    val subtitle = if (group.hasSelected) "Выбран · $countText" else countText

    Column(
        Modifier
            .fillMaxWidth()
            .approvedMobilePanel(selected = group.hasSelected)
            .clip(RoundedCornerShape(DarkPanelCorner)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clickable(role = Role.Button, onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CountryFlagBadge(flag = group.flag, icon = Icons.Default.Public, size = 36.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    group.key,
                    color = DarkText,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    color = if (group.hasSelected) DarkGreen else DarkMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (group.hasSelected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ServerPingText(ping = group.bestPing, unavailable = false)
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Свернуть" else "Развернуть",
                tint = DarkGoldLight,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(chevronRotation),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                group.entries.forEach { entry ->
                    DarkMenuDivider()
                    CountryNodeRow(
                        entry = entry,
                        selected = selectedTag == entry.tag,
                        onClick = { onSelectTag(entry.tag) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryNodeRow(
    entry: PhoneServerEntry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val dotColor = when {
        selected -> DarkGreen
        entry.unavailable -> DarkFaint
        entry.ping != null -> phonePingColor(entry.ping)
        else -> DarkFaint
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) DarkPanel2 else Color.Transparent)
            .alpha(if (entry.unavailable) 0.48f else 1f)
            .heightIn(min = 50.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(start = 20.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                entry.nodeTitle,
                color = DarkText,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                entry.detail,
                color = DarkMuted,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ServerPingText(ping = entry.ping, unavailable = entry.unavailable)
        Spacer(Modifier.width(8.dp))
        Icon(
            if (selected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
            null,
            tint = if (selected) DarkGreen else DarkFaint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun ServerPingText(ping: Int?, unavailable: Boolean) {
    val text = when {
        unavailable -> "недоступен"
        ping != null -> "$ping мс"
        else -> "—"
    }
    val color = when {
        unavailable || ping == null -> DarkFaint
        else -> phonePingColor(ping)
    }
    Text(
        text = text,
        color = color,
        fontSize = 12.5.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
    )
}
