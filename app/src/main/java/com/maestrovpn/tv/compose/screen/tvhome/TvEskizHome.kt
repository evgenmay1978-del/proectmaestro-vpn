package com.maestrovpn.tv.compose.screen.tvhome

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.maestrovpn.tv.R
import com.maestrovpn.tv.compose.model.JFL_GROUP_TAG
import com.maestrovpn.tv.compose.model.isJflServerTag
import com.maestrovpn.tv.compose.model.jflServerCount
import com.maestrovpn.tv.compose.model.jflServerTags
import com.maestrovpn.tv.compose.model.pingLabel
import com.maestrovpn.tv.compose.model.serverLabel
import com.maestrovpn.tv.compose.model.tvHomeProtocolTags
import com.maestrovpn.tv.compose.model.visibleActiveProtocol
import com.maestrovpn.tv.compose.premium.CountryFlagBadge
import com.maestrovpn.tv.compose.premium.DarkAmber
import com.maestrovpn.tv.compose.premium.DarkAvatar
import com.maestrovpn.tv.compose.premium.DarkBadge
import com.maestrovpn.tv.compose.premium.DarkBg
import com.maestrovpn.tv.compose.premium.DarkFaint
import com.maestrovpn.tv.compose.premium.DarkGold
import com.maestrovpn.tv.compose.premium.DarkGoldLight
import com.maestrovpn.tv.compose.premium.DarkGreen
import com.maestrovpn.tv.compose.premium.DarkMuted
import com.maestrovpn.tv.compose.premium.DarkPanel
import com.maestrovpn.tv.compose.premium.DarkPanelCorner
import com.maestrovpn.tv.compose.premium.DarkRed
import com.maestrovpn.tv.compose.premium.DarkText
import com.maestrovpn.tv.compose.premium.MaestroCrown
import com.maestrovpn.tv.compose.theme.PlayfairFamily
import com.maestrovpn.tv.utils.ConnectivityCheck
import com.maestrovpn.tv.vendor.Vendor
import com.maestrovpn.tv.whitelist.SubXhttpRuntime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val TvBgBrush = Brush.verticalGradient(listOf(Color(0xFF19130C), Color(0xFF0A0806)))
private val TvHeroBrush = Brush.verticalGradient(listOf(Color(0xFF211A12), Color(0xFF120E09)))
private val TvCardBrush = Brush.verticalGradient(listOf(Color(0xFF241D14), Color(0xFF15110C)))
private val TvCardFocusBrush = Brush.verticalGradient(listOf(Color(0xFF302618), Color(0xFF1C160E)))
private val TvCardSelectedBrush = Brush.verticalGradient(listOf(Color(0xFF183024), Color(0xFF101D17)))
private val TvBevelBorder = Brush.verticalGradient(listOf(Color(0x52F6DA8A), Color(0x14D9A441)))
private val TvSelectedBorder = Brush.verticalGradient(listOf(Color(0xCC2FE0A4), Color(0x4D2FE0A4)))
private val TvFocusBorderBrush = Brush.verticalGradient(listOf(Color(0xFFFFF0B8), DarkGold))
private val TvGold3DBrush = Brush.verticalGradient(listOf(Color(0xFFFFECA8), Color(0xFFE5B44A), Color(0xFFB5801E)))
private val TvGoldBezelBrush = Brush.linearGradient(listOf(Color(0xFFFFF0B8), DarkGold, Color(0xFF7A5310)))
private val TvGreenBezelBrush = Brush.linearGradient(listOf(Color(0xFF8CFFD7), DarkGreen, Color(0xFF137A55)))
private val TvOrbDishBrush = Brush.verticalGradient(listOf(Color(0xFF0B0906), Color(0xFF221B12)))
private val TvOrbDishFocusedBrush = Brush.verticalGradient(listOf(Color(0xFF120E09), Color(0xFF2E2417)))
private val TvGoldButtonText = Color(0xFF2C1E04)

/**
 * Responsive Android TV home in the dark-gold mobile design language with 3D beveled cards,
 * metallic gold/emerald medallion button, crisp single-line action buttons, and a two-column
 * country-grouped server picker. Uses cheap linear gradients (no full-screen radial gradients).
 */
