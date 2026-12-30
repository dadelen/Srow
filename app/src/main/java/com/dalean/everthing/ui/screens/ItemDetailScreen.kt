package com.dalean.everthing.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.LineageChain
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.SpecTagCodec
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.domain.WarrantyAndIdleEngine
import com.dalean.everthing.domain.classification.CategoryTaxonomy
import com.dalean.everthing.ui.components.AnimatedMoneyText
import com.dalean.everthing.ui.components.AutoFitText
import com.dalean.everthing.ui.components.EpochDayPickerDialog
import com.dalean.everthing.ui.components.Haptics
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
import com.dalean.everthing.ui.components.MicroCheckInTextAction
import com.dalean.everthing.ui.components.RollingNumberText
import com.dalean.everthing.ui.components.SpecTagChip
import com.dalean.everthing.ui.components.WrapFlowRow
import com.dalean.everthing.ui.components.StatusPillBadge
import com.dalean.everthing.ui.components.VintagePostmarkWatermark
import com.dalean.everthing.ui.components.VintageStampShowcaseFrame
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import com.dalean.everthing.ui.theme.iosPressScale
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private val PRESET_COST_TYPES = listOf("维修", "配件升级", "耗材更换", "保险/服务")

@Composable
fun ItemDetailScreen(
    detail: ItemWithDetails,
    imageFile: File?,
    lineageChain: LineageChain? = null,
    onOpenItem: (Long) -> Unit = {},
    onUpgradeItem: () -> Unit = {},
    onUnlinkFromLineage: () -> Unit = {},
    onBack: () -> Unit,
    onEditItem: () -> Unit,
    onDeleteItem: () -> Unit,
    onUpdateStatus: (ItemStatus, Long, Long?) -> Unit,
    onSaveMaintenance: (MaintenanceRecordEntity) -> Unit,
    onDeleteMaintenance: (MaintenanceRecordEntity) -> Unit,
    onAddUsageLog: (Long, String?) -> Unit,
    onDeleteUsageLog: (UsageLogEntity) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val view = LocalView.current
    var showStatusSheet by remember { mutableStateOf(false) }
    var editingMaintenance by remember { mutableStateOf<MaintenanceRecordEntity?>(null) }
    var showAddMaintenance by remember { mutableStateOf(false) }
    var showBackfillUsageSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showUnlinkConfirm by remember { mutableStateOf(false) }
    var pendingDeleteUsageLog by remember { mutableStateOf<UsageLogEntity?>(null) }
    var showAllUsageLogs by remember { mutableStateOf(false) }

    val b = detail.breakdown
    val resaleCents = if (detail.status == ItemStatus.SOLD) detail.item.resalePrice.coerceAtLeast(0L) else 0L
    val showCostBar = b.maintenanceTotalCents > 0L || resaleCents > 0L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .vintagePaperBackground()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = EverthingDimens.ScreenHorizontalPadding,
            end = EverthingDimens.ScreenHorizontalPadding,
            bottom = 36.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Minimal Floating Circle Top Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleActionIcon(onClick = onBack) {
                    Icon(
                        imageVector = IosIcons.ChevronLeft,
                        contentDescription = "返回",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircleActionIcon(onClick = onEditItem) {
                        Icon(
                            imageVector = IosIcons.Edit,
                            contentDescription = "编辑",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    CircleActionIcon(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = IosIcons.Trash,
                            contentDescription = "删除",
                            tint = palette.red,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Cardless Open Showcase Stage (Apple-native airy hierarchy)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (palette.isVintage) {
                    Box(
                        modifier = Modifier.size(width = 168.dp, height = 142.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        VintageStampShowcaseFrame(
                            size = 132.dp,
                            ornate = true,
                            accentColor = palette.frameBorderOuter,
                        ) {
                            ItemThumbnail(
                                imageFile = imageFile,
                                iconKey = detail.item.iconKey,
                                size = 94.dp,
                                cornerRadius = 12.dp,
                            )
                        }
                        val postmarkLabel = when (detail.status) {
                            ItemStatus.ACTIVE -> "服役中"
                            ItemStatus.SOLD -> "已卖出"
                            ItemStatus.RETIRED -> "已退役"
                        }
                        VintagePostmarkWatermark(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(width = 96.dp, height = 52.dp),
                            stampText = postmarkLabel,
                            waveOnLeft = false,
                            rotationDegrees = -12f,
                        )
                    }
                } else {
                    ItemThumbnail(
                        imageFile = imageFile,
                        iconKey = detail.item.iconKey,
                        size = 112.dp,
                        cornerRadius = 24.dp,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = detail.item.name,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                val specTags = remember(detail.item.specTags) {
                    SpecTagCodec.decode(detail.item.specTags)
                }
                if (specTags.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    WrapFlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalSpacing = 6.dp,
                        verticalSpacing = 6.dp,
                        centerHorizontally = true,
                    ) {
                        specTags.forEachIndexed { idx, tag ->
                            SpecTagChip(text = tag, index = idx)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))

                val unit = b.unitCostCents
                if (unit == null) {
                    Text(
                        text = "尚未使用",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                } else {
                    AnimatedMoneyText(
                        amount = CostCalculator.formatYuanDouble(unit),
                        suffix = if (detail.calcMode == CalcMode.BY_DAY) "/天" else "/次",
                        numericValue = unit,
                        amountSize = 38.sp,
                        symbolSize = 22.sp,
                        suffixSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Clean 3-Column Metric Strip with subtle vertical dividers
        item {
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetricStripCell(
                        label = if (b.netCostCents < 0L) "净收益" else "净成本",
                        value = "¥${CostCalculator.formatYuan(kotlin.math.abs(b.netCostCents))}",
                        valueColor = if (b.netCostCents < 0L) palette.green else palette.textPrimary,
                        animateNumber = true,
                        numericValue = kotlin.math.abs(b.netCostCents).toDouble(),
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(26.dp)
                            .background(palette.hairline),
                    )
                    MetricStripCell(
                        label = if (detail.calcMode == CalcMode.BY_DAY) "服役天数" else "使用次数",
                        value = if (detail.calcMode == CalcMode.BY_DAY) "${b.serviceDays}天" else "${b.useCount}次",
                        valueColor = palette.textPrimary,
                        animateNumber = true,
                        numericValue = if (detail.calcMode == CalcMode.BY_DAY) b.serviceDays.toDouble() else b.useCount.toDouble(),
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(26.dp)
                            .background(palette.hairline),
                    )
                    val statusColor by animateColorAsState(
                        targetValue = when (detail.status) {
                            ItemStatus.ACTIVE -> palette.signal
                            ItemStatus.SOLD -> palette.green
                            ItemStatus.RETIRED -> palette.amber
                        },
                        animationSpec = EverthingMotion.effectsTween(200),
                        label = "detailStatusColor",
                    )
                    MetricStripCell(
                        label = "状态",
                        value = detail.status.label,
                        valueColor = statusColor,
                        onClick = { showStatusSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Single unified cost bar: 回血绿色 + 购入花销黑色 + 后续花销橙色
                if (showCostBar) {
                    val grossOutflow = (detail.item.purchasePrice + b.maintenanceTotalCents).coerceAtLeast(1L)
                    val recovered = resaleCents.coerceAtMost(grossOutflow)
                    val remaining = (grossOutflow - recovered).coerceAtLeast(0L)
                    val maintPart = b.maintenanceTotalCents.coerceAtMost(remaining)
                    val purchasePart = (remaining - maintPart).coerceAtLeast(0L)

                    val greenWeight by animateFloatAsState(
                        targetValue = (recovered.toFloat() / grossOutflow.toFloat()).coerceIn(0f, 1f),
                        animationSpec = EverthingMotion.spatialSpring(),
                        label = "unifiedBarGreen",
                    )
                    val blackWeight by animateFloatAsState(
                        targetValue = (purchasePart.toFloat() / grossOutflow.toFloat()).coerceIn(0f, 1f),
                        animationSpec = EverthingMotion.spatialSpring(),
                        label = "unifiedBarBlack",
                    )
                    val amberWeight by animateFloatAsState(
                        targetValue = (maintPart.toFloat() / grossOutflow.toFloat()).coerceIn(0f, 1f),
                        animationSpec = EverthingMotion.spatialSpring(),
                        label = "unifiedBarAmber",
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(palette.secondaryContainer),
                    ) {
                        if (greenWeight > 0.001f) {
                            Box(
                                modifier = Modifier
                                    .weight(greenWeight)
                                    .fillMaxSize()
                                    .background(palette.green),
                            )
                        }
                        if (blackWeight > 0.001f) {
                            Box(
                                modifier = Modifier
                                    .weight(blackWeight)
                                    .fillMaxSize()
                                    .background(palette.accent),
                            )
                        }
                        if (amberWeight > 0.001f) {
                            Box(
                                modifier = Modifier
                                    .weight(amberWeight)
                                    .fillMaxSize()
                                    .background(palette.amber),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (resaleCents > 0L) {
                            CostBarLegendItem(
                                dotColor = palette.green,
                                text = "回血 ¥${CostCalculator.formatYuanCompact(resaleCents)}",
                                textColor = palette.green,
                            )
                        }
                        if (detail.item.purchasePrice > 0L) {
                            CostBarLegendItem(
                                dotColor = palette.accent,
                                text = "购入 ¥${CostCalculator.formatYuanCompact(detail.item.purchasePrice)}",
                                textColor = palette.textSecondary,
                            )
                        }
                        if (b.maintenanceTotalCents > 0L) {
                            CostBarLegendItem(
                                dotColor = palette.amber,
                                text = "后续 ¥${CostCalculator.formatYuanCompact(b.maintenanceTotalCents)}",
                                textColor = palette.amber,
                            )
                        }
                    }
                }
            }
        }

        // Inset Grouped Facts Card
        item {
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                if (!(showCostBar && detail.item.purchasePrice > 0L)) {
                    IosValueRow(
                        label = "初始购入价",
                        value = "¥${CostCalculator.formatYuan(detail.item.purchasePrice, includeDecimalsIfNeeded = true)}",
                    )
                    IosGroupedDivider()
                }
                IosValueRow(
                    label = "分类",
                    value = CategoryTaxonomy.formatLabel(detail.category.name, detail.item.subcategory),
                )
                IosGroupedDivider()
                IosValueRow(
                    label = "购入日期",
                    value = CostCalculator.formatEpochDay(detail.item.purchaseDate),
                )
                val warranty = remember(detail.item, detail.category.name) {
                    WarrantyAndIdleEngine.evaluateWarranty(detail.item, detail.category.name)
                }
                if (warranty != null) {
                    IosGroupedDivider()
                    IosValueRow(
                        label = "质保日期",
                        value = CostCalculator.formatEpochDay(warranty.expiryEpochDay),
                    )
                }
                if (detail.calcMode == CalcMode.BY_COUNT) {
                    IosGroupedDivider()
                    IosValueRow(label = "持有天数", value = "${b.serviceDays} 天")
                }
                if (detail.status == ItemStatus.SOLD && !(showCostBar && resaleCents > 0L)) {
                    IosGroupedDivider()
                    IosValueRow(
                        label = "二手卖出价",
                        value = "¥${CostCalculator.formatYuan(detail.item.resalePrice, includeDecimalsIfNeeded = true)}",
                        valueColor = palette.green,
                    )
                }
                if (detail.item.endDate != null && detail.status != ItemStatus.ACTIVE) {
                    IosGroupedDivider()
                    IosValueRow(
                        label = if (detail.status == ItemStatus.SOLD) "卖出日期" else "退役日期",
                        value = CostCalculator.formatEpochDay(detail.item.endDate),
                    )
                }
                if (!detail.item.note.isNullOrBlank()) {
                    IosGroupedDivider()
                    IosValueRow(
                        label = "备注",
                        value = detail.item.note,
                        singleLineValue = false,
                    )
                }
                val isLatestInChain = lineageChain == null || lineageChain.latest.item.id == detail.item.id
                if (isLatestInChain) {
                    IosGroupedDivider()
                    IosValueRow(
                        label = "换代升级",
                        value = "录入下一代",
                        valueColor = palette.signal,
                        onClick = onUpgradeItem,
                    )
                }
            }
        }

        // Lineage Timeline Card (when item belongs to a >= 2 gen chain)
        if (lineageChain != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "换代记录",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                        )
                        Text(
                            text = "累计净 ¥${CostCalculator.formatYuanCompact(lineageChain.totalNetCostCents)}",
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    IosCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        val timelineLineColor = palette.textTertiary.copy(alpha = 0.35f)
                        val inactiveDotStrokeColor = palette.textTertiary.copy(alpha = 0.65f)
                        lineageChain.items.forEachIndexed { idx, node ->
                            val isCurrent = node.item.id == detail.item.id
                            val isLast = idx == lineageChain.items.lastIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawBehind {
                                        val cx = 9.dp.toPx()
                                        val dotY = 8.dp.toPx() + 10.dp.toPx()
                                        val strokeW = 1.5.dp.toPx()
                                        val activeR = 3.5.dp.toPx()
                                        val inactiveR = 3.dp.toPx()
                                        val lineGap = if (isCurrent) activeR else inactiveR + strokeW / 2f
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
                                        if (isCurrent) {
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
                                    .clickable(enabled = !isCurrent) { onOpenItem(node.item.id) }
                                    .padding(start = 24.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = node.item.name,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val usagePart = if (node.calcMode == CalcMode.BY_COUNT) {
                                        if (node.breakdown.useCount > 0) "${node.breakdown.useCount} 次" else "尚未使用"
                                    } else {
                                        "${node.breakdown.serviceDays} 天"
                                    }
                                    val subText = "$usagePart · ${node.status.label}"
                                    Text(
                                        text = subText,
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
                                    Text(
                                        text = "¥${CostCalculator.formatYuanCompact(node.item.purchasePrice)}",
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isCurrent) palette.textPrimary else palette.textSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.End,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                    node.breakdown.unitCostCents?.let { unit ->
                                        val suffix = if (node.calcMode == CalcMode.BY_DAY) "/天" else "/次"
                                        Text(
                                            text = "¥${CostCalculator.formatYuanDoubleCompact(unit)}$suffix",
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = palette.textTertiary,
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = TextAlign.End,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Text(
                                text = "移出此换代链",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textTertiary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showUnlinkConfirm = true }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        // Usage Logs Section (BY_COUNT only)
        if (detail.calcMode == CalcMode.BY_COUNT) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val idleAlert = remember(detail) {
                            WarrantyAndIdleEngine.evaluateIdleAlert(detail)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "使用记录",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                            )
                            if (idleAlert != null) {
                                Text(
                                    text = "已闲置 ${idleAlert.idleDays} 天",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.amber,
                                )
                            }
                        }
                        if (detail.status == ItemStatus.ACTIVE) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "补录",
                                    fontSize = 13.sp,
                                    color = palette.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showBackfillUsageSheet = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                                MicroCheckInTextAction(
                                    onClick = {
                                        Haptics.click(view)
                                        onAddUsageLog(CostCalculator.todayEpochDay(), null)
                                    },
                                )
                            }
                        }
                    }

                    IosCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        if (detail.usageLogs.isEmpty()) {
                            if (detail.status == ItemStatus.ACTIVE) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            Haptics.click(view)
                                            onAddUsageLog(CostCalculator.todayEpochDay(), null)
                                        }
                                        .padding(vertical = 15.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = IosIcons.Add,
                                        contentDescription = null,
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = "记一次使用",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 15.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "还没记过使用",
                                        fontSize = 14.sp,
                                        color = palette.textTertiary,
                                    )
                                }
                            }
                        } else {
                            val headLogs = detail.usageLogs.take(5)
                            val tailLogs = detail.usageLogs.drop(5)
                            headLogs.forEachIndexed { idx, log ->
                                if (idx > 0) IosGroupedDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = CostCalculator.formatEpochDay(log.usedDate),
                                            fontSize = 14.sp,
                                            color = palette.textPrimary,
                                        )
                                        if (!log.note.isNullOrBlank()) {
                                            Text(
                                                text = log.note,
                                                fontSize = 12.sp,
                                                color = palette.textSecondary,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteUsageLog = log },
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            imageVector = IosIcons.Trash,
                                            contentDescription = "删除",
                                            tint = palette.textTertiary,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                            }
                            if (tailLogs.isNotEmpty()) {
                                AnimatedVisibility(
                                    visible = showAllUsageLogs,
                                    enter = EverthingMotion.expandVertical(),
                                    exit = EverthingMotion.shrinkVertical(),
                                ) {
                                    Column {
                                        tailLogs.forEach { log ->
                                            IosGroupedDivider()
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 11.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = CostCalculator.formatEpochDay(log.usedDate),
                                                        fontSize = 14.sp,
                                                        color = palette.textPrimary,
                                                    )
                                                    if (!log.note.isNullOrBlank()) {
                                                        Text(
                                                            text = log.note,
                                                            fontSize = 12.sp,
                                                            color = palette.textSecondary,
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { pendingDeleteUsageLog = log },
                                                    modifier = Modifier.size(40.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = IosIcons.Trash,
                                                        contentDescription = "删除",
                                                        tint = palette.textTertiary,
                                                        modifier = Modifier.size(17.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                IosGroupedDivider()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showAllUsageLogs = !showAllUsageLogs }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (showAllUsageLogs) "收起" else "查看全部 ${detail.usageLogs.size} 条",
                                        fontSize = 13.sp,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Maintenance Section (header outside card, sleek iOS grouped rows)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "后续支出",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                    if (detail.maintenanceRecords.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAddMaintenance = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = IosIcons.Add,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "记一笔",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }

                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    if (detail.maintenanceRecords.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAddMaintenance = true }
                                .padding(vertical = 15.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = IosIcons.Add,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = "添加后续支出",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                            )
                        }
                    } else {
                        detail.maintenanceRecords.forEachIndexed { idx, record ->
                            if (idx > 0) IosGroupedDivider()
                            val hasNote = !record.note.isNullOrBlank()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingMaintenance = record }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = if (hasNote) record.note!! else record.costType,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                        )
                                        if (hasNote) {
                                            StatusPillBadge(
                                                text = record.costType,
                                                textColor = palette.amber,
                                                backgroundColor = palette.amberTint,
                                            )
                                        }
                                    }
                                    Text(
                                        text = CostCalculator.formatEpochDay(record.occurDate),
                                        fontSize = 12.sp,
                                        color = palette.textSecondary,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "¥${CostCalculator.formatYuan(record.amount, includeDecimalsIfNeeded = true)}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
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
        }
    }

    if (showStatusSheet) {
        StatusTransitionSheet(
            currentStatus = detail.status,
            purchaseDate = detail.item.purchaseDate,
            initialResaleCents = detail.item.resalePrice,
            initialEndDate = (detail.item.endDate ?: CostCalculator.todayEpochDay())
                .coerceAtLeast(detail.item.purchaseDate),
            onDismiss = { showStatusSheet = false },
            onConfirm = { newStatus, resale, endDate ->
                onUpdateStatus(newStatus, resale, endDate)
                showStatusSheet = false
            },
        )
    }

    if (showAddMaintenance || editingMaintenance != null) {
        MaintenanceEditorSheet(
            itemId = detail.item.id,
            minEpochDay = detail.item.purchaseDate,
            existing = editingMaintenance,
            onDismiss = {
                showAddMaintenance = false
                editingMaintenance = null
            },
            onSave = { rec ->
                onSaveMaintenance(rec)
                showAddMaintenance = false
                editingMaintenance = null
            },
            onDelete = editingMaintenance?.let { rec ->
                {
                    onDeleteMaintenance(rec)
                    editingMaintenance = null
                }
            },
        )
    }

    if (showBackfillUsageSheet) {
        BackfillUsageSheet(
            minEpochDay = detail.item.purchaseDate,
            onDismiss = { showBackfillUsageSheet = false },
            onConfirm = { date, note ->
                onAddUsageLog(date, note)
                showBackfillUsageSheet = false
            },
        )
    }

    pendingDeleteUsageLog?.let { log ->
        IosConfirmSheet(
            title = "删除 ${CostCalculator.formatEpochDay(log.usedDate)} 的打卡记录？",
            confirmText = "删除",
            isDestructive = true,
            onConfirm = { onDeleteUsageLog(log) },
            onDismiss = { pendingDeleteUsageLog = null },
        )
    }

    if (showDeleteConfirm) {
        val extraCount = detail.maintenanceRecords.size + detail.usageLogs.size
        val confirmTitle = if (extraCount > 0) {
            "删除「${detail.item.name}」及关联的 $extraCount 条记录？"
        } else {
            "删除「${detail.item.name}」？"
        }
        IosConfirmSheet(
            title = confirmTitle,
            confirmText = "删除",
            isDestructive = true,
            onConfirm = onDeleteItem,
            onDismiss = { showDeleteConfirm = false },
        )
    }

    if (showUnlinkConfirm) {
        IosConfirmSheet(
            title = "将「${detail.item.name}」移出此换代链？（仅解除换代关系，不会删除物品本身）",
            confirmText = "移出换代链",
            isDestructive = true,
            onConfirm = onUnlinkFromLineage,
            onDismiss = { showUnlinkConfirm = false },
        )
    }
}

@Composable
private fun CostBarLegendItem(
    dotColor: Color,
    text: String,
    textColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = text,
            fontSize = 11.sp,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun MetricStripCell(
    label: String,
    value: String,
    valueColor: Color,
    animateNumber: Boolean = false,
    numericValue: Double? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.iosPressScale(interactionSource, pressedScale = 0.94f) else Modifier)
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = label, fontSize = 12.sp, color = palette.textSecondary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            if (animateNumber) {
                RollingNumberText(
                    text = value,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                    numericValue = numericValue,
                    autoFit = true,
                )
            } else {
                AutoFitText(
                    text = value,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                )
            }
            if (onClick != null) {
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = IosIcons.CaretUpDown,
                    contentDescription = "修改状态",
                    tint = palette.textTertiary.copy(alpha = 0.72f),
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun CircleActionIcon(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val shadowMod = if (palette.isDark) {
        Modifier
    } else {
        Modifier.shadow(
            elevation = 2.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = 0.04f),
            spotColor = Color.Black.copy(alpha = 0.06f),
        )
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .iosPressScale(interactionSource, pressedScale = 0.92f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .then(shadowMod)
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.card)
                .then(
                    if (palette.isVintage) {
                        Modifier.border(0.8.dp, palette.frameBorderOuter, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun StatusTransitionSheet(
    currentStatus: ItemStatus,
    purchaseDate: Long,
    initialResaleCents: Long,
    initialEndDate: Long,
    onDismiss: () -> Unit,
    onConfirm: (ItemStatus, Long, Long?) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val initialResaleText = remember(initialResaleCents, currentStatus) {
        if (currentStatus == ItemStatus.SOLD && initialResaleCents == 0L) "0"
        else CostCalculator.formatYuanInput(initialResaleCents)
    }
    val safeInitialEnd = remember(initialEndDate, purchaseDate) {
        initialEndDate.coerceAtLeast(purchaseDate)
    }
    var selectedStatus by remember { mutableStateOf(currentStatus) }
    var resaleText by remember { mutableStateOf(initialResaleText) }
    var resaleError by remember { mutableStateOf(false) }
    val resaleShakeX = remember { Animatable(0f) }
    var endDate by remember { mutableStateOf(safeInitialEnd) }
    var showDatePicker by remember { mutableStateOf(false) }
    val hasEdits = selectedStatus != currentStatus || resaleText != initialResaleText || endDate != safeInitialEnd

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = !hasEdits,
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Text(
                text = "物品状态",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            Spacer(Modifier.height(14.dp))
            val statuses = ItemStatus.entries
            IosSlidingSegmentedControl(
                items = statuses.map { it.label },
                selectedIndex = statuses.indexOf(selectedStatus).coerceAtLeast(0),
                onSelect = { idx ->
                    val next = statuses[idx]
                    if (next != ItemStatus.SOLD) {
                        focusManager.clearFocus()
                    }
                    selectedStatus = next
                },
                height = 42.dp,
            )

            AnimatedVisibility(
                visible = selectedStatus != ItemStatus.ACTIVE,
                enter = EverthingMotion.expandVertical(),
                exit = EverthingMotion.shrinkVertical(),
            ) {
                Column {
                    Spacer(Modifier.height(14.dp))
                    IosCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { translationX = resaleShakeX.value },
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        AnimatedVisibility(
                            visible = selectedStatus == ItemStatus.SOLD,
                            enter = EverthingMotion.expandVertical(),
                            exit = EverthingMotion.shrinkVertical(),
                        ) {
                            Column {
                                IosFormInputRow(
                                    label = "卖出金额",
                                    value = resaleText,
                                    onValueChange = {
                                        resaleText = CostCalculator.sanitizePriceInput(it)
                                        resaleError = false
                                    },
                                    placeholder = "元（可填 0）",
                                    isError = resaleError,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                )
                                IosGroupedDivider()
                            }
                        }
                        IosValueRow(
                            label = if (selectedStatus == ItemStatus.SOLD) "卖出日期" else "退役日期",
                            value = CostCalculator.formatEpochDay(endDate),
                            onClick = { showDatePicker = true },
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    val resaleCents = if (selectedStatus == ItemStatus.SOLD) {
                        val parsed = CostCalculator.parseYuanToCents(resaleText)
                        if (parsed == null) {
                            resaleError = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val amp = with(density) { 5.dp.toPx() }
                            scope.launch {
                                resaleShakeX.snapTo(0f)
                                resaleShakeX.animateTo(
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
                        parsed
                    } else 0L
                    val finalEndDate = if (selectedStatus == ItemStatus.ACTIVE) null else endDate.coerceAtLeast(purchaseDate)
                    dismissAnd {
                        onConfirm(selectedStatus, resaleCents, finalEndDate)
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
                Text("保存", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showDatePicker) {
        EpochDayPickerDialog(
            initialEpochDay = endDate,
            minEpochDay = purchaseDate,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                endDate = it
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun MaintenanceEditorSheet(
    itemId: Long,
    minEpochDay: Long,
    existing: MaintenanceRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (MaintenanceRecordEntity) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val palette = LocalEverthingPalette.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val initialAmount = remember(existing?.id) { existing?.let { CostCalculator.formatYuanInput(it.amount) } ?: "" }
    val initialType = remember(existing?.id) { existing?.costType ?: PRESET_COST_TYPES.first() }
    val initialDate = remember(existing?.id, minEpochDay) {
        (existing?.occurDate ?: CostCalculator.todayEpochDay()).coerceAtLeast(minEpochDay)
    }
    val initialNote = remember(existing?.id) { existing?.note ?: "" }
    var amountText by remember { mutableStateOf(initialAmount) }
    var amountError by remember { mutableStateOf(false) }
    val amountShakeX = remember { Animatable(0f) }
    var costType by remember { mutableStateOf(initialType) }
    var occurDate by remember { mutableStateOf(initialDate) }
    var note by remember { mutableStateOf(initialNote) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCostTypePicker by remember { mutableStateOf(false) }
    val hasEdits = amountText != initialAmount || costType != initialType || occurDate != initialDate || note != initialNote

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = !hasEdits,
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
                    text = if (existing == null) "记一笔支出" else "编辑支出",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                if (onDelete != null) {
                    TextButton(onClick = { dismissAnd(onDelete) }) {
                        Text("删除", color = palette.red)
                    }
                }
            }
            IosCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = amountShakeX.value },
                cornerRadius = EverthingDimens.SheetCardRadius,
                contentPadding = PaddingValues(0.dp),
            ) {
                IosFormInputRow(
                    label = "金额",
                    value = amountText,
                    onValueChange = {
                        amountText = CostCalculator.sanitizePriceInput(it)
                        amountError = false
                    },
                    placeholder = "请输入金额（元）",
                    isError = amountError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                IosGroupedDivider()
                IosValueRow(
                    label = "类型",
                    value = costType,
                    onClick = { showCostTypePicker = true },
                )
                IosGroupedDivider()
                IosValueRow(
                    label = "日期",
                    value = CostCalculator.formatEpochDay(occurDate),
                    onClick = { showDatePicker = true },
                )
                IosGroupedDivider()
                IosFormInputRow(
                    label = "备注",
                    value = note,
                    onValueChange = { note = it },
                    placeholder = "选填",
                )
            }
            Button(
                onClick = {
                    val cents = CostCalculator.parseYuanToCents(amountText)
                    if (cents == null || cents <= 0L) {
                        amountError = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val amp = with(density) { 5.dp.toPx() }
                        scope.launch {
                            amountShakeX.snapTo(0f)
                            amountShakeX.animateTo(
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
                    val record = MaintenanceRecordEntity(
                        id = existing?.id ?: 0L,
                        itemId = itemId,
                        amount = cents,
                        costType = costType.trim().ifEmpty { "支出" },
                        occurDate = occurDate,
                        note = note.trim().takeIf { it.isNotEmpty() },
                    )
                    dismissAnd { onSave(record) }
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
                Text("保存", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showCostTypePicker) {
        MaintenanceTypePickerSheet(
            selectedType = costType,
            onSelect = {
                costType = it
                showCostTypePicker = false
            },
            onDismiss = { showCostTypePicker = false },
        )
    }

    if (showDatePicker) {
        EpochDayPickerDialog(
            initialEpochDay = occurDate,
            minEpochDay = minEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                occurDate = it
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun MaintenanceTypePickerSheet(
    selectedType: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    var addingCustom by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    val options = remember(selectedType) {
        if (selectedType.isNotBlank() && selectedType !in PRESET_COST_TYPES) {
            PRESET_COST_TYPES + selectedType
        } else {
            PRESET_COST_TYPES
        }
    }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = !(addingCustom && customName.isNotBlank()),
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
                    text = if (addingCustom) "自定义类型" else "支出类型",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                if (!addingCustom) {
                    TextButton(
                        onClick = { addingCustom = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Icon(IosIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("自定义", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    TextButton(onClick = { addingCustom = false; customName = "" }) {
                        Text("返回", fontSize = 13.sp, color = palette.textSecondary)
                    }
                }
            }

            AnimatedContent(
                targetState = addingCustom,
                transitionSpec = { EverthingMotion.sheetStepTransition(forward = targetState) },
                label = "costTypeSheetMode",
            ) { isAdding ->
                if (isAdding) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            IosFormInputRow(
                                label = "类型",
                                value = customName,
                                onValueChange = { customName = it },
                                placeholder = "输入支出类型",
                            )
                        }
                        Button(
                            onClick = {
                                val trimmed = customName.trim()
                                if (trimmed.isNotEmpty()) dismissAnd { onSelect(trimmed) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Text("确定", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    IosCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        options.forEachIndexed { idx, type ->
                            if (idx > 0) IosGroupedDivider()
                            val chosen = type == selectedType
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { dismissAnd { onSelect(type) } }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = type,
                                    fontSize = 15.sp,
                                    fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                                    color = palette.textPrimary,
                                )
                                if (chosen) {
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
    }
}

@Composable
private fun BackfillUsageSheet(
    minEpochDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, String?) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val initialDate = remember(minEpochDay) { CostCalculator.todayEpochDay().coerceAtLeast(minEpochDay) }
    var usedDate by remember { mutableStateOf(initialDate) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = usedDate == initialDate && note.isBlank(),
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
            Text(
                text = "补录打卡",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                IosValueRow(
                    label = "日期",
                    value = CostCalculator.formatEpochDay(usedDate),
                    onClick = { showDatePicker = true },
                )
                IosGroupedDivider()
                IosFormInputRow(
                    label = "备注",
                    value = note,
                    onValueChange = { note = it },
                    placeholder = "选填",
                )
            }
            Button(
                onClick = {
                    val trimmedNote = note.trim().takeIf { it.isNotEmpty() }
                    dismissAnd { onConfirm(usedDate, trimmedNote) }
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
                Text("确定", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showDatePicker) {
        EpochDayPickerDialog(
            initialEpochDay = usedDate,
            minEpochDay = minEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                usedDate = it
                showDatePicker = false
            },
        )
    }
}
