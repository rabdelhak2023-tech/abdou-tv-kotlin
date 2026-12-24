package com.abdoutv.player

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

data class AppColors(
    val bg: Color,
    val panelBg: Color,
    val cardBg: Color,
    val accent: Color,
    val onAccent: Color,
    val panelShape: Shape,
    val itemShape: Shape
)

object ThemeHelper {
    fun getPanelShape(cornerStyle: String): Shape {
        return when (cornerStyle) {
            "sharp" -> RoundedCornerShape(0.dp)
            "cut" -> CutCornerShape(16.dp)
            else -> RoundedCornerShape(14.dp)
        }
    }

    fun getItemShape(cornerStyle: String): Shape {
        return when (cornerStyle) {
            "sharp" -> RoundedCornerShape(0.dp)
            "cut" -> CutCornerShape(8.dp)
            else -> RoundedCornerShape(8.dp)
        }
    }

    fun getColors(theme: String, cornerStyle: String = "rounded"): AppColors {
        val pShape = getPanelShape(cornerStyle)
        val iShape = getItemShape(cornerStyle)
        return when (theme) {
            "blue" -> AppColors(
                bg = Color(0xFF0A1428),
                panelBg = Color(0xFF0A1428).copy(alpha = 0.95f),
                cardBg = Color(0xFF112240),
                accent = Color(0xFF40C4FF),
                onAccent = Color.Black,
                panelShape = pShape,
                itemShape = iShape
            )
            "green" -> AppColors(
                bg = Color(0xFF071A14),
                panelBg = Color(0xFF071A14).copy(alpha = 0.95f),
                cardBg = Color(0xFF0F2E24),
                accent = Color(0xFF00E676),
                onAccent = Color.Black,
                panelShape = pShape,
                itemShape = iShape
            )
            "gold" -> AppColors(
                bg = Color(0xFF17130A),
                panelBg = Color(0xFF17130A).copy(alpha = 0.95f),
                cardBg = Color(0xFF261F10),
                accent = Color(0xFFFFC107),
                onAccent = Color.Black,
                panelShape = pShape,
                itemShape = iShape
            )
            else -> AppColors(
                bg = Color(0xFF121212),
                panelBg = Color(0xFF141414).copy(alpha = 0.95f),
                cardBg = Color(0xFF1F1F1F),
                accent = Color(0xFFFF5252),
                onAccent = Color.White,
                panelShape = pShape,
                itemShape = iShape
            )
        }
    }
}
