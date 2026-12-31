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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.itemsIndexed as lazyColItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.ui.layout.layout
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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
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
    val backProgress = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }
    var dismissing by remember { mutableStateOf(false) }
    var isDraggingSheet by remember { mutableStateOf(false) }
    var isPredictiveBacking by remember { mutableStateOf(false) }
    var hideImeAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val maxOverdragPx = remember(density) { with(density) { 22.dp.toPx() } }
    val dismissThresholdMaxPx = remember(density) { with(density) { 130.dp.toPx() } }
    val dismissVelocityPx = remember(density) { with(density) { 1000.dp.toPx() } }
    val predictiveMaxOffsetPx = remember(density) { with(density) { 80.dp.toPx() } }

    val isVintageNow by rememberUpdatedState(palette.isVintage)

    LaunchedEffect(sheetHeightPx > 0f) {
        if (sheetHeightPx > 0f && !dismissing) {
            withFrameNanos { }
            if (!dismissing) {
                openProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = EverthingMotion.sheetSpring(
                        isVintage = isVintageNow,
                        visibilityThreshold = 0.001f,
                    ),
                )
            }
        }
    }

    fun dismissInternal(velocityY: Float = 0f, afterHide: () -> Unit) {
        if (!dismissing) {
            dismissing = true
            isDraggingSheet = false
            isPredictiveBacking = false
            hideImeAction?.invoke()
            scope.launch {
                val targetHeight = if (sheetHeightPx > 0f) sheetHeightPx else 1200f
                val currentTotalOffset = dragOffsetPx.value + backProgress.value * predictiveMaxOffsetPx
                if (currentTotalOffset > 4f || velocityY > 0f) {
                    // Fold any backProgress offset into dragOffsetPx so exit animates smoothly from exact position
                    if (backProgress.value > 0f) {
                        dragOffsetPx.snapTo(currentTotalOffset)
                        backProgress.snapTo(0f)
                    }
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
        isDraggingSheet = false
        if (dismissing || isPredictiveBacking) return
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
                if (dismissing || isPredictiveBacking) return Offset.Zero
                val currentOffset = dragOffsetPx.value
                if (currentOffset > 0f && available.y < 0f) {
                    isDraggingSheet = true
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
                if (dismissing || isPredictiveBacking) return Offset.Zero
                if (available.y > 0f) {
                    isDraggingSheet = true
                    val next = dragOffsetPx.value + available.y
                    scope.launch { dragOffsetPx.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!dismissing && !isPredictiveBacking && dragOffsetPx.value > 0f) {
                    settleDrag(available.y)
                    return available
                }
                isDraggingSheet = false
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!dismissing && !isPredictiveBacking && dragOffsetPx.value > 0f) {
                    settleDrag(available.y)
                    return available
                }
                isDraggingSheet = false
                return Velocity.Zero
            }
        }
    }

    val draggableState = rememberDraggableState { delta ->
        if (dismissing || isPredictiveBacking) return@rememberDraggableState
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

        PredictiveBackHandler(enabled = !dismissing && !isDraggingSheet) { progress ->
            isPredictiveBacking = true
            try {
                progress.collect { backEvent ->
                    backProgress.snapTo(backEvent.progress.coerceIn(0f, 1f))
                }
                dismissWithAnimation(currentOnDismiss)
            } catch (_: CancellationException) {
                isPredictiveBacking = false
                backProgress.animateTo(0f, animationSpec = EverthingMotion.sheetSpring(isVintage = isVintageNow))
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Scrim drawn strictly in draw phase (zero recomposition)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val h = if (sheetHeightPx > 0f) sheetHeightPx else size.height
                        val totalOffset = dragOffsetPx.value + backProgress.value * predictiveMaxOffsetPx
                        val dragFrac = if (h > 0f) (totalOffset / h).coerceIn(0f, 1f) else 0f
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
                        val totalOffset = dragOffsetPx.value + backProgress.value * predictiveMaxOffsetPx
                        translationY = ((1f - openProgress.value) * h + totalOffset)
                            .coerceAtLeast(-maxOverdragPx)
                    }
                    .nestedScroll(nestedScrollConnection)
                    .draggable(
                        state = draggableState,
                        orientation = Orientation.Vertical,
                        enabled = !dismissing && !isPredictiveBacking,
                        onDragStarted = { isDraggingSheet = true },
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
            .padding(top = 6.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = currentData != null,
            enter = slideInVertically(EverthingMotion.snappySpring(isVintage = palette.isVintage)) { -it - 20 } +
                scaleIn(EverthingMotion.snappySpring(isVintage = palette.isVintage), initialScale = 0.96f) +
                fadeIn(EverthingMotion.microTween()),
            exit = slideOutVertically(EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST)) { -it - 20 } +
                scaleOut(EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST), targetScale = 0.97f) +
                fadeOut(EverthingMotion.microTween()),
        ) {
            val data = currentData ?: lastData ?: return@AnimatedVisibility
            val toastShape = if (palette.isVintage) RoundedCornerShape(12.dp) else CircleShape
            val surfaceBg = when {
                palette.isVintage && palette.isDark -> Color(0xFF2B2824)
                palette.isVintage -> palette.card
                palette.isDark -> Color(0xFF262629)
                else -> palette.card
            }
            val borderColor = when {
                palette.isVintage -> palette.frameBorderOuter
                palette.isDark -> Color.White.copy(alpha = 0.14f)
                else -> palette.hairline
            }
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
            val dotColor = when (resolvedTone) {
                ToastTone.SUCCESS -> palette.green
                ToastTone.ERROR -> palette.red
                ToastTone.INFO -> if (palette.isVintage) palette.stampAccent else palette.textSecondary
            }
            val actionColor = if (palette.isVintage) palette.stampAccent else palette.signal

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
                        elevation = if (palette.isDark) 10.dp else 6.dp,
                        shape = toastShape,
                        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.22f else 0.06f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.28f else 0.10f),
                    )
                    .clip(toastShape)
                    .background(surfaceBg)
                    .border(
                        width = if (palette.isVintage) 0.85.dp else 0.6.dp,
                        color = borderColor,
                        shape = toastShape,
                    )
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Text(
                    text = data.visuals.message,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val actionLabel = data.visuals.actionLabel
                if (!actionLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .height(13.dp)
                            .background(palette.hairline),
                    )
                    Text(
                        text = actionLabel,
                        color = actionColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { data.performAction() }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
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
    val thumbWidthState = animateDpAsState(
        targetValue = if (pressed || isDragging) 32.dp else 27.dp,
        animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
        label = "iosSwitchThumbWidth",
    )

    val thumbProgressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = EverthingMotion.segmentSpring(isVintage = palette.isVintage),
        label = "iosSwitchProgress",
    )
    val trackColorState = animateColorAsState(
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
    val hairlineColor = palette.hairline

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
            }
            .clip(CircleShape)
            .drawBehind {
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = trackColorState.value, cornerRadius = r)
                val bAlpha = borderAlphaState.value
                if (bAlpha > 0.001f) {
                    val strokePx = 0.5.dp.toPx()
                    val inset = strokePx / 2f
                    drawRoundRect(
                        color = hairlineColor.copy(alpha = hairlineColor.alpha * bAlpha),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = r,
                        style = Stroke(width = strokePx),
                    )
                }
            }
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .systemGestureExclusion()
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
                    val curThumbWidthPx = thumbWidthState.value.toPx()
                    val maxTravelPx = (trackWidthPx - trackPaddingPx * 2f - curThumbWidthPx).coerceAtLeast(0f)
                    IntOffset((maxTravelPx * thumbProgressState.value).roundToInt(), 0)
                }
                .layout { measurable, _ ->
                    val w = thumbWidthState.value.roundToPx().coerceAtLeast(1)
                    val h = thumbHeight.roundToPx().coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(w, h) { placeable.place(0, 0) }
                }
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

enum class IosCardRole {
    /** Hero summary & primary highlight surface (higher visual elevation / vintage archival double frame). */
    HERO,
    /** Standard grouped form, settings, or fact section (lightweight container, low chrome). */
    GROUPED,
    /** Individual clickable item card in grids or lists. */
    ITEM,
    /** Floating / modal overlay cards such as action sheets. */
    OVERLAY,
}

@Composable
fun IosCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = EverthingDimens.ItemCardRadius,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    role: IosCardRole = IosCardRole.GROUPED,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val effectiveRadius = if (palette.isVintage) minOf(cornerRadius, 12.dp) else cornerRadius
    val shape = remember(effectiveRadius) { RoundedCornerShape(effectiveRadius) }
    val usesArchivalDoubleFrame = palette.isVintage && (role == IosCardRole.HERO || role == IosCardRole.OVERLAY)
    val surfaceModifier = if (palette.isVintage) {
        if (usesArchivalDoubleFrame) {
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
            Modifier
                .vintageGroupedCardSurface(
                    cardColor = palette.card,
                    borderColor = palette.frameBorderOuter,
                    isDark = palette.isDark,
                    cornerRadius = effectiveRadius,
                )
                .clip(shape)
        }
    } else {
        val cardElevation = when {
            palette.isDark -> 0.dp
            role == IosCardRole.HERO -> 3.dp
            role == IosCardRole.OVERLAY -> 6.dp
            role == IosCardRole.ITEM -> 1.5.dp
            else -> 0.dp
        }
        val cardShadow = if (cardElevation > 0.dp) {
            Modifier.shadow(
                elevation = cardElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (role == IosCardRole.HERO) 0.05f else 0.035f),
                spotColor = Color.Black.copy(alpha = if (role == IosCardRole.HERO) 0.07f else 0.045f),
            )
        } else {
            Modifier
        }
        val subtleBorder = if (role == IosCardRole.GROUPED || (palette.isDark && role == IosCardRole.ITEM)) {
            Modifier.border(0.5.dp, palette.hairline, shape)
        } else {
            Modifier
        }
        cardShadow
            .clip(shape)
            .background(palette.card)
            .then(subtleBorder)
    }
    val pressModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val pressTarget = if (palette.isVintage) 0.99f else 0.985f
        val pressScaleState = animateFloatAsState(
            targetValue = if (pressed) pressTarget else 1f,
            animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
            label = "cardPressScale",
        )
        Modifier
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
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

    val effectivePadding = if (usesArchivalDoubleFrame && contentPadding == PaddingValues(0.dp)) {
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
fun IosSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = LocalEverthingPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                content = trailing,
            )
        }
    }
}

