package com.dalean.everthing.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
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
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.dalean.everthing.EverthingApplication
import com.dalean.everthing.MainActivity
import com.dalean.everthing.data.model.AppSkin
import com.dalean.everthing.data.model.AssetSummary
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.ThemeMode
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.domain.CostCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

private data class OverviewWidgetState(
    val summary: AssetSummary,
    val appSkin: AppSkin,
    val themeMode: ThemeMode,
)

class AssetOverviewWidget : GlanceAppWidget() {

    companion object {
        private val DUMMY_CATEGORY = CategoryEntity(id = 0, name = "", iconKey = "")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as EverthingApplication
        val dao = app.database.dao()
        val settingsStore = app.settingsStore
        val initialState = withContext(Dispatchers.IO) {
            val settings = settingsStore.settingsFlow.first()
            OverviewWidgetState(
                summary = buildSummary(
                    items = dao.getAllItems(),
                    maintenance = dao.getAllMaintenanceRecords(),
                    usage = dao.getAllUsageLogs(),
                    filterNewItemsByTier = settings.dailyCostTierFilterEnabled,
                ),
                appSkin = settings.appSkin,
                themeMode = settings.themeMode,
            )
        }
        provideContent {
            val stateFlow = remember {
                combine(
                    dao.observeItems(),
                    dao.observeAllMaintenanceRecords(),
                    dao.observeAllUsageLogs(),
                    settingsStore.settingsFlow,
                ) { items, maintenance, usage, settings ->
                    OverviewWidgetState(
                        summary = buildSummary(items, maintenance, usage, settings.dailyCostTierFilterEnabled),
                        appSkin = settings.appSkin,
                        themeMode = settings.themeMode,
                    )
                }
                    .flowOn(Dispatchers.Default)
                    .distinctUntilChanged()
            }
            val widgetState by stateFlow.collectAsState(initial = initialState)
            AssetOverviewContent(
                summary = widgetState.summary,
                appSkin = widgetState.appSkin,
                themeMode = widgetState.themeMode,
            )
        }
    }

    private fun buildSummary(
        items: List<ItemEntity>,
        maintenance: List<MaintenanceRecordEntity>,
        usage: List<UsageLogEntity>,
        filterNewItemsByTier: Boolean,
    ): AssetSummary {
        val maintenanceByItem = maintenance.groupBy { it.itemId }
        val usageByItem = usage.groupBy { it.itemId }
        val today = CostCalculator.todayEpochDay()

        val details = items.map { item ->
            val m = maintenanceByItem[item.id].orEmpty()
            val u = usageByItem[item.id].orEmpty()
            ItemWithDetails(
                item = item,
                category = DUMMY_CATEGORY,
                maintenanceRecords = m,
                usageLogs = u,
                breakdown = CostCalculator.calculateBreakdown(item, m, u, today),
            )
        }
        return CostCalculator.calculateAssetSummary(details, filterNewItemsByTier = filterNewItemsByTier)
    }
}

@Composable
private fun AssetOverviewContent(
    summary: AssetSummary,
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
    val dividerColor = when {
        isVintage && isDark -> fixedColor(Color(0x33E3D4BE))
        isVintage -> fixedColor(Color(0x33685746))
        isDark -> fixedColor(Color(0x1FFFFFFF))
        else -> fixedColor(Color(0x14000000))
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
    val brandColor = when {
        isVintage && isDark -> fixedColor(Color(0xFFD16A5B))
        isVintage -> fixedColor(Color(0xFFA24336))
        else -> textSecondary
    }
    val fontFamily = if (isVintage) FontFamily.Serif else null

    val totalText = "¥${CostCalculator.formatYuanCompact(summary.totalSpentCents)}"
    val totalFontSize = when {
        totalText.length <= 8 -> 30.sp
        totalText.length <= 10 -> 26.sp
        else -> 22.sp
    }

    val dailyText = "¥${CostCalculator.formatYuanDoubleCompact(summary.activeDailyCostCents)}/天"
    val isNarrow = size.width.value in 1f..220f
    val statusText = buildString {
        append("在役 ${summary.activeCount}")
        if (!isNarrow) {
            if (summary.soldCount > 0) append(" · 售出 ${summary.soldCount}")
            if (summary.retiredCount > 0) append(" · 退役 ${summary.retiredCount}")
        }
    }

    val containerModifier = if (isVintage) {
        val bgBitmap = remember(size.width, size.height, isDark) {
            VintageWidgetRenderer.renderCardBackground(
                context = context,
                widthDp = size.width.value.takeIf { it > 0f } ?: 280f,
                heightDp = size.height.value.takeIf { it > 0f } ?: 130f,
                isDark = isDark,
                showPostmark = !isNarrow,
            )
        }
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(ImageProvider(bgBitmap), contentScale = ContentScale.FillBounds)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    } else {
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(bgColor)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 18.dp, vertical = 16.dp)
    }

    Column(
        modifier = containerModifier,
    ) {
        // Top label row
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = "累计投入",
                style = TextStyle(
                    color = textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "Stow",
                style = TextStyle(
                    color = brandColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                ),
                maxLines = 1,
            )
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        // Full-width hero total figure (never cramped by 2-column split)
        Text(
            text = totalText,
            style = TextStyle(
                color = textPrimary,
                fontSize = totalFontSize,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily,
            ),
            maxLines = 1,
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Hairline divider
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(1.dp)
                .background(dividerColor),
        ) {}

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Bottom metric strip: daily cost on left, status summary on right
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = "在役日均 ",
                style = TextStyle(
                    color = textSecondary,
                    fontSize = 11.5.sp,
                    fontFamily = fontFamily,
                ),
                maxLines = 1,
            )
            Text(
                text = dailyText,
                style = TextStyle(
                    color = textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = statusText,
                style = TextStyle(
                    color = textSecondary,
                    fontSize = 11.sp,
                    fontFamily = fontFamily,
                ),
                maxLines = 1,
            )
        }
    }
}

class AssetOverviewWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AssetOverviewWidget()
}
