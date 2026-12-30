package com.dalean.everthing.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import com.dalean.everthing.ui.theme.iosPressScale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

val IosSheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)

@Composable
fun IosSheetHandle() {
    val palette = LocalEverthingPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(palette.textTertiary.copy(alpha = 0.45f))
        )
    }
}

typealias SheetDismissAction = (afterHide: () -> Unit) -> Unit

val LocalIosSheetDismiss = staticCompositionLocalOf<SheetDismissAction?> { null }

@Composable
fun IosModalSheet(
    onDismissRequest: () -> Unit,
    containerColor: Color = LocalEverthingPalette.current.background,
    shape: Shape = IosSheetShape,
    showDragHandle: Boolean = true,
    dismissOnScrimClick: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val currentDismissOnScrimClick by rememberUpdatedState(dismissOnScrimClick)

    val openProgress = remember { Animatable(0f) }
    val dragOffsetPx = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }
    var dismissing by remember { mutableStateOf(false) }
    var hideImeAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val maxOverdragPx = remember(density) { with(density) { 22.dp.toPx() } }
    val dismissThresholdMaxPx = remember(density) { with(density) { 130.dp.toPx() } }
    val dismissVelocityPx = remember(density) { with(density) { 1000.dp.toPx() } }
    val predictiveMaxOffsetPx = remember(density) { with(density) { 80.dp.toPx() } }

    val isVintageNow by rememberUpdatedState(palette.isVintage)

    LaunchedEffect(sheetHeightPx > 0f) {
        if (sheetHeightPx > 0f && !dismissing) {
            openProgress.animateTo(
                targetValue = 1f,
                animationSpec = EverthingMotion.sheetSpring(
                    isVintage = isVintageNow,
                    visibilityThreshold = 0.001f,
                ),
            )
        }
    }

    fun dismissInternal(velocityY: Float = 0f, afterHide: () -> Unit) {
        if (!dismissing) {
            dismissing = true
            hideImeAction?.invoke()
            scope.launch {
                val targetHeight = if (sheetHeightPx > 0f) sheetHeightPx else 1200f
                if (dragOffsetPx.value > 20f || velocityY > 0f) {
                    dragOffsetPx.animateTo(
                        targetValue = targetHeight,
                        initialVelocity = velocityY.coerceAtLeast(0f),
                        animationSpec = EverthingMotion.sheetSpring(
                            isVintage = isVintageNow,
                            visibilityThreshold = 0.5f,
                        ),
                    )
                } else {
                    openProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = EverthingMotion.sheetSpring(
                            isVintage = isVintageNow,
                            visibilityThreshold = 0.001f,
                        ),
                    )
                }
            }.invokeOnCompletion {
                afterHide()
            }
        }
    }

    val dismissWithAnimation: SheetDismissAction = remember {
        { afterHide -> dismissInternal(velocityY = 0f, afterHide = afterHide) }
    }

    fun settleDrag(velocityY: Float) {
        if (dismissing) return
        val h = if (sheetHeightPx > 0f) sheetHeightPx else 600f
        val threshold = min(h * 0.28f, dismissThresholdMaxPx)
        val shouldDismiss = dragOffsetPx.value > threshold ||
            (velocityY > dismissVelocityPx && dragOffsetPx.value >= -2f)
        if (shouldDismiss) {
            dismissInternal(velocityY = velocityY, afterHide = currentOnDismiss)
        } else {
            scope.launch {
                dragOffsetPx.animateTo(
                    targetValue = 0f,
                    initialVelocity = velocityY,
                    animationSpec = EverthingMotion.sheetSpring(isVintage = isVintageNow),
                )
            }
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (dismissing) return Offset.Zero
                val currentOffset = dragOffsetPx.value
                if (currentOffset > 0f && available.y < 0f) {
                    val consumedY = maxOf(available.y, -currentOffset)
                    scope.launch {
                        dragOffsetPx.snapTo((currentOffset + consumedY).coerceAtLeast(0f))
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (dismissing) return Offset.Zero
                if (available.y > 0f) {
                    val next = dragOffsetPx.value + available.y
                    scope.launch { dragOffsetPx.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!dismissing && dragOffsetPx.value > 0f) {
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!dismissing && dragOffsetPx.value > 0f) {
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val draggableState = rememberDraggableState { delta ->
        if (dismissing) return@rememberDraggableState
        val current = dragOffsetPx.value
        val next = when {
            current + delta < 0f -> (current + delta * 0.18f).coerceAtLeast(-maxOverdragPx)
            else -> current + delta
        }
        scope.launch { dragOffsetPx.snapTo(next) }
    }

    Dialog(
        onDismissRequest = { dismissWithAnimation(currentOnDismiss) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        val view = LocalView.current
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        DisposableEffect(focusManager, keyboardController) {
            hideImeAction = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            }
            onDispose { hideImeAction = null }
        }
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                window.setWindowAnimations(0)
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                @Suppress("DEPRECATION")
                window.clearFlags(
                    WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                        WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
                )
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                window.setDimAmount(0f)
                window.setBackgroundDrawableResource(android.R.color.transparent)
                @Suppress("DEPRECATION")
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isStatusBarContrastEnforced = false
                    window.isNavigationBarContrastEnforced = false
                }
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                )
                window.attributes = window.attributes.apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        fitInsetsTypes = 0
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                window.setSoftInputMode(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                    } else {
                        @Suppress("DEPRECATION")
                        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    }
                )
            }
            onDispose {}
        }
        LaunchedEffect(view, palette.isDark) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !palette.isDark
                isAppearanceLightNavigationBars = !palette.isDark
            }
        }

        PredictiveBackHandler(enabled = !dismissing) { progress ->
            try {
                progress.collect { backEvent ->
                    dragOffsetPx.snapTo(backEvent.progress * predictiveMaxOffsetPx)
                }
                dismissWithAnimation(currentOnDismiss)
            } catch (_: CancellationException) {
                dragOffsetPx.animateTo(0f, animationSpec = EverthingMotion.sheetSpring())
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Scrim drawn strictly in draw phase (zero recomposition)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val h = if (sheetHeightPx > 0f) sheetHeightPx else size.height
                        val dragFrac = if (h > 0f) (dragOffsetPx.value / h).coerceIn(0f, 1f) else 0f
                        val effectiveOpen = (openProgress.value * (1f - dragFrac)).coerceIn(0f, 1f)
                        if (effectiveOpen > 0.001f) {
                            drawRect(Color.Black.copy(alpha = 0.38f * effectiveOpen))
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (currentDismissOnScrimClick) {
                            dismissWithAnimation(currentOnDismiss)
                        } else {
                            hideImeAction?.invoke()
                        }
                    },
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                    .graphicsLayer {
                        val h = size.height
                        alpha = if (h <= 0f) 0f else 1f
                        translationY = ((1f - openProgress.value) * h + dragOffsetPx.value)
                            .coerceAtLeast(-maxOverdragPx)
                    }
                    .nestedScroll(nestedScrollConnection)
                    .draggable(
                        state = draggableState,
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity -> settleDrag(velocity) },
                    )
                    .clip(shape)
                    .then(
                        if (palette.isVintage && containerColor == palette.background) {
                            Modifier.vintagePaperBackground()
                        } else {
                            Modifier.background(containerColor)
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { /* Consume taps inside sheet body so scrim doesn't dismiss */ },
            ) {
                CompositionLocalProvider(LocalIosSheetDismiss provides dismissWithAnimation) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (showDragHandle) {
                            IosSheetHandle()
                        }
                        content()
                    }
                }
            }
        }
    }
}

enum class ToastTone { SUCCESS, ERROR, INFO }

data class IosSnackbarVisuals(
    override val message: String,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
    val tone: ToastTone = ToastTone.SUCCESS,
) : SnackbarVisuals

suspend fun SnackbarHostState.showIosToast(
    message: String,
    tone: ToastTone = ToastTone.SUCCESS,
    actionLabel: String? = null,
    duration: SnackbarDuration = SnackbarDuration.Short,
): SnackbarResult = showSnackbar(
    IosSnackbarVisuals(
        message = message,
        actionLabel = actionLabel,
        duration = duration,
        tone = tone,
    )
)

