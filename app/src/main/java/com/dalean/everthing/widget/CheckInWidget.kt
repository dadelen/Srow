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
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.dalean.everthing.EverthingApplication
import com.dalean.everthing.MainActivity
import com.dalean.everthing.data.model.AppSkin
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.ThemeMode
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.reminder.ReminderNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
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

private data class CheckInWidgetState(
    val data: CheckInWidgetData?,
    val appSkin: AppSkin,
    val themeMode: ThemeMode,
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
        val app = appContext as EverthingApplication
        val dao = app.database.dao()
        val settingsStore = app.settingsStore
        val initialState = withContext(Dispatchers.IO) {
            val settings = settingsStore.settingsFlow.first()
            CheckInWidgetState(
                data = buildData(
                    boundId = WidgetPrefs.getBoundItemId(appContext, appWidgetId),
                    allItems = dao.getAllItems(),
                    allMaintenance = dao.getAllMaintenanceRecords(),
                    allLogs = dao.getAllUsageLogs(),
                ),
                appSkin = settings.appSkin,
                themeMode = settings.themeMode,
            )
        }

        provideContent {
            val stateFlow = remember(appWidgetId) {
                combine(
                    dao.observeItems(),
                    dao.observeAllMaintenanceRecords(),
                    dao.observeAllUsageLogs(),
                    settingsStore.settingsFlow,
                ) { items, maintenance, logs, settings ->
                    CheckInWidgetState(
                        data = buildData(
                            boundId = WidgetPrefs.getBoundItemId(appContext, appWidgetId),
                            allItems = items,
                            allMaintenance = maintenance,
                            allLogs = logs,
                        ),
                        appSkin = settings.appSkin,
                        themeMode = settings.themeMode,
                    )
                }
                    .flowOn(Dispatchers.Default)
                    .distinctUntilChanged()
            }
            val widgetState by stateFlow.collectAsState(initial = initialState)
            val size = LocalSize.current
            val isWideStrip = size.width >= 210.dp && size.height < 115.dp
            CheckInWidgetContent(
                data = widgetState.data,
                isWideStrip = isWideStrip,
                appSkin = widgetState.appSkin,
                themeMode = widgetState.themeMode,
            )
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
    appSkin: AppSkin,
    themeMode: ThemeMode,
) {
    val context = LocalContext.current
    val size = LocalSize.current
    val isVintage = appSkin == AppSkin.VINTAGE_STAMP
    val isDark = VintageWidgetRenderer.isDarkForWidget(context, themeMode)

    fun fixedColor(c: Color) = ColorProvider(day = c, night = c)
    val bgColor = when {
        isVintage && isDark -> fixedColor(Color(0xFF241F1B))
        isVintage -> fixedColor(Color(0xFFFAF6EC))
        isDark -> fixedColor(Color(0xFF1C1C1E))
        else -> fixedColor(Color(0xFFFFFFFF))
    }
    val actionBg = if (isDark) fixedColor(Color(0xFFFFFFFF)) else fixedColor(Color(0xFF1C1C1E))
    val onAction = when {
        isVintage -> fixedColor(Color(0xFFF7F1E5))
        isDark -> fixedColor(Color(0xFF000000))
        else -> fixedColor(Color(0xFFFFFFFF))
    }
    val textPrimary = when {
        isVintage && isDark -> fixedColor(Color(0xFFF0E7D8))
        isVintage -> fixedColor(Color(0xFF2A231D))
        isDark -> fixedColor(Color(0xFFFFFFFF))
        else -> fixedColor(Color(0xFF1C1C1E))
    }
    val textSecondary = when {
        isVintage && isDark -> fixedColor(Color(0xFFB5AFA5))
        isVintage -> fixedColor(Color(0xFF5A554E))
        isDark -> fixedColor(Color(0xFFA6A6AC))
        else -> fixedColor(Color(0xFF5C5C62))
    }
    val fontFamily = if (isVintage) FontFamily.Serif else null

    val cardBgModifier = if (isVintage) {
        val bgBitmap = remember(size.width, size.height, isDark, isWideStrip) {
            VintageWidgetRenderer.renderCardBackground(
                context = context,
                widthDp = size.width.value.takeIf { it > 0f } ?: if (isWideStrip) 260f else 150f,
                heightDp = size.height.value.takeIf { it > 0f } ?: if (isWideStrip) 72f else 150f,
                isDark = isDark,
                showPostmark = false,
            )
        }
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(ImageProvider(bgBitmap), contentScale = ContentScale.FillBounds)
    } else {
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(bgColor)
    }

    if (data == null) {
        Box(
            modifier = cardBgModifier
                .clickable(actionStartActivity<MainActivity>())
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "无按次物品",
                style = TextStyle(color = textSecondary, fontSize = 13.sp, fontFamily = fontFamily),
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
        // 4×1 Strip
        Row(
            modifier = cardBgModifier
                .padding(
                    horizontal = if (isVintage) 16.dp else 16.dp,
                    vertical = if (isVintage) 10.dp else 12.dp,
                ),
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
                        fontFamily = fontFamily,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Text(
                    text = "${data.unitCostText} · ${data.useCount}次",
                    style = TextStyle(color = textSecondary, fontSize = 12.sp, fontFamily = fontFamily),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.width(10.dp))
            if (data.isActive) {
                val stripBtnDp = if (isVintage) 36 else 42
                val btnModifier = if (isVintage) {
                    val ringBitmap = remember {
                        VintageWidgetRenderer.renderDoubleRingButton(context = context, sizeDp = stripBtnDp.toFloat())
                    }
                    GlanceModifier
                        .size(stripBtnDp.dp)
                        .cornerRadius((stripBtnDp / 2).dp)
                        .background(ImageProvider(ringBitmap), contentScale = ContentScale.FillBounds)
                        .clickable(checkInAction)
                } else {
                    GlanceModifier
                        .size(stripBtnDp.dp)
                        .cornerRadius((stripBtnDp / 2).dp)
                        .background(actionBg)
                        .clickable(checkInAction)
                }
                Box(
                    modifier = btnModifier,
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+1",
                        style = TextStyle(
                            color = onAction,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily,
                        ),
                    )
                }
            }
        }
    } else {
        // 2×2 Card with circular +1 focal button
        val unitFontSize = when {
            data.unitCostText.length <= 7 -> 20.sp
            data.unitCostText.length <= 9 -> 17.sp
            else -> 14.sp
        }

        Column(
            modifier = cardBgModifier
                .padding(if (isVintage) 18.dp else 16.dp),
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
                        fontFamily = fontFamily,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "已用 ${data.useCount} 次",
                    style = TextStyle(color = textSecondary, fontSize = 11.sp, fontFamily = fontFamily),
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
                            fontFamily = fontFamily,
                        ),
                        maxLines = 1,
                    )
                }

                if (data.isActive) {
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    val btnModifier = if (isVintage) {
                        val ringBitmap = remember {
                            VintageWidgetRenderer.renderDoubleRingButton(context = context, sizeDp = 38f)
                        }
                        GlanceModifier
                            .size(38.dp)
                            .cornerRadius(19.dp)
                            .background(ImageProvider(ringBitmap), contentScale = ContentScale.FillBounds)
                            .clickable(checkInAction)
                    } else {
                        GlanceModifier
                            .size(38.dp)
                            .cornerRadius(19.dp)
                            .background(actionBg)
                            .clickable(checkInAction)
                    }
                    Box(
                        modifier = btnModifier,
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+1",
                            style = TextStyle(
                                color = onAction,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily,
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