private data class VintageDividerCacheKey(
    val wPx: Int,
    val hPx: Int,
    val inkArgb: ULong,
)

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
        val roughColor = palette.hairline.copy(alpha = palette.hairline.alpha * 0.48f)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp)
                .height(1.4.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val wPx = w.roundToInt()
                    val hPx = h.roundToInt().coerceAtLeast(1)
                    val padPx = kotlin.math.ceil(2.dp.toPx()).toInt()
                    val cacheKey = VintageDividerCacheKey(wPx, hPx, inkColor.value)

                    val baked = VintageRasterCache.getOrBake(
                        key = cacheKey,
                        widthPx = wPx,
                        heightPx = hPx,
                        padPx = padPx,
                        density = this,
                        layoutDirection = layoutDirection,
                    ) {
                        val y = h * 0.5f
                        val stepPx = 4.2.dp.toPx()
                        val jitterPx = 0.24.dp.toPx()
                        val divSeed = (w.toInt() * 13) xor 0x51A7
                        val mainPath = buildLetterpressLinePath(
                            startX = 0f,
                            startY = y,
                            endX = w,
                            endY = y,
                            stepPx = stepPx,
                            jitterPx = jitterPx,
                            gapChance = 0.03f,
                            seed = divSeed,
                        )
                        val roughPath = buildLetterpressLinePath(
                            startX = 0f,
                            startY = y + 0.18.dp.toPx(),
                            endX = w,
                            endY = y + 0.18.dp.toPx(),
                            stepPx = stepPx * 1.15f,
                            jitterPx = jitterPx * 1.25f,
                            gapChance = 0.15f,
                            seed = divSeed xor 0x3D19,
                        )
                        val grains = buildList {
                            appendSegmentEdgeGrains(
                                out = this,
                                startX = 0f,
                                startY = y,
                                endX = w,
                                endY = y,
                                spacingPx = 5.5.dp.toPx(),
                                spreadPx = 0.95.dp.toPx(),
                                minRadiusPx = 0.25.dp.toPx(),
                                maxRadiusPx = 0.52.dp.toPx(),
                                densityChance = 0.55f,
                                seed = divSeed xor 0x7A11,
                            )
                        }
                        val mainStroke = Stroke(width = 0.72.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        val roughStroke = Stroke(width = 0.45.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawPath(path = mainPath, color = inkColor, style = mainStroke)
                        drawPath(path = roughPath, color = roughColor, style = roughStroke)
                        grains.forEach { g ->
                            drawCircle(
                                color = inkColor.copy(alpha = inkColor.alpha * g.alphaScale),
                                radius = g.radius,
                                center = g.center,
                            )
                        }
                    }

                    val drawOffset = Offset(-padPx.toFloat(), -padPx.toFloat())
                    onDrawBehind {
                        if (baked != null) {
                            drawImage(image = baked, topLeft = drawOffset)
                        }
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
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        color = if (isError) palette.red.copy(alpha = 0.75f) else palette.textTertiary,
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
                    keyboardActions = keyboardActions,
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
        if (isError && !errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                fontSize = 12.sp,
                color = palette.red,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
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
            .heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
    val sizePx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(1) }
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val model: Any = if (imageFile != null) {
        imageFile
    } else {
        ItemIconCatalog.assetUriFor(iconKey)
    }
    val request = remember(model, sizePx) {
        ImageRequest.Builder(context)
            .data(model)
            .size(sizePx, sizePx)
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
                        durationMillis = 720,
                        easing = EverthingMotion.GentleEase,
                    ),
                )
            }
            delay(1050L)
            confirmed = false
        }
    }

    val confirmBg = palette.green.copy(alpha = if (palette.isDark) 0.24f else 0.14f)
    val animatedBgState = animateColorAsState(
        targetValue = if (confirmed) confirmBg else containerColor,
        animationSpec = EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST),
        label = "checkInBg",
    )
    val animatedTint by animateColorAsState(
        targetValue = if (confirmed) palette.green else iconTint,
        animationSpec = EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST),
        label = "checkInTint",
    )
    val animatedBorderState = borderColor?.let { baseBorder ->
        animateColorAsState(
            targetValue = if (confirmed) palette.green.copy(alpha = 0.72f) else baseBorder,
            animationSpec = EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST),
            label = "checkInBorder",
        )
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
                .drawBehind {
                    drawCircle(color = animatedBgState.value)
                    if (animatedBorderState != null) {
                        val strokePx = borderWidth.toPx()
                        drawCircle(
                            color = animatedBorderState.value,
                            radius = (size.minDimension - strokePx) / 2f,
                            style = Stroke(width = strokePx),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = confirmed,
                transitionSpec = {
                    (scaleIn(
                        initialScale = 0.72f,
                        animationSpec = EverthingMotion.spatialSpring(isVintage = palette.isVintage),
                    ) + fadeIn(EverthingMotion.effectsTween(220))) togetherWith
                        (scaleOut(
                            targetScale = 0.72f,
                            animationSpec = EverthingMotion.effectsTween(180),
                        ) + fadeOut(EverthingMotion.effectsTween(180)))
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
                            p < 0.20f -> p / 0.20f
                            p < 0.48f -> 1f
                            else -> 1f - ((p - 0.48f) / 0.52f)
                        }
                        alpha = a
                        translationY = -p * floatDistancePx
                        val s = 0.90f + 0.12f * (1f - abs(p - 0.30f).coerceAtMost(0.5f))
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
            delay(1050L)
            confirmed = false
        }
    }

    val pillBg by animateColorAsState(
        targetValue = if (confirmed) {
            palette.green.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
        } else {
            Color.Transparent
        },
        animationSpec = EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST),
        label = "detailCheckInBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (confirmed) palette.green else palette.textPrimary,
        animationSpec = EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST),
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
                initialScale = 0.70f,
                animationSpec = EverthingMotion.spatialSpring(isVintage = palette.isVintage),
            ) + fadeIn(EverthingMotion.effectsTween(220)),
            exit = scaleOut(
                targetScale = 0.70f,
                animationSpec = EverthingMotion.effectsTween(180),
            ) + fadeOut(EverthingMotion.effectsTween(180)),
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

