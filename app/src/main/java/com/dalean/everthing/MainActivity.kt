package com.dalean.everthing

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import com.dalean.everthing.data.model.AppSkin
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.ThemeMode
import com.dalean.everthing.data.model.WishlistItemEntity
import com.dalean.everthing.data.storage.BackupImportMode
import com.dalean.everthing.data.storage.BackupPayload
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.domain.LineageCalculator
import com.dalean.everthing.reminder.ReminderNotifier
import com.dalean.everthing.ui.MainViewModel
import com.dalean.everthing.ui.components.AppearanceTransitionHost
import com.dalean.everthing.ui.components.BackupImportModeSheet
import com.dalean.everthing.ui.components.Haptics
import com.dalean.everthing.ui.components.IosConfirmSheet
import com.dalean.everthing.ui.components.IosToastHost
import com.dalean.everthing.ui.components.LiquidGlassBottomBar
import com.dalean.everthing.ui.components.MainTab
import com.dalean.everthing.ui.components.ToastTone
import com.dalean.everthing.ui.components.showIosToast
import com.dalean.everthing.ui.screens.AddEditScreen
import com.dalean.everthing.ui.screens.AssetSearchScreen
import com.dalean.everthing.ui.screens.AssetsScreen
import com.dalean.everthing.ui.screens.BatchOcrScreen
import com.dalean.everthing.ui.screens.EntryKind
import com.dalean.everthing.ui.screens.ItemDetailScreen
import com.dalean.everthing.ui.screens.SettingsScreen
import com.dalean.everthing.ui.screens.TrendsScreen
import com.dalean.everthing.ui.screens.WishlistScreen
import com.dalean.everthing.ui.screens.WishlistSearchScreen
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.EverthingTheme
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import com.dalean.everthing.widget.WidgetUpdater
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private sealed interface OverlayRoute {
    data object AssetSearch : OverlayRoute
    data object WishlistSearch : OverlayRoute
    data class ItemDetail(val itemId: Long) : OverlayRoute
    data class AddEdit(
        val initialKind: EntryKind,
        val allowSwitchKind: Boolean,
        val editingAsset: ItemEntity? = null,
        val editingWishlist: WishlistItemEntity? = null,
        val predecessorItem: ItemWithDetails? = null,
        val pendingOcrUri: Uri? = null,
    ) : OverlayRoute
    data class BatchOcr(val uris: List<Uri>) : OverlayRoute
}

private data class OverlayEntry(
    val id: Long,
    val route: OverlayRoute,
)

private class OverlayLayerState(
    val entry: OverlayEntry,
    val anim: Animatable<Float, AnimationVector1D>,
    isExiting: Boolean = false,
) {
    var isExiting by mutableStateOf(isExiting)
}

class MainActivity : ComponentActivity() {

    private val sharedImageUri = MutableStateFlow<Uri?>(null)
    private val sharedMultipleImageUris = MutableStateFlow<List<Uri>?>(null)
    private val pendingOpenItemId = MutableStateFlow<Long?>(null)

    private val viewModel: MainViewModel by viewModels {
        val app = application as EverthingApplication
        MainViewModel.Factory(app.repository, app.settingsStore)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val incomingImageUri by sharedImageUri.collectAsStateWithLifecycle()
            val incomingMultipleUris by sharedMultipleImageUris.collectAsStateWithLifecycle()
            val incomingItemId by pendingOpenItemId.collectAsStateWithLifecycle()
            val isDark = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val appSkin = state.settings.appSkin

            val windowBgColor = when (appSkin) {
                AppSkin.DEFAULT -> if (isDark) android.graphics.Color.BLACK else 0xFFF2F2F7.toInt()
                AppSkin.VINTAGE_STAMP -> if (isDark) 0xFF181715.toInt() else 0xFFF4F1EA.toInt()
            }
            var lastWindowBgColor by remember { mutableIntStateOf(0) }
            SideEffect {
                if (lastWindowBgColor != windowBgColor) {
                    lastWindowBgColor = windowBgColor
                    window.decorView.setBackgroundColor(windowBgColor)
                }
            }

            LaunchedEffect(isDark, appSkin) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                    },
                )
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshTodayDate()
                        WidgetUpdater.refreshAllAsync(this@MainActivity)
                        lifecycleScope.launch(Dispatchers.IO) {
                            runCatching { ReminderNotifier.checkAndNotify(this@MainActivity) }
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            AppearanceTransitionHost {
                EverthingTheme(
                    themeMode = state.settings.themeMode,
                    appSkin = appSkin,
                ) {
                    EverthingAppRoot(
                        viewModel = viewModel,
                        sharedImageUri = incomingImageUri,
                        onConsumeSharedImage = { sharedImageUri.value = null },
                        sharedMultipleImageUris = incomingMultipleUris,
                        onConsumeSharedMultipleImages = { sharedMultipleImageUris.value = null },
                        pendingOpenItemId = incomingItemId,
                        onConsumeOpenItemId = { pendingOpenItemId.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val openItemId = intent?.getLongExtra(ReminderNotifier.EXTRA_OPEN_ITEM_ID, -1L) ?: -1L
        if (openItemId > 0L) {
            pendingOpenItemId.value = openItemId
            return
        }
        if (intent?.type?.startsWith("image/") != true) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    sharedImageUri.value = uri
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris: List<Uri> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
                }
                if (uris.size == 1) {
                    sharedImageUri.value = uris.first()
                } else if (uris.size > 1) {
                    sharedMultipleImageUris.value = uris.take(10)
                }
            }
        }
    }
}

