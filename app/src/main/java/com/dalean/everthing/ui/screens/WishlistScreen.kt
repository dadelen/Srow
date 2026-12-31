package com.dalean.everthing.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.SpecTagCodec
import com.dalean.everthing.data.model.WishlistStatus
import com.dalean.everthing.data.model.WishlistWithCategory
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.domain.LineageCalculator
import com.dalean.everthing.domain.RealityCheckResult
import com.dalean.everthing.domain.classification.CategoryTaxonomy
import com.dalean.everthing.ui.MainUiState
import com.dalean.everthing.ui.components.AnimatedMoneyText
import com.dalean.everthing.ui.components.BlankStampSlotCard
import com.dalean.everthing.ui.components.EpochDayPickerDialog
import com.dalean.everthing.ui.components.IosCard
import com.dalean.everthing.ui.components.IosCardRole
import com.dalean.everthing.ui.components.IosConfirmSheet
import com.dalean.everthing.ui.components.IosFormInputRow
import com.dalean.everthing.ui.components.IosGroupedDivider
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.IosModalSheet
import com.dalean.everthing.ui.components.IosSlidingSegmentedControl
import com.dalean.everthing.ui.components.IosValueRow
import com.dalean.everthing.ui.components.ItemThumbnail
import com.dalean.everthing.ui.components.LocalIosSheetDismiss
import com.dalean.everthing.ui.components.MoneyText
import com.dalean.everthing.ui.components.RollingNumberText
import com.dalean.everthing.ui.components.ScrollLinkedHeroLayout
import com.dalean.everthing.ui.components.SegmentedItem
import com.dalean.everthing.ui.components.SpecTagChip
import com.dalean.everthing.ui.components.StatusPillBadge
import com.dalean.everthing.ui.components.WrapFlowRow
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.components.vintageStampInnerFrame
import com.dalean.everthing.ui.components.vintageStampPaperSurface
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import com.dalean.everthing.ui.theme.iosPressScale
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@Composable
fun WishlistScreen(
    state: MainUiState,
    bottomPadding: Dp,
    resolveImage: (String?) -> File?,
    onSelectFilter: (WishlistStatus) -> Unit,
    onOpenSearch: () -> Unit,
    onAddClick: () -> Unit = {},
    onOpenAsset: (Long) -> Unit = {},
    onEditWishlist: (WishlistWithCategory) -> Unit,
    onConvertToAsset: (
        entry: WishlistWithCategory,
        actualPriceCents: Long,
        purchaseDate: Long,
        calcMode: CalcMode,
        replacedItemId: Long?,
        markReplacedStatus: ItemStatus?,
        replacedResaleCents: Long,
    ) -> Unit,
    onMarkDropped: (WishlistWithCategory) -> Unit,
    onRestorePending: (WishlistWithCategory) -> Unit,
    onDeleteWishlist: (WishlistWithCategory) -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val palette = LocalEverthingPalette.current
    var activeItem by remember { mutableStateOf<WishlistWithCategory?>(null) }
    var pendingDeleteWishlist by remember { mutableStateOf<WishlistWithCategory?>(null) }

    val statuses = WishlistStatus.entries
    val statusItems = remember(
        state.wishlistSummary.pendingCount,
        state.wishlistSummary.purchasedCount,
        state.wishlistSummary.droppedCount,
    ) {
        listOf(
            SegmentedItem(label = WishlistStatus.PENDING.label, badge = "${state.wishlistSummary.pendingCount}"),
            SegmentedItem(label = WishlistStatus.PURCHASED.label, badge = "${state.wishlistSummary.purchasedCount}"),
            SegmentedItem(label = WishlistStatus.DROPPED.label, badge = "${state.wishlistSummary.droppedCount}"),
        )
    }

    val filterListStates = remember(listState) {
        mutableMapOf<WishlistStatus, LazyListState>(WishlistStatus.PENDING to listState)
    }
    fun listStateFor(filter: WishlistStatus): LazyListState =
        filterListStates.getOrPut(filter) { LazyListState() }

    val activeListState = listStateFor(state.selectedWishlistFilter)
    val heroSwitchOffset = remember { Animatable(0f) }
    var lastRenderedHeroOffset by remember { mutableFloatStateOf(0f) }
    var currentHeroHeightPx by remember { mutableFloatStateOf(0f) }

    fun computeRawHeroOffset(list: LazyListState): Float =
        if (list.firstVisibleItemIndex == 0) {
            -list.firstVisibleItemScrollOffset.toFloat()
        } else {
            -(currentHeroHeightPx.coerceAtLeast(1f) + 64f)
        }

    LaunchedEffect(state.selectedWishlistFilter) {
        val targetRaw = computeRawHeroOffset(activeListState)
        val delta = lastRenderedHeroOffset - targetRaw
        if (kotlin.math.abs(delta) > 0.5f) {
            heroSwitchOffset.snapTo(delta)
            heroSwitchOffset.animateTo(
                targetValue = 0f,
                animationSpec = EverthingMotion.spatialSpring(isVintage = palette.isVintage),
            )
        }
    }

    ScrollLinkedHeroLayout(
        modifier = Modifier
            .fillMaxSize()
            .vintagePaperBackground(),
        heroTranslationYPx = {
            val raw = computeRawHeroOffset(activeListState)
            val effective = (raw + heroSwitchOffset.value).coerceAtMost(0f)
            lastRenderedHeroOffset = effective
            effective
        },
        hero = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = EverthingDimens.ScreenHorizontalPadding)
                    .onSizeChanged { currentHeroHeightPx = it.height.toFloat() },
            ) {
                IosCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 12.dp),
                    cornerRadius = EverthingDimens.HeroCardRadius,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    role = IosCardRole.HERO,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 32.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "待购买预算",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                        )
                        val actionBtnSize = if (palette.isVintage) 34.dp else 36.dp
                        val vintageCircleBorder = if (palette.isVintage) {
                            Modifier.border(0.8.dp, palette.frameBorderOuter, CircleShape)
                        } else {
                            Modifier
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenSearch),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(actionBtnSize)
                                    .clip(CircleShape)
                                    .background(palette.card)
                                    .then(vintageCircleBorder),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = IosIcons.Search,
                                    contentDescription = "搜索心愿",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        AnimatedMoneyText(
                            amount = CostCalculator.formatYuanCompact(state.wishlistSummary.pendingTotalCents),
                            numericValue = state.wishlistSummary.pendingTotalCents.toDouble(),
                            amountSize = 34.sp,
                            symbolSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (state.wishlistSummary.droppedSavedCents > 0L) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(bottom = 3.dp),
                            ) {
                                RollingNumberText(
                                    text = "放弃预计省 ¥${CostCalculator.formatYuanCompact(state.wishlistSummary.droppedSavedCents)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.green,
                                    numericValue = state.wishlistSummary.droppedSavedCents.toDouble(),
                                )
                                Text(
                                    text = "按心愿预估价估算",
                                    fontSize = 10.sp,
                                    color = palette.textTertiary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    IosSlidingSegmentedControl(
                        segmentedItems = statusItems,
                        selectedIndex = statuses.indexOf(state.selectedWishlistFilter).coerceAtLeast(0),
                        onSelect = { idx -> onSelectFilter(statuses[idx]) },
                        height = 36.dp,
                    )
                }
            }
        },
    ) { heroHeight ->
        AnimatedContent(
            targetState = state.selectedWishlistFilter,
            transitionSpec = {
                val fromIdx = statuses.indexOf(initialState).coerceAtLeast(0)
                val toIdx = statuses.indexOf(targetState).coerceAtLeast(0)
                EverthingMotion.filterContentTransition(
                    forward = toIdx >= fromIdx,
                    isVintage = palette.isVintage,
                )
            },
            modifier = Modifier.fillMaxSize(),
            label = "wishlistFilterTransition",
        ) { targetFilter ->
            val itemsForFilter = remember(targetFilter, state.allWishlists) {
                state.allWishlists
                    .filter { entry -> entry.status == targetFilter }
                    .sortedWith(
                        compareByDescending<WishlistWithCategory> { it.wishlist.createdDate }
                            .thenByDescending { it.wishlist.id }
                    )
            }
            val filterListState = listStateFor(targetFilter)

            LazyColumn(
                state = filterListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = EverthingDimens.ScreenHorizontalPadding,
                    end = EverthingDimens.ScreenHorizontalPadding,
                    bottom = bottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(EverthingDimens.CardSpacing),
            ) {
                item(key = "__hero_spacer__") {
                    Spacer(Modifier.height(heroHeight + 4.dp))
                }

                if (itemsForFilter.isEmpty()) {
                    item(key = "empty") {
                        val isPendingDefaultEmpty = targetFilter == WishlistStatus.PENDING
                        BlankStampSlotCard(
                            title = when (targetFilter) {
                                WishlistStatus.PENDING -> "此刻无所求"
                                WishlistStatus.PURCHASED -> "尚无已入库"
                                WishlistStatus.DROPPED -> "尚无已放弃"
                            },
                            hint = if (isPendingDefaultEmpty) "轻点暂存一件" else null,
                            onClick = if (isPendingDefaultEmpty) onAddClick else null,
                        )
                    }
                } else {
                    items(itemsForFilter, key = { it.wishlist.id }) { entry ->
                        WishlistCard(
                            entry = entry,
                            imageFile = resolveImage(entry.wishlist.imagePath),
                            onClick = { activeItem = entry },
                            modifier = Modifier.animateItem(
                                fadeInSpec = EverthingMotion.gridFadeInTween(isVintage = palette.isVintage),
                                fadeOutSpec = EverthingMotion.gridFadeOutTween(isVintage = palette.isVintage),
                                placementSpec = EverthingMotion.gridPlacementSpring(isVintage = palette.isVintage),
                            ),
                        )
                    }
                }
            }
        }
    }

    WishlistItemActionSheets(
        state = state,
        activeItem = activeItem,
        pendingDeleteWishlist = pendingDeleteWishlist,
        resolveImage = resolveImage,
        onDismissActive = { activeItem = null },
        onRequestDelete = { pendingDeleteWishlist = it },
        onDismissDelete = { pendingDeleteWishlist = null },
        onOpenAsset = onOpenAsset,
        onEditWishlist = onEditWishlist,
        onConvertToAsset = onConvertToAsset,
        onMarkDropped = onMarkDropped,
        onRestorePending = onRestorePending,
        onDeleteWishlist = onDeleteWishlist,
    )
}

