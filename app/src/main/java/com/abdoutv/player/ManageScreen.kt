package com.abdoutv.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun ManageScreen(prefs: PrefsManager, onClose: () -> Unit) {
    BackHandler { onClose() }

    var showCategories by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf(prefs.getCachedCategories().toList()) }
    var channels by remember { mutableStateOf(prefs.getCachedChannels().toList()) }
    var hiddenCats by remember { mutableStateOf(prefs.getHiddenCategories().toSet()) }
    var hiddenChans by remember { mutableStateOf(prefs.getHiddenChannels().toSet()) }

    var renameTargetId by remember { mutableStateOf<String?>(null) }
    var renameInitialText by remember { mutableStateOf("") }

    val colors = remember { ThemeHelper.getColors(prefs.appTheme, prefs.cornerStyle) }
    val backBtnFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { backBtnFocus.requestFocus() }
    }

    val channelsTabLabel = when (AppLang.current) {
        "en" -> "Channels"
        "fr" -> "Chaînes"
        else -> "القنوات"
    }
    val showAllLabel = when (AppLang.current) {
        "en" -> "Show All"
        "fr" -> "Tout afficher"
        else -> "إظهار الكل"
    }
    val hideAllLabel = when (AppLang.current) {
        "en" -> "Hide All"
        "fr" -> "Tout masquer"
        else -> "إخفاء الكل"
    }
    val editNameLabel = when (AppLang.current) {
        "en" -> "Edit Name"
        "fr" -> "Modifier le nom"
        else -> "تعديل الاسم"
    }

    CompositionLocalProvider(LocalLayoutDirection provides AppLang.layoutDirection) {
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0E17))) {
            Surface(color = colors.panelBg, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ManageFocusIconBtn(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        tint = Color.White,
                        colors = colors,
                        modifier = Modifier.focusRequester(backBtnFocus),
                        onClick = onClose
                    )
                    Text(
                        text = AppLang.t("manage_tile"),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    ManageFocusTextBtn(
                        text = AppLang.t("groups"),
                        isActive = showCategories,
                        activeColor = colors.accent,
                        colors = colors,
                        onClick = { showCategories = true; searchQuery = "" }
                    )
                    ManageFocusTextBtn(
                        text = channelsTabLabel,
                        isActive = !showCategories,
                        activeColor = colors.accent,
                        colors = colors,
                        onClick = { showCategories = false; searchQuery = "" }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(AppLang.t("search_hint")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                    )
                )
                ManageFocusTextBtn(
                    text = showAllLabel,
                    isActive = false,
                    activeColor = Color(0xFF69F0AE),
                    textColor = Color(0xFF69F0AE),
                    colors = colors,
                    onClick = {
                        if (showCategories) {
                            hiddenCats = emptySet(); prefs.saveHiddenCategories(hiddenCats)
                        } else {
                            hiddenChans = emptySet(); prefs.saveHiddenChannels(hiddenChans)
                        }
                    }
                )
                ManageFocusTextBtn(
                    text = hideAllLabel,
                    isActive = false,
                    activeColor = Color(0xFFFF5252),
                    textColor = Color(0xFFFF5252),
                    colors = colors,
                    onClick = {
                        if (showCategories) {
                            hiddenCats = categories.map { it.id }.toSet(); prefs.saveHiddenCategories(hiddenCats)
                        } else {
                            hiddenChans = channels.map { it.id }.toSet(); prefs.saveHiddenChannels(hiddenChans)
                        }
                    }
                )
            }
            val isSearching = searchQuery.trim().isNotEmpty()
            val displayList = if (showCategories) {
                categories.filter { it.name.contains(searchQuery, ignoreCase = true) }.map { it.id to it.name }
            } else {
                channels.filter { it.name.contains(searchQuery, ignoreCase = true) }.map { it.id to it.name }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(displayList, key = { _, pair -> pair.first }) { idx, (id, name) ->
                    val isHidden = if (showCategories) hiddenCats.contains(id) else hiddenChans.contains(id)
                    Surface(
                        shape = colors.itemShape,
                        color = colors.cardBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${idx + 1}. $name",
                                color = if (isHidden) Color.White.copy(alpha = 0.38f) else Color.White,
                                textDecoration = if (isHidden) TextDecoration.LineThrough else null,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!isSearching) {
                                ManageFocusIconBtn(
                                    icon = Icons.Rounded.VerticalAlignTop,
                                    tint = Color(0xFF40C4FF),
                                    colors = colors,
                                    onClick = {
                                        if (showCategories) {
                                            val m = categories.toMutableList()
                                            val realIdx = m.indexOfFirst { it.id == id }
                                            if (realIdx > 0) {
                                                val item = m.removeAt(realIdx)
                                                m.add(0, item)
                                                categories = m; prefs.saveCachedCategories(m)
                                            }
                                        } else {
                                            val m = channels.toMutableList()
                                            val realIdx = m.indexOfFirst { it.id == id }
                                            if (realIdx > 0) {
                                                val item = m.removeAt(realIdx)
                                                m.add(0, item)
                                                channels = m; prefs.saveCachedChannels(m)
                                            }
                                        }
                                    }
                                )

                                ManageFocusIconBtn(
                                    icon = Icons.Rounded.ArrowUpward,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    colors = colors,
                                    onClick = {
                                        if (showCategories) {
                                            val m = categories.toMutableList()
                                            val realIdx = m.indexOfFirst { it.id == id }
                                            if (realIdx > 0) {
                                                val item = m.removeAt(realIdx)
                                                m.add(realIdx - 1, item)
                                                categories = m; prefs.saveCachedCategories(m)
                                            }
                                        } else {
                                            val m = channels.toMutableList()
                                            val realIdx = m.indexOfFirst { it.id == id }
                                            if (realIdx > 0) {
                                                val item = m.removeAt(realIdx)
                                                m.add(realIdx - 1, item)
                                                channels = m; prefs.saveCachedChannels(m)
                                            }
                                        }
                                    }
                                )

                                ManageFocusIconBtn(
                                    icon = Icons.Rounded.ArrowDownward,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    colors = colors,
                                    onClick = {
                                        if (showCategories) {
                                            val m = categories.toMutableList()
                                            val realIdx = m.indexOfFirst { it.id == id }
                                            if (realIdx != -1 && realIdx < m.size - 1) {
                                                val item = m.removeAt(realIdx)
                                                m.add(realIdx + 1, item)
                                                categories = m; prefs.saveCachedCategories(m)
                                            }
                                        } else {
                                            val m = channels.toMutableList()
                                            val realIdx = m.indexOfFirst { it.id == id }
                                            if (realIdx != -1 && realIdx < m.size - 1) {
                                                val item = m.removeAt(realIdx)
                                                m.add(realIdx + 1, item)
                                                channels = m; prefs.saveCachedChannels(m)
                                            }
                                        }
                                    }
                                )
                            }

                            ManageFocusIconBtn(
                                icon = Icons.Rounded.Edit,
                                tint = Color(0xFFFFC107),
                                colors = colors,
                                onClick = { renameTargetId = id; renameInitialText = name }
                            )

                            ManageFocusIconBtn(
                                icon = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                tint = if (isHidden) Color(0xFFFF5252) else Color(0xFF69F0AE),
                                colors = colors,
                                onClick = {
                                    if (showCategories) {
                                        val m = hiddenCats.toMutableSet()
                                        if (!m.add(id)) m.remove(id)
                                        hiddenCats = m; prefs.saveHiddenCategories(m)
                                    } else {
                                        val m = hiddenChans.toMutableSet()
                                        if (!m.add(id)) m.remove(id)
                                        hiddenChans = m; prefs.saveHiddenChannels(m)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        if (renameTargetId != null) {
            var newText by remember { mutableStateOf(renameInitialText) }
            AlertDialog(
                onDismissRequest = { renameTargetId = null },
                containerColor = colors.cardBg,
                title = { Text(editNameLabel, color = Color.White) },
                text = { OutlinedTextField(value = newText, onValueChange = { newText = it }, singleLine = true) },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        onClick = {
                            if (newText.isNotBlank()) {
                                val target = renameTargetId!!
                                if (showCategories) {
                                    val m = categories.map { if (it.id == target) it.copy(name = newText.trim()) else it }
                                    categories = m; prefs.saveCachedCategories(m)
                                } else {
                                    val m = channels.map { if (it.id == target) it.copy(name = newText.trim()) else it }
                                    channels = m; prefs.saveCachedChannels(m)
                                }
                            }
                            renameTargetId = null
                        }
                    ) { Text(AppLang.t("save"), color = colors.onAccent) }
                },
                dismissButton = {
                    TextButton(onClick = { renameTargetId = null }) { Text(AppLang.t("cancel")) }
                }
            )
        }
    }
}

@Composable
private fun ManageFocusIconBtn(
    icon: ImageVector,
    tint: Color,
    colors: AppColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isFocused) colors.accent else Color.White.copy(alpha = 0.06f))
            .then(if (isFocused) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) colors.onAccent else tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun ManageFocusTextBtn(
    text: String,
    isActive: Boolean,
    activeColor: Color,
    colors: AppColors,
    textColor: Color = Color.White,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        isFocused -> activeColor
        isActive -> activeColor.copy(alpha = 0.25f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    Box(
        modifier = Modifier
            .clip(colors.itemShape)
            .background(bg)
            .then(
                if (isFocused) Modifier.border(2.dp, Color.White, colors.itemShape)
                else if (isActive) Modifier.border(1.dp, activeColor, colors.itemShape)
                else Modifier
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isFocused) Color.Black else (if (isActive) activeColor else textColor),
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp
        )
    }
}
