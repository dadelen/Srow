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
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.R
import com.dalean.everthing.data.model.AppSkin
import com.dalean.everthing.data.model.ThemeMode
import kotlinx.coroutines.launch

@Immutable
data class EverthingPalette(
    val isDark: Boolean,
    val skin: AppSkin = AppSkin.DEFAULT,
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
    val frameBorderOuter: Color = hairline,
    val frameBorderInner: Color = hairline,
    val stampAccent: Color = accent,
    val stampPostmark: Color = hairline,
    val stampBandColors: List<Color> = DefaultStampBands,
) {
    val isVintage: Boolean get() = skin == AppSkin.VINTAGE_STAMP
}

private val DefaultStampBands = listOf(
    Color(0xFF4F647A), // Slate Indigo
    Color(0xFFB35345), // Terracotta Red
    Color(0xFFA68666), // Warm Ochre
    Color(0xFF5D7A67), // Sage Green
)

private val DarkStampBands = listOf(
    Color(0xFF5C748C),
    Color(0xFFBA5D4E),
    Color(0xFFAE8E6E),
    Color(0xFF688A74),
)

private val LightPalette = EverthingPalette(
    isDark = false,
    skin = AppSkin.DEFAULT,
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
    skin = AppSkin.DEFAULT,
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

private val VintageStampLightPalette = EverthingPalette(
    isDark = false,
    skin = AppSkin.VINTAGE_STAMP,
    background = Color(0xFFF3ECE0),
    card = Color(0xFFFAF6EC),
    secondaryContainer = Color(0xFFEDE4D4),
    hairline = Color(0x29685746),
    textPrimary = Color(0xFF2A231D),
    textSecondary = Color(0xFF6D6155),
    textTertiary = Color(0xFF948678),
    accent = Color(0xFF382F28),
    onAccent = Color(0xFFFAF6EC),
    signal = Color(0xFF4F647A),
    green = Color(0xFF4E7359),
    greenTint = Color(0x1F4E7359),
    amber = Color(0xFFB06D2B),
    amberTint = Color(0x1FB06D2B),
    red = Color(0xFFA84639),
    redTint = Color(0x1FA84639),
    glassSurface = Color(0xFFFAF6EC),
    glassBorderTop = Color(0x578C7A66),
    glassBorderBottom = Color(0x428C7A66),
    dockSelectedPill = Color(0x14A84639),
    segmentTrack = Color(0xFFEBE2D1),
    segmentThumb = Color(0xFFFDFBF5),
    frameBorderOuter = Color(0x618A7966),
    frameBorderInner = Color(0x3B8A7966),
    stampAccent = Color(0xFFA24336),
    stampPostmark = Color(0x406D5C4B),
    stampBandColors = DefaultStampBands,
)

private val VintageStampDarkPalette = EverthingPalette(
    isDark = true,
    skin = AppSkin.VINTAGE_STAMP,
    background = Color(0xFF1A1613),
    card = Color(0xFF241F1B),
    secondaryContainer = Color(0xFF312A24),
    hairline = Color(0x2EE3D4BE),
    textPrimary = Color(0xFFF0E7D8),
    textSecondary = Color(0xFFB3A694),
    textTertiary = Color(0xFF837668),
    accent = Color(0xFFE5D7C3),
    onAccent = Color(0xFF1E1915),
    signal = Color(0xFF7B96B0),
    green = Color(0xFF74A081),
    greenTint = Color(0x2674A081),
    amber = Color(0xFFD99A55),
    amberTint = Color(0x26D99A55),
    red = Color(0xFFD16A5B),
    redTint = Color(0x26D16A5B),
    glassSurface = Color(0xFF27211C),
    glassBorderTop = Color(0x47D8C7AE),
    glassBorderBottom = Color(0x29D8C7AE),
    dockSelectedPill = Color(0x24D16A5B),
    segmentTrack = Color(0xFF191512),
    segmentThumb = Color(0xFF362E27),
    frameBorderOuter = Color(0x4FD6C4AC),
    frameBorderInner = Color(0x2ED6C4AC),
    stampAccent = Color(0xFFD16A5B),
    stampPostmark = Color(0x3DD6C4AC),
    stampBandColors = DarkStampBands,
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

@OptIn(ExperimentalTextApi::class)
val VintageSerifFontFamily: FontFamily = FontFamily(
    Font(
        resId = R.font.noto_serif_sc_vf,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.noto_serif_sc_vf,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.noto_serif_sc_vf,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.noto_serif_sc_vf,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

private fun buildEverthingTypography(fontFamily: FontFamily): Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
    ),
)

private val DefaultTypography = buildEverthingTypography(EverthingFontFamily)
private val VintageTypography = buildEverthingTypography(VintageSerifFontFamily)

@Composable
fun EverthingTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appSkin: AppSkin = AppSkin.DEFAULT,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = when (appSkin) {
        AppSkin.DEFAULT -> if (isDark) DarkPalette else LightPalette
        AppSkin.VINTAGE_STAMP -> if (isDark) VintageStampDarkPalette else VintageStampLightPalette
    }
    val activeFontFamily = if (appSkin == AppSkin.VINTAGE_STAMP) VintageSerifFontFamily else EverthingFontFamily
    val activeTypography = if (appSkin == AppSkin.VINTAGE_STAMP) VintageTypography else DefaultTypography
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
            typography = activeTypography,
        ) {
            CompositionLocalProvider(
                LocalIndication provides IosSubtleIndication,
                LocalTextStyle provides LocalTextStyle.current.copy(
                    fontFamily = activeFontFamily,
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
