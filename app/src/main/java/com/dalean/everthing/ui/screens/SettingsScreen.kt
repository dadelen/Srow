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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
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
import com.dalean.everthing.ui.theme.iosPressScale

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
    val downloadProgressState = remember { mutableFloatStateOf(0f) }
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
                                        downloadProgressState.floatValue = 0f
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
                        onShowMessage("下载失败：${e.localizedMessage ?: "网络异常"}", ToastTone.ERROR)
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
private fun AppearanceSectionCard(
    selectedSkin: AppSkin,
    selectedThemeMode: ThemeMode,
    onSelectSkin: (AppSkin) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
) {
    val palette = LocalEverthingPalette.current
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

    IosCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = EverthingDimens.ItemCardRadius,
        contentPadding = PaddingValues(0.dp),
    ) {
        // Upper section: visual skin preview cards
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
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
                        onClick = { onSelectSkin(skin) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        IosGroupedDivider()

        // Lower section: color mode segmented control inside card (preserves track contrast in dark themes)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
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
                onSelect = { idx -> onSelectThemeMode(modes[idx]) },
                height = 40.dp,
            )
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

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accentColor else palette.hairline,
        animationSpec = EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST),
        label = "skinPreviewBorder",
    )
    val labelBgColor by animateColorAsState(
        targetValue = if (isSelected) palette.card else palette.secondaryContainer.copy(alpha = 0.28f),
        animationSpec = EverthingMotion.effectsTween(EverthingMotion.DURATION_FAST),
        label = "skinPreviewLabelBg",
    )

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
        SkinPreviewCanvas(
            skin = skin,
            isDark = isDarkPreview,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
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
private fun SkinPreviewCanvas(
    skin: AppSkin,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val stampDashEffect = remember(density) {
        with(density) {
            PathEffect.dashPathEffect(
                floatArrayOf(2.2.dp.toPx(), 2.8.dp.toPx()),
                0f,
            )
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 8.dp.toPx()

        when (skin) {
            AppSkin.DEFAULT -> {
                val bg = if (isDark) Color(0xFF0A0A0C) else Color(0xFFF2F2F7)
                val card = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
                val cardBorder = if (isDark) Color(0x1FFFFFFF) else Color(0x10000000)
                val linePrimary = if (isDark) Color(0xFFE5E5EA) else Color(0xFF1C1C1E)
                val lineMuted = if (isDark) Color(0xFF545458) else Color(0xFFC7C7CC)
                val chipTint = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
                val accentDot = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)

                drawRect(color = bg)

                val gap = 5.dp.toPx()
                val heroH = (h - pad * 2f - gap) * 0.48f
                val heroCr = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                val heroW = w - pad * 2f

                // Mini hero summary card
                drawRoundRect(
                    color = card,
                    topLeft = Offset(pad, pad),
                    size = Size(heroW, heroH),
                    cornerRadius = heroCr,
                )
                drawRoundRect(
                    color = cardBorder,
                    topLeft = Offset(pad, pad),
                    size = Size(heroW, heroH),
                    cornerRadius = heroCr,
                    style = Stroke(width = 0.6.dp.toPx()),
                )
                // Primary metric bar + secondary bar
                val barStartX = pad + 7.dp.toPx()
                drawRoundRect(
                    color = linePrimary,
                    topLeft = Offset(barStartX, pad + heroH * 0.28f),
                    size = Size(heroW * 0.34f, 4.5.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                drawRoundRect(
                    color = lineMuted,
                    topLeft = Offset(barStartX, pad + heroH * 0.62f),
                    size = Size(heroW * 0.22f, 2.5.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
                // Accent pill on top-right
                val pillW = 14.dp.toPx()
                val pillH = 6.dp.toPx()
                drawRoundRect(
                    color = accentDot.copy(alpha = 0.22f),
                    topLeft = Offset(pad + heroW - pillW - 7.dp.toPx(), pad + (heroH - pillH) * 0.5f),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH, pillH),
                )

                // Two-column mini asset cards below
                val cardTop = pad + heroH + gap
                val cardH = h - pad - cardTop
                val colW = (heroW - gap) / 2f
                val smallCr = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                for (col in 0..1) {
                    val left = pad + col * (colW + gap)
                    drawRoundRect(
                        color = card,
                        topLeft = Offset(left, cardTop),
                        size = Size(colW, cardH),
                        cornerRadius = smallCr,
                    )
                    drawRoundRect(
                        color = cardBorder,
                        topLeft = Offset(left, cardTop),
                        size = Size(colW, cardH),
                        cornerRadius = smallCr,
                        style = Stroke(width = 0.6.dp.toPx()),
                    )
                    val thumbSize = (cardH * 0.52f).coerceAtLeast(8.dp.toPx())
                    val thumbY = cardTop + (cardH - thumbSize) * 0.5f
                    drawRoundRect(
                        color = chipTint,
                        topLeft = Offset(left + 5.dp.toPx(), thumbY),
                        size = Size(thumbSize, thumbSize),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                    val textX = left + 5.dp.toPx() + thumbSize + 4.dp.toPx()
                    val textW = (left + colW - 5.dp.toPx() - textX).coerceAtLeast(6.dp.toPx())
                    drawRoundRect(
                        color = linePrimary.copy(alpha = 0.78f),
                        topLeft = Offset(textX, thumbY + 1.dp.toPx()),
                        size = Size(textW * 0.85f, 3.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                    drawRoundRect(
                        color = lineMuted,
                        topLeft = Offset(textX, thumbY + thumbSize - 3.dp.toPx()),
                        size = Size(textW * 0.55f, 2.2.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
            }

            AppSkin.VINTAGE_STAMP -> {
                val paperBg = if (isDark) Color(0xFF1A1613) else Color(0xFFF3ECE0)
                val cardPaper = if (isDark) Color(0xFF241F1B) else Color(0xFFFAF6EC)
                val outerBorder = if (isDark) Color(0x70D6C4AC) else Color(0x7A8A7966)
                val innerBorder = if (isDark) Color(0x42D6C4AC) else Color(0x4D8A7966)
                val inkPrimary = if (isDark) Color(0xFFE5D7C3) else Color(0xFF382F28)
                val inkMuted = if (isDark) Color(0xFF837668) else Color(0xFF948678)
                val stampRed = if (isDark) Color(0xFFD16A5B) else Color(0xFFA24336)
                val bandSlate = if (isDark) Color(0xFF5C748C) else Color(0xFF4F647A)
                val bandTerracotta = if (isDark) Color(0xFFBA5D4E) else Color(0xFFB35345)

                drawRect(color = paperBg)

                // Subtle archival horizontal paper rule lines
                val ruleColor = innerBorder.copy(alpha = 0.25f)
                val ruleStep = 14.dp.toPx()
                var ry = ruleStep
                while (ry < h) {
                    drawLine(
                        color = ruleColor,
                        start = Offset(0f, ry),
                        end = Offset(w, ry),
                        strokeWidth = 0.5.dp.toPx(),
                    )
                    ry += ruleStep
                }

                // Left mini archival double-frame card
                val cardW = (w - pad * 2f) * 0.56f
                val cardH = h - pad * 2f
                val cardCr = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                drawRoundRect(
                    color = cardPaper,
                    topLeft = Offset(pad, pad),
                    size = Size(cardW, cardH),
                    cornerRadius = cardCr,
                )
                drawRoundRect(
                    color = outerBorder,
                    topLeft = Offset(pad, pad),
                    size = Size(cardW, cardH),
                    cornerRadius = cardCr,
                    style = Stroke(width = 0.9.dp.toPx()),
                )
                val inset = 3.dp.toPx()
                drawRoundRect(
                    color = innerBorder,
                    topLeft = Offset(pad + inset, pad + inset),
                    size = Size(cardW - inset * 2f, cardH - inset * 2f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    style = Stroke(width = 0.6.dp.toPx()),
                )
                // Top archival color band
                val bandInset = 5.5.dp.toPx()
                drawRoundRect(
                    color = bandSlate,
                    topLeft = Offset(pad + bandInset, pad + bandInset),
                    size = Size(cardW - bandInset * 2f, 5.dp.toPx()),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
                // Ink lines inside archival card
                drawRoundRect(
                    color = inkPrimary.copy(alpha = 0.82f),
                    topLeft = Offset(pad + bandInset, pad + 15.dp.toPx()),
                    size = Size((cardW - bandInset * 2f) * 0.72f, 3.5.dp.toPx()),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
                drawRoundRect(
                    color = inkMuted.copy(alpha = 0.75f),
                    topLeft = Offset(pad + bandInset, pad + 22.dp.toPx()),
                    size = Size((cardW - bandInset * 2f) * 0.48f, 2.2.dp.toPx()),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
                // Small terracotta seal bar at bottom-left
                drawRoundRect(
                    color = stampRed.copy(alpha = 0.85f),
                    topLeft = Offset(pad + bandInset, pad + cardH - 11.dp.toPx()),
                    size = Size(14.dp.toPx(), 4.dp.toPx()),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )

                // Right mini perforated postage stamp
                val stampLeft = pad + cardW + 7.dp.toPx()
                val stampW = (w - pad - stampLeft).coerceAtLeast(24.dp.toPx())
                val stampTop = pad + 4.dp.toPx()
                val stampH = cardH - 8.dp.toPx()
                drawRect(
                    color = cardPaper,
                    topLeft = Offset(stampLeft, stampTop),
                    size = Size(stampW, stampH),
                )
                // Perforated border effect
                drawRect(
                    color = outerBorder,
                    topLeft = Offset(stampLeft, stampTop),
                    size = Size(stampW, stampH),
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = stampDashEffect,
                        cap = StrokeCap.Round,
                    ),
                )
                // Stamp top terracotta band
                val sPad = 4.dp.toPx()
                drawRect(
                    color = bandTerracotta,
                    topLeft = Offset(stampLeft + sPad, stampTop + sPad),
                    size = Size((stampW - sPad * 2f).coerceAtLeast(4.dp.toPx()), 4.5.dp.toPx()),
                )
                // Mini circular vermilion postmark overlapping bottom-right
                val pmRadius = 9.5.dp.toPx()
                val pmCenter = Offset(stampLeft + stampW * 0.54f, stampTop + stampH * 0.62f)
                drawCircle(
                    color = stampRed.copy(alpha = 0.55f),
                    radius = pmRadius,
                    center = pmCenter,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = stampRed.copy(alpha = 0.35f),
                    radius = pmRadius * 0.68f,
                    center = pmCenter,
                    style = Stroke(width = 0.65.dp.toPx()),
                )
                // Two short cancellation bars through postmark
                drawLine(
                    color = stampRed.copy(alpha = 0.48f),
                    start = Offset(pmCenter.x - pmRadius * 0.55f, pmCenter.y - 1.5.dp.toPx()),
                    end = Offset(pmCenter.x + pmRadius * 0.55f, pmCenter.y - 1.5.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx(),
                )
                drawLine(
                    color = stampRed.copy(alpha = 0.48f),
                    start = Offset(pmCenter.x - pmRadius * 0.45f, pmCenter.y + 1.5.dp.toPx()),
                    end = Offset(pmCenter.x + pmRadius * 0.45f, pmCenter.y + 1.5.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }
        }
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