@Composable
internal fun TvEskizHome(
    statusText: String,
    connected: Boolean,
    protocols: List<String>,
    selected: String?,
    delays: Map<String, Int> = emptyMap(),
    types: Map<String, String> = emptyMap(),
    activeProtocol: String?,
    accountLogin: String?,
    daysLeft: Int?,
    accountExpires: String?,
    hasSubProfile: Boolean,
    onToggleConnect: () -> Unit,
    onSelectProtocol: (String) -> Unit,
    onBuy: () -> Unit,
    onEnterCode: () -> Unit,
    onSplitTunnel: () -> Unit,
    onShareIos: () -> Unit,
    onEnterTrial: () -> Unit,
    onOpenAivpn: () -> Unit = {},
    aivpnAvailable: Boolean = false,
    aivpnActive: Boolean = false,
    connectFocus: FocusRequester,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val open: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
    val checkConnection: () -> Unit = {
        scope.launch(Dispatchers.IO) {
            val ok = ConnectivityCheck.isOnline()
            withContext(Dispatchers.Main) {
                Toast.makeText(context, ConnectivityCheck.verdict(ok, connected), Toast.LENGTH_LONG).show()
            }
        }
    }
    val updateApp: () -> Unit = {
        (context as? Activity)?.let { activity ->
            scope.launch(Dispatchers.IO) { runCatching { Vendor.checkUpdate(activity, true) } }
        }
    }

    val grid = remember(protocols, aivpnAvailable) { tvProtocolGrid(protocols, aivpnAvailable) }
    var picker by remember { mutableStateOf<String?>(null) }
    val pickerOpen = picker != null
    BackHandler(enabled = pickerOpen) { picker = null }

    val resolvedActive = visibleActiveProtocol(activeProtocol, selected)
    val currentTile = resolvedActive.let {
        when {
            isJflServerTag(it) -> JFL_GROUP_TAG
            it != null && it in grid.overflow -> TV_MORE_TAG
            else -> it
        }
    }

    var subDelays by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    LaunchedEffect(protocols) {
        if (protocols.isEmpty()) return@LaunchedEffect
        while (true) {
            SubXhttpRuntime.refreshDelays(protocols)
            val measured = protocols.mapNotNull { tag ->
                SubXhttpRuntime.cachedDelay(tag)?.toInt()?.let { tag to it }
            }.toMap()
            if (measured != subDelays) subDelays = measured
            delay(4_000)
        }
    }
    val allDelays = remember(delays, subDelays) { delays + subDelays }
    val lifetime = daysLeft != null && daysLeft >= 3650

    Box(Modifier.fillMaxSize().background(TvBgBrush)) {
        if (!pickerOpen) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 20.dp),
            ) {
                val compact = maxHeight < 600.dp
                val gap = if (compact) 9.dp else 12.dp
                val topRowHeight = if (compact) 52.dp else 58.dp
                val subRowHeight = if (compact) 42.dp else 46.dp

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    TvHeroPane(
                        connected = connected,
                        statusText = statusText,
                        activeProtocol = resolvedActive,
                        activeType = resolvedActive?.let { types[it] },
                        activePing = resolvedActive?.let { allDelays[it] },
                        accountLogin = accountLogin,
                        daysLeft = daysLeft,
                        accountExpires = accountExpires,
                        hasSubProfile = hasSubProfile,
                        onToggleConnect = onToggleConnect,
                        onEnterTrial = onEnterTrial,
                        connectFocus = connectFocus,
                        compact = compact,
                        modifier = Modifier.fillMaxHeight().weight(0.30f),
                    )

                    Column(
                        modifier = Modifier.fillMaxHeight().weight(0.70f),
                        verticalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        // Top action row: clean single-line buttons (no clipped subtitles or ellipsis).
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TvPrimaryGoldButton(
                                label = if (lifetime) "Подписка" else if (hasSubProfile) "Продлить" else "Купить VPN",
                                icon = MaestroCrown,
                                onClick = onBuy,
                                modifier = Modifier.weight(1f),
                                height = topRowHeight,
                            )
                            TvActionButton(
                                label = "Ввести код",
                                icon = Icons.Filled.Code,
                                onClick = onEnterCode,
                                modifier = Modifier.weight(1f),
                                height = topRowHeight,
                            )
                            TvActionButton(
                                label = "Приложения",
                                icon = Icons.Filled.Apps,
                                onClick = onSplitTunnel,
                                modifier = Modifier.weight(1f),
                                height = topRowHeight,
                            )
                            TvActionButton(
                                label = "Устройства",
                                icon = Icons.Filled.Devices,
                                onClick = onShareIos,
                                modifier = Modifier.weight(1f),
                                height = topRowHeight,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TvSmallButton("Обновить", Icons.Filled.SystemUpdate, updateApp, Modifier.weight(1f), height = subRowHeight)
                            TvSmallButton("Проверить сеть", Icons.Filled.Wifi, checkConnection, Modifier.weight(1f), height = subRowHeight)
                            TvSmallButton(
                                "8 977 811-65-64",
                                Icons.Filled.Call,
                                { open("tel:+79778116564") },
                                Modifier.weight(1f),
                                iconTint = DarkGoldLight,
                                height = subRowHeight,
                            )
                        }

                        TvSectionTitle("СЕРВЕРЫ")

                        val rows = remember(grid.tiles) { grid.tiles.chunked(4) }
                        val jflCount = remember(protocols) { jflServerCount(protocols) }
                        Column(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rows.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    row.forEach { protocol ->
                                        val isAivpn = protocol == AIVPN_TV_TAG
                                        val isJfl = protocol == JFL_GROUP_TAG
                                        val isMore = protocol == TV_MORE_TAG
                                        val tilePing = when {
                                            isAivpn || isJfl || isMore -> null
                                            else -> allDelays[protocol]
                                        }
                                        val tileCount = when {
                                            isJfl -> jflCount
                                            isMore -> grid.overflow.size
                                            else -> 0
                                        }
                                        TvProtocolCard(
                                            protocol = protocol,
                                            selected = if (isAivpn) aivpnActive else protocol == currentTile,
                                            aivpnActive = isAivpn && aivpnActive,
                                            onClick = {
                                                when {
                                                    isAivpn -> onOpenAivpn()
                                                    isJfl -> picker = JFL_GROUP_TAG
                                                    isMore -> picker = TV_MORE_TAG
                                                    else -> onSelectProtocol(protocol)
                                                }
                                            },
                                            ping = tilePing,
                                            jflCount = tileCount,
                                            type = types[protocol],
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                        )
                                    }
                                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pickerOpen) {
            val pickerTags = if (picker == JFL_GROUP_TAG) jflServerTags(protocols) else grid.overflow
            TvCountryServerPicker(
                title = if (picker == JFL_GROUP_TAG) "JFL" else "Все серверы",
                tags = pickerTags,
                selected = selected,
                delays = allDelays,
                types = types,
                onSelect = { tag ->
                    picker = null
                    onSelectProtocol(tag)
                },
                onDismiss = { picker = null },
            )
        }
    }
}

