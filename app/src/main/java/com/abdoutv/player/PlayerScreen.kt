package com.abdoutv.player

import android.app.Activity
import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.SystemClock
import android.view.SurfaceView
import android.view.TextureView
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultAllocator
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt
private fun isInternetAvailable(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
    } else {
        @Suppress("DEPRECATION")
        return cm.activeNetworkInfo?.isConnected == true
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    prefs: PrefsManager,
    onSwitchServer: () -> Unit,
    onLogoutAll: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hostActivity = context as? MainActivity

    val bismillahPrefs = remember { context.getSharedPreferences("abdou_tv_prefs", Context.MODE_PRIVATE) }
    var showBismillahEnabled by remember { mutableStateOf(bismillahPrefs.getBoolean("show_bismillah", true)) }
    var showWelcomeBanner by remember { mutableStateOf(showBismillahEnabled) }
    var decoderMode by remember { mutableStateOf(bismillahPrefs.getString("decoder_mode", "auto") ?: "auto") }
    var useSoftwareVideoDecoder by remember { mutableStateOf(decoderMode == "sw") }
    var perChannelTrigger by remember { mutableIntStateOf(0) }

    fun getChannelKey(ch: ChannelItem?): String {
        if (ch == null) return ""
        val srv = ch.serverUrl.ifEmpty { prefs.serverUrl }
        return "${srv}_${ch.id}"
    }

    fun getEffectiveDecoderMode(channelKey: String): String {
        return if (decoderMode == "per_channel" && channelKey.isNotEmpty()) {
            bismillahPrefs.getString("ch_dec_${channelKey.hashCode()}", "auto") ?: "auto"
        } else if (decoderMode == "per_channel") {
            "auto"
        } else {
            decoderMode
        }
    }

    LaunchedEffect(Unit) {
        if (showWelcomeBanner) {
            delay(2500L)
            showWelcomeBanner = false
        }
    }

    LaunchedEffect(Unit) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        }
        val maxRefresh = display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: 60f
        activity.window.attributes = activity.window.attributes.apply {
            preferredRefreshRate = maxRefresh
        }
    }

    var categories by remember { mutableStateOf<List<CategoryItem>>(emptyList()) }
    var allChannels by remember { mutableStateOf<List<ChannelItem>>(emptyList()) }
    var filteredChannels by remember { mutableStateOf<List<ChannelItem>>(emptyList()) }
    var globalFavorites by remember { mutableStateOf(prefs.getGlobalFavorites().toList()) }
    var movingFavIndex by remember { mutableIntStateOf(-1) }

    var selectedCatId by remember { mutableStateOf("") }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(false) }
    var hasNoSignal by remember { mutableStateOf(false) }
    var isServerExpired by remember { mutableStateOf(false) }
    var isOffline by remember { mutableStateOf(!isInternetAvailable(context)) }
    var showOverlay by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showManage by remember { mutableStateOf(false) }
    var settingsTick by remember { mutableIntStateOf(0) }
    var showBanner by remember { mutableStateOf(false) }
    var bannerTick by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }
    var videoFps by remember { mutableIntStateOf(0) }
    var activeFormat by remember { mutableStateOf(if (prefs.streamFormat == "auto") "ts" else prefs.streamFormat) }
    var retryAttempt by remember { mutableIntStateOf(0) }
    var expiryInfo by remember { mutableStateOf(prefs.cachedExpiry) }
    var expiryMillis by remember { mutableLongStateOf(prefs.cachedExpiryMillis) }

    val playerFocus = remember { FocusRequester() }
    val activeCatFocus = remember { FocusRequester() }
    val activeChanFocus = remember { FocusRequester() }
    val settingsBtnFocus = remember { FocusRequester() }
    val chanListState = rememberLazyListState()
    val catListState = rememberLazyListState()

    val colors = remember(settingsTick) {
        ThemeHelper.getColors(prefs.appTheme, prefs.cornerStyle)
    }
    val latestChannels by rememberUpdatedState(filteredChannels)
    val latestIndex by rememberUpdatedState(currentIndex)
    val latestUseSw by rememberUpdatedState(useSoftwareVideoDecoder)

    val exoPlayer = remember {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: AudioSink,
                eventHandler: android.os.Handler,
                eventListener: AudioRendererEventListener,
                out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>
            ) {
                out.add(FfmpegAudioRenderer(eventHandler, eventListener, audioSink))
                super.buildAudioRenderers(
                    context, extensionRendererMode, mediaCodecSelector,
                    enableDecoderFallback, audioSink, eventHandler, eventListener, out
                )
            }
        }.apply {
            val chNow = latestChannels.getOrNull(latestIndex)
            val activeMode = getEffectiveDecoderMode(getChannelKey(chNow))
            setExtensionRendererMode(
                if (activeMode == "hw_plus" || activeMode == "sw")
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                else
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            )
            setEnableDecoderFallback(true)
            setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                val decoders = MediaCodecSelector.DEFAULT.getDecoderInfos(
                    mimeType, requiresSecureDecoder, requiresTunnelingDecoder
                )
                val chCurrent = latestChannels.getOrNull(latestIndex)
                val modeNow = getEffectiveDecoderMode(getChannelKey(chCurrent))
                val forceSw = (modeNow == "sw") || (modeNow == "auto" && latestUseSw)
                if (forceSw && mimeType.startsWith("video/")) {
                    val swDecoders = decoders.filter {
                        it.name.startsWith("c2.android.", ignoreCase = true) ||
                            it.name.startsWith("OMX.google.", ignoreCase = true)
                    }
                    swDecoders.ifEmpty { decoders }
                } else {
                    decoders
                }
            }
        }

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setTunnelingEnabled(false)
                    .setPreferredAudioLanguages("ar", "fr", "en", "und")
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowAudioMixedMimeTypeAdaptiveness(true)
            )
        }

        val allocator = DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE)
        val loadControl = DefaultLoadControl.Builder()
            .setAllocator(allocator)
            .setBufferDurationsMs(4500, 25000, 1000, 2000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build()

        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        player.volume = 1.0f
        player
    }

    fun checkServerExpired(): Boolean {
        val exp = expiryMillis
        return exp > 0L && System.currentTimeMillis() > exp
    }

    fun isFavChannel(ch: ChannelItem): Boolean {
        val sUrl = ch.serverUrl.ifEmpty { prefs.serverUrl }
        val sUser = ch.username.ifEmpty { prefs.username }
        return globalFavorites.any { it.id == ch.id && it.serverUrl == sUrl && it.username == sUser }
    }

    fun playChannelAt(index: Int, overrideFormat: String? = null) {
        if (index !in filteredChannels.indices) return
        val ch = filteredChannels[index]
        val prefFmt = prefs.streamFormat
        val fmt = overrideFormat ?: (if (prefFmt == "auto") "ts" else prefFmt)
        if (overrideFormat == null) {
            retryAttempt = 0
            hasNoSignal = false
            val effMode = getEffectiveDecoderMode(getChannelKey(ch))
            useSoftwareVideoDecoder = (effMode == "sw")
        }
        activeFormat = fmt
        currentIndex = index
        isBuffering = true
        videoHeight = 0
        videoFps = 0
        bannerTick++
        prefs.lastStreamId = ch.id

        if (!isInternetAvailable(context)) {
            isOffline = true
            isBuffering = false
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            return
        }
        isOffline = false

        val targetUrl = ch.serverUrl.ifEmpty { prefs.serverUrl }
        val targetUser = ch.username.ifEmpty { prefs.username }
        val targetPass = ch.password.ifEmpty { prefs.password }
        val url = XtreamApi.buildStreamUrl(targetUrl, targetUser, targetPass, ch.id, fmt)

        scope.launch {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            delay(650L)

            val headers = mapOf(
                "User-Agent" to prefs.userAgent,
                "Connection" to "keep-alive"
            )
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(prefs.userAgent)
                .setDefaultRequestProperties(headers)
                .setConnectTimeoutMs(10000)
                .setReadTimeoutMs(15000)
                .setAllowCrossProtocolRedirects(true)

            val mediaSource = DefaultMediaSourceFactory(httpFactory).createMediaSource(MediaItem.fromUri(url))
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2000L)
            val online = isInternetAvailable(context)
            if (isOffline && online) {
                isOffline = false
                if (filteredChannels.isNotEmpty()) {
                    playChannelAt(currentIndex)
                }
            } else if (!online) {
                isOffline = true
                isBuffering = false
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
            }
        }
    }

    LaunchedEffect(exoPlayer, currentIndex, activeFormat) {
        var lastFrames = -1
        var lastTime = 0L
        var lastRenderedFrames = 0
        var frozenVideoSeconds = 0

        while (isActive) {
            delay(1000L)
            val headerFps = exoPlayer.videoFormat?.frameRate ?: -1f
            if (headerFps > 0f) videoFps = headerFps.roundToInt()
            val counters = exoPlayer.videoDecoderCounters
            val rendered = counters?.renderedOutputBufferCount ?: 0
            val currentVideoHeight = exoPlayer.videoSize.height

            if (counters != null) {
                val nowTime = SystemClock.elapsedRealtime()
                if (lastFrames >= 0 && nowTime > lastTime && rendered > lastFrames) {
                    if (headerFps <= 0f) {
                        val calc = ((rendered - lastFrames) * 1000f / (nowTime - lastTime)).roundToInt()
                        if (calc in 10..120) {
                            videoFps = when {
                                calc in 23..26 -> 25
                                calc in 28..32 -> 30
                                calc in 47..53 -> 50
                                calc in 57..63 -> 60
                                else -> calc
                            }
                        }
                    }
                }
                lastFrames = rendered
                lastTime = nowTime
            }

            if (exoPlayer.isPlaying && currentVideoHeight in 1..1080) {
                if (rendered == lastRenderedFrames && rendered > 0) {
                    frozenVideoSeconds++
                    val effMode = getEffectiveDecoderMode(getChannelKey(filteredChannels.getOrNull(currentIndex)))
                    if (frozenVideoSeconds >= 3 && effMode == "auto" && !useSoftwareVideoDecoder) {
                        useSoftwareVideoDecoder = true
                        frozenVideoSeconds = 0
                        val currentPos = exoPlayer.currentPosition
                        exoPlayer.prepare()
                        if (currentPos > 0) exoPlayer.seekTo(currentPos)
                        exoPlayer.playWhenReady = true
                    }
                } else {
                    frozenVideoSeconds = 0
                }
            } else {
                frozenVideoSeconds = 0
            }
            lastRenderedFrames = rendered
        }
    }
    DisposableEffect(exoPlayer) {
        hostActivity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val enhancer = try {
            LoudnessEnhancer(exoPlayer.audioSessionId).apply {
                setTargetGain(600)
                enabled = true
            }
        } catch (_: Exception) { null }

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = (state == Player.STATE_BUFFERING)
                if (state == Player.STATE_READY) {
                    retryAttempt = 0
                    hasNoSignal = false
                    isOffline = false
                } else if (state == Player.STATE_ENDED) {
                    isBuffering = false
                    hasNoSignal = true
                }
            }
            override fun onVideoSizeChanged(size: VideoSize) {
                videoHeight = size.height
                hasNoSignal = false
            }
            override fun onPlayerError(error: PlaybackException) {
                scope.launch {
                    if (!isInternetAvailable(context)) {
                        isOffline = true
                        isBuffering = false
                        return@launch
                    }
                    val playingCh = filteredChannels.getOrNull(currentIndex)
                    val isExternalServer = playingCh != null && playingCh.serverUrl.isNotEmpty() &&
                        (playingCh.serverUrl != prefs.serverUrl || playingCh.username != prefs.username)
                    if (!isExternalServer && checkServerExpired()) {
                        isServerExpired = true
                        isBuffering = false
                        hasNoSignal = true
                        return@launch
                    }
                    isBuffering = false
                    hasNoSignal = true
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            hostActivity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            try { enhancer?.release() } catch (_: Exception) {}
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(bannerTick) {
        if (bannerTick > 0) {
            showBanner = true
            delay(prefs.bannerDuration * 1000L)
            showBanner = false
        }
    }

    suspend fun loadAll(forceRefresh: Boolean = false) {
        isLoading = true
        try {
            val hiddenCats = prefs.getHiddenCategories()
            val hiddenChans = prefs.getHiddenChannels()
            val rawCats = XtreamApi.getCategories(prefs, forceRefresh, context)
            val rawChans = XtreamApi.getChannels(prefs, forceRefresh, context)

            val visCats = rawCats.filterNot { hiddenCats.contains(it.id) }
            val visChans = rawChans.filterNot { hiddenChans.contains(it.id) || hiddenCats.contains(it.categoryId) }
            val favList = prefs.getGlobalFavorites().toList()

            val lastId = prefs.lastStreamId
            val lastCh = visChans.find { it.id == lastId }
            val targetCat = lastCh?.categoryId ?: (visCats.firstOrNull()?.id ?: "FAV")
            val filtered = if (targetCat == "FAV") {
                favList
            } else {
                visChans.filter { it.categoryId == targetCat }
            }

            categories = visCats
            allChannels = visChans
            globalFavorites = favList
            selectedCatId = targetCat
            filteredChannels = filtered
            isLoading = false

            if (filtered.isNotEmpty()) {
                val idx = filtered.indexOfFirst { it.id == lastId }.let { if (it != -1) it else 0 }
                playChannelAt(idx)
            } else {
                hasNoSignal = true
            }
        } catch (_: Exception) {
            isLoading = false
            if (!isInternetAvailable(context)) {
                isOffline = true
            } else {
                hasNoSignal = true
            }
        }
    }

    LaunchedEffect(Unit) {
        isOffline = !isInternetAvailable(context)
        isServerExpired = checkServerExpired()
        loadAll(false)
        if (!isOffline) {
            val status = XtreamApi.getAccountStatus(prefs.serverUrl, prefs.username, prefs.password)
            if (status != null) {
                prefs.cachedExpiry = status.expiryFormatted
                prefs.cachedExpiryMillis = status.expiryMillis
                expiryInfo = status.expiryFormatted
                expiryMillis = status.expiryMillis
                val expiredByStatus = !status.status.equals(AppLang.t("active"), true) &&
                    !status.status.equals("Active", true)
                isServerExpired = expiredByStatus || checkServerExpired()
            }
        }
    }

    fun selectCategory(catId: String) {
        movingFavIndex = -1
        selectedCatId = catId
        filteredChannels = if (catId == "FAV") {
            globalFavorites
        } else {
            allChannels.filter { it.categoryId == catId }
        }
        currentIndex = 0
        scope.launch { chanListState.scrollToItem(0) }
    }

    fun focusChannelsNow() {
        scope.launch {
            if (filteredChannels.isNotEmpty()) {
                chanListState.scrollToItem(currentIndex)
            }
            delay(120L)
            runCatching { activeChanFocus.requestFocus() }
        }
    }

    fun focusCategoriesNow() {
        scope.launch {
            val catIdx = if (selectedCatId == "FAV") 0 else (categories.indexOfFirst { it.id == selectedCatId } + 1).coerceAtLeast(0)
            catListState.scrollToItem(catIdx)
            delay(120L)
            runCatching { activeCatFocus.requestFocus() }
        }
    }

    fun openMenu(withCats: Boolean) {
        movingFavIndex = -1
        showSettings = false
        showOverlay = true
        showCategories = withCats
        if (withCats) focusCategoriesNow() else focusChannelsNow()
    }

    fun closeMenu() {
        movingFavIndex = -1
        showOverlay = false
        showCategories = false
        bannerTick++
        scope.launch {
            delay(100L)
            runCatching { playerFocus.requestFocus() }
        }
    }

    fun openSideSettings() {
        movingFavIndex = -1
        showOverlay = false
        showCategories = false
        showSettings = true
    }

    fun closeSideSettings() {
        showSettings = false
        settingsTick++
        expiryInfo = prefs.cachedExpiry
        expiryMillis = prefs.cachedExpiryMillis
        isServerExpired = checkServerExpired()
        scope.launch {
            delay(100L)
            runCatching { playerFocus.requestFocus() }
        }
    }

    BackHandler(enabled = showOverlay) {
        if (movingFavIndex != -1) {
            movingFavIndex = -1
        } else if (showCategories) {
            showCategories = false
            focusChannelsNow()
        } else {
            closeMenu()
        }
    }

    val qualityLabel = when {
        videoHeight >= 2160 -> "2160p 4K"
        videoHeight >= 1080 -> "1080p FHD"
        videoHeight >= 720 -> "720p HD"
        videoHeight > 0 -> "${videoHeight}p SD"
        else -> "LIVE"
    }
    val fpsLabel = if (videoFps > 0) "$videoFps FPS" else ""
    val formatBadge = if (prefs.streamFormat == "auto") "AUTO(${activeFormat.uppercase()})" else activeFormat.uppercase()

    val currentCh = filteredChannels.getOrNull(currentIndex)
    val currentChKey = getChannelKey(currentCh)
    val effectiveModeNow = remember(decoderMode, useSoftwareVideoDecoder, currentChKey, perChannelTrigger) {
        getEffectiveDecoderMode(currentChKey)
    }
    val useTexture = (effectiveModeNow == "hw_plus") || (effectiveModeNow == "sw") || (effectiveModeNow == "auto" && useSoftwareVideoDecoder)
    val activeBadgeText = when {
        effectiveModeNow == "sw" || (effectiveModeNow == "auto" && useSoftwareVideoDecoder) -> "SW"
        effectiveModeNow == "hw_plus" -> "HW+"
        else -> "HW"
    }

    val currentCatName = if (selectedCatId == "FAV") {
        val srvLabel = currentCh?.serverName.orEmpty()
        if (srvLabel.isNotEmpty()) "${AppLang.t("favorites")} • $srvLabel" else AppLang.t("favorites")
    } else {
        categories.find { it.id == currentCh?.categoryId }?.name ?: AppLang.t("live_broadcast")
    }
    val bannerStartMargin = if (!showOverlay) 16.dp else if (showCategories) 454.dp else 274.dp

    val openCategoriesKey = if (AppLang.isRtl) Key.DirectionRight else Key.DirectionLeft
    val backToChannelsKey = if (AppLang.isRtl) Key.DirectionLeft else Key.DirectionRight
    val isPortrait = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? android.app.UiModeManager
    val isTvDevice = uiModeManager?.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION ||
        context.packageManager.hasSystemFeature("android.software.leanback")
    CompositionLocalProvider(LocalLayoutDirection provides AppLang.layoutDirection) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Menu && !showManage) {
                        if (showSettings) closeSideSettings() else openSideSettings()
                        true
                    } else false
                }
                .pointerInput(showOverlay, showSettings, showManage, isPortrait) {
                    detectTapGestures {
                        if (isPortrait || showManage) return@detectTapGestures
                        if (showSettings) {
                            closeSideSettings()
                        } else if (showOverlay) {
                            closeMenu()
                        } else {
                            openMenu(false)
                        }
                    }
                }
                .pointerInput(filteredChannels.size, showOverlay, showSettings, showManage, isPortrait) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (isPortrait || filteredChannels.isEmpty() || showOverlay || showSettings || showManage) return@detectVerticalDragGestures
                        if (dragAmount < -35) playChannelAt((currentIndex + 1) % filteredChannels.size)
                        else if (dragAmount > 35) playChannelAt((currentIndex - 1 + filteredChannels.size) % filteredChannels.size)
                    }
                }
        ) {
            val currentAspect = remember(settingsTick) { prefs.aspectMode }
            val videoPlayerBox: @Composable BoxScope.() -> Unit = {
                key(useTexture) {
                    AndroidView(
                        factory = { ctx ->
                            if (useTexture) {
                                TextureView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    exoPlayer.setVideoTextureView(this)
                                }
                            } else {
                                SurfaceView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    exoPlayer.setVideoSurfaceView(this)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (isLoading || isBuffering) {
                    CircularProgressIndicator(color = colors.accent, modifier = Modifier.align(Alignment.Center))
                }
                val currentLang = remember(settingsTick) { prefs.appLang }
                val expiredNow = isServerExpired || checkServerExpired()
                if ((isOffline || hasNoSignal || expiredNow) && !isLoading && !isBuffering) {
                    val msgText = remember(currentLang, isOffline, expiredNow) {
                        AppLang.current = currentLang
                        when {
                            isOffline -> AppLang.t("no_internet")
                            expiredNow -> AppLang.t("server_expired")
                            else -> AppLang.t("no_signal")
                        }
                    }
                    Text(
                        text = msgText,
                        color = Color.White,
                        fontSize = if (isPortrait) 17.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.9f),
                                offset = Offset(2f, 2f),
                                blurRadius = 8f
                            )
                        ),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp)
                    )
                }
            }
            if (isPortrait && !showSettings && !showManage) {
                PortraitPhoneLayout(
                    videoContent = videoPlayerBox,
                    currentChannel = currentCh,
                    currentIndex = currentIndex,
                    qualityLabel = qualityLabel,
                    fpsLabel = fpsLabel,
                    streamFormat = formatBadge,
                    aspectMode = currentAspect,
                    categories = categories,
                    allChannels = allChannels,
                    filteredChannels = filteredChannels,
                    globalFavorites = globalFavorites,
                    selectedCatId = selectedCatId,
                    colors = colors,
                    catListState = catListState,
                    chanListState = chanListState,
                    isFavChannel = { isFavChannel(it) },
                    onSelectCategory = { selectCategory(it) },
                    onPlayChannel = { playChannelAt(it) },
                    onToggleFav = { globalFavorites = prefs.toggleGlobalFavorite(it) },
                    onToggleAspect = {
                        prefs.aspectMode = if (prefs.aspectMode == "fill") "fit" else "fill"
                        settingsTick++
                    },
                    onSwitchToLandscape = {
                        hostActivity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    },
                    onRefresh = { scope.launch { loadAll(true) } },
                    onOpenSettings = { openSideSettings() }
                )
            } else {
                videoPlayerBox()
                val clockPos = remember(settingsTick) { prefs.clockPosition }
                val clockOp = remember(settingsTick) { prefs.clockAlpha }
                val clockFontSp = remember(settingsTick) { prefs.clockSize }
                if (clockPos != "off" && !showManage) {
                    var clockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(Unit) {
                        while (true) {
                            delay(1000L)
                            clockMillis = System.currentTimeMillis()
                        }
                    }
                    val cal = remember(clockMillis) { Calendar.getInstance().apply { timeInMillis = clockMillis } }
                    val h24 = cal.get(Calendar.HOUR_OF_DAY)
                    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
                    val clockStr = String.format("%02d:%02d", h12, cal.get(Calendar.MINUTE))

                    val clockAlign = when (clockPos) {
                        "top_left" -> BiasAlignment(-1f, -1f)
                        "bottom_right" -> BiasAlignment(1f, 1f)
                        "bottom_left" -> BiasAlignment(-1f, 1f)
                        else -> BiasAlignment(1f, -1f)
                    }
                    val bottomPad = if ((clockPos == "bottom_left" || clockPos == "bottom_right") && (showBanner || showOverlay)) 96.dp else 16.dp

                    Text(
                        text = clockStr,
                        color = Color.White.copy(alpha = clockOp),
                        fontSize = clockFontSp.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = (clockOp * 0.85f).coerceIn(0f, 1f)),
                                offset = Offset(2f, 2f),
                                blurRadius = 6f
                            )
                        ),
                        modifier = Modifier
                            .align(clockAlign)
                            .padding(
                                top = 16.dp,
                                bottom = bottomPad,
                                start = 22.dp,
                                end = 22.dp
                            )
                    )
                }

                if (!showOverlay && !showSettings && !showManage) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .focusRequester(playerFocus)
                            .focusable()
                            .onKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter -> {
                                        openMenu(false); true
                                    }
                                    openCategoriesKey -> {
                                        openMenu(true); true
                                    }
                                    Key.DirectionUp -> {
                                        if (filteredChannels.isNotEmpty()) playChannelAt((currentIndex + 1) % filteredChannels.size)
                                        true
                                    }
                                    Key.DirectionDown -> {
                                        if (filteredChannels.isNotEmpty()) playChannelAt((currentIndex - 1 + filteredChannels.size) % filteredChannels.size)
                                        true
                                    }
                                    else -> false
                                }
                            }
                    )
                    LaunchedEffect(Unit) {
                        delay(80L)
                        runCatching { playerFocus.requestFocus() }
                    }
                }
                if (!showSettings && !showManage) {
                    ReceiverInfoBanner(
                        channelNumber = currentIndex + 1,
                        channelName = currentCh?.name ?: AppLang.t("no_channels"),
                        categoryName = currentCatName,
                        qualityLabel = qualityLabel,
                        fpsLabel = fpsLabel,
                        decoderBadge = activeBadgeText,
                        streamFormat = formatBadge,
                        channelLogo = currentCh?.logo ?: "",
                        aspectMode = prefs.aspectMode,
                        appTheme = prefs.appTheme,
                        cornerStyle = prefs.cornerStyle,
                        expiryInfo = expiryInfo,
                        expiryMillis = expiryMillis,
                        startMargin = bannerStartMargin,
                        isVisible = showBanner || showOverlay
                    )

                    if (!isTvDevice && (showBanner || showOverlay)) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(16.dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                                .clickable {
                                    scope.launch {
                                        hostActivity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        delay(1200L)
                                        hostActivity?.applyOrientation(prefs.screenOrientation)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
                if (showOverlay && !showSettings && !showManage) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp)
                            .align(Alignment.CenterStart),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showCategories) {
                            Surface(
                                modifier = Modifier
                                    .width(178.dp)
                                    .fillMaxHeight()
                                    .onPreviewKeyEvent { event ->
                                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        if (event.key == backToChannelsKey) {
                                            focusChannelsNow()
                                            true
                                        } else false
                                    },
                                shape = colors.panelShape,
                                color = colors.panelBg,
                                border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.85f))
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.FolderSpecial, contentDescription = null, tint = colors.accent, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(AppLang.t("groups"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                    LazyColumn(state = catListState, contentPadding = PaddingValues(vertical = 4.dp)) {
                                        item(key = "FAV") {
                                            val isSel = selectedCatId == "FAV"
                                            TvListItem(
                                                title = "${AppLang.t("favorites")} (${globalFavorites.size})",
                                                selected = isSel,
                                                colors = colors,
                                                modifier = if (isSel) Modifier.focusRequester(activeCatFocus) else Modifier,
                                                onClick = {
                                                    selectCategory("FAV")
                                                    focusChannelsNow()
                                                }
                                            )
                                        }
                                        itemsIndexed(categories, key = { _, c -> c.id }) { _, cat ->
                                            val isSel = selectedCatId == cat.id
                                            TvListItem(
                                                title = cat.name,
                                                selected = isSel,
                                                colors = colors,
                                                modifier = if (isSel) Modifier.focusRequester(activeCatFocus) else Modifier,
                                                onClick = {
                                                    selectCategory(cat.id)
                                                    focusChannelsNow()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .width(256.dp)
                                .fillMaxHeight()
                                .onPreviewKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    if (event.key == openCategoriesKey) {
                                        if (!showCategories) showCategories = true
                                        focusCategoriesNow()
                                        true
                                    } else false
                                },
                            shape = colors.panelShape,
                            color = colors.panelBg,
                            border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.85f))
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .onPreviewKeyEvent { event ->
                                            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                                focusChannelsNow()
                                                true
                                            } else false
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TopHeaderIconBtn(
                                        icon = if (showCategories) Icons.AutoMirrored.Rounded.KeyboardArrowLeft else Icons.Rounded.FolderOpen,
                                        tint = colors.accent,
                                        colors = colors,
                                        onClick = {
                                            if (showCategories) {
                                                showCategories = false
                                                focusChannelsNow()
                                            } else {
                                                openMenu(true)
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = currentCatName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TopHeaderIconBtn(
                                        icon = Icons.Rounded.Refresh,
                                        tint = colors.accent,
                                        colors = colors,
                                        onClick = { scope.launch { loadAll(true) } }
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    TopHeaderIconBtn(
                                        icon = Icons.Rounded.Settings,
                                        tint = Color.White,
                                        colors = colors,
                                        modifier = Modifier.focusRequester(settingsBtnFocus),
                                        onClick = { openSideSettings() }
                                    )
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                LazyColumn(state = chanListState, contentPadding = PaddingValues(vertical = 4.dp)) {
                                    itemsIndexed(filteredChannels, key = { idx, ch -> "${ch.id}_${ch.serverUrl}_$idx" }) { idx, ch ->
                                        val isPlay = idx == currentIndex
                                        val isFav = isFavChannel(ch)
                                        val isMoving = (selectedCatId == "FAV" && movingFavIndex == idx)

                                        TvListItem(
                                            title = "${idx + 1}. ${ch.name}",
                                            selected = isPlay,
                                            isMoving = isMoving,
                                            colors = colors,
                                            modifier = (if (isPlay || isMoving) Modifier.focusRequester(activeChanFocus) else Modifier)
                                                .onPreviewKeyEvent { event ->
                                                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                                    if (isMoving) {
                                                        when (event.key) {
                                                            Key.DirectionUp -> {
                                                                if (idx > 0) {
                                                                    val updated = prefs.moveGlobalFavorite(idx, idx - 1)
                                                                    globalFavorites = updated
                                                                    filteredChannels = updated
                                                                    movingFavIndex = idx - 1
                                                                    if (currentIndex == idx) currentIndex = idx - 1
                                                                    else if (currentIndex == idx - 1) currentIndex = idx
                                                                    scope.launch {
                                                                        chanListState.scrollToItem((idx - 1).coerceAtLeast(0))
                                                                        delay(50L)
                                                                        runCatching { activeChanFocus.requestFocus() }
                                                                    }
                                                                }
                                                                true
                                                            }
                                                            Key.DirectionDown -> {
                                                                if (idx < filteredChannels.lastIndex) {
                                                                    val updated = prefs.moveGlobalFavorite(idx, idx + 1)
                                                                    globalFavorites = updated
                                                                    filteredChannels = updated
                                                                    movingFavIndex = idx + 1
                                                                    if (currentIndex == idx) currentIndex = idx + 1
                                                                    else if (currentIndex == idx + 1) currentIndex = idx
                                                                    scope.launch {
                                                                        chanListState.scrollToItem(idx + 1)
                                                                        delay(50L)
                                                                        runCatching { activeChanFocus.requestFocus() }
                                                                    }
                                                                }
                                                                true
                                                            }
                                                            Key.DirectionCenter, Key.Enter, Key.Back -> {
                                                                movingFavIndex = -1
                                                                true
                                                            }
                                                            else -> true
                                                        }
                                                    } else if (idx == 0 && event.key == Key.DirectionUp) {
                                                        runCatching { settingsBtnFocus.requestFocus() }
                                                        true
                                                    } else false
                                                },
                                            trailing = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (isMoving) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.SwapVert,
                                                            contentDescription = null,
                                                            tint = Color(0xFFFFD600),
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                    }
                                                    if (selectedCatId == "FAV") {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Star,
                                                            contentDescription = null,
                                                            tint = Color(0xFFFFC107),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                            contentDescription = null,
                                                            tint = if (isFav) Color(0xFFFFC107) else Color.White.copy(alpha = 0.38f),
                                                            modifier = Modifier
                                                                .size(18.dp)
                                                                .clickable {
                                                                    globalFavorites = prefs.toggleGlobalFavorite(ch)
                                                                }
                                                        )
                                                    }
                                                }
                                            },
                                            onLongClick = {
                                                if (selectedCatId == "FAV") {
                                                    movingFavIndex = if (movingFavIndex == idx) -1 else idx
                                                }
                                            },
                                            onClick = {
                                                if (movingFavIndex != -1) {
                                                    movingFavIndex = -1
                                                } else if (isPlay) {
                                                    closeMenu()
                                                } else {
                                                    playChannelAt(idx)
                                                    focusChannelsNow()
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (showSettings && !showManage) {
                SideSettingsOverlay(
                    prefs = prefs,
                    onClose = { closeSideSettings() },
                    onPrefsChanged = {
                        settingsTick++
                        expiryInfo = prefs.cachedExpiry
                        expiryMillis = prefs.cachedExpiryMillis
                        isServerExpired = checkServerExpired()
                        globalFavorites = prefs.getGlobalFavorites().toList()
                        if (selectedCatId == "FAV") {
                            filteredChannels = globalFavorites
                            if (currentIndex >= globalFavorites.size) {
                                currentIndex = (globalFavorites.size - 1).coerceAtLeast(0)
                            }
                        }
                    },
                    onSwitchServer = {
                        showSettings = false
                        onSwitchServer()
                    },
                    onLogoutAll = {
                        showSettings = false
                        onLogoutAll()
                    },
                    onOpenManage = { showManage = true },
                    onRefreshChannels = {
                        scope.launch { loadAll(true) }
                    }
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 364.dp, bottom = 14.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xE60B162C),
                        border = BorderStroke(1.5.dp, Color(0xFF40C4FF).copy(alpha = 0.85f)),
                        shadowElevation = 12.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val modes = listOf(
                                    "auto" to "تلقائي",
                                    "hw" to "HW",
                                    "hw_plus" to "HW+",
                                    "sw" to "SW",
                                    "per_channel" to "لكل قناة"
                                )
                                modes.forEach { (keyMode, label) ->
                                    val isSel = decoderMode == keyMode
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) Color(0xFF40C4FF) else Color.White.copy(alpha = 0.08f))
                                            .clickable {
                                                decoderMode = keyMode
                                                bismillahPrefs.edit().putString("decoder_mode", keyMode).apply()
                                                useSoftwareVideoDecoder = (getEffectiveDecoderMode(currentChKey) == "sw")
                                                val pos = exoPlayer.currentPosition
                                                exoPlayer.prepare()
                                                if (pos > 0) exoPlayer.seekTo(pos)
                                                exoPlayer.playWhenReady = true
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSel) Color.Black else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (decoderMode == "per_channel" && currentChKey.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("لهذه القناة:", color = Color(0xFFFFD54F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    val chCur = getEffectiveDecoderMode(currentChKey)
                                    listOf("auto" to "تلقائي", "hw" to "HW", "hw_plus" to "HW+", "sw" to "SW").forEach { (mKey, mLabel) ->
                                        val isChSel = chCur == mKey
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isChSel) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.08f))
                                                .clickable {
                                                    bismillahPrefs.edit().putString("ch_dec_${currentChKey.hashCode()}", mKey).apply()
                                                    perChannelTrigger++
                                                    useSoftwareVideoDecoder = (mKey == "sw")
                                                    val pos = exoPlayer.currentPosition
                                                    exoPlayer.prepare()
                                                    if (pos > 0) exoPlayer.seekTo(pos)
                                                    exoPlayer.playWhenReady = true
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(mLabel, color = if (isChSel) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (showManage) {
                ManageScreen(
                    prefs = prefs,
                    onClose = {
                        showManage = false
                        scope.launch { loadAll(false) }
                    }
                )
            }

            AnimatedVisibility(
                visible = showWelcomeBanner,
                enter = fadeIn(tween(600)) + scaleIn(initialScale = 0.9f),
                exit = fadeOut(tween(600)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            color = Color(0xCC091428),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .border(
                            width = 1.5.dp,
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFF40C4FF), Color(0xFFFFD54F), Color(0xFFFF5252))
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 32.dp, vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun TopHeaderIconBtn(
    icon: ImageVector,
    tint: Color,
    colors: AppColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (isFocused) colors.accent else Color.Transparent)
            .then(if (isFocused) Modifier.border(1.5.dp, Color.White, CircleShape) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) colors.onAccent else tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvListItem(
    title: String,
    selected: Boolean,
    colors: AppColors,
    modifier: Modifier = Modifier,
    isMoving: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isMoving -> Color(0xFFFFD600).copy(alpha = 0.28f)
        isFocused -> colors.accent
        selected -> colors.accent.copy(alpha = 0.3f)
        else -> Color.Transparent
    }
    val borderColor = if (isMoving) Color(0xFFFFD600) else Color.White

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .padding(horizontal = 6.dp, vertical = 1.5.dp)
            .clip(colors.itemShape)
            .background(bgColor)
            .then(if (isFocused || isMoving) Modifier.border(1.5.dp, borderColor, colors.itemShape) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = if (isFocused && !isMoving) colors.onAccent else Color.White,
            fontWeight = if (isFocused || selected || isMoving) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}