@Composable
fun EpochDayPickerDialog(
    initialEpochDay: Long,
    minEpochDay: Long? = null,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val minDate = remember(minEpochDay) { minEpochDay?.let { LocalDate.ofEpochDay(it) } }
    val safeInitialDate = remember(initialEpochDay, minEpochDay) {
        val clamped = if (minEpochDay != null) initialEpochDay.coerceAtLeast(minEpochDay) else initialEpochDay
        LocalDate.ofEpochDay(clamped)
    }

    var selectedYear by remember(safeInitialDate) { mutableIntStateOf(safeInitialDate.year) }
    var selectedMonth by remember(safeInitialDate) { mutableIntStateOf(safeInitialDate.monthValue) }
    var selectedDay by remember(safeInitialDate) { mutableIntStateOf(safeInitialDate.dayOfMonth) }
    var isJumpingToToday by remember { mutableStateOf(false) }
    var manualInputMode by remember { mutableStateOf(false) }
    var manualDateText by remember(safeInitialDate) {
        mutableStateOf(
            String.format("%04d-%02d-%02d", safeInitialDate.year, safeInitialDate.monthValue, safeInitialDate.dayOfMonth)
        )
    }
    var manualError by remember { mutableStateOf<String?>(null) }
    val yesterday = remember(today) { today.minusDays(1) }
    val yesterdayAllowed = minDate == null || !yesterday.isBefore(minDate)

    fun parseManualDate(raw: String): LocalDate? {
        val cleaned = raw.trim().replace('.', '-').replace('/', '-')
        val normalized = if (cleaned.length == 8 && cleaned.all { it.isDigit() }) {
            "${cleaned.substring(0, 4)}-${cleaned.substring(4, 6)}-${cleaned.substring(6, 8)}"
        } else {
            cleaned
        }
        val parts = normalized.split('-')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1970..(today.year + 5)) return null
        return runCatching { LocalDate.of(y, m, d) }.getOrNull()
    }

    val minYear = remember(today, minDate, safeInitialDate) {
        minOf(minDate?.year ?: (today.year - 25), safeInitialDate.year)
    }
    val maxYear = remember(today, safeInitialDate) {
        maxOf(today.year + 1, safeInitialDate.year)
    }
    val years = remember(minYear, maxYear) { (minYear..maxYear).toList() }

    val validMonths = remember(selectedYear, minDate) {
        val startMonth = if (minDate != null && selectedYear == minDate.year) minDate.monthValue else 1
        (startMonth..12).toList()
    }
    val effectiveMonth = selectedMonth.coerceIn(validMonths.first(), validMonths.last())
    LaunchedEffect(validMonths) {
        if (selectedMonth !in validMonths) {
            selectedMonth = effectiveMonth
        }
    }

    val validDays = remember(selectedYear, effectiveMonth, minDate) {
        val maxD = YearMonth.of(selectedYear, effectiveMonth).lengthOfMonth()
        val startD = if (minDate != null && selectedYear == minDate.year && effectiveMonth == minDate.monthValue) {
            minDate.dayOfMonth
        } else {
            1
        }
        (startD.coerceAtMost(maxD)..maxD).toList()
    }
    val effectiveDay = selectedDay.coerceIn(validDays.first(), validDays.last())
    LaunchedEffect(validDays) {
        if (selectedDay !in validDays) {
            selectedDay = effectiveDay
        }
    }

    val currentDate = remember(selectedYear, effectiveMonth, effectiveDay) {
        LocalDate.of(selectedYear, effectiveMonth, effectiveDay)
    }
    val todayAllowed = minDate == null || !today.isBefore(minDate)
    val isToday = currentDate == today

    val yearListState = rememberLazyListState(
        initialFirstVisibleItemIndex = years.indexOf(selectedYear).coerceAtLeast(0),
    )
    val monthListState = rememberLazyListState(
        initialFirstVisibleItemIndex = validMonths.indexOf(effectiveMonth).coerceAtLeast(0),
    )
    val dayListState = rememberLazyListState(
        initialFirstVisibleItemIndex = validDays.indexOf(effectiveDay).coerceAtLeast(0),
    )

    val sheetBg = palette.card
    val itemHeight = 40.dp
    val wheelHeight = itemHeight * 5
    // Block wheel scroll / overscroll from propagating to IosModalSheet's drag-to-dismiss gesture
    val wheelNestedScrollBlocker = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = available

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
        }
    }

    val jumpToDate: (LocalDate) -> Unit = { target ->
        if (!isJumpingToToday) {
            Haptics.wheelTick(view)
            manualInputMode = false
            manualError = null
            manualDateText = String.format("%04d-%02d-%02d", target.year, target.monthValue, target.dayOfMonth)
            isJumpingToToday = true
            selectedYear = target.year
            selectedMonth = target.monthValue
            selectedDay = target.dayOfMonth
            scope.launch {
                try {
                    withFrameNanos { }
                    val yIdx = years.indexOf(target.year).coerceAtLeast(0)
                    val targetStartM = if (minDate != null && target.year == minDate.year) minDate.monthValue else 1
                    val mIdx = (target.monthValue - targetStartM).coerceAtLeast(0)
                    val targetStartD = if (minDate != null && target.year == minDate.year && target.monthValue == minDate.monthValue) {
                        minDate.dayOfMonth
                    } else {
                        1
                    }
                    val dIdx = (target.dayOfMonth - targetStartD).coerceAtLeast(0)
                    coroutineScope {
                        launch { yearListState.animateScrollToItem(yIdx) }
                        launch { monthListState.animateScrollToItem(mIdx) }
                        launch { dayListState.animateScrollToItem(dIdx) }
                    }
                } finally {
                    isJumpingToToday = false
                }
            }
        }
    }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetBg,
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Classic iOS 3-part header: 取消 | 选择日期 | 确定
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp),
            ) {
                Text(
                    text = "取消",
                    fontSize = 15.sp,
                    color = palette.textSecondary,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { dismissAnd(onDismiss) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                )

                Text(
                    text = "选择日期",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    modifier = Modifier.align(Alignment.Center),
                )

                Text(
                    text = "确定",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            if (manualInputMode) {
                                val parsed = parseManualDate(manualDateText)
                                if (parsed == null) {
                                    manualError = "格式如 2023-06-18 或 20230618"
                                    return@clickable
                                }
                                if (minDate != null && parsed.isBefore(minDate)) {
                                    manualError = "不能早于 ${String.format("%04d-%02d-%02d", minDate.year, minDate.monthValue, minDate.dayOfMonth)}"
                                    return@clickable
                                }
                                dismissAnd { onConfirm(parsed.toEpochDay()) }
                            } else {
                                val epoch = currentDate.toEpochDay().let { raw ->
                                    if (minEpochDay != null) raw.coerceAtLeast(minEpochDay) else raw
                                }
                                dismissAnd { onConfirm(epoch) }
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }

            // Quick shortcuts (今天 / 昨天) + manual input toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (todayAllowed) {
                        val activeToday = !manualInputMode && isToday
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (activeToday) palette.accent else palette.secondaryContainer)
                                .clickable { jumpToDate(today) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "今天",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (activeToday) palette.onAccent else palette.textPrimary,
                            )
                        }
                    }
                    if (yesterdayAllowed) {
                        val activeYesterday = !manualInputMode && currentDate == yesterday
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (activeYesterday) palette.accent else palette.secondaryContainer)
                                .clickable { jumpToDate(yesterday) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "昨天",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (activeYesterday) palette.onAccent else palette.textPrimary,
                            )
                        }
                    }
                }
                Text(
                    text = if (manualInputMode) "滚轮选择" else "手动输入",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.signal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            manualError = null
                            if (!manualInputMode) {
                                manualDateText = String.format(
                                    "%04d-%02d-%02d",
                                    currentDate.year,
                                    currentDate.monthValue,
                                    currentDate.dayOfMonth,
                                )
                            } else {
                                parseManualDate(manualDateText)?.let { d ->
                                    if (minDate == null || !d.isBefore(minDate)) {
                                        selectedYear = d.year
                                        selectedMonth = d.monthValue
                                        selectedDay = d.dayOfMonth
                                    }
                                }
                            }
                            manualInputMode = !manualInputMode
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }

            if (manualInputMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.secondaryContainer)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (manualDateText.isEmpty()) {
                            Text(
                                text = "例如 2022-05-01 或 20220501",
                                fontSize = 15.sp,
                                color = palette.textTertiary,
                            )
                        }
                        BasicTextField(
                            value = manualDateText,
                            onValueChange = { next ->
                                manualDateText = next.filter { it.isDigit() || it == '-' || it == '.' || it == '/' }.take(10)
                                manualError = null
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val parsed = parseManualDate(manualDateText)
                                    if (parsed == null) {
                                        manualError = "格式如 2023-06-18 或 20230618"
                                    } else if (minDate != null && parsed.isBefore(minDate)) {
                                        manualError = "不能早于 ${String.format("%04d-%02d-%02d", minDate.year, minDate.monthValue, minDate.dayOfMonth)}"
                                    } else {
                                        dismissAnd { onConfirm(parsed.toEpochDay()) }
                                    }
                                }
                            ),
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                                fontFeatureSettings = "tnum",
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(
                        text = manualError ?: "支持 2022-05-01、2022.05.01 或 20220501",
                        fontSize = 12.sp,
                        color = if (manualError != null) palette.red else palette.textTertiary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            } else {
            // 3-column iOS wheel stage with center selection band + top/bottom soft fade
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(wheelHeight)
                    .nestedScroll(wheelNestedScrollBlocker)
                    .systemGestureExclusion(),
            ) {
                // Center highlight band
                if (palette.isVintage) {
                    val ruleInk = palette.frameBorderOuter.copy(alpha = if (palette.isDark) 0.52f else 0.58f)
                    val bandTint = palette.secondaryContainer.copy(alpha = if (palette.isDark) 0.28f else 0.36f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .height(itemHeight)
                            .background(bandTint)
                            .drawWithCache {
                                val w = size.width
                                val h = size.height
                                val stepPx = 4.2.dp.toPx()
                                val jitterPx = 0.22.dp.toPx()
                                val topPath = buildLetterpressLinePath(0f, 0.8.dp.toPx(), w, 0.8.dp.toPx(), stepPx, jitterPx, 0.03f, 0x2411)
                                val bottomPath = buildLetterpressLinePath(0f, h - 0.8.dp.toPx(), w, h - 0.8.dp.toPx(), stepPx, jitterPx, 0.03f, 0x59C3)
                                val grains = buildList {
                                    appendSegmentEdgeGrains(this, 0f, 0.8.dp.toPx(), w, 0.8.dp.toPx(), 6.dp.toPx(), 0.85.dp.toPx(), 0.22.dp.toPx(), 0.48.dp.toPx(), 0.45f, 0x31A1)
                                    appendSegmentEdgeGrains(this, 0f, h - 0.8.dp.toPx(), w, h - 0.8.dp.toPx(), 6.dp.toPx(), 0.85.dp.toPx(), 0.22.dp.toPx(), 0.48.dp.toPx(), 0.45f, 0x62B7)
                                }
                                val stroke = Stroke(width = 0.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                onDrawBehind {
                                    drawPath(topPath, ruleInk, style = stroke)
                                    drawPath(bottomPath, ruleInk, style = stroke)
                                    grains.forEach { g ->
                                        drawCircle(
                                            color = ruleInk.copy(alpha = ruleInk.alpha * g.alphaScale),
                                            radius = g.radius,
                                            center = g.center,
                                        )
                                    }
                                }
                            },
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.secondaryContainer.copy(alpha = if (palette.isDark) 0.70f else 0.76f)),
                    )
                }

                // Three synchronized wheel columns: Year | Month | Day
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WheelPickerColumn(
                        items = years,
                        selectedItem = selectedYear,
                        listState = yearListState,
                        itemHeight = itemHeight,
                        suppressSync = isJumpingToToday,
                        formatLabel = { "${it}年" },
                        onSelectedChanged = { yr -> selectedYear = yr },
                        onTickHaptic = { Haptics.wheelTick(view) },
                        modifier = Modifier.weight(1.25f),
                    )
                    WheelPickerColumn(
                        items = validMonths,
                        selectedItem = effectiveMonth,
                        listState = monthListState,
                        itemHeight = itemHeight,
                        suppressSync = isJumpingToToday,
                        formatLabel = { "${it}月" },
                        onSelectedChanged = { m -> selectedMonth = m },
                        onTickHaptic = { Haptics.wheelTick(view) },
                        modifier = Modifier.weight(0.95f),
                    )
                    WheelPickerColumn(
                        items = validDays,
                        selectedItem = effectiveDay,
                        listState = dayListState,
                        itemHeight = itemHeight,
                        suppressSync = isJumpingToToday,
                        formatLabel = { "${it}日" },
                        onSelectedChanged = { d -> selectedDay = d },
                        onTickHaptic = { Haptics.wheelTick(view) },
                        modifier = Modifier.weight(0.95f),
                    )
                }

                // Soft top & bottom gradient edge fades
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(sheetBg, sheetBg.copy(alpha = 0f)),
                            )
                        ),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(sheetBg.copy(alpha = 0f), sheetBg),
                            )
                        ),
                )
            }
            }
        }
    }
}

