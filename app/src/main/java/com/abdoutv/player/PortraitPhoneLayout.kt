package com.abdoutv.player

import android.net.TrafficStats
import android.os.Process
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.util.Locale

private fun isArabicText(text: String): Boolean {
    val firstLetter = text.firstOrNull { it.isLetter() } ?: return false
    return firstLetter in '\u0600'..'\u06FF'
}

@Composable
fun PortraitPhoneLayout(
    videoContent: @Composable BoxScope.() -> Unit,
    currentChannel: ChannelItem?,
    currentIndex: Int,
    qualityLabel: String,
    fpsLabel: String,
    streamFormat: String,
    aspectMode: String,
    categories: List<CategoryItem>,
    allChannels: List<ChannelItem>,
    filteredChannels: List<ChannelItem>,
    globalFavorites: List<ChannelItem>,
    selectedCatId: String,
    colors: AppColors,
    catListState: LazyListState,
    chanListState: LazyListState,
    isFavChannel: (ChannelItem) -> Boolean,
    onSelectCategory: (String) -> Unit,
    onPlayChannel: (Int) -> Unit,
    onToggleFav: (ChannelItem) -> Unit,
    onToggleAspect: () -> Unit,
    onSwitchToLandscape: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var netSpeedText by remember { mutableStateOf("0 KB/s") }

    LaunchedEffect(Unit) {
        val uid = Process.myUid()
        var prevBytes = TrafficStats.getUidRxBytes(uid)
        var prevTime = System.currentTimeMillis()
        while (true) {
            delay(1000L)
            val now = System.currentTimeMillis()
            val curBytes = TrafficStats.getUidRxBytes(uid)
            if (prevBytes >= 0 && curBytes >= prevBytes) {
                val bps = (curBytes - prevBytes) / (((now - prevTime).coerceAtLeast(1L)) / 1000.0)
                netSpeedText = when {
                    bps >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB/s", bps / (1024.0 * 1024.0))
                    bps >= 1024 -> String.format(Locale.US, "%.0f KB/s", bps / 1024.0)
                    else -> String.format(Locale.US, "%.0f B/s", bps)
                }
            }
            prevBytes = curBytes
            prevTime = now
        }
    }

    val displayedChannels = remember(filteredChannels, searchQuery) {
        if (searchQuery.isBlank()) filteredChannels
        else filteredChannels.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    val catCounts = remember(allChannels) {
        allChannels.groupingBy { it.categoryId }.eachCount()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090B10))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
        ) {
            videoContent()

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(7.dp).background(Color(0xFFFF3D00), CircleShape))
                Spacer(modifier = Modifier.width(5.dp))
                Text(text = "LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PortraitCircleBtn(icon = Icons.Rounded.AspectRatio, onClick = onToggleAspect)
                PortraitCircleBtn(icon = Icons.Rounded.Search, onClick = {
                    showSearch = !showSearch
                    if (!showSearch) searchQuery = ""
                })
                PortraitCircleBtn(icon = Icons.Rounded.Refresh, onClick = onRefresh)
                PortraitCircleBtn(icon = Icons.Rounded.Settings, onClick = onOpenSettings)
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable(onClick = onSwitchToLandscape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Rounded.Fullscreen, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        Surface(color = colors.panelBg, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(colors.accent, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = (currentIndex + 1).toString().padStart(3, '0'),
                        color = colors.onAccent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = currentChannel?.name ?: AppLang.t("no_channels"),
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                InfoMiniBadge(text = netSpeedText, color = Color(0xFFEA80FC))
                Spacer(modifier = Modifier.width(3.dp))
                InfoMiniBadge(text = qualityLabel, color = Color(0xFFFFC107))
                if (fpsLabel.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(3.dp))
                    InfoMiniBadge(text = fpsLabel, color = Color(0xFF69F0AE))
                }
            }
        }

        if (showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(AppLang.t("search_hint"), fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                )
            )
        }

        HorizontalDivider(color = colors.accent.copy(alpha = 0.35f), thickness = 1.dp)
        Row(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = catListState,
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight()
                    .background(Color(0xFF11141D))
            ) {
                item(key = "FAV_PORTRAIT") {
                    PortraitCategoryTile(
                        name = AppLang.t("favorites"),
                        count = globalFavorites.size,
                        selected = selectedCatId == "FAV",
                        accent = colors.accent,
                        onClick = { onSelectCategory("FAV") }
                    )
                }
                itemsIndexed(categories, key = { _, c -> "p_${c.id}" }) { _, cat ->
                    PortraitCategoryTile(
                        name = cat.name,
                        count = catCounts[cat.id] ?: 0,
                        selected = selectedCatId == cat.id,
                        accent = colors.accent,
                        onClick = { onSelectCategory(cat.id) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.08f))
            )

            LazyColumn(
                state = chanListState,
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight()
                    .background(Color(0xFF090B10)),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                itemsIndexed(displayedChannels, key = { idx, ch -> "pch_${ch.id}_${ch.serverUrl}_$idx" }) { _, ch ->
                    val realIdx = filteredChannels.indexOf(ch)
                    val isPlaying = realIdx == currentIndex && realIdx != -1
                    val isFav = isFavChannel(ch)
                    val nameDir = if (isArabicText(ch.name)) LayoutDirection.Rtl else LayoutDirection.Ltr

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isPlaying) colors.accent.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable {
                                if (realIdx != -1) onPlayChannel(realIdx)
                            }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(colors.itemShape)
                                .background(Color.White.copy(alpha = 0.94f))
                                .border(
                                    width = if (isPlaying) 1.5.dp else 0.dp,
                                    color = if (isPlaying) colors.accent else Color.Transparent,
                                    shape = colors.itemShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (ch.logo.isNotBlank()) {
                                AsyncImage(
                                    model = ch.logo,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(3.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.LiveTv,
                                    contentDescription = null,
                                    tint = Color(0xFF1E2430),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        CompositionLocalProvider(LocalLayoutDirection provides nameDir) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.name,
                                    color = if (isPlaying) colors.accent else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (selectedCatId == "FAV" && ch.serverName.isNotEmpty()) {
                                    Text(
                                        text = ch.serverName,
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { onToggleFav(ch) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = null,
                                tint = if (isFav) Color(0xFFFFC107) else Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                }
            }
        }
    }
}

@Composable
private fun InfoMiniBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(5.dp))
            .border(1.dp, color.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 1.5.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun PortraitCategoryTile(
    name: String,
    count: Int,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val catDir = if (isArabicText(name)) LayoutDirection.Rtl else LayoutDirection.Ltr
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) Color.White.copy(alpha = 0.13f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        CompositionLocalProvider(LocalLayoutDirection provides catDir) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = name,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "($count)",
                    color = if (selected) accent else Color.White.copy(alpha = 0.45f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
}

@Composable
private fun PortraitCircleBtn(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(33.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.58f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
    }
}
