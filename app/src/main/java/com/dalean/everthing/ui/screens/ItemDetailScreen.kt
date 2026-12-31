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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.dalean.everthing.ui.components.IosCardRole
import com.dalean.everthing.ui.components.IosConfirmSheet
import com.dalean.everthing.ui.components.IosFormInputRow
import com.dalean.everthing.ui.components.IosGroupedDivider
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.IosModalSheet
import com.dalean.everthing.ui.components.IosSectionHeader
import com.dalean.everthing.ui.components.IosSlidingSegmentedControl
import com.dalean.everthing.ui.components.IosValueRow
import com.dalean.everthing.ui.components.RowAccessory
import com.dalean.everthing.ui.components.ItemThumbnail
import com.dalean.everthing.ui.components.LineageDetailSection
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
    var showMoreSheet by remember { mutableStateOf(false) }
    var showCostBreakdownSheet by remember { mutableStateOf(false) }
    var showUnlinkConfirm by remember { mutableStateOf(false) }
    var pendingDeleteUsageLog by remember { mutableStateOf<UsageLogEntity?>(null) }
    var showAllUsageLogs by remember { mutableStateOf(false) }

    val b = detail.breakdown
    val resaleCents = if (detail.status == ItemStatus.SOLD) detail.item.resalePrice.coerceAtLeast(0L) else 0L
    val showCostBar = b.maintenanceTotalCents > 0L || resaleCents > 0L
    val listState = rememberLazyListState()
    val showTopDivider by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .vintagePaperBackground()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Pinned Minimal Floating Circle Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EverthingDimens.ScreenHorizontalPadding, vertical = 8.dp),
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
                CircleActionIcon(onClick = { showMoreSheet = true }) {
                    Icon(
                        imageVector = IosIcons.MoreHorizontal,
                        contentDescription = "更多操作",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (showTopDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(palette.hairline),
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = EverthingDimens.ScreenHorizontalPadding,
                end = EverthingDimens.ScreenHorizontalPadding,
                top = 6.dp,
                bottom = 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {

        // Cardless Open Showcase Stage: Image -> Name -> Core Cost (with explicit label)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (palette.isVintage) {
                    Box(
                        modifier = Modifier.size(width = 192.dp, height = 156.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        VintageStampShowcaseFrame(
                            size = 144.dp,
                            ornate = false,
                            accentColor = palette.frameBorderOuter,
                        ) {
                            ItemThumbnail(
                                imageFile = imageFile,
                                iconKey = detail.item.iconKey,
                                size = 108.dp,
                                cornerRadius = 14.dp,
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
                                .size(width = 88.dp, height = 46.dp),
                            color = palette.stampPostmark.copy(alpha = 0.30f),
                            stampText = postmarkLabel,
                            waveOnLeft = false,
                            rotationDegrees = -10f,
                        )
                    }
                } else {
                    ItemThumbnail(
                        imageFile = imageFile,
                        iconKey = detail.item.iconKey,
                        size = 128.dp,
                        cornerRadius = 26.dp,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = detail.item.name,
                    fontSize = 23.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (detail.calcMode == CalcMode.BY_DAY) "当前日成本" else "次均成本",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                )
                Spacer(Modifier.height(4.dp))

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

        // Core Summary Strip (Hero role) + Cost Breakdown
        item {
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                role = IosCardRole.HERO,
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

                    val greenWeightState = animateFloatAsState(
                        targetValue = (recovered.toFloat() / grossOutflow.toFloat()).coerceIn(0f, 1f),
                        animationSpec = EverthingMotion.spatialSpring(),
                        label = "unifiedBarGreen",
                    )
                    val blackWeightState = animateFloatAsState(
                        targetValue = (purchasePart.toFloat() / grossOutflow.toFloat()).coerceIn(0f, 1f),
                        animationSpec = EverthingMotion.spatialSpring(),
                        label = "unifiedBarBlack",
                    )
                    val amberWeightState = animateFloatAsState(
                        targetValue = (maintPart.toFloat() / grossOutflow.toFloat()).coerceIn(0f, 1f),
                        animationSpec = EverthingMotion.spatialSpring(),
                        label = "unifiedBarAmber",
                    )
                    val greenColor = palette.green
                    val accentColor = palette.accent
                    val amberColor = palette.amber

                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.5.dp)
                            .background(palette.hairline),
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showCostBreakdownSheet = true }
                            .padding(vertical = 2.dp),
                    ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "成本构成",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "明细",
                                fontSize = 11.5.sp,
                                color = palette.textTertiary,
                            )
                            Icon(
                                imageVector = IosIcons.ChevronRight,
                                contentDescription = null,
                                tint = palette.textTertiary,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(palette.secondaryContainer)
                            .drawBehind {
                                val gw = greenWeightState.value.coerceAtLeast(0f)
                                val bw = blackWeightState.value.coerceAtLeast(0f)
                                val aw = amberWeightState.value.coerceAtLeast(0f)
                                val sum = (gw + bw + aw).coerceAtLeast(1f)
                                var x = 0f
                                if (gw > 0.001f) {
                                    val segW = size.width * (gw / sum)
                                    drawRect(color = greenColor, topLeft = Offset(x, 0f), size = Size(segW, size.height))
                                    x += segW
                                }
                                if (bw > 0.001f) {
                                    val segW = size.width * (bw / sum)
                                    drawRect(color = accentColor, topLeft = Offset(x, 0f), size = Size(segW, size.height))
                                    x += segW
                                }
                                if (aw > 0.001f) {
                                    val segW = (size.width - x).coerceAtLeast(0f)
                                    drawRect(color = amberColor, topLeft = Offset(x, 0f), size = Size(segW, size.height))
                                }
                            },
                    )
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
                                textColor = palette.textPrimary,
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
        }

        // Inset Grouped Facts Card (includes spec tags moved out of hero showcase)
        item {
            val specTags = remember(detail.item.specTags) {
                SpecTagCodec.decode(detail.item.specTags)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosSectionHeader(title = "基本信息")
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(0.dp),
                    role = IosCardRole.GROUPED,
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
                    if (specTags.isNotEmpty()) {
                        IosGroupedDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "规格",
                                fontSize = 15.sp,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                            WrapFlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalSpacing = 6.dp,
                                verticalSpacing = 6.dp,
                                alignEnd = true,
                            ) {
                                specTags.forEachIndexed { idx, tag ->
                                    SpecTagChip(text = tag, index = idx)
                                }
                            }
                        }
                    }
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
        }

        // Lineage Record Section (summary separated cleanly from product rows)
        if (lineageChain != null) {
            item {
                LineageDetailSection(
                    chain = lineageChain,
                    onItemClick = { node -> onOpenItem(node.item.id) },
                    onMoreClick = { showUnlinkConfirm = true },
                    currentViewedItemId = detail.item.id,
                    moreActionLabel = "移出",
                )
            }
        }

        // Usage Logs Section (BY_COUNT only)
        if (detail.calcMode == CalcMode.BY_COUNT) {
            item {
                val idleAlert = remember(detail) {
                    WarrantyAndIdleEngine.evaluateIdleAlert(detail)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosSectionHeader(
                        title = "使用记录",
                        subtitle = idleAlert?.let { "已闲置 ${it.idleDays} 天" },
                        trailing = {
                            if (detail.status == ItemStatus.ACTIVE) {
                                Text(
                                    text = "补录",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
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
                        },
                    )

                    IosCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(0.dp),
                        role = IosCardRole.GROUPED,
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosSectionHeader(
                    title = "后续支出",
                    trailing = {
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
                                    tint = palette.signal,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "记一笔",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.signal,
                                )
                            }
                        }
                    },
                )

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
    }

    if (showMoreSheet) {
        IosModalSheet(
            onDismissRequest = { showMoreSheet = false },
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
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                dismissAnd {
                                    showMoreSheet = false
                                    showDeleteConfirm = true
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = IosIcons.Trash,
                            contentDescription = null,
                            tint = palette.red,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "删除物品",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.red,
                        )
                    }
                }
            }
        }
    }

    if (showCostBreakdownSheet) {
        IosModalSheet(
            onDismissRequest = { showCostBreakdownSheet = false },
            containerColor = palette.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "成本明细",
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
                        label = "购入支出",
                        value = "¥${CostCalculator.formatYuan(detail.item.purchasePrice, includeDecimalsIfNeeded = true)}",
                        accessory = RowAccessory.NONE,
                    )
                    detail.maintenanceRecords.sortedByDescending { it.occurDate }.forEach { rec ->
                        IosGroupedDivider()
                        IosValueRow(
                            label = "${rec.costType} · ${CostCalculator.formatEpochDay(rec.occurDate)}",
                            value = "+¥${CostCalculator.formatYuan(rec.amount, includeDecimalsIfNeeded = true)}",
                            accessory = RowAccessory.NONE,
                        )
                    }
                    if (resaleCents > 0L) {
                        IosGroupedDivider()
                        IosValueRow(
                            label = "二手回血",
                            value = "-¥${CostCalculator.formatYuan(resaleCents, includeDecimalsIfNeeded = true)}",
                            valueColor = palette.green,
                            accessory = RowAccessory.NONE,
                        )
                    }
                    IosGroupedDivider()
                    IosValueRow(
                        label = "最终净成本",
                        value = "¥${CostCalculator.formatYuan(b.netCostCents, includeDecimalsIfNeeded = true)}",
                        accessory = RowAccessory.NONE,
                    )
                }
            }
        }
    }

    if (showStatusSheet) {
        StatusTransitionSheet(
            currentStatus = detail.status,
            purchaseDate = detail.item.purchaseDate,
            grossOutflowCents = detail.item.purchasePrice + detail.breakdown.maintenanceTotalCents,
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
            modifier = Modifier
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.secondaryContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    } else {
                        Modifier.padding(horizontal = 4.dp)
                    }
                ),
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
                Spacer(Modifier.width(3.dp))
                Icon(
                    imageVector = IosIcons.CaretUpDown,
                    contentDescription = "修改状态",
                    tint = valueColor.copy(alpha = 0.85f),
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
    grossOutflowCents: Long,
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
            Spacer(Modifier.height(8.dp))
            Text(
                text = when (selectedStatus) {
                    ItemStatus.ACTIVE -> "正常计入在役统计"
                    ItemStatus.SOLD -> "停止计入日均，卖出金额冲抵总成本"
                    ItemStatus.RETIRED -> "停止计入日均，保留历史总投入，无回血金额"
                },
                fontSize = 12.sp,
                color = palette.textTertiary,
                modifier = Modifier.padding(horizontal = 4.dp),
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
                                val parsedPreview = CostCalculator.parseYuanToCents(resaleText)
                                if (parsedPreview != null) {
                                    val netCents = grossOutflowCents - parsedPreview
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .padding(bottom = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (netCents < 0L) "预计净赚" else "预计净成本",
                                            fontSize = 12.sp,
                                            color = palette.textTertiary,
                                        )
                                        Text(
                                            text = "¥${CostCalculator.formatYuan(kotlin.math.abs(netCents), includeDecimalsIfNeeded = true)}",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (netCents <= 0L) palette.green else palette.textPrimary,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                        )
                                    }
                                }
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
    var amountErrorMsg by remember { mutableStateOf<String?>(null) }
    val amountShakeX = remember { Animatable(0f) }
    var costType by remember { mutableStateOf(initialType) }
    var isCustomType by remember(initialType) { mutableStateOf(initialType.isNotBlank() && initialType !in PRESET_COST_TYPES) }
    var occurDate by remember { mutableStateOf(initialDate) }
    var note by remember { mutableStateOf(initialNote) }
    var showDatePicker by remember { mutableStateOf(false) }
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
                        amountErrorMsg = null
                    },
                    placeholder = "请输入金额（元）",
                    isError = amountErrorMsg != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (amountErrorMsg != null) {
                    Text(
                        text = amountErrorMsg ?: "",
                        fontSize = 12.sp,
                        color = palette.red,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    )
                }
                IosGroupedDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "类型",
                        fontSize = 15.sp,
                        color = palette.textPrimary,
                    )
                    WrapFlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalSpacing = 8.dp,
                        verticalSpacing = 8.dp,
                    ) {
                        PRESET_COST_TYPES.forEach { preset ->
                            val selected = !isCustomType && costType == preset
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) palette.accent else palette.secondaryContainer)
                                    .clickable {
                                        isCustomType = false
                                        costType = preset
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = preset,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) palette.onAccent else palette.textPrimary,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isCustomType) palette.accent else palette.secondaryContainer)
                                .clickable {
                                    isCustomType = true
                                    if (costType in PRESET_COST_TYPES) costType = ""
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "自定义",
                                fontSize = 12.5.sp,
                                fontWeight = if (isCustomType) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isCustomType) palette.onAccent else palette.textPrimary,
                            )
                        }
                    }
                    if (isCustomType) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.secondaryContainer.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (costType.isEmpty()) {
                                Text(
                                    text = "输入自定义类型（如 贴膜、换电池）",
                                    fontSize = 14.sp,
                                    color = palette.textTertiary,
                                )
                            }
                            BasicTextField(
                                value = costType,
                                onValueChange = { costType = it.replace("\n", "").take(12) },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(
                                    fontSize = 14.sp,
                                    color = palette.textPrimary,
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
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
                        amountErrorMsg = if (amountText.isBlank()) "请输入支出金额" else "金额需大于 0"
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
