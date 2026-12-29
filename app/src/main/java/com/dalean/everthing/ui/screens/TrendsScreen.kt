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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.IosSlidingSegmentedControl
import com.dalean.everthing.ui.components.MoneyText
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
    onLinkLineageSuggestion: (LineageSuggestion) -> Unit = {},
) {
    val palette = LocalEverthingPalette.current
    var chartTab by remember { mutableIntStateOf(0) } // 0 = 月度, 1 = 分类
    var rankingTab by remember { mutableIntStateOf(0) } // 0 = 最值好物, 1 = 后续支出榜
    var localExpandedRoots by remember { mutableStateOf(expandedChainRoots) }
    val activeExpandedRoots = if (onToggleChainRoot != null) expandedChainRoots else localExpandedRoots

    val bestValueItems = remember(state.allItems) {
        CostCalculator.rankBestValueItems(state.allItems, limit = 5)
    }
    val maintenanceHeavyItems = remember(state.allItems) {
        state.allItems
            .filter { it.breakdown.maintenanceTotalCents > 0L }
            .sortedByDescending { it.breakdown.maintenanceTotalCents }
            .take(5)
    }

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
        // Unified top summary card
        item(key = "macro") {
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
                        text = "累计投入",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                    Text(
                        text = "共 ${state.allItems.size} 件",
                        fontSize = 12.sp,
                        color = palette.textTertiary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                MoneyText(
                    amount = CostCalculator.formatYuanCompact(state.assetSummary.totalSpentCents),
                    amountSize = 36.sp,
                    symbolSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeroMetricCell(
                        label = "后续支出",
                        value = "¥${CostCalculator.formatYuanCompact(state.assetSummary.totalMaintenanceCents)}",
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(24.dp)
                            .background(palette.hairline),
                    )
                    HeroMetricCell(
                        label = "二手回血",
                        value = "¥${CostCalculator.formatYuanCompact(state.assetSummary.totalResaleCents)}",
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(24.dp)
                            .background(palette.hairline),
                    )
                    HeroMetricCell(
                        label = "解毒省下",
                        value = "¥${CostCalculator.formatYuanCompact(state.wishlistSummary.droppedSavedCents)}",
                        valueColor = palette.green,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Unified Chart Card: 月度 | 分类
        item(key = "chart_card") {
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = EverthingDimens.ItemCardRadius,
                contentPadding = PaddingValues(16.dp),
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
                                text = "暂无分类开销数据",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(vertical = 16.dp),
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
                                        purchaseColor = palette.accent,
                                        maintenanceColor = palette.amber,
                                    )
                                }
                                state.categorySpends.forEach { cs ->
                                    CategorySpendRow(
                                        spend = cs,
                                        maxTotalCents = maxTotal,
                                        totalAllCents = totalAllCategories,
                                        progressProvider = { categoryProgress.value },
                                        purchaseColor = palette.accent,
                                        maintenanceColor = palette.amber,
                                        trackColor = palette.secondaryContainer,
                                        expanded = expandedCategoryId == cs.category.id,
                                        onToggleExpand = {
                                            expandedCategoryId = if (expandedCategoryId == cs.category.id) null else cs.category.id
                                        },
                                    )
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "换代账本",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                        )
                        if (state.lineageSuggestions.isNotEmpty()) {
                            Text(
                                text = "${state.lineageSuggestions.size} 组可串联",
                                fontSize = 12.sp,
                                color = palette.signal,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                    if (state.lineageChains.isNotEmpty()) {
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = EverthingDimens.ItemCardRadius,
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            state.lineageChains.forEachIndexed { idx, chain ->
                                if (idx > 0) {
                                    Spacer(Modifier.height(8.dp))
                                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                    Spacer(Modifier.height(8.dp))
                                }
                                val isExpanded = chain.rootId in activeExpandedRoots
                                LineageLedgerBlock(
                                    chain = chain,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        if (onToggleChainRoot != null) {
                                            onToggleChainRoot(chain.rootId)
                                        } else {
                                            localExpandedRoots = if (isExpanded) {
                                                localExpandedRoots - chain.rootId
                                            } else {
                                                localExpandedRoots + chain.rootId
                                            }
                                        }
                                    },
                                    onItemClick = onItemClick,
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = "${suggestion.displayTitle} · ${suggestion.items.size} 代",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = suggestion.items.joinToString(" → ") { it.item.name },
                                                fontSize = 12.sp,
                                                color = palette.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(palette.accent)
                                                .clickable { onLinkLineageSuggestion(suggestion) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = "一键串联",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.onAccent,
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

        // Rankings Card: 最值好物 | 后续支出榜
        item(key = "rankings") {
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = EverthingDimens.ItemCardRadius,
                contentPadding = PaddingValues(16.dp),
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
                                text = if (tab == 0) "暂无可排行的物品" else "暂无产生后续支出的物品",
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

@Composable
private fun HeroMetricCell(
    label: String,
    value: String,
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
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontFeatureSettings = "tnum"),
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

    val defaultIdx = remember(data) {
        data.indexOfLast { it.totalCents > 0L }.takeIf { it >= 0 } ?: (data.lastIndex.coerceAtLeast(0))
    }
    var selectedIdx by remember(data) { mutableIntStateOf(defaultIdx) }
    var prevSelectedIdx by remember(data) { mutableIntStateOf(defaultIdx) }

    // Smooth entry growth animation (only on first load or when data changes)
    val growth = remember(data) { Animatable(if (hasPlayedEntry) 1f else 0f) }
    LaunchedEffect(data) {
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

    val maxVal = (data.maxOfOrNull { it.totalCents } ?: 0L).coerceAtLeast(1L)
    val selectedMonth = data.getOrNull(selectedIdx)
    val hasPositiveData = remember(data) { data.any { it.totalCents > 0L } }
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

    val hasAnyMaintenance = remember(data) { data.any { it.maintenanceCents > 0L } }

    Column {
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

        if (hasAnyMaintenance) {
            Spacer(Modifier.height(10.dp))
            ChartLegendRow(
                purchaseColor = palette.accent,
                maintenanceColor = palette.amber,
            )
        }

        Spacer(Modifier.height(16.dp))

        // Interactive Canvas Bar Chart: tap OR horizontal scrub across bars (with persistent peak guide label)
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .pointerInput(data) {
                        detectTapGestures { offset ->
                            if (data.isEmpty()) return@detectTapGestures
                            val slotW = size.width.toFloat() / data.size
                            val idx = (offset.x / slotW).toInt().coerceIn(0, data.lastIndex)
                            if (idx != selectedIdx) {
                                prevSelectedIdx = selectedIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIdx = idx
                            }
                        }
                    }
                    .pointerInput(data) {
                        detectHorizontalDragGestures { change, _ ->
                            if (data.isEmpty()) return@detectHorizontalDragGestures
                            val slotW = size.width.toFloat() / data.size
                            val idx = (change.position.x / slotW).toInt().coerceIn(0, data.lastIndex)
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
                if (data.isEmpty()) return@Canvas

                val slotW = w / data.size
                val barW = (slotW * 0.52f).coerceAtMost(18.dp.toPx())
                val cornerR = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                data.forEachIndexed { idx, item ->
                    val cx = slotW * idx + (slotW - barW) / 2f
                    val barAlpha = when {
                        idx == selectedIdx -> 0.22f + (1f - 0.22f) * selT
                        idx == prevSelectedIdx -> 1f - (1f - 0.22f) * selT
                        else -> 0.22f
                    }
                    val totalRatio = item.totalCents.toFloat() / maxVal.toFloat()

                    if (totalRatio > 0f) {
                        val totalH = (h * totalRatio * progress).coerceAtLeast(6.dp.toPx())
                        val topY = h - totalH
                        val purchaseH = totalH * (item.purchaseCents.toFloat() / item.totalCents.toFloat())
                        val maintH = totalH - purchaseH

                        // Unified outer rounded path so purchase & maintenance join seamlessly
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
                        clipPath(barClipPath) {
                            if (purchaseH > 0f) {
                                drawRect(
                                    color = palette.accent.copy(alpha = barAlpha),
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
                val axisColor = palette.textTertiary.copy(alpha = 0.72f)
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
            data.forEachIndexed { idx, item ->
                val isSelected = idx == selectedIdx
                val displayAxis = if (item.axisLabel == "1" && idx > 0) "1月" else item.axisLabel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            if (idx != selectedIdx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIdx = idx
                            }
                        }
                        .padding(vertical = 6.dp),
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
    maxTotalCents: Long,
    totalAllCents: Long,
    progressProvider: () -> Float,
    purchaseColor: Color,
    maintenanceColor: Color,
    trackColor: Color,
    expanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
) {
    val palette = LocalEverthingPalette.current
    val totalFraction = (spend.totalCents.toFloat() / maxTotalCents.toFloat()).coerceIn(0.04f, 1f)
    val purchaseFraction = (spend.purchaseCents.toFloat() / spend.totalCents.toFloat()).coerceIn(0f, 1f)
    val sharePct = ((spend.totalCents.toDouble() / totalAllCents.toDouble()) * 100.0).toInt().coerceIn(0, 100)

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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(trackColor),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(totalFraction)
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
                text = "$sharePct%",
                fontSize = 11.sp,
                color = palette.textTertiary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.width(32.dp),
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
            Text(
                text = "共 ${spend.itemCount} 件 · 占 $sharePct% · 购入 ¥${CostCalculator.formatYuanCompact(spend.purchaseCents)}$maintPart",
                fontSize = 11.sp,
                color = palette.textSecondary,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp),
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun LineageLedgerBlock(
    chain: LineageChain,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onItemClick: (ItemWithDetails) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    val resaleTextColor = palette.green
    val chevronRotationState = animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = EverthingMotion.snappySpring(),
        label = "lineageChevronRot",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Crisp 2-line summary row with compact MoneyText
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleExpand()
                }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = chain.displayTitle,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "年均 ¥${CostCalculator.formatYuanDoubleCompact(chain.annualCostCents)}",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                MoneyText(
                    amount = CostCalculator.formatYuanCompact(chain.totalNetCostCents),
                    amountSize = 16.sp,
                    symbolSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
                if (chain.totalResaleCents > 0L) {
                    Text(
                        text = "回血 ¥${CostCalculator.formatYuanCompact(chain.totalResaleCents)}",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = resaleTextColor,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.End,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = IosIcons.ChevronRight,
                contentDescription = if (isExpanded) "收起换代明细" else "展开换代明细",
                tint = palette.textTertiary,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRotationState.value },
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = EverthingMotion.expandVertical(),
            exit = EverthingMotion.shrinkVertical(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
            ) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.hairline,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                val timelineLineColor = palette.textTertiary.copy(alpha = 0.35f)
                val inactiveDotStrokeColor = palette.textTertiary.copy(alpha = 0.65f)
                chain.items.forEachIndexed { idx, node ->
                    val isLast = idx == chain.items.lastIndex
                    val isActive = node.status == ItemStatus.ACTIVE
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val cx = 9.dp.toPx()
                                val dotY = 8.dp.toPx() + 10.dp.toPx()
                                val strokeW = 1.5.dp.toPx()
                                val activeR = 3.5.dp.toPx()
                                val inactiveR = 3.dp.toPx()
                                val lineGap = if (isActive) activeR else inactiveR + strokeW / 2f
                                if (idx > 0) {
                                    drawLine(
                                        color = timelineLineColor,
                                        start = Offset(cx, -0.5f),
                                        end = Offset(cx, (dotY - lineGap).coerceAtLeast(0f)),
                                        strokeWidth = strokeW,
                                    )
                                }
                                if (!isLast) {
                                    drawLine(
                                        color = timelineLineColor,
                                        start = Offset(cx, (dotY + lineGap).coerceAtMost(size.height)),
                                        end = Offset(cx, size.height + 0.5f),
                                        strokeWidth = strokeW,
                                    )
                                }
                                if (isActive) {
                                    drawCircle(
                                        color = palette.accent.copy(alpha = 0.14f),
                                        radius = 6.dp.toPx(),
                                        center = Offset(cx, dotY),
                                    )
                                    drawCircle(
                                        color = palette.accent,
                                        radius = activeR,
                                        center = Offset(cx, dotY),
                                    )
                                } else {
                                    drawCircle(
                                        color = inactiveDotStrokeColor,
                                        radius = inactiveR,
                                        center = Offset(cx, dotY),
                                        style = Stroke(width = strokeW),
                                    )
                                }
                            }
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onItemClick(node) }
                            .padding(start = 24.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = node.item.name,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isActive) {
                                    Text(
                                        text = "服役中",
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.green,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(palette.greenTint)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            val usagePart = if (node.calcMode == CalcMode.BY_COUNT) {
                                if (node.breakdown.useCount > 0) "${node.breakdown.useCount} 次" else "尚未使用"
                            } else {
                                "${node.breakdown.serviceDays} 天"
                            }
                            val statusOrResalePart = when {
                                node.item.resalePrice > 0L -> " · 售出 ¥${CostCalculator.formatYuanCompact(node.item.resalePrice)}"
                                !isActive -> " · ${node.status.label}"
                                else -> ""
                            }
                            Text(
                                text = "$usagePart$statusOrResalePart",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                MoneyText(
                                    amount = CostCalculator.formatYuanCompact(node.item.purchasePrice),
                                    amountSize = 14.sp,
                                    symbolSize = 10.sp,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = palette.textPrimary,
                                )
                                node.breakdown.unitCostCents?.let { unit ->
                                    val suffix = if (node.calcMode == CalcMode.BY_DAY) "/天" else "/次"
                                    Text(
                                        text = "¥${CostCalculator.formatYuanDoubleCompact(unit)}$suffix",
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = palette.textTertiary,
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.End,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = IosIcons.ChevronRight,
                                contentDescription = "查看详情",
                                tint = palette.textTertiary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
