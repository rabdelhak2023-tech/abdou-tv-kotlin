package com.abdoutv.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    prefs: PrefsManager,
    onClose: () -> Unit,
    onSwitchServer: () -> Unit,
    onLogoutAll: () -> Unit,
    onOpenManage: () -> Unit,
    onRefreshChannels: () -> Unit
) {
    BackHandler { onClose() }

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

    LaunchedEffect(prefs.serverUrl, prefs.username) {
        val info = XtreamApi.getAccountStatus(prefs.serverUrl, prefs.username, prefs.password)
        if (info != null) {
            accountStatus = info
            statusText = info.status
            prefs.cachedExpiry = info.expiryFormatted
        } else {
            statusText = AppLang.t("fetch_failed")
        }
    }

    val isBlue = appTheme == "blue"
    val bgColor = if (isBlue) Color(0xFF0A1428) else Color(0xFF121212)
    val cardColor = if (isBlue) Color(0xFF112240) else Color(0xFF1C1C1C)
    val accentColor = if (isBlue) Color(0xFF40C4FF) else Color(0xFFFF5252)

    CompositionLocalProvider(LocalLayoutDirection provides AppLang.layoutDirection) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
        ) {
            Surface(color = cardColor, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${AppLang.t("app_name")} - ${AppLang.t("settings_title")}",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader(AppLang.t("lang_sec"), accentColor)
                    SettingsCard(cardColor) {
                        SelectableRow("العربية (Arabic)", null, appLang == "ar", accentColor) {
                            appLang = "ar"; prefs.appLang = "ar"
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        SelectableRow("English (الإنجليزية)", null, appLang == "en", accentColor) {
                            appLang = "en"; prefs.appLang = "en"
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        SelectableRow("Français (الفرنسية)", null, appLang == "fr", accentColor) {
                            appLang = "fr"; prefs.appLang = "fr"
                        }
                    }
                }

                item {
                    SectionHeader(AppLang.t("sub_status_sec"), accentColor)
                    SettingsCard(cardColor) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF69F0AE))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("${AppLang.t("status")}: $statusText", color = Color.White, fontWeight = FontWeight.Bold)
                                val exp = accountStatus?.expiryFormatted ?: prefs.cachedExpiry.ifEmpty { "--" }
                                val cons = "${accountStatus?.activeCons ?: "--"} / ${accountStatus?.maxCons ?: "--"}"
                                Text(
                                    "${AppLang.t("expiry")}: $exp  •  ${AppLang.t("connections")}: $cons\n${AppLang.t("user_label")}: ${prefs.username}",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                item {
                    SectionHeader(AppLang.t("saved_servers_sec"), accentColor)
                    SettingsCard(cardColor) {
                        servers.forEachIndexed { idx, srv ->
                            val isCurrent = srv.url == prefs.serverUrl && srv.user == prefs.username
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isCurrent) {
                                        prefs.serverUrl = srv.url
                                        prefs.username = srv.user
                                        prefs.password = srv.pass
                                        prefs.clearStreamCache()
                                        prefs.lastStreamId = ""
                                        onSwitchServer()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isCurrent) Icons.Rounded.CheckCircle else Icons.Rounded.Dns,
                                    contentDescription = null,
                                    tint = if (isCurrent) Color(0xFF69F0AE) else Color.White54
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(srv.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (isCurrent) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(AppLang.t("active_badge"), color = Color(0xFF69F0AE), fontSize = 11.sp)
                                        }
                                    }
                                    Text("${srv.user} • ${srv.url}", color = Color.White54, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { editIndex = idx; showServerDialog = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color(0xFFFFC107))
                                }
                                IconButton(onClick = {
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
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color(0xFFFF5252))
                                }
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editIndex = null; showServerDialog = true }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = accentColor)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(AppLang.t("add_server"), color = accentColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    SectionHeader(AppLang.t("theme_sec"), accentColor)
                    SettingsCard(cardColor) {
                        SelectableRow(AppLang.t("theme_dark"), null, appTheme == "dark", accentColor) {
                            appTheme = "dark"; prefs.appTheme = "dark"
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        SelectableRow(AppLang.t("theme_blue"), null, appTheme == "blue", accentColor) {
                            appTheme = "blue"; prefs.appTheme = "blue"
                        }
                    }
                }

                item {
                    SectionHeader(AppLang.t("manage_sec"), accentColor)
                    SettingsCard(cardColor) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenManage() }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color(0xFF69F0AE))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(AppLang.t("manage_tile"), color = Color.White, modifier = Modifier.weight(1f))
                        }
                    }
                }

                item {
                    SectionHeader(AppLang.t("format_sec"), accentColor)
                    SettingsCard(cardColor) {
                        SelectableRow("MPEG-TS (ts)", AppLang.t("format_ts_sub"), streamFormat == "ts", accentColor) {
                            streamFormat = "ts"; prefs.streamFormat = "ts"
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        SelectableRow("HLS (m3u8)", AppLang.t("format_hls_sub"), streamFormat == "m3u8", accentColor) {
                            streamFormat = "m3u8"; prefs.streamFormat = "m3u8"
                        }
                    }
                }

                item {
                    SectionHeader(AppLang.t("aspect_sec"), accentColor)
                    SettingsCard(cardColor) {
                        SelectableRow(AppLang.t("aspect_fill"), null, aspectMode == "fill", accentColor) {
                            aspectMode = "fill"; prefs.aspectMode = "fill"
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        SelectableRow(AppLang.t("aspect_fit"), null, aspectMode == "contain", accentColor) {
                            aspectMode = "contain"; prefs.aspectMode = "contain"
                        }
                    }
                }
                item {
                    SectionHeader(AppLang.t("banner_sec"), accentColor)
                    SettingsCard(cardColor) {
                        SelectableRow(AppLang.t("sec_3"), null, bannerDuration == 3, accentColor) {
                            bannerDuration = 3; prefs.bannerDuration = 3
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        SelectableRow(AppLang.t("sec_5"), null, bannerDuration == 5, accentColor) {
                            bannerDuration = 5; prefs.bannerDuration = 5
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        SelectableRow(AppLang.t("sec_8"), null, bannerDuration == 8, accentColor) {
                            bannerDuration = 8; prefs.bannerDuration = 8
                        }
                    }
                }

                item {
                    SectionHeader(AppLang.t("ua_sec"), accentColor)
                    SettingsCard(cardColor) {
                        SelectableRow("TiviMate Player", null, userAgent.contains("TiviMate"), accentColor) {
                            userAgent = "TiviMate/4.7.0 (Linux; Android)"; prefs.userAgent = userAgent
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        SelectableRow("VLC Media Player", null, userAgent.contains("VLC"), accentColor) {
                            userAgent = "VLC/3.0.18 LibVLC/3.0.18"; prefs.userAgent = userAgent
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        SelectableRow("ExoPlayer / Android TV", null, userAgent.contains("ExoPlayer"), accentColor) {
                            userAgent = "ExoPlayerLib/2.19.1 (Linux; Android)"; prefs.userAgent = userAgent
                        }
                    }
                }

                item {
                    SectionHeader(AppLang.t("sync_sec"), accentColor)
                    SettingsCard(cardColor) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prefs.clearStreamCache()
                                    onRefreshChannels()
                                    onClose()
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = Color(0xFFFFAB40))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(AppLang.t("clear_cache"), color = Color.White)
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prefs.clearAll()
                                    onLogoutAll()
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = Color(0xFFFF5252))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(AppLang.t("logout_all"), color = Color(0xFFFF5252), fontWeight = FontWeight.Bold)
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
private fun SectionHeader(title: String, color: Color) {
    Text(text = title, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun SettingsCard(bg: Color, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
private fun SelectableRow(title: String, subtitle: String?, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) accent.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) accent else Color.White54
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, color = if (selected) Color.White else Color.White.copy(alpha = 0.75f), fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            if (subtitle != null) {
                Text(subtitle, color = Color.White54, fontSize = 11.5.sp)
            }
        }
    }
}
