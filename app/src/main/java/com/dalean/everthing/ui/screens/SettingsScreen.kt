package com.dalean.everthing.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import com.dalean.everthing.domain.classification.CategoryTaxonomy
import com.dalean.everthing.reminder.ReminderNotifier
import com.dalean.everthing.update.CheckUpdateResult
import com.dalean.everthing.update.GitHubUpdater
import com.dalean.everthing.update.InstallResult
import com.dalean.everthing.update.ReleaseInfo
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.R
import com.dalean.everthing.data.model.AppSkin
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ThemeMode
import com.dalean.everthing.ui.MainUiState
import com.dalean.everthing.ui.components.Haptics
import com.dalean.everthing.ui.components.LocalAppearanceTransition
import com.dalean.everthing.ui.components.IosCard
import com.dalean.everthing.ui.components.IosCardRole
import com.dalean.everthing.ui.components.IosConfirmSheet
import com.dalean.everthing.ui.components.IosFormInputRow
import com.dalean.everthing.ui.components.IosGroupedDivider
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.IosModalSheet
import com.dalean.everthing.ui.components.IosSectionHeader
import com.dalean.everthing.ui.components.IosSlidingSegmentedControl
import com.dalean.everthing.ui.components.IosSwitch
import com.dalean.everthing.ui.components.IosValueRow
import com.dalean.everthing.ui.components.LocalIosSheetDismiss
import com.dalean.everthing.ui.components.RowAccessory
import com.dalean.everthing.ui.components.SegmentedItem
import com.dalean.everthing.ui.components.StatusBarFadeOverlay
import com.dalean.everthing.ui.components.ToastTone
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import com.dalean.everthing.ui.theme.iosPressScale

private val CooldownPresets = listOf(3, 7, 14, 30)

private sealed interface CategoryManageStep {
    data object List : CategoryManageStep
    data class Edit(val existing: CategoryEntity?) : CategoryManageStep
}

private sealed interface UpdateCheckInlineState {
    data object Idle : UpdateCheckInlineState
    data object Checking : UpdateCheckInlineState
    data object UpToDate : UpdateCheckInlineState
    data class Failed(val reason: String) : UpdateCheckInlineState
}