private enum class WishlistSheetStep {
    DETAIL,
    CONVERT,
    CONFIRM_DELETE,
}

@Composable
internal fun WishlistItemActionSheets(
    state: MainUiState,
    activeItem: WishlistWithCategory?,
    pendingDeleteWishlist: WishlistWithCategory?,
    resolveImage: (String?) -> File?,
    onDismissActive: () -> Unit,
    onRequestDelete: (WishlistWithCategory) -> Unit,
    onDismissDelete: () -> Unit,
    onOpenAsset: (Long) -> Unit,
    onEditWishlist: (WishlistWithCategory) -> Unit,
    onConvertToAsset: (
        entry: WishlistWithCategory,
        actualPriceCents: Long,
        purchaseDate: Long,
        calcMode: CalcMode,
        replacedItemId: Long?,
        markReplacedStatus: ItemStatus?,
        replacedResaleCents: Long,
    ) -> Unit,
    onMarkDropped: (WishlistWithCategory) -> Unit,
    onRestorePending: (WishlistWithCategory) -> Unit,
    onDeleteWishlist: (WishlistWithCategory) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    // Unified Action + Convert + DeleteConfirm BottomSheet (in-place transition, no chained sheet flicker)
    activeItem?.let { entry ->
        var sheetStep by remember(entry.wishlist.id) { mutableStateOf(WishlistSheetStep.DETAIL) }
        var priceText by remember(entry.wishlist.id) {
            mutableStateOf(CostCalculator.formatYuanInput(entry.wishlist.estimatedPrice))
        }
        var priceError by remember(entry.wishlist.id) { mutableStateOf(false) }
        val priceShakeX = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current
        val density = LocalDensity.current
        var purchaseDate by remember(entry.wishlist.id) { mutableStateOf(CostCalculator.todayEpochDay()) }
        var calcMode by remember(entry.wishlist.id) { mutableStateOf(CalcMode.BY_DAY) }
        var showDatePicker by remember { mutableStateOf(false) }
        var replacedItemId by remember(entry.wishlist.id) { mutableStateOf<Long?>(null) }
        var markReplacedStatus by remember(entry.wishlist.id) { mutableStateOf<ItemStatus?>(null) }
        var replacedResaleText by remember(entry.wishlist.id) { mutableStateOf("") }
        var showPredecessorPicker by remember { mutableStateOf(false) }
        val predecessorCandidates = remember(
            state.allItems,
            entry.wishlist.categoryId,
            entry.wishlist.subcategory,
            entry.category.name,
        ) {
            LineageCalculator.availablePredecessors(
                allItems = state.allItems,
                editingItemId = null,
                preferredCategoryId = entry.wishlist.categoryId,
                preferredSubcategory = entry.wishlist.subcategory,
                preferredCategoryName = entry.category.name,
            )
        }
        val selectedPrev = remember(replacedItemId, state.allItems) {
            replacedItemId?.let { id -> state.allItems.firstOrNull { it.item.id == id } }
        }

        IosModalSheet(
            onDismissRequest = { onDismissActive() },
            containerColor = palette.background,
            dismissOnScrimClick = sheetStep == WishlistSheetStep.DETAIL,
        ) {
            val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
            AnimatedContent(
                targetState = sheetStep,
                transitionSpec = {
                    EverthingMotion.sheetStepTransition(
                        forward = targetState != WishlistSheetStep.DETAIL,
                        isVintage = palette.isVintage,
                    )
                },
                label = "wishlistSheetMode",
            ) { currentStep ->
                when (currentStep) {
                    WishlistSheetStep.DETAIL -> {
                    val sheetSpecTags = remember(entry.wishlist.specTags) {
                        SpecTagCodec.decode(entry.wishlist.specTags)
                    }
                    val actionBtnShape = RoundedCornerShape(if (palette.isVintage) 10.dp else 14.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Open-stage cardless header: thumbnail + title/category/price + top-right quick icons
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                ItemThumbnail(
                                    imageFile = resolveImage(entry.wishlist.imagePath),
                                    iconKey = entry.wishlist.iconKey,
                                    fallbackText = entry.wishlist.name,
                                    size = 58.dp,
                                    cornerRadius = if (palette.isVintage) 10.dp else 14.dp,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = entry.wishlist.name,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 6.dp),
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val iconBtnBorder = if (palette.isVintage) {
                                                Modifier.border(0.75.dp, palette.frameBorderOuter, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                            if (entry.status == WishlistStatus.PENDING) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.card)
                                                        .then(iconBtnBorder)
                                                        .clickable {
                                                            dismissAnd {
                                                                onEditWishlist(entry)
                                                                onDismissActive()
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = IosIcons.Edit,
                                                        contentDescription = "编辑心愿",
                                                        tint = palette.textSecondary,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.card)
                                                    .then(iconBtnBorder)
                                                    .clickable {
                                                        sheetStep = WishlistSheetStep.CONFIRM_DELETE
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = IosIcons.Trash,
                                                    contentDescription = "删除心愿",
                                                    tint = palette.red.copy(alpha = 0.86f),
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = CategoryTaxonomy.formatLabel(entry.category.name, entry.wishlist.subcategory),
                                        fontSize = 12.5.sp,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(top = 2.dp),
                                    ) {
                                        MoneyText(
                                            amount = CostCalculator.formatYuanCompact(entry.wishlist.estimatedPrice),
                                            amountSize = 18.sp,
                                            symbolSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        if (entry.status != WishlistStatus.PENDING) {
                                            Text(
                                                text = if (entry.status == WishlistStatus.PURCHASED) "已拔草" else "已解毒",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (entry.status == WishlistStatus.PURCHASED) palette.green else palette.textTertiary,
                                            )
                                        }
                                    }
                                }
                            }

                            if (sheetSpecTags.isNotEmpty()) {
                                WrapFlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalSpacing = 6.dp,
                                    verticalSpacing = 6.dp,
                                ) {
                                    sheetSpecTags.forEachIndexed { idx, tag ->
                                        SpecTagChip(text = tag, index = idx)
                                    }
                                }
                            }

                            if (!entry.wishlist.note.isNullOrBlank()) {
                                Text(
                                    text = entry.wishlist.note,
                                    fontSize = 13.sp,
                                    color = palette.textSecondary,
                                    lineHeight = 19.sp,
                                )
                            }
                        }

                        if (entry.status == WishlistStatus.PENDING) {
                            // Single unified core data card: cooldown progress + historical/projected daily cost
                            WishlistInsightCard(
                                entry = entry,
                                realityCheck = state.wishlistRealityChecks[entry.wishlist.id],
                            )

                            // Clean two-button bottom action bar: [ 解毒 ] [ 拔草入库 ]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val dropInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .iosPressScale(dropInteraction, pressedScale = 0.975f)
                                        .clip(actionBtnShape)
                                        .background(palette.card)
                                        .border(
                                            width = 0.8.dp,
                                            color = if (palette.isVintage) palette.frameBorderOuter else palette.hairline,
                                            shape = actionBtnShape,
                                        )
                                        .clickable(
                                            interactionSource = dropInteraction,
                                            indication = null,
                                        ) {
                                            dismissAnd {
                                                onMarkDropped(entry)
                                                onDismissActive()
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "放弃购买",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                    )
                                }

                                val convertBtnInteraction = remember { MutableInteractionSource() }
                                val primaryBtnBg = if (palette.isVintage) palette.stampAccent else palette.accent
                                val primaryBtnFg = if (palette.isVintage) Color(0xFFFCFBF7) else palette.onAccent
                                Button(
                                    onClick = { sheetStep = WishlistSheetStep.CONVERT },
                                    interactionSource = convertBtnInteraction,
                                    modifier = Modifier
                                        .weight(1.55f)
                                        .height(48.dp)
                                        .iosPressScale(convertBtnInteraction, pressedScale = 0.975f),
                                    shape = actionBtnShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primaryBtnBg,
                                        contentColor = primaryBtnFg,
                                    ),
                                ) {
                                    Text("拔草入库", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else {
                            val convertedAsset = if (entry.status == WishlistStatus.PURCHASED) {
                                entry.wishlist.convertedItemId?.let { id ->
                                    state.allItems.firstOrNull { it.item.id == id }
                                }
                            } else {
                                null
                            }
                            val primaryBtnBg = if (palette.isVintage) palette.stampAccent else palette.accent
                            val primaryBtnFg = if (palette.isVintage) Color(0xFFFCFBF7) else palette.onAccent
                            if (convertedAsset != null) {
                                val openInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        dismissAnd {
                                            onDismissActive()
                                            onOpenAsset(convertedAsset.item.id)
                                        }
                                    },
                                    interactionSource = openInteraction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .iosPressScale(openInteraction, pressedScale = 0.975f),
                                    shape = actionBtnShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primaryBtnBg,
                                        contentColor = primaryBtnFg,
                                    ),
                                ) {
                                    Text("查看对应资产", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }
                            } else if (entry.status == WishlistStatus.DROPPED) {
                                val restoreInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        dismissAnd {
                                            onRestorePending(entry)
                                            onDismissActive()
                                        }
                                    },
                                    interactionSource = restoreInteraction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .iosPressScale(restoreInteraction, pressedScale = 0.975f),
                                    shape = actionBtnShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primaryBtnBg,
                                        contentColor = primaryBtnFg,
                                    ),
                                ) {
                                    Text("放回想买中", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    }
                    WishlistSheetStep.CONVERT -> {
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
                                text = "拔草 · ${entry.wishlist.name}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Text(
                                text = "返回",
                                fontSize = 14.sp,
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { sheetStep = WishlistSheetStep.DETAIL }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        IosCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { translationX = priceShakeX.value },
                            cornerRadius = EverthingDimens.SheetCardRadius,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            IosFormInputRow(
                                label = "实付金额",
                                value = priceText,
                                onValueChange = {
                                    priceText = CostCalculator.sanitizePriceInput(it)
                                    priceError = false
                                },
                                placeholder = "请输入金额（元）",
                                isError = priceError,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            )
                            IosGroupedDivider()
                            IosValueRow(
                                label = "购入日期",
                                value = CostCalculator.formatEpochDay(purchaseDate),
                                onClick = { showDatePicker = true },
                            )
                            if (predecessorCandidates.isNotEmpty()) {
                                IosGroupedDivider()
                                IosValueRow(
                                    label = "接替旧物",
                                    value = selectedPrev?.item?.name ?: "选填",
                                    valueColor = if (selectedPrev == null) palette.textTertiary else palette.textSecondary,
                                    onClick = { showPredecessorPicker = true },
                                )
                                AnimatedVisibility(
                                    visible = selectedPrev != null && selectedPrev.status == ItemStatus.ACTIVE,
                                    enter = EverthingMotion.expandVertical(),
                                    exit = EverthingMotion.shrinkVertical(),
                                ) {
                                    Column {
                                        IosGroupedDivider()
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text("旧物状态", fontSize = 14.sp, color = palette.textSecondary)
                                            val opts = listOf(null, ItemStatus.RETIRED, ItemStatus.SOLD)
                                            IosSlidingSegmentedControl(
                                                items = listOf("保持在役", "退役", "售出"),
                                                selectedIndex = opts.indexOf(markReplacedStatus).coerceAtLeast(0),
                                                onSelect = { idx -> markReplacedStatus = opts[idx] },
                                                modifier = Modifier.fillMaxWidth(),
                                                height = 36.dp,
                                            )
                                        }
                                        AnimatedVisibility(
                                            visible = markReplacedStatus == ItemStatus.SOLD,
                                            enter = EverthingMotion.expandVertical(),
                                            exit = EverthingMotion.shrinkVertical(),
                                        ) {
                                            Column {
                                                IosGroupedDivider()
                                                IosFormInputRow(
                                                    label = "旧物卖出价",
                                                    value = replacedResaleText,
                                                    onValueChange = { replacedResaleText = CostCalculator.sanitizePriceInput(it) },
                                                    placeholder = "元",
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val modes = CalcMode.entries
                        IosSlidingSegmentedControl(
                            items = modes.map { it.label },
                            selectedIndex = modes.indexOf(calcMode).coerceAtLeast(0),
                            onSelect = { idx -> calcMode = modes[idx] },
                            height = 36.dp,
                        )
                        Button(
                            onClick = {
                                val cents = CostCalculator.parseYuanToCents(priceText)
                                if (cents == null) {
                                    priceError = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val amp = with(density) { 5.dp.toPx() }
                                    scope.launch {
                                        priceShakeX.snapTo(0f)
                                        priceShakeX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = keyframes {
                                                durationMillis = 240
                                                -amp at 40
                                                amp * 0.75f at 90
                                                -amp * 0.45f at 140
                                                amp * 0.2f at 190
                                                0f at 240
                                            },
                                        )
                                    }
                                    return@Button
                                }
                                val resaleCents = if (markReplacedStatus == ItemStatus.SOLD) {
                                    CostCalculator.parseYuanToCents(replacedResaleText) ?: 0L
                                } else {
                                    0L
                                }
                                dismissAnd {
                                    onConvertToAsset(
                                        entry,
                                        cents,
                                        purchaseDate,
                                        calcMode,
                                        replacedItemId,
                                        markReplacedStatus,
                                        resaleCents,
                                    )
                                    onDismissActive()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(if (palette.isVintage) 10.dp else 14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (palette.isVintage) palette.stampAccent else palette.accent,
                                contentColor = if (palette.isVintage) Color(0xFFFCFBF7) else palette.onAccent,
                            ),
                        ) {
                            Text("确认入库", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    }
                    WishlistSheetStep.CONFIRM_DELETE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp)
                                .padding(top = 4.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(
                                text = "删除心愿「${entry.wishlist.name}」？",
                                fontSize = 17.sp,
                                lineHeight = 23.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                            val confirmShape = RoundedCornerShape(if (palette.isVintage) 10.dp else 14.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(confirmShape)
                                        .background(palette.card)
                                        .border(
                                            width = 0.8.dp,
                                            color = if (palette.isVintage) palette.frameBorderOuter else palette.hairline,
                                            shape = confirmShape,
                                        )
                                        .clickable { sheetStep = WishlistSheetStep.DETAIL },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "取消",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                    )
                                }
                                Button(
                                    onClick = {
                                        dismissAnd {
                                            onDeleteWishlist(entry)
                                            onDismissActive()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = confirmShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.redTint,
                                        contentColor = palette.red,
                                    ),
                                ) {
                                    Text("删除", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showDatePicker) {
            EpochDayPickerDialog(
                initialEpochDay = purchaseDate,
                onDismiss = { showDatePicker = false },
                onConfirm = {
                    purchaseDate = it
                    showDatePicker = false
                },
            )
        }

        if (showPredecessorPicker) {
            PredecessorPickerSheet(
                candidates = predecessorCandidates,
                selectedId = replacedItemId,
                preferredSubcategory = entry.wishlist.subcategory,
                preferredCategoryName = entry.category.name,
                resolveImage = resolveImage,
                onSelect = { newId ->
                    if (newId != replacedItemId) {
                        markReplacedStatus = null
                        replacedResaleText = ""
                    }
                    replacedItemId = newId
                    showPredecessorPicker = false
                },
                onDismiss = { showPredecessorPicker = false },
            )
        }
    }

    pendingDeleteWishlist?.let { entry ->
        IosConfirmSheet(
            title = "删除心愿「${entry.wishlist.name}」？",
            confirmText = "删除",
            isDestructive = true,
            onConfirm = { onDeleteWishlist(entry) },
            onDismiss = onDismissDelete,
        )
    }
}

@Composable
private fun WishlistInsightCard(
    entry: WishlistWithCategory,
    realityCheck: RealityCheckResult?,
) {
    val palette = LocalEverthingPalette.current
    val estimatedPriceCents = entry.wishlist.estimatedPrice
    val periodOptions = remember(realityCheck) {
        buildList<Pair<String, Long>> {
            if (realityCheck != null) {
                add("历史" to realityCheck.referenceDays)
            }
            add("半年" to 180L)
            add("1年" to 365L)
            add("2年" to 730L)
            add("3年" to 1095L)
        }
    }
    var selectedIdx by remember(entry.wishlist.id, realityCheck) {
        mutableIntStateOf(if (realityCheck != null) 0 else 1)
    }
    val safeIdx = selectedIdx.coerceIn(0, periodOptions.lastIndex)
    val isHistoricalMode = realityCheck != null && safeIdx == 0

    val targetProgress = (entry.addedDays.toFloat() / entry.effectiveCooldownDays.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val animatedProgressState = animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = EverthingMotion.spatialSpring(isVintage = palette.isVintage),
        label = "detailCooldownProgress",
    )
    val progressFillColor = when {
        entry.isReadyToBuy -> palette.green
        palette.isVintage -> palette.stampAccent
        else -> palette.accent
    }

    IosCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(0.dp),
        role = IosCardRole.GROUPED,
    ) {
        // Section 1: Single canonical cooldown status + progress bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (entry.isReadyToBuy) "已满冷静期" else "冷静中 · 剩 ${entry.remainingDays} 天",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (entry.isReadyToBuy) palette.green else palette.textPrimary,
                )
                Text(
                    text = "${entry.addedDays}/${entry.effectiveCooldownDays} 天",
                    fontSize = 12.5.sp,
                    color = palette.textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.secondaryContainer)
                    .drawBehind {
                        val p = animatedProgressState.value.coerceIn(0f, 1f)
                        if (p > 0f) {
                            val r = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = progressFillColor,
                                size = Size(size.width * p, size.height),
                                cornerRadius = r,
                            )
                        }
                    },
            )
        }

        // Section 2: Clean daily cost readout + single unified sliding segmented selector
        if (estimatedPriceCents > 0L) {
            IosGroupedDivider()
            val chosenDays = periodOptions[safeIdx].second
            val projectedCents = estimatedPriceCents.toDouble() / chosenDays.coerceAtLeast(1L).toDouble()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "预计日成本",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "预估 ¥${CostCalculator.formatYuanCompact(estimatedPriceCents)} · 按${chosenDays}天",
                            fontSize = 11.5.sp,
                            color = palette.textSecondary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                        Text(
                            text = if (isHistoricalMode && realityCheck != null) {
                                "参考历史「${realityCheck.subcategory}」均值"
                            } else {
                                "按手动假设周期估算"
                            },
                            fontSize = 11.sp,
                            color = palette.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AnimatedMoneyText(
                        amount = CostCalculator.formatYuanDouble(projectedCents),
                        suffix = "/天",
                        numericValue = projectedCents,
                        amountSize = 22.sp,
                        symbolSize = 13.sp,
                        suffixSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                IosSlidingSegmentedControl(
                    items = periodOptions.map { it.first },
                    selectedIndex = safeIdx,
                    onSelect = { selectedIdx = it },
                    height = 34.dp,
                )
            }
        }
    }
}

@Composable
internal fun WishlistCard(
    entry: WishlistWithCategory,
    imageFile: File?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val isHandled = entry.status != WishlistStatus.PENDING
    val contentAlpha = if (isHandled) 0.72f else 1f
    val (statusLabel, statusColor) = when (entry.status) {
        WishlistStatus.PENDING -> if (entry.isReadyToBuy) {
            "可入手" to palette.green
        } else {
            "剩 ${entry.remainingDays} 天" to palette.textSecondary
        }
        WishlistStatus.PURCHASED -> "已入库" to palette.green
        WishlistStatus.DROPPED -> "已放弃" to palette.textTertiary
    }

    @Composable
    fun CardContentRow(rowPadding: PaddingValues) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(rowPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemThumbnail(
                imageFile = imageFile,
                iconKey = entry.wishlist.iconKey,
                fallbackText = entry.wishlist.name,
                size = 52.dp,
                cornerRadius = if (palette.isVintage) 10.dp else 13.dp,
                modifier = Modifier.graphicsLayer { alpha = contentAlpha },
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.wishlist.name,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary.copy(alpha = contentAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                    )
                    MoneyText(
                        amount = CostCalculator.formatYuanCompact(entry.wishlist.estimatedPrice),
                        amountSize = 16.5.sp,
                        symbolSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary.copy(alpha = contentAlpha),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = CategoryTaxonomy.formatLabel(entry.category.name, entry.wishlist.subcategory),
                        fontSize = 12.5.sp,
                        color = palette.textSecondary.copy(alpha = contentAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                    )
                    Text(
                        text = statusLabel,
                        fontSize = 12.sp,
                        fontWeight = if (entry.status == WishlistStatus.PENDING && entry.isReadyToBuy) FontWeight.SemiBold else FontWeight.Medium,
                        color = statusColor,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }
    }

    if (palette.isVintage) {
        val pressInkColor = if (palette.isDark) {
            Color(0xFFD5C3AA).copy(alpha = if (isHandled) 0.64f else 0.86f)
        } else {
            Color(0xFF7D6955).copy(alpha = if (isHandled) 0.58f else 0.78f)
        }
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .iosPressScale(interactionSource, pressedScale = 0.975f)
                .vintageStampPaperSurface(
                    paperColor = palette.card,
                    edgeColor = palette.frameBorderInner,
                    isDark = palette.isDark,
                    toothRadius = 3.2.dp,
                    toothPitch = 10.5.dp,
                )
                .vintageStampInnerFrame(
                    inkColor = pressInkColor,
                    paperColor = palette.card,
                    inset = 10.dp,
                    bottomInset = 10.dp,
                    seed = entry.wishlist.id.toInt(),
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
        ) {
            CardContentRow(PaddingValues(horizontal = 22.dp, vertical = 20.dp))
        }
    } else {
        IosCard(
            modifier = modifier.fillMaxWidth(),
            cornerRadius = EverthingDimens.ItemCardRadius,
            contentPadding = PaddingValues(0.dp),
            role = IosCardRole.ITEM,
            onClick = onClick,
        ) {
            CardContentRow(PaddingValues(horizontal = 14.dp, vertical = 13.dp))
        }
    }
}