@Composable
fun IosToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val accessibilityManager = LocalAccessibilityManager.current
    val currentData = hostState.currentSnackbarData
    var lastData by remember { mutableStateOf<SnackbarData?>(null) }
    if (currentData != null) {
        lastData = currentData
    }

    LaunchedEffect(currentData) {
        if (currentData != null) {
            val baseMs = when (currentData.visuals.duration) {
                SnackbarDuration.Short -> if (currentData.visuals.actionLabel != null) 3400L else 2400L
                SnackbarDuration.Long -> 5000L
                SnackbarDuration.Indefinite -> Long.MAX_VALUE
            }
            val timeout = accessibilityManager?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = baseMs,
                containsIcons = true,
                containsText = true,
                containsControls = currentData.visuals.actionLabel != null,
            ) ?: baseMs
            if (timeout < Long.MAX_VALUE) {
                delay(timeout)
                currentData.dismiss()
            }
        }
    }

    Box(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 10.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = currentData != null,
            enter = slideInVertically(EverthingMotion.snappySpring(isVintage = palette.isVintage)) { -it - 24 } +
                scaleIn(EverthingMotion.snappySpring(isVintage = palette.isVintage), initialScale = 0.95f) +
                fadeIn(EverthingMotion.microTween()),
            exit = slideOutVertically(EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST)) { -it - 24 } +
                scaleOut(EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST), targetScale = 0.96f) +
                fadeOut(EverthingMotion.microTween()),
        ) {
            val data = currentData ?: lastData ?: return@AnimatedVisibility
            val pillBg = if (palette.isDark) Color(0xFF2C2C2E) else Color(0xFF1C1C1E)
            val pillText = Color(0xFFF2F2F7)
            var dragUpSum by remember(data) { mutableFloatStateOf(0f) }
            val resolvedTone = (data.visuals as? IosSnackbarVisuals)?.tone ?: run {
                val msg = data.visuals.message
                if (
                    msg.contains("失败") ||
                    msg.contains("无法") ||
                    msg.contains("未授予") ||
                    msg.contains("错误")
                ) {
                    ToastTone.ERROR
                } else {
                    ToastTone.SUCCESS
                }
            }
            val (statusIcon, statusTint) = when (resolvedTone) {
                ToastTone.SUCCESS -> IosIcons.CheckCircle to palette.green
                ToastTone.ERROR -> IosIcons.WarningCircle to palette.red
                ToastTone.INFO -> IosIcons.Info to palette.amber
            }
            val iconPopScale = remember(data) { Animatable(0.6f) }
            LaunchedEffect(data) {
                iconPopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
                )
            }

            Row(
                modifier = Modifier
                    .pointerInput(data) {
                        detectVerticalDragGestures(
                            onDragStart = { dragUpSum = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragUpSum += dragAmount
                                if (dragUpSum < -24.dp.toPx()) {
                                    data.dismiss()
                                }
                            },
                        )
                    }
                    .shadow(
                        elevation = 14.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.16f),
                        spotColor = Color.Black.copy(alpha = 0.22f),
                    )
                    .clip(CircleShape)
                    .background(pillBg)
                    .then(
                        if (palette.isDark) {
                            Modifier.border(0.5.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusTint,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            val s = iconPopScale.value
                            scaleX = s
                            scaleY = s
                        },
                )
                Text(
                    text = data.visuals.message,
                    color = pillText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
                val actionLabel = data.visuals.actionLabel
                if (!actionLabel.isNullOrBlank()) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { data.performAction() }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = actionLabel,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var isDragging by remember { mutableStateOf(false) }

    val currentChecked by rememberUpdatedState(checked)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)

    val trackWidth = 51.dp
    val trackHeight = 31.dp
    val trackPadding = 2.dp
    val thumbHeight = 27.dp
    val thumbWidth by animateDpAsState(
        targetValue = if (pressed || isDragging) 32.dp else 27.dp,
        animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
        label = "iosSwitchThumbWidth",
    )

    val thumbProgressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = EverthingMotion.segmentSpring(isVintage = palette.isVintage),
        label = "iosSwitchProgress",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.green else palette.secondaryContainer,
        animationSpec = EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST),
        label = "iosSwitchTrackColor",
    )
    val thumbColor = if (checked) Color.White else palette.card
    val borderAlphaState = animateFloatAsState(
        targetValue = if (checked) 0f else 1f,
        animationSpec = EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST),
        label = "iosSwitchBorderAlpha",
    )

    val trackWidthPx = with(density) { trackWidth.toPx() }
    val trackPaddingPx = with(density) { trackPadding.toPx() }
    val thumbWidthPx = with(density) { thumbWidth.toPx() }

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
            }
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = 0.5.dp,
                color = palette.hairline.copy(alpha = palette.hairline.alpha * borderAlphaState.value),
                shape = CircleShape,
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                var toggledDuringDrag = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        toggledDuringDrag = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (toggledDuringDrag) return@detectHorizontalDragGestures
                        if (dragAmount > 8f && !currentChecked) {
                            toggledDuringDrag = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnCheckedChange(true)
                        } else if (dragAmount < -8f && currentChecked) {
                            toggledDuringDrag = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnCheckedChange(false)
                        } else if (change.position.x > size.width * 0.55f && !currentChecked) {
                            toggledDuringDrag = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnCheckedChange(true)
                        } else if (change.position.x < size.width * 0.45f && currentChecked) {
                            toggledDuringDrag = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnCheckedChange(false)
                        }
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                )
            }
            .padding(trackPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset {
                    val maxTravelPx = (trackWidthPx - trackPaddingPx * 2f - thumbWidthPx).coerceAtLeast(0f)
                    IntOffset((maxTravelPx * thumbProgressState.value).roundToInt(), 0)
                }
                .size(width = thumbWidth, height = thumbHeight)
                .shadow(
                    elevation = 2.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.20f),
                )
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

@Composable
fun IosCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = EverthingDimens.ItemCardRadius,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val effectiveRadius = if (palette.isVintage) minOf(cornerRadius, 12.dp) else cornerRadius
    val shape = RoundedCornerShape(effectiveRadius)
    val surfaceModifier = if (palette.isVintage) {
        Modifier
            .vintageArchivalCardSurface(
                cardColor = palette.card,
                outerBorderColor = palette.frameBorderOuter,
                innerBorderColor = palette.frameBorderInner,
                isDark = palette.isDark,
                cornerRadius = effectiveRadius,
            )
            .clip(shape)
    } else {
        val cardShadow = if (palette.isDark) {
            Modifier
        } else {
            Modifier.shadow(
                elevation = 2.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.04f),
                spotColor = Color.Black.copy(alpha = 0.05f),
            )
        }
        cardShadow
            .clip(shape)
            .background(palette.card)
    }
    val pressModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val pressTarget = if (palette.isVintage) 0.99f else 0.985f
        val pressScale by animateFloatAsState(
            targetValue = if (pressed) pressTarget else 1f,
            animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
            label = "cardPressScale",
        )
        Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(surfaceModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
    } else {
        surfaceModifier
    }

    val effectivePadding = if (palette.isVintage && contentPadding == PaddingValues(0.dp)) {
        PaddingValues(5.dp)
    } else {
        contentPadding
    }
    Column(
        modifier = modifier.then(pressModifier).padding(effectivePadding),
        content = content,
    )
}

@Composable
fun IosGroupedDivider(modifier: Modifier = Modifier) {
    val palette = LocalEverthingPalette.current
    if (!palette.isVintage) {
        HorizontalDivider(
            modifier = modifier.padding(start = 16.dp),
            thickness = 0.5.dp,
            color = palette.hairline,
        )
    } else {
        val inkColor = palette.hairline
        val breakColor = palette.card.copy(alpha = 0.34f)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp)
                .height(0.8.dp)
                .drawWithCache {
                    val strokeW = 0.7.dp.toPx()
                    val breakEffect = PathEffect.dashPathEffect(
                        floatArrayOf(1.0.dp.toPx(), 13.dp.toPx(), 0.8.dp.toPx(), 21.dp.toPx()),
                        3.dp.toPx(),
                    )
                    onDrawBehind {
                        val y = size.height * 0.5f
                        drawLine(
                            color = inkColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = strokeW,
                        )
                        drawLine(
                            color = breakColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = strokeW,
                            pathEffect = breakEffect,
                        )
                    }
                },
        )
    }
}

@Composable
fun IosFormInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    required: Boolean = false,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = if (isError) palette.red else palette.textPrimary,
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 15.sp,
                    color = if (isError) palette.red.copy(alpha = 0.75f) else palette.textSecondary.copy(alpha = 0.65f),
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                keyboardOptions = keyboardOptions,
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 15.sp,
                    color = palette.textPrimary,
                    textAlign = TextAlign.End,
                    fontFeatureSettings = "tnum",
                ),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

enum class RowAccessory {
    CHEVRON,
    PICKER,
    NONE,
}

@Composable
fun IosValueRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
    accessory: RowAccessory = if (showChevron) RowAccessory.CHEVRON else RowAccessory.NONE,
    valueColor: Color = LocalEverthingPalette.current.textSecondary,
    singleLineValue: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = if (singleLineValue) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = palette.textPrimary,
            maxLines = 1,
            softWrap = false,
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = if (singleLineValue) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
        ) {
            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    fontSize = 15.sp,
                    color = valueColor,
                    maxLines = if (singleLineValue) 1 else Int.MAX_VALUE,
                    overflow = if (singleLineValue) TextOverflow.Ellipsis else TextOverflow.Clip,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            when (accessory) {
                RowAccessory.CHEVRON -> {
                    Icon(
                        imageVector = IosIcons.ChevronRight,
                        contentDescription = null,
                        tint = palette.textTertiary.copy(alpha = 0.72f),
                        modifier = Modifier.size(14.dp),
                    )
                }
                RowAccessory.PICKER -> {
                    Icon(
                        imageVector = IosIcons.CaretUpDown,
                        contentDescription = null,
                        tint = palette.textTertiary.copy(alpha = 0.75f),
                        modifier = Modifier.size(14.dp),
                    )
                }
                RowAccessory.NONE -> Unit
            }
        }
    }
}

@Composable
fun ItemThumbnail(
    imageFile: File?,
    iconKey: String?,
    fallbackText: String? = null,
    showBackground: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = EverthingDimens.ThumbnailSize,
    cornerRadius: Dp = EverthingDimens.ThumbnailRadius,
) {
    val palette = LocalEverthingPalette.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    val model: Any = if (imageFile != null) {
        imageFile
    } else {
        ItemIconCatalog.assetUriFor(iconKey)
    }
    val request = remember(model) {
        ImageRequest.Builder(context)
            .data(model)
            .crossfade(160)
            .build()
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(if (showBackground) Modifier.background(palette.secondaryContainer) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = request,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showBackground) 4.dp else 0.dp),
            contentScale = ContentScale.Fit,
            colorFilter = vintageImageColorFilter(palette),
        )
    }
}

