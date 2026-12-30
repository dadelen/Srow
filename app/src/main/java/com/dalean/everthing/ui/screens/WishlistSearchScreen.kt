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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.WishlistSortOption
import com.dalean.everthing.data.model.WishlistWithCategory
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
fun WishlistSearchScreen(
    state: MainUiState,
    resolveImage: (String?) -> File?,
    onBack: () -> Unit,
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
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedSubcategory by remember { mutableStateOf<String?>(null) }
    var selectedSort by remember { mutableStateOf(WishlistSortOption.CREATED_DATE_DESC) }
    var sortExpanded by remember { mutableStateOf(false) }
    var activeItem by remember { mutableStateOf<WishlistWithCategory?>(null) }
    var pendingDeleteWishlist by remember { mutableStateOf<WishlistWithCategory?>(null) }

    LaunchedEffect(Unit) {
        delay(320L)
        runCatching { focusRequester.requestFocus() }
    }

    val countByCategory = remember(state.allWishlists) {
        state.allWishlists.groupingBy { it.wishlist.categoryId }.eachCount()
    }
    val visibleCategories = remember(state.categories, countByCategory) {
        state.categories.filter { (countByCategory[it.id] ?: 0) > 0 }
    }
    val subCounts = remember(state.allWishlists, selectedCategoryId) {
        val catId = selectedCategoryId ?: return@remember emptyList()
        state.allWishlists
            .asSequence()
            .filter { it.wishlist.categoryId == catId }
            .mapNotNull { it.wishlist.subcategory?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }

    val results = remember(
        state.allWishlists,
        query,
        selectedCategoryId,
        selectedSubcategory,
        selectedSort,
    ) {
        val q = query.trim().lowercase()
        state.allWishlists
            .filter { entry ->
                val matchesCat = selectedCategoryId == null || entry.wishlist.categoryId == selectedCategoryId
                val matchesSub = selectedSubcategory == null || entry.wishlist.subcategory == selectedSubcategory
                val matchesQuery = q.isEmpty() ||
                    entry.wishlist.name.lowercase().contains(q) ||
                    entry.category.name.lowercase().contains(q) ||
                    (entry.wishlist.subcategory?.lowercase()?.contains(q) == true) ||
                    (entry.wishlist.specTags?.lowercase()?.contains(q) == true) ||
                    (entry.wishlist.note?.lowercase()?.contains(q) == true)
                matchesCat && matchesSub && matchesQuery
            }
            .let { list ->
                when (selectedSort) {
                    WishlistSortOption.CREATED_DATE_DESC -> list.sortedWith(
                        compareByDescending<WishlistWithCategory> { it.wishlist.createdDate }
                            .thenByDescending { it.wishlist.id }
                    )
                    WishlistSortOption.PRICE_DESC -> list.sortedByDescending { it.wishlist.estimatedPrice }
                    WishlistSortOption.PRICE_ASC -> list.sortedBy { it.wishlist.estimatedPrice }
                    WishlistSortOption.COOLDOWN_READY_FIRST -> list.sortedWith(
                        compareByDescending<WishlistWithCategory> { it.isReadyToBuy }
                            .thenBy { it.remainingDays }
                            .thenByDescending { it.addedDays }
                    )
                }
            }
    }

    val hasCondition = query.isNotBlank() || selectedCategoryId != null || selectedSubcategory != null
    val chipShape = if (palette.isVintage) RoundedCornerShape(8.dp) else CircleShape
    val activeChipBg = if (palette.isVintage) palette.stampAccent else palette.accent
    val activeChipFg = if (palette.isVintage) Color(0xFFFAF6EC) else palette.onAccent

    val hasActiveFilter = selectedCategoryId != null || selectedSubcategory != null || selectedSort != WishlistSortOption.CREATED_DATE_DESC
    val listState = rememberLazyListState()

    fun dismissIme() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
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
                        width = 0.8.dp,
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
                item(key = "wish_cat_all") {
                    SearchFilterChip(
                        label = "全部 ${state.allWishlists.size}",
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

        // Subcategory chips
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
                item(key = "wish_sub_all") {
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

        // Result count, clear-filter button & inline sort toggle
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
                    text = if (hasCondition) "找到 ${results.size} 条心愿" else "共 ${results.size} 条心愿",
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
                                selectedSort = WishlistSortOption.CREATED_DATE_DESC
                                sortExpanded = false
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }
            val isCustomSort = selectedSort != WishlistSortOption.CREATED_DATE_DESC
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
                WishlistSortOption.entries.forEach { option ->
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

        // Results list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = EverthingDimens.ScreenHorizontalPadding,
                end = EverthingDimens.ScreenHorizontalPadding,
                top = 6.dp,
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(EverthingDimens.CardSpacing),
        ) {
            if (results.isEmpty()) {
                item(key = "wish_search_empty") {
                    EmptyPlaceholder(
                        title = if (state.allWishlists.isEmpty()) "此刻无所求" else "没有匹配的心愿",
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
            } else {
                items(results, key = { it.wishlist.id }) { entry ->
                    WishlistCard(
                        entry = entry,
                        imageFile = resolveImage(entry.wishlist.imagePath),
                        onClick = {
                            dismissIme()
                            activeItem = entry
                        },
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
