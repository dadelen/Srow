package com.dalean.everthing.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemAttention
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.ui.MainUiState
import com.dalean.everthing.ui.components.AnimatedMoneyText
import com.dalean.everthing.ui.components.BlankStampSlotCard
import com.dalean.everthing.ui.components.IosCard
import com.dalean.everthing.ui.components.IosCardRole
import com.dalean.everthing.ui.components.IosGroupedDivider
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.IosModalSheet
import com.dalean.everthing.ui.components.IosSlidingSegmentedControl
import com.dalean.everthing.ui.components.ItemIconCatalog
import com.dalean.everthing.ui.components.ItemThumbnail
import com.dalean.everthing.ui.components.LocalIosSheetDismiss
import com.dalean.everthing.ui.components.MicroCheckInButton
import com.dalean.everthing.ui.components.MoneyText
import com.dalean.everthing.ui.components.ScrollLinkedHeroLayout
import com.dalean.everthing.ui.components.SegmentedItem
import com.dalean.everthing.ui.components.StatusPillBadge
import com.dalean.everthing.ui.components.VintageDaysPostmarkBadge
import com.dalean.everthing.ui.components.VintageTicketPriceRibbon
import com.dalean.everthing.ui.components.WrapFlowRow
import com.dalean.everthing.ui.components.vintageImageColorFilter
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.components.vintageStampInnerFrame
import com.dalean.everthing.ui.components.vintageStampPaperSurface
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import com.dalean.everthing.ui.theme.iosPressScale
import java.io.File