@Composable
private fun <T> WheelPickerColumn(
    items: List<T>,
    selectedItem: T,
    listState: androidx.compose.foundation.lazy.LazyListState,
    itemHeight: Dp,
    suppressSync: Boolean,
    formatLabel: (T) -> String,
    onSelectedChanged: (T) -> Unit,
    onTickHaptic: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val scope = rememberCoroutineScope()
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val latestItems by rememberUpdatedState(items)
    val latestOnSelected by rememberUpdatedState(onSelectedChanged)
    val latestOnTick by rememberUpdatedState(onTickHaptic)
    val latestSuppressSync by rememberUpdatedState(suppressSync)

    // Keep wheel aligned when the backing list bounds change (e.g. Feb 28/29 or minDate month clamp)
    LaunchedEffect(items) {
        if (latestSuppressSync) return@LaunchedEffect
        val targetIdx = items.indexOf(selectedItem).coerceIn(0, (items.size - 1).coerceAtLeast(0))
        if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != targetIdx) {
            listState.scrollToItem(targetIdx)
        }
    }

    // Observe centered index live during scroll -> trigger system haptic tick on every slot crossing
    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }
                ?.index
        }
            .distinctUntilChanged()
            .drop(1)
            .collect { centeredIdx ->
                if (latestSuppressSync) return@collect
                val list = latestItems
                if (centeredIdx != null && centeredIdx in list.indices) {
                    if (listState.isScrollInProgress) {
                        latestOnTick()
                    }
                    latestOnSelected(list[centeredIdx])
                }
            }
    }

    val centeredIndex by remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }
                ?.index
                ?: listState.firstVisibleItemIndex
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = snapFlingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight * 2),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxHeight(),
    ) {
        lazyColItemsIndexed(
            items = items,
            key = { _, value -> value.hashCode() },
        ) { index, value ->
            val isCentered = centeredIndex == index

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (!isCentered) {
                            scope.launch {
                                listState.animateScrollToItem(index)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = formatLabel(value),
                    fontSize = 18.sp,
                    fontWeight = if (isCentered) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isCentered) palette.textPrimary else palette.textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        val layoutInfo = listState.layoutInfo
                        val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                        val distanceFraction = if (itemInfo != null && itemInfo.size > 0) {
                            val itemCenter = itemInfo.offset + itemInfo.size / 2f
                            ((itemCenter - viewportCenter) / (itemInfo.size * 2.15f)).coerceIn(-1f, 1f)
                        } else {
                            0f
                        }
                        val absFraction = abs(distanceFraction)
                        alpha = (1f - absFraction * 0.72f).coerceIn(0.24f, 1f)
                        val scale = 1f - absFraction * 0.14f
                        scaleX = scale
                        scaleY = scale
                        rotationX = distanceFraction * -18f
                        cameraDistance = 12f * density
                    },
                )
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

    val thumbGloss = remember(palette.isDark) {
        Brush.verticalGradient(
            colors = if (palette.isDark) {
                listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.02f))
            } else {
                listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.0f))
            },
        )
    }

    val thumbBorder = remember(palette.isDark) {
        Brush.verticalGradient(
            colors = if (palette.isDark) {
                listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f))
            } else {
                listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.06f))
            },
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.5.dp, trackBorderColor, CircleShape)
            .padding(3.dp)
            .systemGestureExclusion()
            .pointerInput(count) {
                var lastHapticIdx = currentSelected ?: 0
                val cancelAboveY = -28.dp.toPx()
                detectStrictHorizontalScrub(
                    cancelAboveYPx = cancelAboveY,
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
                    onHorizontalDrag = { pos ->
                        val slotPx = size.width.toFloat() / count
                        val rawPos = (pos.x / slotPx) - 0.5f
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
            val minItemHeight = (height - 6.dp).coerceAtLeast(28.dp)
            segmentedItems.forEachIndexed { index, item ->
                SegmentedControlItem(
                    item = item,
                    index = index,
                    isSelected = selectedIndex == index,
                    selectedTextColor = selectedTextColor,
                    unselectedTextColor = unselectedTextColor,
                    minHeight = minItemHeight,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(index)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SegmentedControlItem(
    item: SegmentedItem,
    index: Int,
    isSelected: Boolean,
    selectedTextColor: Color,
    unselectedTextColor: Color,
    minHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) selectedTextColor else unselectedTextColor,
        animationSpec = EverthingMotion.effectsTween(150),
        label = "segTextColor_$index",
    )
    val badgeAlphaState = animateFloatAsState(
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
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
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
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.graphicsLayer {
                        alpha = badgeAlphaState.value
                    },
                )
            }
        }
    }
}

