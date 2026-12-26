package com.abdoutv.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
    var cornerStyle by remember {
        mutableStateOf(if (prefs.cornerStyle == "meander") "rounded" else prefs.cornerStyle)
    }
    var screenOrientation by remember { mutableStateOf(prefs.screenOrientation) }
    val hostActivity = androidx.compose.ui.platform.LocalContext.current as? MainActivity
    val context = androidx.compose.ui.platform.LocalContext.current
    val bismillahPrefs = remember { context.getSharedPreferences("abdou_tv_prefs", android.content.Context.MODE_PRIVATE) }
    var showBismillah by remember { mutableStateOf(bismillahPrefs.getBoolean("show_bismillah", true)) }
    var settingsLayoutMode by remember { mutableStateOf(bismillahPrefs.getString("settings_layout", "modern") ?: "modern") }
    var clockPosition by remember { mutableStateOf(prefs.clockPosition) }
    var clockAlpha by remember { mutableFloatStateOf(prefs.clockAlpha) }
    var clockSize by remember { mutableIntStateOf(prefs.clockSize) }
    var streamFormat by remember { mutableStateOf(prefs.streamFormat) }
    var aspectMode by remember { mutableStateOf(prefs.aspectMode) }
    var bannerDuration by remember { mutableIntStateOf(prefs.bannerDuration) }
    var userAgent by remember { mutableStateOf(prefs.userAgent) }
    var servers by remember { mutableStateOf(prefs.getServers().toList()) }
    var globalFavorites by remember { mutableStateOf(prefs.getGlobalFavorites().toList()) }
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
    val colors = ThemeHelper.getColors(appTheme, cornerStyle)

    val headerTitle = when (subPage) {
        "servers" -> AppLang.t("saved_servers_sec")
        "player" -> AppLang.t("format_sec")
        "appearance" -> AppLang.t("theme_sec")
        "sync" -> AppLang.t("sync_sec")
        "favorites" -> AppLang.t("manage_fav_sec")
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
                shape = colors.panelShape,
                color = colors.panelBg,
                border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.85f)),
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
                                .clip(colors.itemShape)
                                .clickable {
                                    if (subPage != "main") subPage = "main" else onClose()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (subPage != "main") Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                                contentDescription = null,
                                tint = colors.accent,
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
                        if (subPage == "main" && settingsLayoutMode == "modern") {
                            item {
                                Surface(
                                    shape = colors.itemShape,
                                    color = colors.cardBg,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = Color(0xFF69F0AE),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                "${AppLang.t("status")}: $statusText",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            val exp = accountStatus?.expiryFormatted ?: prefs.cachedExpiry.ifEmpty { "--" }
                                            Text(
                                                "${AppLang.t("expiry")}: $exp",
                                                color = Color(0xFFFFAB40),
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.Dns,
                                    title = AppLang.t("saved_servers_sec"),
                                    subtitle = prefs.username,
                                    colors = colors,
                                    modifier = Modifier.focusRequester(firstItemFocus),
                                    onClick = { subPage = "servers" }
                                )
                            }
                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.LiveTv,
                                    title = AppLang.t("format_sec"),
                                    subtitle = "${streamFormat.uppercase()} • ${if (aspectMode == "fill") "FILL" else "FIT"}",
                                    colors = colors,
                                    onClick = { subPage = "player" }
                                )
                            }

                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.Palette,
                                    title = AppLang.t("theme_sec"),
                                    subtitle = "${appLang.uppercase()} • $appTheme • $cornerStyle",
                                    colors = colors,
                                    onClick = { subPage = "appearance" }
                                )
                            }

                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.Tune,
                                    title = AppLang.t("manage_sec"),
                                    subtitle = AppLang.t("manage_tile"),
                                    colors = colors,
                                    onClick = onOpenManage
                                )
                            }

                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.Star,
                                    title = AppLang.t("manage_fav_sec"),
                                    subtitle = "${globalFavorites.size} • ${AppLang.t("manage_fav_sub")}",
                                    colors = colors,
                                    onClick = {
                                        globalFavorites = prefs.getGlobalFavorites().toList()
                                        subPage = "favorites"
                                    }
                                )
                            }

                            item {
                                MainMenuTile(
                                    icon = Icons.Rounded.CleaningServices,
                                    title = AppLang.t("sync_sec"),
                                    subtitle = AppLang.t("clear_cache"),
                                    colors = colors,
                                    onClick = { subPage = "sync" }
                                )
                            }
                        }

                        if (subPage == "servers" || settingsLayoutMode == "list") {
                            item {
                                SubOptionTile(
                                    title = "+ ${AppLang.t("add_server")}",
                                    subtitle = null,
                                    selected = false,
                                    colors = colors,
                                    modifier = Modifier.focusRequester(firstItemFocus),
                                    onClick = { editIndex = null; showServerDialog = true }
                                )
                            }
                            items(servers.size) { idx ->
                                val srv = servers[idx]
                                val isCurrent = srv.url == prefs.serverUrl && srv.user == prefs.username
                                Surface(
                                    shape = colors.itemShape,
                                    color = colors.cardBg,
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
                        if (subPage == "player" || settingsLayoutMode == "list") {
                            item {
                                Text(AppLang.t("format_sec"), color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("Auto (TS / HLS)", "تبديل تلقائي ذكي حسب القناة", streamFormat == "auto", colors, Modifier.focusRequester(firstItemFocus)) {
                                    streamFormat = "auto"; prefs.streamFormat = "auto"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("MPEG-TS (ts)", AppLang.t("format_ts_sub"), streamFormat == "ts", colors) {
                                    streamFormat = "ts"; prefs.streamFormat = "ts"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("HLS (m3u8)", AppLang.t("format_hls_sub"), streamFormat == "m3u8", colors) {
                                    streamFormat = "m3u8"; prefs.streamFormat = "m3u8"; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(AppLang.t("aspect_sec"), color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile(AppLang.t("aspect_fill"), null, aspectMode == "fill", colors) {
                                    aspectMode = "fill"; prefs.aspectMode = "fill"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("aspect_fit"), null, aspectMode == "contain", colors) {
                                    aspectMode = "contain"; prefs.aspectMode = "contain"; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(AppLang.t("ua_sec"), color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("TiviMate Player", null, userAgent.contains("TiviMate"), colors) {
                                    userAgent = "TiviMate/4.7.0 (Linux; Android)"; prefs.userAgent = userAgent; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("VLC Media Player", null, userAgent.contains("VLC"), colors) {
                                    userAgent = "VLC/3.0.18 LibVLC/3.0.18"; prefs.userAgent = userAgent; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("ExoPlayer / Android TV", null, userAgent.contains("ExoPlayer"), colors) {
                                    userAgent = "ExoPlayerLib/2.19.1 (Linux; Android)"; prefs.userAgent = userAgent; onPrefsChanged()
                                }
                            }
                        }
                        if (subPage == "appearance" || settingsLayoutMode == "list") {
                            item {
                                Text(AppLang.t("theme_sec"), color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile(AppLang.t("theme_dark"), null, appTheme == "dark", colors, Modifier.focusRequester(firstItemFocus)) {
                                    appTheme = "dark"; prefs.appTheme = "dark"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("theme_blue"), null, appTheme == "blue", colors) {
                                    appTheme = "blue"; prefs.appTheme = "blue"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("الزمردي الحديث (Emerald Green)", null, appTheme == "green", colors) {
                                    appTheme = "green"; prefs.appTheme = "green"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("الذهبي الفاخر (Royal Gold)", null, appTheme == "gold", colors) {
                                    appTheme = "gold"; prefs.appTheme = "gold"; onPrefsChanged()
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("شكل الزوايا (Corner Style)", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("زوايا منحنية (Rounded)", null, cornerStyle == "rounded", colors) {
                                    cornerStyle = "rounded"; prefs.cornerStyle = "rounded"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("زوايا حادة (Sharp)", null, cornerStyle == "sharp", colors) {
                                    cornerStyle = "sharp"; prefs.cornerStyle = "sharp"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("هندسي مشطوف (Cut Corner)", null, cornerStyle == "cut", colors) {
                                    cornerStyle = "cut"; prefs.cornerStyle = "cut"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(
                                    title = when (AppLang.current) {
                                        "en" -> "beIN Sports Corners"
                                        "fr" -> "Coins style beIN Sports"
                                        else -> "حواف بي إن سبورتس (beIN)"
                                    },
                                    subtitle = null,
                                    selected = cornerStyle == "bein",
                                    colors = colors
                                ) {
                                    cornerStyle = "bein"; prefs.cornerStyle = "bein"; onPrefsChanged()
                                }
                            }
                            item {
                                Text(
                                    text = when (AppLang.current) {
                                        "en" -> "Screen Orientation"
                                        "fr" -> "Orientation de l'écran"
                                        else -> "اتجاه الشاشة"
                                    },
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            item {
                                SubOptionTile(
                                    title = when (AppLang.current) {
                                        "en" -> "Auto (Device Default)"
                                        "fr" -> "Auto (Selon l'appareil)"
                                        else -> "تلقائي حسب الجهاز"
                                    },
                                    subtitle = null,
                                    selected = screenOrientation == "auto",
                                    colors = colors
                                ) {
                                    screenOrientation = "auto"; prefs.screenOrientation = "auto"
                                    hostActivity?.applyOrientation("auto"); onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(
                                    title = when (AppLang.current) {
                                        "en" -> "Landscape (Horizontal)"
                                        "fr" -> "Paysage (Horizontal)"
                                        else -> "أفقي ثابت (تلفاز)"
                                    },
                                    subtitle = null,
                                    selected = screenOrientation == "landscape",
                                    colors = colors
                                ) {
                                    screenOrientation = "landscape"; prefs.screenOrientation = "landscape"
                                    hostActivity?.applyOrientation("landscape"); onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(
                                    title = when (AppLang.current) {
                                        "en" -> "Portrait (Vertical)"
                                        "fr" -> "Portrait (Vertical)"
                                        else -> "عمودي ثابت (هاتف)"
                                    },
                                    subtitle = null,
                                    selected = screenOrientation == "portrait",
                                    colors = colors
                                ) {
                                    screenOrientation = "portrait"; prefs.screenOrientation = "portrait"
                                    hostActivity?.applyOrientation("portrait"); onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("الساعة على الشاشة (Screen Clock)", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("إخفاء الساعة (Off)", null, clockPosition == "off", colors) {
                                    clockPosition = "off"; prefs.clockPosition = "off"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("أعلى اليمين (Top Right)", null, clockPosition == "top_right", colors) {
                                    clockPosition = "top_right"; prefs.clockPosition = "top_right"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("أعلى اليسار (Top Left)", null, clockPosition == "top_left", colors) {
                                    clockPosition = "top_left"; prefs.clockPosition = "top_left"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("أسفل اليمين (Bottom Right)", null, clockPosition == "bottom_right", colors) {
                                    clockPosition = "bottom_right"; prefs.clockPosition = "bottom_right"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("أسفل اليسار (Bottom Left)", null, clockPosition == "bottom_left", colors) {
                                    clockPosition = "bottom_left"; prefs.clockPosition = "bottom_left"; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("حجم خط الساعة (Clock Font Size)", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("صغير (Small)", null, clockSize == 18, colors) {
                                    clockSize = 18; prefs.clockSize = 18; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("متوسط (Medium)", null, clockSize == 24, colors) {
                                    clockSize = 24; prefs.clockSize = 24; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("كبير (Large)", null, clockSize == 32, colors) {
                                    clockSize = 32; prefs.clockSize = 32; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("كبير جداً (Extra Large)", null, clockSize == 40, colors) {
                                    clockSize = 40; prefs.clockSize = 40; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("شفافية الساعة (Clock Opacity)", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("واضحة بالكامل (100%)", null, clockAlpha >= 0.9f, colors) {
                                    clockAlpha = 1.0f; prefs.clockAlpha = 1.0f; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("شفافية خفيفة (70%)", null, clockAlpha in 0.6f..0.89f, colors) {
                                    clockAlpha = 0.7f; prefs.clockAlpha = 0.7f; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("شفافية متوسطة (45%)", null, clockAlpha in 0.35f..0.59f, colors) {
                                    clockAlpha = 0.45f; prefs.clockAlpha = 0.45f; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("شفافية عالية (25%)", null, clockAlpha < 0.35f, colors) {
                                    clockAlpha = 0.25f; prefs.clockAlpha = 0.25f; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(AppLang.t("lang_sec"), color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("العربية (Arabic)", null, appLang == "ar", colors) {
                                    appLang = "ar"; prefs.appLang = "ar"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("English (الإنجليزية)", null, appLang == "en", colors) {
                                    appLang = "en"; prefs.appLang = "en"; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("Français (الفرنسية)", null, appLang == "fr", colors) {
                                    appLang = "fr"; prefs.appLang = "fr"; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(AppLang.t("banner_sec"), color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile(AppLang.t("sec_3"), null, bannerDuration == 3, colors) {
                                    bannerDuration = 3; prefs.bannerDuration = 3; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("sec_5"), null, bannerDuration == 5, colors) {
                                    bannerDuration = 5; prefs.bannerDuration = 5; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("sec_8"), null, bannerDuration == 8, colors) {
                                    bannerDuration = 8; prefs.bannerDuration = 8; onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile(AppLang.t("sec_10"), null, bannerDuration == 10, colors) {
                                    bannerDuration = 10; prefs.bannerDuration = 10; onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("البسملة عند فتح التطبيق", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("تفعيل البسملة (بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ)", null, showBismillah, colors) {
                                    showBismillah = true
                                    bismillahPrefs.edit().putBoolean("show_bismillah", true).apply()
                                    onPrefsChanged()
                                }
                            }
                            item {
                                SubOptionTile("إيقاف البسملة", null, !showBismillah, colors) {
                                    showBismillah = false
                                    bismillahPrefs.edit().putBoolean("show_bismillah", false).apply()
                                    onPrefsChanged()
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("شكل قائمة الإعدادات", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            item {
                                SubOptionTile("الشكل الحالي (أقسام تشبه القنوات)", null, settingsLayoutMode == "modern", colors) {
                                    settingsLayoutMode = "modern"
                                    bismillahPrefs.edit().putString("settings_layout", "modern").apply()
                                }
                            }
                            item {
                                SubOptionTile("شكل قائمة واحدة متكاملة", null, settingsLayoutMode == "list", colors) {
                                    settingsLayoutMode = "list"
                                    bismillahPrefs.edit().putString("settings_layout", "list").apply()
                                }
                            }
                        }
                        if (subPage == "favorites") {
                            if (globalFavorites.isEmpty()) {
                                item {
                                    Text(
                                        text = AppLang.t("no_favs_yet"),
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else {
                                items(globalFavorites.size) { idx ->
                                    val favCh = globalFavorites[idx]
                                    var isFavFocused by remember { mutableStateOf(false) }
                                    Row(
                                        modifier = (if (idx == 0) Modifier.focusRequester(firstItemFocus) else Modifier)
                                            .fillMaxWidth()
                                            .clip(colors.itemShape)
                                            .background(if (isFavFocused) colors.accent else colors.cardBg)
                                            .border(
                                                width = if (isFavFocused) 2.dp else 1.dp,
                                                color = if (isFavFocused) Color.White else Color.White.copy(alpha = 0.12f),
                                                shape = colors.itemShape
                                            )
                                            .onFocusChanged { isFavFocused = it.isFocused }
                                            .focusable()
                                            .clickable {
                                                globalFavorites = prefs.toggleGlobalFavorite(favCh)
                                                onPrefsChanged()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${idx + 1}. ${favCh.name}",
                                                color = if (isFavFocused) colors.onAccent else Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (favCh.serverName.isNotEmpty()) {
                                                Text(
                                                    text = favCh.serverName,
                                                    color = if (isFavFocused) colors.onAccent.copy(alpha = 0.85f) else colors.accent,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = if (isFavFocused) colors.onAccent else Color(0xFFFF5252),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (subPage == "sync") {
                            item {
                                SubOptionTile(
                                    AppLang.t("clear_cache"),
                                    null,
                                    false,
                                    colors,
                                    Modifier.focusRequester(firstItemFocus)
                                ) {
                                    prefs.clearStreamCache()
                                    onRefreshChannels()
                                    onClose()
                                }
                            }
                            item {
                                SubOptionTile(
                                    AppLang.t("logout_all"),
                                    null,
                                    false,
                                    colors.copy(accent = Color(0xFFFF5252), onAccent = Color.White)
                                ) {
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
                containerColor = colors.cardBg,
                title = {
                    Text(
                        if (editIndex != null) AppLang.t("edit_server") else AppLang.t("add_server"),
                        color = Color.White
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sName,
                            onValueChange = { sName = it },
                            label = { Text(AppLang.t("server_name_hint")) },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = sUrl,
                            onValueChange = { sUrl = it },
                            label = { Text(AppLang.t("server_url")) },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = sUser,
                            onValueChange = { sUser = it },
                            label = { Text(AppLang.t("username")) },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = sPass,
                            onValueChange = { sPass = it },
                            label = { Text(AppLang.t("password")) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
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
                        Text(
                            if (editIndex != null) AppLang.t("save") else AppLang.t("save_and_run"),
                            color = colors.onAccent
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showServerDialog = false }) {
                        Text(AppLang.t("cancel"))
                    }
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
    colors: AppColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(colors.itemShape)
            .background(if (isFocused) colors.accent else Color.White.copy(alpha = 0.06f))
            .then(if (isFocused) Modifier.border(1.5.dp, Color.White, colors.itemShape) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) colors.onAccent else colors.accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isFocused) colors.onAccent else Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = if (isFocused) colors.onAccent.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = if (isFocused) colors.onAccent else Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SubOptionTile(
    title: String,
    subtitle: String?,
    selected: Boolean,
    colors: AppColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isFocused -> colors.accent
        selected -> colors.accent.copy(alpha = 0.25f)
        else -> Color.White.copy(alpha = 0.05f)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(colors.itemShape)
            .background(bgColor)
            .then(if (isFocused) Modifier.border(1.5.dp, Color.White, colors.itemShape) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isFocused) colors.onAccent else (if (selected) colors.accent else Color.White.copy(alpha = 0.5f)),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isFocused) colors.onAccent else Color.White,
                fontWeight = if (isFocused || selected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = if (isFocused) colors.onAccent.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