@Composable
fun MoneyText(
    amount: String,
    suffix: String? = null,
    amountSize: TextUnit = 26.sp,
    symbolSize: TextUnit = 15.sp,
    suffixSize: TextUnit = 11.sp,
    color: Color = LocalEverthingPalette.current.textPrimary,
    suffixColor: Color = LocalEverthingPalette.current.textSecondary,
    fontWeight: FontWeight = FontWeight.SemiBold,
    minScale: Float = 0.62f,
    modifier: Modifier = Modifier,
) {
    val localTextStyle = LocalTextStyle.current
    val textMeasurer = rememberTextMeasurer()
    val isNegative = amount.startsWith("-")
    val cleanAmount = amount.removePrefix("-")
    val dotIdx = if (!cleanAmount.endsWith("万") && !cleanAmount.endsWith("亿")) {
        cleanAmount.indexOf('.')
    } else {
        -1
    }
    val intPart = if (dotIdx >= 0) cleanAmount.substring(0, dotIdx) else cleanAmount
    val fracPart = if (dotIdx >= 0) cleanAmount.substring(dotIdx) else ""
    val amountLetterSpacing = when {
        amountSize.value >= 28f -> (-0.5).sp
        amountSize.value >= 18f -> (-0.2).sp
        else -> 0.sp
    }

    fun buildText(scale: Float) = buildAnnotatedString {
        if (isNegative) {
            withStyle(SpanStyle(fontSize = amountSize * scale, fontWeight = fontWeight, color = color)) {
                append("-")
            }
        }
        withStyle(
            SpanStyle(
                fontSize = symbolSize * scale,
                fontWeight = FontWeight.Medium,
                color = color.copy(alpha = 0.72f),
            )
        ) {
            append("¥")
        }
        withStyle(
            SpanStyle(
                fontSize = amountSize * scale,
                fontWeight = fontWeight,
                color = color,
                letterSpacing = amountLetterSpacing * scale,
                fontFeatureSettings = "tnum",
            )
        ) {
            append(intPart)
        }
        if (fracPart.isNotEmpty()) {
            withStyle(
                SpanStyle(
                    fontSize = (amountSize * 0.86f) * scale,
                    fontWeight = fontWeight,
                    color = color,
                    fontFeatureSettings = "tnum",
                )
            ) {
                append(fracPart)
            }
        }
        if (!suffix.isNullOrEmpty()) {
            withStyle(
                SpanStyle(
                    fontSize = suffixSize * scale,
                    fontWeight = FontWeight.Normal,
                    color = suffixColor,
                )
            ) {
                append(suffix)
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val baseText = remember(amount, suffix, amountSize, symbolSize, suffixSize, color, suffixColor, fontWeight) {
            buildText(1f)
        }
        val maxWidthPx = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
        val scale = remember(baseText, maxWidthPx, minScale, localTextStyle.fontFamily) {
            if (maxWidthPx > 0) {
                val measuredWidth = textMeasurer.measure(
                    text = baseText,
                    style = localTextStyle,
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(),
                ).size.width
                if (measuredWidth > maxWidthPx && measuredWidth > 0) {
                    (maxWidthPx.toFloat() / measuredWidth.toFloat() * 0.96f).coerceIn(minScale, 1f)
                } else {
                    1f
                }
            } else {
                1f
            }
        }
        val displayText = remember(scale, baseText) {
            if (scale == 1f) baseText else buildText(scale)
        }

        Text(
            text = displayText,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private val DisplayNumberRegex = Regex("""(-?\d[\d,]*(?:\.\d+)?)\s*([万亿])?""")
private val RollingTextSplitRegex = Regex("""^(.*?)(-?)(\d[\d,]*)(?:\.(\d+))?(.*)$""")

private class RollingDirectionRef(var lastValue: Double)

private fun parseDisplayNumber(text: String): Double? {
    val match = DisplayNumberRegex.find(text) ?: return null
    val raw = match.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
    return when (match.groupValues[2]) {
        "万" -> raw * 10_000.0
        "亿" -> raw * 100_000_000.0
        else -> raw
    }
}

@Composable
private fun rememberRollingDirection(numericValue: Double?): Boolean {
    val resolved = numericValue ?: 0.0
    val ref = remember { RollingDirectionRef(resolved) }
    return remember(resolved) {
        val increasing = resolved >= ref.lastValue
        ref.lastValue = resolved
        increasing
    }
}

@Composable
private fun RollingDigitSlot(
    digit: Char,
    style: TextStyle,
    increasing: Boolean,
    isVintage: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = digit,
        transitionSpec = {
            EverthingMotion.digitRollTransition(
                increasing = increasing,
                isVintage = isVintage,
            )
        },
        modifier = modifier.clipToBounds(),
        label = "rollingDigit",
    ) { targetChar ->
        Text(
            text = targetChar.toString(),
            style = style,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * NumberFlow-inspired rolling currency display with tabular numerals (`tnum`),
 * right-aligned integer place stability, sub-pixel baseline alignment across fonts,
 * and automatic width-fit scaling.
 */
@Composable
fun AnimatedMoneyText(
    amount: String,
    suffix: String? = null,
    numericValue: Double? = null,
    amountSize: TextUnit = 26.sp,
    symbolSize: TextUnit = 15.sp,
    suffixSize: TextUnit = 11.sp,
    color: Color = LocalEverthingPalette.current.textPrimary,
    suffixColor: Color = LocalEverthingPalette.current.textSecondary,
    fontWeight: FontWeight = FontWeight.SemiBold,
    minScale: Float = 0.62f,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val density = LocalDensity.current
    val localTextStyle = LocalTextStyle.current
    val textMeasurer = rememberTextMeasurer()

    val isNegative = amount.startsWith("-")
    val cleanAmount = amount.removePrefix("-")
    val hasMagnitudeUnit = cleanAmount.endsWith("万") || cleanAmount.endsWith("亿")
    val magnitudeUnit = if (hasMagnitudeUnit) cleanAmount.takeLast(1) else ""
    val bodyAmount = if (hasMagnitudeUnit) cleanAmount.dropLast(1) else cleanAmount
    val dotIdx = bodyAmount.indexOf('.')
    val intPart = if (dotIdx >= 0) bodyAmount.substring(0, dotIdx) else bodyAmount
    val fracDigits = if (dotIdx >= 0) bodyAmount.substring(dotIdx + 1) else ""
    val hasDot = dotIdx >= 0
    val shrinkFrac = hasDot && !hasMagnitudeUnit

    val amountLetterSpacing = when {
        amountSize.value >= 28f -> (-0.5).sp
        amountSize.value >= 18f -> (-0.2).sp
        else -> 0.sp
    }

    val resolvedNumeric = numericValue ?: remember(amount) { parseDisplayNumber(amount) }
    val increasing = rememberRollingDirection(resolvedNumeric)

    fun buildMeasureText(scale: Float) = buildAnnotatedString {
        if (isNegative) {
            withStyle(SpanStyle(fontSize = amountSize * scale, fontWeight = fontWeight, color = color)) {
                append("-")
            }
        }
        withStyle(
            SpanStyle(
                fontSize = symbolSize * scale,
                fontWeight = FontWeight.Medium,
                color = color.copy(alpha = 0.72f),
            )
        ) {
            append("¥")
        }
        withStyle(
            SpanStyle(
                fontSize = amountSize * scale,
                fontWeight = fontWeight,
                color = color,
                letterSpacing = amountLetterSpacing * scale,
                fontFeatureSettings = "tnum",
            )
        ) {
            append(intPart)
            if (hasDot && !shrinkFrac) {
                append(".")
                append(fracDigits)
            }
            if (magnitudeUnit.isNotEmpty()) {
                append(magnitudeUnit)
            }
        }
        if (shrinkFrac) {
            withStyle(
                SpanStyle(
                    fontSize = (amountSize * 0.86f) * scale,
                    fontWeight = fontWeight,
                    color = color,
                    fontFeatureSettings = "tnum",
                )
            ) {
                append(".")
                append(fracDigits)
            }
        }
        if (!suffix.isNullOrEmpty()) {
            withStyle(
                SpanStyle(
                    fontSize = suffixSize * scale,
                    fontWeight = FontWeight.Normal,
                    color = suffixColor,
                )
            ) {
                append(suffix)
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val baseText = remember(amount, suffix, amountSize, symbolSize, suffixSize, color, suffixColor, fontWeight) {
            buildMeasureText(1f)
        }
        val maxWidthPx = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
        val scale = remember(baseText, maxWidthPx, minScale, localTextStyle.fontFamily) {
            if (maxWidthPx > 0) {
                val measuredWidth = textMeasurer.measure(
                    text = baseText,
                    style = localTextStyle,
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(),
                ).size.width
                if (measuredWidth > maxWidthPx && measuredWidth > 0) {
                    (maxWidthPx.toFloat() / measuredWidth.toFloat() * 0.96f).coerceIn(minScale, 1f)
                } else {
                    1f
                }
            } else {
                1f
            }
        }

        val intStyle = localTextStyle.copy(
            fontSize = amountSize * scale,
            fontWeight = fontWeight,
            color = color,
            letterSpacing = amountLetterSpacing * scale,
            fontFeatureSettings = "tnum",
        )
        val fracStyle = if (shrinkFrac) {
            localTextStyle.copy(
                fontSize = (amountSize * 0.86f) * scale,
                fontWeight = fontWeight,
                color = color,
                fontFeatureSettings = "tnum",
            )
        } else {
            intStyle
        }
        val symbolStyle = localTextStyle.copy(
            fontSize = symbolSize * scale,
            fontWeight = FontWeight.Medium,
            color = color.copy(alpha = 0.72f),
        )
        val suffixStyle = localTextStyle.copy(
            fontSize = suffixSize * scale,
            fontWeight = FontWeight.Normal,
            color = suffixColor,
        )

        val baselines = remember(intStyle, fracStyle, symbolStyle, suffixStyle, suffix) {
            val intB = textMeasurer.measure("8", style = intStyle, maxLines = 1, softWrap = false).firstBaseline
            val fracB = textMeasurer.measure("8", style = fracStyle, maxLines = 1, softWrap = false).firstBaseline
            val symB = textMeasurer.measure("¥", style = symbolStyle, maxLines = 1, softWrap = false).firstBaseline
            val sufB = if (!suffix.isNullOrEmpty()) {
                textMeasurer.measure(suffix, style = suffixStyle, maxLines = 1, softWrap = false).firstBaseline
            } else {
                0f
            }
            val maxB = maxOf(intB, fracB, symB, sufB)
            floatArrayOf(
                (maxB - intB).coerceAtLeast(0f),
                (maxB - fracB).coerceAtLeast(0f),
                (maxB - symB).coerceAtLeast(0f),
                (maxB - sufB).coerceAtLeast(0f),
            )
        }

        val intTopPad = with(density) { baselines[0].toDp() }
        val fracTopPad = with(density) { baselines[1].toDp() }
        val symbolTopPad = with(density) { baselines[2].toDp() }
        val suffixTopPad = with(density) { baselines[3].toDp() }

        val accessibilityLabel = buildString {
            if (isNegative) append("-")
            append("¥")
            append(cleanAmount)
            if (!suffix.isNullOrEmpty()) append(suffix)
        }

        Row(
            modifier = Modifier
                .animateContentSize(
                    animationSpec = EverthingMotion.spatialSpring(isVintage = palette.isVintage),
                )
                .clearAndSetSemantics { contentDescription = accessibilityLabel },
            verticalAlignment = Alignment.Top,
        ) {
            if (isNegative) {
                Text(
                    text = "-",
                    style = intStyle,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = intTopPad),
                )
            }
            Text(
                text = "¥",
                style = symbolStyle,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(top = symbolTopPad),
            )
            intPart.forEachIndexed { idx, ch ->
                val placeFromRight = intPart.length - 1 - idx
                key("int_$placeFromRight") {
                    if (ch.isDigit()) {
                        RollingDigitSlot(
                            digit = ch,
                            style = intStyle,
                            increasing = increasing,
                            isVintage = palette.isVintage,
                            modifier = Modifier.padding(top = intTopPad),
                        )
                    } else {
                        Text(
                            text = ch.toString(),
                            style = intStyle,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(top = intTopPad),
                        )
                    }
                }
            }
            if (hasDot) {
                Text(
                    text = ".",
                    style = fracStyle,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = fracTopPad),
                )
                fracDigits.forEachIndexed { idx, ch ->
                    key("frac_$idx") {
                        if (ch.isDigit()) {
                            RollingDigitSlot(
                                digit = ch,
                                style = fracStyle,
                                increasing = increasing,
                                isVintage = palette.isVintage,
                                modifier = Modifier.padding(top = fracTopPad),
                            )
                        } else {
                            Text(
                                text = ch.toString(),
                                style = fracStyle,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(top = fracTopPad),
                            )
                        }
                    }
                }
            }
            if (magnitudeUnit.isNotEmpty()) {
                Text(
                    text = magnitudeUnit,
                    style = intStyle,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = intTopPad),
                )
            }
            if (!suffix.isNullOrEmpty()) {
                Text(
                    text = suffix,
                    style = suffixStyle,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = suffixTopPad),
                )
            }
        }
    }
}

/**
 * NumberFlow-inspired rolling counter/metric text for inline formatted strings
 * such as "12次", "¥1,280", or "已解毒省 ¥500".
 */
@Composable
fun RollingNumberText(
    text: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.Normal,
    numericValue: Double? = null,
    autoFit: Boolean = false,
    minScale: Float = 0.62f,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val localTextStyle = LocalTextStyle.current
    val textMeasurer = rememberTextMeasurer()

    val parsed = remember(text) { RollingTextSplitRegex.matchEntire(text) }
    val resolvedNumeric = numericValue ?: remember(text) { parseDisplayNumber(text) }
    val increasing = rememberRollingDirection(resolvedNumeric)

    if (parsed == null) {
        if (autoFit) {
            AutoFitText(
                text = text,
                fontSize = fontSize,
                color = color,
                fontWeight = fontWeight,
                minScale = minScale,
                modifier = modifier,
            )
        } else {
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = fontWeight,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier,
            )
        }
        return
    }

    val prefix = parsed.groupValues[1]
    val sign = parsed.groupValues[2]
    val intPart = parsed.groupValues[3]
    val fracDigits = parsed.groupValues[4]
    val suffix = parsed.groupValues[5]
    val hasDot = fracDigits.isNotEmpty()

    @Composable
    fun RollingRow(effectiveFontSize: TextUnit, rowModifier: Modifier = Modifier) {
        val baseStyle = localTextStyle.copy(
            fontSize = effectiveFontSize,
            fontWeight = fontWeight,
            color = color,
            fontFeatureSettings = "tnum",
        )
        Row(
            modifier = rowModifier
                .animateContentSize(
                    animationSpec = EverthingMotion.spatialSpring(isVintage = palette.isVintage),
                )
                .clearAndSetSemantics { contentDescription = text },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (prefix.isNotEmpty()) {
                Text(text = prefix, style = baseStyle, maxLines = 1, softWrap = false)
            }
            if (sign.isNotEmpty()) {
                Text(text = sign, style = baseStyle, maxLines = 1, softWrap = false)
            }
            intPart.forEachIndexed { idx, ch ->
                val placeFromRight = intPart.length - 1 - idx
                key("r_int_$placeFromRight") {
                    if (ch.isDigit()) {
                        RollingDigitSlot(
                            digit = ch,
                            style = baseStyle,
                            increasing = increasing,
                            isVintage = palette.isVintage,
                        )
                    } else {
                        Text(text = ch.toString(), style = baseStyle, maxLines = 1, softWrap = false)
                    }
                }
            }
            if (hasDot) {
                Text(text = ".", style = baseStyle, maxLines = 1, softWrap = false)
                fracDigits.forEachIndexed { idx, ch ->
                    key("r_frac_$idx") {
                        RollingDigitSlot(
                            digit = ch,
                            style = baseStyle,
                            increasing = increasing,
                            isVintage = palette.isVintage,
                        )
                    }
                }
            }
            if (suffix.isNotEmpty()) {
                Text(text = suffix, style = baseStyle, maxLines = 1, softWrap = false)
            }
        }
    }

    if (autoFit) {
        BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
            val maxWidthPx = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
            val scale = remember(text, fontSize, fontWeight, maxWidthPx, minScale, localTextStyle.fontFamily) {
                if (maxWidthPx > 0) {
                    val measuredWidth = textMeasurer.measure(
                        text = text,
                        style = localTextStyle.copy(
                            fontSize = fontSize,
                            fontWeight = fontWeight,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                        softWrap = false,
                        constraints = Constraints(),
                    ).size.width
                    if (measuredWidth > maxWidthPx && measuredWidth > 0) {
                        (maxWidthPx.toFloat() / measuredWidth.toFloat() * 0.96f).coerceIn(minScale, 1f)
                    } else {
                        1f
                    }
                } else {
                    1f
                }
            }
            RollingRow(effectiveFontSize = fontSize * scale)
        }
    } else {
        RollingRow(effectiveFontSize = fontSize, rowModifier = modifier)
    }
}

/**
 * Magic UI-inspired subtle quick check-in button:
 * Immediately fires [onClick], morphs "+" to a green checkmark briefly,
 * and emits a restrained floating "+1" whisper above the button.
 */
@Composable
fun MicroCheckInButton(
    onClick: () -> Unit,
    buttonSize: Dp = 26.dp,
    touchSize: Dp = 40.dp,
    iconSize: Dp = 15.dp,
    containerColor: Color = LocalEverthingPalette.current.secondaryContainer,
    iconTint: Color = LocalEverthingPalette.current.textPrimary,
    borderColor: Color? = null,
    borderWidth: Dp = 0.9.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    var triggerCount by remember { mutableIntStateOf(0) }
    var confirmed by remember { mutableStateOf(false) }
    val whisperProgress = remember { Animatable(0f) }

    LaunchedEffect(triggerCount) {
        if (triggerCount > 0) {
            confirmed = true
            launch {
                whisperProgress.snapTo(0f)
                whisperProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = if (palette.isVintage) 460 else 520,
                        easing = EverthingMotion.IosEase,
                    ),
                )
            }
            delay(850L)
            confirmed = false
        }
    }

    val confirmBg = palette.green.copy(alpha = if (palette.isDark) 0.24f else 0.14f)
    val animatedBg by animateColorAsState(
        targetValue = if (confirmed) confirmBg else containerColor,
        animationSpec = EverthingMotion.effectsTween(180),
        label = "checkInBg",
    )
    val animatedTint by animateColorAsState(
        targetValue = if (confirmed) palette.green else iconTint,
        animationSpec = EverthingMotion.effectsTween(180),
        label = "checkInTint",
    )
    val animatedBorder = borderColor?.let { baseBorder ->
        animateColorAsState(
            targetValue = if (confirmed) palette.green.copy(alpha = 0.72f) else baseBorder,
            animationSpec = EverthingMotion.effectsTween(180),
            label = "checkInBorder",
        ).value
    }

    val floatDistancePx = remember(density, palette.isVintage) {
        with(density) { (if (palette.isVintage) 9.dp else 13.dp).toPx() }
    }

    Box(
        modifier = modifier
            .size(touchSize)
            .iosPressScale(interactionSource, pressedScale = 0.86f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                triggerCount++
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .background(animatedBg)
                .then(
                    if (animatedBorder != null) {
                        Modifier.border(borderWidth, animatedBorder, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = confirmed,
                transitionSpec = {
                    (scaleIn(
                        initialScale = 0.55f,
                        animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
                    ) + fadeIn(EverthingMotion.effectsTween(140))) togetherWith
                        (scaleOut(
                            targetScale = 0.55f,
                            animationSpec = EverthingMotion.effectsTween(120),
                        ) + fadeOut(EverthingMotion.effectsTween(120)))
                },
                label = "checkInIconMorph",
            ) { isDone ->
                Icon(
                    imageVector = if (isDone) IosIcons.Check else IosIcons.Add,
                    contentDescription = "使用+1",
                    tint = animatedTint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }

        if (triggerCount > 0) {
            Text(
                text = "+1",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = palette.green,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-10).dp)
                    .graphicsLayer {
                        val p = whisperProgress.value
                        val a = when {
                            p <= 0f || p >= 1f -> 0f
                            p < 0.22f -> p / 0.22f
                            else -> 1f - ((p - 0.22f) / 0.78f)
                        }
                        alpha = a
                        translationY = -p * floatDistancePx
                        val s = 0.85f + 0.18f * (1f - abs(p - 0.25f).coerceAtMost(0.5f))
                        scaleX = s
                        scaleY = s
                    },
            )
        }
    }
}

/**
 * Compact "+1" text action pill with brief green checkmark confirmation
 * for detail-screen usage headers.
 */
@Composable
fun MicroCheckInTextAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    var triggerCount by remember { mutableIntStateOf(0) }
    var confirmed by remember { mutableStateOf(false) }

    LaunchedEffect(triggerCount) {
        if (triggerCount > 0) {
            confirmed = true
            delay(850L)
            confirmed = false
        }
    }

    val pillBg by animateColorAsState(
        targetValue = if (confirmed) {
            palette.green.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
        } else {
            Color.Transparent
        },
        animationSpec = EverthingMotion.effectsTween(180),
        label = "detailCheckInBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (confirmed) palette.green else palette.textPrimary,
        animationSpec = EverthingMotion.effectsTween(180),
        label = "detailCheckInFg",
    )

    Row(
        modifier = modifier
            .iosPressScale(interactionSource, pressedScale = 0.90f)
            .clip(RoundedCornerShape(8.dp))
            .background(pillBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                triggerCount++
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        AnimatedVisibility(
            visible = confirmed,
            enter = scaleIn(
                initialScale = 0.5f,
                animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
            ) + fadeIn(EverthingMotion.effectsTween(140)),
            exit = scaleOut(
                targetScale = 0.5f,
                animationSpec = EverthingMotion.effectsTween(120),
            ) + fadeOut(EverthingMotion.effectsTween(120)),
        ) {
            Icon(
                imageVector = IosIcons.Check,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = "+1",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
        )
    }
}

@Composable
fun AutoFitText(
    text: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.Normal,
    minScale: Float = 0.45f,
    textAlign: TextAlign? = null,
    modifier: Modifier = Modifier,
) {
    val localTextStyle = LocalTextStyle.current
    val textMeasurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
        val scale = remember(text, fontSize, fontWeight, maxWidthPx, minScale, localTextStyle.fontFamily) {
            if (maxWidthPx > 0) {
                val measuredWidth = textMeasurer.measure(
                    text = text,
                    style = localTextStyle.copy(fontSize = fontSize, fontWeight = fontWeight),
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(),
                ).size.width
                if (measuredWidth > maxWidthPx && measuredWidth > 0) {
                    (maxWidthPx.toFloat() / measuredWidth.toFloat() * 0.96f).coerceIn(minScale, 1f)
                } else {
                    1f
                }
            } else {
                1f
            }
        }
        Text(
            text = text,
            fontSize = fontSize * scale,
            fontWeight = fontWeight,
            color = color,
            textAlign = textAlign,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun StatusPillBadge(
    text: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

private enum class DatePickerMode { DAY, YEAR, MONTH }

@Composable
fun EpochDayPickerDialog(
    initialEpochDay: Long,
    minEpochDay: Long? = null,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    val today = remember { LocalDate.now() }
    val safeInitialEpoch = remember(initialEpochDay, minEpochDay) {
        if (minEpochDay != null) initialEpochDay.coerceAtLeast(minEpochDay) else initialEpochDay
    }
    var selectedDate by remember(safeInitialEpoch) { mutableStateOf(LocalDate.ofEpochDay(safeInitialEpoch)) }
    var displayedMonth by remember(safeInitialEpoch) { mutableStateOf(YearMonth.from(LocalDate.ofEpochDay(safeInitialEpoch))) }
    var pickerMode by remember { mutableStateOf(DatePickerMode.DAY) }

    val years = remember(today) { ((today.year + 1) downTo (today.year - 25)).toList() }
    val weekHeaders = listOf("一", "二", "三", "四", "五", "六", "日")

    fun selectYearMonth(newYm: YearMonth) {
        displayedMonth = newYm
        val clampedDay = selectedDate.dayOfMonth.coerceAtMost(newYm.lengthOfMonth())
        val candidate = newYm.atDay(clampedDay)
        selectedDate = if (minEpochDay != null && candidate.toEpochDay() < minEpochDay) {
            LocalDate.ofEpochDay(minEpochDay)
        } else {
            candidate
        }
    }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar: 取消 | 日期标题 | 确定
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { dismissAnd(onDismiss) }) {
                    Text("取消", fontSize = 15.sp, color = palette.textSecondary)
                }
                Text(
                    text = "${selectedDate.year}年${selectedDate.monthValue}月${selectedDate.dayOfMonth}日",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                TextButton(
                    onClick = {
                        val epoch = selectedDate.toEpochDay().let { raw ->
                            if (minEpochDay != null) raw.coerceAtLeast(minEpochDay) else raw
                        }
                        dismissAnd { onConfirm(epoch) }
                    }
                ) {
                    Text("确定", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                }
            }

            // Year / Month direct pills + prev/next month arrows
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val yearActive = pickerMode == DatePickerMode.YEAR
                    val yearChevronRot by animateFloatAsState(
                        targetValue = if (yearActive) 90f else 0f,
                        animationSpec = EverthingMotion.snappySpring(),
                        label = "yearChevronRot",
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (yearActive) palette.accent else palette.secondaryContainer)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pickerMode = if (yearActive) DatePickerMode.DAY else DatePickerMode.YEAR
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "${displayedMonth.year}年",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (yearActive) palette.onAccent else palette.textPrimary,
                        )
                        Icon(
                            imageVector = IosIcons.ChevronRight,
                            contentDescription = "选择年份",
                            tint = if (yearActive) palette.onAccent else palette.textSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer { rotationZ = yearChevronRot },
                        )
                    }

                    val monthActive = pickerMode == DatePickerMode.MONTH
                    val monthChevronRot by animateFloatAsState(
                        targetValue = if (monthActive) 90f else 0f,
                        animationSpec = EverthingMotion.snappySpring(),
                        label = "monthChevronRot",
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (monthActive) palette.accent else palette.secondaryContainer)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pickerMode = if (monthActive) DatePickerMode.DAY else DatePickerMode.MONTH
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "${displayedMonth.monthValue}月",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (monthActive) palette.onAccent else palette.textPrimary,
                        )
                        Icon(
                            imageVector = IosIcons.ChevronRight,
                            contentDescription = "选择月份",
                            tint = if (monthActive) palette.onAccent else palette.textSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer { rotationZ = monthChevronRot },
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val todayAllowed = minEpochDay == null || today.toEpochDay() >= minEpochDay
                    if (todayAllowed && (selectedDate != today || displayedMonth != YearMonth.from(today))) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.secondaryContainer)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedDate = today
                                    displayedMonth = YearMonth.from(today)
                                    pickerMode = DatePickerMode.DAY
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "今天",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                    if (pickerMode == DatePickerMode.DAY) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.secondaryContainer)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectYearMonth(displayedMonth.minusMonths(1))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IosIcons.ChevronLeft,
                                contentDescription = "上个月",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.secondaryContainer)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectYearMonth(displayedMonth.plusMonths(1))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IosIcons.ChevronLeft,
                                contentDescription = "下个月",
                                tint = palette.textPrimary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = 180f },
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = Pair(pickerMode, displayedMonth),
                transitionSpec = {
                    val (fromMode, fromYm) = initialState
                    val (toMode, toYm) = targetState
                    val slide = tween<IntOffset>(220, easing = EverthingMotion.IosEase)
                    if (fromMode == DatePickerMode.DAY && toMode == DatePickerMode.DAY && fromYm != toYm) {
                        if (toYm.isAfter(fromYm)) {
                            (slideInHorizontally(slide) { it / 3 } + fadeIn(EverthingMotion.effectsTween(180))) togetherWith
                                (slideOutHorizontally(slide) { -it / 4 } + fadeOut(EverthingMotion.microTween()))
                        } else {
                            (slideInHorizontally(slide) { -it / 3 } + fadeIn(EverthingMotion.effectsTween(180))) togetherWith
                                (slideOutHorizontally(slide) { it / 4 } + fadeOut(EverthingMotion.microTween()))
                        }
                    } else if (toMode == DatePickerMode.DAY) {
                        (scaleIn(EverthingMotion.snappySpring(), initialScale = 1.05f) + fadeIn(EverthingMotion.effectsTween(180))) togetherWith
                            (scaleOut(tween(140), targetScale = 0.94f) + fadeOut(EverthingMotion.microTween()))
                    } else {
                        (scaleIn(EverthingMotion.snappySpring(), initialScale = 0.94f) + fadeIn(EverthingMotion.effectsTween(180))) togetherWith
                            (scaleOut(tween(140), targetScale = 1.04f) + fadeOut(EverthingMotion.microTween()))
                    }
                },
                label = "calendarMonthSwitch",
            ) { (mode, ym) ->
                when (mode) {
                    DatePickerMode.YEAR -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(276.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(years, key = { it }) { yr ->
                                val isCurrent = yr == ym.year
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isCurrent) palette.accent else palette.secondaryContainer)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectYearMonth(YearMonth.of(yr, ym.monthValue))
                                            pickerMode = DatePickerMode.MONTH
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "$yr",
                                        fontSize = 14.sp,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isCurrent) palette.onAccent else palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    DatePickerMode.MONTH -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(276.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            for (row in 0 until 4) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    for (col in 0 until 3) {
                                        val monthNum = row * 3 + col + 1
                                        val isCurrent = monthNum == ym.monthValue
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isCurrent) palette.accent else palette.secondaryContainer)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectYearMonth(YearMonth.of(ym.year, monthNum))
                                                    pickerMode = DatePickerMode.DAY
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${monthNum}月",
                                                fontSize = 15.sp,
                                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (isCurrent) palette.onAccent else palette.textPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DatePickerMode.DAY -> {
                        val scope = rememberCoroutineScope()
                        val dragOffsetX = remember(ym) { Animatable(0f) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(276.dp)
                                .graphicsLayer { translationX = dragOffsetX.value }
                                .pointerInput(ym) {
                                    var totalDragX = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { totalDragX = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            totalDragX += dragAmount
                                            val damped = (totalDragX * 0.35f).coerceIn(-64.dp.toPx(), 64.dp.toPx())
                                            scope.launch { dragOffsetX.snapTo(damped) }
                                        },
                                        onDragEnd = {
                                            val threshold = 56.dp.toPx()
                                            if (totalDragX <= -threshold) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectYearMonth(ym.plusMonths(1))
                                            } else if (totalDragX >= threshold) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectYearMonth(ym.minusMonths(1))
                                            } else {
                                                scope.launch {
                                                    dragOffsetX.animateTo(0f, animationSpec = EverthingMotion.snappySpring())
                                                }
                                            }
                                            totalDragX = 0f
                                        },
                                        onDragCancel = {
                                            totalDragX = 0f
                                            scope.launch {
                                                dragOffsetX.animateTo(0f, animationSpec = EverthingMotion.snappySpring())
                                            }
                                        },
                                    )
                                },
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                weekHeaders.forEach { dayName ->
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = dayName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textSecondary,
                                        )
                                    }
                                }
                            }

                            val firstDayOfMonth = ym.atDay(1)
                            val leadingBlanks = firstDayOfMonth.dayOfWeek.value - 1 // Monday = 0
                            val daysInMonth = ym.lengthOfMonth()

                            // Always render 6 fixed rows so sheet height stays rock-steady across months
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                for (row in 0 until 6) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        for (col in 0 until 7) {
                                            val cellIndex = row * 7 + col
                                            val dayNum = cellIndex - leadingBlanks + 1
                                            if (dayNum in 1..daysInMonth) {
                                                val cellDate = ym.atDay(dayNum)
                                                val isDisabled = minEpochDay != null && cellDate.toEpochDay() < minEpochDay
                                                val isSelected = cellDate == selectedDate
                                                val isToday = cellDate == today
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1.1f)
                                                        .padding(2.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                isSelected -> palette.accent
                                                                isToday && !isDisabled -> palette.secondaryContainer
                                                                else -> Color.Transparent
                                                            }
                                                        )
                                                        .clickable(enabled = !isDisabled) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            selectedDate = cellDate
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = "$dayNum",
                                                        fontSize = 14.sp,
                                                        fontWeight = when {
                                                            isSelected -> FontWeight.SemiBold
                                                            isToday && !isDisabled -> FontWeight.SemiBold
                                                            else -> FontWeight.Normal
                                                        },
                                                        color = when {
                                                            isSelected -> palette.onAccent
                                                            isDisabled -> palette.textTertiary.copy(alpha = 0.35f)
                                                            isToday -> palette.textPrimary
                                                            else -> palette.textPrimary
                                                        },
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Immutable
data class SegmentedItem(
    val label: String,
    val badge: String? = null,
    val icon: ImageVector? = null,
)

