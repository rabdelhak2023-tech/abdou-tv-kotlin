package com.abdoutv.player

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

data class AppColors(
    val accent: Color,
    val onAccent: Color,
    val panelBg: Color,
    val cardBg: Color,
    val panelShape: Shape,
    val itemShape: Shape
)

object ThemeHelper {
    fun getColors(themeName: String, cornerStyle: String = "rounded"): AppColors {
        val (pShape, iShape) = when (cornerStyle) {
            "sharp" -> RoundedCornerShape(0.dp) to RoundedCornerShape(0.dp)
            "cut" -> CutCornerShape(14.dp) to CutCornerShape(8.dp)
            "bein" -> RoundedCornerShape(
                topStart = 0.dp,
                topEnd = 22.dp,
                bottomEnd = 0.dp,
                bottomStart = 22.dp
            ) to RoundedCornerShape(
                topStart = 0.dp,
                topEnd = 12.dp,
                bottomEnd = 0.dp,
                bottomStart = 12.dp
            )
            else -> RoundedCornerShape(16.dp) to RoundedCornerShape(10.dp)
        }

        return when (themeName) {
            "blue" -> AppColors(
                accent = Color(0xFF40C4FF),
                onAccent = Color.Black,
                panelBg = Color(0xEA0B192C),
                cardBg = Color(0xFF112240),
                panelShape = pShape,
                itemShape = iShape
            )
            "green" -> AppColors(
                accent = Color(0xFF00E676),
                onAccent = Color.Black,
                panelBg = Color(0xEA071F18),
                cardBg = Color(0xFF0D2E24),
                panelShape = pShape,
                itemShape = iShape
            )
            "gold" -> AppColors(
                accent = Color(0xFFFFD54F),
                onAccent = Color.Black,
                panelBg = Color(0xEA1C1608),
                cardBg = Color(0xFF2B220E),
                panelShape = pShape,
                itemShape = iShape
            )
            else -> AppColors(
                accent = Color(0xFFFF5252),
                onAccent = Color.White,
                panelBg = Color(0xEA101218),
                cardBg = Color(0xFF1B1E28),
                panelShape = pShape,
                itemShape = iShape
            )
        }
    }
}