@Composable
private fun TvHeroPane(
    connected: Boolean,
    statusText: String,
    activeProtocol: String?,
    activeType: String?,
    activePing: Int?,
    accountLogin: String?,
    daysLeft: Int?,
    accountExpires: String?,
    hasSubProfile: Boolean,
    onToggleConnect: () -> Unit,
    onEnterTrial: () -> Unit,
    connectFocus: FocusRequester,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeLine = remember(connected, activeProtocol, activeType, activePing) {
        tvCleanActiveLine(connected, activeProtocol, activeType, activePing)
    }
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .shadow(10.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(TvHeroBrush, shape)
            .border(1.dp, TvBevelBorder, shape)
            .padding(horizontal = 18.dp, vertical = if (compact) 14.dp else 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.mipmap.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(if (compact) 34.dp else 40.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "MaestroVPN",
                color = DarkGoldLight,
                fontSize = if (compact) 21.sp else 24.sp,
                fontFamily = PlayfairFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
        ) {
            TvConnectButton(connected, onToggleConnect, connectFocus, compact)

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (connected) "Подключено" else statusText.ifBlank { "Отключено" },
                    color = if (connected) DarkGreen else DarkText,
                    fontSize = if (compact) 20.sp else 23.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = activeLine,
                    color = if (connected) DarkGoldLight else DarkMuted,
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (hasSubProfile || !accountLogin.isNullOrBlank() || daysLeft != null) {
            TvAccountCard(accountLogin, daysLeft, accountExpires)
        } else {
            TvPrimaryGoldButton(
                label = "2 дня бесплатно",
                icon = Icons.Filled.CardGiftcard,
                onClick = onEnterTrial,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
            )
        }
    }
}

private fun tvCleanActiveLine(
    connected: Boolean,
    activeProtocol: String?,
    activeType: String?,
    activePing: Int?,
): String {
    val label = if (activeProtocol == null) {
        "Автовыбор сервера"
    } else {
        val model = tvProtocolCardModel(activeProtocol, type = activeType)
        if (model.title == "Авто") "Автовыбор сервера" else model.title
    }
    val pingText = pingLabel(activePing)
    return when {
        connected && pingText != null -> "$label · $pingText"
        connected -> label
        else -> "Готово: $label"
    }
}

@Composable
private fun TvConnectButton(
    connected: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester,
    compact: Boolean,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val outerSize = if (compact) 148.dp else 178.dp
    val innerSize = outerSize - 18.dp
    val bezelBrush = if (connected) TvGreenBezelBrush else TvGoldBezelBrush
    val glowColor = if (connected) DarkGreen else DarkGold
    Box(
        modifier = Modifier
            .size(outerSize)
            .shadow(if (focused) 18.dp else 10.dp, CircleShape, ambientColor = glowColor, spotColor = glowColor)
            .focusRequester(focusRequester)
            .clip(CircleShape)
            .background(bezelBrush, CircleShape)
            .border(if (focused) 3.dp else 1.dp, if (focused) Color(0xFFFFF7D6) else Color(0x66FFFFFF), CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(innerSize)
                .clip(CircleShape)
                .background(if (focused) TvOrbDishFocusedBrush else TvOrbDishBrush, CircleShape)
                .border(1.5.dp, if (connected) Color(0x662FE0A4) else Color(0x55D9A441), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Filled.PowerSettingsNew,
                    contentDescription = if (connected) "Отключить VPN" else "Подключить VPN",
                    tint = if (connected) DarkGreen else DarkGoldLight,
                    modifier = Modifier.size(if (compact) 38.dp else 46.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (connected) "ОТКЛЮЧИТЬ" else "ПОДКЛЮЧИТЬ",
                    color = if (connected) DarkGreen else DarkGoldLight,
                    fontSize = if (compact) 11.5.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.08.em,
                )
            }
        }
    }
}

@Composable
private fun TvAccountCard(login: String?, daysLeft: Int?, expires: String?) {
    val lifetime = daysLeft != null && daysLeft >= 3650
    val expired = daysLeft != null && daysLeft <= 0
    val badgeText = when {
        lifetime -> "Безлимит"
        daysLeft == null -> "Аккаунт"
        expired -> "Истекла"
        else -> "$daysLeft ${tvDaysWord(daysLeft)}"
    }
    val subLine = when {
        lifetime -> "Бессрочно"
        expires != null -> "до $expires"
        expired -> "Продлите подписку"
        else -> "Подписка активна"
    }
    val displayLogin = login?.takeIf { it.isNotBlank() } ?: "Аккаунт"
    val shape = RoundedCornerShape(DarkPanelCorner)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(TvCardBrush, shape)
            .border(1.dp, TvBevelBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DarkAvatar(displayLogin.take(1))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                displayLogin,
                color = DarkText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subLine,
                color = if (expired) DarkRed else DarkMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        DarkBadge(badgeText, green = !expired)
    }
}

internal const val AIVPN_TV_TAG = "aivpn"
internal const val TV_MORE_TAG = "more"
private const val TV_MORE_TITLE = "Все серверы"

internal data class TvGrid(val tiles: List<String>, val overflow: List<String>)

internal fun tvProtocolGrid(protocols: List<String>, aivpnAvailable: Boolean = false): TvGrid {
    val raw = if (protocols.isEmpty()) {
        listOf("auto", "vless", "hysteria2", "vless-s3")
    } else {
        tvHomeProtocolTags(protocols)
    }.filterNot { it == AIVPN_TV_TAG || it == TV_MORE_TAG }

    val hasAuto = raw.any { it.trim().lowercase(Locale.ROOT) == "auto" }
    val base = if (hasAuto) {
        raw.filterNot {
            val l = it.trim().lowercase(Locale.ROOT)
            l == "автовыбор" || l == "urltest"
        }
    } else {
        raw
    }

    val capacity = if (aivpnAvailable) 7 else 8
    val grid = if (base.size <= capacity) {
        TvGrid(base, emptyList())
    } else {
        TvGrid(base.take(capacity - 1) + TV_MORE_TAG, base.drop(capacity - 1))
    }
    return if (aivpnAvailable) grid.copy(tiles = grid.tiles + AIVPN_TV_TAG) else grid
}

internal fun visibleTvProtocols(protocols: List<String>, aivpnAvailable: Boolean = false): List<String> =
    tvProtocolGrid(protocols, aivpnAvailable).tiles

@Composable
private fun TvProtocolCard(
    protocol: String,
    selected: Boolean,
    aivpnActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    ping: Int? = null,
    jflCount: Int = 0,
    type: String? = null,
) {
    val model = remember(protocol, jflCount, type, aivpnActive) {
        val base = tvProtocolCardModel(protocol, jflCount, type)
        if (protocol == AIVPN_TV_TAG) {
            base.copy(subtitle = if (aivpnActive) "Включён" else "Бета")
        } else {
            base
        }
    }
    TvSurfaceCard(modifier = modifier, selected = selected, onClick = onClick, contentPadding = 12.dp) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (model.flag.isNotEmpty()) {
                CountryFlagBadge(flag = model.flag, icon = model.icon, size = 38.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Color(0x282FE0A4) else Color(0x22D9A441))
                        .border(1.dp, if (selected) Color(0x552FE0A4) else Color(0x44F6DA8A), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        model.icon,
                        null,
                        tint = if (selected) DarkGreen else DarkGoldLight,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            BasicText(
                model.title,
                style = LocalTextStyle.current.merge(
                    TextStyle(
                        color = if (selected) DarkGreen else DarkText,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                ),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 16.sp, stepSize = 0.5.sp),
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    model.subtitle,
                    color = if (selected) DarkGreen else DarkMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val pingText = pingLabel(ping)
                if (pingText != null) {
                    Text(" · ", color = DarkFaint, fontSize = 11.5.sp, lineHeight = 15.sp, maxLines = 1)
                    Text(
                        pingText,
                        color = if (selected) DarkGreen else tvPingColor(ping ?: 0),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TvPrimaryGoldButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(DarkPanelCorner)
    Row(
        modifier = modifier
            .height(height)
            .shadow(if (focused) 14.dp else 8.dp, shape, ambientColor = DarkGold, spotColor = DarkGold)
            .clip(shape)
            .background(TvGold3DBrush, shape)
            .border(if (focused) 2.5.dp else 1.dp, if (focused) Color.White else Color(0x88FFF6D0), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = TvGoldButtonText, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(7.dp))
        Text(
            label,
            color = TvGoldButtonText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TvActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp,
) {
    TvSurfaceCard(
        modifier = modifier.height(height),
        onClick = onClick,
        selected = false,
        contentPadding = 10.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x22D9A441))
                    .border(1.dp, Color(0x38F6DA8A), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = DarkGoldLight, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                color = DarkText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TvSmallButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = DarkGoldLight,
    height: Dp = 44.dp,
    fillWidth: Boolean = true,
) {
    TvSurfaceCard(modifier = modifier.height(height), onClick = onClick, contentPadding = 10.dp) {
        Row(
            modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                color = DarkText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TvSectionTitle(title: String) {
    Text(
        title,
        color = DarkFaint,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.12.em,
        modifier = Modifier.padding(start = 2.dp, top = 2.dp),
    )
}

@Composable
private fun TvSurfaceCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 14.dp,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(DarkPanelCorner)
    val bgBrush = when {
        focused -> TvCardFocusBrush
        selected -> TvCardSelectedBrush
        else -> TvCardBrush
    }
    val borderBrush = when {
        focused -> TvFocusBorderBrush
        selected -> TvSelectedBorder
        else -> TvBevelBorder
    }
    val borderWidth = when {
        focused -> 2.5.dp
        selected -> 1.5.dp
        else -> 1.dp
    }
    val elevation = when {
        focused -> 12.dp
        selected -> 6.dp
        else -> 4.dp
    }
    val shadowColor = when {
        focused -> DarkGold
        selected -> DarkGreen
        else -> Color.Black
    }
    Box(
        modifier = modifier
            .shadow(elevation, shape, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(shape)
            .background(bgBrush, shape)
            .border(borderWidth, borderBrush, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(contentPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}

private fun tvProtocolIcon(protocol: String) = when (protocol) {
    "auto" -> Icons.Filled.Speed
    "hysteria2" -> Icons.Filled.Layers
    "vless" -> Icons.Filled.Shield
    else -> Icons.Filled.Wifi
}

private fun tvProtocolLabel(protocol: String) = when (protocol.lowercase()) {
    JFL_GROUP_TAG -> "JFL"
    "auto" -> "Авто"
    "hysteria2" -> "Hysteria2"
    "vless" -> "VLESS"
    else -> protocol
}

private fun tvProtocolBadge(protocol: String) = when (protocol.lowercase()) {
    "auto" -> "автовыбор"
    "hysteria2" -> "быстрый"
    "vless" -> "универсальный"
    else -> "доступен"
}

private data class TvProtocolCardModel(
    val flag: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
)

private fun tvProtocolCardModel(
    protocol: String,
    jflCount: Int = 0,
    type: String? = null,
): TvProtocolCardModel {
    if (protocol == JFL_GROUP_TAG || protocol == TV_MORE_TAG) {
        val count = if (jflCount > 0) "$jflCount ${tvServersWord(jflCount)}" else "серверы"
        val title = if (protocol == JFL_GROUP_TAG) "JFL" else TV_MORE_TITLE
        return TvProtocolCardModel("", title, count, Icons.Filled.Public)
    }
    when (protocol.trim().lowercase(Locale.ROOT)) {
        "auto", "urltest", "select", "автовыбор" -> return TvProtocolCardModel("", "Авто", "автовыбор", Icons.Filled.Speed)
        AIVPN_TV_TAG -> return TvProtocolCardModel("", "НейроПротокол", "Бета", Icons.Filled.Psychology)
        "vless" -> return TvProtocolCardModel("🇪🇸", "Испания", "VLESS", Icons.Filled.Shield)
        "hysteria2" -> return TvProtocolCardModel("🇮🇹", "Италия", "Hysteria2", Icons.Filled.Layers)
        "vless-s3" -> return TvProtocolCardModel("🇳🇱", "Нидерланды", "VLESS S3", Icons.Filled.Shield)
        "vless-s4" -> return TvProtocolCardModel("🇮🇹", "Италия", "VLESS", Icons.Filled.Shield)
    }
    serverLabel(protocol, type, SubXhttpRuntime.isSubXhttpTag(protocol))?.let { label ->
        return TvProtocolCardModel(label.flag, label.name, label.detail, Icons.Filled.Public)
    }
    return TvProtocolCardModel("", tvProtocolLabel(protocol), tvProtocolBadge(protocol), tvProtocolIcon(protocol))
}

@Composable
private fun TvCountryServerPicker(
    title: String,
    tags: List<String>,
    selected: String?,
    delays: Map<String, Int>,
    types: Map<String, String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val groups = remember(tags, selected, delays, types) {
        buildPhoneCountryGroups(
            tags = tags,
            selected = selected,
            showCdnServers = false,
            delays = delays,
            types = types,
        )
    }
    var activeCountryKey by remember(groups.map { it.key }) {
        mutableStateOf(
            groups.firstOrNull { it.hasSelected }?.key
                ?: groups.firstOrNull()?.key,
        )
    }
    val activeGroup = groups.firstOrNull { it.key == activeCountryKey } ?: groups.firstOrNull()
    val firstCountryFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstCountryFocus.requestFocus() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBgBrush)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        color = DarkText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${groups.size} ${tvCountriesWord(groups.size)} · ${tags.size} ${tvServersWord(tags.size)} · быстрые сверху",
                        color = DarkMuted,
                        fontSize = 13.sp,
                    )
                }
                TvSmallButton("Закрыть", Icons.Filled.Close, onDismiss, height = 44.dp, fillWidth = false)
            }

            Spacer(Modifier.height(16.dp))

            if (groups.isEmpty()) {
                val emptyShape = RoundedCornerShape(20.dp)
                Box(
                    Modifier
                        .fillMaxSize()
                        .shadow(8.dp, emptyShape, ambientColor = Color.Black, spotColor = Color.Black)
                        .clip(emptyShape)
                        .background(TvHeroBrush, emptyShape)
                        .border(1.dp, TvBevelBorder, emptyShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Список серверов пока недоступен", color = DarkMuted, fontSize = 15.sp)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize().focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(0.38f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                    ) {
                        itemsIndexed(groups, key = { _, g -> g.key }) { index, group ->
                            val isCurrent = group.key == activeGroup?.key
                            TvCountryRow(
                                group = group,
                                highlighted = isCurrent,
                                onFocused = { activeCountryKey = group.key },
                                onClick = {
                                    if (group.entries.size == 1) {
                                        onSelect(group.entries.first().tag)
                                    } else {
                                        activeCountryKey = group.key
                                    }
                                },
                                modifier = if (index == 0) Modifier.focusRequester(firstCountryFocus) else Modifier,
                            )
                        }
                    }

                    val rightShape = RoundedCornerShape(20.dp)
                    Column(
                        modifier = Modifier
                            .weight(0.62f)
                            .fillMaxHeight()
                            .shadow(8.dp, rightShape, ambientColor = Color.Black, spotColor = Color.Black)
                            .clip(rightShape)
                            .background(TvHeroBrush, rightShape)
                            .border(1.dp, TvBevelBorder, rightShape)
                            .padding(16.dp),
                    ) {
                        if (activeGroup != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CountryFlagBadge(flag = activeGroup.flag, icon = Icons.Filled.Public, size = 30.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    activeGroup.key,
                                    color = DarkText,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    "${activeGroup.entries.size} ${tvServersWord(activeGroup.entries.size)}",
                                    color = DarkGoldLight,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                            ) {
                                itemsIndexed(activeGroup.entries, key = { _, e -> e.tag }) { _, entry ->
                                    TvServerEntryRow(
                                        title = if (activeGroup.entries.size == 1 && activeGroup.key != OTHER_COUNTRY_GROUP) {
                                            activeGroup.key
                                        } else {
                                            entry.nodeTitle
                                        },
                                        entry = entry,
                                        selected = entry.tag == selected,
                                        onClick = { onSelect(entry.tag) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvCountryRow(
    group: PhoneCountryGroup,
    highlighted: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countText = "${group.entries.size} ${tvServersWord(group.entries.size)}"
    TvSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .onFocusChanged { if (it.isFocused) onFocused() },
        selected = group.hasSelected || highlighted,
        onClick = onClick,
        contentPadding = 12.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CountryFlagBadge(flag = group.flag, icon = Icons.Filled.Public, size = 32.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    group.key,
                    color = DarkText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (group.hasSelected) "Выбран · $countText" else countText,
                    color = if (group.hasSelected) DarkGreen else DarkMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val pingText = pingLabel(group.bestPing)
            if (pingText != null) {
                Text(
                    pingText,
                    color = tvPingColor(group.bestPing ?: 0),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
            }
            Icon(
                Icons.Filled.ChevronRight,
                null,
                tint = if (highlighted) DarkGoldLight else DarkFaint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TvServerEntryRow(
    title: String,
    entry: PhoneServerEntry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val dotColor = when {
        selected -> DarkGreen
        entry.unavailable -> DarkFaint
        entry.ping != null -> tvPingColor(entry.ping)
        else -> DarkFaint
    }
    TvSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .alpha(if (entry.unavailable) 0.48f else 1f),
        selected = selected,
        onClick = onClick,
        contentPadding = 12.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    color = DarkText,
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    entry.detail,
                    color = DarkMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val pingText = when {
                entry.unavailable -> "недоступен"
                entry.ping != null -> "${entry.ping} мс"
                else -> "—"
            }
            Text(
                pingText,
                color = if (entry.unavailable || entry.ping == null) DarkFaint else tvPingColor(entry.ping),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(Modifier.width(10.dp))
            Icon(
                if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                null,
                tint = if (selected) DarkGreen else DarkFaint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun tvServersWord(count: Int): String = when {
    count % 100 in 11..14 -> "серверов"
    count % 10 == 1 -> "сервер"
    count % 10 in 2..4 -> "сервера"
    else -> "серверов"
}

private fun tvCountriesWord(count: Int): String = when {
    count % 100 in 11..14 -> "стран"
    count % 10 == 1 -> "страна"
    count % 10 in 2..4 -> "страны"
    else -> "стран"
}

private fun tvPingColor(delay: Int): Color = when {
    delay <= 300 -> DarkGreen
    delay <= 600 -> DarkAmber
    else -> DarkRed
}

private fun tvDaysWord(days: Int): String = when {
    days % 100 in 11..14 -> "дней"
    days % 10 == 1 -> "день"
    days % 10 in 2..4 -> "дня"
    else -> "дней"
}
