package com.example.idem.ui

import androidx.compose.ui.graphics.Color

object Ui {
    val Bg = Color(0xFF1F2937)
    val Panel = Color(0xFF272E3B)
    val Panel2 = Color(0xFF334155)
    val Btn = Color(0xFF444444)
    val Primary = Color(0xFF2563EB)
    val Green = Color(0xFF16A34A)
    val Red = Color(0xFFEF4444)
    val TextHi = Color(0xFFFFFFFF)
    val TextMid = Color(0xFFCBD5E1)
    val TextLow = Color(0xFF94A3B8)
    val Cyan = Color(0xFF38BDF8)
    val Border = Color(0xFF444444)

    fun parse(hex: String, fallback: Color = Color(0xFF64748B)): Color {
        return try {
            val h = hex.removePrefix("#")
            if (h.length != 6) fallback else Color(0xFF000000 or h.toLong(16))
        } catch (e: Exception) {
            fallback
        }
    }
}
