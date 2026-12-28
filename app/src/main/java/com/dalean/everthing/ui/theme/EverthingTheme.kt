package com.dalean.everthing.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.data.model.ThemeMode
import kotlinx.coroutines.launch

@Immutable
data class EverthingPalette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val secondaryContainer: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val signal: Color,
    val green: Color,
    val greenTint: Color,
    val amber: Color,
    val amberTint: Color,
    val red: Color,
    val redTint: Color,
    val glassSurface: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val dockSelectedPill: Color,
    val segmentTrack: Color,
    val segmentThumb: Color,
)

private val LightPalette = EverthingPalette(
    isDark = false,
    background = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5E5EA),
    hairline = Color(0x14000000),
    textPrimary = Color(0xFF1C1C1E),
    textSecondary = Color(0xFF6E6E73),
    textTertiary = Color(0xFF9A9AA0),
    accent = Color(0xFF1C1C1E),
    onAccent = Color(0xFFFFFFFF),
    signal = Color(0xFF007AFF),
    green = Color(0xFF1F7A35),
    greenTint = Color(0x1A1F7A35),
    amber = Color(0xFFB45309),
    amberTint = Color(0x1AB45309),
    red = Color(0xFFFF3B30),
    redTint = Color(0x1AFF3B30),
    glassSurface = Color(0x6EFFFFFF),
    glassBorderTop = Color(0xE6FFFFFF),
    glassBorderBottom = Color(0x4DFFFFFF),
    dockSelectedPill = Color(0x12000000),
    segmentTrack = Color(0x1F767680),
    segmentThumb = Color(0xFFFFFFFF),
)

private val DarkPalette = EverthingPalette(
    isDark = true,
    background = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    secondaryContainer = Color(0xFF2C2C2E),
    hairline = Color(0x1FFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF98989D),
    textTertiary = Color(0xFF6E6E73),
    accent = Color(0xFFE5E5EA),
    onAccent = Color(0xFF121214),
    signal = Color(0xFF0A84FF),
    green = Color(0xFF30D158),
    greenTint = Color(0x2430D158),
    amber = Color(0xFFFF9F0A),
    amberTint = Color(0x24FF9F0A),
    red = Color(0xFFFF453A),
    redTint = Color(0x24FF453A),
    glassSurface = Color(0x522C2C2E),
    glassBorderTop = Color(0x4DFFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    dockSelectedPill = Color(0x24FFFFFF),
    segmentTrack = Color(0xFF121214),
    segmentThumb = Color(0xFF3A3A3C),
)

val LocalEverthingPalette = staticCompositionLocalOf { LightPalette }

object EverthingDimens {
    val ScreenHorizontalPadding = 16.dp
    val CardSpacing = 12.dp
    val SectionSpacing = 14.dp
    val HeroCardRadius = 22.dp
    val ItemCardRadius = 20.dp
    val SheetCardRadius = 18.dp
    val ChipRadius = 10.dp
    val ThumbnailSize = 56.dp
    val ThumbnailRadius = 14.dp
    val DockHeight = 62.dp
}

val EverthingFontFamily: FontFamily = FontFamily.Default

private val EverthingTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = EverthingFontFamily,
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = EverthingFontFamily,
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = EverthingFontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontFamily = EverthingFontFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontFamily = EverthingFontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelMedium = TextStyle(
        fontFamily = EverthingFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun EverthingTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (isDark) DarkPalette else LightPalette
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.secondaryContainer,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairline,
            error = palette.red,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.secondaryContainer,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairline,
            error = palette.red,
        )
    }

    CompositionLocalProvider(LocalEverthingPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EverthingTypography,
        ) {
            CompositionLocalProvider(
                LocalIndication provides IosSubtleIndication,
                LocalTextStyle provides LocalTextStyle.current.copy(
                    fontFamily = EverthingFontFamily,
                ),
                content = content,
            )
        }
    }
}

/**
 * Subtle iOS-like press highlight without harsh Material rectangular ripple splashes.
 */
private object IosSubtleIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode {
        return IosSubtleIndicationNode(interactionSource)
    }

    override fun hashCode(): Int = -1
    override fun equals(other: Any?): Boolean = other === this
}

private class IosSubtleIndicationNode(
    private val interactionSource: InteractionSource,
) : Modifier.Node(), DrawModifierNode {

    private val highlightAlpha = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        launch {
                            highlightAlpha.animateTo(1f, tween(60))
                        }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        launch {
                            highlightAlpha.animateTo(
                                0f,
                                tween(160, easing = EverthingMotion.FastOut),
                            )
                        }
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val alpha = highlightAlpha.value
        if (alpha > 0.001f) {
            drawRect(color = Color.Gray.copy(alpha = 0.08f * alpha))
        }
    }
}
