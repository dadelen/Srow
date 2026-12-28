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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemAttention
import com.dalean.everthing.data.model.ItemSortOption
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.ui.MainUiState
import com.dalean.everthing.ui.components.EmptyPlaceholder
import com.dalean.everthing.ui.components.IosCard
import com.dalean.everthing.ui.components.IosGroupedDivider
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.IosModalSheet
import com.dalean.everthing.ui.components.IosSlidingSegmentedControl
import com.dalean.everthing.ui.components.ItemIconCatalog
import com.dalean.everthing.ui.components.ItemThumbnail
import com.dalean.everthing.ui.components.LocalIosSheetDismiss
import com.dalean.everthing.ui.components.MoneyText
import com.dalean.everthing.ui.components.SegmentedItem
import com.dalean.everthing.ui.components.StatusPillBadge
import com.dalean.everthing.ui.components.WrapFlowRow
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
    onSelectCategoryFilter: (Long?, String?) -> Unit,
    onUpdateSearchQuery: (String) -> Unit,
    onClearFilters: () -> Unit,
    onSelectSort: (ItemSortOption) -> Unit,
    onItemClick: (ItemWithDetails) -> Unit,
    onQuickCheckIn: (ItemWithDetails) -> Unit,
    onAddClick: () -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val palette = LocalEverthingPalette.current
    var showSortSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showAttentionSheet by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    val searchBarVisible = searchExpanded || state.assetSearchQuery.isNotBlank()
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            searchFocusRequester.requestFocus()
        }
    }
    val hasActiveFilter = state.selectedCategoryId != null ||
        state.selectedSubcategoryFilter != null
    val activeFilterLabel = remember(
        state.categories,
        state.selectedCategoryId,
        state.selectedSubcategoryFilter,
    ) {
        val catName = state.categories.firstOrNull { it.id == state.selectedCategoryId }?.name
        state.selectedSubcategoryFilter ?: catName ?: "筛选"
    }
    val isCustomSort = state.selectedSortOption != ItemSortOption.UNIT_COST_DESC

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(
            start = EverthingDimens.ScreenHorizontalPadding,
            end = EverthingDimens.ScreenHorizontalPadding,
            bottom = bottomPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Unified top summary card: daily cost hero + embedded status segmented control
        item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
            val statuses: List<ItemStatus?> = listOf(null, ItemStatus.ACTIVE, ItemStatus.SOLD, ItemStatus.RETIRED)
            val statusItems = listOf(
                SegmentedItem(label = "全部", badge = "${state.allItems.size}"),
                SegmentedItem(label = "在役", badge = "${state.assetSummary.activeCount}"),
                SegmentedItem(label = "售出", badge = "${state.assetSummary.soldCount}"),
                SegmentedItem(label = "退役", badge = "${state.assetSummary.retiredCount}"),
            )
            val selectedIdx = statuses.indexOf(state.selectedStatusFilter).coerceAtLeast(0)

            Column(modifier = Modifier.fillMaxWidth()) {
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
                        text = "日均成本",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (searchBarVisible) palette.accent else palette.card)
                                .clickable {
                                    if (searchBarVisible) {
                                        searchExpanded = false
                                        onUpdateSearchQuery("")
                                    } else {
                                        searchExpanded = true
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IosIcons.Search,
                                contentDescription = "搜索",
                                tint = if (searchBarVisible) palette.onAccent else palette.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        AnimatedContent(
                            targetState = hasActiveFilter,
                            transitionSpec = {
                                fadeIn(EverthingMotion.effectsTween(160)) togetherWith
                                    fadeOut(EverthingMotion.microTween())
                            },
                            label = "filterChipTransition",
                        ) { active ->
                            if (active) {
                                Row(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                        .clickable { showFilterSheet = true }
                                        .padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = activeFilterLabel,
                                        color = palette.onAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 96.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onClearFilters),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = IosIcons.Close,
                                            contentDescription = "清除筛选",
                                            tint = palette.onAccent,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable { showFilterSheet = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = IosIcons.Filter,
                                        contentDescription = "分类筛选",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isCustomSort) palette.accent else palette.card)
                                .clickable { showSortSheet = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IosIcons.Sort,
                                contentDescription = "排序",
                                tint = if (isCustomSort) palette.onAccent else palette.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                    Spacer(Modifier.size(6.dp))
                    AnimatedContent(
                        targetState = state.assetSummary.activeDailyCostCents,
                        transitionSpec = {
                            fadeIn(EverthingMotion.effectsTween(160)) togetherWith
                                fadeOut(EverthingMotion.microTween())
                        },
                        label = "heroDailyCost",
                    ) { cents ->
                        MoneyText(
                            amount = CostCalculator.formatYuanDoubleCompact(cents),
                            suffix = "/天",
                            amountSize = 36.sp,
                            symbolSize = 21.sp,
                            suffixSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.size(14.dp))
                    IosSlidingSegmentedControl(
                        segmentedItems = statusItems,
                        selectedIndex = selectedIdx,
                        onSelect = { idx -> onToggleStatus(statuses[idx]) },
                        height = 38.dp,
                    )
                }

                AnimatedVisibility(
                    visible = searchBarVisible,
                    enter = EverthingMotion.expandVertical(),
                    exit = EverthingMotion.shrinkVertical(),
                ) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.card)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = IosIcons.Search,
                                    contentDescription = null,
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (state.assetSearchQuery.isEmpty()) {
                                        Text(
                                            text = "搜索名称、分类、规格或备注",
                                            fontSize = 14.sp,
                                            color = palette.textTertiary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        value = state.assetSearchQuery,
                                        onValueChange = onUpdateSearchQuery,
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 14.sp, color = palette.textPrimary),
                                        cursorBrush = SolidColor(palette.accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(searchFocusRequester),
                                    )
                                }
                                if (state.assetSearchQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(palette.secondaryContainer)
                                            .clickable { onUpdateSearchQuery("") },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = IosIcons.Close,
                                            contentDescription = "清除搜索",
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "取消",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        searchExpanded = false
                                        onUpdateSearchQuery("")
                                    }
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = state.attentionItems.isNotEmpty() && !searchBarVisible,
                    enter = EverthingMotion.expandVertical(),
                    exit = EverthingMotion.shrinkVertical(),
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
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.filteredItems.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                val crossStatusMatchCount = remember(
                    state.allItems,
                    state.selectedStatusFilter,
                    state.selectedCategoryId,
                    state.selectedSubcategoryFilter,
                    state.assetSearchQuery,
                ) {
                    val q = state.assetSearchQuery.trim().lowercase()
                    if (q.isEmpty() || state.selectedStatusFilter == null) {
                        0
                    } else {
                        state.allItems.count { detail ->
                            val matchesCat = state.selectedCategoryId == null || detail.item.categoryId == state.selectedCategoryId
                            val matchesSub = state.selectedSubcategoryFilter == null || detail.item.subcategory == state.selectedSubcategoryFilter
                            val matchesQuery = detail.item.name.lowercase().contains(q) ||
                                detail.category.name.lowercase().contains(q) ||
                                (detail.item.subcategory?.lowercase()?.contains(q) == true) ||
                                (detail.item.specTags?.lowercase()?.contains(q) == true) ||
                                (detail.item.note?.lowercase()?.contains(q) == true)
                            matchesCat && matchesSub && matchesQuery
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val isCompletelyEmpty = state.allItems.isEmpty()
                    EmptyPlaceholder(
                        icon = IosIcons.TabAssets,
                        title = if (isCompletelyEmpty) "暂无物品" else "当前筛选下暂无物品",
                        subtitle = if (isCompletelyEmpty) "点击右下角 + 或分享订单截图快速录入" else null,
                        actionLabel = when {
                            isCompletelyEmpty -> "添加第一件物品"
                            crossStatusMatchCount == 0 && (hasActiveFilter || state.assetSearchQuery.isNotBlank()) -> "清空筛选"
                            else -> null
                        },
                        onAction = when {
                            isCompletelyEmpty -> onAddClick
                            crossStatusMatchCount == 0 && (hasActiveFilter || state.assetSearchQuery.isNotBlank()) -> {
                                {
                                    onClearFilters()
                                    if (state.assetSearchQuery.isNotBlank()) {
                                        searchExpanded = false
                                        onUpdateSearchQuery("")
                                    }
                                }
                            }
                            else -> null
                        },
                    )
                    if (crossStatusMatchCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.card)
                                .clickable { onToggleStatus(null) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "全部状态中有 $crossStatusMatchCount 件匹配 · 切换查看",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }
            }
        } else {
            // 2-Column 1:1 Square Rounded Asset Cards Grid (clean instant filter updates, zero overlap flicker)
            items(state.filteredItems, key = { it.item.id }) { detail ->
                AssetSquareCard(
                    detail = detail,
                    imageFile = resolveImage(detail.item.imagePath),
                    hasAttentionAlert = detail.item.id in state.attentionItemIds,
                    onClick = { onItemClick(detail) },
                    onQuickCheckIn = { onQuickCheckIn(detail) },
                )
            }
        }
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "排序方式",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    ItemSortOption.entries.forEachIndexed { idx, option ->
                        if (idx > 0) IosGroupedDivider()
                        val selected = option == state.selectedSortOption
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectSort(option)
                                    dismissAnd { showSortSheet = false }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = option.label,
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
                }
            }
        }
    }
    if (showFilterSheet) {
        AssetFilterSheet(
            state = state,
            onSelectCategoryFilter = onSelectCategoryFilter,
            onClearFilters = onClearFilters,
            onDismiss = { showFilterSheet = false },
        )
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
                            tint = palette.textTertiary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetFilterSheet(
    state: MainUiState,
    onSelectCategoryFilter: (Long?, String?) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    var activeCategoryId by remember(state.selectedCategoryId) {
        mutableStateOf(state.selectedCategoryId)
    }
    val statusMatchedItems = remember(state.allItems, state.selectedStatusFilter) {
        state.allItems.filter { detail ->
            state.selectedStatusFilter == null || detail.status == state.selectedStatusFilter
        }
    }
    val countByCategory = remember(statusMatchedItems) {
        statusMatchedItems.groupingBy { it.item.categoryId }.eachCount()
    }
    val activeCategory = remember(state.categories, activeCategoryId) {
        state.categories.firstOrNull { it.id == activeCategoryId }
    }
    val subCounts = remember(statusMatchedItems, activeCategoryId) {
        if (activeCategoryId == null) {
            emptyList()
        } else {
            statusMatchedItems
                .filter { it.item.categoryId == activeCategoryId && !it.item.subcategory.isNullOrBlank() }
                .groupingBy { it.item.subcategory!! }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .map { it.key to it.value }
        }
    }
    val hasAnyFilter = state.selectedCategoryId != null ||
        state.selectedSubcategoryFilter != null

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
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
                    text = "分类筛选",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                if (hasAnyFilter) {
                    TextButton(
                        onClick = {
                            onClearFilters()
                            activeCategoryId = null
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text("重置", fontSize = 13.sp, color = palette.textSecondary)
                    }
                }
            }

            Text(
                text = "大类",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            WrapFlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = 8.dp,
                verticalSpacing = 8.dp,
            ) {
                val allActive = activeCategoryId == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(EverthingDimens.ChipRadius))
                        .background(if (allActive) palette.accent else palette.card)
                        .clickable {
                            activeCategoryId = null
                            onSelectCategoryFilter(null, null)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "全部 ${statusMatchedItems.size}",
                        fontSize = 13.sp,
                        fontWeight = if (allActive) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (allActive) palette.onAccent else palette.textPrimary,
                    )
                }
                state.categories.forEach { cat ->
                    val count = countByCategory[cat.id] ?: 0
                    val active = activeCategoryId == cat.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(EverthingDimens.ChipRadius))
                            .background(if (active) palette.accent else palette.card)
                            .clickable {
                                activeCategoryId = cat.id
                                onSelectCategoryFilter(cat.id, null)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = if (count > 0) "${cat.name} $count" else cat.name,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) palette.onAccent else if (count > 0) palette.textPrimary else palette.textTertiary,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = activeCategory != null && subCounts.isNotEmpty(),
                enter = EverthingMotion.expandVertical(),
                exit = EverthingMotion.shrinkVertical(),
            ) {
                val cat = activeCategory
                if (cat != null && subCounts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "细分类（${cat.name}）",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        WrapFlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 8.dp,
                            verticalSpacing = 8.dp,
                        ) {
                            val allSubActive = state.selectedCategoryId == cat.id && state.selectedSubcategoryFilter == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(EverthingDimens.ChipRadius))
                                    .background(if (allSubActive) palette.accent else palette.card)
                                    .clickable {
                                        onSelectCategoryFilter(cat.id, null)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = "全部${cat.name}",
                                    fontSize = 12.sp,
                                    fontWeight = if (allSubActive) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (allSubActive) palette.onAccent else palette.textPrimary,
                                )
                            }
                            subCounts.forEach { (sub, count) ->
                                val active = state.selectedCategoryId == cat.id && state.selectedSubcategoryFilter == sub
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(EverthingDimens.ChipRadius))
                                        .background(if (active) palette.accent else palette.card)
                                        .clickable {
                                            onSelectCategoryFilter(cat.id, sub)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = "$sub $count",
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (active) palette.onAccent else palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { dismissAnd(onDismiss) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
            ) {
                Text(
                    text = "查看 ${state.filteredItems.size} 件结果",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun AssetSquareCard(
    detail: ItemWithDetails,
    imageFile: File?,
    hasAttentionAlert: Boolean = false,
    onClick: () -> Unit,
    onQuickCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val isArchived = detail.status != ItemStatus.ACTIVE
    val alpha = if (isArchived) 0.72f else 1f
    val model: Any = if (imageFile != null) {
        imageFile
    } else {
        ItemIconCatalog.assetUriFor(detail.item.iconKey)
    }

    IosCard(
        modifier = modifier.aspectRatio(0.92f),
        cornerRadius = EverthingDimens.ItemCardRadius,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Top-left progress anchor (always preserves service days/use count, plus compact status & alert dot)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 11.dp, end = 44.dp),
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
                                fontWeight = FontWeight.Normal,
                                color = palette.textTertiary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = if (detail.calcMode == CalcMode.BY_COUNT) {
                                "${detail.breakdown.useCount}次"
                            } else {
                                "${detail.breakdown.serviceDays}天"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = palette.textTertiary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
                if (hasAttentionAlert) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.amber),
                    )
                }
            }

            // Unclipped 40dp top-right check-in button for active BY_COUNT items
            if (detail.calcMode == CalcMode.BY_COUNT && detail.status == ItemStatus.ACTIVE) {
                val plusInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 2.dp)
                        .size(40.dp)
                        .iosPressScale(plusInteraction, pressedScale = 0.86f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = plusInteraction,
                            indication = null,
                            onClick = onQuickCheckIn,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(palette.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = IosIcons.Add,
                            contentDescription = "使用+1",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 12.dp, top = 26.dp, bottom = 14.dp)
                    .semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Visual stage: uniform 68dp square for real photos (cropped + subtle border) and transparent icons (fit)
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
                                .size(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.secondaryContainer.copy(alpha = 0.5f))
                                .border(0.5.dp, palette.hairline, RoundedCornerShape(16.dp)),
                        ) {
                            AsyncImage(
                                model = model,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    } else {
                        AsyncImage(
                            model = model,
                            contentDescription = null,
                            modifier = Modifier
                                .sizeIn(maxWidth = 68.dp, maxHeight = 68.dp)
                                .fillMaxSize(),
                            contentScale = ContentScale.Fit,
                        )
                    }
                }

                Spacer(Modifier.size(6.dp))

                Text(
                    text = detail.item.name,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.size(5.dp))

                when (detail.calcMode) {
                    CalcMode.BY_DAY -> {
                        MoneyText(
                            amount = CostCalculator.formatYuanDoubleCompact(detail.breakdown.dailyCostCents),
                            suffix = "/天",
                            amountSize = 19.sp,
                            symbolSize = 13.sp,
                            suffixSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary.copy(alpha = alpha),
                        )
                    }
                    CalcMode.BY_COUNT -> {
                        val unit = detail.breakdown.unitCostCents
                        if (unit == null) {
                            Text(
                                text = "尚未使用",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textSecondary,
                            )
                        } else {
                            MoneyText(
                                amount = CostCalculator.formatYuanDoubleCompact(unit),
                                suffix = "/次",
                                amountSize = 19.sp,
                                symbolSize = 13.sp,
                                suffixSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary.copy(alpha = alpha),
                            )
                        }
                    }
                }
            }
        }
    }
}
