package com.abdoutv.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

    val isBlue = prefs.appTheme == "blue"
    val bgColor = if (isBlue) Color(0xFF0A1428) else Color(0xFF121212)
    val cardColor = if (isBlue) Color(0xFF112240) else Color(0xFF1C1C1C)
    val accentColor = if (isBlue) Color(0xFF40C4FF) else Color(0xFFFF5252)

    CompositionLocalProvider(LocalLayoutDirection provides AppLang.layoutDirection) {
        Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
            Surface(color = cardColor, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                    Text(
                        text = AppLang.t("manage_tile"),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showCategories = true; searchQuery = "" }) {
                        Text(AppLang.t("groups"), color = if (showCategories) accentColor else Color.White54, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showCategories = false; searchQuery = "" }) {
                        Text(AppLang.t("channels"), color = if (!showCategories) accentColor else Color.White54, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (showCategories) AppLang.t("search_group") else AppLang.t("search_channel")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = {
                    if (showCategories) {
                        hiddenCats = emptySet(); prefs.saveHiddenCategories(hiddenCats)
                    } else {
                        hiddenChans = emptySet(); prefs.saveHiddenChannels(hiddenChans)
                    }
                }) {
                    Text(AppLang.t("show_all"), color = Color(0xFF69F0AE), fontSize = 12.sp)
                }
                TextButton(onClick = {
                    if (showCategories) {
                        hiddenCats = categories.map { it.id }.toSet(); prefs.saveHiddenCategories(hiddenCats)
                    } else {
                        hiddenChans = channels.map { it.id }.toSet(); prefs.saveHiddenChannels(hiddenChans)
                    }
                }) {
                    Text(AppLang.t("hide_all"), color = Color(0xFFFF5252), fontSize = 12.sp)
                }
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
                        shape = RoundedCornerShape(10.dp),
                        color = cardColor,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. $name",
                                color = if (isHidden) Color.White38 else Color.White,
                                textDecoration = if (isHidden) TextDecoration.LineThrough else null,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!isSearching) {
                                IconButton(onClick = {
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
                                }) { Icon(Icons.Rounded.VerticalAlignTop, contentDescription = null, tint = Color(0xFF40C4FF)) }

                                IconButton(onClick = {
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
                                }) { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = Color.White70) }

                                IconButton(onClick = {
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
                                }) { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = Color.White70) }
                            }

                            IconButton(onClick = { renameTargetId = id; renameInitialText = name }) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color(0xFFFFC107))
                            }

                            IconButton(onClick = {
                                if (showCategories) {
                                    val m = hiddenCats.toMutableSet()
                                    if (!m.add(id)) m.remove(id)
                                    hiddenCats = m; prefs.saveHiddenCategories(m)
                                } else {
                                    val m = hiddenChans.toMutableSet()
                                    if (!m.add(id)) m.remove(id)
                                    hiddenChans = m; prefs.saveHiddenChannels(m)
                                }
                            }) {
                                Icon(
                                    if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = if (isHidden) Color(0xFFFF5252) else Color(0xFF69F0AE)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (renameTargetId != null) {
            var newText by remember { mutableStateOf(renameInitialText) }
            AlertDialog(
                onDismissRequest = { renameTargetId = null },
                containerColor = cardColor,
                title = { Text(AppLang.t("edit_name"), color = Color.White) },
                text = { OutlinedTextField(value = newText, onValueChange = { newText = it }, singleLine = true) },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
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
                    ) { Text(AppLang.t("save"), color = if (isBlue) Color.Black else Color.White) }
                },
                dismissButton = {
                    TextButton(onClick = { renameTargetId = null }) { Text(AppLang.t("cancel")) }
                }
            )
        }
    }
}
