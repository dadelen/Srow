package com.dalean.everthing.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import com.dalean.everthing.ui.components.ScrollLinkedHeroLayout
import com.dalean.everthing.ui.components.SegmentedItem
import com.dalean.everthing.ui.components.StatusPillBadge
import com.dalean.everthing.ui.components.VintagePostmarkWatermark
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

    val statuses: List<ItemStatus?> = remember {
        listOf(null, ItemStatus.ACTIVE, ItemStatus.SOLD, ItemStatus.RETIRED)
    }
    val statusItems = listOf(
        SegmentedItem(label = "全部", badge = "${state.allItems.size}"),
        SegmentedItem(label = "在役", badge = "${state.assetSummary.activeCount}"),
        SegmentedItem(label = "售出", badge = "${state.assetSummary.soldCount}"),
        SegmentedItem(label = "退役", badge = "${state.assetSummary.retiredCount}"),
    )
    val selectedIdx = statuses.indexOf(state.selectedStatusFilter).coerceAtLeast(0)

    // Keep an independent LazyGridState per filter so outgoing grids never jump during exit
    val filterGridStates = remember(gridState) { mutableMapOf<ItemStatus?, LazyGridState>(null to gridState) }
    fun gridStateFor(filter: ItemStatus?): LazyGridState =
        filterGridStates.getOrPut(filter) { LazyGridState() }

    val activeGridState = gridStateFor(state.selectedStatusFilter)
    val heroSwitchOffset = remember { Animatable(0f) }
    var lastRenderedHeroOffset by remember { mutableFloatStateOf(0f) }
    var currentHeroHeightPx by remember { mutableFloatStateOf(0f) }

    fun computeRawHeroOffset(grid: LazyGridState): Float =
        if (grid.firstVisibleItemIndex == 0) {
            -grid.firstVisibleItemScrollOffset.toFloat()
        } else {
            -(currentHeroHeightPx.coerceAtLeast(1f) + 64f)
        }

    LaunchedEffect(state.selectedStatusFilter) {
        val targetRaw = computeRawHeroOffset(activeGridState)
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
            val raw = computeRawHeroOffset(activeGridState)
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
                            text = "日均成本",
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
                    Spacer(Modifier.size(6.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AnimatedContent(
                            targetState = state.assetSummary.activeDailyCostCents,
                            transitionSpec = {
                                fadeIn(EverthingMotion.effectsTween(220)) togetherWith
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
                        if (palette.isVintage) {
                            VintagePostmarkWatermark(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(width = 112.dp, height = 56.dp),
                                waveOnLeft = true,
                                rotationDegrees = -4f,
                            )
                        }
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
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { heroHeight ->
        AnimatedContent(
            targetState = state.selectedStatusFilter,
            transitionSpec = {
                val fromIdx = statuses.indexOf(initialState).coerceAtLeast(0)
                val toIdx = statuses.indexOf(targetState).coerceAtLeast(0)
                EverthingMotion.filterContentTransition(
                    forward = toIdx >= fromIdx,
                    isVintage = palette.isVintage,
                )
            },
            modifier = Modifier.fillMaxSize(),
            label = "assetsFilterTransition",
        ) { targetFilter ->
            // Compute list per targetFilter so outgoing page keeps its own items during exit
            val itemsForFilter = remember(targetFilter, state.allItems) {
                state.allItems
                    .filter { detail -> targetFilter == null || detail.status == targetFilter }
                    .sortedByDescending {
                        it.breakdown.unitCostCents ?: it.breakdown.netCostCents.toDouble()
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

                if (itemsForFilter.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        val isCompletelyEmpty = state.allItems.isEmpty()
                        EmptyPlaceholder(
                            icon = IosIcons.TabAssets,
                            title = if (isCompletelyEmpty) "暂无物品" else "当前状态下暂无物品",
                            subtitle = if (isCompletelyEmpty) "点击右下角 + 或分享订单截图快速录入" else null,
                            actionLabel = if (isCompletelyEmpty) "添加第一件物品" else null,
                            onAction = if (isCompletelyEmpty) onAddClick else null,
                        )
                    }
                } else {
                    items(itemsForFilter, key = { it.item.id }) { detail ->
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
    val model: Any = if (imageFile != null) {
        imageFile
    } else {
        ItemIconCatalog.assetUriFor(detail.item.iconKey)
    }
    val bands = palette.stampBandColors
    val bandColor = bands[((detail.item.id.toInt() and 0x7FFFFFFF) % bands.size)].copy(
        alpha = if (isArchived) 0.88f else 1f,
    )
    val bandTextColor = Color(0xFFFAF6EC).copy(alpha = if (isArchived) 0.90f else 1f)
    val interactionSource = remember { MutableInteractionSource() }
    val progressText = if (detail.calcMode == CalcMode.BY_COUNT) {
        "${detail.breakdown.useCount}次"
    } else {
        "${detail.breakdown.serviceDays}天"
    }

    Box(
        modifier = modifier
            .aspectRatio(0.86f)
            .iosPressScale(interactionSource, pressedScale = 0.975f)
            .vintageStampPaperSurface(
                paperColor = palette.card,
                edgeColor = palette.frameBorderInner,
                isDark = palette.isDark,
                toothRadius = 3.2.dp,
                toothPitch = 10.5.dp,
            )
            .vintageStampInnerFrame(
                bandColor = bandColor,
                progressTextLength = progressText.length,
                hasAttentionAlert = hasAttentionAlert,
                inset = 11.dp,
                notch = 6.dp,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        // Top-left days/count label nestled in the frame break
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 13.dp, top = 7.dp, end = 42.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                        label = "stampUseCountTick",
                    ) { count ->
                        Text(
                            text = "${count}次",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                }
                else -> {
                    Text(
                        text = progressText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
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

        // Top-right +1 quick check-in button for active BY_COUNT items
        if (detail.calcMode == CalcMode.BY_COUNT && detail.status == ItemStatus.ACTIVE) {
            val plusInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(36.dp)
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
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(palette.card)
                        .border(0.9.dp, bandColor.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = IosIcons.Add,
                        contentDescription = "使用+1",
                        tint = bandColor,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 15.dp, end = 15.dp, top = 26.dp, bottom = 15.dp)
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
                            .size(68.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.secondaryContainer.copy(alpha = 0.4f))
                            .border(0.6.dp, palette.hairline, RoundedCornerShape(10.dp)),
                    ) {
                        AsyncImage(
                            model = model,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            colorFilter = vintageFilter,
                        )
                    }
                } else {
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        modifier = Modifier
                            .sizeIn(maxWidth = 70.dp, maxHeight = 70.dp)
                            .fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        colorFilter = vintageFilter,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = detail.item.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary.copy(alpha = contentAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(6.dp))

            // Vintage colored bottom price ribbon inside the stamp inner frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(27.dp)
                    .background(bandColor),
                contentAlignment = Alignment.Center,
            ) {
                when (detail.calcMode) {
                    CalcMode.BY_DAY -> {
                        MoneyText(
                            amount = CostCalculator.formatYuanDoubleCompact(detail.breakdown.dailyCostCents),
                            suffix = "/天",
                            amountSize = 15.5.sp,
                            symbolSize = 11.5.sp,
                            suffixSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = bandTextColor,
                            suffixColor = bandTextColor.copy(alpha = 0.88f),
                        )
                    }
                    CalcMode.BY_COUNT -> {
                        val unit = detail.breakdown.unitCostCents
                        if (unit == null) {
                            Text(
                                text = "尚未使用",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = bandTextColor,
                            )
                        } else {
                            MoneyText(
                                amount = CostCalculator.formatYuanDoubleCompact(unit),
                                suffix = "/次",
                                amountSize = 15.5.sp,
                                symbolSize = 11.5.sp,
                                suffixSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = bandTextColor,
                                suffixColor = bandTextColor.copy(alpha = 0.88f),
                            )
                        }
                    }
                }
            }
        }
    }
}
