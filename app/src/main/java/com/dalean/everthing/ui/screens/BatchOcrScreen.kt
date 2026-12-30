package com.dalean.everthing.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.SpecTagCodec
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.domain.ItemAutoMatcher
import com.dalean.everthing.domain.OrderScreenshotParser
import com.dalean.everthing.domain.classification.CategoryTaxonomy
import com.dalean.everthing.ui.components.CategorySubcategoryPickerSheet
import com.dalean.everthing.ui.components.EpochDayPickerDialog
import com.dalean.everthing.ui.components.Haptics
import com.dalean.everthing.ui.components.IosCard
import com.dalean.everthing.ui.components.IosConfirmSheet
import com.dalean.everthing.ui.components.IosGroupedDivider
import com.dalean.everthing.ui.components.IosIcons
import com.dalean.everthing.ui.components.IosSlidingSegmentedControl
import com.dalean.everthing.ui.components.ItemThumbnail
import com.dalean.everthing.ui.components.SpecTagChip
import com.dalean.everthing.ui.components.ToastTone
import com.dalean.everthing.ui.components.WrapFlowRow
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import com.dalean.everthing.ui.theme.iosPressScale

private enum class BatchDraftStatus {
    QUEUED,
    PARSING,
    READY,
    FAILED,
    SAVED,
    SKIPPED,
}

private data class BatchOcrDraftItem(
    val id: Int,
    val uri: Uri,
    val status: BatchDraftStatus = BatchDraftStatus.QUEUED,
    val name: String = "",
    val priceText: String = "",
    val purchaseDateEpochDay: Long = CostCalculator.todayEpochDay(),
    val categoryId: Long = 0L,
    val subcategory: String? = null,
    val iconKey: String? = null,
    val calcMode: CalcMode = CalcMode.BY_DAY,
    val specTags: List<String> = emptyList(),
    val nameCandidates: List<String> = emptyList(),
    val categoryManualLocked: Boolean = false,
    val nameError: Boolean = false,
    val priceError: Boolean = false,
    val errorHint: String? = null,
)

