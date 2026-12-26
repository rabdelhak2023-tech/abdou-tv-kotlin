package com.abdoutv.player

import android.net.TrafficStats
import android.os.Process
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

@Composable
fun ReceiverInfoBanner(
    channelNumber: Int,
    channelName: String,
    categoryName: String,
    qualityLabel: String,
    fpsLabel: String,
    decoderBadge: String = "HW",
    streamFormat: String,
    channelLogo: String,
    aspectMode: String,
    appTheme: String,
    cornerStyle: String,
    expiryInfo: String,
    expiryMillis: Long,
    startMargin: Dp,
    isVisible: Boolean
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var netSpeedText by remember { mutableStateOf("0 KB/s") }

    LaunchedEffect(Unit) {
        val uid = Process.myUid()
        var prevBytes = TrafficStats.getUidRxBytes(uid)
        var prevTime = System.currentTimeMillis()
        while (true) {
            delay(1000L)
            val currentTime = System.currentTimeMillis()
            nowMillis = currentTime
            val currentBytes = TrafficStats.getUidRxBytes(uid)
            if (prevBytes >= 0 && currentBytes >= prevBytes) {
                val deltaBytes = currentBytes - prevBytes
                val deltaSec = ((currentTime - prevTime).coerceAtLeast(1L)) / 1000.0
                val bytesPerSec = deltaBytes / deltaSec
                netSpeedText = when {
                    bytesPerSec >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / (1024.0 * 1024.0))
                    bytesPerSec >= 1024 -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1024.0)
                    else -> String.format(Locale.US, "%.0f B/s", bytesPerSec)
                }
            }
            prevBytes = currentBytes
            prevTime = currentTime
        }
    }

    val cal = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
    val timeText = String.format("%02d:%02d %s", hour12, cal.get(Calendar.MINUTE), AppLang.period(hour24))
    val calDay = cal.get(Calendar.DAY_OF_WEEK)
    val monZeroIdx = if (calDay == Calendar.SUNDAY) 6 else calDay - Calendar.MONDAY
    val dateText = String.format(
        "%s %02d/%02d/%d",
        AppLang.dayName(monZeroIdx),
        cal.get(Calendar.DAY_OF_MONTH),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.YEAR)
    )

    val colors = ThemeHelper.getColors(appTheme, cornerStyle)
    val isExpired = expiryMillis > 0L && nowMillis > expiryMillis
    val expiryTextColor = if (isExpired) Color(0xFFFF5252) else Color(0xFFFFAB40)
    val statusIcon = if (isExpired) Icons.Rounded.Warning else Icons.Rounded.CheckCircle
    val statusIconColor = if (isExpired) Color(0xFFFFD600) else Color(0xFF00E676)

    val chNum = channelNumber.toString().padStart(3, '0')
    val aspectLabel = if (aspectMode == "fill") "FILL" else "FIT"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = startMargin, end = 16.dp, bottom = 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 860.dp),
                shape = colors.panelShape,
                color = colors.panelBg,
                border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.85f)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(colors.accent, colors.itemShape)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = chNum,
                            color = colors.onAccent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(colors.itemShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), colors.itemShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (channelLogo.isNotBlank()) {
                            AsyncImage(
                                model = channelLogo,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(3.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = Color.White.copy(alpha = 0.54f), modifier = Modifier.size(24.dp))
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channelName,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = categoryName,
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (expiryInfo.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = statusIconColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${AppLang.t("expiry")}: $expiryInfo",
                                    color = expiryTextColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier
                                    .background(Color(0xFFEA80FC).copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                    .border(1.dp, Color(0xFFEA80FC), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = Color(0xFFEA80FC),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = netSpeedText,
                                    color = Color(0xFFEA80FC),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFFFC107).copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                    .border(1.dp, Color(0xFFFFC107), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(qualityLabel, color = Color(0xFFFFC107), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                            if (fpsLabel.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFF69F0AE).copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                        .border(1.dp, Color(0xFF69F0AE), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(fpsLabel, color = Color(0xFF69F0AE), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFF40C4FF).copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                    .border(1.dp, Color(0xFF40C4FF), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(aspectLabel, color = Color(0xFF40C4FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                            if (decoderBadge.isNotEmpty()) {
                                val decColor = when (decoderBadge) {
                                    "SW" -> Color(0xFFFF8A65)
                                    "HW+" -> Color(0xFFFFD54F)
                                    else -> Color(0xFF00E5FF)
                                }
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .background(decColor.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                                        .border(1.dp, decColor, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(decoderBadge, color = decColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(7.dp).background(Color(0xFF69F0AE), CircleShape))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(streamFormat.uppercase(), color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp)
                            Text(" • ", color = Color.White.copy(alpha = 0.3f), fontSize = 10.5.sp)
                            Text(timeText, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Text(dateText, color = Color.White.copy(alpha = 0.55f), fontSize = 10.5.sp)
                    }
                }
            }
        }
    }
}
