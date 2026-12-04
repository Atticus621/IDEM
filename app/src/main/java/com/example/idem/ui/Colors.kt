package com.example.idem.ui

import androidx.compose.ui.graphics.Color

/**
 * Light, white + blue design tokens.
 * Rounded surfaces, soft shadows and a single blue accent keep the UI consistent.
 */
object Ui {
    // Backgrounds
    val Bg = Color(0xFFF4F7FB)
    val Card = Color(0xFFFFFFFF)
    val Panel = Color(0xFFFFFFFF)
    val Panel2 = Color(0xFFEEF4FF)
    val Btn = Color(0xFFEEF2F7)

    // Brand blues
    val Primary = Color(0xFF2563EB)
    val PrimaryDark = Color(0xFF1D4ED8)
    val PrimarySoft = Color(0xFFEAF1FF)
    val Accent = Color(0xFF3B82F6)

    // Semantic
    val Green = Color(0xFF16A34A)
    val GreenSoft = Color(0xFFE7F8EE)
    val Red = Color(0xFFEF4444)
    val RedSoft = Color(0xFFFDECEC)

    // Text
    val TextHi = Color(0xFF0F172A)
    val TextMid = Color(0xFF475569)
    val TextLow = Color(0xFF94A3B8)

    val Cyan = Color(0xFF2563EB)
    val Border = Color(0xFFE3EAF3)

    fun parse(hex: String, fallback: Color = Color(0xFF64748B)): Color {
        return try {
            val h = hex.removePrefix("#")
            if (h.length != 6) fallback else Color(0xFF000000 or h.toLong(16))
        } catch (e: Exception) {
            fallback
        }
    }
}
