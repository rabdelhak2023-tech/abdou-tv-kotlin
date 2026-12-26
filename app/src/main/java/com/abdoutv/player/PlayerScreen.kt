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

    val currentChannel by remember {
        derivedStateOf { filteredChannels.getOrNull(currentIndex) }
    }

    val latestChannels by rememberUpdatedState(filteredChannels)
    val latestIndex by rememberUpdatedState(currentIndex)
    val latestDecoderMode by rememberUpdatedState(decoderMode)
    val latestUseSw by rememberUpdatedState(useSoftwareVideoDecoder)
    val latestPerChannelTrigger by rememberUpdatedState(perChannelTrigger)

    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setPreferredAudioLanguage("ar")
                    .setSelectUndeterminedTextLanguage(true)
            )
        }
    }

    val exoPlayer = remember {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(prefs.userAgent)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setAllowCrossProtocolRedirects(true)

        val allocator = DefaultAllocator(true, 64 * 1024)
        val loadControl = DefaultLoadControl.Builder()
            .setAllocator(allocator)
            .setBufferDurationsMs(4500, 25000, 1000, 2000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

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
                super.buildAudioRenderers(
                    context,
                    extensionRendererMode,
                    mediaCodecSelector,
                    enableDecoderFallback,
                    audioSink,
                    eventHandler,
                    eventListener,
                    out
                )
                out.add(0, FfmpegAudioRenderer())
            }
        }.apply {
            val chNow = latestChannels.getOrNull(latestIndex)
            val keyNow = getChannelKey(chNow)
            val activeMode = getEffectiveDecoderMode(keyNow)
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
                val keyCurrent = getChannelKey(chCurrent)
                val modeNow = getEffectiveDecoderMode(keyCurrent)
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

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setRenderersFactory(renderersFactory)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .build()
            .apply {
                playWhenReady = true
            }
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
                    val effMode = getEffectiveDecoderMode(getChannelKey(currentChannel))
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
    fun rebuildListAndPlay(targetCategoryId: String, targetStreamId: String? = null) {
        val hiddenCats = prefs.getHiddenCategories()
        val hiddenChans = prefs.getHiddenChannels()
        val customNames = prefs.getCustomChannelNames()
        val customOrder = prefs.getCustomChannelOrder()

        val favItems = globalFavorites.map { fav ->
            val matched = allChannels.firstOrNull {
                it.id == fav.id && it.serverUrl == fav.serverUrl && it.username == fav.username
            }
            val base = matched ?: fav
            val customName = customNames[base.id]
            if (!customName.isNullOrBlank()) base.copy(name = customName) else base
        }

        val visibleChannels = allChannels
            .filter { ch ->
                val sUrl = ch.serverUrl.ifEmpty { prefs.serverUrl }
                val sUser = ch.username.ifEmpty { prefs.username }
                val key = "${sUrl}_${sUser}_${ch.id}"
                ch.categoryId !in hiddenCats && key !in hiddenChans && ch.id !in hiddenChans
            }
            .map { ch ->
                val customName = customNames[ch.id]
                if (!customName.isNullOrBlank()) ch.copy(name = customName) else ch
            }

        val baseList = when (targetCategoryId) {
            "__FAV__" -> favItems
            "__ALL__" -> visibleChannels
            else -> {
                val catChans = visibleChannels.filter { it.categoryId == targetCategoryId }
                val orderList = customOrder[targetCategoryId]
                if (!orderList.isNullOrEmpty()) {
                    val mapById = catChans.associateBy { it.id }
                    val ordered = orderList.mapNotNull { mapById[it] }
                    val remaining = catChans.filter { it.id !in orderList }
                    ordered + remaining
                } else {
                    catChans
                }
            }
        }

        selectedCatId = targetCategoryId
        filteredChannels = baseList

        if (baseList.isEmpty()) {
            currentIndex = 0
            isBuffering = false
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            return
        }

        val desiredId = targetStreamId ?: prefs.lastStreamId
        val foundIdx = baseList.indexOfFirst { it.id == desiredId }
        val startIdx = if (foundIdx >= 0) foundIdx else 0
        playChannelAt(startIdx)
    }

    fun applyChannelStep(delta: Int) {
        if (filteredChannels.isEmpty()) return
        if (selectedCatId == "__FAV__" && movingFavIndex in filteredChannels.indices) {
            val nextIdx = (movingFavIndex + delta + filteredChannels.size) % filteredChannels.size
            if (nextIdx != movingFavIndex) {
                val mutable = prefs.getGlobalFavorites()
                val item = mutable.removeAt(movingFavIndex)
                mutable.add(nextIdx, item)
                prefs.saveGlobalFavorites(mutable)
                globalFavorites = mutable.toList()
                movingFavIndex = nextIdx
                filteredChannels = globalFavorites
                currentIndex = nextIdx
            }
            return
        }
        val nextIdx = (currentIndex + delta + filteredChannels.size) % filteredChannels.size
        playChannelAt(nextIdx)
        showBanner = true
    }

    LaunchedEffect(Unit) {
        isLoading = true
        val cachedStatus = XtreamApi.getAccountStatus(prefs.serverUrl, prefs.username, prefs.password)
        if (cachedStatus != null) {
            expiryInfo = cachedStatus.expiryFormatted
            expiryMillis = cachedStatus.expiryMillis
            prefs.cachedExpiry = cachedStatus.expiryFormatted
            prefs.cachedExpiryMillis = cachedStatus.expiryMillis
        }
        isServerExpired = checkServerExpired()

        val loadedCats = XtreamApi.getLiveCategories(prefs.serverUrl, prefs.username, prefs.password)
        val loadedChans = XtreamApi.getLiveChannels(prefs.serverUrl, prefs.username, prefs.password)

        val currentServerName = prefs.getServers()
            .firstOrNull { it.url == prefs.serverUrl && it.user == prefs.username }
            ?.name ?: prefs.username

        val taggedChans = loadedChans.map { ch ->
            ch.copy(
                serverUrl = prefs.serverUrl,
                username = prefs.username,
                password = prefs.password,
                serverName = currentServerName
            )
        }

        categories = loadedCats
        allChannels = taggedChans
        isLoading = false

        val favs = prefs.getGlobalFavorites()
        val startCat = if (favs.isNotEmpty() && prefs.lastStreamId.isEmpty()) "__FAV__" else "__ALL__"
        rebuildListAndPlay(startCat, prefs.lastStreamId.ifEmpty { null })
        showBanner = true
    }

    LaunchedEffect(bannerTick) {
        if (bannerTick > 0) {
            showBanner = true
            delay(prefs.bannerDuration * 1000L)
            showBanner = false
        }
    }

    LaunchedEffect(showOverlay, showCategories) {
        if (showOverlay) {
            delay(60L)
            if (showCategories) {
                runCatching { activeCatFocus.requestFocus() }
            } else {
                if (currentIndex in filteredChannels.indices) {
                    runCatching { chanListState.scrollToItem(currentIndex) }
                }
                runCatching { activeChanFocus.requestFocus() }
            }
        } else if (!showSettings && !showManage) {
            delay(60L)
            runCatching { playerFocus.requestFocus() }
        }
    }

    DisposableEffect(exoPlayer) {
        var loudnessEnhancer: LoudnessEnhancer? = null
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = (state == Player.STATE_BUFFERING)
                if (state == Player.STATE_READY) {
                    retryAttempt = 0
                    hasNoSignal = false
                    try {
                        if (loudnessEnhancer == null && exoPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                            loudnessEnhancer = LoudnessEnhancer(exoPlayer.audioSessionId).apply {
                                setTargetGain(450)
                                enabled = true
                            }
                        }
                    } catch (_: Exception) {
                    }
                } else if (state == Player.STATE_ENDED) {
                    isBuffering = false
                    if (!isOffline && filteredChannels.isNotEmpty()) {
                        scope.launch {
                            delay(1500L)
                            playChannelAt(currentIndex, activeFormat)
                        }
                    }
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    videoHeight = videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                if (!isInternetAvailable(context)) {
                    isOffline = true
                    return
                }
                if (checkServerExpired()) {
                    isServerExpired = true
                    return
                }
                val prefFmt = prefs.streamFormat
                if (prefFmt == "auto" && activeFormat == "ts" && retryAttempt == 0) {
                    retryAttempt = 1
                    playChannelAt(currentIndex, "m3u8")
                    return
                }
                if (retryAttempt < 2) {
                    retryAttempt++
                    scope.launch {
                        delay(1500L)
                        playChannelAt(currentIndex, activeFormat)
                    }
                } else {
                    hasNoSignal = true
                }
            }
        }

        exoPlayer.addListener(listener)
        onDispose {
            try {
                loudnessEnhancer?.release()
            } catch (_: Exception) {
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    BackHandler(enabled = showOverlay || showSettings || showManage || movingFavIndex >= 0) {
        when {
            movingFavIndex >= 0 -> movingFavIndex = -1
            showManage -> showManage = false
            showSettings -> showSettings = false
            showCategories -> showCategories = false
            showOverlay -> showOverlay = false
        }
    }

    val qualityLabel = when {
        videoHeight >= 2160 -> "4K"
        videoHeight >= 1080 -> "FHD"
        videoHeight >= 720 -> "HD"
        videoHeight > 0 -> "SD"
        else -> "LIVE"
    }
    val fpsLabel = if (videoFps > 0) "$videoFps FPS" else ""
    val currentCategoryName = when (selectedCatId) {
        "__FAV__" -> AppLang.t("favorites")
        "__ALL__" -> AppLang.t("all_channels")
        else -> categories.firstOrNull { it.id == selectedCatId }?.name ?: AppLang.t("all_channels")
    }

    val currentChKey = getChannelKey(currentChannel)
    val effectiveModeNow = remember(decoderMode, useSoftwareVideoDecoder, currentChKey, perChannelTrigger) {
        getEffectiveDecoderMode(currentChKey)
    }
    val useTexture = (effectiveModeNow == "hw_plus") || (effectiveModeNow == "sw") || (effectiveModeNow == "auto" && useSoftwareVideoDecoder)
    val activeBadgeText = when {
        effectiveModeNow == "sw" || (effectiveModeNow == "auto" && useSoftwareVideoDecoder) -> "SW"
        effectiveModeNow == "hw_plus" -> "HW+"
        else -> "HW"
    }

    CompositionLocalProvider(LocalLayoutDirection provides AppLang.layoutDirection) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .focusRequester(playerFocus)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (showManage || showSettings) return@onPreviewKeyEvent false

                    when (keyEvent.key) {
                        Key.DirectionCenter, Key.Enter -> {
                            if (!showOverlay) {
                                showOverlay = true
                                showCategories = false
                                showBanner = true
                                true
                            } else false
                        }
                        Key.DirectionUp, Key.ChannelUp -> {
                            if (!showOverlay) {
                                applyChannelStep(1)
                                true
                            } else false
                        }
                        Key.DirectionDown, Key.ChannelDown -> {
                            if (!showOverlay) {
                                applyChannelStep(-1)
                                true
                            } else false
                        }
                        Key.DirectionLeft -> {
                            if (!showOverlay) {
                                showOverlay = true
                                showCategories = !AppLang.isRtl
                                showBanner = true
                                true
                            } else if (!AppLang.isRtl && !showCategories) {
                                showCategories = true
                                true
                            } else if (AppLang.isRtl && showCategories) {
                                showCategories = false
                                true
                            } else false
                        }
                        Key.DirectionRight -> {
                            if (!showOverlay) {
                                showOverlay = true
                                showCategories = AppLang.isRtl
                                showBanner = true
                                true
                            } else if (AppLang.isRtl && !showCategories) {
                                showCategories = true
                                true
                            } else if (!AppLang.isRtl && showCategories) {
                                showCategories = false
                                true
                            } else false
                        }
                        Key.Menu, Key.Info -> {
                            if (showOverlay) {
                                showOverlay = false
                                showCategories = false
                            } else {
                                showBanner = !showBanner
                                if (showBanner) bannerTick++
                            }
                            true
                        }
                        else -> false
                    }
                }
                .pointerInput(showOverlay, showSettings, showManage) {
                    detectTapGestures(
                        onTap = {
                            if (showManage || showSettings) return@detectTapGestures
                            if (showOverlay) {
                                showOverlay = false
                                showCategories = false
                                movingFavIndex = -1
                            } else {
                                showOverlay = true
                                showCategories = false
                                showBanner = true
                            }
                        },
                        onDoubleTap = {
                            if (!showManage && !showSettings) {
                                showBanner = !showBanner
                                if (showBanner) bannerTick++
                            }
                        }
                    )
                }
                .pointerInput(showOverlay, showSettings, showManage) {
                    var totalDragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDragY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            totalDragY += dragAmount
                        },
                        onDragEnd = {
                            if (!showOverlay && !showSettings && !showManage) {
                                if (totalDragY < -70f) {
                                    applyChannelStep(1)
                                } else if (totalDragY > 70f) {
                                    applyChannelStep(-1)
                                }
                            }
                        }
                    )
                }
        ) {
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
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 3.5.dp,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            if ((isOffline || isServerExpired || hasNoSignal) && !isLoading && !isBuffering) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = colors.panelShape,
                        color = colors.panelBg,
                        border = BorderStroke(1.5.dp, Color(0xFFFF5252))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (isOffline) Icons.Rounded.WifiOff else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFFF5252),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when {
                                    isOffline -> AppLang.t("no_internet")
                                    isServerExpired -> AppLang.t("account_expired")
                                    else -> AppLang.t("no_signal")
                                },
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { playChannelAt(currentIndex, activeFormat) },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                            ) {
                                Text(AppLang.t("retry"), color = colors.onAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            val clockPos = remember(settingsTick) { prefs.clockPosition }
            if (clockPos != "off" && !showOverlay && !showSettings && !showManage) {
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
                val clockText = String.format("%02d:%02d", h12, cal.get(Calendar.MINUTE))
                val clockAlpha = remember(settingsTick) { prefs.clockAlpha }
                val clockSize = remember(settingsTick) { prefs.clockSize }
                val clockAlignment = when (clockPos) {
                    "top_left" -> BiasAlignment(-1f, -1f)
                    "bottom_right" -> BiasAlignment(1f, 1f)
                    "bottom_left" -> BiasAlignment(-1f, 1f)
                    else -> BiasAlignment(1f, -1f)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    contentAlignment = clockAlignment
                ) {
                    Text(
                        text = clockText,
                        color = Color.White.copy(alpha = clockAlpha),
                        fontSize = clockSize.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.85f),
                                offset = Offset(2f, 2f),
                                blurRadius = 6f
                            )
                        )
                    )
                }
            }

            val startMarginDp = when {
                showOverlay && showCategories -> 468.dp
                showOverlay -> 288.dp
                else -> 16.dp
            }

            if (!showSettings && !showManage) {
                ReceiverInfoBanner(
                    channelNumber = if (filteredChannels.isNotEmpty()) currentIndex + 1 else 0,
                    channelName = currentChannel?.name ?: AppLang.t("no_channels"),
                    categoryName = currentCategoryName,
                    qualityLabel = qualityLabel,
                    fpsLabel = fpsLabel,
                    decoderBadge = activeBadgeText,
                    streamFormat = activeFormat,
                    channelLogo = currentChannel?.logo ?: "",
                    aspectMode = prefs.aspectMode,
                    appTheme = prefs.appTheme,
                    cornerStyle = prefs.cornerStyle,
                    expiryInfo = expiryInfo,
                    expiryMillis = expiryMillis,
                    startMargin = startMarginDp,
                    isVisible = showBanner || showOverlay
                )
            }

            if (showOverlay && !showSettings && !showManage) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Start
                ) {
                    if (showCategories) {
                        Surface(
                            modifier = Modifier
                                .width(172.dp)
                                .fillMaxHeight(),
                            shape = colors.panelShape,
                            color = colors.panelBg,
                            border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.85f)),
                            shadowElevation = 12.dp
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Category,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = AppLang.t("categories"),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                LazyColumn(
                                    state = catListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    item(key = "__FAV__") {
                                        val isSel = selectedCatId == "__FAV__"
                                        TvListItem(
                                            title = "${AppLang.t("favorites")} (${globalFavorites.size})",
                                            selected = isSel,
                                            colors = colors,
                                            modifier = if (isSel) Modifier.focusRequester(activeCatFocus) else Modifier,
                                            onClick = {
                                                movingFavIndex = -1
                                                rebuildListAndPlay("__FAV__")
                                                showCategories = false
                                            }
                                        )
                                    }
                                    item(key = "__ALL__") {
                                        val isSel = selectedCatId == "__ALL__"
                                        TvListItem(
                                            title = "${AppLang.t("all_channels")} (${allChannels.size})",
                                            selected = isSel,
                                            colors = colors,
                                            modifier = if (isSel) Modifier.focusRequester(activeCatFocus) else Modifier,
                                            onClick = {
                                                movingFavIndex = -1
                                                rebuildListAndPlay("__ALL__")
                                                showCategories = false
                                            }
                                        )
                                    }
                                    itemsIndexed(categories, key = { _, cat -> cat.id }) { _, cat ->
                                        val isSel = selectedCatId == cat.id
                                        TvListItem(
                                            title = cat.name,
                                            selected = isSel,
                                            colors = colors,
                                            modifier = if (isSel) Modifier.focusRequester(activeCatFocus) else Modifier,
                                            onClick = {
                                                movingFavIndex = -1
                                                rebuildListAndPlay(cat.id)
                                                showCategories = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Surface(
                        modifier = Modifier
                            .width(268.dp)
                            .fillMaxHeight(),
                        shape = colors.panelShape,
                        color = colors.panelBg,
                        border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.85f)),
                        shadowElevation = 12.dp
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TopHeaderIconBtn(
                                    icon = if (showCategories) Icons.AutoMirrored.Rounded.KeyboardArrowLeft else Icons.Rounded.Menu,
                                    tint = colors.accent,
                                    colors = colors,
                                    onClick = { showCategories = !showCategories }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = currentCategoryName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TopHeaderIconBtn(
                                    icon = Icons.Rounded.Settings,
                                    tint = Color.White,
                                    colors = colors,
                                    modifier = Modifier.focusRequester(settingsBtnFocus),
                                    onClick = {
                                        movingFavIndex = -1
                                        showOverlay = false
                                        showCategories = false
                                        showSettings = true
                                    }
                                )
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                            if (filteredChannels.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = AppLang.t("no_channels"),
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = chanListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    itemsIndexed(
                                        filteredChannels,
                                        key = { idx, ch -> "${ch.serverUrl}_${ch.username}_${ch.id}_$idx" }
                                    ) { idx, ch ->
                                        val isCurrent = idx == currentIndex
                                        val isFav = isFavChannel(ch)
                                        val isMoving = selectedCatId == "__FAV__" && movingFavIndex == idx
                                        val numStr = (idx + 1).toString().padStart(3, '0')

                                        TvListItem(
                                            title = "$numStr  ${ch.name}",
                                            selected = isCurrent,
                                            colors = colors,
                                            isMoving = isMoving,
                                            modifier = if (isCurrent) Modifier.focusRequester(activeChanFocus) else Modifier,
                                            onLongClick = {
                                                if (selectedCatId == "__FAV__") {
                                                    movingFavIndex = if (movingFavIndex == idx) -1 else idx
                                                } else {
                                                    val sUrl = ch.serverUrl.ifEmpty { prefs.serverUrl }
                                                    val sUser = ch.username.ifEmpty { prefs.username }
                                                    val sPass = ch.password.ifEmpty { prefs.password }
                                                    val sName = ch.serverName.ifEmpty { prefs.username }
                                                    val targetItem = ch.copy(
                                                        serverUrl = sUrl,
                                                        username = sUser,
                                                        password = sPass,
                                                        serverName = sName
                                                    )
                                                    globalFavorites = prefs.toggleGlobalFavorite(targetItem)
                                                }
                                            },
                                            trailing = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (isMoving) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.SwapVert,
                                                            contentDescription = null,
                                                            tint = Color(0xFFFFD600),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                    }
                                                    Icon(
                                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                        contentDescription = null,
                                                        tint = if (isFav) Color(0xFFFFC107) else Color.White.copy(alpha = 0.35f),
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clickable {
                                                                val sUrl = ch.serverUrl.ifEmpty { prefs.serverUrl }
                                                                val sUser = ch.username.ifEmpty { prefs.username }
                                                                val sPass = ch.password.ifEmpty { prefs.password }
                                                                val sName = ch.serverName.ifEmpty { prefs.username }
                                                                val targetItem = ch.copy(
                                                                    serverUrl = sUrl,
                                                                    username = sUser,
                                                                    password = sPass,
                                                                    serverName = sName
                                                                )
                                                                globalFavorites = prefs.toggleGlobalFavorite(targetItem)
                                                                if (selectedCatId == "__FAV__") {
                                                                    rebuildListAndPlay("__FAV__", currentChannel?.id)
                                                                }
                                                            }
                                                    )
                                                }
                                            },
                                            onClick = {
                                                if (movingFavIndex >= 0) {
                                                    movingFavIndex = -1
                                                } else if (isCurrent) {
                                                    showOverlay = false
                                                    showCategories = false
                                                } else {
                                                    playChannelAt(idx)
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
                    onClose = {
                        showSettings = false
                        settingsTick++
                        expiryInfo = prefs.cachedExpiry
                        expiryMillis = prefs.cachedExpiryMillis
                        isServerExpired = checkServerExpired()
                        scope.launch {
                            delay(100L)
                            runCatching { playerFocus.requestFocus() }
                        }
                    },
                    onPrefsChanged = {
                        settingsTick++
                        expiryInfo = prefs.cachedExpiry
                        expiryMillis = prefs.cachedExpiryMillis
                        isServerExpired = checkServerExpired()
                        globalFavorites = prefs.getGlobalFavorites().toList()
                        if (selectedCatId == "__FAV__") {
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
                        scope.launch {
                            isLoading = true
                            val loadedCats = XtreamApi.getLiveCategories(prefs.serverUrl, prefs.username, prefs.password)
                            val loadedChans = XtreamApi.getLiveChannels(prefs.serverUrl, prefs.username, prefs.password)
                            val currentServerName = prefs.getServers()
                                .firstOrNull { it.url == prefs.serverUrl && it.user == prefs.username }
                                ?.name ?: prefs.username
                            val taggedChans = loadedChans.map { ch ->
                                ch.copy(
                                    serverUrl = prefs.serverUrl,
                                    username = prefs.username,
                                    password = prefs.password,
                                    serverName = currentServerName
                                )
                            }
                            categories = loadedCats
                            allChannels = taggedChans
                            isLoading = false
                            rebuildListAndPlay(selectedCatId, currentChannel?.id)
                        }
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
                        rebuildListAndPlay(selectedCatId, currentChannel?.id)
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