@Composable
fun IosSlidingSegmentedControl(
    items: List<String>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp,
    @Suppress("UNUSED_PARAMETER") cornerRadius: Dp = 999.dp,
    trackColor: Color = LocalEverthingPalette.current.segmentTrack,
    thumbColor: Color = LocalEverthingPalette.current.segmentThumb,
    selectedTextColor: Color = LocalEverthingPalette.current.textPrimary,
    unselectedTextColor: Color = LocalEverthingPalette.current.textSecondary,
) {
    val segmentedItems = remember(items) { items.map { SegmentedItem(label = it) } }
    IosSlidingSegmentedControl(
        segmentedItems = segmentedItems,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        height = height,
        trackColor = trackColor,
        thumbColor = thumbColor,
        selectedTextColor = selectedTextColor,
        unselectedTextColor = unselectedTextColor,
    )
}

@Composable
fun IosSlidingSegmentedControl(
    segmentedItems: List<SegmentedItem>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp,
    trackColor: Color = LocalEverthingPalette.current.segmentTrack,
    thumbColor: Color = LocalEverthingPalette.current.segmentThumb,
    selectedTextColor: Color = LocalEverthingPalette.current.textPrimary,
    unselectedTextColor: Color = LocalEverthingPalette.current.textSecondary,
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val count = segmentedItems.size.coerceAtLeast(1)
    val clampedSelected = (selectedIndex ?: 0).coerceIn(0, count - 1)

    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)

    val indicatorPos = remember(count) { Animatable(clampedSelected.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(clampedSelected, isDragging) {
        if (!isDragging) {
            indicatorPos.animateTo(
                targetValue = clampedSelected.toFloat(),
                animationSpec = EverthingMotion.segmentSpring(isVintage = palette.isVintage),
            )
        }
    }

    val thumbAlphaState = animateFloatAsState(
        targetValue = if (selectedIndex != null) 1f else 0f,
        animationSpec = EverthingMotion.effectsTween(150),
        label = "segThumbAlpha",
    )

    val trackBorderColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color.Black.copy(alpha = 0.04f)
    }

    val thumbGloss = Brush.verticalGradient(
        colors = if (palette.isDark) {
            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.02f))
        } else {
            listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.0f))
        },
    )

    val thumbBorder = Brush.verticalGradient(
        colors = if (palette.isDark) {
            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f))
        } else {
            listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.06f))
        },
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.5.dp, trackBorderColor, CircleShape)
            .padding(3.dp)
            .pointerInput(count) {
                var lastHapticIdx = currentSelected ?: 0
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val slotPx = size.width.toFloat() / count
                        val pos = ((offset.x / slotPx) - 0.5f).coerceIn(0f, (count - 1).toFloat())
                        scope.launch { indicatorPos.snapTo(pos) }
                        val idx = pos.roundToInt().coerceIn(0, count - 1)
                        lastHapticIdx = idx
                        if (currentSelected != idx) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnSelect(idx)
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        val slotPx = size.width.toFloat() / count
                        val rawPos = (change.position.x / slotPx) - 0.5f
                        val lastIdx = (count - 1).toFloat()
                        val clampedPos = when {
                            rawPos < 0f -> rawPos * 0.22f
                            rawPos > lastIdx -> lastIdx + (rawPos - lastIdx) * 0.22f
                            else -> rawPos
                        }.coerceIn(-0.12f, lastIdx + 0.12f)
                        scope.launch { indicatorPos.snapTo(clampedPos) }

                        val nearestIdx = clampedPos.roundToInt().coerceIn(0, count - 1)
                        if (nearestIdx != lastHapticIdx) {
                            lastHapticIdx = nearestIdx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnSelect(nearestIdx)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        val targetIdx = indicatorPos.value.roundToInt().coerceIn(0, count - 1)
                        if (currentSelected != targetIdx) {
                            currentOnSelect(targetIdx)
                        }
                        scope.launch {
                            indicatorPos.animateTo(
                                targetValue = targetIdx.toFloat(),
                                animationSpec = EverthingMotion.segmentSpring(isVintage = palette.isVintage),
                            )
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        val fallback = (currentSelected ?: 0).coerceIn(0, count - 1)
                        scope.launch {
                            indicatorPos.animateTo(
                                targetValue = fallback.toFloat(),
                                animationSpec = EverthingMotion.segmentSpring(isVintage = palette.isVintage),
                            )
                        }
                    },
                )
            },
    ) {
        val slotWidth = maxWidth / count
        val slotWidthPx = constraints.maxWidth.toFloat() / count

        val dragLiftScaleState = animateFloatAsState(
            targetValue = if (isDragging) 1.03f else 1f,
            animationSpec = EverthingMotion.snappySpring(),
            label = "segDragLift",
        )

        // Subtle vertical dividers between unselected adjacent slots (3+ items, zero-recomposition)
        if (count >= 3) {
            val dividerColor = if (palette.isDark) {
                Color.White.copy(alpha = 0.14f)
            } else {
                Color.Black.copy(alpha = 0.10f)
            }
            for (boundary in 1 until count) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset { IntOffset((boundary * slotWidthPx).roundToInt(), 0) }
                        .width(1.dp)
                        .height(14.dp)
                        .graphicsLayer {
                            val distToBoundary = abs((indicatorPos.value + 0.5f) - boundary.toFloat())
                            alpha = if (currentSelected == null) {
                                1f
                            } else {
                                ((distToBoundary - 0.55f) / 0.35f).coerceIn(0f, 1f)
                            }
                        }
                        .clip(CircleShape)
                        .background(dividerColor),
                )
            }
        }

        // Elevated liquid-glass capsule thumb (zero-recomposition offset & stretch)
        Box(
            modifier = Modifier
                .matchParentSize()
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset((indicatorPos.value * slotWidthPx).roundToInt(), 0) }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val travelDelta = abs(indicatorPos.value - clampedSelected.toFloat()).coerceIn(0f, 1f)
                        val dragLiftScale = dragLiftScaleState.value
                        alpha = thumbAlphaState.value
                        scaleX = dragLiftScale * (1f + travelDelta * 0.05f)
                        scaleY = dragLiftScale * (1f - travelDelta * 0.025f)
                    }
                    .shadow(
                        elevation = if (palette.isDark) 4.dp else 3.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.28f else 0.08f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.36f else 0.12f),
                    )
                    .clip(CircleShape)
                    .background(thumbColor)
                    .background(thumbGloss)
                    .border(width = 0.6.dp, brush = thumbBorder, shape = CircleShape),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = (height - 6.dp).coerceAtLeast(28.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            segmentedItems.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) selectedTextColor else unselectedTextColor,
                    animationSpec = EverthingMotion.effectsTween(150),
                    label = "segTextColor_$index",
                )
                val badgeAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 0.65f else 0.55f,
                    animationSpec = EverthingMotion.effectsTween(150),
                    label = "segBadgeAlpha_$index",
                )
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val itemScaleState = animateFloatAsState(
                    targetValue = if (pressed) 0.96f else 1f,
                    animationSpec = EverthingMotion.snappySpring(),
                    label = "segItemScale_$index",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = (height - 6.dp).coerceAtLeast(28.dp))
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                val s = itemScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    ) {
                        if (item.icon != null) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = item.label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!item.badge.isNullOrEmpty()) {
                            Text(
                                text = item.badge,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentColor.copy(alpha = badgeAlpha),
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerSheet(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    includeAllOption: Boolean,
    onSelect: (Long?) -> Unit,
    onAddCategory: (String, onCreated: (Long) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    var addingNew by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = !(addingNew && newName.isNotBlank()),
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (addingNew) "新建分类" else "选择分类",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                if (!addingNew) {
                    TextButton(
                        onClick = { addingNew = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Icon(IosIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("添加分类", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    TextButton(onClick = { addingNew = false; newName = "" }) {
                        Text("返回", fontSize = 13.sp, color = palette.textSecondary)
                    }
                }
            }

            AnimatedContent(
                targetState = addingNew,
                transitionSpec = { EverthingMotion.sheetStepTransition(forward = targetState) },
                label = "categorySheetMode",
            ) { isAdding ->
                if (isAdding) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            IosFormInputRow(
                                label = "名称",
                                value = newName,
                                onValueChange = { newName = it },
                                placeholder = "输入分类名",
                            )
                        }
                        Button(
                            onClick = {
                                val trimmed = newName.trim()
                                if (trimmed.isNotEmpty()) {
                                    onAddCategory(trimmed) { createdId ->
                                        onSelect(createdId)
                                        dismissAnd(onDismiss)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Text("保存并选中", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    IosCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            if (includeAllOption) {
                                CategorySheetRow(
                                    label = "全部",
                                    selected = selectedCategoryId == null,
                                    onClick = {
                                        onSelect(null)
                                        dismissAnd(onDismiss)
                                    },
                                )
                                if (categories.isNotEmpty()) IosGroupedDivider()
                            }
                            categories.forEachIndexed { idx, cat ->
                                if (idx > 0) IosGroupedDivider()
                                CategorySheetRow(
                                    label = cat.name,
                                    selected = selectedCategoryId == cat.id,
                                    onClick = {
                                        onSelect(cat.id)
                                        dismissAnd(onDismiss)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Two-level picker for primary category + optional fine-grained subcategory.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorySubcategoryPickerSheet(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    selectedSubcategory: String?,
    onSelect: (categoryId: Long, subcategory: String?) -> Unit,
    onAddCategory: (String, onCreated: (Long) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    var activeCategoryId by remember(selectedCategoryId, categories) {
        mutableStateOf(
            selectedCategoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id
                ?: 0L
        )
    }
    var customSubText by remember { mutableStateOf("") }
    var addingCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    val categoryRowState = rememberLazyListState()

    val activeCategory = categories.firstOrNull { it.id == activeCategoryId }
    val presets = remember(activeCategory?.name) {
        activeCategory?.let { com.dalean.everthing.domain.classification.CategoryTaxonomy.presetsFor(it.name) }.orEmpty()
    }
    val displayPresets = remember(presets, activeCategoryId, selectedCategoryId, selectedSubcategory) {
        val currentCustom = selectedSubcategory?.trim()?.takeIf {
            it.isNotEmpty() && activeCategoryId == selectedCategoryId && it !in presets
        }
        if (currentCustom != null) listOf(currentCustom) + presets else presets
    }

    LaunchedEffect(activeCategoryId, categories, addingCategory) {
        if (!addingCategory) {
            val idx = categories.indexOfFirst { it.id == activeCategoryId }
            if (idx >= 0) {
                categoryRowState.animateScrollToItem(idx)
            }
        }
    }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = customSubText.isBlank() && !(addingCategory && newCategoryName.isNotBlank()),
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (addingCategory) "新建大类" else "选择分类",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                if (!addingCategory) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.secondaryContainer)
                            .clickable { addingCategory = true }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = IosIcons.Add,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "新建大类",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary,
                        )
                    }
                } else {
                    TextButton(onClick = { addingCategory = false; newCategoryName = "" }) {
                        Text("返回", fontSize = 13.sp, color = palette.textSecondary)
                    }
                }
            }

            AnimatedContent(
                targetState = addingCategory,
                transitionSpec = { EverthingMotion.sheetStepTransition(forward = targetState) },
                label = "categorySubSheetMode",
            ) { isAdding ->
                if (isAdding) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            IosFormInputRow(
                                label = "名称",
                                value = newCategoryName,
                                onValueChange = { newCategoryName = it.take(12) },
                                placeholder = "输入大类名称",
                            )
                        }
                        Button(
                            onClick = {
                                val trimmed = newCategoryName.trim()
                                if (trimmed.isNotEmpty()) {
                                    onAddCategory(trimmed) { createdId ->
                                        activeCategoryId = createdId
                                        addingCategory = false
                                        newCategoryName = ""
                                    }
                                }
                            },
                            enabled = newCategoryName.trim().isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Text("创建并选中", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Level 1: Compact horizontal primary category strip (auto-scrolls to active)
                        LazyRow(
                            state = categoryRowState,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            lazyRowItems(categories, key = { it.id }) { cat ->
                                val active = cat.id == activeCategoryId
                                Box(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .background(if (active) palette.accent else palette.card)
                                        .clickable { activeCategoryId = cat.id }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = cat.name,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (active) palette.onAccent else palette.textPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        // Level 2: Unified subcategory card (chips including "不设细分类" + inline custom input)
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                            ) {
                                Text(
                                    text = activeCategory?.let { "${it.name} · 细分类" } ?: "细分类",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textSecondary,
                                )

                                Spacer(Modifier.height(10.dp))

                                val isNoSubSelected = activeCategoryId == selectedCategoryId && selectedSubcategory.isNullOrBlank()
                                WrapFlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 108.dp, max = 200.dp)
                                        .verticalScroll(rememberScrollState()),
                                    horizontalSpacing = 8.dp,
                                    verticalSpacing = 8.dp,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(EverthingDimens.ChipRadius))
                                            .background(if (isNoSubSelected) palette.accent else palette.secondaryContainer)
                                            .clickable {
                                                if (activeCategoryId != 0L) {
                                                    dismissAnd {
                                                        onSelect(activeCategoryId, null)
                                                        onDismiss()
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = "不设细分类",
                                            fontSize = 13.sp,
                                            fontWeight = if (isNoSubSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isNoSubSelected) palette.onAccent else palette.textSecondary,
                                        )
                                    }
                                    displayPresets.forEach { sub ->
                                        val active = activeCategoryId == selectedCategoryId && selectedSubcategory == sub
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(EverthingDimens.ChipRadius))
                                                .background(if (active) palette.accent else palette.secondaryContainer)
                                                .clickable {
                                                    if (activeCategoryId != 0L) {
                                                        dismissAnd {
                                                            onSelect(activeCategoryId, sub)
                                                            onDismiss()
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                        ) {
                                            Text(
                                                text = sub,
                                                fontSize = 13.sp,
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (active) palette.onAccent else palette.textPrimary,
                                            )
                                        }
                                    }
                                }
                            }

                            IosGroupedDivider()

                            val trimmedCustom = customSubText.trim()
                            val canSubmitCustom = trimmedCustom.isNotEmpty() && activeCategoryId != 0L
                            fun submitCustomSub() {
                                if (canSubmitCustom) {
                                    dismissAnd {
                                        onSelect(activeCategoryId, trimmedCustom)
                                        onDismiss()
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (customSubText.isEmpty()) {
                                        Text(
                                            text = "或输入自定义细分类",
                                            fontSize = 14.sp,
                                            color = palette.textTertiary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        value = customSubText,
                                        onValueChange = { customSubText = it.take(12) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { submitCustomSub() }),
                                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = palette.textPrimary),
                                        cursorBrush = SolidColor(palette.accent),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (canSubmitCustom) palette.accent else palette.secondaryContainer)
                                        .clickable(enabled = canSubmitCustom, onClick = ::submitCustomSub)
                                        .padding(horizontal = 13.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "确定",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (canSubmitCustom) palette.onAccent else palette.textTertiary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySheetRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = palette.textPrimary,
        )
        if (selected) {
            Icon(
                imageVector = IosIcons.Check,
                contentDescription = null,
                tint = palette.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IosConfirmSheet(
    title: String? = null,
    confirmText: String,
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.Transparent,
        showDragHandle = false,
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                if (!title.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clickable {
                            dismissAnd {
                                onDismiss()
                                onConfirm()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = confirmText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDestructive) palette.red else palette.accent,
                    )
                }
            }

            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(0.dp),
                onClick = { dismissAnd(onDismiss) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "取消",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                }
            }
        }
    }
}

/**
 * Stamp-album blank slot empty state (works cleanly in both Vintage Stamp and Default skins).
 * Replaces bulky centered CTA buttons with a calm, dashed stamp/card slot where the entire card
 * is tappable when [onClick] is supplied.
 */
@Composable
fun BlankStampSlotCard(
    title: String,
    hint: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isVintage = palette.isVintage
    val cornerRadius = if (isVintage) 10.dp else 20.dp
    val shape = RoundedCornerShape(cornerRadius)
    val fillColor = if (isVintage) {
        palette.card.copy(alpha = if (palette.isDark) 0.42f else 0.56f)
    } else {
        palette.card.copy(alpha = if (palette.isDark) 0.48f else 0.65f)
    }
    val outerStrokeColor = if (isVintage) {
        palette.frameBorderOuter.copy(alpha = if (palette.isDark) 0.55f else 0.62f)
    } else {
        palette.textTertiary.copy(alpha = if (palette.isDark) 0.34f else 0.32f)
    }
    val innerStrokeColor = if (isVintage) {
        palette.frameBorderInner.copy(alpha = if (palette.isDark) 0.45f else 0.52f)
    } else {
        Color.Transparent
    }
    val cornerMarkColor = if (isVintage) {
        palette.stampPostmark.copy(alpha = if (palette.isDark) 0.32f else 0.36f)
    } else {
        Color.Transparent
    }

    val interactiveModifier = if (onClick != null) {
        Modifier
            .iosPressScale(interactionSource = interactionSource, pressedScale = 0.985f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .height(if (hint != null) 156.dp else 132.dp)
            .then(interactiveModifier)
            .drawWithCache {
                val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                val outerDash = PathEffect.dashPathEffect(
                    if (isVintage) {
                        floatArrayOf(5.dp.toPx(), 4.5.dp.toPx())
                    } else {
                        floatArrayOf(6.dp.toPx(), 5.dp.toPx())
                    },
                    0f,
                )
                val outerStroke = Stroke(width = 1.dp.toPx(), pathEffect = outerDash)
                val innerInset = 7.dp.toPx()
                val innerCr = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val innerStroke = Stroke(width = 0.65.dp.toPx())
                val innerPressBreak = Stroke(
                    width = 0.65.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(0.9.dp.toPx(), 12.dp.toPx(), 1.1.dp.toPx(), 19.dp.toPx()),
                        3.dp.toPx(),
                    ),
                )
                val pressBreakColor = palette.card.copy(alpha = 0.32f)
                val pmRadius = 15.dp.toPx()
                val pmCenter = Offset(size.width - 24.dp.toPx(), 24.dp.toPx())
                val pmStroke = Stroke(width = 0.9.dp.toPx())
                val pmInnerStroke = Stroke(width = 0.55.dp.toPx())

                onDrawBehind {
                    drawRoundRect(color = fillColor, cornerRadius = cr)
                    drawRoundRect(
                        color = outerStrokeColor,
                        topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
                        size = Size(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
                        cornerRadius = cr,
                        style = outerStroke,
                    )
                    if (isVintage && size.width > innerInset * 4f && size.height > innerInset * 4f) {
                        drawRoundRect(
                            color = innerStrokeColor,
                            topLeft = Offset(innerInset, innerInset),
                            size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                            cornerRadius = innerCr,
                            style = innerStroke,
                        )
                        drawRoundRect(
                            color = pressBreakColor,
                            topLeft = Offset(innerInset, innerInset),
                            size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                            cornerRadius = innerCr,
                            style = innerPressBreak,
                        )
                        // Subtle album corner postmark ring
                        drawCircle(
                            color = cornerMarkColor,
                            radius = pmRadius,
                            center = pmCenter,
                            style = pmStroke,
                        )
                        drawCircle(
                            color = cornerMarkColor.copy(alpha = cornerMarkColor.alpha * 0.7f),
                            radius = pmRadius * 0.66f,
                            center = pmCenter,
                            style = pmInnerStroke,
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = if (isVintage) 1.sp else 0.sp,
                color = palette.textSecondary.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
            )
            if (!hint.isNullOrBlank()) {
                Text(
                    text = hint,
                    fontSize = 12.sp,
                    color = palette.textTertiary.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun EmptyPlaceholder(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val resolvedHint = when {
        !subtitle.isNullOrBlank() -> subtitle
        !actionLabel.isNullOrBlank() && onAction != null -> actionLabel
        else -> null
    }
    BlankStampSlotCard(
        title = title,
        hint = resolvedHint,
        onClick = onAction,
        modifier = modifier,
    )
}

@Composable
fun WrapFlowRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 6.dp,
    verticalSpacing: Dp = 6.dp,
    centerHorizontally: Boolean = false,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val hGap = horizontalSpacing.roundToPx()
        val vGap = verticalSpacing.roundToPx()
        val maxWidth = constraints.maxWidth
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val rows = mutableListOf<MutableList<Placeable>>()
        val rowWidths = mutableListOf<Int>()
        val rowHeights = mutableListOf<Int>()

        var currentRow = mutableListOf<Placeable>()
        var currentWidth = 0
        var currentHeight = 0

        measurables.forEach { measurable ->
            val placeable = measurable.measure(childConstraints)
            val neededWidth = if (currentRow.isEmpty()) placeable.width else currentWidth + hGap + placeable.width
            if (currentRow.isNotEmpty() && neededWidth > maxWidth) {
                rows.add(currentRow)
                rowWidths.add(currentWidth)
                rowHeights.add(currentHeight)
                currentRow = mutableListOf(placeable)
                currentWidth = placeable.width
                currentHeight = placeable.height
            } else {
                currentRow.add(placeable)
                currentWidth = neededWidth
                currentHeight = maxOf(currentHeight, placeable.height)
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
            rowWidths.add(currentWidth)
            rowHeights.add(currentHeight)
        }

        val totalHeight = if (rowHeights.isEmpty()) 0 else rowHeights.sum() + vGap * (rowHeights.size - 1)
        val layoutWidth = if (constraints.hasBoundedWidth) maxWidth else (rowWidths.maxOrNull() ?: 0)
        val layoutHeight = totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(layoutWidth, layoutHeight) {
            var y = 0
            rows.forEachIndexed { rowIndex, row ->
                val rowW = rowWidths[rowIndex]
                val rowH = rowHeights[rowIndex]
                var x = if (centerHorizontally) ((layoutWidth - rowW) / 2).coerceAtLeast(0) else 0
                row.forEach { placeable ->
                    placeable.placeRelative(x, y + (rowH - placeable.height) / 2)
                    x += placeable.width + hGap
                }
                y += rowH + vGap
            }
        }
    }
}

@Composable
fun SpecTagChip(
    text: String,
    @Suppress("UNUSED_PARAMETER") index: Int,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val shape = RoundedCornerShape(8.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.secondaryContainer.copy(alpha = if (palette.isDark) 0.9f else 0.72f))
            .then(if (onRemove != null) Modifier.clickable(onClick = onRemove) else Modifier)
            .padding(
                start = 10.dp,
                end = if (onRemove != null) 6.dp else 10.dp,
                top = 4.dp,
                bottom = 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 180.dp),
        )
        if (onRemove != null) {
            Icon(
                imageVector = IosIcons.Close,
                contentDescription = "移除",
                tint = palette.textTertiary,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

/**
 * Measures [hero] first so [content] immediately receives the exact [heroHeight] on frame 0
 * (zero layout jump). Places [hero] above [content] and translates it strictly in the layer
 * phase via [heroTranslationYPx] for 120Hz scroll lockstep without relayouts.
 */
@Composable
fun ScrollLinkedHeroLayout(
    heroTranslationYPx: () -> Float,
    modifier: Modifier = Modifier,
    hero: @Composable () -> Unit,
    content: @Composable (heroHeight: Dp) -> Unit,
) {
    SubcomposeLayout(modifier = modifier) { constraints ->
        val heroPlaceables = subcompose("hero", hero).map {
            it.measure(constraints.copy(minHeight = 0))
        }
        val heroHeightPx = heroPlaceables.maxOfOrNull { it.height } ?: 0
        val heroHeightDp = heroHeightPx.toDp()

        val contentPlaceables = subcompose("content") {
            content(heroHeightDp)
        }.map { it.measure(constraints) }

        layout(constraints.maxWidth, constraints.maxHeight) {
            contentPlaceables.forEach { it.placeRelative(0, 0) }
            heroPlaceables.forEach { placeable ->
                placeable.placeRelativeWithLayer(0, 0) {
                    translationY = heroTranslationYPx()
                }
            }
        }
    }
}