@Composable
fun SettingsScreen(
    state: MainUiState,
    bottomPadding: Dp,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAppSkin: (AppSkin) -> Unit = {},
    onSetCooldownDays: (Int) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onSetDailyCostTierFilterEnabled: (Boolean) -> Unit,
    onShowMessage: (String, ToastTone) -> Unit = { _, _ -> },
    onAddCategory: (String, String, String?) -> Unit,
    onUpdateCategory: (CategoryEntity, Map<String, String>) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onReorderCategories: (List<Long>) -> Unit = {},
    onMigrateAndDeleteCategory: (CategoryEntity, Long) -> Unit = { _, _ -> },
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val palette = LocalEverthingPalette.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var showCooldownSheet by remember { mutableStateOf(false) }
    var showCategoryManageSheet by remember { mutableStateOf(false) }
    var showDailyCostTierRuleSheet by remember { mutableStateOf(false) }
    var pendingDeleteCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var pendingMigrateCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var hasNotificationPermission by remember {
        mutableStateOf(ReminderNotifier.hasNotificationPermission(context))
    }
    var pendingEnableAfterSettings by remember { mutableStateOf(false) }
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0.0" }
    }
    var updateCheckState by remember { mutableStateOf<UpdateCheckInlineState>(UpdateCheckInlineState.Idle) }
    var lastUpdateCheckFailureReason by remember { mutableStateOf("") }
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloadingApk by remember { mutableStateOf(false) }
    val downloadProgressState = remember { mutableFloatStateOf(0f) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var pendingInstallAfterPermission by remember { mutableStateOf(false) }

    LaunchedEffect(updateCheckState) {
        if (updateCheckState == UpdateCheckInlineState.UpToDate) {
            delay(3200L)
            updateCheckState = UpdateCheckInlineState.Idle
        }
    }

    fun triggerApkInstall(file: File) {
        when (val result = GitHubUpdater.installApk(context, file)) {
            InstallResult.Started -> Unit
            InstallResult.NeedUnknownSourcesPermission -> {
                pendingInstallAfterPermission = true
                onShowMessage("请允许安装未知来源应用，返回后将自动安装", ToastTone.INFO)
                GitHubUpdater.openUnknownSourcesSettings(context)
            }
            is InstallResult.Error -> {
                onShowMessage(result.message, ToastTone.ERROR)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = ReminderNotifier.hasNotificationPermission(context)
                hasNotificationPermission = nowGranted
                if (pendingEnableAfterSettings) {
                    pendingEnableAfterSettings = false
                    if (nowGranted) {
                        onSetRemindersEnabled(true)
                        scope.launch {
                            runCatching {
                                ReminderNotifier.checkAndNotify(context, requireEnabledSetting = false)
                            }
                        }
                    }
                }
                if (pendingInstallAfterPermission) {
                    pendingInstallAfterPermission = false
                    val apk = downloadedApkFile
                    if (apk != null && apk.exists() && context.packageManager.canRequestPackageInstalls()) {
                        triggerApkInstall(apk)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val fullyEnabled = ReminderNotifier.hasNotificationPermission(context)
        hasNotificationPermission = fullyEnabled
        when {
            granted && fullyEnabled -> {
                onSetRemindersEnabled(true)
                scope.launch {
                    runCatching {
                        ReminderNotifier.checkAndNotify(context, requireEnabledSetting = false)
                    }
                }
            }
            granted && !fullyEnabled -> {
                pendingEnableAfterSettings = true
                onShowMessage("系统通知总开关未打开，请在设置中开启", ToastTone.INFO)
                ReminderNotifier.openNotificationSettings(context)
            }
            else -> {
                onSetRemindersEnabled(false)
                val activity = context.findActivity()
                val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.POST_NOTIFICATIONS,
                    )
                if (!canAskAgain) {
                    pendingEnableAfterSettings = true
                    onShowMessage("请在系统设置中允许通知权限", ToastTone.INFO)
                    ReminderNotifier.openNotificationSettings(context)
                } else {
                    onShowMessage("未授予通知权限，无法开启提醒", ToastTone.ERROR)
                }
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
        // 外观（卡片化容器：界面风格预览卡 + 颜色模式滑块）
        item(key = "appearance") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 12.dp),
            ) {
                SettingsSection(title = "外观") {
                    AppearanceSectionCard(
                        selectedSkin = state.settings.appSkin,
                        selectedThemeMode = state.settings.themeMode,
                        onSelectSkin = onSetAppSkin,
                        onSelectThemeMode = onSetThemeMode,
                    )
                }
            }
        }

        // 通用（心愿冷静期 + 分类管理二级入口）
        item(key = "general") {
            SettingsSection(title = "通用") {
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = EverthingDimens.ItemCardRadius,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    IosValueRow(
                        label = "心愿冷静期",
                        value = "${state.settings.defaultCooldownDays} 天",
                        accessory = RowAccessory.PICKER,
                        onClick = { showCooldownSheet = true },
                    )
                    IosGroupedDivider()
                    IosValueRow(
                        label = "分类管理",
                        value = "${state.categories.size} 个",
                        accessory = RowAccessory.CHEVRON,
                        onClick = { showCategoryManageSheet = true },
                    )
                    IosGroupedDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "质保与闲置提醒",
                            fontSize = 15.sp,
                            color = palette.textPrimary,
                        )
                        val effectivelyOn = state.settings.remindersEnabled && hasNotificationPermission
                        IosSwitch(
                            checked = effectivelyOn,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    val hasRuntimePerm = ReminderNotifier.hasRuntimeNotificationPermission(context)
                                    val fullyEnabled = ReminderNotifier.hasNotificationPermission(context)
                                    hasNotificationPermission = fullyEnabled
                                    when {
                                        fullyEnabled -> {
                                            onSetRemindersEnabled(true)
                                            scope.launch {
                                                runCatching {
                                                    ReminderNotifier.checkAndNotify(context, requireEnabledSetting = false)
                                                }
                                            }
                                        }
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasRuntimePerm -> {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        else -> {
                                            pendingEnableAfterSettings = true
                                            onShowMessage("请在系统设置中开启通知权限", ToastTone.INFO)
                                            ReminderNotifier.openNotificationSettings(context)
                                        }
                                    }
                                } else {
                                    onSetRemindersEnabled(false)
                                }
                            },
                        )
                    }
                    IosGroupedDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { showDailyCostTierRuleSheet = true },
                            ) {
                                Text(
                                    text = "新购物品延后计入日成本",
                                    fontSize = 15.sp,
                                    color = palette.textPrimary,
                                )
                                Icon(
                                    imageVector = IosIcons.Info,
                                    contentDescription = "查看延后计入规则",
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = "未满对应天数的新购物品暂不计入顶部总日均",
                                fontSize = 12.sp,
                                color = palette.textTertiary,
                            )
                        }
                        IosSwitch(
                            checked = state.settings.dailyCostTierFilterEnabled,
                            onCheckedChange = onSetDailyCostTierFilterEnabled,
                        )
                    }
                }
            }
        }

        // 数据（备份与恢复）
        item(key = "data") {
            SettingsSection(title = "数据") {
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = EverthingDimens.ItemCardRadius,
                    contentPadding = PaddingValues(0.dp),
                    role = IosCardRole.GROUPED,
                ) {
                    IosValueRow(
                        label = "导出备份",
                        value = "ZIP 备份文件",
                        accessory = RowAccessory.CHEVRON,
                        onClick = onExportBackupClick,
                    )
                    IosGroupedDivider()
                    IosValueRow(
                        label = "导入恢复",
                        value = "",
                        accessory = RowAccessory.CHEVRON,
                        onClick = onImportBackupClick,
                    )
                }
                Text(
                    text = "备份为 ZIP 压缩包，包含物品、心愿与图片",
                    fontSize = 12.sp,
                    color = palette.textTertiary,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
            }
        }

        // 关于（版本信息与检查更新分层）
        item(key = "about") {
            SettingsSection(title = "关于") {
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = EverthingDimens.ItemCardRadius,
                    contentPadding = PaddingValues(0.dp),
                    role = IosCardRole.GROUPED,
                ) {
                    IosValueRow(
                        label = "当前版本",
                        value = "v$versionName",
                        accessory = RowAccessory.NONE,
                    )
                    IosGroupedDivider()
                    val isChecking = updateCheckState == UpdateCheckInlineState.Checking
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable(enabled = !isChecking) {
                                updateCheckState = UpdateCheckInlineState.Checking
                                scope.launch {
                                    when (val result = GitHubUpdater.checkLatestRelease(versionName)) {
                                        is CheckUpdateResult.UpdateAvailable -> {
                                            downloadedApkFile = null
                                            downloadProgressState.floatValue = 0f
                                            availableRelease = result.release
                                            updateCheckState = UpdateCheckInlineState.Idle
                                        }
                                        is CheckUpdateResult.UpToDate -> {
                                            Haptics.success(view)
                                            updateCheckState = UpdateCheckInlineState.UpToDate
                                        }
                                        is CheckUpdateResult.Error -> {
                                            lastUpdateCheckFailureReason = result.message
                                            updateCheckState = UpdateCheckInlineState.Failed(result.message)
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "检查更新",
                                fontSize = 15.sp,
                                color = palette.textPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                            AnimatedContent(
                                targetState = updateCheckState,
                                transitionSpec = {
                                    (fadeIn(EverthingMotion.effectsTween(200)) +
                                        scaleIn(EverthingMotion.effectsTween(200), initialScale = 0.94f)) togetherWith
                                        (fadeOut(EverthingMotion.effectsTween(140)) +
                                            scaleOut(EverthingMotion.effectsTween(140), targetScale = 0.96f))
                                },
                                label = "updateCheckInlineStatus",
                            ) { status ->
                                when (status) {
                                    UpdateCheckInlineState.Idle -> {
                                        Icon(
                                            imageVector = IosIcons.ChevronRight,
                                            contentDescription = null,
                                            tint = palette.textTertiary.copy(alpha = 0.72f),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    UpdateCheckInlineState.Checking -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 1.6.dp,
                                                color = palette.textTertiary,
                                            )
                                            Text(
                                                text = "检查中",
                                                fontSize = 14.sp,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    UpdateCheckInlineState.UpToDate -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = IosIcons.CheckCircle,
                                                contentDescription = null,
                                                tint = palette.green,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "已是最新",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.green,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    is UpdateCheckInlineState.Failed -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = IosIcons.WarningCircle,
                                                contentDescription = null,
                                                tint = palette.red,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = "重试",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.red,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = updateCheckState is UpdateCheckInlineState.Failed,
                            enter = expandVertically(EverthingMotion.effectsTween(200)) +
                                fadeIn(EverthingMotion.effectsTween(200)),
                            exit = shrinkVertically(EverthingMotion.effectsTween(150)) +
                                fadeOut(EverthingMotion.effectsTween(120)),
                        ) {
                            val reason = (updateCheckState as? UpdateCheckInlineState.Failed)?.reason
                                ?: lastUpdateCheckFailureReason
                            Text(
                                text = "检查失败：$reason",
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = palette.red,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "footer") {
            Text(
                text = "Stow",
                fontSize = 12.sp,
                color = palette.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
        }

        StatusBarFadeOverlay(modifier = Modifier.align(Alignment.TopCenter))
    }

    if (showCooldownSheet) {
        CooldownDaysSheet(
            currentDays = state.settings.defaultCooldownDays,
            onDismiss = { showCooldownSheet = false },
            onSave = { days ->
                onSetCooldownDays(days)
                showCooldownSheet = false
            },
        )
    }

    if (showDailyCostTierRuleSheet) {
        DailyCostTierRuleSheet(
            onDismiss = { showDailyCostTierRuleSheet = false },
        )
    }

    if (showCategoryManageSheet) {
        CategoryManageSheet(
            categories = state.categories,
            usageCounts = state.categoryUsageCounts,
            onDismiss = { showCategoryManageSheet = false },
            onAddCategory = { name, subcategories -> onAddCategory(name, "", subcategories) },
            onUpdateCategory = onUpdateCategory,
            onReorderCategories = onReorderCategories,
            onRequestDelete = { cat ->
                val count = state.categoryUsageCounts[cat.id] ?: 0
                if (count > 0 && state.categories.size > 1) {
                    pendingMigrateCategory = cat
                } else {
                    pendingDeleteCategory = cat
                }
            },
        )
    }

    pendingDeleteCategory?.let { cat ->
        IosConfirmSheet(
            title = "删除分类「${cat.name}」？",
            confirmText = "删除",
            isDestructive = true,
            onConfirm = { onDeleteCategory(cat) },
            onDismiss = { pendingDeleteCategory = null },
        )
    }

    pendingMigrateCategory?.let { cat ->
        val count = state.categoryUsageCounts[cat.id] ?: 0
        val targetCandidates = state.categories.filter { it.id != cat.id }
        CategoryMigrateDeleteSheet(
            fromCategory = cat,
            recordCount = count,
            targetCandidates = targetCandidates,
            onConfirm = { targetId ->
                onMigrateAndDeleteCategory(cat, targetId)
                pendingMigrateCategory = null
            },
            onDismiss = { pendingMigrateCategory = null },
        )
    }

    availableRelease?.let { release ->
        UpdateReleaseSheet(
            currentVersion = versionName,
            release = release,
            downloading = downloadingApk,
            progressProvider = { downloadProgressState.floatValue },
            downloadedFile = downloadedApkFile,
            onDownloadAndInstall = {
                val existing = downloadedApkFile
                if (existing != null && existing.exists()) {
                    triggerApkInstall(existing)
                    return@UpdateReleaseSheet
                }
                if (downloadingApk) return@UpdateReleaseSheet
                downloadingApk = true
                downloadProgressState.floatValue = 0f
                downloadJob = scope.launch {
                    try {
                        val apkFile = GitHubUpdater.downloadApk(
                            context = context,
                            release = release,
                            onProgress = { p ->
                                if (p >= downloadProgressState.floatValue) {
                                    downloadProgressState.floatValue = p
                                }
                            },
                        )
                        downloadedApkFile = apkFile
                        downloadingApk = false
                        triggerApkInstall(apkFile)
                    } catch (_: CancellationException) {
                        downloadingApk = false
                        downloadProgressState.floatValue = 0f
                    } catch (e: Exception) {
                        downloadingApk = false
                        onShowMessage("下载失败：${GitHubUpdater.formatExceptionError(e)}", ToastTone.ERROR)
                    }
                }
            },
            onCancelDownload = {
                downloadJob?.cancel()
                downloadJob = null
                downloadingApk = false
                downloadProgressState.floatValue = 0f
            },
            onOpenInBrowser = {
                GitHubUpdater.openReleaseInBrowser(context, release.htmlUrl)
            },
            onDismiss = {
                downloadJob?.cancel()
                downloadJob = null
                downloadingApk = false
                availableRelease = null
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IosSectionHeader(title = title)
        content()
    }
}

@Composable
private fun AppearanceSectionCard(
    selectedSkin: AppSkin,
    selectedThemeMode: ThemeMode,
    onSelectSkin: (AppSkin) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val appearanceTransition = LocalAppearanceTransition.current
    val systemIsDark = isSystemInDarkTheme()
    val modes = ThemeMode.entries
    val modeItems = remember {
        modes.map { mode ->
            SegmentedItem(
                label = mode.label,
                icon = when (mode) {
                    ThemeMode.SYSTEM -> IosIcons.ThemeSystem
                    ThemeMode.LIGHT -> IosIcons.ThemeLight
                    ThemeMode.DARK -> IosIcons.ThemeDark
                },
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Card 1: 界面风格预览卡
        IosCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = EverthingDimens.ItemCardRadius,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            role = IosCardRole.GROUPED,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "界面风格",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(start = 2.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppSkin.entries.forEach { skin ->
                        SkinPreviewCard(
                            skin = skin,
                            isSelected = skin == selectedSkin,
                            isDarkPreview = palette.isDark,
                            onClick = {
                                if (skin != selectedSkin) {
                                    if (appearanceTransition != null) {
                                        appearanceTransition.trigger { onSelectSkin(skin) }
                                    } else {
                                        onSelectSkin(skin)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Card 2: 颜色模式独立成组
        IosCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = EverthingDimens.ItemCardRadius,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            role = IosCardRole.GROUPED,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "颜色模式",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(start = 2.dp),
                )
                IosSlidingSegmentedControl(
                    segmentedItems = modeItems,
                    selectedIndex = modes.indexOf(selectedThemeMode).coerceAtLeast(0),
                    onSelect = { idx ->
                        val targetMode = modes[idx]
                        if (targetMode != selectedThemeMode) {
                            val currentIsDark = when (selectedThemeMode) {
                                ThemeMode.SYSTEM -> systemIsDark
                                ThemeMode.LIGHT -> false
                                ThemeMode.DARK -> true
                            }
                            val targetIsDark = when (targetMode) {
                                ThemeMode.SYSTEM -> systemIsDark
                                ThemeMode.LIGHT -> false
                                ThemeMode.DARK -> true
                            }
                            if (appearanceTransition != null && currentIsDark != targetIsDark) {
                                appearanceTransition.trigger { onSelectThemeMode(targetMode) }
                            } else {
                                onSelectThemeMode(targetMode)
                            }
                        }
                    },
                    height = 40.dp,
                )
            }
        }
    }
}

@Composable
private fun SkinPreviewCard(
    skin: AppSkin,
    isSelected: Boolean,
    isDarkPreview: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(if (palette.isVintage) 10.dp else 14.dp)
    val accentColor = if (palette.isVintage) palette.stampAccent else palette.accent
    val checkTint = if (palette.isVintage) Color(0xFFFAF6EC) else palette.onAccent

    // Bind directly to current palette colors (no animateColorAsState lag) so light/dark switches
    // stay frame-synced with the surrounding card without leaving a white flash behind labels.
    val borderColor = if (isSelected) accentColor else palette.hairline
    val labelBgColor = if (isSelected) palette.card else palette.secondaryContainer.copy(alpha = 0.28f)

    Column(
        modifier = modifier
            .iosPressScale(interactionSource = interactionSource, pressedScale = 0.97f)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
            .clip(cardShape)
            .border(
                width = if (isSelected) 1.5.dp else 0.75.dp,
                color = borderColor,
                shape = cardShape,
            )
            .background(labelBgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                if (!isSelected) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            },
    ) {
        SkinPreviewArtwork(
            skin = skin,
            isDark = isDarkPreview,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
        )
        HorizontalDivider(
            thickness = 0.5.dp,
            color = palette.hairline,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = skin.label,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) palette.textPrimary else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = IosIcons.Check,
                        contentDescription = null,
                        tint = checkTint,
                        modifier = Modifier.size(10.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .border(1.dp, palette.textTertiary.copy(alpha = 0.45f), CircleShape),
                )
            }
        }
    }
}

@Composable
private fun SkinPreviewArtwork(
    skin: AppSkin,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val isVintage = skin == AppSkin.VINTAGE_STAMP
    val bgColor = when {
        isVintage && isDark -> Color(0xFF181715)
        isVintage -> Color(0xFFF2ECE0)
        isDark -> Color(0xFF0E0E10)
        else -> Color(0xFFF0F1F5)
    }
    val cardColor = when {
        isVintage && isDark -> Color(0xFF25221E)
        isVintage -> Color(0xFFFCFBF7)
        isDark -> Color(0xFF1E1E21)
        else -> Color(0xFFFFFFFF)
    }
    val borderColor = when {
        isVintage && isDark -> Color(0xFF6B6257)
        isVintage -> Color(0xFFB5A896)
        isDark -> Color(0xFF333338)
        else -> Color(0xFFE0E2E8)
    }
    val primaryBar = when {
        isVintage && isDark -> Color(0xFFD8D1C6)
        isVintage -> Color(0xFF475A66)
        isDark -> Color(0xFFE5E5EA)
        else -> Color(0xFF2C2C2E)
    }
    val secondaryBar = when {
        isVintage && isDark -> Color(0xFF6E675E)
        isVintage -> Color(0xFFC8BFB0)
        isDark -> Color(0xFF4A4A4F)
        else -> Color(0xFFD2D5DC)
    }
    val terracottaBand = if (isDark) Color(0xFF864E48) else Color(0xFF8C534E)
    val sageBand = if (isDark) Color(0xFF476356) else Color(0xFF4C665B)
    val postmarkInk = if (isDark) Color(0xFF9C8D7A) else Color(0xFF9B8874)

    Box(
        modifier = modifier
            .background(bgColor)
            .semantics {
                contentDescription = "${skin.label}预览"
            }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val padX = w * 0.16f
                val padY = h * 0.13f
                val contentW = w - padX * 2f
                val heroH = h * 0.25f
                val gap = h * 0.08f
                val gridTop = padY + heroH + gap
                val gridH = (h - gridTop - padY).coerceAtLeast(16f)
                val colGap = w * 0.055f
                val cardW = (contentW - colGap) / 2f

                val stroke09 = Stroke(width = 0.9.dp.toPx())
                val stroke05 = Stroke(width = 0.5.dp.toPx())
                val stroke07 = Stroke(width = 0.7.dp.toPx())
                val stroke055 = Stroke(width = 0.55.dp.toPx())
                val stroke06 = Stroke(width = 0.6.dp.toPx())
                val perfStroke = Stroke(
                    width = 0.9.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.2.dp.toPx(), 1.8.dp.toPx()), 0f),
                )
                val cr1 = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                val cr15 = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                val cr2 = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                val cr3 = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                val cr4 = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val cr6 = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                val innerPad = 2.dp.toPx()
                val frameInset = 3.dp.toPx()
                val bands = listOf(terracottaBand, sageBand)

                onDrawBehind {
                    if (isVintage) {
                        drawRoundRect(
                            color = cardColor,
                            topLeft = Offset(padX, padY),
                            size = Size(contentW, heroH),
                            cornerRadius = cr3,
                        )
                        drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(padX, padY),
                            size = Size(contentW, heroH),
                            cornerRadius = cr3,
                            style = stroke09,
                        )
                        drawRoundRect(
                            color = borderColor.copy(alpha = 0.45f),
                            topLeft = Offset(padX + innerPad, padY + innerPad),
                            size = Size(contentW - innerPad * 2f, heroH - innerPad * 2f),
                            cornerRadius = cr15,
                            style = stroke05,
                        )
                        drawRoundRect(
                            color = primaryBar,
                            topLeft = Offset(padX + 6.dp.toPx(), padY + heroH * 0.28f),
                            size = Size(contentW * 0.34f, 3.dp.toPx()),
                            cornerRadius = cr2,
                        )
                        drawRoundRect(
                            color = secondaryBar,
                            topLeft = Offset(padX + 6.dp.toPx(), padY + heroH * 0.62f),
                            size = Size(contentW * 0.48f, 2.2.dp.toPx()),
                            cornerRadius = cr2,
                        )
                        val pmR = heroH * 0.30f
                        val pmCx = padX + contentW - pmR - 6.dp.toPx()
                        val pmCy = padY + heroH * 0.5f
                        drawCircle(
                            color = postmarkInk.copy(alpha = 0.55f),
                            radius = pmR,
                            center = Offset(pmCx, pmCy),
                            style = stroke07,
                        )
                        drawCircle(
                            color = terracottaBand.copy(alpha = 0.75f),
                            radius = pmR * 0.45f,
                            center = Offset(pmCx, pmCy),
                        )

                        bands.forEachIndexed { idx, ribbonColor ->
                            val x = padX + idx * (cardW + colGap)
                            drawRect(
                                color = cardColor,
                                topLeft = Offset(x, gridTop),
                                size = Size(cardW, gridH),
                            )
                            drawRect(
                                color = borderColor.copy(alpha = 0.75f),
                                topLeft = Offset(x, gridTop),
                                size = Size(cardW, gridH),
                                style = perfStroke,
                            )
                            drawRect(
                                color = borderColor.copy(alpha = 0.45f),
                                topLeft = Offset(x + frameInset, gridTop + frameInset),
                                size = Size(cardW - frameInset * 2f, gridH - frameInset * 2f - 4.dp.toPx()),
                                style = stroke055,
                            )
                            drawCircle(
                                color = postmarkInk.copy(alpha = 0.42f),
                                radius = 2.6.dp.toPx(),
                                center = Offset(x + 7.dp.toPx(), gridTop + 7.dp.toPx()),
                                style = stroke06,
                            )
                            drawRoundRect(
                                color = secondaryBar.copy(alpha = 0.7f),
                                topLeft = Offset(x + cardW * 0.30f, gridTop + gridH * 0.24f),
                                size = Size(cardW * 0.40f, gridH * 0.34f),
                                cornerRadius = cr2,
                            )
                            drawRoundRect(
                                color = ribbonColor,
                                topLeft = Offset(x + cardW * 0.18f, gridTop + gridH - 8.dp.toPx()),
                                size = Size(cardW * 0.64f, 5.dp.toPx()),
                                cornerRadius = cr1,
                            )
                        }
                    } else {
                        drawRoundRect(
                            color = cardColor,
                            topLeft = Offset(padX, padY),
                            size = Size(contentW, heroH),
                            cornerRadius = cr6,
                        )
                        drawRoundRect(
                            color = borderColor.copy(alpha = 0.6f),
                            topLeft = Offset(padX, padY),
                            size = Size(contentW, heroH),
                            cornerRadius = cr6,
                            style = stroke06,
                        )
                        drawRoundRect(
                            color = primaryBar,
                            topLeft = Offset(padX + 6.dp.toPx(), padY + heroH * 0.28f),
                            size = Size(contentW * 0.36f, 3.2.dp.toPx()),
                            cornerRadius = cr2,
                        )
                        drawRoundRect(
                            color = secondaryBar,
                            topLeft = Offset(padX + 6.dp.toPx(), padY + heroH * 0.64f),
                            size = Size(contentW * 0.56f, 2.4.dp.toPx()),
                            cornerRadius = cr2,
                        )
                        drawCircle(
                            color = secondaryBar,
                            radius = 3.dp.toPx(),
                            center = Offset(padX + contentW - 8.dp.toPx(), padY + heroH * 0.42f),
                        )

                        repeat(2) { idx ->
                            val x = padX + idx * (cardW + colGap)
                            drawRoundRect(
                                color = cardColor,
                                topLeft = Offset(x, gridTop),
                                size = Size(cardW, gridH),
                                cornerRadius = cr6,
                            )
                            drawRoundRect(
                                color = borderColor.copy(alpha = 0.6f),
                                topLeft = Offset(x, gridTop),
                                size = Size(cardW, gridH),
                                cornerRadius = cr6,
                                style = stroke06,
                            )
                            drawRoundRect(
                                color = secondaryBar.copy(alpha = 0.75f),
                                topLeft = Offset(x + 5.dp.toPx(), gridTop + 5.dp.toPx()),
                                size = Size(cardW * 0.28f, 2.4.dp.toPx()),
                                cornerRadius = cr15,
                            )
                            drawRoundRect(
                                color = secondaryBar.copy(alpha = 0.55f),
                                topLeft = Offset(x + cardW * 0.30f, gridTop + gridH * 0.28f),
                                size = Size(cardW * 0.40f, gridH * 0.32f),
                                cornerRadius = cr4,
                            )
                            drawRoundRect(
                                color = primaryBar.copy(alpha = 0.80f),
                                topLeft = Offset(x + cardW * 0.24f, gridTop + gridH - 8.dp.toPx()),
                                size = Size(cardW * 0.52f, 3.dp.toPx()),
                                cornerRadius = cr15,
                            )
                        }
                    }
                }
            },
    )
}

@Composable
private fun CooldownDaysSheet(
    currentDays: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val isInitiallyCustom = currentDays !in CooldownPresets
    val initialText = remember(currentDays) { if (isInitiallyCustom) currentDays.toString() else "" }
    var customMode by remember(currentDays) { mutableStateOf(isInitiallyCustom) }
    var text by remember(currentDays) { mutableStateOf(initialText) }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = !(customMode && text.trim() != initialText),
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
                text = "心愿冷静期",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            Spacer(Modifier.height(14.dp))

            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = EverthingDimens.ItemCardRadius,
                contentPadding = PaddingValues(0.dp),
            ) {
                CooldownPresets.forEachIndexed { idx, preset ->
                    if (idx > 0) IosGroupedDivider()
                    val selected = !customMode && currentDays == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                dismissAnd { onSave(preset) }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "$preset 天",
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = palette.textPrimary,
                        )
                        if (selected) {
                            Icon(
                                imageVector = IosIcons.Check,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                IosGroupedDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { customMode = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "自定义",
                        fontSize = 15.sp,
                        fontWeight = if (customMode) FontWeight.SemiBold else FontWeight.Normal,
                        color = palette.textPrimary,
                    )
                    if (customMode) {
                        Icon(
                            imageVector = IosIcons.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = customMode,
                enter = EverthingMotion.expandVertical(isVintage = palette.isVintage),
                exit = EverthingMotion.shrinkVertical(isVintage = palette.isVintage),
            ) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    IosCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = EverthingDimens.ItemCardRadius,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        IosFormInputRow(
                            label = "天数",
                            value = text,
                            onValueChange = { text = it.filter { c -> c.isDigit() } },
                            placeholder = "1 - 365",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val days = text.toIntOrNull()?.coerceIn(1, 365) ?: return@Button
                            dismissAnd { onSave(days) }
                        },
                        enabled = text.toIntOrNull() in 1..365,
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
        }
    }
}

private data class EditableSubcategory(
    val uid: Int,
    val originalName: String?,
    val text: String,
)

@Composable
private fun CategoryManageSheet(
    categories: List<CategoryEntity>,
    usageCounts: Map<Long, Int>,
    onDismiss: () -> Unit,
    onAddCategory: (String, String?) -> Unit,
    onUpdateCategory: (CategoryEntity, Map<String, String>) -> Unit,
    onReorderCategories: (List<Long>) -> Unit,
    onRequestDelete: (CategoryEntity) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var step by remember { mutableStateOf<CategoryManageStep>(CategoryManageStep.List) }
    var hasUnsavedEdit by remember { mutableStateOf(false) }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = !hasUnsavedEdit,
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = { EverthingMotion.sheetStepTransition(forward = targetState is CategoryManageStep.Edit) },
            label = "category_manage_step",
        ) { currentStep ->
            when (currentStep) {
                CategoryManageStep.List -> {
                    var localCategories by remember { mutableStateOf(categories) }
                    var isManaging by remember { mutableStateOf(false) }
                    var draggingId by remember { mutableStateOf<Long?>(null) }
                    var dragOffsetY by remember { mutableFloatStateOf(0f) }
                    val rowHeights = remember { mutableStateMapOf<Long, Int>() }
                    val latestReorder by rememberUpdatedState(onReorderCategories)
                    val latestCategories by rememberUpdatedState(categories)

                    LaunchedEffect(categories) {
                        if (draggingId == null) {
                            localCategories = categories
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "分类管理",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = if (isManaging) "长按拖动排序，点击右侧删除" else "轻点编辑名称与细分类",
                                    fontSize = 12.sp,
                                    color = palette.textTertiary,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isManaging) palette.accent else palette.secondaryContainer)
                                        .clickable {
                                            isManaging = !isManaging
                                            if (!isManaging) {
                                                draggingId = null
                                                dragOffsetY = 0f
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = if (isManaging) "完成" else "管理",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isManaging) palette.onAccent else palette.textPrimary,
                                    )
                                }
                                if (!isManaging) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(palette.secondaryContainer)
                                            .clickable { step = CategoryManageStep.Edit(null) }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = IosIcons.Add,
                                            contentDescription = null,
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "新增",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary,
                                        )
                                    }
                                }
                            }
                        }

                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = EverthingDimens.ItemCardRadius,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp),
                                userScrollEnabled = draggingId == null,
                            ) {
                                itemsIndexed(
                                    items = localCategories,
                                    key = { _, cat -> cat.id },
                                ) { idx, cat ->
                                    val count = usageCounts[cat.id] ?: 0
                                    val isDragging = draggingId == cat.id
                                    val liftScaleState = animateFloatAsState(
                                        targetValue = if (isDragging) 1.02f else 1f,
                                        animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
                                        label = "catDragScale",
                                    )
                                    val liftElevationState = animateDpAsState(
                                        targetValue = if (isDragging) 6.dp else 0.dp,
                                        animationSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
                                        label = "catDragElev",
                                    )
                                    val placementMod = if (isDragging) {
                                        Modifier
                                    } else {
                                        Modifier.animateItem(
                                            placementSpec = EverthingMotion.snappySpring(isVintage = palette.isVintage),
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(placementMod)
                                            .zIndex(if (isDragging) 1f else 0f)
                                            .onSizeChanged { rowHeights[cat.id] = it.height }
                                            .graphicsLayer {
                                                val s = liftScaleState.value
                                                translationY = if (isDragging) dragOffsetY else 0f
                                                scaleX = s
                                                scaleY = s
                                                shadowElevation = liftElevationState.value.toPx()
                                            }
                                            .background(
                                                if (isDragging) palette.card else Color.Transparent,
                                            )
                                            .then(
                                                if (isManaging) {
                                                    Modifier.pointerInput(cat.id) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = {
                                                                draggingId = cat.id
                                                                dragOffsetY = 0f
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffsetY += dragAmount.y
                                                                val curIdx = localCategories.indexOfFirst { it.id == cat.id }
                                                                if (curIdx != -1) {
                                                                    val curH = (rowHeights[cat.id] ?: 132).coerceAtLeast(1)
                                                                    if (dragOffsetY > curH * 0.55f && curIdx < localCategories.lastIndex) {
                                                                        val nextId = localCategories[curIdx + 1].id
                                                                        val nextH = (rowHeights[nextId] ?: curH).coerceAtLeast(1)
                                                                        val updated = localCategories.toMutableList()
                                                                        val moved = updated.removeAt(curIdx)
                                                                        updated.add(curIdx + 1, moved)
                                                                        localCategories = updated
                                                                        dragOffsetY -= nextH
                                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    } else if (dragOffsetY < -curH * 0.55f && curIdx > 0) {
                                                                        val prevId = localCategories[curIdx - 1].id
                                                                        val prevH = (rowHeights[prevId] ?: curH).coerceAtLeast(1)
                                                                        val updated = localCategories.toMutableList()
                                                                        val moved = updated.removeAt(curIdx)
                                                                        updated.add(curIdx - 1, moved)
                                                                        localCategories = updated
                                                                        dragOffsetY += prevH
                                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    } else {
                                                                        if (curIdx == 0 && dragOffsetY < 0f) {
                                                                            dragOffsetY = dragOffsetY.coerceAtLeast(-24f)
                                                                        } else if (curIdx == localCategories.lastIndex && dragOffsetY > 0f) {
                                                                            dragOffsetY = dragOffsetY.coerceAtMost(24f)
                                                                        }
                                                                    }
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                val orderedIds = localCategories.map { it.id }
                                                                draggingId = null
                                                                dragOffsetY = 0f
                                                                if (orderedIds != latestCategories.map { it.id }) {
                                                                    latestReorder(orderedIds)
                                                                }
                                                            },
                                                            onDragCancel = {
                                                                draggingId = null
                                                                dragOffsetY = 0f
                                                                localCategories = latestCategories
                                                            },
                                                        )
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                    ) {
                                        if (idx > 0 && !isDragging) {
                                            IosGroupedDivider()
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = !isManaging && draggingId == null) {
                                                    step = CategoryManageStep.Edit(cat)
                                                }
                                                .padding(
                                                    start = if (isManaging) 12.dp else 16.dp,
                                                    end = if (isManaging) 8.dp else 14.dp,
                                                    top = 12.dp,
                                                    bottom = 12.dp,
                                                ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                if (isManaging) {
                                                    Icon(
                                                        imageVector = IosIcons.DragHandle,
                                                        contentDescription = "长按拖动排序",
                                                        tint = palette.textTertiary.copy(
                                                            alpha = if (isDragging) 0.9f else 0.55f,
                                                        ),
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                                Text(
                                                    text = cat.name,
                                                    fontSize = 15.sp,
                                                    fontWeight = if (isDragging) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                Text(
                                                    text = "$count 项",
                                                    fontSize = 12.sp,
                                                    color = if (count > 0) palette.textSecondary else palette.textTertiary,
                                                )
                                            }
                                            if (isManaging) {
                                                IconButton(
                                                    onClick = { onRequestDelete(cat) },
                                                    enabled = draggingId == null,
                                                    modifier = Modifier.size(34.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = IosIcons.Trash,
                                                        contentDescription = "删除",
                                                        tint = palette.red.copy(alpha = 0.82f),
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = IosIcons.ChevronRight,
                                                    contentDescription = null,
                                                    tint = palette.textTertiary.copy(alpha = 0.65f),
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

                is CategoryManageStep.Edit -> {
                    val existing = currentStep.existing
                    val initialName = existing?.name ?: ""
                    val initialSubs = remember(existing?.id, existing?.name, existing?.subcategories) {
                        if (existing != null) CategoryTaxonomy.presetsFor(existing) else emptyList()
                    }
                    var name by remember(existing?.id) { mutableStateOf(initialName) }
                    val subRows = remember(existing?.id) {
                        mutableStateListOf<EditableSubcategory>().apply {
                            initialSubs.forEachIndexed { idx, s ->
                                add(EditableSubcategory(uid = idx, originalName = s, text = s))
                            }
                        }
                    }
                    var nextUid by remember(existing?.id) { mutableIntStateOf(initialSubs.size) }
                    var focusTargetUid by remember(existing?.id) { mutableStateOf<Int?>(null) }
                    val editScrollState = rememberScrollState()
                    val editScope = rememberCoroutineScope()

                    val defaultPresetsForName = remember(name) {
                        CategoryTaxonomy.presetsFor(name.trim())
                    }
                    val cleanedCurrentSubs = subRows.map { it.text.trim() }.filter { it.isNotEmpty() }
                    val canSave = name.trim().isNotEmpty()
                    val showRestoreDefault = existing != null &&
                        defaultPresetsForName.isNotEmpty() &&
                        cleanedCurrentSubs != defaultPresetsForName

                    LaunchedEffect(name, cleanedCurrentSubs, initialName, initialSubs) {
                        hasUnsavedEdit = name.trim() != initialName.trim() || cleanedCurrentSubs != initialSubs
                    }
                    DisposableEffect(Unit) {
                        onDispose { hasUnsavedEdit = false }
                    }

                    fun saveAndBack() {
                        val trimmed = name.trim()
                        if (trimmed.isEmpty()) return
                        val finalSubs = mutableListOf<String>()
                        val seen = mutableSetOf<String>()
                        val renames = linkedMapOf<String, String>()
                        for (row in subRows) {
                            val clean = row.text.trim()
                            if (clean.isEmpty()) continue
                            if (row.originalName != null && row.originalName != clean) {
                                renames[row.originalName] = clean
                            }
                            if (seen.add(clean)) {
                                finalSubs.add(clean)
                            }
                        }
                        val defaults = CategoryTaxonomy.presetsFor(trimmed)
                        val encodedSubs: String? = if (finalSubs == defaults && defaults.isNotEmpty()) {
                            null
                        } else if (existing == null && finalSubs.isEmpty()) {
                            null
                        } else {
                            finalSubs.joinToString("\n")
                        }
                        if (existing == null) {
                            onAddCategory(trimmed, encodedSubs)
                        } else {
                            onUpdateCategory(
                                existing.copy(name = trimmed, subcategories = encodedSubs),
                                renames,
                            )
                        }
                        step = CategoryManageStep.List
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Classic iOS navigation bar: 返回 / 编辑分类 / 完成 (no stray < icon)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 34.dp),
                        ) {
                            Text(
                                text = "返回",
                                fontSize = 15.sp,
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { step = CategoryManageStep.List }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                            Text(
                                text = if (existing == null) "新增分类" else "编辑分类",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier.align(Alignment.Center),
                            )
                            Text(
                                text = "完成",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canSave) palette.accent else palette.textTertiary.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = canSave) { saveAndBack() }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 440.dp)
                                .verticalScroll(editScrollState),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // Section 1: Primary category name
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "大类名称",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                                IosCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = EverthingDimens.ItemCardRadius,
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (name.isEmpty()) {
                                            Text(
                                                text = "输入大类名称",
                                                fontSize = 15.5.sp,
                                                color = palette.textTertiary.copy(alpha = 0.72f),
                                            )
                                        }
                                        BasicTextField(
                                            value = name,
                                            onValueChange = { name = it.take(12) },
                                            singleLine = true,
                                            textStyle = LocalTextStyle.current.copy(
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.textPrimary,
                                            ),
                                            cursorBrush = SolidColor(palette.accent),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }

                            // Section 2: Subcategories grouped list with inline tap-to-rename (B2)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "细分类 · ${cleanedCurrentSubs.size}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textSecondary,
                                    )
                                    if (showRestoreDefault) {
                                        Text(
                                            text = "恢复默认",
                                            fontSize = 12.5.sp,
                                            color = palette.textTertiary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    subRows.clear()
                                                    defaultPresetsForName.forEach { defName ->
                                                        subRows.add(
                                                            EditableSubcategory(
                                                                uid = nextUid++,
                                                                originalName = if (defName in initialSubs) defName else null,
                                                                text = defName,
                                                            )
                                                        )
                                                    }
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                        )
                                    }
                                }

                                IosCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = EverthingDimens.ItemCardRadius,
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    subRows.forEachIndexed { idx, row ->
                                        key(row.uid) {
                                            if (idx > 0) IosGroupedDivider()
                                            val focusRequester = remember { FocusRequester() }
                                            LaunchedEffect(focusTargetUid) {
                                                if (focusTargetUid == row.uid) {
                                                    focusRequester.requestFocus()
                                                    focusTargetUid = null
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(vertical = 7.dp),
                                                    contentAlignment = Alignment.CenterStart,
                                                ) {
                                                    if (row.text.isEmpty()) {
                                                        Text(
                                                            text = "输入细分类名称",
                                                            fontSize = 15.sp,
                                                            color = palette.textTertiary.copy(alpha = 0.72f),
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = row.text,
                                                        onValueChange = { updatedText ->
                                                            val pos = subRows.indexOfFirst { it.uid == row.uid }
                                                            if (pos != -1) {
                                                                subRows[pos] = subRows[pos].copy(
                                                                    text = updatedText.replace("\n", "").take(12),
                                                                )
                                                            }
                                                        },
                                                        singleLine = true,
                                                        textStyle = LocalTextStyle.current.copy(
                                                            fontSize = 15.sp,
                                                            color = palette.textPrimary,
                                                        ),
                                                        cursorBrush = SolidColor(palette.accent),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .focusRequester(focusRequester),
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            val pos = subRows.indexOfFirst { it.uid == row.uid }
                                                            if (pos != -1) {
                                                                subRows.removeAt(pos)
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = IosIcons.Minus,
                                                        contentDescription = "移除细分类",
                                                        tint = palette.textTertiary.copy(alpha = 0.72f),
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (subRows.isNotEmpty()) {
                                        IosGroupedDivider()
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val createdUid = nextUid++
                                                subRows.add(
                                                    EditableSubcategory(
                                                        uid = createdUid,
                                                        originalName = null,
                                                        text = "",
                                                    )
                                                )
                                                focusTargetUid = createdUid
                                                editScope.launch {
                                                    delay(40)
                                                    editScrollState.animateScrollTo(editScrollState.maxValue)
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = IosIcons.Add,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "添加细分类",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.accent,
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
private fun CategoryMigrateDeleteSheet(
    fromCategory: CategoryEntity,
    recordCount: Int,
    targetCandidates: List<CategoryEntity>,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    var selectedTargetId by remember(fromCategory.id, targetCandidates) {
        mutableStateOf(
            targetCandidates.firstOrNull { it.name == "其他" }?.id
                ?: targetCandidates.firstOrNull()?.id
                ?: 0L
        )
    }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "迁移并删除「${fromCategory.name}」",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                Text(
                    text = "该分类下有 $recordCount 条记录，请选择迁移目标分类：",
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = EverthingDimens.ItemCardRadius,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    targetCandidates.forEachIndexed { idx, target ->
                        if (idx > 0) IosGroupedDivider()
                        val selected = target.id == selectedTargetId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTargetId = target.id }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = target.name,
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = palette.textPrimary,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = IosIcons.Check,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    if (selectedTargetId != 0L) {
                        dismissAnd { onConfirm(selectedTargetId) }
                    }
                },
                enabled = selectedTargetId != 0L,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.red,
                    contentColor = androidx.compose.ui.graphics.Color.White,
                ),
            ) {
                Text("迁移并删除", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun UpdateReleaseSheet(
    currentVersion: String,
    release: ReleaseInfo,
    downloading: Boolean,
    progressProvider: () -> Float,
    downloadedFile: File?,
    onDownloadAndInstall: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val sizeText = remember(release.apkSizeBytes) { GitHubUpdater.formatSize(release.apkSizeBytes) }
    val isReadyToInstall = downloadedFile != null && downloadedFile.exists()
    val badgeBg = if (palette.isVintage) palette.stampAccent.copy(alpha = 0.14f) else palette.greenTint
    val badgeFg = if (palette.isVintage) palette.stampAccent else palette.green
    val primaryBg = if (palette.isVintage) palette.stampAccent else palette.accent
    val primaryFg = if (palette.isVintage) Color(0xFFFAF6EC) else palette.onAccent
    val btnShape = RoundedCornerShape(if (palette.isVintage) 10.dp else 14.dp)

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = !downloading,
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
            // Header: title + version jump badge + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "发现新版本",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "v$currentVersion → v${release.versionName}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeFg,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier
                                .clip(RoundedCornerShape(if (palette.isVintage) 6.dp else 8.dp))
                                .background(badgeBg)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                        if (sizeText.isNotEmpty()) {
                            Text(
                                text = sizeText,
                                fontSize = 12.sp,
                                color = palette.textTertiary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }
                if (!downloading) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.secondaryContainer.copy(alpha = 0.7f))
                            .clickable { sheetDismiss?.invoke(onDismiss) ?: onDismiss() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = IosIcons.Close,
                            contentDescription = "关闭",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            // Formatted release notes card
            if (release.notes.isNotBlank()) {
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = EverthingDimens.SheetCardRadius,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "更新日志",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textTertiary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        ReleaseNotesMarkdown(
                            notes = release.notes,
                            versionName = release.versionName,
                        )
                    }
                }
            }

            // Smooth expandable download progress card (isolated recomposition, continuous spring)
            AnimatedVisibility(
                visible = downloading,
                enter = EverthingMotion.expandVertical(isVintage = palette.isVintage),
                exit = EverthingMotion.shrinkVertical(isVintage = palette.isVintage),
            ) {
                DownloadProgressCard(
                    progressProvider = progressProvider,
                    totalBytes = release.apkSizeBytes,
                    sizeText = sizeText,
                    barColor = primaryBg,
                )
            }

            // Action area
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (downloading) {
                    val cancelInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .iosPressScale(cancelInteraction, pressedScale = 0.98f)
                            .clip(btnShape)
                            .background(palette.secondaryContainer.copy(alpha = 0.72f))
                            .border(0.75.dp, palette.hairline, btnShape)
                            .clickable(
                                interactionSource = cancelInteraction,
                                indication = null,
                                onClick = onCancelDownload,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "取消下载",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary,
                        )
                    }
                } else {
                    if (release.apkDownloadUrl != null) {
                        val installInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .iosPressScale(installInteraction, pressedScale = 0.98f)
                                .clip(btnShape)
                                .background(primaryBg)
                                .clickable(
                                    interactionSource = installInteraction,
                                    indication = null,
                                    onClick = onDownloadAndInstall,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isReadyToInstall) "立即安装" else "下载并安装",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryFg,
                            )
                        }
                    }
                    TextButton(
                        onClick = onOpenInBrowser,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "在浏览器中查看",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadProgressCard(
    progressProvider: () -> Float,
    totalBytes: Long,
    sizeText: String,
    barColor: Color,
) {
    val palette = LocalEverthingPalette.current
    val rawProgress = progressProvider().coerceIn(0f, 1f)
    // Critically-damped spring preserves velocity across updates, eliminating tween restart jitter
    val smoothProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(
            dampingRatio = 1.0f,
            stiffness = 140f,
            visibilityThreshold = 0.0005f,
        ),
        label = "apkSmoothProgress",
    )
    val trackColor = palette.secondaryContainer

    IosCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = EverthingDimens.SheetCardRadius,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val downloadedLabel = if (totalBytes > 0L) {
                val doneBytes = (totalBytes * rawProgress).toLong()
                "正在下载 · ${GitHubUpdater.formatSize(doneBytes)} / $sizeText"
            } else {
                "正在下载安装包..."
            }
            Text(
                text = downloadedLabel,
                fontSize = 12.5.sp,
                color = palette.textSecondary,
                maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            Text(
                text = "${(rawProgress * 100).toInt()}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
        Spacer(Modifier.height(10.dp))
        // Pure Canvas capsule bar avoids Material3 LinearProgressIndicator gap/cap flicker
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = radius,
            )
            val fillWidth = (size.width * smoothProgress).coerceIn(0f, size.width)
            if (fillWidth > 0.5f) {
                drawRoundRect(
                    color = barColor,
                    size = Size(fillWidth.coerceAtLeast(size.height.coerceAtMost(size.width)), size.height),
                    cornerRadius = radius,
                )
            }
        }
    }
}

private sealed interface ReleaseNoteBlock {
    data class Heading(val text: String) : ReleaseNoteBlock
    data class Bullet(val text: String) : ReleaseNoteBlock
    data class Paragraph(val text: String) : ReleaseNoteBlock
}

@Composable
private fun ReleaseNotesMarkdown(
    notes: String,
    versionName: String,
) {
    val palette = LocalEverthingPalette.current
    val blocks = remember(notes, versionName) {
        val rawLines = notes.replace("\r\n", "\n").lines()
        val parsed = mutableListOf<ReleaseNoteBlock>()
        var skipSection = false
        for (raw in rawLines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("---")) continue
            when {
                line.startsWith("#") -> {
                    val heading = line.trimStart('#').trim()
                    // Hide GitHub web-only install instructions inside the in-app update dialog
                    if (heading.contains("安装说明") || heading.contains("下载说明")) {
                        skipSection = true
                        continue
                    }
                    skipSection = false
                    // Skip redundant top-level version title already displayed in sheet header
                    if (parsed.isEmpty() && heading.contains(versionName, ignoreCase = true)) {
                        continue
                    }
                    if (heading.isNotEmpty()) parsed.add(ReleaseNoteBlock.Heading(heading))
                }
                skipSection -> continue
                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                    val item = line.drop(2).trim()
                    if (item.isNotEmpty()) parsed.add(ReleaseNoteBlock.Bullet(item))
                }
                else -> parsed.add(ReleaseNoteBlock.Paragraph(line))
            }
        }
        parsed
    }

    val bulletDotColor = if (palette.isVintage) palette.stampAccent else palette.textTertiary

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        blocks.forEachIndexed { idx, block ->
            when (block) {
                is ReleaseNoteBlock.Heading -> {
                    if (idx > 0) Spacer(Modifier.height(4.dp))
                    Text(
                        text = parseInlineMarkdown(
                            text = block.text,
                            primaryColor = palette.textPrimary,
                            codeBg = palette.secondaryContainer,
                        ),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                }
                is ReleaseNoteBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(bulletDotColor),
                        )
                        Text(
                            text = parseInlineMarkdown(
                                text = block.text,
                                primaryColor = palette.textPrimary,
                                codeBg = palette.secondaryContainer,
                            ),
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is ReleaseNoteBlock.Paragraph -> {
                    Text(
                        text = parseInlineMarkdown(
                            text = block.text,
                            primaryColor = palette.textPrimary,
                            codeBg = palette.secondaryContainer,
                        ),
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = palette.textSecondary,
                    )
                }
            }
        }
    }
}

private fun parseInlineMarkdown(
    text: String,
    primaryColor: Color,
    codeBg: Color,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = primaryColor)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Medium,
                            color = primaryColor,
                            background = codeBg.copy(alpha = 0.65f),
                        )
                    ) {
                        append(" ${text.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
internal fun DailyCostTierRuleSheet(
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val tiers = remember {
        listOf(
            "< ¥100" to "满 7 天计入",
            "¥100 ~ ¥499.99" to "满 14 天计入",
            "¥500 ~ ¥1,999.99" to "满 30 天计入",
            "¥2,000 ~ ¥9,999.99" to "满 60 天计入",
            "≥ ¥10,000" to "满 90 天计入",
        )
    }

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
                text = "日成本统计口径",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            Text(
                text = "汇总所有在役物品的日均成本（含购入与后续支出）；已售、退役物品不计入。开启新购延后计入后，未满对应天数的新购物品暂不计入顶部汇总（单件仍正常显示）。",
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = palette.textSecondary,
            )
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = EverthingDimens.SheetCardRadius,
                contentPadding = PaddingValues(0.dp),
            ) {
                tiers.forEachIndexed { idx, (priceRange, ruleText) ->
                    if (idx > 0) IosGroupedDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = priceRange,
                            fontSize = 14.sp,
                            color = palette.textPrimary,
                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                        )
                        Text(
                            text = ruleText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
            }
            Button(
                onClick = { sheetDismiss?.invoke(onDismiss) ?: onDismiss() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
            ) {
                Text("知道了", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
