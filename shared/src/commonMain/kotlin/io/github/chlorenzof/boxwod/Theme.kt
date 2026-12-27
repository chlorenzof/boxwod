package io.github.chlorenzof.boxwod

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.chlorenzof.boxwod.resources.Res
import io.github.chlorenzof.boxwod.resources.barlow_medium
import io.github.chlorenzof.boxwod.resources.barlow_semibold
import org.jetbrains.compose.resources.Font

/** Colores de una pantalla: fondo, texto, texto secundario, líneas y acento. */
data class Tones(
    val background: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
) {
    val isLight get() = background.luminance() > 0.4f
}

/** Cada fase tiene sus colores para distinguirla de lejos. */
enum class Palette(val label: String, val base: Tones, val prep: Tones, val work: Tones, val rest: Tones) {
    Light(
        label = "Claro",
        base = Tones(Color.White, Color(0xFF111111), Color(0xFF6B6B6B), Color(0xFFE4E4E4), Color(0xFF111111), Color.White),
        prep = Tones(Color.White, Color(0xFF111111), Color(0xFF6B6B6B), Color(0xFFE4E4E4), Color(0xFFE08600), Color(0xFF111111)),
        work = Tones(Color.White, Color(0xFF111111), Color(0xFF6B6B6B), Color(0xFFE4E4E4), Color(0xFF111111), Color.White),
        rest = Tones(Color(0xFFE3EDFF), Color(0xFF0B2A66), Color(0xFF48618F), Color(0xFFC5D7F8), Color(0xFF1F5FE0), Color.White),
    ),
    Dark(
        label = "Oscuro",
        base = Tones(Color(0xFF0E1013), Color(0xFFF4F5F2), Color(0xFF969CA5), Color(0xFF282C32), Color(0xFF3BE38F), Color(0xFF06180E)),
        prep = Tones(Color(0xFF0E1013), Color(0xFFF4F5F2), Color(0xFF969CA5), Color(0xFF282C32), Color(0xFFFFB224), Color(0xFF1D1300)),
        work = Tones(Color(0xFF0E1013), Color(0xFFF4F5F2), Color(0xFF969CA5), Color(0xFF282C32), Color(0xFF3BE38F), Color(0xFF06180E)),
        rest = Tones(Color(0xFF0A1B33), Color(0xFFEAF2FF), Color(0xFF8FA8CC), Color(0xFF1E3557), Color(0xFF63AEFF), Color(0xFF04142B)),
    ),
    Volt(
        label = "Volt",
        base = Tones(Color(0xFFD4FF2A), Color(0xFF12160A), Color(0xFF4A5A12), Color(0xFFB3DB14), Color(0xFF12160A), Color(0xFFD4FF2A)),
        prep = Tones(Color(0xFFF3FFC4), Color(0xFF12160A), Color(0xFF55622A), Color(0xFFD9EC93), Color(0xFF12160A), Color(0xFFD4FF2A)),
        work = Tones(Color(0xFFD4FF2A), Color(0xFF12160A), Color(0xFF4A5A12), Color(0xFFB3DB14), Color(0xFF12160A), Color(0xFFD4FF2A)),
        rest = Tones(Color(0xFF12160A), Color(0xFFD4FF2A), Color(0xFF9DB04E), Color(0xFF2F3818), Color(0xFFD4FF2A), Color(0xFF12160A)),
    );

    fun forPhase(phase: Phase) = when (phase) {
        Phase.Prep -> prep
        Phase.Work -> work
        Phase.Rest -> rest
    }
}

val LocalTones = staticCompositionLocalOf { Palette.Light.base }
val LocalFont = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

@Composable
fun TimerTheme(tones: Tones, content: @Composable () -> Unit) {
    val family = FontFamily(
        Font(Res.font.barlow_medium, FontWeight.Medium),
        Font(Res.font.barlow_semibold, FontWeight.SemiBold),
    )
    val scheme = if (tones.isLight) lightColorScheme() else darkColorScheme()
    CompositionLocalProvider(LocalTones provides tones, LocalFont provides family) {
        MaterialTheme(
            colorScheme = scheme.copy(
                primary = tones.accent,
                onPrimary = tones.onAccent,
                background = tones.background,
                onBackground = tones.ink,
                surface = tones.background,
                onSurface = tones.ink,
                onSurfaceVariant = tones.muted,
                surfaceContainerHigh = tones.background,
            ),
            content = content,
        )
    }
}

val TabularDigits = TextStyle(fontFeatureSettings = "tnum")
