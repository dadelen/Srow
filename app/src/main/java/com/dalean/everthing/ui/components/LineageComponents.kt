package com.dalean.everthing.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.LineageChain
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import java.text.DecimalFormat
import kotlin.math.roundToLong

private val integerYuanFormat = ThreadLocal.withInitial { DecimalFormat("#,##0") }

internal fun formatRoundedYuan(cents: Double): String =
    integerYuanFormat.get()!!.format((cents / 100.0).roundToLong())

/**
 * Single-line directory row for the Trends "换代账本" card.
 * Stays strictly 1 line regardless of how many generations exist.
 */
@Composable
fun LineageLedgerIndexRow(
    chain: LineageChain,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    val annualText = remember(chain.annualCostCents) { formatRoundedYuan(chain.annualCostCents) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = chain.displayTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = "${chain.generationCount}代",
                fontSize = 12.sp,
                color = palette.textTertiary,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            MoneyText(
                amount = annualText,
                suffix = "/年",
                amountSize = 15.5.sp,
                symbolSize = 11.sp,
                suffixSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            Icon(
                imageVector = IosIcons.ChevronRight,
                contentDescription = null,
                tint = palette.textTertiary.copy(alpha = 0.65f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

private enum class LineageDetailSheetStep {
    DETAIL,
    FORMULA,
    MANAGE,
}

/**
 * Unified pure-typography modal sheet with smooth in-place step transitions (Detail / Formula / Manage)
 * so navigating to Manage or Formula never collapses and re-opens the sheet.
 */
@Composable
fun LineageChainDetailSheet(
    chain: LineageChain,
    onItemClick: (ItemWithDetails) -> Unit,
    onUnlinkNode: (ItemWithDetails) -> Unit,
    onDissolveChain: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    var step by remember { mutableStateOf(LineageDetailSheetStep.DETAIL) }
    val annualText = remember(chain.annualCostCents) { formatRoundedYuan(chain.annualCostCents) }
    val reversedItems = remember(chain.items) { chain.items.asReversed() }
    val hasRetired = remember(chain) { chain.items.any { it.status == ItemStatus.RETIRED } }
    var restoreRetiredToActive by remember { mutableStateOf(false) }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = step == LineageDetailSheetStep.DETAIL,
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                EverthingMotion.sheetStepTransition(
                    forward = targetState != LineageDetailSheetStep.DETAIL,
                    isVintage = palette.isVintage,
                )
            },
            label = "lineageDetailSheetStep",
        ) { currentStep ->
            when (currentStep) {
                LineageDetailSheetStep.DETAIL -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(top = 4.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Header: category title + generation count on left, subtle "管理" on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = chain.displayTitle,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Text(
                                    text = "${chain.generationCount}代",
                                    fontSize = 13.sp,
                                    color = palette.textTertiary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                            Text(
                                text = "管理",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { step = LineageDetailSheetStep.MANAGE }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        // Two-metric calm summary (年均成本 | 累计净投入) + optional quiet resale line
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { step = LineageDetailSheetStep.FORMULA }
                                        .padding(end = 8.dp, top = 2.dp, bottom = 2.dp),
                                ) {
                                    Text(
                                        text = "年均成本",
                                        fontSize = 12.sp,
                                        color = palette.textSecondary,
                                    )
                                    MoneyText(
                                        amount = annualText,
                                        suffix = "/年",
                                        amountSize = 22.sp,
                                        symbolSize = 13.sp,
                                        suffixSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = "累计净投入",
                                        fontSize = 12.sp,
                                        color = palette.textSecondary,
                                    )
                                    MoneyText(
                                        amount = CostCalculator.formatYuanCompact(chain.totalNetCostCents),
                                        amountSize = 22.sp,
                                        symbolSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                    )
                                }
                            }
                            if (chain.totalResaleCents > 0L) {
                                Text(
                                    text = "含二手回血 ¥${CostCalculator.formatYuanCompact(chain.totalResaleCents)}",
                                    fontSize = 12.sp,
                                    color = palette.green,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }

                        // Scrollable single-line pure-text register (newest first; scales cleanly to any count)
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = EverthingDimens.SheetCardRadius,
                            contentPadding = PaddingValues(0.dp),
                            role = IosCardRole.GROUPED,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                reversedItems.forEachIndexed { idx, node ->
                                    LineageSingleLineItemRow(
                                        node = node,
                                        isFirst = idx == 0,
                                        isLast = idx == reversedItems.lastIndex,
                                        isCurrentNode = node.status == ItemStatus.ACTIVE,
                                        emphasized = node.status == ItemStatus.ACTIVE,
                                        enabled = true,
                                        showBottomDivider = idx < reversedItems.lastIndex,
                                        onClick = {
                                            dismissAnd {
                                                onDismiss()
                                                onItemClick(node)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                LineageDetailSheetStep.FORMULA -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(top = 4.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "年均成本计算说明",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "返回",
                                fontSize = 14.sp,
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { step = LineageDetailSheetStep.DETAIL }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = "年均成本 = 换代链累计净成本 ÷ 累计去重天数 × 365。多代同时持有的重叠天数只计一次，不会被重复计算。",
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = palette.textSecondary,
                        )
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = EverthingDimens.SheetCardRadius,
                            contentPadding = PaddingValues(0.dp),
                            role = IosCardRole.GROUPED,
                        ) {
                            IosValueRow(
                                label = "累计购入",
                                value = "¥${CostCalculator.formatYuan(chain.totalPurchaseCents, includeDecimalsIfNeeded = true)}",
                            )
                            if (chain.totalMaintenanceCents > 0L) {
                                IosGroupedDivider()
                                IosValueRow(
                                    label = "后续支出",
                                    value = "+¥${CostCalculator.formatYuan(chain.totalMaintenanceCents, includeDecimalsIfNeeded = true)}",
                                )
                            }
                            if (chain.totalResaleCents > 0L) {
                                IosGroupedDivider()
                                IosValueRow(
                                    label = "二手回血",
                                    value = "-¥${CostCalculator.formatYuan(chain.totalResaleCents, includeDecimalsIfNeeded = true)}",
                                    valueColor = palette.green,
                                )
                            }
                            IosGroupedDivider()
                            IosValueRow(
                                label = "累计净成本",
                                value = "¥${CostCalculator.formatYuan(chain.totalNetCostCents, includeDecimalsIfNeeded = true)}",
                                valueColor = palette.textPrimary,
                            )
                        }
                        Button(
                            onClick = { step = LineageDetailSheetStep.DETAIL },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(if (palette.isVintage) 10.dp else 14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (palette.isVintage) palette.stampAccent else palette.accent,
                                contentColor = if (palette.isVintage) Color(0xFFFCFBF7) else palette.onAccent,
                            ),
                        ) {
                            Text("知道了", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                LineageDetailSheetStep.MANAGE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(top = 4.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = chain.displayTitle,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Text(
                                text = "完成",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { step = LineageDetailSheetStep.DETAIL }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            IosCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = EverthingDimens.SheetCardRadius,
                                contentPadding = PaddingValues(0.dp),
                                role = IosCardRole.GROUPED,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    reversedItems.forEachIndexed { idx, node ->
                                        if (idx > 0) IosGroupedDivider()
                                        val isActive = node.status == ItemStatus.ACTIVE
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = node.item.name,
                                                fontSize = 15.sp,
                                                fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
                                                color = if (isActive) palette.textPrimary else palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 12.dp),
                                            )
                                            Text(
                                                text = "移出",
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.red.copy(alpha = 0.88f),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        if (chain.items.size <= 2) {
                                                            dismissAnd {
                                                                onDismiss()
                                                                onUnlinkNode(node)
                                                            }
                                                        } else {
                                                            onUnlinkNode(node)
                                                        }
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "仅解除换代关联，不会删除物品",
                                fontSize = 12.sp,
                                color = palette.textTertiary,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }

                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = EverthingDimens.SheetCardRadius,
                            contentPadding = PaddingValues(0.dp),
                            role = IosCardRole.GROUPED,
                        ) {
                            if (hasRetired) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "同时恢复已退役旧物",
                                        fontSize = 14.5.sp,
                                        color = palette.textPrimary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp),
                                    )
                                    IosSwitch(
                                        checked = restoreRetiredToActive,
                                        onCheckedChange = { restoreRetiredToActive = it },
                                    )
                                }
                                IosGroupedDivider()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .clickable {
                                        dismissAnd {
                                            onDismiss()
                                            onDissolveChain(restoreRetiredToActive)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "解散换代链",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.red,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure-typography lineage section for ItemDetailScreen:
 * 1. Section header ("换代记录" + right-aligned "移出" action)
 * 2. Cardless summary row sitting on the page canvas (年均 / 净投入 / 回血), clearly separated from products
 * 3. Grouped card containing ONLY the reverse-chronological 1-line-per-product rows (collapses when > 4)
 */
@Composable
fun LineageDetailSection(
    chain: LineageChain,
    onItemClick: (ItemWithDetails) -> Unit,
    onMoreClick: () -> Unit,
    currentViewedItemId: Long? = null,
    moreActionLabel: String = "移出",
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    var showFormulaInfo by remember { mutableStateOf(false) }
    var showAllGenerations by remember(chain.rootId) { mutableStateOf(false) }

    val annualText = remember(chain.annualCostCents) { formatRoundedYuan(chain.annualCostCents) }
    val reversedItems = remember(chain.items) { chain.items.asReversed() }
    val collapseThreshold = 4
    val needsCollapse = reversedItems.size > collapseThreshold
    val visibleItems = if (!needsCollapse || showAllGenerations) {
        reversedItems
    } else {
        reversedItems.take(collapseThreshold)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IosSectionHeader(
            title = "换代记录",
            trailing = {
                Text(
                    text = moreActionLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoreClick()
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            },
        )

        // Cardless summary strip separated cleanly from the product list card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showFormulaInfo = true }
                    .padding(vertical = 2.dp),
            ) {
                Text(
                    text = "年均 ¥$annualText",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = "净投入 ¥${CostCalculator.formatYuanCompact(chain.totalNetCostCents)}",
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            if (chain.totalResaleCents > 0L) {
                Text(
                    text = "回血 ¥${CostCalculator.formatYuanCompact(chain.totalResaleCents)}",
                    fontSize = 12.5.sp,
                    color = palette.green,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }

        // Product-only grouped card with clean vertical timeline
        IosCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(0.dp),
            role = IosCardRole.GROUPED,
        ) {
            visibleItems.forEachIndexed { idx, node ->
                val isViewed = currentViewedItemId != null && node.item.id == currentViewedItemId
                LineageSingleLineItemRow(
                    node = node,
                    isFirst = idx == 0,
                    isLast = idx == visibleItems.lastIndex,
                    isCurrentNode = node.status == ItemStatus.ACTIVE,
                    emphasized = isViewed || (currentViewedItemId == null && node.status == ItemStatus.ACTIVE),
                    enabled = !isViewed,
                    showBottomDivider = idx < visibleItems.lastIndex,
                    onClick = { onItemClick(node) },
                )
            }

            if (needsCollapse) {
                IosGroupedDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showAllGenerations = !showAllGenerations
                        }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (showAllGenerations) "收起" else "展开全部 ${reversedItems.size} 代",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                }
            }
        }
    }

    if (showFormulaInfo) {
        LineageAnnualCostInfoSheet(
            chain = chain,
            onDismiss = { showFormulaInfo = false },
        )
    }
}

@Composable
private fun LineageSingleLineItemRow(
    node: ItemWithDetails,
    isFirst: Boolean,
    isLast: Boolean,
    isCurrentNode: Boolean,
    emphasized: Boolean,
    enabled: Boolean,
    showBottomDivider: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val unit = node.breakdown.unitCostCents
    val costText = if (unit != null) {
        val suffix = if (node.calcMode == CalcMode.BY_DAY) "/天" else "/次"
        "¥${CostCalculator.formatYuanDoubleCompact(unit)}$suffix"
    } else {
        "尚未使用"
    }
    val lineColor = if (palette.isVintage) {
        palette.frameBorderOuter.copy(alpha = 0.36f)
    } else {
        palette.textTertiary.copy(alpha = 0.30f)
    }
    val activeDotColor = if (palette.isVintage) palette.stampAccent else palette.textPrimary
    val historicalStrokeColor = if (palette.isVintage) {
        palette.frameBorderOuter.copy(alpha = 0.68f)
    } else {
        palette.textTertiary.copy(alpha = 0.65f)
    }
    val cardBg = palette.card
    val dividerColor = palette.hairline

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .drawBehind {
                val cx = 20.dp.toPx()
                val cy = size.height * 0.5f
                val strokeW = 1.15.dp.toPx()
                val dotStrokeW = 1.4.dp.toPx()
                val activeR = 3.6.dp.toPx()
                val inactiveR = 3.1.dp.toPx()
                val gap = if (isCurrentNode) activeR + 1.dp.toPx() else inactiveR + dotStrokeW * 0.5f + 0.5.dp.toPx()

                if (!isFirst) {
                    drawLine(
                        color = lineColor,
                        start = Offset(cx, 0f),
                        end = Offset(cx, (cy - gap).coerceAtLeast(0f)),
                        strokeWidth = strokeW,
                    )
                }
                if (!isLast) {
                    drawLine(
                        color = lineColor,
                        start = Offset(cx, (cy + gap).coerceAtMost(size.height)),
                        end = Offset(cx, size.height),
                        strokeWidth = strokeW,
                    )
                }
                if (isCurrentNode) {
                    drawCircle(
                        color = activeDotColor,
                        radius = activeR,
                        center = Offset(cx, cy),
                    )
                } else {
                    drawCircle(
                        color = cardBg,
                        radius = inactiveR,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = historicalStrokeColor,
                        radius = inactiveR,
                        center = Offset(cx, cy),
                        style = Stroke(width = dotStrokeW),
                    )
                }
                if (showBottomDivider) {
                    val divY = size.height - 0.5.dp.toPx()
                    drawLine(
                        color = dividerColor,
                        start = Offset(36.dp.toPx(), divY),
                        end = Offset(size.width - 16.dp.toPx(), divY),
                        strokeWidth = 0.5.dp.toPx(),
                    )
                }
            }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(start = 36.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = node.item.name,
            fontSize = 15.sp,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
            color = if (emphasized) palette.textPrimary else palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        )
        Text(
            text = costText,
            fontSize = 14.5.sp,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
            color = if (emphasized) palette.textPrimary else palette.textSecondary,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.End,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun LineageAnnualCostInfoSheet(
    chain: LineageChain,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
    ) {
        val sheetDismiss = LocalIosSheetDismiss.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "年均成本计算说明",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            Text(
                text = "年均成本 = 换代链累计净成本 ÷ 累计去重天数 × 365。多代同时持有的重叠天数只计一次，不会被重复计算。",
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = palette.textSecondary,
            )
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = EverthingDimens.SheetCardRadius,
                contentPadding = PaddingValues(0.dp),
                role = IosCardRole.GROUPED,
            ) {
                IosValueRow(
                    label = "累计购入",
                    value = "¥${CostCalculator.formatYuan(chain.totalPurchaseCents, includeDecimalsIfNeeded = true)}",
                )
                if (chain.totalMaintenanceCents > 0L) {
                    IosGroupedDivider()
                    IosValueRow(
                        label = "后续支出",
                        value = "+¥${CostCalculator.formatYuan(chain.totalMaintenanceCents, includeDecimalsIfNeeded = true)}",
                    )
                }
                if (chain.totalResaleCents > 0L) {
                    IosGroupedDivider()
                    IosValueRow(
                        label = "二手回血",
                        value = "-¥${CostCalculator.formatYuan(chain.totalResaleCents, includeDecimalsIfNeeded = true)}",
                        valueColor = palette.green,
                    )
                }
                IosGroupedDivider()
                IosValueRow(
                    label = "累计净成本",
                    value = "¥${CostCalculator.formatYuan(chain.totalNetCostCents, includeDecimalsIfNeeded = true)}",
                    valueColor = palette.textPrimary,
                )
            }
            Button(
                onClick = { sheetDismiss?.invoke(onDismiss) ?: onDismiss() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(if (palette.isVintage) 10.dp else 14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (palette.isVintage) palette.stampAccent else palette.accent,
                    contentColor = if (palette.isVintage) Color(0xFFFCFBF7) else palette.onAccent,
                ),
            ) {
                Text("知道了", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
