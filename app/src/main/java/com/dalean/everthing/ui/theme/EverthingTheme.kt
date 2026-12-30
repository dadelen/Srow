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
    Color(0xFF475A66), // Muted Prussian Slate Blue
    Color(0xFF8C534E), // Faded Terracotta Ink Red
    Color(0xFF4C665B), // Muted Sage Pine Green
    Color(0xFF695B5D), // Soft Vintage Taupe Plum
)

private val DarkStampBands = listOf(
    Color(0xFF495F6D), // Deep Prussian Slate Blue (>= 5.8:1 with cream)
    Color(0xFF864E48), // Deep Terracotta Ink Red (>= 6.0:1 with cream)
    Color(0xFF476356), // Deep Sage Pine Green (>= 6.4:1 with cream)
    Color(0xFF635456), // Deep Vintage Taupe Plum (>= 6.8:1 with cream)
)

private val LightPalette = EverthingPalette(
    isDark = false,
    skin = AppSkin.DEFAULT,
    background = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5E5EA),
    hairline = Color(0x14000000),
    textPrimary = Color(0xFF1C1C1E),
    textSecondary = Color(0xFF5C5C62),
    textTertiary = Color(0xFF6E6E73),
    accent = Color(0xFF1C1C1E),
    onAccent = Color(0xFFFFFFFF),
    signal = Color(0xFF0066D6),
    green = Color(0xFF1F7A35),
    greenTint = Color(0x1A1F7A35),
    amber = Color(0xFFB45309),
    amberTint = Color(0x1AB45309),
    red = Color(0xFFCF2A1E),
    redTint = Color(0x1ACF2A1E),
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
    textSecondary = Color(0xFFA6A6AC),
    textTertiary = Color(0xFF86868C),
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
    background = Color(0xFFF4F1EA),
    card = Color(0xFFFCFBF7),
    secondaryContainer = Color(0xFFEBE7DD),
    hairline = Color(0x1F3D3832),
    textPrimary = Color(0xFF1F1D1A),
    textSecondary = Color(0xFF5A554E),
    textTertiary = Color(0xFF716B62),
    accent = Color(0xFF231F1D),
    onAccent = Color(0xFFFCFBF7),
    signal = Color(0xFF2F4858),
    green = Color(0xFF2E5A4C),
    greenTint = Color(0x1A2E5A4C),
    amber = Color(0xFF9A5B25),
    amberTint = Color(0x1A9A5B25),
    red = Color(0xFF9E2A2B),
    redTint = Color(0x1A9E2A2B),
    glassSurface = Color(0xFFFCFBF7),
    glassBorderTop = Color(0x475E584F),
    glassBorderBottom = Color(0x335E584F),
    dockSelectedPill = Color(0xFFEAE6DC),
    segmentTrack = Color(0xFFEAE6DC),
    segmentThumb = Color(0xFFFEFEFC),
    frameBorderOuter = Color(0x525C554C),
    frameBorderInner = Color(0x305C554C),
    stampAccent = Color(0xFF8C534E),
    stampPostmark = Color(0x42575148),
    stampBandColors = DefaultStampBands,
)

private val VintageStampDarkPalette = EverthingPalette(
    isDark = true,
    skin = AppSkin.VINTAGE_STAMP,
    background = Color(0xFF181715),
    card = Color(0xFF22201D),
    secondaryContainer = Color(0xFF2E2B27),
    hairline = Color(0x2AE3DDD2),
    textPrimary = Color(0xFFEFECE6),
    textSecondary = Color(0xFFB5AFA5),
    textTertiary = Color(0xFF8E887E),
    accent = Color(0xFFE6E1D8),
    onAccent = Color(0xFF1B1917),
    signal = Color(0xFF6B8DA6),
    green = Color(0xFF5D9984),
    greenTint = Color(0x265D9984),
    amber = Color(0xFFD69454),
    amberTint = Color(0x26D69454),
    red = Color(0xFFDF6B6B),
    redTint = Color(0x26DF6B6B),
    glassSurface = Color(0xFF24221F),
    glassBorderTop = Color(0x42D6CFC2),
    glassBorderBottom = Color(0x24D6CFC2),
    dockSelectedPill = Color(0xFF33302B),
    segmentTrack = Color(0xFF161513),
    segmentThumb = Color(0xFF33302B),
    frameBorderOuter = Color(0x47D6CFC2),
    frameBorderInner = Color(0x29D6CFC2),
    stampAccent = Color(0xFF864E48),
    stampPostmark = Color(0x52D6CFC2),
    stampBandColors = DarkStampBands,
)

val LocalEverthingPalette = staticCompositionLocalOf { LightPalette }

object EverthingSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp
}

object EverthingDimens {
    val ScreenHorizontalPadding = EverthingSpacing.Lg
    val CardSpacing = EverthingSpacing.Md
    val SectionSpacing = EverthingSpacing.Xl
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
    displaySmall = TextStyle(
        fontFamily = fontFamily,
        fontSize = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleSmall = TextStyle(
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
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontSize = 13.sp,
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
