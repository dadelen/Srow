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
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.dalean.everthing.EverthingApplication
import com.dalean.everthing.MainActivity
import com.dalean.everthing.data.model.AssetSummary
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.domain.CostCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class AssetOverviewWidget : GlanceAppWidget() {

    companion object {
        private val DUMMY_CATEGORY = CategoryEntity(id = 0, name = "", iconKey = "")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as EverthingApplication
        val dao = app.database.dao()
        val settingsStore = app.settingsStore
        val initialSummary = withContext(Dispatchers.IO) {
            val settings = settingsStore.settingsFlow.first()
            buildSummary(
                items = dao.getAllItems(),
                maintenance = dao.getAllMaintenanceRecords(),
                usage = dao.getAllUsageLogs(),
                filterNewItemsByTier = settings.dailyCostTierFilterEnabled,
            )
        }
        provideContent {
            val summaryFlow = remember {
                combine(
                    dao.observeItems(),
                    dao.observeAllMaintenanceRecords(),
                    dao.observeAllUsageLogs(),
                    settingsStore.settingsFlow,
                ) { items, maintenance, usage, settings ->
                    buildSummary(items, maintenance, usage, settings.dailyCostTierFilterEnabled)
                }
                    .flowOn(Dispatchers.Default)
                    .distinctUntilChanged()
            }
            val summary by summaryFlow.collectAsState(initial = initialSummary)
            AssetOverviewContent(summary = summary)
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
private fun AssetOverviewContent(summary: AssetSummary) {
    val bgColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1C1C1E))
    val dividerColor = ColorProvider(day = Color(0x14000000), night = Color(0x1FFFFFFF))
    val textPrimary = ColorProvider(day = Color(0xFF000000), night = Color(0xFFFFFFFF))
    val textSecondary = ColorProvider(day = Color(0xFF6C6C70), night = Color(0xFF8E8E93))

    val totalText = "¥${CostCalculator.formatYuanCompact(summary.totalSpentCents)}"
    val totalFontSize = when {
        totalText.length <= 8 -> 30.sp
        totalText.length <= 10 -> 26.sp
        else -> 22.sp
    }

    val dailyText = "¥${CostCalculator.formatYuanDoubleCompact(summary.activeDailyCostCents)}/天"
    val statusText = buildString {
        append("在役 ${summary.activeCount}")
        if (summary.soldCount > 0) append(" · 售出 ${summary.soldCount}")
        if (summary.retiredCount > 0) append(" · 退役 ${summary.retiredCount}")
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(bgColor)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 18.dp, vertical = 16.dp),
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
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "Stow",
                style = TextStyle(
                    color = textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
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
            ),
            maxLines = 1,
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Swiss hairline divider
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
                text = "日均 ",
                style = TextStyle(
                    color = textSecondary,
                    fontSize = 12.sp,
                ),
                maxLines = 1,
            )
            Text(
                text = dailyText,
                style = TextStyle(
                    color = textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = statusText,
                style = TextStyle(
                    color = textSecondary,
                    fontSize = 11.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

class AssetOverviewWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AssetOverviewWidget()
}
