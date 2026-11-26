package com.celikgames.vakit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Zümrüt yeşili + altın: sakin, okunaklı */
val ALTIN = Color(0xFFC9A227)
val ZUMRUT = Color(0xFF0E6B57)

private val ACIK = lightColorScheme(
    primary = ZUMRUT, onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EFE6), onPrimaryContainer = Color(0xFF00382C),
    secondary = Color(0xFF8A6D10), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6EBC6), onSecondaryContainer = Color(0xFF3D2F00),
    background = Color(0xFFF4F6F3), onBackground = Color(0xFF16201D),
    surface = Color.White, onSurface = Color(0xFF16201D),
    surfaceVariant = Color(0xFFE6ECE8), onSurfaceVariant = Color(0xFF55625D),
    outline = Color(0xFFD8E0DB),
)
private val KOYU = darkColorScheme(
    primary = Color(0xFF6FD3B4), onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF0E4A3D), onPrimaryContainer = Color(0xFFD5EFE6),
    secondary = Color(0xFFE3C35A), onSecondary = Color(0xFF3D2F00),
    secondaryContainer = Color(0xFF4A3D10), onSecondaryContainer = Color(0xFFF6EBC6),
    background = Color(0xFF0D1412), onBackground = Color(0xFFE4ECE8),
    surface = Color(0xFF16201D), onSurface = Color(0xFFE4ECE8),
    surfaceVariant = Color(0xFF22302B), onSurfaceVariant = Color(0xFFA4B3AD),
    outline = Color(0xFF2C3A35),
)

@Composable
fun temaKoyu(tema: String): Boolean = when (tema) { "acik" -> false; "koyu" -> true; else -> isSystemInDarkTheme() }

@Composable
fun VakitTema(tema: String, icerik: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (temaKoyu(tema)) KOYU else ACIK, content = icerik)