/**
 * Unified two-level picker for primary category + optional fine-grained subcategory.
 * Aligned with Settings -> Category Management B2 grouped-list visual language,
 * and persists newly added custom subcategories directly into the category.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorySubcategoryPickerSheet(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    selectedSubcategory: String?,
    onSelect: (categoryId: Long, subcategory: String?) -> Unit,
    onAddCategory: (String, onCreated: (Long) -> Unit) -> Unit,
    onAddSubcategory: (categoryId: Long, subcategory: String) -> Unit = { _, _ -> },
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
    var addingCustomSub by remember { mutableStateOf(false) }
    var customSubText by remember { mutableStateOf("") }
    var addingCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    val categoryRowState = rememberLazyListState()
    val subScrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val searchMatches = remember(categories, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else buildList {
            for (cat in categories) {
                val catMatched = cat.name.lowercase().contains(q)
                val subs = com.dalean.everthing.domain.classification.CategoryTaxonomy.presetsFor(cat)
                if (catMatched) {
                    add(Triple(cat.id, cat.name, null as String?))
                }
                for (sub in subs) {
                    if (catMatched || sub.lowercase().contains(q)) {
                        add(Triple(cat.id, cat.name, sub))
                    }
                }
            }
        }
    }

    val activeCategory = categories.firstOrNull { it.id == activeCategoryId }
    val presets = remember(activeCategory?.id, activeCategory?.name, activeCategory?.subcategories) {
        activeCategory?.let { com.dalean.everthing.domain.classification.CategoryTaxonomy.presetsFor(it) }.orEmpty()
    }
    val displayPresets = remember(presets, activeCategoryId, selectedCategoryId, selectedSubcategory) {
        val currentCustom = selectedSubcategory?.trim()?.takeIf {
            it.isNotEmpty() && activeCategoryId == selectedCategoryId && it !in presets
        }
        if (currentCustom != null) listOf(currentCustom) + presets else presets
    }

    LaunchedEffect(activeCategoryId, categories, addingCategory) {
        if (!addingCategory) {
            addingCustomSub = false
            customSubText = ""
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
        AnimatedContent(
            targetState = addingCategory,
            transitionSpec = { EverthingMotion.sheetStepTransition(forward = targetState) },
            label = "categorySubSheetMode",
        ) { isAdding ->
            if (isAdding) {
                val canCreate = newCategoryName.trim().isNotEmpty()
                val newCatFocusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    delay(120L)
                    runCatching { newCatFocusRequester.requestFocus() }
                }
                fun submitNewCategory() {
                    val trimmed = newCategoryName.trim()
                    if (trimmed.isNotEmpty()) {
                        onAddCategory(trimmed) { createdId ->
                            activeCategoryId = createdId
                            addingCategory = false
                            newCategoryName = ""
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Classic iOS navigation bar aligned with Category Management B2
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 34.dp),
                    ) {
                        Text(
                            text = "返回",
                            fontSize = 15.sp,
                            color = palette.textSecondary,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    addingCategory = false
                                    newCategoryName = ""
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                        )
                        Text(
                            text = "新建大类",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        Text(
                            text = "完成",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canCreate) palette.accent else palette.textTertiary.copy(alpha = 0.45f),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = canCreate, onClick = ::submitNewCategory)
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "大类名称",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = EverthingDimens.ItemCardRadius,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (newCategoryName.isEmpty()) {
                                    Text(
                                        text = "输入大类名称",
                                        fontSize = 15.5.sp,
                                        color = palette.textTertiary.copy(alpha = 0.72f),
                                    )
                                }
                                BasicTextField(
                                    value = newCategoryName,
                                    onValueChange = { newCategoryName = it.replace("\n", "").take(12) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { submitNewCategory() }),
                                    textStyle = LocalTextStyle.current.copy(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                    ),
                                    cursorBrush = SolidColor(palette.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(newCatFocusRequester),
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "选择分类",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.secondaryContainer)
                                .clickable { addingCategory = true }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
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
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                            )
                        }
                    }

                    // Search bar: matches both primary categories & subcategories
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.card)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = IosIcons.Search,
                            contentDescription = null,
                            tint = palette.textTertiary,
                            modifier = Modifier.size(16.dp),
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "搜索大类或细分类",
                                    fontSize = 14.sp,
                                    color = palette.textTertiary,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(
                                    fontSize = 14.sp,
                                    color = palette.textPrimary,
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = IosIcons.Close,
                                contentDescription = "清除搜索",
                                tint = palette.textTertiary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { searchQuery = "" },
                            )
                        }
                    }

                    if (searchQuery.isNotBlank()) {
                        IosCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            cornerRadius = EverthingDimens.ItemCardRadius,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            if (searchMatches.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "未找到匹配分类",
                                        fontSize = 13.5.sp,
                                        color = palette.textTertiary,
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                    searchMatches.forEachIndexed { idx, (catId, catName, sub) ->
                                        if (idx > 0) IosGroupedDivider()
                                        val isMatchSelected = catId == selectedCategoryId && sub == selectedSubcategory
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    dismissAnd { onSelect(catId, sub) }
                                                }
                                                .padding(horizontal = 16.dp, vertical = 13.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Text(
                                                    text = sub ?: catName,
                                                    fontSize = 15.sp,
                                                    fontWeight = if (isMatchSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = if (sub != null) catName else "大类",
                                                    fontSize = 12.sp,
                                                    color = palette.textTertiary,
                                                )
                                            }
                                            if (isMatchSelected) {
                                                Icon(
                                                    imageVector = IosIcons.Check,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                    // Level 1: Primary category strip (ordered by user's drag-reordered sortOrder)
                    val catPillShape = if (palette.isVintage) RoundedCornerShape(10.dp) else CircleShape
                    LazyRow(
                        state = categoryRowState,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        lazyRowItems(categories, key = { it.id }) { cat ->
                            val active = cat.id == activeCategoryId
                            val vintageBorder = if (palette.isVintage && !active) {
                                Modifier.border(0.75.dp, palette.frameBorderOuter, catPillShape)
                            } else {
                                Modifier
                            }
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(catPillShape)
                                    .background(if (active) palette.accent else palette.card)
                                    .then(vintageBorder)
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

                    // Level 2: Clean grouped list of subcategories (matches Category Management B2)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = activeCategory?.let { "${it.name} · 细分类" } ?: "细分类",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                        IosCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            cornerRadius = EverthingDimens.ItemCardRadius,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Column(modifier = Modifier.verticalScroll(subScrollState)) {
                                val isNoSubSelected = activeCategoryId == selectedCategoryId && selectedSubcategory.isNullOrBlank()
                                CategorySheetRow(
                                    label = "不设细分类",
                                    selected = isNoSubSelected,
                                    subtle = !isNoSubSelected,
                                    onClick = {
                                        if (activeCategoryId != 0L) {
                                            dismissAnd {
                                                onSelect(activeCategoryId, null)
                                                onDismiss()
                                            }
                                        }
                                    },
                                )

                                displayPresets.forEach { sub ->
                                    IosGroupedDivider()
                                    val active = activeCategoryId == selectedCategoryId && selectedSubcategory == sub
                                    CategorySheetRow(
                                        label = sub,
                                        selected = active,
                                        onClick = {
                                            if (activeCategoryId != 0L) {
                                                dismissAnd {
                                                    onSelect(activeCategoryId, sub)
                                                    onDismiss()
                                                }
                                            }
                                        },
                                    )
                                }

                                IosGroupedDivider()

                                val trimmedCustom = customSubText.trim()
                                val canSubmitCustom = trimmedCustom.isNotEmpty() && activeCategoryId != 0L
                                fun submitCustomSub() {
                                    if (canSubmitCustom) {
                                        onAddSubcategory(activeCategoryId, trimmedCustom)
                                        dismissAnd {
                                            onSelect(activeCategoryId, trimmedCustom)
                                            onDismiss()
                                        }
                                    }
                                }

                                if (addingCustomSub) {
                                    val subInputFocus = remember { FocusRequester() }
                                    LaunchedEffect(Unit) {
                                        delay(40L)
                                        subScrollState.animateScrollTo(subScrollState.maxValue)
                                        runCatching { subInputFocus.requestFocus() }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            if (customSubText.isEmpty()) {
                                                Text(
                                                    text = "输入新细分类名称",
                                                    fontSize = 15.sp,
                                                    color = palette.textTertiary.copy(alpha = 0.72f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            BasicTextField(
                                                value = customSubText,
                                                onValueChange = { customSubText = it.replace("\n", "").take(12) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                keyboardActions = KeyboardActions(onDone = { submitCustomSub() }),
                                                textStyle = LocalTextStyle.current.copy(
                                                    fontSize = 15.sp,
                                                    color = palette.textPrimary,
                                                ),
                                                cursorBrush = SolidColor(palette.accent),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .focusRequester(subInputFocus),
                                            )
                                        }
                                        Text(
                                            text = "确定",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (canSubmitCustom) palette.accent else palette.textTertiary.copy(alpha = 0.45f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = canSubmitCustom, onClick = ::submitCustomSub)
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                addingCustomSub = true
                                                scope.launch {
                                                    delay(40L)
                                                    subScrollState.animateScrollTo(subScrollState.maxValue)
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = IosIcons.Add,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "添加细分类",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.accent,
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
    }
}

@Composable
private fun CategorySheetRow(
    label: String,
    selected: Boolean,
    subtle: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (subtle) palette.textSecondary else palette.textPrimary,
        )
        if (selected) {
            Icon(
                imageVector = IosIcons.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IosConfirmSheet(
    title: String? = null,
    message: String? = null,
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
                role = IosCardRole.OVERLAY,
            ) {
                if (!title.isNullOrBlank() || !message.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (!title.isNullOrBlank()) {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!message.isNullOrBlank()) {
                            Text(
                                text = message,
                                fontSize = 12.5.sp,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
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
                role = IosCardRole.OVERLAY,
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

@Composable
fun BackupImportModeSheet(
    summaryText: String?,
    onSelectMerge: () -> Unit,
    onSelectOverwrite: () -> Unit,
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
                role = IosCardRole.OVERLAY,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "选择导入方式",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    if (!summaryText.isNullOrBlank()) {
                        Text(
                            text = summaryText,
                            fontSize = 12.5.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            dismissAnd {
                                onDismiss()
                                onSelectMerge()
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "合并导入（保留本地）",
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                    )
                    Text(
                        text = "跳过重复项，保留现有记录与外观设置",
                        fontSize = 12.sp,
                        color = palette.textTertiary,
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            dismissAnd {
                                onDismiss()
                                onSelectOverwrite()
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "覆盖恢复（清空本地）",
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.red,
                    )
                    Text(
                        text = "清空当前所有数据并按备份完整还原",
                        fontSize = 12.sp,
                        color = palette.textTertiary,
                    )
                }
            }

            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(0.dp),
                role = IosCardRole.OVERLAY,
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
 * Stamp-album blank slot empty state:
 * - Vintage Stamp skin: genuine serrated blank postage stamp with letterpress double frame & edge grains
 * - Default Minimal skin: calm hairline-framed card aligned with Hero & item card geometry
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
    val cardHeight = if (hint != null) 160.dp else 132.dp

    if (isVintage) {
        val paperFill = palette.card.copy(alpha = if (palette.isDark) 0.90f else 0.96f)
        val pressInkColor = if (palette.isDark) {
            Color(0xFFCBB89E).copy(alpha = 0.50f)
        } else {
            Color(0xFF7D6955).copy(alpha = 0.54f)
        }
        val interactiveModifier = if (onClick != null) {
            Modifier
                .iosPressScale(interactionSource = interactionSource, pressedScale = 0.985f)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
        } else {
            Modifier
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(cardHeight)
                .then(interactiveModifier)
                .vintageStampPaperSurface(
                    paperColor = paperFill,
                    edgeColor = palette.frameBorderInner,
                    isDark = palette.isDark,
                    toothRadius = 3.2.dp,
                    toothPitch = 10.5.dp,
                )
                .vintageStampInnerFrame(
                    inkColor = pressInkColor,
                    paperColor = paperFill,
                    inset = 10.dp,
                    bottomInset = 10.dp,
                    seed = title.hashCode(),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 28.dp),
            ) {
                if (onClick != null) {
                    Icon(
                        imageVector = IosIcons.Add,
                        contentDescription = null,
                        tint = pressInkColor.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp,
                    color = palette.textSecondary.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                )
                if (!hint.isNullOrBlank()) {
                    Text(
                        text = hint,
                        fontSize = 12.sp,
                        color = palette.textTertiary.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    } else {
        val cornerRadius = EverthingDimens.ItemCardRadius
        val shape = RoundedCornerShape(cornerRadius)
        val fillColor = palette.card.copy(alpha = if (palette.isDark) 0.72f else 0.86f)
        val borderColor = palette.hairline.copy(alpha = if (palette.isDark) 0.85f else 0.9f)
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
                .height(cardHeight)
                .then(interactiveModifier)
                .background(fillColor)
                .border(0.8.dp, borderColor, shape),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 24.dp),
            ) {
                if (onClick != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(palette.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = IosIcons.Add,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                )
                if (!hint.isNullOrBlank()) {
                    Text(
                        text = hint,
                        fontSize = 12.sp,
                        color = palette.textTertiary.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                    )
                }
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
    alignEnd: Boolean = false,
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
                var x = when {
                    centerHorizontally -> ((layoutWidth - rowW) / 2).coerceAtLeast(0)
                    alignEnd -> (layoutWidth - rowW).coerceAtLeast(0)
                    else -> 0
                }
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
 * Directional horizontal scrub recognizer for floating docks and sliding segmented controls:
 * - Requires clear horizontal intent (`|dx| > touchSlop && |dx| >= |dy| * 1.4f`) before locking,
 *   so vertical scrolls and bottom swipe-up home/recents gestures are never hijacked.
 * - Cancels cleanly if the finger moves sharply upward above [cancelAboveYPx].
 */
