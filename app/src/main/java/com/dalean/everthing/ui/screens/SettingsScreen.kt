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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import com.dalean.everthing.reminder.ReminderNotifier
import com.dalean.everthing.update.CheckUpdateResult
import com.dalean.everthing.update.GitHubUpdater
import com.dalean.everthing.update.InstallResult
import com.dalean.everthing.update.ReleaseInfo
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.data.model.AppSkin
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ThemeMode
import com.dalean.everthing.ui.MainUiState
import com.dalean.everthing.ui.components.IosCard
import com.dalean.everthing.ui.components.IosConfirmSheet
import com.dalean.everthing.ui.components.IosFormInputRow
import com.dalean.everthing.ui.components.IosGroupedDivider
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.IosModalSheet
import com.dalean.everthing.ui.components.IosSlidingSegmentedControl
import com.dalean.everthing.ui.components.IosSwitch
import com.dalean.everthing.ui.components.IosValueRow
import com.dalean.everthing.ui.components.LocalIosSheetDismiss
import com.dalean.everthing.ui.components.SegmentedItem
import com.dalean.everthing.ui.components.ToastTone
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette

private val CooldownPresets = listOf(3, 7, 14, 30)

private sealed interface CategoryManageStep {
    data object List : CategoryManageStep
    data class Edit(val existing: CategoryEntity?) : CategoryManageStep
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
    onAddCategory: (String, String) -> Unit,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onMoveCategory: (Long, Boolean) -> Unit = { _, _ -> },
    onMigrateAndDeleteCategory: (CategoryEntity, Long) -> Unit = { _, _ -> },
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val palette = LocalEverthingPalette.current
    val context = LocalContext.current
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
    var checkingUpdate by remember { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloadingApk by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0f) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var pendingInstallAfterPermission by remember { mutableStateOf(false) }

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
        // 外观（独立通栏滑块）
        item(key = "appearance") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 12.dp),
            ) {
                SettingsSection(title = "外观") {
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
                    IosSlidingSegmentedControl(
                        segmentedItems = modeItems,
                        selectedIndex = modes.indexOf(state.settings.themeMode).coerceAtLeast(0),
                        onSelect = { idx -> onSetThemeMode(modes[idx]) },
                        height = 42.dp,
                    )
                    Spacer(Modifier.height(10.dp))
                    val skins = AppSkin.entries
                    val skinItems = remember {
                        skins.map { skin -> SegmentedItem(label = skin.label) }
                    }
                    IosSlidingSegmentedControl(
                        segmentedItems = skinItems,
                        selectedIndex = skins.indexOf(state.settings.appSkin).coerceAtLeast(0),
                        onSelect = { idx -> onSetAppSkin(skins[idx]) },
                        height = 40.dp,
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
                        onClick = { showCooldownSheet = true },
                    )
                    IosGroupedDivider()
                    IosValueRow(
                        label = "分类管理",
                        value = "${state.categories.size} 个",
                        onClick = { showCategoryManageSheet = true },
                    )
                    IosGroupedDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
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
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "新购阶梯过滤",
                                fontSize = 15.sp,
                                color = palette.textPrimary,
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { showDailyCostTierRuleSheet = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = IosIcons.Info,
                                    contentDescription = "查看新购阶梯过滤规则",
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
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
                ) {
                    IosValueRow(
                        label = "导出备份",
                        value = "",
                        onClick = onExportBackupClick,
                    )
                    IosGroupedDivider()
                    IosValueRow(
                        label = "导入恢复",
                        value = "",
                        onClick = onImportBackupClick,
                    )
                }
            }
        }

        // 关于（检查更新）
        item(key = "about") {
            SettingsSection(title = "关于") {
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = EverthingDimens.ItemCardRadius,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    IosValueRow(
                        label = "检查更新",
                        value = if (checkingUpdate) "检查中..." else "v$versionName",
                        onClick = {
                            if (checkingUpdate) return@IosValueRow
                            checkingUpdate = true
                            scope.launch {
                                when (val result = GitHubUpdater.checkLatestRelease(versionName)) {
                                    is CheckUpdateResult.UpdateAvailable -> {
                                        downloadedApkFile = null
                                        downloadProgress = 0f
                                        availableRelease = result.release
                                    }
                                    is CheckUpdateResult.UpToDate -> {
                                        onShowMessage("当前已是最新版本（v$versionName）", ToastTone.SUCCESS)
                                    }
                                    is CheckUpdateResult.Error -> {
                                        onShowMessage("检查更新失败：${result.message}", ToastTone.ERROR)
                                    }
                                }
                                checkingUpdate = false
                            }
                        },
                    )
                }
            }
        }

        item(key = "footer") {
            Text(
                text = "Stow · v$versionName",
                fontSize = 12.sp,
                color = palette.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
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
            onAddCategory = { name -> onAddCategory(name, "") },
            onUpdateCategory = onUpdateCategory,
            onMoveCategory = onMoveCategory,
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
            release = release,
            downloading = downloadingApk,
            progress = downloadProgress,
            downloadedFile = downloadedApkFile,
            onDownloadAndInstall = {
                val existing = downloadedApkFile
                if (existing != null && existing.exists()) {
                    triggerApkInstall(existing)
                    return@UpdateReleaseSheet
                }
                if (downloadingApk) return@UpdateReleaseSheet
                downloadingApk = true
                downloadProgress = 0f
                downloadJob = scope.launch {
                    try {
                        val apkFile = GitHubUpdater.downloadApk(
                            context = context,
                            release = release,
                            onProgress = { p -> downloadProgress = p },
                        )
                        downloadedApkFile = apkFile
                        downloadingApk = false
                        triggerApkInstall(apkFile)
                    } catch (_: CancellationException) {
                        downloadingApk = false
                        downloadProgress = 0f
                    } catch (e: Exception) {
                        downloadingApk = false
                        onShowMessage("下载失败：${e.localizedMessage ?: "网络异常"}", ToastTone.ERROR)
                    }
                }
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
    val palette = LocalEverthingPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textSecondary,
            modifier = Modifier.padding(start = 16.dp),
        )
        content()
    }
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
                enter = EverthingMotion.expandVertical(),
                exit = EverthingMotion.shrinkVertical(),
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

@Composable
private fun CategoryManageSheet(
    categories: List<CategoryEntity>,
    usageCounts: Map<Long, Int>,
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onMoveCategory: (Long, Boolean) -> Unit,
    onRequestDelete: (CategoryEntity) -> Unit,
) {
    val palette = LocalEverthingPalette.current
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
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
                                text = "分类管理",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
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
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "新增",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            IosCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = EverthingDimens.ItemCardRadius,
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                categories.forEachIndexed { idx, cat ->
                                    if (idx > 0) IosGroupedDivider()
                                    val count = usageCounts[cat.id] ?: 0
                                    val canMoveUp = idx > 0
                                    val canMoveDown = idx < categories.lastIndex
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { step = CategoryManageStep.Edit(cat) }
                                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = cat.name,
                                                fontSize = 15.sp,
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
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onMoveCategory(cat.id, true) },
                                                enabled = canMoveUp,
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = IosIcons.ChevronUp,
                                                    contentDescription = "上移",
                                                    tint = if (canMoveUp) palette.textSecondary else palette.textTertiary.copy(alpha = 0.3f),
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { onMoveCategory(cat.id, false) },
                                                enabled = canMoveDown,
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = IosIcons.ChevronDown,
                                                    contentDescription = "下移",
                                                    tint = if (canMoveDown) palette.textSecondary else palette.textTertiary.copy(alpha = 0.3f),
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRequestDelete(cat) },
                                                modifier = Modifier.size(36.dp),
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
                        }
                    }
                }

                is CategoryManageStep.Edit -> {
                    val existing = currentStep.existing
                    val initialName = existing?.name ?: ""
                    var name by remember(existing?.id) { mutableStateOf(initialName) }
                    androidx.compose.runtime.LaunchedEffect(name, initialName) {
                        hasUnsavedEdit = name.trim() != initialName.trim()
                    }
                    androidx.compose.runtime.DisposableEffect(Unit) {
                        onDispose { hasUnsavedEdit = false }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(palette.secondaryContainer)
                                    .clickable { step = CategoryManageStep.List },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = IosIcons.ChevronLeft,
                                    contentDescription = "返回",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (existing == null) "新增分类" else "编辑分类",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                        }

                        IosCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = EverthingDimens.ItemCardRadius,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            IosFormInputRow(
                                label = "名称",
                                value = name,
                                onValueChange = { name = it.take(12) },
                                placeholder = "输入分类名",
                            )
                        }

                        Button(
                            onClick = {
                                val trimmed = name.trim()
                                if (trimmed.isNotEmpty()) {
                                    if (existing == null) {
                                        onAddCategory(trimmed)
                                    } else {
                                        onUpdateCategory(existing.copy(name = trimmed))
                                    }
                                    step = CategoryManageStep.List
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
    release: ReleaseInfo,
    downloading: Boolean,
    progress: Float,
    downloadedFile: File?,
    onDownloadAndInstall: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val sizeText = remember(release.apkSizeBytes) { GitHubUpdater.formatSize(release.apkSizeBytes) }
    val isReadyToInstall = downloadedFile != null && downloadedFile.exists()

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "发现新版本",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "v${release.versionName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.green,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.greenTint)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                val subtitle = buildString {
                    if (release.title.isNotBlank() && release.title != "v${release.versionName}" && release.title != release.versionName) {
                        append(release.title)
                    }
                    if (sizeText.isNotEmpty()) {
                        if (isNotEmpty()) append(" · ")
                        append("安装包 $sizeText")
                    }
                }
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        color = palette.textSecondary,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }

            if (release.notes.isNotBlank()) {
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = EverthingDimens.SheetCardRadius,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Text(
                        text = "更新内容",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = release.notes,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = palette.textPrimary,
                        )
                    }
                }
            }

            if (downloading) {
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
                        Text(
                            text = "正在下载安装包...",
                            fontSize = 13.sp,
                            color = palette.textSecondary,
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = palette.accent,
                        trackColor = palette.secondaryContainer,
                        drawStopIndicator = {},
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (release.apkDownloadUrl != null) {
                    Button(
                        onClick = onDownloadAndInstall,
                        enabled = !downloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        val buttonText = when {
                            downloading -> "下载中 ${(progress * 100).toInt()}%"
                            isReadyToInstall -> "立即安装"
                            else -> "下载并安装"
                        }
                        Text(
                            text = buttonText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
                TextButton(
                    onClick = onOpenInBrowser,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "在浏览器中查看",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyCostTierRuleSheet(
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
                text = "新购阶梯过滤规则",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            Text(
                text = "开启后，单件物品仍按实际服役天数计算日均，但未满对应价格阶梯天数的新购在役物品暂不计入顶部总日均，避免首日拉高均值；关闭后，所有在役物品立即按实际日均计入总日均。",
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
