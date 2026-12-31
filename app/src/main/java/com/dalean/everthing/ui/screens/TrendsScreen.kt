package com.dalean.everthing.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.CategorySpend
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.LineageChain
import com.dalean.everthing.data.model.LineageSuggestion
import com.dalean.everthing.data.model.MonthlySpend
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.ui.MainUiState
import com.dalean.everthing.ui.components.IosCard
import com.dalean.everthing.ui.components.IosCardRole
import com.dalean.everthing.ui.components.IosGroupedDivider
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.IosModalSheet
import com.dalean.everthing.ui.components.IosSectionHeader
import com.dalean.everthing.ui.components.IosSlidingSegmentedControl
import com.dalean.everthing.ui.components.IosSwitch
import com.dalean.everthing.ui.components.LineageChainDetailSheet
import com.dalean.everthing.ui.components.LineageLedgerIndexRow
import com.dalean.everthing.ui.components.LocalIosSheetDismiss
import com.dalean.everthing.ui.components.AnimatedMoneyText
import com.dalean.everthing.ui.components.MoneyText
import com.dalean.everthing.ui.components.RollingNumberText
import com.dalean.everthing.ui.components.StatusBarFadeOverlay
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import java.util.Locale

@Composable
fun TrendsScreen(
    state: MainUiState,
    bottomPadding: Dp,
    onItemClick: (ItemWithDetails) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    expandedChainRoots: Set<Long> = emptySet(),
    onToggleChainRoot: ((Long) -> Unit)? = null,
    hasPlayedChartEntry: Boolean = false,
    onChartEntryPlayed: () -> Unit = {},
    onLinkLineageSuggestion: (LineageSuggestion, List<Long>) -> Unit = { _, _ -> },
    onDismissLineageSuggestion: (LineageSuggestion) -> Unit = {},
    onUnlinkItemFromLineage: (ItemWithDetails) -> Unit = {},
    onDissolveLineageChain: (LineageChain, Boolean) -> Unit = { _, _ -> },
) {
    val palette = LocalEverthingPalette.current
    var chartTab by remember { mutableIntStateOf(0) } // 0 = 月度, 1 = 分类
    var rankingTab by remember { mutableIntStateOf(0) } // 0 = 最值好物, 1 = 后续支出榜
    var showBestValueRuleSheet by remember { mutableStateOf(false) }
    var inspectingChain by remember { mutableStateOf<LineageChain?>(null) }
    var confirmingSuggestion by remember { mutableStateOf<LineageSuggestion?>(null) }

    val bestValueItems = remember(state.allItems) {
        CostCalculator.rankBestValueItems(state.allItems, limit = 5)
    }
    val maintenanceHeavyItems = remember(state.allItems) {
        state.allItems
            .filter { it.breakdown.maintenanceTotalCents > 0L }
            .sortedByDescending { it.breakdown.maintenanceTotalCents }
            .take(5)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .vintagePaperBackground(),
            contentPadding = PaddingValues(
                start = EverthingDimens.ScreenHorizontalPadding,
                end = EverthingDimens.ScreenHorizontalPadding,
                bottom = bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(EverthingDimens.SectionSpacing),
        ) {
        // Unified top summary card (actual expenditure & recovery only)
        item(key = "macro") {
            IosCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 12.dp),
                cornerRadius = EverthingDimens.HeroCardRadius,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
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
                        text = "累计投入",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                    Text(
                        text = "共 ${state.allItems.size} 件",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                AnimatedMoneyText(
                    amount = CostCalculator.formatYuanCompact(state.assetSummary.totalSpentCents),
                    numericValue = state.assetSummary.totalSpentCents.toDouble(),
                    amountSize = 36.sp,
                    symbolSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "购入支出",
                            fontSize = 12.sp,
                            color = palette.textTertiary,
                        )
                        Text(
                            text = "¥${CostCalculator.formatYuanCompact(state.assetSummary.totalPurchaseCents)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "后续支出",
                            fontSize = 12.sp,
                            color = palette.textTertiary,
                        )
                        Text(
                            text = "¥${CostCalculator.formatYuanCompact(state.assetSummary.totalMaintenanceCents)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "二手回血",
                        fontSize = 13.sp,
                        color = palette.textSecondary,
                    )
                    Text(
                        text = "¥${CostCalculator.formatYuanCompact(state.assetSummary.totalResaleCents)}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.assetSummary.totalResaleCents > 0L) palette.green else palette.textPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }

        // Separate rational-consumption review card (keeps estimated detox savings distinct from actual spend)
        if (state.wishlistSummary.droppedCount > 0 || state.wishlistSummary.droppedSavedCents > 0L) {
            item(key = "rational_review") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosSectionHeader(
                        title = "理性消费复盘",
                        subtitle = "已解毒 ${state.wishlistSummary.droppedCount} 项",
                    )
                    IosCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = EverthingDimens.ItemCardRadius,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        role = IosCardRole.GROUPED,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = "解毒估算省下",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "按心愿预估价估算，不计入实际支出",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            AnimatedMoneyText(
                                amount = CostCalculator.formatYuanCompact(state.wishlistSummary.droppedSavedCents),
                                numericValue = state.wishlistSummary.droppedSavedCents.toDouble(),
                                amountSize = 22.sp,
                                symbolSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.green,
                            )
                        }
                    }
                }
            }
        }

        // Unified Chart Card: 支出趋势 (月度 | 分类)
        item(key = "chart_card") {
            val purchaseBarColor = if (palette.isVintage) palette.stampBandColors.first() else palette.accent
            val maintBarColor = palette.amber
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosSectionHeader(title = "支出趋势")
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = EverthingDimens.ItemCardRadius,
                    contentPadding = PaddingValues(16.dp),
                    role = IosCardRole.GROUPED,
                ) {
                    IosSlidingSegmentedControl(
                        items = listOf("月度", "分类"),
                        selectedIndex = chartTab,
                        onSelect = { chartTab = it },
                        height = 38.dp,
                    )

                    Spacer(Modifier.height(16.dp))

                    AnimatedContent(
                        targetState = chartTab,
                        transitionSpec = {
                            EverthingMotion.sheetStepTransition(
                                forward = targetState > initialState,
                                isVintage = palette.isVintage,
                            )
                        },
                        label = "chartContent",
                    ) { tab ->
                        if (tab == 0) {
                            InteractiveMonthlyChart(
                                data = state.monthlySpends,
                                hasPlayedEntry = hasPlayedChartEntry,
                                onEntryPlayed = onChartEntryPlayed,
                            )
                        } else {
                            if (state.categorySpends.isEmpty()) {
                                Text(
                                    text = "还没有分类开销，录入物品后将在此按分类统计",
                                    fontSize = 13.sp,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(vertical = 20.dp),
                                )
                            } else {
                                val maxTotal = state.categorySpends.maxOf { it.totalCents }.coerceAtLeast(1L)
                                val totalAllCategories = remember(state.categorySpends) {
                                    state.categorySpends.sumOf { it.totalCents }.coerceAtLeast(1L)
                                }
                                val hasAnyMaintenance = remember(state.categorySpends) {
                                    state.categorySpends.any { it.maintenanceCents > 0L }
                                }
                                var expandedCategoryId by remember { mutableStateOf<Long?>(null) }
                                val categoryProgress = remember(state.categorySpends) { Animatable(0f) }
                                LaunchedEffect(state.categorySpends) {
                                    categoryProgress.snapTo(0f)
                                    categoryProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = EverthingMotion.chartGrowthTween(isVintage = palette.isVintage),
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    if (hasAnyMaintenance) {
                                        ChartLegendRow(
                                            purchaseColor = purchaseBarColor,
                                            maintenanceColor = maintBarColor,
                                        )
                                    }
                                    state.categorySpends.forEach { cs ->
                                        val catItems = remember(state.allItems, cs.category.id) {
                                            state.allItems
                                                .filter { it.item.categoryId == cs.category.id }
                                                .sortedByDescending { it.item.purchasePrice + it.breakdown.maintenanceTotalCents }
                                        }
                                        CategorySpendRow(
                                            spend = cs,
                                            categoryItems = catItems,
                                            maxTotalCents = maxTotal,
                                            totalAllCents = totalAllCategories,
                                            progressProvider = { categoryProgress.value },
                                            purchaseColor = purchaseBarColor,
                                            maintenanceColor = maintBarColor,
                                            trackColor = palette.secondaryContainer,
                                            expanded = expandedCategoryId == cs.category.id,
                                            onToggleExpand = {
                                                expandedCategoryId = if (expandedCategoryId == cs.category.id) null else cs.category.id
                                            },
                                            onItemClick = onItemClick,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Lineage Ledger Card (shown when >= 2 gen chains or auto-detected suggestions exist)
        if (state.lineageChains.isNotEmpty() || state.lineageSuggestions.isNotEmpty()) {
            item(key = "lineage_ledger") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosSectionHeader(
                        title = "换代账本",
                        trailing = {
                            if (state.lineageSuggestions.isNotEmpty()) {
                                Text(
                                    text = "${state.lineageSuggestions.size} 组可串联",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.signal,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        },
                    )
                    if (state.lineageChains.isNotEmpty()) {
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = EverthingDimens.ItemCardRadius,
                            contentPadding = PaddingValues(0.dp),
                            role = IosCardRole.GROUPED,
                        ) {
                            state.lineageChains.forEachIndexed { idx, chain ->
                                if (idx > 0) IosGroupedDivider()
                                LineageLedgerIndexRow(
                                    chain = chain,
                                    onClick = { inspectingChain = chain },
                                )
                            }
                        }
                    }
                    if (state.lineageSuggestions.isNotEmpty()) {
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = EverthingDimens.ItemCardRadius,
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "疑似同品类换代",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textSecondary,
                                )
                                state.lineageSuggestions.forEachIndexed { idx, suggestion ->
                                    if (idx > 0) {
                                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = "${suggestion.displayTitle} · ${suggestion.items.size} 代",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (suggestion.reason.isNotBlank()) {
                                                    Text(
                                                        text = suggestion.reason,
                                                        fontSize = 11.sp,
                                                        color = palette.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(palette.secondaryContainer.copy(alpha = 0.72f))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = suggestion.items.joinToString(" → ") { it.item.name },
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp,
                                            color = palette.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val btnShape = RoundedCornerShape(if (palette.isVintage) 8.dp else 10.dp)
                                            Box(
                                                modifier = Modifier
                                                    .clip(btnShape)
                                                    .background(palette.secondaryContainer.copy(alpha = 0.65f))
                                                    .clickable { onDismissLineageSuggestion(suggestion) }
                                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                            ) {
                                                Text(
                                                    text = "不是换代",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.textSecondary,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(btnShape)
                                                    .background(if (palette.isVintage) palette.stampAccent else palette.accent)
                                                    .clickable {
                                                        if (suggestion.items.size > 2) {
                                                            confirmingSuggestion = suggestion
                                                        } else {
                                                            onLinkLineageSuggestion(
                                                                suggestion,
                                                                suggestion.items.map { it.item.id },
                                                            )
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                            ) {
                                                Text(
                                                    text = if (suggestion.items.size > 2) "选择并串联" else "串联",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (palette.isVintage) Color(0xFFFAF6EC) else palette.onAccent,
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

        // Rankings Card: 最值好物 | 后续支出榜
        item(key = "rankings") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosSectionHeader(
                    title = "资产榜单",
                    trailing = if (rankingTab == 0) {
                        {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showBestValueRuleSheet = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = IosIcons.Info,
                                    contentDescription = "评分说明",
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "评分说明",
                                    fontSize = 11.5.sp,
                                    color = palette.textTertiary,
                                )
                            }
                        }
                    } else null,
                )
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = EverthingDimens.ItemCardRadius,
                    contentPadding = PaddingValues(16.dp),
                    role = IosCardRole.GROUPED,
                ) {
                IosSlidingSegmentedControl(
                    items = listOf("最值好物", "后续支出榜"),
                    selectedIndex = rankingTab,
                    onSelect = { rankingTab = it },
                    height = 38.dp,
                )

                Spacer(Modifier.height(12.dp))
                AnimatedContent(
                    targetState = rankingTab,
                    transitionSpec = {
                        EverthingMotion.sheetStepTransition(
                            forward = targetState > initialState,
                            isVintage = palette.isVintage,
                        )
                    },
                    label = "rankingContent",
                ) { tab ->
                    val list = if (tab == 0) bestValueItems else maintenanceHeavyItems
                    Column {
                        if (list.isEmpty()) {
                            Text(
                                text = if (tab == 0) "还没有上榜物品" else "还没有后续支出",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        } else {
                            list.forEachIndexed { idx, detail ->
                                if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onItemClick(detail) }
                                        .padding(vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textSecondary,
                                            modifier = Modifier.width(16.dp),
                                        )
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = detail.item.name,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (tab == 0) {
                                                val usageText = if (detail.calcMode == CalcMode.BY_DAY) {
                                                    "服役 ${detail.breakdown.serviceDays} 天"
                                                } else {
                                                    "已用 ${detail.breakdown.useCount} 次"
                                                }
                                                Text(
                                                    text = usageText,
                                                    fontSize = 11.sp,
                                                    color = palette.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    if (tab == 0) {
                                        val unit = detail.breakdown.unitCostCents ?: 0.0
                                        val suffix = if (detail.calcMode == CalcMode.BY_DAY) "/天" else "/次"
                                        Text(
                                            text = "¥${CostCalculator.formatYuanDoubleCompact(unit)}$suffix",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                        )
                                    } else {
                                        Text(
                                            text = "¥${CostCalculator.formatYuanCompact(detail.breakdown.maintenanceTotalCents)}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.amber,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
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

        StatusBarFadeOverlay(modifier = Modifier.align(Alignment.TopCenter))
    }

    inspectingChain?.let { chain ->
        val chainMemberIds = remember(chain) { chain.items.map { it.item.id }.toSet() }
        val freshChain = state.lineageChains.firstOrNull { it.rootId == chain.rootId }
            ?: state.lineageChains.firstOrNull { c -> c.items.any { it.item.id in chainMemberIds } }
        if (freshChain == null) {
            inspectingChain = null
        } else {
            if (freshChain.rootId != chain.rootId) {
                LaunchedEffect(freshChain.rootId) { inspectingChain = freshChain }
            }
            LineageChainDetailSheet(
                chain = freshChain,
                onItemClick = onItemClick,
                onUnlinkNode = { node -> onUnlinkItemFromLineage(node) },
                onDissolveChain = { restoreRetired ->
                    onDissolveLineageChain(freshChain, restoreRetired)
                    inspectingChain = null
                },
                onDismiss = { inspectingChain = null },
            )
        }
    }

    confirmingSuggestion?.let { suggestion ->
        ConfirmLineageSuggestionSheet(
            suggestion = suggestion,
            onConfirm = { orderedIds ->
                onLinkLineageSuggestion(suggestion, orderedIds)
                confirmingSuggestion = null
            },
            onDismiss = { confirmingSuggestion = null },
        )
    }

    if (showBestValueRuleSheet) {
        IosModalSheet(
            onDismissRequest = { showBestValueRuleSheet = false },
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
                    text = "最值好物评分说明",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                Text(
                    text = "并非单纯按日成本高低排序，而是综合考虑服役时长与实际净投入：服役越久、单日净成本越低、保值率越高的物品排名越靠前。",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = palette.textSecondary,
                )
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("· 服役时间：长期稳定使用的物品权重更高", fontSize = 13.sp, color = palette.textPrimary)
                        Text("· 购入与维护：总投入越低、摊薄越充分越占优", fontSize = 13.sp, color = palette.textPrimary)
                        Text("· 二手回收：售出回血会冲抵净成本，提升表现", fontSize = 13.sp, color = palette.textPrimary)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accent)
                        .clickable { dismissAnd { showBestValueRuleSheet = false } },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "知道了",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricCell(
    label: String,
    value: String,
    numericValue: Double? = null,
    valueColor: Color = LocalEverthingPalette.current.textPrimary,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = palette.textSecondary,
            maxLines = 1,
        )
        RollingNumberText(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            numericValue = numericValue,
            autoFit = true,
            minScale = 0.72f,
        )
    }
}

@Composable
private fun InteractiveMonthlyChart(
    data: List<MonthlySpend>,
    hasPlayedEntry: Boolean = false,
    onEntryPlayed: () -> Unit = {},
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    var rangeMonths by remember { mutableIntStateOf(12) }
    var showMonthList by remember { mutableStateOf(false) }
    val visibleData = remember(data, rangeMonths) {
        if (data.size <= rangeMonths) data else data.takeLast(rangeMonths)
    }

    val defaultIdx = remember(visibleData) {
        visibleData.indexOfLast { it.totalCents > 0L }.takeIf { it >= 0 } ?: (visibleData.lastIndex.coerceAtLeast(0))
    }
    var selectedIdx by remember(visibleData) { mutableIntStateOf(defaultIdx) }
    var prevSelectedIdx by remember(visibleData) { mutableIntStateOf(defaultIdx) }

    // Smooth entry growth animation (only on first load or when data changes)
    val growth = remember(visibleData) { Animatable(if (hasPlayedEntry) 1f else 0f) }
    LaunchedEffect(visibleData) {
        if (!hasPlayedEntry) {
            growth.snapTo(0f)
            growth.animateTo(1f, animationSpec = EverthingMotion.chartGrowthTween(isVintage = palette.isVintage))
            onEntryPlayed()
        } else {
            growth.snapTo(1f)
        }
    }

    // Smooth bar selection crossfade strictly inside Canvas draw phase
    val selectionAnim = remember { Animatable(1f) }
    LaunchedEffect(selectedIdx) {
        if (selectedIdx != prevSelectedIdx) {
            selectionAnim.snapTo(0f)
            selectionAnim.animateTo(1f, animationSpec = EverthingMotion.effectsTween(160))
            prevSelectedIdx = selectedIdx
        }
    }

    val maxVal = (visibleData.maxOfOrNull { it.totalCents } ?: 0L).coerceAtLeast(1L)
    val selectedMonth = visibleData.getOrNull(selectedIdx)
    val hasPositiveData = remember(visibleData) { visibleData.any { it.totalCents > 0L } }
    fun formatAxisAmount(cents: Long): String {
        val yuan = cents / 100.0
        return when {
            yuan >= 10_000.0 -> "¥${String.format(Locale.US, "%.1f", yuan / 10_000.0).removeSuffix(".0")}万"
            yuan >= 1_000.0 -> "¥${String.format(Locale.US, "%.1f", yuan / 1_000.0).removeSuffix(".0")}k"
            else -> "¥${kotlin.math.round(yuan).toLong()}"
        }
    }
    val peakLabel = if (hasPositiveData) formatAxisAmount(maxVal) else ""
    val midLabel = if (hasPositiveData && maxVal >= 200L) formatAxisAmount(maxVal / 2L) else ""
    val barClipPath = remember { Path() }

    val hasAnyMaintenance = remember(visibleData) { visibleData.any { it.maintenanceCents > 0L } }

    Column {
        // Range selector: 3 / 6 / 12 个月
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(3, 6, 12).forEach { m ->
                    val active = rangeMonths == m
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) palette.accent else palette.secondaryContainer.copy(alpha = 0.72f))
                            .clickable { rangeMonths = m }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "近${m}月",
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) palette.onAccent else palette.textSecondary,
                        )
                    }
                }
            }
            Text(
                text = if (showMonthList) "收起明细" else "月度明细",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.signal,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showMonthList = !showMonthList }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(10.dp))

        // Selected month detail readout (Apple Health style)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            AnimatedContent(
                targetState = selectedMonth,
                transitionSpec = {
                    fadeIn(EverthingMotion.effectsTween(150)) togetherWith
                        fadeOut(EverthingMotion.microTween())
                },
                label = "selectedMonthReadout",
            ) { month ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = month?.yearMonthLabel ?: "",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                    )
                    MoneyText(
                        amount = CostCalculator.formatYuanCompact(month?.totalCents ?: 0L),
                        amountSize = 22.sp,
                        symbolSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (selectedMonth != null && selectedMonth.maintenanceCents > 0L) {
                Text(
                    text = "购入 ¥${CostCalculator.formatYuanCompact(selectedMonth.purchaseCents)} · 后续 ¥${CostCalculator.formatYuanCompact(selectedMonth.maintenanceCents)}",
                    fontSize = 11.sp,
                    color = palette.textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }

        val hasAnySpend = remember(visibleData) { visibleData.any { it.totalCents > 0L } }
        val purchaseBarColor = if (palette.isVintage) palette.stampBandColors.first() else palette.accent
        if (!hasAnySpend) {
            Text(
                text = "当前范围暂无月度支出记录",
                fontSize = 13.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(vertical = 20.dp),
            )
            return
        }

        if (hasAnyMaintenance) {
            Spacer(Modifier.height(10.dp))
            ChartLegendRow(
                purchaseColor = purchaseBarColor,
                maintenanceColor = palette.amber,
            )
        }

        Spacer(Modifier.height(16.dp))

        // Interactive Canvas Bar Chart: tap OR horizontal scrub across bars (with persistent peak guide label)
        val chartSummaryDescription = selectedMonth?.let {
            "月度支出趋势图，当前选中 ${it.yearMonthLabel}，支出 ¥${CostCalculator.formatYuanCompact(it.totalCents)}"
        } ?: "月度支出趋势图"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .systemGestureExclusion()
                .semantics { contentDescription = chartSummaryDescription },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .pointerInput(visibleData) {
                        detectTapGestures { offset ->
                            if (visibleData.isEmpty()) return@detectTapGestures
                            val slotW = size.width.toFloat() / visibleData.size
                            val idx = (offset.x / slotW).toInt().coerceIn(0, visibleData.lastIndex)
                            if (idx != selectedIdx) {
                                prevSelectedIdx = selectedIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIdx = idx
                            }
                        }
                    }
                    .pointerInput(visibleData) {
                        detectHorizontalDragGestures { change, _ ->
                            if (visibleData.isEmpty()) return@detectHorizontalDragGestures
                            val slotW = size.width.toFloat() / visibleData.size
                            val idx = (change.position.x / slotW).toInt().coerceIn(0, visibleData.lastIndex)
                            if (idx != selectedIdx) {
                                prevSelectedIdx = selectedIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIdx = idx
                            }
                        }
                    }
            ) {
                val h = size.height
                val w = size.width
                val progress = growth.value
                val selT = selectionAnim.value

                for (i in 0..2) {
                    val y = h * (i / 2f)
                    drawLine(
                        color = palette.hairline,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f,
                    )
                }
                if (visibleData.isEmpty()) return@Canvas

                val slotW = w / visibleData.size
                val barW = (slotW * 0.52f).coerceAtMost(22.dp.toPx())
                val cornerR = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                visibleData.forEachIndexed { idx, item ->
                    val cx = slotW * idx + (slotW - barW) / 2f
                    val unselectedAlpha = 0.42f
                    val barAlpha = when {
                        idx == selectedIdx -> unselectedAlpha + (1f - unselectedAlpha) * selT
                        idx == prevSelectedIdx -> 1f - (1f - unselectedAlpha) * selT
                        else -> unselectedAlpha
                    }
                    val totalRatio = item.totalCents.toFloat() / maxVal.toFloat()

                    if (totalRatio > 0f) {
                        val hasBoth = item.purchaseCents > 0L && item.maintenanceCents > 0L
                        val minTotalH = if (hasBoth) 9.dp.toPx() else 6.dp.toPx()
                        val totalH = (h * totalRatio * progress).coerceAtLeast(minTotalH)
                        val topY = h - totalH
                        val minSegH = 2.8.dp.toPx()
                        val purchaseH = when {
                            item.purchaseCents <= 0L -> 0f
                            item.maintenanceCents <= 0L -> totalH
                            else -> (totalH * (item.purchaseCents.toFloat() / item.totalCents.toFloat()))
                                .coerceIn(minSegH, totalH - minSegH)
                        }
                        val maintH = if (item.maintenanceCents <= 0L) 0f else (totalH - purchaseH)

                        barClipPath.reset()
                        barClipPath.addRoundRect(
                            RoundRect(
                                rect = Rect(Offset(cx, topY), Size(barW, totalH)),
                                topLeft = cornerR,
                                topRight = cornerR,
                                bottomLeft = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                bottomRight = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                            )
                        )
                        when {
                            purchaseH > 0f && maintH <= 0f -> {
                                drawPath(
                                    path = barClipPath,
                                    color = purchaseBarColor.copy(alpha = barAlpha),
                                )
                            }
                            maintH > 0f && purchaseH <= 0f -> {
                                drawPath(
                                    path = barClipPath,
                                    color = palette.amber.copy(alpha = barAlpha),
                                )
                            }
                            else -> {
                                clipPath(barClipPath) {
                                    if (purchaseH > 0f) {
                                        drawRect(
                                            color = purchaseBarColor.copy(alpha = barAlpha),
                                            topLeft = Offset(cx, h - purchaseH),
                                            size = Size(barW, purchaseH + 1f),
                                        )
                                    }
                                    if (maintH > 0f) {
                                        drawRect(
                                            color = palette.amber.copy(alpha = barAlpha),
                                            topLeft = Offset(cx, topY),
                                            size = Size(barW, maintH + 1f),
                                        )
                                    }
                                }
                            }
                        }
                        if (idx == selectedIdx) {
                            drawCircle(
                                color = palette.signal,
                                radius = 2.6.dp.toPx(),
                                center = Offset(cx + barW / 2f, (topY - 6.dp.toPx()).coerceAtLeast(3.dp.toPx())),
                            )
                        }
                    } else {
                        drawRoundRect(
                            color = palette.hairline,
                            topLeft = Offset(cx, h - 3.dp.toPx()),
                            size = Size(barW, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        )
                    }
                }
            }
            if (peakLabel.isNotEmpty()) {
                val axisColor = palette.textSecondary.copy(alpha = 0.85f)
                Text(
                    text = peakLabel,
                    fontSize = 10.sp,
                    color = axisColor,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 3.dp, end = 2.dp),
                )
                if (midLabel.isNotEmpty()) {
                    Text(
                        text = midLabel,
                        fontSize = 10.sp,
                        color = axisColor,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 14.dp, end = 2.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            visibleData.forEachIndexed { idx, item ->
                val isSelected = idx == selectedIdx
                val displayAxis = if (item.axisLabel == "1" && idx > 0) "1月" else item.axisLabel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) palette.secondaryContainer.copy(alpha = 0.85f) else Color.Transparent)
                        .semantics(mergeDescendants = true) {
                            selected = isSelected
                            contentDescription = "${item.yearMonthLabel}，支出 ¥${CostCalculator.formatYuanCompact(item.totalCents)}"
                        }
                        .clickable {
                            if (idx != selectedIdx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIdx = idx
                            }
                        }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = displayAxis,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) palette.textPrimary else palette.textSecondary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showMonthList,
            enter = EverthingMotion.expandVertical(),
            exit = EverthingMotion.shrinkVertical(),
        ) {
            val nonZeroMonths = remember(visibleData) {
                visibleData.filter { it.totalCents > 0L }.reversed()
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                nonZeroMonths.forEachIndexed { i, m ->
                    if (i > 0) HorizontalDivider(thickness = 0.5.dp, color = palette.hairline.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = m.yearMonthLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            if (m.maintenanceCents > 0L) {
                                Text(
                                    text = "购入 ¥${CostCalculator.formatYuanCompact(m.purchaseCents)} · 后续 ¥${CostCalculator.formatYuanCompact(m.maintenanceCents)}",
                                    fontSize = 11.sp,
                                    color = palette.textTertiary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                        Text(
                            text = "¥${CostCalculator.formatYuanCompact(m.totalCents)}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendRow(
    purchaseColor: Color,
    maintenanceColor: Color,
) {
    val palette = LocalEverthingPalette.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(purchaseColor),
            )
            Text(
                text = "购入",
                fontSize = 11.sp,
                color = palette.textSecondary,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(maintenanceColor),
            )
            Text(
                text = "后续",
                fontSize = 11.sp,
                color = palette.textSecondary,
            )
        }
    }
}

@Composable
private fun CategorySpendRow(
    spend: CategorySpend,
    categoryItems: List<ItemWithDetails> = emptyList(),
    maxTotalCents: Long,
    totalAllCents: Long,
    progressProvider: () -> Float,
    purchaseColor: Color,
    maintenanceColor: Color,
    trackColor: Color,
    expanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    onItemClick: (ItemWithDetails) -> Unit = {},
) {
    val palette = LocalEverthingPalette.current
    val totalFraction = (spend.totalCents.toFloat() / maxTotalCents.toFloat()).coerceIn(0f, 1f)
    val purchaseFraction = (spend.purchaseCents.toFloat() / spend.totalCents.toFloat()).coerceIn(0f, 1f)
    val rawPct = (spend.totalCents.toDouble() / totalAllCents.toDouble()) * 100.0
    val roundedPct = kotlin.math.round(rawPct).toInt().coerceIn(0, 100)
    val sharePctLabel = if (spend.totalCents > 0L && roundedPct == 0) "<1%" else "$roundedPct%"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggleExpand),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = spend.category.name,
                fontSize = 13.sp,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(min = 56.dp, max = 88.dp),
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(trackColor),
            ) {
                val barWidth = if (spend.totalCents > 0L) {
                    (maxWidth * totalFraction).coerceAtLeast(8.dp)
                } else {
                    0.dp
                }
                if (barWidth > 0.dp) {
                    Row(
                        modifier = Modifier
                            .width(barWidth)
                            .fillMaxSize()
                            .graphicsLayer {
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                scaleX = progressProvider().coerceIn(0f, 1f)
                            }
                            .clip(CircleShape),
                    ) {
                        if (purchaseFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(purchaseFraction)
                                    .fillMaxSize()
                                    .background(purchaseColor)
                            )
                        }
                        val maintFraction = 1f - purchaseFraction
                        if (maintFraction > 0.001f) {
                            Box(
                                modifier = Modifier
                                    .weight(maintFraction)
                                    .fillMaxSize()
                                    .background(maintenanceColor)
                            )
                        }
                    }
                }
            }
            Text(
                text = "¥${CostCalculator.formatYuanCompact(spend.totalCents)}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.widthIn(min = 72.dp),
            )
            Text(
                text = sharePctLabel,
                fontSize = 11.sp,
                color = palette.textTertiary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.width(36.dp),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = EverthingMotion.expandVertical(),
            exit = EverthingMotion.shrinkVertical(),
        ) {
            val maintPart = if (spend.maintenanceCents > 0L) {
                " · 后续 ¥${CostCalculator.formatYuanCompact(spend.maintenanceCents)}"
            } else {
                ""
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "共 ${spend.itemCount} 件 · 占 $sharePctLabel · 购入 ¥${CostCalculator.formatYuanCompact(spend.purchaseCents)}$maintPart",
                    fontSize = 11.5.sp,
                    color = palette.textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                categoryItems.take(5).forEach { item ->
                    val itemSpend = item.item.purchasePrice + item.breakdown.maintenanceTotalCents
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.secondaryContainer.copy(alpha = 0.45f))
                            .clickable { onItemClick(item) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.item.name,
                            fontSize = 12.5.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "¥${CostCalculator.formatYuanCompact(itemSpend)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            Icon(
                                imageVector = IosIcons.ChevronRight,
                                contentDescription = null,
                                tint = palette.textTertiary,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmLineageSuggestionSheet(
    suggestion: LineageSuggestion,
    onConfirm: (List<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    var selectedIds by remember(suggestion.key) {
        mutableStateOf(suggestion.items.map { it.item.id }.toSet())
    }
    val orderedSelected = suggestion.items
        .filter { it.item.id in selectedIds }
        .map { it.item.id }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "勾选要串联的「${suggestion.displayTitle}」",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                Text(
                    text = "将按购入时间从旧到新串联，至少选择 2 件。",
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                )
            }
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = EverthingDimens.SheetCardRadius,
                contentPadding = PaddingValues(0.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    suggestion.items.forEachIndexed { idx, detail ->
                        if (idx > 0) IosGroupedDivider()
                        val checked = detail.item.id in selectedIds
                        val checkColor = if (palette.isVintage) palette.stampAccent else palette.accent
                        val checkFg = if (palette.isVintage) Color(0xFFFAF6EC) else palette.onAccent
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIds = if (checked) {
                                        selectedIds - detail.item.id
                                    } else {
                                        selectedIds + detail.item.id
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (checked) {
                                            Modifier.background(checkColor)
                                        } else {
                                            Modifier.border(1.2.dp, palette.textTertiary.copy(alpha = 0.5f), CircleShape)
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (checked) {
                                    Icon(
                                        imageVector = IosIcons.Check,
                                        contentDescription = null,
                                        tint = checkFg,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = detail.item.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${CostCalculator.formatEpochDay(detail.item.purchaseDate)} · ¥${CostCalculator.formatYuanCompact(detail.item.purchasePrice)} · ${detail.status.label}",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }
                }
            }
            Button(
                onClick = { dismissAnd { onConfirm(orderedSelected) } },
                enabled = orderedSelected.size >= 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(if (palette.isVintage) 10.dp else 14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (palette.isVintage) palette.stampAccent else palette.accent,
                    contentColor = if (palette.isVintage) Color(0xFFFAF6EC) else palette.onAccent,
                ),
            ) {
                Text(
                    text = "串联已选 ${orderedSelected.size} 件",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
