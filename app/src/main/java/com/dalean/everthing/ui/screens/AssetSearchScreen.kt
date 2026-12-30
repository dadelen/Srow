package com.dalean.everthing.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemSortOption
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.ui.MainUiState
import com.dalean.everthing.ui.components.EmptyPlaceholder
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.WrapFlowRow
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun AssetSearchScreen(
    state: MainUiState,
    resolveImage: (String?) -> File?,
    onBack: () -> Unit,
    onItemClick: (ItemWithDetails) -> Unit,
    onQuickCheckIn: (ItemWithDetails) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedSubcategory by remember { mutableStateOf<String?>(null) }
    var selectedSort by remember { mutableStateOf(ItemSortOption.UNIT_COST_DESC) }
    var sortExpanded by remember { mutableStateOf(false) }

    // Wait for page push transition to settle before requesting IME focus
    LaunchedEffect(Unit) {
        delay(320L)
        runCatching { focusRequester.requestFocus() }
    }

    val countByCategory = remember(state.allItems) {
        state.allItems.groupingBy { it.item.categoryId }.eachCount()
    }
    val visibleCategories = remember(state.categories, countByCategory) {
        state.categories.filter { (countByCategory[it.id] ?: 0) > 0 }
    }
    val subCounts = remember(state.allItems, selectedCategoryId) {
        val catId = selectedCategoryId ?: return@remember emptyList()
        state.allItems
            .asSequence()
            .filter { it.item.categoryId == catId }
            .mapNotNull { it.item.subcategory?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }

    val results = remember(
        state.allItems,
        query,
        selectedCategoryId,
        selectedSubcategory,
        selectedSort,
    ) {
        val q = query.trim().lowercase()
        state.allItems
            .filter { detail ->
                val matchesCat = selectedCategoryId == null || detail.item.categoryId == selectedCategoryId
                val matchesSub = selectedSubcategory == null || detail.item.subcategory == selectedSubcategory
                val matchesQuery = q.isEmpty() ||
                    detail.item.name.lowercase().contains(q) ||
                    detail.category.name.lowercase().contains(q) ||
                    (detail.item.subcategory?.lowercase()?.contains(q) == true) ||
                    (detail.item.specTags?.lowercase()?.contains(q) == true) ||
                    (detail.item.note?.lowercase()?.contains(q) == true)
                matchesCat && matchesSub && matchesQuery
            }
            .let { list ->
                when (selectedSort) {
                    ItemSortOption.UNIT_COST_DESC -> CostCalculator.sortItemsByUnitCost(list, descending = true)
                    ItemSortOption.UNIT_COST_ASC -> CostCalculator.sortItemsByUnitCost(list, descending = false)
                    ItemSortOption.PURCHASE_DATE_DESC -> list.sortedByDescending { it.item.purchaseDate }
                    ItemSortOption.MAINTENANCE_DESC -> list.sortedByDescending { it.breakdown.maintenanceTotalCents }
                    ItemSortOption.SERVICE_DAYS_DESC -> list.sortedByDescending { it.breakdown.serviceDays }
                }
            }
    }

    val hasCondition = query.isNotBlank() || selectedCategoryId != null || selectedSubcategory != null
    val hasActiveFilter = selectedCategoryId != null || selectedSubcategory != null || selectedSort != ItemSortOption.UNIT_COST_DESC
    val chipShape = if (palette.isVintage) RoundedCornerShape(8.dp) else CircleShape
    val activeChipBg = if (palette.isVintage) palette.stampAccent else palette.accent
    val activeChipFg = if (palette.isVintage) Color(0xFFFAF6EC) else palette.onAccent
    val gridState = rememberLazyGridState()

    fun dismissIme() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(gridState.isScrollInProgress) {
        if (gridState.isScrollInProgress) {
            dismissIme()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .vintagePaperBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Top search bar with back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EverthingDimens.ScreenHorizontalPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val backShadow = if (palette.isDark || palette.isVintage) {
                Modifier
            } else {
                Modifier.shadow(
                    elevation = 2.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.06f),
                    spotColor = Color.Black.copy(alpha = 0.08f),
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        dismissIme()
                        onBack()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .then(backShadow)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.card)
                        .border(
                            width = if (palette.isVintage) 0.8.dp else 0.5.dp,
                            color = if (palette.isVintage) palette.frameBorderOuter else palette.hairline,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = IosIcons.ChevronLeft,
                        contentDescription = "返回",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            val inputShape = if (palette.isVintage) RoundedCornerShape(10.dp) else RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(inputShape)
                    .background(palette.card)
                    .border(
                        width = if (palette.isVintage) 0.8.dp else 0.8.dp,
                        color = if (palette.isVintage) palette.frameBorderOuter else palette.hairline,
                        shape = inputShape,
                    )
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = IosIcons.Search,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "搜索名称、分类、规格或备注",
                            fontSize = 14.sp,
                            color = palette.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { dismissIme() }),
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 14.sp,
                            color = palette.textPrimary,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { query = "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(palette.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IosIcons.Close,
                                contentDescription = "清除关键词",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }

        // Category chips directly inside the search page
        if (visibleCategories.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = EverthingDimens.ScreenHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "cat_all") {
                    SearchFilterChip(
                        label = "全部 ${state.allItems.size}",
                        selected = selectedCategoryId == null,
                        shape = chipShape,
                        activeBg = activeChipBg,
                        activeFg = activeChipFg,
                        onClick = {
                            dismissIme()
                            selectedCategoryId = null
                            selectedSubcategory = null
                        },
                    )
                }
                items(visibleCategories, key = { it.id }) { cat ->
                    val count = countByCategory[cat.id] ?: 0
                    val selected = selectedCategoryId == cat.id
                    SearchFilterChip(
                        label = "${cat.name} $count",
                        selected = selected,
                        shape = chipShape,
                        activeBg = activeChipBg,
                        activeFg = activeChipFg,
                        onClick = {
                            dismissIme()
                            if (selected) {
                                selectedCategoryId = null
                                selectedSubcategory = null
                            } else {
                                selectedCategoryId = cat.id
                                selectedSubcategory = null
                            }
                        },
                    )
                }
            }
        }

        // Subcategory chips when a category with subcategories is active (lighter secondary style)
        AnimatedVisibility(
            visible = subCounts.isNotEmpty(),
            enter = EverthingMotion.expandVertical(isVintage = palette.isVintage),
            exit = EverthingMotion.shrinkVertical(isVintage = palette.isVintage),
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentPadding = PaddingValues(horizontal = EverthingDimens.ScreenHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item(key = "sub_all") {
                    SearchFilterChip(
                        label = "全部细类",
                        selected = selectedSubcategory == null,
                        shape = chipShape,
                        activeBg = activeChipBg,
                        activeFg = activeChipFg,
                        compact = true,
                        secondary = true,
                        onClick = {
                            dismissIme()
                            selectedSubcategory = null
                        },
                    )
                }
                items(subCounts, key = { it.first }) { (sub, cnt) ->
                    val selected = selectedSubcategory == sub
                    SearchFilterChip(
                        label = "$sub $cnt",
                        selected = selected,
                        shape = chipShape,
                        activeBg = activeChipBg,
                        activeFg = activeChipFg,
                        compact = true,
                        secondary = true,
                        onClick = {
                            dismissIme()
                            selectedSubcategory = if (selected) null else sub
                        },
                    )
                }
            }
        }

        // Result count, clear-filter button & inline sort toggle (no modal dialog -> zero IME conflict)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EverthingDimens.ScreenHorizontalPadding)
                .padding(top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (hasCondition) "找到 ${results.size} 件物品" else "共 ${results.size} 件物品",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                )
                if (hasActiveFilter) {
                    Text(
                        text = "清空筛选",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.signal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                dismissIme()
                                selectedCategoryId = null
                                selectedSubcategory = null
                                selectedSort = ItemSortOption.UNIT_COST_DESC
                                sortExpanded = false
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }
            val isCustomSort = selectedSort != ItemSortOption.UNIT_COST_DESC
            val sortTint = if (sortExpanded || isCustomSort) palette.textPrimary else palette.textSecondary
            Row(
                modifier = Modifier
                    .clip(chipShape)
                    .background(if (sortExpanded || isCustomSort) palette.secondaryContainer else Color.Transparent)
                    .clickable {
                        dismissIme()
                        sortExpanded = !sortExpanded
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = IosIcons.Sort,
                    contentDescription = "排序",
                    tint = sortTint,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = selectedSort.label,
                    fontSize = 12.sp,
                    fontWeight = if (isCustomSort) FontWeight.SemiBold else FontWeight.Medium,
                    color = sortTint,
                )
                Icon(
                    imageVector = IosIcons.ChevronDown,
                    contentDescription = null,
                    tint = sortTint,
                    modifier = Modifier
                        .size(12.dp)
                        .graphicsLayer { rotationZ = if (sortExpanded) 180f else 0f },
                )
            }
        }

        AnimatedVisibility(
            visible = sortExpanded,
            enter = EverthingMotion.expandVertical(isVintage = palette.isVintage),
            exit = EverthingMotion.shrinkVertical(isVintage = palette.isVintage),
        ) {
            WrapFlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = EverthingDimens.ScreenHorizontalPadding)
                    .padding(bottom = 8.dp),
                horizontalSpacing = 6.dp,
                verticalSpacing = 6.dp,
            ) {
                ItemSortOption.entries.forEach { option ->
                    SearchFilterChip(
                        label = option.label,
                        selected = option == selectedSort,
                        shape = chipShape,
                        activeBg = activeChipBg,
                        activeFg = activeChipFg,
                        compact = true,
                        onClick = {
                            selectedSort = option
                            sortExpanded = false
                        },
                    )
                }
            }
        }

        // Results grid
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = EverthingDimens.ScreenHorizontalPadding,
                end = EverthingDimens.ScreenHorizontalPadding,
                top = 6.dp,
                bottom = 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (results.isEmpty()) {
                item(key = "search_empty", span = { GridItemSpan(maxLineSpan) }) {
                    EmptyPlaceholder(
                        title = if (state.allItems.isEmpty()) "尚无物品" else "没有匹配的物品",
                        subtitle = if (hasCondition) "轻点重置筛选" else null,
                        onAction = if (hasCondition) {
                            {
                                query = ""
                                selectedCategoryId = null
                                selectedSubcategory = null
                            }
                        } else {
                            null
                        },
                    )
                }
            } else if (selectedSort == ItemSortOption.UNIT_COST_DESC || selectedSort == ItemSortOption.UNIT_COST_ASC) {
                val byDay = results.filter { it.calcMode == CalcMode.BY_DAY }
                val byCountUsed = results.filter { it.calcMode == CalcMode.BY_COUNT && it.breakdown.unitCostCents != null }
                val byCountUnused = results.filter { it.calcMode == CalcMode.BY_COUNT && it.breakdown.unitCostCents == null }
                val buckets = buildList {
                    if (byDay.isNotEmpty()) add(Triple("search_day", "按天计费", byDay))
                    if (byCountUsed.isNotEmpty()) add(Triple("search_count", "按次计费", byCountUsed))
                    if (byCountUnused.isNotEmpty()) add(Triple("search_unused", "尚未使用", byCountUnused))
                }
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
                            onClick = {
                                dismissIme()
                                onItemClick(detail)
                            },
                            onQuickCheckIn = { onQuickCheckIn(detail) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = EverthingMotion.gridFadeInTween(isVintage = palette.isVintage),
                                fadeOutSpec = EverthingMotion.gridFadeOutTween(isVintage = palette.isVintage),
                                placementSpec = EverthingMotion.gridPlacementSpring(isVintage = palette.isVintage),
                            ),
                        )
                    }
                }
            } else {
                items(results, key = { it.item.id }) { detail ->
                    AssetSquareCard(
                        detail = detail,
                        imageFile = resolveImage(detail.item.imagePath),
                        hasAttentionAlert = detail.item.id in state.attentionItemIds,
                        onClick = {
                            dismissIme()
                            onItemClick(detail)
                        },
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

@Composable
internal fun SearchFilterChip(
    label: String,
    selected: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    activeBg: Color,
    activeFg: Color,
    compact: Boolean = false,
    secondary: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val bgColor = when {
        selected && secondary -> palette.secondaryContainer
        selected -> activeBg
        secondary -> Color.Transparent
        else -> palette.card
    }
    val fgColor = when {
        selected && secondary -> palette.textPrimary
        selected -> activeFg
        else -> palette.textSecondary
    }
    val borderMod = when {
        selected && secondary -> Modifier.border(0.8.dp, palette.textSecondary.copy(alpha = 0.45f), shape)
        !selected && secondary -> Modifier.border(0.6.dp, palette.hairline, shape)
        !selected && palette.isVintage -> Modifier.border(0.8.dp, palette.frameBorderOuter, shape)
        !selected -> Modifier.border(0.5.dp, palette.hairline, shape)
        else -> Modifier
    }
    Box(
        modifier = Modifier
            .clip(shape)
            .background(bgColor)
            .then(borderMod)
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 5.dp else 7.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = if (compact) 12.sp else 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fgColor,
            maxLines = 1,
        )
    }
}