@Composable
private fun EverthingAppRoot(
    viewModel: MainViewModel,
    sharedImageUri: Uri?,
    onConsumeSharedImage: () -> Unit,
    sharedMultipleImageUris: List<Uri>?,
    onConsumeSharedMultipleImages: () -> Unit,
    pendingOpenItemId: Long?,
    onConsumeOpenItemId: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalEverthingPalette.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backdrop = rememberLayerBackdrop {
        drawRect(palette.background)
        drawContent()
    }

    var selectedTab by remember { mutableStateOf(MainTab.ASSETS) }
    var nextOverlayId by remember { mutableLongStateOf(1L) }
    val layers = remember { mutableStateListOf<OverlayLayerState>() }
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImportPreview by remember { mutableStateOf<BackupPayload?>(null) }

    // Persistent tab scroll & expansion states (preserved across tab switches)
    val assetsGridState = rememberLazyGridState()
    val wishlistListState = rememberLazyListState()
    val trendsListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    var trendsExpandedChains by remember { mutableStateOf(setOf<Long>()) }
    var trendsChartAnimatedOnce by remember { mutableStateOf(false) }

    val backGuards = remember { mutableMapOf<Long, () -> Boolean>() }

    fun activeTopLayer(): OverlayLayerState? = layers.lastOrNull { !it.isExiting }

    fun popLayer(layer: OverlayLayerState, onFinished: (() -> Unit)? = null) {
        if (layer.isExiting) return
        layer.isExiting = true
        val isModal = layer.entry.route is OverlayRoute.AddEdit || layer.entry.route is OverlayRoute.BatchOcr
        val spec = if (isModal) {
            EverthingMotion.sheetSpring(isVintage = palette.isVintage, visibilityThreshold = 0.001f)
        } else {
            EverthingMotion.pageSpring(isVintage = palette.isVintage, visibilityThreshold = 0.001f)
        }
        scope.launch {
            layer.anim.animateTo(
                targetValue = 0f,
                animationSpec = spec,
            )
            layers.remove(layer)
            backGuards.remove(layer.entry.id)
            onFinished?.invoke()
        }
    }

    fun pushRoute(route: OverlayRoute) {
        if (activeTopLayer()?.entry?.route == route) return
        if (route is OverlayRoute.ItemDetail) {
            val existingIdx = layers.indexOfLast { !it.isExiting && it.entry.route == route }
            if (existingIdx >= 0) {
                val activeAbove = layers.drop(existingIdx + 1).filter { !it.isExiting }
                if (activeAbove.isNotEmpty()) {
                    val top = activeAbove.last()
                    activeAbove.dropLast(1).forEach {
                        layers.remove(it)
                        backGuards.remove(it.entry.id)
                    }
                    popLayer(top)
                }
                return
            }
        }
        val entry = OverlayEntry(id = nextOverlayId++, route = route)
        val layer = OverlayLayerState(entry = entry, anim = Animatable(0f))
        layers.add(layer)
        val isModal = route is OverlayRoute.AddEdit || route is OverlayRoute.BatchOcr
        val spec = if (isModal) {
            EverthingMotion.sheetSpring(isVintage = palette.isVintage, visibilityThreshold = 0.001f)
        } else {
            EverthingMotion.pageSpring(isVintage = palette.isVintage, visibilityThreshold = 0.001f)
        }
        scope.launch {
            // Wait one vsync so first-frame composition & layout finish offscreen before starting spring
            withFrameNanos { }
            if (!layer.isExiting) {
                layer.anim.animateTo(
                    targetValue = 1f,
                    animationSpec = spec,
                )
            }
        }
    }

    fun popRoute(startFromPredictive: Boolean = false) {
        val top = activeTopLayer() ?: return
        if (startFromPredictive && predictiveBackProgress > 0f) {
            val startValue = (1f - predictiveBackProgress).coerceIn(0f, 1f)
            predictiveBackProgress = 0f
            scope.launch {
                top.anim.snapTo(startValue)
                popLayer(top)
            }
        } else {
            popLayer(top)
        }
    }

    fun clearOverlays(onFinished: (() -> Unit)? = null) {
        val active = layers.filter { !it.isExiting }
        if (active.isEmpty()) {
            onFinished?.invoke()
            return
        }
        val top = active.last()
        // Remove hidden lower layers immediately so only top animates down cleanly
        active.dropLast(1).forEach {
            layers.remove(it)
            backGuards.remove(it.entry.id)
        }
        popLayer(top, onFinished)
    }

    fun removeItemFromStack(itemId: Long) {
        val matching = layers.filter {
            val r = it.entry.route
            r is OverlayRoute.ItemDetail && r.itemId == itemId && !it.isExiting
        }
        if (matching.isEmpty()) return
        val top = activeTopLayer()
        matching.forEach { layer ->
            if (layer == top) {
                popLayer(layer)
            } else {
                layers.remove(layer)
                backGuards.remove(layer.entry.id)
            }
        }
    }

    LaunchedEffect(sharedImageUri) {
        if (sharedImageUri != null) {
            onConsumeSharedImage()
            pushRoute(
                OverlayRoute.AddEdit(
                    initialKind = EntryKind.ASSET,
                    allowSwitchKind = true,
                    pendingOcrUri = sharedImageUri,
                )
            )
        }
    }

    LaunchedEffect(sharedMultipleImageUris) {
        if (!sharedMultipleImageUris.isNullOrEmpty()) {
            onConsumeSharedMultipleImages()
            pushRoute(OverlayRoute.BatchOcr(sharedMultipleImageUris))
        }
    }

    LaunchedEffect(pendingOpenItemId) {
        if (pendingOpenItemId != null) {
            onConsumeOpenItemId()
            pushRoute(OverlayRoute.ItemDetail(pendingOpenItemId))
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri) { result ->
                scope.launch {
                    result.onSuccess {
                        snackbarHostState.showIosToast("备份已导出", ToastTone.SUCCESS)
                    }.onFailure {
                        snackbarHostState.showIosToast("导出失败：${it.message}", ToastTone.ERROR)
                    }
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackup(uri) { inspectRes ->
                inspectRes.onSuccess { payload ->
                    pendingImportPreview = payload
                    pendingImportUri = uri
                }.onFailure { err ->
                    scope.launch {
                        snackbarHostState.showIosToast("无法读取备份：${err.message}", ToastTone.ERROR)
                    }
                }
            }
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gestureBottom = WindowInsets.systemGestures.asPaddingValues().calculateBottomPadding()
    val dockBottomClearance = maxOf(navBarBottom + 14.dp, gestureBottom + 6.dp)
    val listBottomPadding = EverthingDimens.DockHeight + dockBottomClearance + 18.dp
    val modalTopShape = remember { RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp) }
    val backCardShape = remember { RoundedCornerShape(18.dp) }

    val hasActiveOverlay by remember { derivedStateOf { layers.any { !it.isExiting } } }
    PredictiveBackHandler(enabled = hasActiveOverlay) { progressFlow ->
        try {
            progressFlow.collect { event ->
                predictiveBackProgress = event.progress
            }
            val top = activeTopLayer()
            val guard = top?.let { backGuards[it.entry.id] }
            if (guard != null && guard()) {
                // Guard opened discard confirmation dialog; smoothly snap back
                val snapAnim = Animatable(predictiveBackProgress)
                snapAnim.animateTo(0f, animationSpec = EverthingMotion.pageSpring(isVintage = palette.isVintage)) {
                    predictiveBackProgress = value
                }
            } else {
                popRoute(startFromPredictive = true)
            }
        } catch (_: CancellationException) {
            val snapAnim = Animatable(predictiveBackProgress)
            snapAnim.animateTo(0f, animationSpec = EverthingMotion.pageSpring(isVintage = palette.isVintage)) {
                predictiveBackProgress = value
            }
        }
    }

    fun effectiveProgress(layer: OverlayLayerState): Float {
        val isTopActive = layer == activeTopLayer()
        return if (isTopActive && !layer.isExiting) {
            (layer.anim.value * (1f - predictiveBackProgress)).coerceIn(0f, 1f)
        } else {
            layer.anim.value.coerceIn(0f, 1f)
        }
    }

    fun isLayerCoveredByHigher(layerIndex: Int): Boolean {
        for (i in (layerIndex + 1) until layers.size) {
            val higher = layers[i]
            if (!higher.isExiting && effectiveProgress(higher) >= 0.999f) {
                return true
            }
        }
        return false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (palette.isDark) Color.Black else Color(0xFF1C1C1E))
    ) {
        val firstOverlay = layers.firstOrNull()

        // Persistent root tab layer (hidden cleanly via alpha=0 when covered; never detaches layerBackdrop)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val covered = isLayerCoveredByHigher(-1)
                    alpha = if (covered) 0f else 1f
                    val upper = firstOverlay
                    if (!covered && upper != null) {
                        val p = effectiveProgress(upper)
                        if (upper.entry.route is OverlayRoute.AddEdit || upper.entry.route is OverlayRoute.BatchOcr) {
                            val s = 1f - 0.055f * p
                            scaleX = s
                            scaleY = s
                            translationY = 8.dp.toPx() * p
                            if (p > 0.001f) {
                                clip = true
                                shape = backCardShape
                            }
                        } else {
                            translationX = -size.width * 0.18f * p
                        }
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background)
                    .then(if (!palette.isVintage) Modifier.layerBackdrop(backdrop) else Modifier)
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val slide = tween<IntOffset>(
                            durationMillis = if (palette.isVintage) 290 else EverthingMotion.DURATION_STANDARD,
                            easing = EverthingMotion.PageEase,
                        )
                        val forward = targetState.ordinal > initialState.ordinal
                        if (forward) {
                            (slideInHorizontally(slide) { (it * 0.08f).toInt() } + fadeIn(EverthingMotion.effectsTween(260))) togetherWith
                                (slideOutHorizontally(slide) { -(it * 0.05f).toInt() } + fadeOut(EverthingMotion.microTween()))
                        } else {
                            (slideInHorizontally(slide) { -(it * 0.08f).toInt() } + fadeIn(EverthingMotion.effectsTween(260))) togetherWith
                                (slideOutHorizontally(slide) { (it * 0.05f).toInt() } + fadeOut(EverthingMotion.microTween()))
                        }
                    },
                    label = "mainTabTransition",
                ) { tab ->
                    when (tab) {
                        MainTab.ASSETS -> AssetsScreen(
                            state = state,
                            bottomPadding = listBottomPadding,
                            gridState = assetsGridState,
                            resolveImage = viewModel::resolveImageFile,
                            onToggleStatus = viewModel::toggleStatusFilter,
                            onOpenSearch = {
                                pushRoute(OverlayRoute.AssetSearch)
                            },
                            onItemClick = { detail ->
                                pushRoute(OverlayRoute.ItemDetail(detail.item.id))
                            },
                            onAddClick = {
                                pushRoute(
                                    OverlayRoute.AddEdit(
                                        initialKind = EntryKind.ASSET,
                                        allowSwitchKind = true,
                                    )
                                )
                            },
                            onQuickCheckIn = { detail ->
                                Haptics.click(view)
                                viewModel.addUsageLog(detail.item.id) { insertedId ->
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val res = snackbarHostState.showIosToast(
                                            message = "已记录「${detail.item.name}」+1",
                                            tone = ToastTone.SUCCESS,
                                            actionLabel = "撤销",
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.deleteUsageLog(insertedId)
                                        }
                                    }
                                }
                            },
                        )

                        MainTab.WISHLIST -> WishlistScreen(
                            state = state,
                            bottomPadding = listBottomPadding,
                            listState = wishlistListState,
                            resolveImage = viewModel::resolveImageFile,
                            onSelectFilter = viewModel::setWishlistFilter,
                            onOpenSearch = {
                                pushRoute(OverlayRoute.WishlistSearch)
                            },
                            onAddClick = {
                                pushRoute(
                                    OverlayRoute.AddEdit(
                                        initialKind = EntryKind.WISHLIST,
                                        allowSwitchKind = true,
                                    )
                                )
                            },
                            onOpenAsset = { itemId ->
                                pushRoute(OverlayRoute.ItemDetail(itemId))
                            },
                            onEditWishlist = { entry ->
                                pushRoute(
                                    OverlayRoute.AddEdit(
                                        initialKind = EntryKind.WISHLIST,
                                        allowSwitchKind = false,
                                        editingWishlist = entry.wishlist,
                                    )
                                )
                            },
                            onConvertToAsset = { entry, actualPrice, date, mode, replacedId, markStatus, resaleCents ->
                                viewModel.convertWishlistToAsset(
                                    wishlist = entry.wishlist,
                                    actualPriceCents = actualPrice,
                                    purchaseDate = date,
                                    calcMode = mode,
                                    replacedItemId = replacedId,
                                    markReplacedStatus = markStatus,
                                    replacedResaleCents = resaleCents,
                                ) {
                                    Haptics.success(view)
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showIosToast("已转入资产", ToastTone.SUCCESS)
                                    }
                                }
                            },
                            onMarkDropped = { entry ->
                                Haptics.success(view)
                                viewModel.markWishlistDropped(entry.wishlist)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showIosToast(
                                        "已解毒，省下 ¥${CostCalculator.formatYuan(entry.wishlist.estimatedPrice)}",
                                        ToastTone.SUCCESS,
                                    )
                                }
                            },
                            onRestorePending = { entry ->
                                viewModel.restoreWishlistPending(entry.wishlist)
                            },
                            onDeleteWishlist = { entry ->
                                viewModel.deleteWishlistItem(entry.wishlist)
                            },
                        )

                        MainTab.TRENDS -> TrendsScreen(
                            state = state,
                            bottomPadding = listBottomPadding,
                            listState = trendsListState,
                            expandedChainRoots = trendsExpandedChains,
                            onToggleChainRoot = { rootId ->
                                trendsExpandedChains = if (rootId in trendsExpandedChains) {
                                    trendsExpandedChains - rootId
                                } else {
                                    trendsExpandedChains + rootId
                                }
                            },
                            hasPlayedChartEntry = trendsChartAnimatedOnce,
                            onChartEntryPlayed = { trendsChartAnimatedOnce = true },
                            onItemClick = { detail ->
                                pushRoute(OverlayRoute.ItemDetail(detail.item.id))
                            },
                            onLinkLineageSuggestion = { suggestion, orderedIds ->
                                Haptics.success(view)
                                viewModel.linkItemsAsLineage(
                                    orderedItemIds = orderedIds,
                                    retireActivePredecessors = true,
                                ) { snapshots ->
                                    orderedIds.firstOrNull()?.let { rootId ->
                                        trendsExpandedChains = trendsExpandedChains + rootId
                                    }
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val res = snackbarHostState.showIosToast(
                                            message = "已关联「${suggestion.displayTitle}」共 ${orderedIds.size} 代",
                                            tone = ToastTone.SUCCESS,
                                            actionLabel = if (snapshots.isNotEmpty()) "撤销" else null,
                                        )
                                        if (res == SnackbarResult.ActionPerformed && snapshots.isNotEmpty()) {
                                            viewModel.restoreLineageSnapshots(snapshots)
                                        }
                                    }
                                }
                            },
                            onDismissLineageSuggestion = { suggestion ->
                                viewModel.dismissLineageSuggestion(suggestion.key)
                            },
                            onUnlinkItemFromLineage = { detail ->
                                viewModel.unlinkItemFromLineage(detail.item.id) {
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showIosToast(
                                            "已将「${detail.item.name}」移出换代链",
                                            ToastTone.INFO,
                                        )
                                    }
                                }
                            },
                            onDissolveLineageChain = { chain, restoreRetired ->
                                viewModel.dissolveLineageChain(
                                    itemIds = chain.items.map { it.item.id },
                                    subcategory = chain.subcategoryLabel,
                                    restoreRetiredToActive = restoreRetired,
                                ) {
                                    trendsExpandedChains = trendsExpandedChains - chain.rootId
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showIosToast(
                                            "已解散「${chain.displayTitle}」换代链",
                                            ToastTone.INFO,
                                        )
                                    }
                                }
                            },
                        )

                        MainTab.SETTINGS -> SettingsScreen(
                            state = state,
                            bottomPadding = listBottomPadding,
                            listState = settingsListState,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetAppSkin = viewModel::setAppSkin,
                            onSetCooldownDays = viewModel::setDefaultCooldownDays,
                            onSetRemindersEnabled = viewModel::setRemindersEnabled,
                            onSetDailyCostTierFilterEnabled = viewModel::setDailyCostTierFilterEnabled,
                            onShowMessage = { msg, tone ->
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showIosToast(msg, tone)
                                }
                            },
                            onAddCategory = { name, iconKey, subcategories ->
                                viewModel.addCategory(name, iconKey, subcategories) { res ->
                                    if (res.isFailure) {
                                        scope.launch {
                                            snackbarHostState.showIosToast(
                                                res.exceptionOrNull()?.message ?: "添加失败",
                                                ToastTone.ERROR,
                                            )
                                        }
                                    }
                                }
                            },
                            onUpdateCategory = { cat, subcategoryRenames ->
                                viewModel.updateCategory(cat, subcategoryRenames) { res ->
                                    if (res.isFailure) {
                                        scope.launch {
                                            snackbarHostState.showIosToast(
                                                res.exceptionOrNull()?.message ?: "更新失败",
                                                ToastTone.ERROR,
                                            )
                                        }
                                    }
                                }
                            },
                            onDeleteCategory = { cat ->
                                viewModel.deleteCategory(cat) { res ->
                                    scope.launch {
                                        res.onSuccess {
                                            snackbarHostState.showIosToast("已删除「${cat.name}」", ToastTone.SUCCESS)
                                        }.onFailure {
                                            snackbarHostState.showIosToast(it.message ?: "无法删除", ToastTone.ERROR)
                                        }
                                    }
                                }
                            },
                            onReorderCategories = viewModel::reorderCategories,
                            onMigrateAndDeleteCategory = { from, toId ->
                                viewModel.migrateAndDeleteCategory(from, toId) { res ->
                                    scope.launch {
                                        res.onSuccess {
                                            snackbarHostState.showIosToast("已迁移并删除「${from.name}」", ToastTone.SUCCESS)
                                        }.onFailure {
                                            snackbarHostState.showIosToast(it.message ?: "迁移失败", ToastTone.ERROR)
                                        }
                                    }
                                }
                            },
                            onExportBackupClick = {
                                val dateStr = CostCalculator.formatEpochDay(CostCalculator.todayEpochDay())
                                exportLauncher.launch("stow_backup_$dateStr.zip")
                            },
                            onImportBackupClick = {
                                importLauncher.launch(arrayOf("*/*"))
                            },
                        )
                    }
                }
            }

            LiquidGlassBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                onAddClick = {
                    val defaultKind = if (selectedTab == MainTab.WISHLIST) EntryKind.WISHLIST else EntryKind.ASSET
                    pushRoute(
                        OverlayRoute.AddEdit(
                            initialKind = defaultKind,
                            allowSwitchKind = true,
                        )
                    )
                },
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            // Independent scrim drawn strictly in draw phase (zero recomposition)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val upper = firstOverlay ?: return@drawBehind
                        val p = effectiveProgress(upper)
                        val maxAlpha = if (upper.entry.route is OverlayRoute.AddEdit || upper.entry.route is OverlayRoute.BatchOcr) 0.20f else 0.12f
                        if (p > 0.001f) {
                            drawRect(Color.Black.copy(alpha = maxAlpha * p))
                        }
                    },
            )
        }

        // True layered overlay stack (hides any layer strictly below a settled opaque layer -> zero bleed-through)
        layers.forEachIndexed { index, layer ->
            key(layer.entry.id) {
                val upper = layers.getOrNull(index + 1)
                val route = layer.entry.route
                val isAddEdit = route is OverlayRoute.AddEdit || route is OverlayRoute.BatchOcr

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val covered = isLayerCoveredByHigher(index)
                            alpha = if (covered) 0f else 1f
                            if (covered) return@graphicsLayer

                            val selfP = effectiveProgress(layer)
                            if (isAddEdit) {
                                translationY = (1f - selfP) * size.height
                                if (selfP < 0.999f) {
                                    clip = true
                                    shape = modalTopShape
                                }
                            } else {
                                translationX = (1f - selfP) * size.width
                            }
                            if (upper != null) {
                                val upperP = effectiveProgress(upper)
                                if (upper.entry.route is OverlayRoute.AddEdit || upper.entry.route is OverlayRoute.BatchOcr) {
                                    val s = 1f - 0.055f * upperP
                                    scaleX = s
                                    scaleY = s
                                    translationY += 8.dp.toPx() * upperP
                                    if (upperP > 0.001f) {
                                        clip = true
                                        shape = backCardShape
                                    }
                                } else {
                                    translationX -= size.width * 0.18f * upperP
                                }
                            }
                        },
                ) {
                    // Subtle left-edge drop shadow on entering/exiting horizontal push page
                    if (!isAddEdit) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight()
                                .width(24.dp)
                                .graphicsLayer {
                                    val p = effectiveProgress(layer)
                                    translationX = -size.width
                                    alpha = if (p in 0.001f..0.999f) p else 0f
                                }
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f))
                                    )
                                ),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.background)
                            .pointerInput(Unit) {},
                    ) {
                        when (route) {
                            OverlayRoute.AssetSearch -> {
                                AssetSearchScreen(
                                    state = state,
                                    resolveImage = viewModel::resolveImageFile,
                                    onBack = { popLayer(layer) },
                                    onItemClick = { detail ->
                                        pushRoute(OverlayRoute.ItemDetail(detail.item.id))
                                    },
                                    onQuickCheckIn = { detail ->
                                        Haptics.click(view)
                                        viewModel.addUsageLog(detail.item.id) { insertedId ->
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                val res = snackbarHostState.showIosToast(
                                                    message = "已记录「${detail.item.name}」+1",
                                                    tone = ToastTone.SUCCESS,
                                                    actionLabel = "撤销",
                                                )
                                                if (res == SnackbarResult.ActionPerformed) {
                                                    viewModel.deleteUsageLog(insertedId)
                                                }
                                            }
                                        }
                                    },
                                )
                            }

                            OverlayRoute.WishlistSearch -> {
                                WishlistSearchScreen(
                                    state = state,
                                    resolveImage = viewModel::resolveImageFile,
                                    onBack = { popLayer(layer) },
                                    onOpenAsset = { itemId ->
                                        pushRoute(OverlayRoute.ItemDetail(itemId))
                                    },
                                    onEditWishlist = { entry ->
                                        pushRoute(
                                            OverlayRoute.AddEdit(
                                                initialKind = EntryKind.WISHLIST,
                                                allowSwitchKind = false,
                                                editingWishlist = entry.wishlist,
                                            )
                                        )
                                    },
                                    onConvertToAsset = { entry, actualPrice, date, mode, replacedId, markStatus, resaleCents ->
                                        viewModel.convertWishlistToAsset(
                                            wishlist = entry.wishlist,
                                            actualPriceCents = actualPrice,
                                            purchaseDate = date,
                                            calcMode = mode,
                                            replacedItemId = replacedId,
                                            markReplacedStatus = markStatus,
                                            replacedResaleCents = resaleCents,
                                        ) {
                                            Haptics.success(view)
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showIosToast("已转入资产", ToastTone.SUCCESS)
                                            }
                                        }
                                    },
                                    onMarkDropped = { entry ->
                                        viewModel.markWishlistDropped(entry.wishlist)
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showIosToast(
                                                "已解毒，省下 ¥${CostCalculator.formatYuan(entry.wishlist.estimatedPrice)}",
                                                ToastTone.SUCCESS,
                                            )
                                        }
                                    },
                                    onRestorePending = { entry ->
                                        viewModel.restoreWishlistPending(entry.wishlist)
                                    },
                                    onDeleteWishlist = { entry ->
                                        viewModel.deleteWishlistItem(entry.wishlist)
                                    },
                                )
                            }

                            is OverlayRoute.ItemDetail -> {
                                val detail = state.allItems.firstOrNull { it.item.id == route.itemId }
                                if (detail == null) {
                                    if (state.isLoaded) {
                                        LaunchedEffect(route.itemId, state.isLoaded) {
                                            removeItemFromStack(route.itemId)
                                        }
                                    }
                                } else {
                                    ItemDetailScreen(
                                        detail = detail,
                                        imageFile = viewModel.resolveImageFile(detail.item.imagePath),
                                        lineageChain = LineageCalculator.findChainForItem(detail.item.id, state.lineageChains),
                                        onOpenItem = { targetId ->
                                            pushRoute(OverlayRoute.ItemDetail(targetId))
                                        },
                                        onUpgradeItem = {
                                            pushRoute(
                                                OverlayRoute.AddEdit(
                                                    initialKind = EntryKind.ASSET,
                                                    allowSwitchKind = false,
                                                    predecessorItem = detail,
                                                )
                                            )
                                        },
                                        onUnlinkFromLineage = {
                                            viewModel.unlinkItemFromLineage(detail.item.id) {
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showIosToast(
                                                        "已将「${detail.item.name}」移出换代链",
                                                        ToastTone.INFO,
                                                    )
                                                }
                                            }
                                        },
                                        onBack = { popLayer(layer) },
                                        onEditItem = {
                                            pushRoute(
                                                OverlayRoute.AddEdit(
                                                    initialKind = EntryKind.ASSET,
                                                    allowSwitchKind = false,
                                                    editingAsset = detail.item,
                                                )
                                            )
                                        },
                                        onDeleteItem = {
                                            viewModel.deleteItem(detail.item) { removeItemFromStack(detail.item.id) }
                                        },
                                        onUpdateStatus = { newStatus, resale, endDate ->
                                            viewModel.updateItemStatus(detail.item, newStatus, resale, endDate)
                                        },
                                        onSaveMaintenance = viewModel::saveMaintenance,
                                        onDeleteMaintenance = viewModel::deleteMaintenance,
                                        onAddUsageLog = { date, note ->
                                            viewModel.addUsageLog(detail.item.id, date, note) { insertedId ->
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    val res = snackbarHostState.showIosToast(
                                                        message = "已记录「${detail.item.name}」+1",
                                                        tone = ToastTone.SUCCESS,
                                                        actionLabel = "撤销",
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) {
                                                        viewModel.deleteUsageLog(insertedId)
                                                    }
                                                }
                                            }
                                        },
                                        onDeleteUsageLog = { log ->
                                            viewModel.deleteUsageLog(log.id)
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                val res = snackbarHostState.showIosToast(
                                                    message = "已删除打卡记录",
                                                    tone = ToastTone.INFO,
                                                    actionLabel = "撤销",
                                                )
                                                if (res == SnackbarResult.ActionPerformed) {
                                                    viewModel.addUsageLog(detail.item.id, log.usedDate, log.note)
                                                }
                                            }
                                        },
                                    )
                                }
                            }

                            is OverlayRoute.AddEdit -> {
                                val snapshotItems = remember(layer.entry.id) { state.allItems }
                                AddEditScreen(
                                    initialKind = route.initialKind,
                                    allowSwitchKind = route.allowSwitchKind,
                                    categories = state.categories,
                                    allItems = snapshotItems,
                                    defaultCooldownDays = state.settings.defaultCooldownDays,
                                    editingAsset = route.editingAsset,
                                    editingWishlist = route.editingWishlist,
                                    predecessorItem = route.predecessorItem,
                                    pendingOcrUri = route.pendingOcrUri,
                                    resolveImage = viewModel::resolveImageFile,
                                    onImportImage = viewModel::importImageFromUri,
                                    onDiscardImportedImages = viewModel::discardUnreferencedImages,
                                    onOpenBatchOcr = { uris ->
                                        popLayer(layer)
                                        pushRoute(OverlayRoute.BatchOcr(uris))
                                    },
                                    onAddCategory = { name, onCreated ->
                                        viewModel.addCategory(name, "") { res ->
                                            res.onSuccess(onCreated).onFailure { err ->
                                                scope.launch {
                                                    snackbarHostState.showIosToast(
                                                        err.message ?: "添加失败",
                                                        ToastTone.ERROR,
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onAddSubcategory = viewModel::addSubcategoryToCategory,
                                    onSaveAsset = { item, markReplacedStatus, replacedResaleCents ->
                                        Haptics.success(view)
                                        val commit = {
                                            viewModel.saveItem(item, markReplacedStatus, replacedResaleCents)
                                        }
                                        if (route.editingAsset != null) {
                                            popLayer(layer, onFinished = commit)
                                        } else {
                                            selectedTab = MainTab.ASSETS
                                            clearOverlays(onFinished = commit)
                                        }
                                    },
                                    onSaveWishlist = { wishlist ->
                                        Haptics.success(view)
                                        val commit = {
                                            viewModel.saveWishlistItem(wishlist)
                                        }
                                        if (route.editingWishlist != null) {
                                            popLayer(layer, onFinished = commit)
                                        } else {
                                            selectedTab = MainTab.WISHLIST
                                            clearOverlays(onFinished = commit)
                                        }
                                    },
                                    onClose = { popLayer(layer) },
                                    isExiting = layer.isExiting,
                                    onShowMessage = { msg, tone ->
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showIosToast(msg, tone)
                                        }
                                    },
                                    onRegisterBackGuard = { guard ->
                                        if (guard != null) {
                                            backGuards[layer.entry.id] = guard
                                        } else {
                                            backGuards.remove(layer.entry.id)
                                        }
                                    },
                                )
                            }

                            is OverlayRoute.BatchOcr -> {
                                BatchOcrScreen(
                                    uris = route.uris,
                                    categories = state.categories,
                                    onAddCategory = { name, onCreated ->
                                        viewModel.addCategory(name, "") { res ->
                                            res.onSuccess(onCreated).onFailure { err ->
                                                scope.launch {
                                                    snackbarHostState.showIosToast(
                                                        err.message ?: "添加失败",
                                                        ToastTone.ERROR,
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onAddSubcategory = viewModel::addSubcategoryToCategory,
                                    onSaveAsset = { item ->
                                        viewModel.saveItem(item)
                                    },
                                    onClose = {
                                        selectedTab = MainTab.ASSETS
                                        clearOverlays()
                                    },
                                    isExiting = layer.isExiting,
                                    onShowMessage = { msg, tone ->
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showIosToast(msg, tone)
                                        }
                                    },
                                    onRegisterBackGuard = { guard ->
                                        if (guard != null) {
                                            backGuards[layer.entry.id] = guard
                                        } else {
                                            backGuards.remove(layer.entry.id)
                                        }
                                    },
                                )
                            }
                        }

                        // Independent scrim over this layer when another overlay covers it
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    if (upper == null) return@drawBehind
                                    val upperP = effectiveProgress(upper)
                                    val maxAlpha = if (upper.entry.route is OverlayRoute.AddEdit || upper.entry.route is OverlayRoute.BatchOcr) 0.20f else 0.12f
                                    if (upperP > 0.001f) {
                                        drawRect(Color.Black.copy(alpha = maxAlpha * upperP))
                                    }
                                },
                        )
                    }
                }
            }
        }

        IosToastHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    pendingImportUri?.let { uri ->
        val preview = pendingImportPreview
        val summaryText = preview?.let {
            "备份包含 ${it.items.size} 件物品、${it.wishlistItems.size} 个心愿"
        }
        fun performImport(mode: BackupImportMode) {
            viewModel.importBackup(uri, mode) { result ->
                scope.launch {
                    result.onSuccess { summary ->
                        val msg = if (summary.mode == BackupImportMode.MERGE) {
                            val skippedNote = if (summary.skippedDuplicates > 0) {
                                "（跳过 ${summary.skippedDuplicates} 条重复）"
                            } else {
                                ""
                            }
                            "已合并 ${summary.importedItems} 件物品、${summary.importedWishlist} 个心愿$skippedNote"
                        } else {
                            "已覆盖恢复 ${summary.importedItems} 件物品、${summary.importedWishlist} 个心愿"
                        }
                        snackbarHostState.showIosToast(msg, ToastTone.SUCCESS)
                    }.onFailure {
                        snackbarHostState.showIosToast("导入失败：${it.message}", ToastTone.ERROR)
                    }
                }
            }
        }
        BackupImportModeSheet(
            summaryText = summaryText,
            onSelectMerge = { performImport(BackupImportMode.MERGE) },
            onSelectOverwrite = { performImport(BackupImportMode.OVERWRITE) },
            onDismiss = {
                pendingImportUri = null
                pendingImportPreview = null
            },
        )
    }
}
