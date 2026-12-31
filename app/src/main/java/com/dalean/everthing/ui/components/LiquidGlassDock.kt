package com.dalean.everthing.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
) {
    ASSETS("物品", IosIcons.TabAssets, IosIcons.TabAssetsActive),
    WISHLIST("心愿", IosIcons.TabWishlist, IosIcons.TabWishlistActive),
    TRENDS("趋势", IosIcons.TabTrends, IosIcons.TabTrendsActive),
    SETTINGS("设置", IosIcons.TabSettings, IosIcons.TabSettingsActive),
}

@Composable
fun LiquidGlassBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onAddClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    backdropActive: Boolean = true,
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val glassBorder = remember(palette.glassBorderTop, palette.glassBorderBottom) {
        Brush.verticalGradient(
            colors = listOf(palette.glassBorderTop, palette.glassBorderBottom)
        )
    }
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    // Continuous liquid indicator position in [0f .. (tabs.size - 1)]
    val indicatorPos = remember { Animatable(selectedIndex.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex, isDragging, palette.isVintage) {
        if (!isDragging) {
            indicatorPos.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = EverthingMotion.dockSpring(isVintage = palette.isVintage),
            )
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gestureBottom = WindowInsets.systemGestures.asPaddingValues().calculateBottomPadding()
    val dockBottomClearance = maxOf(navBarBottom + 14.dp, gestureBottom + 6.dp)
    val isVintage = palette.isVintage
    val vintageBottomFade = remember(palette.background, isVintage) {
        if (isVintage) {
            Brush.verticalGradient(
                0f to palette.background.copy(alpha = 0f),
                0.38f to palette.background.copy(alpha = 0.72f),
                1f to palette.background.copy(alpha = 0.96f),
            )
        } else {
            null
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (vintageBottomFade != null) {
                    Modifier.background(vintageBottomFade).padding(top = 14.dp)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = EverthingDimens.ScreenHorizontalPadding)
            .padding(bottom = dockBottomClearance),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left 4-Tab Floating Pill Dock (Vintage warm paper without liquid glass, or Default Liquid Glass)
        val baseDockModifier = Modifier
            .weight(1f)
            .height(EverthingDimens.DockHeight)
            .shadow(
                elevation = if (isVintage) (if (palette.isDark) 6.dp else 4.dp) else if (palette.isDark) 12.dp else 10.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (isVintage) 0.06f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (isVintage) 0.09f else 0.12f),
            )
        val dockModifier = when {
            isVintage -> {
                baseDockModifier
                    .clip(CircleShape)
                    .background(palette.card)
                    .border(width = 0.75.dp, color = palette.frameBorderOuter.copy(alpha = 0.72f), shape = CircleShape)
            }
            backdropActive -> {
                baseDockModifier
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { CircleShape },
                        effects = {
                            vibrancy()
                            blur(16.dp.toPx())
                            lens(10.dp.toPx(), 24.dp.toPx())
                        },
                        onDrawSurface = {
                            drawRect(palette.glassSurface)
                        },
                    )
                    .border(width = 0.75.dp, brush = glassBorder, shape = CircleShape)
            }
            else -> {
                baseDockModifier
                    .clip(CircleShape)
                    .background(palette.card.copy(alpha = 0.95f))
                    .border(width = 0.75.dp, brush = glassBorder, shape = CircleShape)
            }
        }

        BoxWithConstraints(
            modifier = dockModifier
                .padding(horizontal = 5.dp, vertical = 5.dp)
                .systemGestureExclusion()
                .pointerInput(tabs) {
                    var lastHapticIdx = selectedIndex
                    val cancelAboveY = -28.dp.toPx()
                    detectStrictHorizontalScrub(
                        cancelAboveYPx = cancelAboveY,
                        onDragStart = { offset ->
                            isDragging = true
                            val slotPx = size.width.toFloat() / tabs.size
                            val pos = ((offset.x / slotPx) - 0.5f).coerceIn(0f, tabs.lastIndex.toFloat())
                            scope.launch { indicatorPos.snapTo(pos) }
                            val idx = pos.roundToInt().coerceIn(0, tabs.lastIndex)
                            lastHapticIdx = idx
                            if (tabs[idx] != selectedTab) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tabs[idx])
                            }
                        },
                        onHorizontalDrag = { pos ->
                            val slotPx = size.width.toFloat() / tabs.size
                            // Allow subtle rubber-band overscroll at edges (-0.12 .. lastIndex + 0.12)
                            val rawPos = (pos.x / slotPx) - 0.5f
                            val clampedPos = when {
                                rawPos < 0f -> rawPos * 0.25f
                                rawPos > tabs.lastIndex -> tabs.lastIndex + (rawPos - tabs.lastIndex) * 0.25f
                                else -> rawPos
                            }.coerceIn(-0.14f, tabs.lastIndex + 0.14f)
                            scope.launch { indicatorPos.snapTo(clampedPos) }

                            val nearestIdx = clampedPos.roundToInt().coerceIn(0, tabs.lastIndex)
                            if (nearestIdx != lastHapticIdx) {
                                lastHapticIdx = nearestIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tabs[nearestIdx])
                            }
                        },
                        onDragEnd = {
                            isDragging = false
                            val targetIdx = indicatorPos.value.roundToInt().coerceIn(0, tabs.lastIndex)
                            onSelectTab(tabs[targetIdx])
                            scope.launch {
                                indicatorPos.animateTo(
                                    targetValue = targetIdx.toFloat(),
                                    animationSpec = EverthingMotion.dockSpring(isVintage = palette.isVintage),
                                )
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            scope.launch {
                                indicatorPos.animateTo(
                                    targetValue = selectedIndex.toFloat(),
                                    animationSpec = EverthingMotion.dockSpring(isVintage = palette.isVintage),
                                )
                            }
                        },
                    )
                },
        ) {
            val tabWidth = maxWidth / tabs.size
            val slotWidthPx = constraints.maxWidth.toFloat() / tabs.size

            val dragLiftScaleState = animateFloatAsState(
                targetValue = if (isDragging) (if (palette.isVintage) 1.03f else 1.06f) else 1f,
                animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
                label = "dropletLift",
            )

            val dropletGloss = remember(palette.isDark) {
                Brush.verticalGradient(
                    colors = if (palette.isDark) {
                        listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.08f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.52f), Color.White.copy(alpha = 0.16f))
                    }
                )
            }
            val dropletBorder = remember(palette.isDark) {
                Brush.verticalGradient(
                    colors = if (palette.isDark) {
                        listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.10f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.10f))
                    }
                )
            }

            // Continuous sliding capsule (subtle warm tint in vintage skin, liquid droplet in default skin)
            Box(
                modifier = Modifier
                    .offset { IntOffset((indicatorPos.value * slotWidthPx).roundToInt(), 0) }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val travelDelta = abs(indicatorPos.value - selectedIndex.toFloat()).coerceIn(0f, 1f)
                        val dragLiftScale = dragLiftScaleState.value
                        scaleX = dragLiftScale * (1f + travelDelta * 0.12f)
                        scaleY = dragLiftScale * (1f - travelDelta * 0.05f)
                    }
                    .clip(CircleShape)
                    .background(palette.dockSelectedPill)
                    .then(
                        if (isVintage) {
                            Modifier
                        } else {
                            Modifier
                                .background(dropletGloss)
                                .border(width = 0.75.dp, brush = dropletBorder, shape = CircleShape)
                        }
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    LiquidGlassDockTab(
                        tab = tab,
                        selected = tab == selectedTab,
                        activeColor = palette.textPrimary,
                        inactiveColor = palette.textSecondary,
                        onClick = {
                            if (tab != selectedTab) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }

        // Right Parallel Standalone Circular Liquid Glass "+" Button (isolated recomposition scope)
        LiquidGlassAddFab(
            backdrop = backdrop,
            backdropActive = backdropActive,
            onClick = {
                Haptics.click(view)
                onAddClick()
            },
        )
    }
}