@Composable
fun BatchOcrScreen(
    uris: List<Uri>,
    categories: List<CategoryEntity>,
    onAddCategory: (String, onCreated: (Long) -> Unit) -> Unit,
    onAddSubcategory: (Long, String) -> Unit = { _, _ -> },
    onSaveAsset: (ItemEntity) -> Unit,
    onClose: () -> Unit,
    isExiting: Boolean = false,
    onShowMessage: (String, ToastTone) -> Unit = { _, _ -> },
    onRegisterBackGuard: (((() -> Boolean)?) -> Unit)? = null,
) {
    val palette = LocalEverthingPalette.current
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val fallbackCategoryId = remember(categories) {
        categories.firstOrNull { it.name == CategoryTaxonomy.OTHER }?.id
            ?: categories.firstOrNull()?.id
            ?: 0L
    }

    val drafts = remember(uris) {
        mutableStateListOf<BatchOcrDraftItem>().apply {
            uris.forEachIndexed { idx, uri ->
                add(
                    BatchOcrDraftItem(
                        id = idx,
                        uri = uri,
                        categoryId = fallbackCategoryId,
                    )
                )
            }
        }
    }

    var datePickerDraftId by remember { mutableStateOf<Int?>(null) }
    var categoryPickerDraftId by remember { mutableStateOf<Int?>(null) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    // Run OCR pipeline sequentially over the queue
    LaunchedEffect(uris) {
        for (i in drafts.indices) {
            if (drafts[i].status != BatchDraftStatus.QUEUED) continue
            drafts[i] = drafts[i].copy(status = BatchDraftStatus.PARSING)
            val result = OrderScreenshotParser.recognizeFromUri(context, drafts[i].uri)
            val current = drafts[i]
            if (current.status == BatchDraftStatus.SAVED || current.status == BatchDraftStatus.SKIPPED) {
                continue
            }
            result.onSuccess { parsed ->
                if (parsed.ocrFailed || (!parsed.hasAnyField && parsed.productNameCandidates.isEmpty())) {
                    drafts[i] = current.copy(
                        status = BatchDraftStatus.FAILED,
                        errorHint = "未识别到订单，可手动填写或跳过",
                    )
                } else {
                    val resolvedName = parsed.name?.takeIf { it.isNotBlank() }?.take(40).orEmpty()
                    val candidates = if (resolvedName.isEmpty()) {
                        parsed.productNameCandidates.map { it.value }.distinct().take(3)
                    } else {
                        emptyList()
                    }
                    val resolvedPrice = parsed.priceCents
                        ?.takeIf { it > 0L }
                        ?.let { CostCalculator.formatYuanInput(it) }
                        .orEmpty()
                    val resolvedDate = parsed.purchaseDateEpochDay ?: current.purchaseDateEpochDay
                    val matched = if (resolvedName.isNotEmpty()) {
                        ItemAutoMatcher.match(resolvedName, categories)
                    } else {
                        null
                    }
                    drafts[i] = current.copy(
                        status = BatchDraftStatus.READY,
                        name = resolvedName,
                        priceText = resolvedPrice,
                        purchaseDateEpochDay = resolvedDate,
                        categoryId = matched?.categoryId ?: fallbackCategoryId,
                        subcategory = matched?.subcategory,
                        iconKey = matched?.iconKey,
                        specTags = parsed.specTags,
                        nameCandidates = candidates,
                        errorHint = null,
                    )
                }
            }.onFailure {
                drafts[i] = current.copy(
                    status = BatchDraftStatus.FAILED,
                    errorHint = "识别失败，可手动填写或跳过",
                )
            }
        }
    }

    val totalCount = drafts.size
    val savedCount = drafts.count { it.status == BatchDraftStatus.SAVED }
    val skippedCount = drafts.count { it.status == BatchDraftStatus.SKIPPED }
    val parsingCount = drafts.count { it.status == BatchDraftStatus.QUEUED || it.status == BatchDraftStatus.PARSING }
    val failedCount = drafts.count { it.status == BatchDraftStatus.FAILED }
    val pendingCount = drafts.count { it.status == BatchDraftStatus.READY || it.status == BatchDraftStatus.FAILED }
    val allHandled = parsingCount == 0 && pendingCount == 0

    fun commitDraft(index: Int, silent: Boolean = false): Boolean {
        val draft = drafts.getOrNull(index) ?: return false
        if (draft.status != BatchDraftStatus.READY && draft.status != BatchDraftStatus.FAILED) return false
        val trimmedName = draft.name.trim()
        val cents = CostCalculator.parseYuanToCents(draft.priceText)
        if (trimmedName.isEmpty() || cents == null) {
            drafts[index] = draft.copy(
                nameError = trimmedName.isEmpty(),
                priceError = cents == null,
            )
            if (!silent) {
                Haptics.click(view)
                onShowMessage("请补全名称和价格后再确认", ToastTone.INFO)
            }
            return false
        }
        val catId = draft.categoryId.takeIf { id -> categories.any { it.id == id } } ?: fallbackCategoryId
        if (catId == 0L) return false
        onSaveAsset(
            ItemEntity(
                name = trimmedName,
                categoryId = catId,
                subcategory = draft.subcategory?.trim()?.takeIf { it.isNotEmpty() },
                purchasePrice = cents,
                purchaseDate = draft.purchaseDateEpochDay,
                calcMode = draft.calcMode.name,
                status = ItemStatus.ACTIVE.name,
                iconKey = draft.iconKey,
                specTags = SpecTagCodec.encode(draft.specTags),
            )
        )
        drafts[index] = draft.copy(
            status = BatchDraftStatus.SAVED,
            nameError = false,
            priceError = false,
        )
        if (!silent) {
            Haptics.success(view)
        }
        return true
    }

    fun confirmAllReady() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        var added = 0
        var invalid = 0
        for (i in drafts.indices) {
            val d = drafts[i]
            if (d.status == BatchDraftStatus.READY || d.status == BatchDraftStatus.FAILED) {
                if (commitDraft(i, silent = true)) added++ else invalid++
            }
        }
        if (added > 0) {
            Haptics.success(view)
            val msg = if (invalid > 0) "已添加 $added 件，另有 $invalid 条需补全信息" else "已全部添加 $added 件"
            onShowMessage(msg, ToastTone.SUCCESS)
        } else if (invalid > 0) {
            Haptics.click(view)
            onShowMessage("还有 $invalid 条缺少名称或价格", ToastTone.INFO)
        }
    }

    fun requestClose() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        if (pendingCount > 0 || parsingCount > 0) {
            showDiscardConfirm = true
        } else {
            onClose()
        }
    }

    val hasUnfinished = rememberUpdatedState(pendingCount > 0 || parsingCount > 0)
    DisposableEffect(onRegisterBackGuard) {
        onRegisterBackGuard?.invoke {
            if (hasUnfinished.value) {
                showDiscardConfirm = true
                true
            } else {
                false
            }
        }
        onDispose {
            onRegisterBackGuard?.invoke(null)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .vintagePaperBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .then(if (!isExiting) Modifier.imePadding() else Modifier),
        contentPadding = PaddingValues(
            start = EverthingDimens.ScreenHorizontalPadding,
            end = EverthingDimens.ScreenHorizontalPadding,
            bottom = 36.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top bar
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val btnShadow = if (palette.isDark) {
                    Modifier
                } else {
                    Modifier.shadow(
                        elevation = 2.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.04f),
                        spotColor = Color.Black.copy(alpha = 0.06f),
                    )
                }
                val closeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .iosPressScale(closeInteraction, pressedScale = 0.92f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = closeInteraction,
                            indication = androidx.compose.foundation.LocalIndication.current,
                            onClick = ::requestClose,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .then(btnShadow)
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
                        Icon(
                            imageVector = IosIcons.Close,
                            contentDescription = "关闭",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "批量识图录入",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                    val subtitle = when {
                        allHandled -> "已完成 · 已添加 $savedCount · 跳过 $skippedCount"
                        parsingCount > 0 -> "识别中 $parsingCount · 待确认 $pendingCount · 已添加 $savedCount"
                        failedCount > 0 -> "待确认 $pendingCount（$failedCount 需手填）· 已添加 $savedCount"
                        else -> "待确认 $pendingCount · 已添加 $savedCount"
                    }
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = if (parsingCount > 0) palette.signal else palette.textSecondary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }

                if (allHandled) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accent)
                            .clickable { onClose() }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "完成",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onAccent,
                        )
                    }
                } else {
                    val readyCount = drafts.count {
                        (it.status == BatchDraftStatus.READY || it.status == BatchDraftStatus.FAILED) &&
                            it.name.isNotBlank() &&
                            CostCalculator.parseYuanToCents(it.priceText) != null
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (readyCount > 0) palette.accent else palette.secondaryContainer)
                            .clickable(enabled = pendingCount > 0) { confirmAllReady() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = if (readyCount > 0) "确认可用的 $readyCount 项" else "确认可用",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (readyCount > 0) palette.onAccent else palette.textSecondary,
                        )
                    }
                }
            }
        }

        // Draft cards
        itemsIndexed(drafts, key = { _, item -> item.id }) { index, draft ->
            BatchOcrDraftCard(
                index = index,
                draft = draft,
                categories = categories,
                onNameChange = { next ->
                    val trimmed = next.take(40)
                    val matched = if (!draft.categoryManualLocked && trimmed.trim().isNotEmpty()) {
                        ItemAutoMatcher.match(trimmed.trim(), categories)
                    } else {
                        null
                    }
                    drafts[index] = draft.copy(
                        name = trimmed,
                        nameError = false,
                        nameCandidates = emptyList(),
                        categoryId = matched?.categoryId ?: draft.categoryId,
                        subcategory = if (matched != null) matched.subcategory else draft.subcategory,
                        iconKey = matched?.iconKey ?: draft.iconKey,
                    )
                },
                onPickCandidateName = { cand ->
                    val trimmed = cand.take(40)
                    val matched = if (!draft.categoryManualLocked) {
                        ItemAutoMatcher.match(trimmed, categories)
                    } else {
                        null
                    }
                    drafts[index] = draft.copy(
                        name = trimmed,
                        nameError = false,
                        nameCandidates = emptyList(),
                        categoryId = matched?.categoryId ?: draft.categoryId,
                        subcategory = if (matched != null) matched.subcategory else draft.subcategory,
                        iconKey = matched?.iconKey ?: draft.iconKey,
                    )
                },
                onPriceChange = { next ->
                    drafts[index] = draft.copy(
                        priceText = CostCalculator.sanitizePriceInput(next),
                        priceError = false,
                    )
                },
                onOpenDatePicker = { datePickerDraftId = draft.id },
                onOpenCategoryPicker = { categoryPickerDraftId = draft.id },
                onCalcModeChange = { mode ->
                    drafts[index] = draft.copy(calcMode = mode)
                },
                onConfirm = { commitDraft(index) },
                onSkip = {
                    Haptics.click(view)
                    drafts[index] = draft.copy(status = BatchDraftStatus.SKIPPED)
                },
                onUndoSkip = {
                    drafts[index] = draft.copy(status = BatchDraftStatus.READY)
                },
            )
        }
    }

    datePickerDraftId?.let { id ->
        val idx = drafts.indexOfFirst { it.id == id }
        val target = drafts.getOrNull(idx)
        if (target != null) {
            EpochDayPickerDialog(
                initialEpochDay = target.purchaseDateEpochDay,
                onDismiss = { datePickerDraftId = null },
                onConfirm = { picked ->
                    drafts[idx] = target.copy(purchaseDateEpochDay = picked)
                    datePickerDraftId = null
                },
            )
        }
    }

    categoryPickerDraftId?.let { id ->
        val idx = drafts.indexOfFirst { it.id == id }
        val target = drafts.getOrNull(idx)
        if (target != null) {
            CategorySubcategoryPickerSheet(
                categories = categories,
                selectedCategoryId = target.categoryId,
                selectedSubcategory = target.subcategory,
                onSelect = { catId, sub ->
                    drafts[idx] = target.copy(
                        categoryId = catId,
                        subcategory = sub,
                        categoryManualLocked = true,
                    )
                },
                onAddCategory = { newName, onCreated ->
                    onAddCategory(newName) { createdId ->
                        onCreated(createdId)
                        drafts[idx] = drafts[idx].copy(
                            categoryId = createdId,
                            subcategory = null,
                            categoryManualLocked = true,
                        )
                    }
                },
                onAddSubcategory = onAddSubcategory,
                onDismiss = { categoryPickerDraftId = null },
            )
        }
    }

    if (showDiscardConfirm) {
        IosConfirmSheet(
            title = "还有 ${pendingCount + parsingCount} 张截图未保存，确定退出吗？",
            confirmText = "退出",
            isDestructive = true,
            onConfirm = onClose,
            onDismiss = { showDiscardConfirm = false },
        )
    }
}

