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
    val statusItems = listOf(
        SegmentedItem(label = WishlistStatus.PENDING.label, badge = "${state.wishlistSummary.pendingCount}"),
        SegmentedItem(label = WishlistStatus.PURCHASED.label, badge = "${state.wishlistSummary.purchasedCount}"),
        SegmentedItem(label = WishlistStatus.DROPPED.label, badge = "${state.wishlistSummary.droppedCount}"),
    )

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
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "心愿清单",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                        )
                        val actionBtnSize = if (palette.isVintage) 38.dp else 40.dp
                        val vintageCircleBorder = if (palette.isVintage) {
                            Modifier.border(0.8.dp, palette.frameBorderOuter, CircleShape)
                        } else {
                            Modifier
                        }
                        Box(
                            modifier = Modifier
                                .size(actionBtnSize)
                                .clip(CircleShape)
                                .background(palette.card)
                                .then(vintageCircleBorder)
                                .clickable(onClick = onOpenSearch),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IosIcons.Search,
                                contentDescription = "搜索",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        AnimatedMoneyText(
                            amount = CostCalculator.formatYuanCompact(state.wishlistSummary.pendingTotalCents),
                            numericValue = state.wishlistSummary.pendingTotalCents.toDouble(),
                            amountSize = 36.sp,
                            symbolSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        RollingNumberText(
                            text = "已解毒省 ¥${CostCalculator.formatYuanCompact(state.wishlistSummary.droppedSavedCents)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.wishlistSummary.droppedSavedCents > 0L) palette.green else palette.textTertiary,
                            numericValue = state.wishlistSummary.droppedSavedCents.toDouble(),
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    IosSlidingSegmentedControl(
                        segmentedItems = statusItems,
                        selectedIndex = statuses.indexOf(state.selectedWishlistFilter).coerceAtLeast(0),
                        onSelect = { idx -> onSelectFilter(statuses[idx]) },
                        height = 38.dp,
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
                    Spacer(Modifier.height(heroHeight))
                }

                if (itemsForFilter.isEmpty()) {
                    item(key = "empty") {
                        val isPendingDefaultEmpty = targetFilter == WishlistStatus.PENDING
                        BlankStampSlotCard(
                            title = when (targetFilter) {
                                WishlistStatus.PENDING -> "此刻无所求"
                                WishlistStatus.PURCHASED -> "尚无拔草"
                                WishlistStatus.DROPPED -> "尚无解毒"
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
    // Unified Action + Convert BottomSheet (in-place transition, no chained sheet flicker)
    activeItem?.let { entry ->
        var isConverting by remember(entry.wishlist.id) { mutableStateOf(false) }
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
            dismissOnScrimClick = !isConverting,
        ) {
            val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
            AnimatedContent(
                targetState = isConverting,
                transitionSpec = { EverthingMotion.sheetStepTransition(forward = targetState) },
                label = "wishlistSheetMode",
            ) { converting ->
                if (!converting) {
                    val sheetSpecTags = remember(entry.wishlist.specTags) {
                        SpecTagCodec.decode(entry.wishlist.specTags)
                    }
                    val (statusPillText, statusPillFg, statusPillBg) = when (entry.status) {
                        WishlistStatus.PENDING -> if (entry.isReadyToBuy) {
                            Triple("可入手 · 已冷静 ${entry.addedDays} 天", palette.green, palette.greenTint)
                        } else {
                            Triple("冷静中 · 剩 ${entry.remainingDays} 天", palette.textSecondary, palette.secondaryContainer)
                        }
                        WishlistStatus.PURCHASED -> Triple("已拔草", palette.green, palette.greenTint)
                        WishlistStatus.DROPPED -> Triple("已解毒", palette.textTertiary, palette.secondaryContainer)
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
                        // Open-stage cardless header: thumbnail + title/category/price+status + top-right quick icons
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                ItemThumbnail(
                                    imageFile = resolveImage(entry.wishlist.imagePath),
                                    iconKey = entry.wishlist.iconKey,
                                    fallbackText = entry.wishlist.name,
                                    size = 60.dp,
                                    cornerRadius = if (palette.isVintage) 10.dp else 15.dp,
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
                                                        dismissAnd {
                                                            onDismissActive()
                                                            onRequestDelete(entry)
                                                        }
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
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(top = 2.dp),
                                    ) {
                                        MoneyText(
                                            amount = CostCalculator.formatYuanCompact(entry.wishlist.estimatedPrice),
                                            amountSize = 18.sp,
                                            symbolSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        StatusPillBadge(
                                            text = statusPillText,
                                            textColor = statusPillFg,
                                            backgroundColor = statusPillBg,
                                        )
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
                                        text = "解毒",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                    )
                                }

                                val convertBtnInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = { isConverting = true },
                                    interactionSource = convertBtnInteraction,
                                    modifier = Modifier
                                        .weight(1.55f)
                                        .height(48.dp)
                                        .iosPressScale(convertBtnInteraction, pressedScale = 0.975f),
                                    shape = actionBtnShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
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
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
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
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
                                    ),
                                ) {
                                    Text("放回想买中", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
                                    .clickable { isConverting = false }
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
                            height = 42.dp,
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
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Text("确认入库", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
    val periodPresets = remember {
        listOf(
            "半年" to 180L,
            "1年" to 365L,
            "2年" to 730L,
            "3年" to 1095L,
        )
    }
    // null = showing historical average (when available); non-null = index in periodPresets
    var selectedPeriodIdx by remember(entry.wishlist.id, realityCheck) {
        mutableStateOf<Int?>(if (realityCheck != null) null else 1)
    }
    val haptic = LocalHapticFeedback.current
    val targetProgress = (entry.addedDays.toFloat() / entry.effectiveCooldownDays.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = EverthingMotion.spatialSpring(isVintage = palette.isVintage),
        label = "detailCooldownProgress",
    )

    IosCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(0.dp),
    ) {
        // Section 1: Cooldown progress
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
                    text = "冷静进度",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                )
                Text(
                    text = "${entry.addedDays}/${entry.effectiveCooldownDays} 天",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (entry.isReadyToBuy) palette.green else palette.textPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(palette.secondaryContainer),
            ) {
                if (animatedProgress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (entry.isReadyToBuy) palette.green else palette.accent),
                    )
                }
            }
        }

        // Section 2: Historical / projected daily cost
        if (estimatedPriceCents > 0L) {
            IosGroupedDivider()
            val chosenDays = selectedPeriodIdx?.let { periodPresets[it].second }
                ?: realityCheck?.referenceDays
                ?: 365L
            val projectedCents = estimatedPriceCents.toDouble() / chosenDays.coerceAtLeast(1L).toDouble()
            val isHistoricalMode = selectedPeriodIdx == null && realityCheck != null

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (realityCheck != null) {
                    val basisText = if (realityCheck.fromLineage) {
                        "参考「${realityCheck.subcategory}」换代链 · 均 ${realityCheck.referenceDays} 天"
                    } else {
                        "参考历史 ${realityCheck.sampleCount} 件${realityCheck.subcategory} · 均 ${realityCheck.referenceDays} 天"
                    }
                    Text(
                        text = basisText,
                        fontSize = 12.sp,
                        color = if (isHistoricalMode) palette.textSecondary else palette.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isHistoricalMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedPeriodIdx = null
                            },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isHistoricalMode) "历史日均" else "预计日均",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                    )
                    AnimatedMoneyText(
                        amount = CostCalculator.formatYuanDouble(projectedCents),
                        suffix = "/天",
                        numericValue = projectedCents,
                        amountSize = 20.sp,
                        symbolSize = 13.sp,
                        suffixSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Lightweight 4-period text/soft-pill row (no heavy slider bar)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val chipShape = RoundedCornerShape(8.dp)
                    periodPresets.forEachIndexed { idx, (label, _) ->
                        val active = selectedPeriodIdx == idx
                        val bg by animateColorAsState(
                            targetValue = if (active) palette.secondaryContainer else palette.card.copy(alpha = 0f),
                            animationSpec = EverthingMotion.effectsTween(150),
                            label = "periodChipBg_$idx",
                        )
                        val fg by animateColorAsState(
                            targetValue = if (active) palette.textPrimary else palette.textTertiary,
                            animationSpec = EverthingMotion.effectsTween(150),
                            label = "periodChipFg_$idx",
                        )
                        val chipBorder = if (active && palette.isVintage) {
                            Modifier.border(0.75.dp, palette.frameBorderOuter.copy(alpha = 0.7f), chipShape)
                        } else {
                            Modifier
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(chipShape)
                                .background(bg)
                                .then(chipBorder)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedPeriodIdx = if (active && realityCheck != null) null else idx
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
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
    IosCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = EverthingDimens.ItemCardRadius,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemThumbnail(
                    imageFile = imageFile,
                    iconKey = entry.wishlist.iconKey,
                    fallbackText = entry.wishlist.name,
                    size = 56.dp,
                    cornerRadius = if (palette.isVintage) 10.dp else 14.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = entry.wishlist.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = CategoryTaxonomy.formatLabel(entry.category.name, entry.wishlist.subcategory),
                        fontSize = 12.5.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(1.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MoneyText(
                            amount = CostCalculator.formatYuanCompact(entry.wishlist.estimatedPrice),
                            amountSize = 16.sp,
                            symbolSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (entry.status == WishlistStatus.PENDING) {
                            val targetProgress = (entry.addedDays.toFloat() / entry.effectiveCooldownDays.coerceAtLeast(1).toFloat())
                                .coerceIn(0f, 1f)
                            val animatedProgress by animateFloatAsState(
                                targetValue = targetProgress,
                                animationSpec = EverthingMotion.spatialSpring(isVintage = palette.isVintage),
                                label = "cooldownProgress",
                            )
                            Box(
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(palette.secondaryContainer),
                            ) {
                                if (animatedProgress > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedProgress)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(
                                                if (entry.isReadyToBuy) palette.green
                                                else palette.accent.copy(alpha = 0.62f)
                                            ),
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
