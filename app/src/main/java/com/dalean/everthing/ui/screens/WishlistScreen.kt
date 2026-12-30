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
                            realityCheck = state.wishlistRealityChecks[entry.wishlist.id],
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ItemThumbnail(
                                    imageFile = resolveImage(entry.wishlist.imagePath),
                                    iconKey = entry.wishlist.iconKey,
                                    fallbackText = entry.wishlist.name,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                ) {
                                    Text(
                                        text = entry.wishlist.name,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${CategoryTaxonomy.formatLabel(entry.category.name, entry.wishlist.subcategory)} · 已加入 ${entry.addedDays} 天",
                                        fontSize = 12.sp,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                MoneyText(
                                    amount = CostCalculator.formatYuan(entry.wishlist.estimatedPrice),
                                    amountSize = 18.sp,
                                    symbolSize = 13.sp,
                                )
                            }
                            val sheetSpecTags = remember(entry.wishlist.specTags) {
                                SpecTagCodec.decode(entry.wishlist.specTags)
                            }
                            if (sheetSpecTags.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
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
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = entry.wishlist.note,
                                    fontSize = 13.sp,
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        if (entry.status == WishlistStatus.PENDING) {
                            RealityCheckCard(
                                estimatedPriceCents = entry.wishlist.estimatedPrice,
                                realityCheck = state.wishlistRealityChecks[entry.wishlist.id],
                            )
                            val convertBtnInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = { isConverting = true },
                                interactionSource = convertBtnInteraction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .iosPressScale(convertBtnInteraction, pressedScale = 0.97f),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                            ) {
                                Text("转入资产", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                            IosCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                IosValueRow(
                                    label = "不买了",
                                    value = "",
                                    onClick = {
                                        dismissAnd {
                                            onMarkDropped(entry)
                                            onDismissActive()
                                        }
                                    },
                                )
                                IosGroupedDivider()
                                IosValueRow(
                                    label = "编辑心愿",
                                    value = "",
                                    onClick = {
                                        dismissAnd {
                                            onEditWishlist(entry)
                                            onDismissActive()
                                        }
                                    },
                                )
                                IosGroupedDivider()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            dismissAnd {
                                                onDismissActive()
                                                onRequestDelete(entry)
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "删除心愿",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.red,
                                    )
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
                            IosCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                if (convertedAsset != null) {
                                    IosValueRow(
                                        label = "查看对应资产",
                                        value = convertedAsset.item.name,
                                        onClick = {
                                            dismissAnd {
                                                onDismissActive()
                                                onOpenAsset(convertedAsset.item.id)
                                            }
                                        },
                                    )
                                    IosGroupedDivider()
                                }
                                if (entry.status == WishlistStatus.DROPPED) {
                                    IosValueRow(
                                        label = "放回想买中",
                                        value = "",
                                        onClick = {
                                            dismissAnd {
                                                onRestorePending(entry)
                                                onDismissActive()
                                            }
                                        },
                                    )
                                    IosGroupedDivider()
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            dismissAnd {
                                                onDismissActive()
                                                onRequestDelete(entry)
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "删除记录",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.red,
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
private fun RealityCheckCard(
    estimatedPriceCents: Long,
    realityCheck: RealityCheckResult?,
) {
    if (estimatedPriceCents <= 0L) return
    val palette = LocalEverthingPalette.current
    val presets = remember(realityCheck) {
        buildList {
            if (realityCheck != null) {
                add("历史均值" to realityCheck.referenceDays)
            }
            add("半年" to 180L)
            add("1年" to 365L)
            add("2年" to 730L)
            add("3年" to 1095L)
        }
    }
    var selectedIdx by remember(realityCheck) {
        mutableIntStateOf(if (realityCheck != null) 0 else 1) // default to history or 1 year
    }
    val chosenDays = presets.getOrElse(selectedIdx) { presets.first() }.second.coerceAtLeast(1L)
    val projectedCents = estimatedPriceCents.toDouble() / chosenDays.toDouble()

    IosCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "买前预期日均",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                )
                val basisText = if (realityCheck != null && selectedIdx == 0) {
                    if (realityCheck.fromLineage) {
                        "参考「${realityCheck.subcategory}」换代链 · 均 ${realityCheck.referenceDays} 天"
                    } else {
                        "参考历史 ${realityCheck.sampleCount} 件「${realityCheck.subcategory}」· 均 ${realityCheck.referenceDays} 天"
                    }
                } else {
                    "按预计服役 ${chosenDays} 天测算"
                }
                Text(
                    text = basisText,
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
                amountSize = 18.sp,
                symbolSize = 12.sp,
                suffixSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(10.dp))
        val haptic = LocalHapticFeedback.current
        val indicatorIndex by animateFloatAsState(
            targetValue = selectedIdx.toFloat(),
            animationSpec = EverthingMotion.segmentSpring(isVintage = palette.isVintage),
            label = "realityPillSlide",
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.secondaryContainer)
                .padding(2.dp),
        ) {
            val slotCount = presets.size.coerceAtLeast(1)
            val slotWidth = maxWidth / slotCount
            val slotWidthPx = constraints.maxWidth.toFloat() / slotCount

            Box(
                modifier = Modifier
                    .offset { IntOffset((indicatorIndex * slotWidthPx).roundToInt(), 0) }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accent),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                presets.forEachIndexed { idx, (label, _) ->
                    val active = idx == selectedIdx
                    val pillInteraction = remember { MutableInteractionSource() }
                    val pillFg by animateColorAsState(
                        targetValue = if (active) palette.onAccent else palette.textSecondary,
                        animationSpec = EverthingMotion.effectsTween(160),
                        label = "realityPillFg_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .iosPressScale(pillInteraction, pressedScale = 0.94f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = pillInteraction,
                                indication = null,
                            ) {
                                if (selectedIdx != idx) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedIdx = idx
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = pillFg,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WishlistCard(
    entry: WishlistWithCategory,
    realityCheck: RealityCheckResult?,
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
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemThumbnail(
                    imageFile = imageFile,
                    iconKey = entry.wishlist.iconKey,
                    fallbackText = entry.wishlist.name,
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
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
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val cardSpecTags = remember(entry.wishlist.specTags) {
                        SpecTagCodec.decode(entry.wishlist.specTags)
                    }
                    if (cardSpecTags.isNotEmpty()) {
                        val visibleTags = cardSpecTags.take(3)
                        val extraCount = cardSpecTags.size - visibleTags.size
                        WrapFlowRow(
                            horizontalSpacing = 5.dp,
                            verticalSpacing = 4.dp,
                        ) {
                            visibleTags.forEachIndexed { idx, tag ->
                                SpecTagChip(text = tag, index = idx)
                            }
                            if (extraCount > 0) {
                                Text(
                                    text = "+$extraCount",
                                    fontSize = 11.sp,
                                    color = palette.textTertiary,
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    val (statusText, textColor) = when (entry.status) {
                        WishlistStatus.PENDING -> if (entry.isReadyToBuy) {
                            "可入手 · 已冷静 ${entry.addedDays} 天" to palette.green
                        } else {
                            "冷静中 · 剩 ${entry.remainingDays} 天" to palette.textSecondary
                        }
                        WishlistStatus.PURCHASED -> "已拔草" to palette.green
                        WishlistStatus.DROPPED -> "已解毒" to palette.textTertiary
                    }
                    Text(
                        text = statusText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.status == WishlistStatus.PENDING && realityCheck != null) {
                        Text(
                            text = "按历史${realityCheck.subcategory}均 ${realityCheck.referenceDays} 天 · 预计 ¥${CostCalculator.formatYuanDouble(realityCheck.projectedDailyCostCents)}/天",
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                MoneyText(
                    amount = CostCalculator.formatYuanCompact(entry.wishlist.estimatedPrice),
                    amountSize = 17.sp,
                    symbolSize = 12.sp,
                )
            }
            if (entry.status == WishlistStatus.PENDING) {
                val targetProgress = (entry.addedDays.toFloat() / entry.effectiveCooldownDays.coerceAtLeast(1).toFloat())
                    .coerceIn(0f, 1f)
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = EverthingMotion.spatialSpring(),
                    label = "cooldownProgress",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(palette.secondaryContainer),
                ) {
                    if (animatedProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(3.5.dp)
                                .background(
                                    if (entry.isReadyToBuy) palette.green
                                    else palette.accent.copy(alpha = 0.45f)
                                ),
                        )
                    }
                }
            }
        }
    }
}
