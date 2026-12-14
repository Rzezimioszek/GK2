package com.wordpress.swiateklukasz.gk2.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Typografia oparta na domyślnej M3. */
internal val GK2Typography = Typography()

/**
 * Styl dla współrzędnych i wyników liczbowych: cyfry o stałej szerokości,
 * żeby kolumny X/Y/H równały się w tabelach.
 */
val CoordinateTextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 22.sp,
)
