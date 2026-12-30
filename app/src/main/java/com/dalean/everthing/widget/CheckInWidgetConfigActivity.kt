package com.dalean.everthing.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.dalean.everthing.EverthingApplication
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.ui.components.EmptyPlaceholder
import com.dalean.everthing.ui.components.IosCard
import com.dalean.everthing.ui.components.IosGroupedDivider
import com.dalean.everthing.ui.components.ItemThumbnail
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingTheme
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CheckInWidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val app = application as EverthingApplication

        setContent {
            val settings by app.settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = com.dalean.everthing.data.preferences.UserSettings()
            )
            var countItems by remember { mutableStateOf<List<ItemEntity>>(emptyList()) }
            var loaded by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                countItems = withContext(Dispatchers.IO) {
                    app.database.dao().getAllItems().filter {
                        it.calcMode == CalcMode.BY_COUNT.name && it.status == ItemStatus.ACTIVE.name
                    }
                }
                loaded = true
            }

            EverthingTheme(
                themeMode = settings.themeMode,
                appSkin = settings.appSkin,
            ) {
                val palette = LocalEverthingPalette.current
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .vintagePaperBackground()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = EverthingDimens.ScreenHorizontalPadding),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "选择打卡物品",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                        )
                        TextButton(onClick = { finish() }) {
                            Text("取消", color = palette.textSecondary)
                        }
                    }

                    if (loaded && countItems.isEmpty()) {
                        EmptyPlaceholder(
                            title = "还没有按次计费物品",
                        )
                    } else {
                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            LazyColumn {
                                items(countItems, key = { it.id }) { item ->
                                    if (countItems.first().id != item.id) IosGroupedDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                WidgetPrefs.bindItem(this@CheckInWidgetConfigActivity, appWidgetId, item.id)
                                                lifecycleScope.launch {
                                                    runCatching {
                                                        val glanceId = GlanceAppWidgetManager(this@CheckInWidgetConfigActivity)
                                                            .getGlanceIdBy(appWidgetId)
                                                        CheckInWidget().update(this@CheckInWidgetConfigActivity, glanceId)
                                                    }
                                                    val resultValue = Intent().putExtra(
                                                        AppWidgetManager.EXTRA_APPWIDGET_ID,
                                                        appWidgetId,
                                                    )
                                                    setResult(RESULT_OK, resultValue)
                                                    WidgetUpdater.refreshAllAsync(applicationContext)
                                                    finish()
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ItemThumbnail(
                                            imageFile = app.repository.imageStorage.resolveImageFile(item.imagePath),
                                            iconKey = item.iconKey,
                                            size = 42.dp,
                                            cornerRadius = 10.dp,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = item.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary,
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