internal suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectStrictHorizontalScrub(
    cancelAboveYPx: Float = Float.NEGATIVE_INFINITY,
    onDragStart: (androidx.compose.ui.geometry.Offset) -> Unit,
    onHorizontalDrag: (androidx.compose.ui.geometry.Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var locked = false
        var totalDx = 0f
        var totalDy = 0f
        var lastPos = down.position
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                if (locked) onDragEnd()
                break
            }
            val pos = change.position
            val stepDx = pos.x - lastPos.x
            val stepDy = pos.y - lastPos.y
            lastPos = pos
            if (!locked) {
                if (change.isConsumed) break
                totalDx += stepDx
                totalDy += stepDy
                val absX = kotlin.math.abs(totalDx)
                val absY = kotlin.math.abs(totalDy)
                if (absY > slop && absY * 1.4f > absX) {
                    break
                }
                if (absX > slop && absX >= absY * 1.4f) {
                    locked = true
                    change.consume()
                    onDragStart(pos)
                }
            } else {
                if (pos.y < cancelAboveYPx) {
                    onDragCancel()
                    break
                }
                change.consume()
                onHorizontalDrag(pos)
            }
        }
    }
}

/**
 * Top edge status-bar protection overlay: keeps system status bar (clock, battery, icons)
 * clearly legible over edge-to-edge scrolling content without harsh rectangular clipping.
 */
@Composable
fun StatusBarFadeOverlay(
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val density = LocalDensity.current
    val statusBarHeight = with(density) {
        WindowInsets.statusBars.getTop(this).toDp()
    }
    if (statusBarHeight <= 0.dp) return
    val fadeHeight = 10.dp
    val totalHeight = statusBarHeight + fadeHeight
    val solidStop = (statusBarHeight / totalHeight).coerceIn(0.55f, 0.92f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .background(
                Brush.verticalGradient(
                    0.0f to palette.background,
                    solidStop to palette.background.copy(alpha = 0.96f),
                    1.0f to palette.background.copy(alpha = 0f),
                )
            ),
    )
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

        val scrimPlaceables = subcompose("status_scrim") {
            StatusBarFadeOverlay()
        }.map { it.measure(constraints.copy(minHeight = 0)) }

        layout(constraints.maxWidth, constraints.maxHeight) {
            contentPlaceables.forEach { it.placeRelative(0, 0) }
            heroPlaceables.forEach { placeable ->
                placeable.placeRelativeWithLayer(0, 0) {
                    translationY = heroTranslationYPx()
                }
            }
            scrimPlaceables.forEach { it.placeRelative(0, 0) }
        }
    }
}