@Composable
private fun LiquidGlassDockTab(
    tab: MainTab,
    selected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) activeColor else inactiveColor,
        animationSpec = EverthingMotion.effectsTween(160),
        label = "dockTabColor",
    )
    val iconScaleState = animateFloatAsState(
        targetValue = if (selected) 1.07f else 1f,
        animationSpec = EverthingMotion.snappySpring(),
        label = "dockIconScale",
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.icon,
                contentDescription = tab.label,
                tint = contentColor,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer {
                        val s = iconScaleState.value
                        scaleX = s
                        scaleY = s
                    },
            )
            Text(
                text = tab.label,
                color = contentColor,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                lineHeight = 13.sp,
            )
        }
    }
}

@Composable
private fun LiquidGlassAddFab(
    backdrop: Backdrop,
    backdropActive: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val isVintage = palette.isVintage
    val fabInteraction = remember { MutableInteractionSource() }
    val fabPressed by fabInteraction.collectIsPressedAsState()
    val fabScaleState = animateFloatAsState(
        targetValue = if (fabPressed) 0.91f else 1f,
        animationSpec = EverthingMotion.snappySpring(),
        label = "fabScale",
    )

    val baseFabModifier = Modifier
        .size(EverthingDimens.DockHeight)
        .graphicsLayer {
            val s = fabScaleState.value
            scaleX = s
            scaleY = s
        }
        .shadow(
            elevation = if (isVintage) (if (palette.isDark) 6.dp else 4.dp) else if (palette.isDark) 12.dp else 10.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = if (isVintage) 0.06f else 0.08f),
            spotColor = Color.Black.copy(alpha = if (isVintage) 0.10f else 0.12f),
        )
    val blackGlassSurface = if (palette.isDark) Color(0xD91A1A1D) else Color(0xDB0E0E10)
    val blackGlassGloss = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.03f),
                Color.Transparent,
            )
        )
    }
    val blackGlassBorder = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.08f),
            )
        )
    }
    val fabModifier = when {
        isVintage -> {
            val terracottaFill = palette.stampAccent
            val ringInk = Color(0xFFFCFBF7).copy(alpha = 0.42f)
            baseFabModifier
                .clip(CircleShape)
                .background(terracottaFill)
                .drawBehind {
                    val r = size.minDimension / 2f
                    drawCircle(
                        color = ringInk,
                        radius = r - 4.2.dp.toPx(),
                        style = Stroke(width = 0.9.dp.toPx()),
                    )
                }
        }
        backdropActive -> {
            baseFabModifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        vibrancy()
                        blur(16.dp.toPx())
                        lens(10.dp.toPx(), 24.dp.toPx())
                    },
                    onDrawSurface = {
                        drawRect(blackGlassSurface)
                    },
                )
                .clip(CircleShape)
                .background(blackGlassGloss)
                .border(width = 0.75.dp, brush = blackGlassBorder, shape = CircleShape)
        }
        else -> {
            baseFabModifier
                .clip(CircleShape)
                .background(Color(0xFF141416))
                .background(blackGlassGloss)
                .border(width = 0.75.dp, brush = blackGlassBorder, shape = CircleShape)
        }
    }.clickable(
        interactionSource = fabInteraction,
        indication = null,
        onClick = onClick,
    )

    Box(
        modifier = fabModifier,
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = IosIcons.Add,
            contentDescription = "添加",
            tint = if (isVintage) Color(0xFFFCFBF7) else Color.White,
            modifier = Modifier.size(26.dp),
        )
    }
}
