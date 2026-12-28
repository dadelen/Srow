package com.dalean.everthing.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.dalean.everthing.EverthingApplication
import com.dalean.everthing.MainActivity
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.reminder.ReminderNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

private val KEY_ITEM_ID = ActionParameters.Key<Long>("checkin_item_id")
private val KEY_OPEN_ITEM_ID = ActionParameters.Key<Long>(ReminderNotifier.EXTRA_OPEN_ITEM_ID)

data class CheckInWidgetData(
    val itemId: Long,
    val name: String,
    val useCount: Int,
    val unitCostText: String,
    val isActive: Boolean,
)

class CheckInWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SQUARE = DpSize(140.dp, 140.dp)
        private val WIDE_STRIP = DpSize(240.dp, 68.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_SQUARE, WIDE_STRIP))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val appWidgetId = GlanceAppWidgetManager(appContext).getAppWidgetId(id)
        val dao = (appContext as EverthingApplication).database.dao()
        val initialData = withContext(Dispatchers.IO) {
            buildData(
                boundId = WidgetPrefs.getBoundItemId(appContext, appWidgetId),
                allItems = dao.getAllItems(),
                allMaintenance = dao.getAllMaintenanceRecords(),
                allLogs = dao.getAllUsageLogs(),
            )
        }

        provideContent {
            val dataFlow = remember(appWidgetId) {
                combine(
                    dao.observeItems(),
                    dao.observeAllMaintenanceRecords(),
                    dao.observeAllUsageLogs(),
                ) { items, maintenance, logs ->
                    buildData(
                        boundId = WidgetPrefs.getBoundItemId(appContext, appWidgetId),
                        allItems = items,
                        allMaintenance = maintenance,
                        allLogs = logs,
                    )
                }
                    .flowOn(Dispatchers.Default)
                    .distinctUntilChanged()
            }
            val data by dataFlow.collectAsState(initial = initialData)
            val size = LocalSize.current
            val isWideStrip = size.width >= 210.dp && size.height < 115.dp
            CheckInWidgetContent(data = data, isWideStrip = isWideStrip)
        }
    }

    private fun buildData(
        boundId: Long?,
        allItems: List<ItemEntity>,
        allMaintenance: List<MaintenanceRecordEntity>,
        allLogs: List<UsageLogEntity>,
    ): CheckInWidgetData? {
        val target = if (boundId != null) {
            allItems.firstOrNull { it.id == boundId }
        } else {
            allItems.firstOrNull {
                it.calcMode == CalcMode.BY_COUNT.name && it.status == ItemStatus.ACTIVE.name
            }
        } ?: return null

        val maintenance = allMaintenance.filter { it.itemId == target.id }
        val logs = allLogs.filter { it.itemId == target.id }
        val breakdown = CostCalculator.calculateBreakdown(target, maintenance, logs)
        val unitText = breakdown.unitCostCents?.let {
            "¥${CostCalculator.formatYuanDoubleCompact(it)}/次"
        } ?: "尚未使用"

        return CheckInWidgetData(
            itemId = target.id,
            name = target.name,
            useCount = breakdown.useCount,
            unitCostText = unitText,
            isActive = target.status == ItemStatus.ACTIVE.name,
        )
    }
}

@Composable
private fun CheckInWidgetContent(
    data: CheckInWidgetData?,
    isWideStrip: Boolean,
) {
    val bgColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1C1C1E))
    val actionBg = ColorProvider(day = Color(0xFF1C1C1E), night = Color(0xFFFFFFFF))
    val onAction = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF000000))
    val textPrimary = ColorProvider(day = Color(0xFF000000), night = Color(0xFFFFFFFF))
    val textSecondary = ColorProvider(day = Color(0xFF6C6C70), night = Color(0xFF8E8E93))

    if (data == null) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(bgColor)
                .clickable(actionStartActivity<MainActivity>())
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "暂无按次物品",
                style = TextStyle(color = textSecondary, fontSize = 13.sp),
            )
        }
        return
    }

    val checkInAction = actionRunCallback<CheckInActionCallback>(
        actionParametersOf(KEY_ITEM_ID to data.itemId)
    )
    val openDetailAction = actionStartActivity<MainActivity>(
        actionParametersOf(KEY_OPEN_ITEM_ID to data.itemId)
    )

    if (isWideStrip) {
        // 4×1 Swiss Editorial Strip
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(bgColor)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(openDetailAction),
            ) {
                Text(
                    text = data.name,
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "${data.unitCostText} · ${data.useCount}次",
                    style = TextStyle(color = textSecondary, fontSize = 12.sp),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.width(12.dp))
            if (data.isActive) {
                Box(
                    modifier = GlanceModifier
                        .size(42.dp)
                        .cornerRadius(21.dp)
                        .background(actionBg)
                        .clickable(checkInAction),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+1",
                        style = TextStyle(
                            color = onAction,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    } else {
        // 2×2 Swiss Editorial Card with tactile circular monochrome +1 focal button
        val unitFontSize = when {
            data.unitCostText.length <= 7 -> 20.sp
            data.unitCostText.length <= 9 -> 17.sp
            else -> 14.sp
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(bgColor)
                .padding(16.dp),
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(openDetailAction),
            ) {
                Text(
                    text = data.name,
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "已用 ${data.useCount} 次",
                    style = TextStyle(color = textSecondary, fontSize = 11.sp),
                    maxLines = 1,
                )
            }

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.Bottom,
            ) {
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(openDetailAction),
                ) {
                    Text(
                        text = data.unitCostText,
                        style = TextStyle(
                            color = textPrimary,
                            fontSize = unitFontSize,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }

                if (data.isActive) {
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(38.dp)
                            .cornerRadius(19.dp)
                            .background(actionBg)
                            .clickable(checkInAction),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+1",
                            style = TextStyle(
                                color = onAction,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

class CheckInActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val itemId = parameters[KEY_ITEM_ID] ?: return
        val app = context.applicationContext as EverthingApplication
        val item = app.database.dao().getItemById(itemId)
        if (item == null || item.status != ItemStatus.ACTIVE.name || item.calcMode != CalcMode.BY_COUNT.name) {
            WidgetUpdater.refreshAll(context)
            return
        }
        app.repository.addUsageLog(itemId = itemId, usedDate = CostCalculator.todayEpochDay())
    }
}

class CheckInWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CheckInWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPrefs.removeBinding(context, it) }
    }
}