@Composable
private fun BatchOcrDraftCard(
    index: Int,
    draft: BatchOcrDraftItem,
    categories: List<CategoryEntity>,
    onNameChange: (String) -> Unit,
    onPickCandidateName: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onOpenDatePicker: () -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onCalcModeChange: (CalcMode) -> Unit,
    onConfirm: () -> Unit,
    onSkip: () -> Unit,
    onUndoSkip: () -> Unit,
) {
    val palette = LocalEverthingPalette.current

    // Compact row for SAVED / SKIPPED
    if (draft.status == BatchDraftStatus.SAVED || draft.status == BatchDraftStatus.SKIPPED) {
        IosCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AsyncImage(
                        model = draft.uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.secondaryContainer),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = draft.name.ifBlank { "截图 #${index + 1}" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (draft.status == BatchDraftStatus.SAVED) palette.textPrimary else palette.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = if (draft.status == BatchDraftStatus.SAVED) {
                            "已添加 · ¥${draft.priceText}"
                        } else {
                            "已跳过"
                        }
                        Text(
                            text = meta,
                            fontSize = 11.sp,
                            color = if (draft.status == BatchDraftStatus.SAVED) palette.green else palette.textTertiary,
                        )
                    }
                }
                if (draft.status == BatchDraftStatus.SAVED) {
                    Icon(
                        imageVector = IosIcons.CheckCircle,
                        contentDescription = "已入库",
                        tint = palette.green,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = "撤销",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.signal,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onUndoSkip)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        return
    }

    // Parsing / Queued state
    if (draft.status == BatchDraftStatus.QUEUED || draft.status == BatchDraftStatus.PARSING) {
        IosCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = draft.uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.secondaryContainer),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "订单截图 #${index + 1}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = if (draft.status == BatchDraftStatus.PARSING) "正在离线识别…" else "排队等待识别",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                    )
                }
                if (draft.status == BatchDraftStatus.PARSING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = palette.accent,
                    )
                }
            }
        }
        return
    }

    // Editable READY / FAILED card
    val category = categories.firstOrNull { it.id == draft.categoryId }
    val categoryLabel = category?.let { CategoryTaxonomy.formatLabel(it.name, draft.subcategory) } ?: "未分类"

    IosCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top strip: screenshot thumbnail + matched icon + index badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    model = draft.uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.secondaryContainer),
                )
                ItemThumbnail(
                    imageFile = null,
                    iconKey = draft.iconKey,
                    fallbackText = draft.name.ifBlank { "#" },
                    size = 40.dp,
                    cornerRadius = 10.dp,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "第 ${index + 1} 张订单截图",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                        )
                        if (draft.status == BatchDraftStatus.FAILED) {
                            com.dalean.everthing.ui.components.StatusPillBadge(
                                text = "需手动填写",
                                textColor = palette.amber,
                                backgroundColor = palette.amberTint,
                            )
                        }
                    }
                    if (!draft.errorHint.isNullOrBlank()) {
                        Text(
                            text = draft.errorHint,
                            fontSize = 12.sp,
                            color = palette.amber,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            IosGroupedDivider()

            // Name input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "名称",
                    fontSize = 13.sp,
                    color = if (draft.nameError) palette.red else palette.textSecondary,
                    modifier = Modifier.widthIn(min = 34.dp),
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (draft.name.isEmpty()) {
                        Text(
                            text = "输入物品名称",
                            fontSize = 15.sp,
                            color = if (draft.nameError) palette.red.copy(alpha = 0.7f) else palette.textTertiary,
                        )
                    }
                    BasicTextField(
                        value = draft.name,
                        onValueChange = onNameChange,
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            AnimatedVisibility(
                visible = draft.nameCandidates.isNotEmpty() && draft.name.isBlank(),
                enter = EverthingMotion.expandVertical(),
                exit = EverthingMotion.shrinkVertical(),
            ) {
                WrapFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    draft.nameCandidates.forEach { cand ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.secondaryContainer)
                                .clickable { onPickCandidateName(cand) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = cand,
                                fontSize = 11.sp,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Price & Date row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "价格",
                    fontSize = 13.sp,
                    color = if (draft.priceError) palette.red else palette.textSecondary,
                    modifier = Modifier.widthIn(min = 34.dp),
                )
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "¥",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (draft.priceError) palette.red else palette.textSecondary,
                        modifier = Modifier.padding(end = 3.dp),
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (draft.priceText.isEmpty()) {
                            Text(
                                text = "0.00",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (draft.priceError) palette.red.copy(alpha = 0.7f) else palette.textTertiary,
                            )
                        }
                        BasicTextField(
                            value = draft.priceText,
                            onValueChange = onPriceChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                fontFeatureSettings = "tnum",
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.secondaryContainer)
                        .clickable(onClick = onOpenDatePicker)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = CostCalculator.formatEpochDay(draft.purchaseDateEpochDay),
                        fontSize = 12.sp,
                        color = palette.textPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }

            // Category & CalcMode row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.secondaryContainer)
                        .clickable(onClick = onOpenCategoryPicker)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "分类 · $categoryLabel",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = IosIcons.CaretUpDown,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
                val modes = CalcMode.entries
                IosSlidingSegmentedControl(
                    items = listOf("按天", "按次"),
                    selectedIndex = modes.indexOf(draft.calcMode).coerceAtLeast(0),
                    onSelect = { idx -> onCalcModeChange(modes[idx]) },
                    modifier = Modifier.width(104.dp),
                    height = 30.dp,
                )
            }

            if (draft.specTags.isNotEmpty()) {
                WrapFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    draft.specTags.forEachIndexed { tagIdx, tag ->
                        SpecTagChip(text = tag, index = tagIdx)
                    }
                }
            }

            // Actions: 跳过 | 确认入库
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.secondaryContainer)
                        .clickable(onClick = onSkip),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "跳过",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1.6f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accent)
                        .clickable(onClick = onConfirm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "确认入库",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onAccent,
                    )
                }
            }
        }
    }
}
