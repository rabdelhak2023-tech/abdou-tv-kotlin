package com.abdoutv.player

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

// شكل الزاوية الهندسية المتداخلة المطابق لرسمتك
class MeanderCornerShape(private val stepDp: Dp = 10.dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val s = with(density) { stepDp.toPx() }
            .coerceAtMost(size.width / 5f)
            .coerceAtMost(size.height / 5f)
        val w = size.width
        val h = size.height

        val path = Path().apply {
            moveTo(s * 2f, 0f)
            lineTo(w - s * 2f, 0f)
            lineTo(w - s * 2f, s)
            lineTo(w - s, s)
            lineTo(w - s, 0f)
            lineTo(w, 0f)
            lineTo(w, s * 2f)
            lineTo(w - s, s * 2f)
            lineTo(w - s, h - s * 2f)
            lineTo(w, h - s * 2f)
            lineTo(w, h)
            lineTo(w - s, h)
            lineTo(w - s, h - s)
            lineTo(w - s * 2f, h - s)
            lineTo(w - s * 2f, h)
            lineTo(s * 2f, h)
            lineTo(s * 2f, h - s)
            lineTo(s, h - s)
            lineTo(s, h)
            lineTo(0f, h)
            lineTo(0f, h - s * 2f)
            lineTo(s, h - s * 2f)
            lineTo(s, s * 2f)
            lineTo(0f, s * 2f)
            lineTo(0f, 0f)
            lineTo(s, 0f)
            lineTo(s, s)
            lineTo(s * 2f, s)
            close()
        }
        return Outline.Generic(path)
    }
}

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
            "meander" -> MeanderCornerShape(11.dp)
            else -> RoundedCornerShape(14.dp)
        }
    }

    fun getItemShape(cornerStyle: String): Shape {
        return when (cornerStyle) {
            "sharp" -> RoundedCornerShape(0.dp)
            "cut" -> CutCornerShape(8.dp)
            "meander" -> MeanderCornerShape(6.dp)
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
