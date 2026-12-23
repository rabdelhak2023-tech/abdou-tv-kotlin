package com.abdoutv.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SideSettingsOverlay(
    prefs: PrefsManager,
    onClose: () -> Unit,
    onPrefsChanged: () -> Unit,
    onSwitchServer: () -> Unit,
    onLogoutAll: () -> Unit,
    onOpenManage: () -> Unit,
    onRefreshChannels: () -> Unit
) {
    var subPage by remember { mutableStateOf("main") }

    var appLang by remember { mutableStateOf(prefs.appLang) }
    var appTheme by remember { mutableStateOf(prefs.appTheme) }
    var streamFormat by remember { mutableStateOf(prefs.streamFormat) }
    var aspectMode by remember { mutableStateOf(prefs.aspectMode) }
    var bannerDuration by remember { mutableIntStateOf(prefs.bannerDuration) }
    var userAgent by remember { mutableStateOf(prefs.userAgent) }
    var servers by remember { mutableStateOf(prefs.getServers().toList()) }
    var accountStatus by remember { mutableStateOf<AccountStatus?>(null) }
    var statusText by remember { mutableStateOf(AppLang.t("checking")) }

    var showServerDialog by remember { mutableStateOf(false) }
    var editIndex by remember { mutableStateOf<Int?>(null) }

    val firstItemFocus = remember { FocusRequester() }

    BackHandler {
        if (subPage != "main") {
            subPage = "main"
        } else {
            onClose()
        }
    }

    LaunchedEffect(subPage) {
        delay(80L)
        runCatching { firstItemFocus.requestFocus() }
    }

    LaunchedEffect(prefs.serverUrl, prefs.username) {
        val info = XtreamApi.getAccountStatus(prefs.serverUrl, prefs.username, prefs.password)
        if (info != null) {
            accountStatus = info
            statusText = info.status
            prefs.cachedExpiry = info.expiryFormatted
            prefs.cachedExpiryMillis = info.expiryMillis
            onPrefsChanged()
        } else {
            statusText = AppLang.t("fetch_failed")
        }
    }

    val isBlue = appTheme == "blue"
    val panelBg = if (isBlue) Color(0xFF0A1428).copy(alpha = 0.95f) else Color(0xFF141414).copy(alpha = 0.95f)
    val cardColor = if (isBlue) Color(0xFF112240) else Color(0xFF1F1F1F)
    val accentColor = if (isBlue) Color(0xFF40C4FF) else Color(0xFFFF5252)

    val headerTitle = when (subPage) {
        "servers" -> AppLang.t("saved_servers_sec")
        "player" -> AppLang.t("format_sec")
        "appearance" -> AppLang.t("theme_sec")
        "sync" -> AppLang.t("sync_sec")
        else -> AppLang.t("settings_title")
    }
    CompositionLocalProvider(LocalLayoutDirection provides AppLang.layoutDirection) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Surface(
                modifier = Modifier
                    .width(340.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = panelBg,
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.85f)),
                shadowElevation = 14.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (subPage != "main") subPage = "main" else onClose()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (subPage != "main") Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = headerTitle,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (subPage == "main") {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = cardColor,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF69F0AE), modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text("${AppLang.t("status")}: $statusText", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            val exp = accountStatus?.expiryFormatted ?: prefs.cachedExpiry.ifEmpty { "--" }
                                            Text("${AppLang.t("expiry")}: $exp", color = Color(0xFFFFAB40), fontSize = 11.sp)
                                        }
                                    }
                                }
                            }

                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.Dns,
                                    title = AppLang.t("saved_servers_sec"),
                                    subtitle = prefs.username,
                                    accent = accentColor,
                                    isBlue = isBlue,
                                    modifier = Modifier.focusRequester(firstItemFocus),
                                    onClick = { subPage = "servers" }
                                )
                            }

                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.LiveTv,
                                    title = AppLang.t("format_sec"),
                                    subtitle = "${streamFormat.uppercase()} • ${if (aspectMode == "fill") "FILL" else "FIT"}",
                                    accent = accentColor,
                                    isBlue = isBlue,
                                    onClick = { subPage = "player" }
                                )
                            }

                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.Palette,
                                    title = AppLang.t("theme_sec"),
                                    subtitle = "${appLang.uppercase()} • ${bannerDuration}s",
                                    accent = accentColor,
                                    isBlue = isBlue,
                                    onClick = { subPage = "appearance" }
                                )
                            }

                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.Tune,
                                    title = AppLang.t("manage_sec"),
                                    subtitle = AppLang.t("manage_tile"),
                                    accent = accentColor,
                                    isBlue = isBlue,
                                    onClick = onOpenManage
                                )
                            }

                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.CleaningServices,
                                    title = AppLang.t("sync_sec"),
                                    subtitle = AppLang.t("clear_cache"),
                                    accent = accentColor,
                                    isBlue = isBlue,
                                    onClick = { subPage = "sync" }
                                )
                            }
                        }
                        if (subPage == "servers") {
                            item {
                                SubOptionTile(
                                    title = "+ ${AppLang.t("add_server")}",
                                    subtitle = null,
                                    selected = false,
                                    accent = accentColor,
                                    isBlue = isBlue,
                                    modifier = Modifier.focusRequester(firstItemFocus),
                                    onClick = { editIndex = null; showServerDialog = true }
                                )
                            }
                            items(servers.size) { idx ->
                                val srv = servers[idx]
                                val isCurrent = srv.url == prefs.serverUrl && srv.user == prefs.username
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = cardColor,
                                    border = BorderStroke(1.dp, if (isCurrent) Color(0xFF69F0AE) else Color.White.copy(alpha = 0.1f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(enabled = !isCurrent) {
                                                    prefs.serverUrl = srv.url
                                                    prefs.username = srv.user
                                                    prefs.password = srv.pass
                                                    prefs.clearStreamCache()
                                                    prefs.lastStreamId = ""
                                                    onSwitchServer()
                                                }
                                        ) {
                                            Text(
                                                text = if (isCurrent) "✓ ${srv.name}" else srv.name,
                                                color = if (isCurrent) Color(0xFF69F0AE) else Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(srv.user, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                        }
                                        IconButton(onClick = { editIndex = idx; showServerDialog = true }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(
                                            modifier = Modifier.size(32.dp),
                                            onClick = {
                                                val mutable = prefs.getServers()
                                                mutable.removeAt(idx)
                                                prefs.saveServers(mutable)
                                                servers = mutable.toList()
                                                if (isCurrent) {
                                                    if (mutable.isNotEmpty()) {
                                                        val next = mutable.first()
                                                        prefs.serverUrl = next.url
                                                        prefs.username = next.user
                                                        prefs.password = next.pass
                                                        prefs.clearStreamCache()
                                                        prefs.lastStreamId = ""
                                                        onSwitchServer()
                                                    } else {
                                                        prefs.clearAll()
                                                        onLogoutAll()
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(17.dp))
                                        }
                                    }
                                }
                            }
                        }

                        if (subPage == "player") {
                            item {
                                Text(AppLang.t("format_sec"), color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("Auto (TS / HLS)", "تبديل تلقائي ذكي حسب القناة", streamFormat == "auto", accentColor, isBlue, Modifier.focusRequester(firstItemFocus)) {
                                    streamFormat = "auto"; prefs.streamFormat = "auto"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("MPEG-TS (ts)", AppLang.t("format_ts_sub"), streamFormat == "ts", accentColor, isBlue) {
                                    streamFormat = "ts"; prefs.streamFormat = "ts"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("HLS (m3u8)", AppLang.t("format_hls_sub"), streamFormat == "m3u8", accentColor, isBlue) {
                                    streamFormat = "m3u8"; prefs.streamFormat = "m3u8"; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(AppLang.t("aspect_sec"), color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile(AppLang.t("aspect_fill"), null, aspectMode == "fill", accentColor, isBlue) {
                                    aspectMode = "fill"; prefs.aspectMode = "fill"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("aspect_fit"), null, aspectMode == "contain", accentColor, isBlue) {
                                    aspectMode = "contain"; prefs.aspectMode = "contain"; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(AppLang.t("ua_sec"), color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("TiviMate Player", null, userAgent.contains("TiviMate"), accentColor, isBlue) {
                                    userAgent = "TiviMate/4.7.0 (Linux; Android)"; prefs.userAgent = userAgent; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("VLC Media Player", null, userAgent.contains("VLC"), accentColor, isBlue) {
                                    userAgent = "VLC/3.0.18 LibVLC/3.0.18"; prefs.userAgent = userAgent; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("ExoPlayer / Android TV", null, userAgent.contains("ExoPlayer"), accentColor, isBlue) {
                                    userAgent = "ExoPlayerLib/2.19.1 (Linux; Android)"; prefs.userAgent = userAgent; onPrefsChanged()
                                }
                            }
                        }
                        if (subPage == "appearance") {
                            item {
                                Text(AppLang.t("lang_sec"), color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("العربية (Arabic)", null, appLang == "ar", accentColor, isBlue, Modifier.focusRequester(firstItemFocus)) {
                                    appLang = "ar"; prefs.appLang = "ar"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("English (الإنجليزية)", null, appLang == "en", accentColor, isBlue) {
                                    appLang = "en"; prefs.appLang = "en"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("Français (الفرنسية)", null, appLang == "fr", accentColor, isBlue) {
                                    appLang = "fr"; prefs.appLang = "fr"; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(AppLang.t("theme_sec"), color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile(AppLang.t("theme_dark"), null, appTheme == "dark", accentColor, isBlue) {
                                    appTheme = "dark"; prefs.appTheme = "dark"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("theme_blue"), null, appTheme == "blue", accentColor, isBlue) {
                                    appTheme = "blue"; prefs.appTheme = "blue"; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(AppLang.t("banner_sec"), color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile(AppLang.t("sec_3"), null, bannerDuration == 3, accentColor, isBlue) {
                                    bannerDuration = 3; prefs.bannerDuration = 3; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("sec_5"), null, bannerDuration == 5, accentColor, isBlue) {
                                    bannerDuration = 5; prefs.bannerDuration = 5; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("sec_8"), null, bannerDuration == 8, accentColor, isBlue) {
                                    bannerDuration = 8; prefs.bannerDuration = 8; onPrefsChanged()
                                }
                            }
                        }

                        if (subPage == "sync") {
                            item {
                                SubOptionTile(AppLang.t("clear_cache"), null, false, accentColor, isBlue, Modifier.focusRequester(firstItemFocus)) {
                                    prefs.clearStreamCache()
                                    onRefreshChannels()
                                    onClose()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("logout_all"), null, false, Color(0xFFFF5252), false) {
                                    prefs.clearAll()
                                    onLogoutAll()
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showServerDialog) {
            val existing = editIndex?.let { servers[it] }
            var sName by remember { mutableStateOf(existing?.name ?: "") }
            var sUrl by remember { mutableStateOf(existing?.url ?: "") }
            var sUser by remember { mutableStateOf(existing?.user ?: "") }
            var sPass by remember { mutableStateOf(existing?.pass ?: "") }

            AlertDialog(
                onDismissRequest = { showServerDialog = false },
                containerColor = cardColor,
                title = { Text(if (editIndex != null) AppLang.t("edit_server") else AppLang.t("add_server"), color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text(AppLang.t("server_name_hint")) }, singleLine = true)
                        OutlinedTextField(value = sUrl, onValueChange = { sUrl = it }, label = { Text(AppLang.t("server_url")) }, singleLine = true)
                        OutlinedTextField(value = sUser, onValueChange = { sUser = it }, label = { Text(AppLang.t("username")) }, singleLine = true)
                        OutlinedTextField(value = sPass, onValueChange = { sPass = it }, label = { Text(AppLang.t("password")) }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                    }
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        onClick = {
                            if (sUrl.isNotBlank() && sUser.isNotBlank() && sPass.isNotBlank()) {
                                val updated = ServerItem(
                                    name = sName.trim().ifEmpty { "Server ${servers.size + 1}" },
                                    url = sUrl.trim(),
                                    user = sUser.trim(),
                                    pass = sPass.trim()
                                )
                                val mutable = prefs.getServers()
                                val wasActive = existing != null && existing.url == prefs.serverUrl && existing.user == prefs.username
                                if (editIndex != null) {
                                    mutable[editIndex!!] = updated
                                } else {
                                    mutable.add(updated)
                                }
                                prefs.saveServers(mutable)
                                servers = mutable.toList()
                                showServerDialog = false
                                if (editIndex == null || wasActive) {
                                    prefs.serverUrl = updated.url
                                    prefs.username = updated.user
                                    prefs.password = updated.pass
                                    prefs.clearStreamCache()
                                    prefs.lastStreamId = ""
                                    onSwitchServer()
                                }
                            }
                        }
                    ) {
                        Text(if (editIndex != null) AppLang.t("save") else AppLang.t("save_and_run"), color = if (isBlue) Color.Black else Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showServerDialog = false }) { Text(AppLang.t("cancel")) }
                }
            )
        }
    }
}
@Composable
private fun MainMenuTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    isBlue: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFocused) accent else Color.White.copy(alpha = 0.06f))
            .then(if (isFocused) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(10.dp)) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused && isBlue) Color.Black else (if (isFocused) Color.White else accent),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isFocused && isBlue) Color.Black else Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = if (isFocused && isBlue) Color.Black.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = if (isFocused && isBlue) Color.Black else Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SubOptionTile(
    title: String,
    subtitle: String?,
    selected: Boolean,
    accent: Color,
    isBlue: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isFocused -> accent
        selected -> accent.copy(alpha = 0.25f)
        else -> Color.White.copy(alpha = 0.05f)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .then(if (isFocused) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(10.dp)) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isFocused && isBlue) Color.Black else (if (isFocused || selected) Color.White else Color.White.copy(alpha = 0.5f)),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isFocused && isBlue) Color.Black else Color.White,
                fontWeight = if (isFocused || selected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = if (isFocused && isBlue) Color.Black.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