@Composable
fun AssetsScreen(
    state: MainUiState,
    bottomPadding: Dp,
    resolveImage: (String?) -> File?,
    onToggleStatus: (ItemStatus?) -> Unit,
    onOpenSearch: () -> Unit,
    onItemClick: (ItemWithDetails) -> Unit,
    onQuickCheckIn: (ItemWithDetails) -> Unit,
    onAddClick: () -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val palette = LocalEverthingPalette.current
    var showAttentionSheet by remember { mutableStateOf(false) }
    var showTierRuleSheet by remember { mutableStateOf(false) }
    var selectedSort by remember { mutableStateOf(com.dalean.everthing.data.model.ItemSortOption.UNIT_COST_DESC) }
    var showSortSheet by remember { mutableStateOf(false) }

    val statuses: List<ItemStatus?> = remember {
        listOf(null, ItemStatus.ACTIVE, ItemStatus.SOLD, ItemStatus.RETIRED)
    }
    val statusItems = remember(
        state.allItems.size,
        state.assetSummary.activeCount,
        state.assetSummary.soldCount,
        state.assetSummary.retiredCount,
    ) {
        listOf(
            SegmentedItem(label = "全部", badge = "${state.allItems.size}"),
            SegmentedItem(label = "在役", badge = "${state.assetSummary.activeCount}"),
            SegmentedItem(label = "售出", badge = "${state.assetSummary.soldCount}"),
            SegmentedItem(label = "退役", badge = "${state.assetSummary.retiredCount}"),
        )
    }
    val selectedIdx = statuses.indexOf(state.selectedStatusFilter).coerceAtLeast(0)

    // Keep an independent LazyGridState per filter page so pages stay warm and never flicker
    val filterGridStates = remember(gridState) { mutableMapOf<ItemStatus?, LazyGridState>(null to gridState) }
    fun gridStateFor(filter: ItemStatus?): LazyGridState =
        filterGridStates.getOrPut(filter) { LazyGridState() }

    val pagerState = rememberPagerState(
        initialPage = selectedIdx,
        pageCount = { statuses.size },
    )
    var currentHeroHeightPx by remember { mutableFloatStateOf(0f) }

    fun computeRawHeroOffset(grid: LazyGridState): Float =
        if (grid.firstVisibleItemIndex == 0) {
            -grid.firstVisibleItemScrollOffset.toFloat()
        } else {
            -(currentHeroHeightPx.coerceAtLeast(1f) + 64f)
        }

    LaunchedEffect(selectedIdx, palette.isVintage) {
        if (pagerState.currentPage != selectedIdx) {
            pagerState.animateScrollToPage(
                page = selectedIdx,
                animationSpec = EverthingMotion.pageSpring(isVintage = palette.isVintage),
            )
        }
    }

    ScrollLinkedHeroLayout(
        modifier = Modifier
            .fillMaxSize()
            .vintagePaperBackground(),
        heroTranslationYPx = {
            val current = pagerState.currentPage.coerceIn(0, statuses.lastIndex)
            val fraction = pagerState.currentPageOffsetFraction
            val baseOffset = computeRawHeroOffset(gridStateFor(statuses[current]))
            if (kotlin.math.abs(fraction) < 0.001f) {
                baseOffset.coerceAtMost(0f)
            } else {
                val neighborIdx = (if (fraction > 0f) current + 1 else current - 1)
                    .coerceIn(0, statuses.lastIndex)
                val neighborOffset = computeRawHeroOffset(gridStateFor(statuses[neighborIdx]))
                val t = kotlin.math.abs(fraction).coerceIn(0f, 1f)
                (baseOffset + (neighborOffset - baseOffset) * t).coerceAtMost(0f)
            }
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
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    role = IosCardRole.HERO,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 32.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showTierRuleSheet = true }
                                .padding(vertical = 2.dp),
                        ) {
                            Text(
                                text = "在役合计日成本",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = IosIcons.Info,
                                contentDescription = "查看日成本统计口径",
                                tint = palette.textTertiary,
                                modifier = Modifier.size(13.dp),
                            )
                        }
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
                                    contentDescription = "搜索与筛选",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.size(2.dp))
                    AnimatedMoneyText(
                        amount = CostCalculator.formatYuanDoubleCompact(state.assetSummary.activeDailyCostCents),
                        suffix = "/天",
                        numericValue = state.assetSummary.activeDailyCostCents,
                        amountSize = 32.sp,
                        symbolSize = 19.sp,
                        suffixSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (state.settings.dailyCostTierFilterEnabled && state.assetSummary.excludedNewActiveCount > 0) {
                        Spacer(Modifier.size(4.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showTierRuleSheet = true }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "${state.assetSummary.excludedNewActiveCount} 件新购物品暂未计入",
                                fontSize = 12.sp,
                                color = palette.textSecondary,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = IosIcons.ChevronRight,
                                contentDescription = null,
                                tint = palette.textTertiary,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                    Spacer(Modifier.size(10.dp))
                    IosSlidingSegmentedControl(
                        segmentedItems = statusItems,
                        selectedIndex = selectedIdx,
                        onSelect = { idx -> onToggleStatus(statuses[idx]) },
                        height = 34.dp,
                    )
                }

                AnimatedVisibility(
                    visible = state.attentionItems.isNotEmpty(),
                    enter = EverthingMotion.expandVertical(isVintage = palette.isVintage),
                    exit = EverthingMotion.shrinkVertical(isVintage = palette.isVintage),
                ) {
                    val warrantyCount = state.attentionItems.count { it.hasWarrantyAlert }
                    val idleCount = state.attentionItems.count { it.hasIdleAlert }
                    val summaryParts = buildList {
                        if (warrantyCount > 0) add("$warrantyCount 质保临期")
                        if (idleCount > 0) add("$idleCount 长期闲置")
                    }.joinToString(" · ")
                    Column {
                        Spacer(Modifier.height(12.dp))
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            onClick = { showAttentionSheet = true },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(palette.amber),
                                )
                                Text(
                                    text = "${state.attentionItems.size} 项待关注 · $summaryParts",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = IosIcons.ChevronRight,
                                    contentDescription = "查看待关注物品",
                                    tint = palette.textTertiary.copy(alpha = 0.72f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { heroHeight ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            pageSpacing = 16.dp,
            userScrollEnabled = false,
            modifier = Modifier.fillMaxSize(),
        ) { pageIdx ->
            val targetFilter = statuses[pageIdx]
            val itemsForFilter = remember(targetFilter, state.allItems, selectedSort) {
                val base = state.allItems.filter { detail -> targetFilter == null || detail.status == targetFilter }
                when (selectedSort) {
                    com.dalean.everthing.data.model.ItemSortOption.UNIT_COST_DESC ->
                        CostCalculator.sortItemsByUnitCost(base, descending = true)
                    com.dalean.everthing.data.model.ItemSortOption.UNIT_COST_ASC ->
                        CostCalculator.sortItemsByUnitCost(base, descending = false)
                    com.dalean.everthing.data.model.ItemSortOption.PURCHASE_DATE_DESC ->
                        base.sortedByDescending { it.item.purchaseDate }
                    com.dalean.everthing.data.model.ItemSortOption.MAINTENANCE_DESC ->
                        base.sortedByDescending { it.breakdown.maintenanceTotalCents }
                    com.dalean.everthing.data.model.ItemSortOption.SERVICE_DAYS_DESC ->
                        base.sortedByDescending { it.breakdown.serviceDays }
                }
            }
            val buckets = remember(itemsForFilter) {
                val byDay = itemsForFilter.filter { it.calcMode == CalcMode.BY_DAY }
                val byCountUsed = itemsForFilter.filter { it.calcMode == CalcMode.BY_COUNT && it.breakdown.unitCostCents != null }
                val byCountUnused = itemsForFilter.filter { it.calcMode == CalcMode.BY_COUNT && it.breakdown.unitCostCents == null }
                buildList {
                    if (byDay.isNotEmpty()) add(Triple("bucket_day", "按天计费", byDay))
                    if (byCountUsed.isNotEmpty()) add(Triple("bucket_count", "按次计费", byCountUsed))
                    if (byCountUnused.isNotEmpty()) add(Triple("bucket_unused", "尚未使用", byCountUnused))
                }
            }
            val filterGridState = gridStateFor(targetFilter)

            LazyVerticalGrid(
                state = filterGridState,
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = EverthingDimens.ScreenHorizontalPadding,
                    end = EverthingDimens.ScreenHorizontalPadding,
                    bottom = bottomPadding,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "__hero_spacer__", span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(Modifier.height(heroHeight))
                }

                if (itemsForFilter.isNotEmpty()) {
                    item(key = "__sort_bar__", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showSortSheet = true }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = selectedSort.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textSecondary,
                                )
                                Icon(
                                    imageVector = IosIcons.CaretUpDown,
                                    contentDescription = "切换排序方式",
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Text(
                                text = "筛选",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenSearch)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                if (itemsForFilter.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        val isCompletelyEmpty = state.allItems.isEmpty()
                        val slotTitle = when {
                            isCompletelyEmpty -> "留白一格"
                            targetFilter == ItemStatus.ACTIVE -> "尚无在役"
                            targetFilter == ItemStatus.SOLD -> "尚无售出"
                            targetFilter == ItemStatus.RETIRED -> "尚无退役"
                            else -> "留白一格"
                        }
                        BlankStampSlotCard(
                            title = slotTitle,
                            hint = if (isCompletelyEmpty) "轻点收纳入册" else null,
                            onClick = if (isCompletelyEmpty) onAddClick else null,
                        )
                    }
                } else {
                    val showGroupHeaders = buckets.size > 1
                    buckets.forEachIndexed { bucketIdx, (bucketKey, bucketLabel, bucketItems) ->
                        if (showGroupHeaders) {
                            item(key = bucketKey, span = { GridItemSpan(maxLineSpan) }) {
                                AssetBillingGroupHeader(
                                    title = bucketLabel,
                                    count = bucketItems.size,
                                    topPadding = if (bucketIdx == 0) 2.dp else 8.dp,
                                )
                            }
                        }
                        items(bucketItems, key = { it.item.id }) { detail ->
                            AssetSquareCard(
                                detail = detail,
                                imageFile = resolveImage(detail.item.imagePath),
                                hasAttentionAlert = detail.item.id in state.attentionItemIds,
                                onClick = { onItemClick(detail) },
                                onQuickCheckIn = { onQuickCheckIn(detail) },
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
    }

    if (showAttentionSheet) {
        AttentionItemsSheet(
            items = state.attentionItems,
            resolveImage = resolveImage,
            onItemClick = { detail ->
                showAttentionSheet = false
                onItemClick(detail)
            },
            onDismiss = { showAttentionSheet = false },
        )
    }

    if (showTierRuleSheet) {
        DailyCostTierRuleSheet(
            onDismiss = { showTierRuleSheet = false },
        )
    }

    if (showSortSheet) {
        IosModalSheet(
            onDismissRequest = { showSortSheet = false },
            containerColor = palette.background,
        ) {
            val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "排序方式",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    com.dalean.everthing.data.model.ItemSortOption.entries.forEachIndexed { idx, option ->
                        if (idx > 0) IosGroupedDivider()
                        val isSelected = option == selectedSort
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dismissAnd {
                                        selectedSort = option
                                        showSortSheet = false
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = option.label,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = palette.textPrimary,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = IosIcons.Check,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttentionItemsSheet(
    items: List<ItemAttention>,
    resolveImage: (String?) -> File?,
    onItemClick: (ItemWithDetails) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "待关注物品",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                items.forEachIndexed { idx, att ->
                    if (idx > 0) IosGroupedDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                dismissAnd { onItemClick(att.detail) }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ItemThumbnail(
                            imageFile = resolveImage(att.detail.item.imagePath),
                            iconKey = att.detail.item.iconKey,
                            size = 42.dp,
                            cornerRadius = 11.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = att.detail.item.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            WrapFlowRow(
                                horizontalSpacing = 6.dp,
                                verticalSpacing = 4.dp,
                            ) {
                                att.warrantyExpiringDays?.let { days ->
                                    StatusPillBadge(
                                        text = "质保剩 $days 天",
                                        textColor = palette.amber,
                                        backgroundColor = palette.amberTint,
                                    )
                                }
                                att.idleDays?.let { days ->
                                    StatusPillBadge(
                                        text = "已闲置 $days 天",
                                        textColor = palette.amber,
                                        backgroundColor = palette.amberTint,
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = IosIcons.ChevronRight,
                            contentDescription = null,
                            tint = palette.textTertiary.copy(alpha = 0.72f),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AssetBillingGroupHeader(
    title: String,
    count: Int,
    topPadding: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = 2.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "$title · $count",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textSecondary,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.5.dp)
                .background(palette.hairline),
        )
    }
}

@Composable
internal fun AssetSquareCard(
    detail: ItemWithDetails,
    imageFile: File?,
    hasAttentionAlert: Boolean = false,
    onClick: () -> Unit,
    onQuickCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    if (palette.isVintage) {
        VintageAssetStampCard(
            detail = detail,
            imageFile = imageFile,
            hasAttentionAlert = hasAttentionAlert,
            onClick = onClick,
            onQuickCheckIn = onQuickCheckIn,
            modifier = modifier,
        )
        return
    }
    val isArchived = detail.status != ItemStatus.ACTIVE
    val alpha = if (isArchived) 0.72f else 1f
    val context = LocalContext.current
    val thumbPx = with(LocalDensity.current) { 106.dp.roundToPx() }
    val model: Any = if (imageFile != null) {
        imageFile
    } else {
        ItemIconCatalog.assetUriFor(detail.item.iconKey)
    }
    val imageRequest = remember(model, thumbPx) {
        ImageRequest.Builder(context)
            .data(model)
            .size(thumbPx, thumbPx)
            .crossfade(false)
            .build()
    }

    IosCard(
        modifier = modifier.aspectRatio(0.83f),
        cornerRadius = EverthingDimens.ItemCardRadius,
        contentPadding = PaddingValues(0.dp),
        role = IosCardRole.ITEM,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 11.dp)
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: left progress anchor (days/count + optional badge/+1), right daily/unit cost
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when {
                        detail.calcMode == CalcMode.BY_COUNT && detail.status == ItemStatus.ACTIVE -> {
                            AnimatedContent(
                                targetState = detail.breakdown.useCount,
                                transitionSpec = {
                                    (slideInVertically(EverthingMotion.effectsTween(160)) { it / 2 } + fadeIn(EverthingMotion.effectsTween(140))) togetherWith
                                        (slideOutVertically(EverthingMotion.effectsTween(120)) { -it / 2 } + fadeOut(EverthingMotion.microTween()))
                                },
                                label = "useCountTick",
                            ) { count ->
                                Text(
                                    text = "${count}次",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textSecondary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                            MicroCheckInButton(
                                onClick = onQuickCheckIn,
                                buttonSize = 20.dp,
                                touchSize = 24.dp,
                                iconSize = 12.dp,
                                containerColor = palette.secondaryContainer,
                                iconTint = palette.textPrimary,
                            )
                        }
                        else -> {
                            Text(
                                text = if (detail.calcMode == CalcMode.BY_COUNT) {
                                    "${detail.breakdown.useCount}次"
                                } else {
                                    "${detail.breakdown.serviceDays}天"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }

                when (detail.calcMode) {
                    CalcMode.BY_DAY -> {
                        MoneyText(
                            amount = CostCalculator.formatYuanDoubleCompact(detail.breakdown.dailyCostCents),
                            suffix = "/天",
                            amountSize = 14.sp,
                            symbolSize = 10.5.sp,
                            suffixSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary.copy(alpha = alpha),
                        )
                    }
                    CalcMode.BY_COUNT -> {
                        val unit = detail.breakdown.unitCostCents
                        if (unit == null) {
                            Text(
                                text = "尚未使用",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                            )
                        } else {
                            MoneyText(
                                amount = CostCalculator.formatYuanDoubleCompact(unit),
                                suffix = "/次",
                                amountSize = 14.sp,
                                symbolSize = 10.5.sp,
                                suffixSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary.copy(alpha = alpha),
                            )
                        }
                    }
                }
            }

            // Visual stage: center item icon/photo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val isRealPhoto = imageFile != null
                if (isRealPhoto) {
                    Box(
                        modifier = Modifier
                            .sizeIn(maxWidth = 84.dp, maxHeight = 84.dp)
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.secondaryContainer.copy(alpha = 0.5f))
                            .border(0.5.dp, palette.hairline, RoundedCornerShape(16.dp)),
                    ) {
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                } else {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        modifier = Modifier
                            .sizeIn(maxWidth = 88.dp, maxHeight = 88.dp)
                            .aspectRatio(1f, matchHeightConstraintsFirst = true),
                        contentScale = ContentScale.Fit,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Bottom title only: clean single/two-line item identity
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 34.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = detail.item.name,
                    fontSize = 13.5.sp,
                    lineHeight = 17.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary.copy(alpha = alpha),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun VintageAssetStampCard(
    detail: ItemWithDetails,
    imageFile: File?,
    hasAttentionAlert: Boolean = false,
    onClick: () -> Unit,
    onQuickCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val isArchived = detail.status != ItemStatus.ACTIVE
    val contentAlpha = if (isArchived) 0.72f else 1f
    val context = LocalContext.current
    val thumbPx = with(LocalDensity.current) { 96.dp.roundToPx() }
    val model: Any = if (imageFile != null) {
        imageFile
    } else {
        ItemIconCatalog.assetUriFor(detail.item.iconKey)
    }
    val imageRequest = remember(model, thumbPx) {
        ImageRequest.Builder(context)
            .data(model)
            .size(thumbPx, thumbPx)
            .crossfade(false)
            .build()
    }
    val bands = palette.stampBandColors
    val ticketColor = if (isArchived) {
        if (palette.isDark) Color(0xFF4A4641) else Color(0xFF6D6860)
    } else {
        bands[((detail.item.id.toInt() and 0x7FFFFFFF) % bands.size)]
    }
    val ticketTextColor = Color(0xFFFCFBF7)
    // Soft aged-sepia letterpress ink for borders & circular postmark
    val pressInkColor = if (palette.isDark) {
        Color(0xFFD5C3AA).copy(alpha = if (isArchived) 0.64f else 0.86f)
    } else {
        Color(0xFF7D6955).copy(alpha = if (isArchived) 0.58f else 0.78f)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val progressText = if (detail.calcMode == CalcMode.BY_COUNT) {
        "${detail.breakdown.useCount}次"
    } else {
        "${detail.breakdown.serviceDays}天"
    }

    Box(
        modifier = modifier
            .aspectRatio(0.78f)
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
                bottomInset = 22.dp,
                seed = detail.item.id.toInt(),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        // Top-left circular ink postmark with days/count & wavy cancellation lines
        VintageDaysPostmarkBadge(
            text = progressText,
            animateCount = if (detail.calcMode == CalcMode.BY_COUNT && detail.status == ItemStatus.ACTIVE) {
                detail.breakdown.useCount
            } else {
                null
            },
            inkColor = pressInkColor,
            paperColor = palette.card,
            hasAttentionAlert = false,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 7.dp, top = 6.dp),
        )

        // Top-right +1 quick check-in button for active BY_COUNT items
        if (detail.calcMode == CalcMode.BY_COUNT && detail.status == ItemStatus.ACTIVE) {
            MicroCheckInButton(
                onClick = onQuickCheckIn,
                buttonSize = 24.dp,
                touchSize = 42.dp,
                iconSize = 13.dp,
                containerColor = palette.card,
                iconTint = ticketColor,
                borderColor = ticketColor.copy(alpha = 0.72f),
                borderWidth = 0.9.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp),
            )
        }

        // Clean paper middle stage (no background clutter) + name + bottom straddling serrated ticket
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, top = 34.dp, bottom = 9.dp)
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val isRealPhoto = imageFile != null
                val vintageFilter = vintageImageColorFilter(palette)
                if (isRealPhoto) {
                    Box(
                        modifier = Modifier
                            .sizeIn(maxWidth = 96.dp, maxHeight = 96.dp)
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.secondaryContainer.copy(alpha = 0.4f))
                            .border(0.6.dp, palette.hairline, RoundedCornerShape(11.dp)),
                    ) {
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            colorFilter = vintageFilter,
                        )
                    }
                } else {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        modifier = Modifier
                            .sizeIn(maxWidth = 96.dp, maxHeight = 96.dp)
                            .aspectRatio(1f, matchHeightConstraintsFirst = true),
                        contentScale = ContentScale.Fit,
                        colorFilter = vintageFilter,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 35.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Text(
                    text = detail.item.name,
                    fontSize = 13.5.sp,
                    lineHeight = 17.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary.copy(alpha = contentAlpha),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(5.dp))

            // Centered serrated vintage ticket plaque straddling the bottom double border
            VintageTicketPriceRibbon(
                ticketColor = ticketColor,
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .heightIn(min = 26.dp),
            ) {
                when (detail.calcMode) {
                    CalcMode.BY_DAY -> {
                        MoneyText(
                            amount = CostCalculator.formatYuanDoubleCompact(detail.breakdown.dailyCostCents),
                            suffix = "/天",
                            amountSize = 14.5.sp,
                            symbolSize = 10.5.sp,
                            suffixSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ticketTextColor,
                            suffixColor = ticketTextColor.copy(alpha = 0.88f),
                        )
                    }
                    CalcMode.BY_COUNT -> {
                        val unit = detail.breakdown.unitCostCents
                        if (unit == null) {
                            Text(
                                text = "尚未使用",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ticketTextColor,
                            )
                        } else {
                            MoneyText(
                                amount = CostCalculator.formatYuanDoubleCompact(unit),
                                suffix = "/次",
                                amountSize = 14.5.sp,
                                symbolSize = 10.5.sp,
                                suffixSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ticketTextColor,
                                suffixColor = ticketTextColor.copy(alpha = 0.88f),
                            )
                        }
                    }
                }
            }
        }
    }
}
