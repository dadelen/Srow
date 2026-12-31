package com.dalean.everthing.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.ParsedOrderDraft
import com.dalean.everthing.data.model.SpecTagCodec
import com.dalean.everthing.data.model.WishlistItemEntity
import com.dalean.everthing.data.model.WishlistStatus
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.domain.ItemAutoMatcher
import com.dalean.everthing.domain.LineageCalculator
import com.dalean.everthing.domain.OrderScreenshotParser
import com.dalean.everthing.domain.WarrantyAndIdleEngine
import com.dalean.everthing.domain.classification.CategoryTaxonomy
import com.dalean.everthing.ui.components.CategorySubcategoryPickerSheet
import com.dalean.everthing.ui.components.EpochDayPickerDialog
import com.dalean.everthing.ui.components.GroupedIconPickerSheet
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
import com.dalean.everthing.ui.components.ItemIconCatalog
import com.dalean.everthing.ui.components.ItemThumbnail
import com.dalean.everthing.ui.components.LocalIosSheetDismiss
import com.dalean.everthing.ui.components.RowAccessory
import com.dalean.everthing.ui.components.SpecTagChip
import com.dalean.everthing.ui.components.ToastTone
import com.dalean.everthing.ui.components.VintageStampShowcaseFrame
import com.dalean.everthing.ui.components.WrapFlowRow
import com.dalean.everthing.ui.components.vintagePaperBackground
import com.dalean.everthing.ui.theme.EverthingDimens
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import com.dalean.everthing.ui.theme.iosPressScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

enum class EntryKind(val label: String) {
    ASSET("资产"),
    WISHLIST("心愿"),
}

@Composable
fun AddEditScreen(
    initialKind: EntryKind,
    allowSwitchKind: Boolean,
    categories: List<CategoryEntity>,
    allItems: List<ItemWithDetails> = emptyList(),
    defaultCooldownDays: Int,
    editingAsset: ItemEntity? = null,
    editingWishlist: WishlistItemEntity? = null,
    predecessorItem: ItemWithDetails? = null,
    pendingOcrUri: Uri? = null,
    resolveImage: (String?) -> File?,
    onImportImage: suspend (Uri) -> String?,
    onDiscardImportedImages: (List<String>) -> Unit = {},
    onOpenBatchOcr: (List<Uri>) -> Unit = {},
    onAddCategory: (String, onCreated: (Long) -> Unit) -> Unit,
    onAddSubcategory: (Long, String) -> Unit = { _, _ -> },
    onSaveAsset: (ItemEntity, ItemStatus?, Long) -> Unit,
    onSaveWishlist: (WishlistItemEntity) -> Unit,
    onClose: () -> Unit,
    isExiting: Boolean = false,
    onShowMessage: (String, ToastTone) -> Unit = { _, _ -> },
    onRegisterBackGuard: (((() -> Boolean)?) -> Unit)? = null,
) {
    val palette = LocalEverthingPalette.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isSubmitting by remember { mutableStateOf(false) }
    val errorShakeX = remember { Animatable(0f) }
    val ocrPulseAlpha = remember { Animatable(1f) }

    val initialName = remember(editingAsset?.id, editingWishlist?.id) {
        editingAsset?.name ?: editingWishlist?.name ?: ""
    }
    val initialPriceText = remember(editingAsset?.id, editingWishlist?.id) {
        when {
            editingAsset != null -> CostCalculator.formatYuanInput(editingAsset.purchasePrice)
            editingWishlist != null -> CostCalculator.formatYuanInput(editingWishlist.estimatedPrice)
            else -> ""
        }
    }
    val initialCategoryId = remember(editingAsset?.id, editingWishlist?.id, predecessorItem?.item?.id) {
        editingAsset?.categoryId
            ?: editingWishlist?.categoryId
            ?: predecessorItem?.item?.categoryId
            ?: 0L
    }
    val initialDateEpochDay = remember(editingAsset?.id, editingWishlist?.id) {
        editingAsset?.purchaseDate
            ?: editingWishlist?.createdDate
            ?: CostCalculator.todayEpochDay()
    }
    val initialCalcMode = remember(editingAsset?.id, predecessorItem?.item?.id) {
        editingAsset?.let { runCatching { CalcMode.valueOf(it.calcMode) }.getOrNull() }
            ?: predecessorItem?.calcMode
            ?: CalcMode.BY_DAY
    }
    val initialCooldownText = remember(editingWishlist?.id) {
        editingWishlist?.cooldownDays?.toString() ?: ""
    }
    val initialImagePath = remember(editingAsset?.id, editingWishlist?.id) {
        editingAsset?.imagePath ?: editingWishlist?.imagePath
    }
    val initialIconKey = remember(editingAsset?.id, editingWishlist?.id, predecessorItem?.item?.id) {
        ItemIconCatalog.resolveKeyOrNull(editingAsset?.iconKey ?: editingWishlist?.iconKey ?: predecessorItem?.item?.iconKey)
    }
    val initialNote = remember(editingAsset?.id, editingWishlist?.id) {
        editingAsset?.note ?: editingWishlist?.note ?: ""
    }
    val initialSpecTags = remember(editingAsset?.id, editingWishlist?.id) {
        SpecTagCodec.decode(editingAsset?.specTags ?: editingWishlist?.specTags)
    }
    val initialReplacedItemId = remember(editingAsset?.id, predecessorItem?.item?.id) {
        editingAsset?.replacedItemId ?: predecessorItem?.item?.id
    }
    val initialWarrantyMonths = remember(editingAsset?.id) { editingAsset?.warrantyMonths }
    val initialSubcategory = remember(editingAsset?.id, editingWishlist?.id, predecessorItem?.item?.id) {
        editingAsset?.subcategory ?: editingWishlist?.subcategory ?: predecessorItem?.item?.subcategory
    }

    var kind by remember { mutableStateOf(initialKind) }
    var name by remember { mutableStateOf(initialName) }
    var priceText by remember { mutableStateOf(initialPriceText) }
    var selectedCategoryId by remember { mutableStateOf(initialCategoryId) }
    var subcategory by remember { mutableStateOf(initialSubcategory) }
    var dateEpochDay by remember { mutableStateOf(initialDateEpochDay) }
    var calcMode by remember { mutableStateOf(initialCalcMode) }
    var cooldownText by remember { mutableStateOf(initialCooldownText) }
    var imagePath by remember { mutableStateOf(initialImagePath) }
    var iconKey by remember { mutableStateOf(initialIconKey) }
    var note by remember { mutableStateOf(initialNote) }
    var specTags by remember { mutableStateOf(initialSpecTags) }
    var replacedItemId by remember(editingAsset?.id, predecessorItem?.item?.id) {
        mutableStateOf(initialReplacedItemId)
    }
    var warrantyMonths by remember { mutableStateOf(initialWarrantyMonths) }
    val selectedPrev = remember(replacedItemId, allItems) {
        replacedItemId?.let { id -> allItems.firstOrNull { it.item.id == id } }
    }
    var markReplacedStatus by remember(editingAsset?.id, predecessorItem?.item?.id) {
        mutableStateOf<ItemStatus?>(
            if (predecessorItem != null && predecessorItem.status == ItemStatus.ACTIVE) ItemStatus.RETIRED else null
        )
    } // null = 保持在役
    var replacedResaleText by remember { mutableStateOf("") }
    var dismissedAutoReplaceIds by remember { mutableStateOf(setOf<Long>()) }
    var nameManualEdited by remember(editingAsset?.id, editingWishlist?.id) { mutableStateOf(false) }
    var priceManualEdited by remember(editingAsset?.id, editingWishlist?.id) { mutableStateOf(false) }
    var dateManualEdited by remember(editingAsset?.id, editingWishlist?.id) { mutableStateOf(false) }
    var specsManualEdited by remember(editingAsset?.id, editingWishlist?.id) { mutableStateOf(false) }
    var pendingNameCandidates by remember { mutableStateOf<List<String>>(emptyList()) }
    var isOcrProcessing by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showSpecSheet by remember { mutableStateOf(false) }
    var showPredecessorPicker by remember { mutableStateOf(false) }
    var showWarrantySheet by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    var priceError by remember { mutableStateOf(false) }
    val isEditing = editingAsset != null || editingWishlist != null

    var iconManualLocked by remember(editingAsset?.id, editingWishlist?.id) {
        mutableStateOf(isEditing)
    }
    var categoryManualLocked by remember(editingAsset?.id, editingWishlist?.id) {
        mutableStateOf(isEditing)
    }
    val sessionImportedImages = remember(editingAsset?.id, editingWishlist?.id) {
        mutableListOf<String>()
    }

    fun closeAndCleanUncommittedImages() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        if (sessionImportedImages.isNotEmpty()) {
            onDiscardImportedImages(sessionImportedImages.toList())
            sessionImportedImages.clear()
        }
        onClose()
    }

    fun clearUneditedOcrFields() {
        pendingNameCandidates = emptyList()
        if (!nameManualEdited) {
            name = initialName
            nameError = false
        }
        if (!priceManualEdited) {
            priceText = initialPriceText
            priceError = false
        }
        if (!dateManualEdited) {
            dateEpochDay = initialDateEpochDay
        }
        if (!specsManualEdited) {
            specTags = initialSpecTags
        }
        if (!iconManualLocked && imagePath == null) {
            iconKey = initialIconKey
        }
        if (!categoryManualLocked) {
            selectedCategoryId = initialCategoryId
            subcategory = initialSubcategory
        }
    }

    fun applyParsedDraft(draft: ParsedOrderDraft) {
        clearUneditedOcrFields()
        if (draft.ocrFailed || (!draft.hasAnyField && draft.productNameCandidates.isEmpty())) {
            onShowMessage("未识别到订单，可手动填写", ToastTone.INFO)
            return
        }
        if (!nameManualEdited) {
            val highName = draft.name?.takeIf { it.isNotBlank() }
            if (highName != null) {
                name = highName.take(40)
                nameError = false
                pendingNameCandidates = emptyList()
            } else if (draft.productNameCandidates.isNotEmpty()) {
                pendingNameCandidates = draft.productNameCandidates.map { it.value }.distinct().take(3)
            }
        }
        if (!priceManualEdited) {
            draft.priceCents?.takeIf { it > 0L }?.let {
                priceText = CostCalculator.formatYuanInput(it)
                priceError = false
            }
        }
        if (!dateManualEdited) {
            draft.purchaseDateEpochDay?.let {
                dateEpochDay = it
            }
        }
        if (!specsManualEdited && draft.specTags.isNotEmpty()) {
            specTags = draft.specTags
        }
    }

    LaunchedEffect(pendingOcrUri) {
        if (pendingOcrUri != null) {
            clearUneditedOcrFields()
            isOcrProcessing = true
            val res = OrderScreenshotParser.recognizeFromUri(context, pendingOcrUri)
            isOcrProcessing = false
            res.onSuccess { applyParsedDraft(it) }
                .onFailure { onShowMessage("截图识别失败，请手动输入", ToastTone.ERROR) }
        }
    }

    LaunchedEffect(name, categories, iconManualLocked, categoryManualLocked, imagePath) {
        if (iconManualLocked && categoryManualLocked) return@LaunchedEffect
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            if (!iconManualLocked && imagePath == null) {
                iconKey = initialIconKey
            }
            if (!categoryManualLocked) {
                selectedCategoryId = initialCategoryId
                subcategory = initialSubcategory
            }
            return@LaunchedEffect
        }
        delay(120)
        val matched = ItemAutoMatcher.match(trimmed, categories)
        if (matched != null) {
            if (!iconManualLocked && imagePath == null) {
                iconKey = matched.iconKey
            }
            if (!categoryManualLocked) {
                if (matched.categoryId != null) selectedCategoryId = matched.categoryId
                subcategory = matched.subcategory
            }
        } else {
            if (!iconManualLocked && imagePath == null) {
                iconKey = initialIconKey
            }
            if (!categoryManualLocked) {
                selectedCategoryId = initialCategoryId
                subcategory = initialSubcategory
            }
        }
    }

    val hasUnsavedChanges = name.trim() != initialName.trim() ||
        priceText.trim() != initialPriceText.trim() ||
        selectedCategoryId != initialCategoryId ||
        subcategory != initialSubcategory ||
        dateEpochDay != initialDateEpochDay ||
        (kind == EntryKind.ASSET && calcMode != initialCalcMode) ||
        (kind == EntryKind.ASSET && replacedItemId != initialReplacedItemId) ||
        (kind == EntryKind.ASSET && warrantyMonths != initialWarrantyMonths) ||
        (kind == EntryKind.WISHLIST && cooldownText.trim() != initialCooldownText.trim()) ||
        imagePath != initialImagePath ||
        iconKey != initialIconKey ||
        note.trim() != initialNote.trim() ||
        specTags != initialSpecTags

    fun requestClose() {
        if (hasUnsavedChanges) {
            showDiscardConfirm = true
        } else {
            closeAndCleanUncommittedImages()
        }
    }

    LaunchedEffect(isOcrProcessing) {
        if (isOcrProcessing) {
            ocrPulseAlpha.animateTo(
                targetValue = 0.45f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = EverthingMotion.FastOut),
                    repeatMode = RepeatMode.Reverse,
                ),
            )
        } else {
            ocrPulseAlpha.snapTo(1f)
        }
    }

    val currentHasUnsaved = androidx.compose.runtime.rememberUpdatedState(hasUnsavedChanges)
    DisposableEffect(onRegisterBackGuard) {
        onRegisterBackGuard?.invoke {
            if (currentHasUnsaved.value) {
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

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onImportImage(uri)
                if (saved != null) {
                    sessionImportedImages.add(saved)
                    imagePath = saved
                    iconManualLocked = true
                }
            }
        }
    }

    val ocrPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        when {
            uris.size > 1 && kind == EntryKind.ASSET -> {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                if (sessionImportedImages.isNotEmpty()) {
                    onDiscardImportedImages(sessionImportedImages.toList())
                    sessionImportedImages.clear()
                }
                onOpenBatchOcr(uris)
            }
            uris.isNotEmpty() -> {
                if (uris.size > 1 && kind == EntryKind.WISHLIST) {
                    onShowMessage("心愿单暂不支持批量识图，已识别首张截图", ToastTone.INFO)
                }
                scope.launch {
                    clearUneditedOcrFields()
                    isOcrProcessing = true
                    val res = OrderScreenshotParser.recognizeFromUri(context, uris.first())
                    isOcrProcessing = false
                    res.onSuccess { applyParsedDraft(it) }
                        .onFailure { onShowMessage("识别失败，可手动填写", ToastTone.ERROR) }
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val nameFocusRequester = remember { FocusRequester() }
    val priceFocusRequester = remember { FocusRequester() }

    fun submit() {
        if (isSubmitting) return
        val trimmedName = name.trim()
        val cents = CostCalculator.parseYuanToCents(priceText)
        nameError = trimmedName.isEmpty()
        priceError = cents == null
        if (nameError || priceError || cents == null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val amp = with(density) { 5.dp.toPx() }
            scope.launch {
                listState.animateScrollToItem(index = 1)
                runCatching {
                    if (nameError) nameFocusRequester.requestFocus()
                    else priceFocusRequester.requestFocus()
                }
                errorShakeX.snapTo(0f)
                errorShakeX.animateTo(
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
            return
        }

        val catId = if (selectedCategoryId != 0L) {
            selectedCategoryId
        } else {
            categories.firstOrNull { it.name == "其他" }?.id
                ?: categories.firstOrNull()?.id
                ?: 0L
        }
        if (catId == 0L) return

        isSubmitting = true
        focusManager.clearFocus(force = true)
        keyboardController?.hide()

        val finalSpecTags = SpecTagCodec.encode(specTags)
        val unusedSessionImages = sessionImportedImages.filter { it != imagePath }
        sessionImportedImages.clear()
        if (unusedSessionImages.isNotEmpty()) {
            onDiscardImportedImages(unusedSessionImages)
        }

        if (kind == EntryKind.ASSET) {
            val shouldUpdatePrev = selectedPrev != null &&
                selectedPrev.status == ItemStatus.ACTIVE &&
                (replacedItemId != initialReplacedItemId || predecessorItem != null) &&
                markReplacedStatus != null
            val prevResale = if (shouldUpdatePrev && markReplacedStatus == ItemStatus.SOLD) {
                CostCalculator.parseYuanToCents(replacedResaleText) ?: 0L
            } else {
                0L
            }
            onSaveAsset(
                ItemEntity(
                    id = editingAsset?.id ?: 0L,
                    name = trimmedName,
                    categoryId = catId,
                    purchasePrice = cents,
                    purchaseDate = dateEpochDay,
                    calcMode = calcMode.name,
                    status = editingAsset?.status ?: ItemStatus.ACTIVE.name,
                    resalePrice = editingAsset?.resalePrice ?: 0L,
                    endDate = editingAsset?.endDate,
                    imagePath = imagePath,
                    iconKey = iconKey,
                    note = note.trim().takeIf { it.isNotEmpty() },
                    specTags = finalSpecTags,
                    replacedItemId = replacedItemId,
                    reviewRating = editingAsset?.reviewRating,
                    reviewedAt = editingAsset?.reviewedAt,
                    reviewSnoozeUntil = editingAsset?.reviewSnoozeUntil,
                    warrantyMonths = warrantyMonths,
                    subcategory = subcategory?.trim()?.takeIf { it.isNotEmpty() },
                ),
                if (shouldUpdatePrev) markReplacedStatus else null,
                prevResale,
            )
        } else {
            onSaveWishlist(
                WishlistItemEntity(
                    id = editingWishlist?.id ?: 0L,
                    name = trimmedName,
                    categoryId = catId,
                    subcategory = subcategory?.trim()?.takeIf { it.isNotEmpty() },
                    estimatedPrice = cents,
                    createdDate = dateEpochDay,
                    cooldownDays = cooldownText.toIntOrNull()?.coerceIn(1, 365),
                    status = editingWishlist?.status ?: WishlistStatus.PENDING.name,
                    convertedItemId = editingWishlist?.convertedItemId,
                    imagePath = imagePath,
                    iconKey = iconKey,
                    note = note.trim().takeIf { it.isNotEmpty() },
                    specTags = finalSpecTags,
                    buyReason = editingWishlist?.buyReason,
                )
            )
        }
    }

    val showTopDivider by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    val canSubmit = name.trim().isNotEmpty() && CostCalculator.parseYuanToCents(priceText) != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .vintagePaperBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .then(if (!isExiting) Modifier.imePadding() else Modifier),
    ) {
        // Pinned Top Bar: 取消 | 资产/心愿滑块(或标题) | 保存
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EverthingDimens.ScreenHorizontalPadding, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val pillRadius = if (palette.isVintage) RoundedCornerShape(10.dp) else CircleShape
            val cancelInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .iosPressScale(cancelInteraction, pressedScale = 0.94f)
                    .clip(pillRadius)
                    .clickable(
                        interactionSource = cancelInteraction,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        onClick = ::requestClose,
                    )
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(pillRadius)
                        .background(palette.card)
                        .border(
                            width = if (palette.isVintage) 0.8.dp else 0.5.dp,
                            color = if (palette.isVintage) palette.frameBorderOuter else palette.hairline,
                            shape = pillRadius,
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "取消",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                }
            }
            if (allowSwitchKind) {
                val kinds = EntryKind.entries
                IosSlidingSegmentedControl(
                    items = kinds.map { it.label },
                    selectedIndex = kinds.indexOf(kind).coerceAtLeast(0),
                    onSelect = { idx -> kind = kinds[idx] },
                    modifier = Modifier.width(136.dp),
                    height = 36.dp,
                )
            } else {
                Text(
                    text = when {
                        editingAsset != null -> "编辑物品"
                        editingWishlist != null -> "编辑心愿"
                        predecessorItem != null -> "换代升级"
                        kind == EntryKind.ASSET -> "新增物品"
                        else -> "新增心愿"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
            }
            val saveInteraction = remember { MutableInteractionSource() }
            val baseSaveBg = if (palette.isVintage) palette.stampAccent else palette.accent
            val baseSaveFg = if (palette.isVintage) Color(0xFFFCFBF7) else palette.onAccent
            val saveBg = if (canSubmit) baseSaveBg else baseSaveBg.copy(alpha = 0.42f)
            val saveFg = if (canSubmit) baseSaveFg else baseSaveFg.copy(alpha = 0.85f)
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .iosPressScale(saveInteraction, pressedScale = 0.94f)
                    .clip(pillRadius)
                    .clickable(
                        interactionSource = saveInteraction,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        onClick = ::submit,
                    )
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(pillRadius)
                        .background(saveBg)
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "保存",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = saveFg,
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
                top = 8.dp,
                bottom = 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {

        // Top Centered Icon Showcase (lightweight stamp frame in Vintage; clear photo/OCR actions)
        item(key = "showcase") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (palette.isVintage) {
                    VintageStampShowcaseFrame(
                        size = 128.dp,
                        ornate = false,
                        accentColor = palette.frameBorderOuter,
                        modifier = Modifier.clickable { showIconPicker = true },
                    ) {
                        ItemThumbnail(
                            imageFile = resolveImage(imagePath),
                            iconKey = iconKey,
                            size = 94.dp,
                            cornerRadius = 12.dp,
                        )
                    }
                } else {
                    ItemThumbnail(
                        imageFile = resolveImage(imagePath),
                        iconKey = iconKey,
                        size = 112.dp,
                        cornerRadius = 24.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { showIconPicker = true },
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val pillShape = if (palette.isVintage) RoundedCornerShape(8.dp) else CircleShape
                    val pillBorder = Modifier.border(
                        width = if (palette.isVintage) 0.8.dp else 0.5.dp,
                        color = if (palette.isVintage) palette.frameBorderOuter else palette.hairline,
                        shape = pillShape,
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(pillShape)
                            .background(palette.card)
                            .then(pillBorder)
                            .clickable { showIconPicker = true }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "更换图片",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                        )
                    }
                    if (!isEditing) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(pillShape)
                                .background(palette.card)
                                .then(pillBorder)
                                .clickable(enabled = !isOcrProcessing) {
                                    ocrPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = IosIcons.Scan,
                                contentDescription = null,
                                tint = if (isOcrProcessing) palette.textTertiary else palette.textPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (isOcrProcessing) "识别中…" else "识别截图",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isOcrProcessing) palette.textTertiary else palette.textPrimary,
                                modifier = Modifier.graphicsLayer { alpha = ocrPulseAlpha.value },
                            )
                        }
                    }
                }
            }
        }

        // Section 1: 基本信息 (名称、价格、分类)
        item(key = "section_basic") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosSectionHeader(title = "基本信息")
                IosCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationX = errorShakeX.value },
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(0.dp),
                    role = IosCardRole.GROUPED,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "名称",
                                fontSize = 15.sp,
                                color = if (nameError) palette.red else palette.textPrimary,
                                modifier = Modifier.widthIn(min = 44.dp),
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (name.isEmpty()) {
                                    Text(
                                        text = if (kind == EntryKind.ASSET) "物品名称" else "心愿名称",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (nameError) palette.red.copy(alpha = 0.75f) else palette.textTertiary,
                                    )
                                }
                                BasicTextField(
                                    value = name,
                                    onValueChange = {
                                        name = it.take(40)
                                        nameError = false
                                        nameManualEdited = true
                                        pendingNameCandidates = emptyList()
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(
                                        onNext = { priceFocusRequester.requestFocus() },
                                    ),
                                    textStyle = LocalTextStyle.current.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                    ),
                                    cursorBrush = SolidColor(palette.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(nameFocusRequester),
                                )
                            }
                        }
                        if (nameError) {
                            Text(
                                text = if (kind == EntryKind.ASSET) "请输入物品名称" else "请输入心愿名称",
                                fontSize = 12.sp,
                                color = palette.red,
                                modifier = Modifier.padding(start = 72.dp, end = 16.dp, bottom = 10.dp),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = pendingNameCandidates.isNotEmpty() && name.isBlank(),
                        enter = EverthingMotion.expandVertical(),
                        exit = EverthingMotion.shrinkVertical(),
                    ) {
                        Column {
                            IosGroupedDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                WrapFlowRow(
                                    horizontalSpacing = 8.dp,
                                    verticalSpacing = 6.dp,
                                ) {
                                    pendingNameCandidates.forEach { cand ->
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(palette.secondaryContainer)
                                                .clickable {
                                                    name = cand.take(40)
                                                    nameError = false
                                                    pendingNameCandidates = emptyList()
                                                }
                                                .padding(horizontal = 11.dp, vertical = 5.dp),
                                        ) {
                                            Text(
                                                text = cand,
                                                fontSize = 12.sp,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    IosGroupedDivider()

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "价格",
                                fontSize = 15.sp,
                                color = if (priceError) palette.red else palette.textPrimary,
                                modifier = Modifier.widthIn(min = 44.dp),
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "¥",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (priceError) palette.red else palette.textSecondary,
                                    modifier = Modifier.padding(end = 5.dp),
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (priceText.isEmpty()) {
                                        Text(
                                            text = if (kind == EntryKind.ASSET) "0.00" else "预估价格",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (priceError) palette.red.copy(alpha = 0.65f) else palette.textTertiary,
                                        )
                                    }
                                    BasicTextField(
                                        value = priceText,
                                        onValueChange = {
                                            priceText = CostCalculator.sanitizePriceInput(it)
                                            priceError = false
                                            priceManualEdited = true
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Done,
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                            },
                                        ),
                                        textStyle = LocalTextStyle.current.copy(
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        cursorBrush = SolidColor(palette.accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(priceFocusRequester),
                                    )
                                }
                            }
                        }
                        if (priceError) {
                            Text(
                                text = "请输入有效价格",
                                fontSize = 12.sp,
                                color = palette.red,
                                modifier = Modifier.padding(start = 72.dp, end = 16.dp, bottom = 10.dp),
                            )
                        }
                    }

                    IosGroupedDivider()

                    val currentCategory = categories.firstOrNull { it.id == selectedCategoryId }
                    IosValueRow(
                        label = "分类",
                        value = currentCategory?.let { CategoryTaxonomy.formatLabel(it.name, subcategory) } ?: "请选择",
                        valueColor = if (currentCategory == null) palette.textTertiary else palette.textSecondary,
                        accessory = RowAccessory.PICKER,
                        onClick = { showCategoryPicker = true },
                    )
                }
            }
        }

        // Section 2: 持有信息 (购入/加入日期、计费方式或冷静期)
        item(key = "section_holding") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosSectionHeader(title = if (kind == EntryKind.ASSET) "持有信息" else "心愿设置")
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(0.dp),
                    role = IosCardRole.GROUPED,
                ) {
                    IosValueRow(
                        label = if (kind == EntryKind.ASSET) "购入日期" else "加入日期",
                        value = CostCalculator.formatEpochDay(dateEpochDay),
                        accessory = RowAccessory.PICKER,
                        onClick = { showDatePicker = true },
                    )
                    IosGroupedDivider()
                    AnimatedContent(
                        targetState = kind,
                        transitionSpec = {
                            fadeIn(EverthingMotion.effectsTween(180)) togetherWith
                                fadeOut(EverthingMotion.microTween())
                        },
                        label = "entryKindField",
                    ) { currentKind ->
                        if (currentKind == EntryKind.ASSET) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("计费方式", fontSize = 15.sp, color = palette.textPrimary)
                                val modes = CalcMode.entries
                                IosSlidingSegmentedControl(
                                    items = listOf("按天", "按次"),
                                    selectedIndex = modes.indexOf(calcMode).coerceAtLeast(0),
                                    onSelect = { idx -> calcMode = modes[idx] },
                                    modifier = Modifier.fillMaxWidth(0.42f),
                                    height = 34.dp,
                                )
                            }
                        } else {
                            IosFormInputRow(
                                label = "冷静期",
                                value = cooldownText,
                                onValueChange = { cooldownText = it.filter { c -> c.isDigit() } },
                                placeholder = "默认 $defaultCooldownDays 天",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                        }
                    }
                }
            }
        }

        // Section 3: 其他信息 (规格、质保期、换代关系、备注)
        item(key = "section_other") {
            val currentCategory = categories.firstOrNull { it.id == selectedCategoryId }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosSectionHeader(title = "其他信息")
                IosCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(0.dp),
                    role = IosCardRole.GROUPED,
                ) {
                    SpecTagsSummaryRow(
                        tags = specTags,
                        onClick = { showSpecSheet = true },
                    )
                    val supportsDefaultWarranty = currentCategory != null &&
                        WarrantyAndIdleEngine.supportsDefaultWarranty(currentCategory.name, name, iconKey)
                    AnimatedVisibility(
                        visible = kind == EntryKind.ASSET,
                        enter = EverthingMotion.expandVertical(),
                        exit = EverthingMotion.shrinkVertical(),
                    ) {
                        Column {
                            IosGroupedDivider()
                            val warrantyDisplay = when (val m = warrantyMonths) {
                                null -> if (supportsDefaultWarranty) "1 年" else "无"
                                0 -> "无"
                                else -> WarrantyAndIdleEngine.formatWarrantyDuration(m)
                            }
                            val isNoWarranty = warrantyMonths == 0 || (warrantyMonths == null && !supportsDefaultWarranty)
                            IosValueRow(
                                label = "质保期",
                                value = warrantyDisplay,
                                valueColor = if (isNoWarranty) palette.textTertiary else palette.textSecondary,
                                accessory = RowAccessory.PICKER,
                                onClick = { showWarrantySheet = true },
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = kind == EntryKind.ASSET,
                        enter = EverthingMotion.expandVertical(),
                        exit = EverthingMotion.shrinkVertical(),
                    ) {
                        val autoSuggestPrev = remember(allItems, editingAsset?.id, subcategory, replacedItemId, dismissedAutoReplaceIds, isEditing) {
                            if (isEditing || replacedItemId != null) null
                            else LineageCalculator.findActiveAutoSuggestion(
                                allItems = allItems,
                                editingItemId = editingAsset?.id,
                                subcategory = subcategory,
                            )?.takeIf { it.item.id !in dismissedAutoReplaceIds }
                        }
                        Column {
                            IosGroupedDivider()
                            IosValueRow(
                                label = "接替旧物",
                                value = selectedPrev?.item?.name ?: "选填",
                                valueColor = if (selectedPrev == null) palette.textTertiary else palette.textSecondary,
                                accessory = RowAccessory.PICKER,
                                onClick = { showPredecessorPicker = true },
                            )
                            AnimatedVisibility(
                                visible = autoSuggestPrev != null,
                                enter = EverthingMotion.expandVertical(),
                                exit = EverthingMotion.shrinkVertical(),
                            ) {
                                autoSuggestPrev?.let { cand ->
                                    val cardShape = RoundedCornerShape(if (palette.isVintage) 10.dp else 14.dp)
                                    val btnShape = RoundedCornerShape(if (palette.isVintage) 8.dp else 10.dp)
                                    val cardBorder = if (palette.isVintage) palette.frameBorderInner else palette.hairline
                                    val primaryBg = if (palette.isVintage) palette.stampAccent else palette.accent
                                    val primaryFg = if (palette.isVintage) Color(0xFFFAF6EC) else palette.onAccent
                                    val secondaryBorder = if (palette.isVintage) palette.frameBorderOuter else palette.hairline
                                    val retireInteraction = remember { MutableInteractionSource() }
                                    val sellInteraction = remember { MutableInteractionSource() }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp)
                                            .clip(cardShape)
                                            .background(palette.background.copy(alpha = if (palette.isDark) 0.58f else 0.78f))
                                            .border(0.75.dp, cardBorder, cardShape)
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            ItemThumbnail(
                                                imageFile = resolveImage(cand.item.imagePath),
                                                iconKey = cand.item.iconKey,
                                                fallbackText = cand.item.name,
                                                size = 36.dp,
                                                cornerRadius = if (palette.isVintage) 8.dp else 10.dp,
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = "接替「${cand.item.name}」？",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                val usageMeta = if (cand.calcMode == CalcMode.BY_COUNT) {
                                                    "在役 · 已用 ${cand.breakdown.useCount} 次"
                                                } else {
                                                    "在役 ${cand.breakdown.serviceDays} 天"
                                                }
                                                Text(
                                                    text = "$usageMeta · ${CostCalculator.formatEpochDay(cand.item.purchaseDate)} 购入",
                                                    fontSize = 11.sp,
                                                    color = palette.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        dismissedAutoReplaceIds = dismissedAutoReplaceIds + cand.item.id
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = IosIcons.Close,
                                                    contentDescription = "忽略",
                                                    tint = palette.textTertiary,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(36.dp)
                                                    .iosPressScale(retireInteraction, pressedScale = 0.97f)
                                                    .clip(btnShape)
                                                    .background(primaryBg)
                                                    .clickable(
                                                        interactionSource = retireInteraction,
                                                        indication = androidx.compose.foundation.LocalIndication.current,
                                                    ) {
                                                        replacedItemId = cand.item.id
                                                        markReplacedStatus = ItemStatus.RETIRED
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "接替并退役",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = primaryFg,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(36.dp)
                                                    .iosPressScale(sellInteraction, pressedScale = 0.97f)
                                                    .clip(btnShape)
                                                    .background(palette.card)
                                                    .border(0.75.dp, secondaryBorder, btnShape)
                                                    .clickable(
                                                        interactionSource = sellInteraction,
                                                        indication = androidx.compose.foundation.LocalIndication.current,
                                                    ) {
                                                        replacedItemId = cand.item.id
                                                        markReplacedStatus = ItemStatus.SOLD
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "接替并售出",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.textPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val showPrevStatusPrompt = selectedPrev != null &&
                                selectedPrev.status == ItemStatus.ACTIVE &&
                                (replacedItemId != initialReplacedItemId || predecessorItem != null)
                            AnimatedVisibility(
                                visible = showPrevStatusPrompt,
                                enter = EverthingMotion.expandVertical(),
                                exit = EverthingMotion.shrinkVertical(),
                            ) {
                                Column {
                                    IosGroupedDivider()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text("旧物状态", fontSize = 14.sp, color = palette.textSecondary)
                                        val opts = listOf(null, ItemStatus.RETIRED, ItemStatus.SOLD)
                                        IosSlidingSegmentedControl(
                                            items = listOf("保持在役", "退役", "售出"),
                                            selectedIndex = opts.indexOf(markReplacedStatus).coerceAtLeast(0),
                                            onSelect = { idx -> markReplacedStatus = opts[idx] },
                                            modifier = Modifier.fillMaxWidth(),
                                            height = 36.dp,
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = markReplacedStatus == ItemStatus.SOLD,
                                        enter = EverthingMotion.expandVertical(),
                                        exit = EverthingMotion.shrinkVertical(),
                                    ) {
                                        Column {
                                            IosGroupedDivider()
                                            IosFormInputRow(
                                                label = "旧物卖出价",
                                                value = replacedResaleText,
                                                onValueChange = { replacedResaleText = CostCalculator.sanitizePriceInput(it) },
                                                placeholder = "元",
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    IosGroupedDivider()
                    IosFormInputRow(
                        label = "备注",
                        value = note,
                        onValueChange = { note = it },
                        placeholder = "输入备注（选填）",
                        singleLine = false,
                    )
                }
            }
        }
        }
    }

    if (showDatePicker) {
        EpochDayPickerDialog(
            initialEpochDay = dateEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                dateEpochDay = it
                dateManualEdited = true
                showDatePicker = false
            },
        )
    }

    if (showIconPicker) {
        GroupedIconPickerSheet(
            selectedKey = iconKey,
            hasCustomIcon = imagePath != null || iconKey != null,
            onSelect = { key ->
                imagePath = null
                iconKey = key
                iconManualLocked = true
            },
            onPickGallery = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onResetDefault = {
                imagePath = null
                iconKey = null
                iconManualLocked = false
            },
            onDismiss = { showIconPicker = false },
        )
    }

    if (showCategoryPicker) {
        CategorySubcategoryPickerSheet(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            selectedSubcategory = subcategory,
            onSelect = { catId, sub ->
                selectedCategoryId = catId
                subcategory = sub
                categoryManualLocked = true
                showCategoryPicker = false
            },
            onAddCategory = { newName, onCreated ->
                onAddCategory(newName) { createdId ->
                    categoryManualLocked = true
                    onCreated(createdId)
                }
            },
            onAddSubcategory = onAddSubcategory,
            onDismiss = { showCategoryPicker = false },
        )
    }

    if (showSpecSheet) {
        SpecTagsEditorSheet(
            initialTags = specTags,
            onDismiss = { showSpecSheet = false },
            onSave = { updated ->
                specTags = updated
                specsManualEdited = true
                showSpecSheet = false
            },
        )
    }

    if (showWarrantySheet) {
        val currentCategory = categories.firstOrNull { it.id == selectedCategoryId }
        val supportsDefaultWarranty = currentCategory != null &&
            WarrantyAndIdleEngine.supportsDefaultWarranty(currentCategory.name, name, iconKey)
        WarrantyPickerSheet(
            currentMonths = warrantyMonths,
            purchaseDate = dateEpochDay,
            supportsDefaultWarranty = supportsDefaultWarranty,
            onSelect = { selected ->
                warrantyMonths = selected
                showWarrantySheet = false
            },
            onDismiss = { showWarrantySheet = false },
        )
    }

    if (showPredecessorPicker) {
        val currentCategoryName = categories.firstOrNull { it.id == selectedCategoryId }?.name
        val candidates = remember(allItems, editingAsset?.id, selectedCategoryId, subcategory, currentCategoryName) {
            LineageCalculator.availablePredecessors(
                allItems = allItems,
                editingItemId = editingAsset?.id,
                preferredCategoryId = selectedCategoryId,
                preferredSubcategory = subcategory,
                preferredCategoryName = currentCategoryName,
            )
        }
        PredecessorPickerSheet(
            candidates = candidates,
            selectedId = replacedItemId,
            preferredSubcategory = subcategory,
            preferredCategoryName = currentCategoryName,
            resolveImage = resolveImage,
            onSelect = { newId ->
                if (newId != replacedItemId) {
                    markReplacedStatus = null
                    replacedResaleText = ""
                }
                replacedItemId = newId
                showPredecessorPicker = false
            },
            onDismiss = { showPredecessorPicker = false },
        )
    }

    if (showDiscardConfirm) {
        IosConfirmSheet(
            title = "内容尚未保存，确定放弃？",
            confirmText = "放弃修改",
            isDestructive = true,
            onConfirm = ::closeAndCleanUncommittedImages,
            onDismiss = { showDiscardConfirm = false },
        )
    }
}

@Composable
private fun SpecTagsSummaryRow(
    tags: List<String>,
    onClick: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "规格",
                fontSize = 15.sp,
                color = palette.textPrimary,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (tags.isEmpty()) "选填" else "${tags.size} 项",
                    fontSize = 15.sp,
                    color = if (tags.isEmpty()) palette.textTertiary else palette.textSecondary,
                )
                Icon(
                    imageVector = IosIcons.CaretUpDown,
                    contentDescription = null,
                    tint = palette.textTertiary.copy(alpha = 0.75f),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        if (tags.isNotEmpty()) {
            WrapFlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = 6.dp,
                verticalSpacing = 6.dp,
            ) {
                tags.forEachIndexed { idx, tag ->
                    SpecTagChip(text = tag, index = idx)
                }
            }
        }
    }
}

@Composable
private fun SpecTagsEditorSheet(
    initialTags: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val palette = LocalEverthingPalette.current
    var draftTags by remember(initialTags) { mutableStateOf(initialTags) }
    var input by remember { mutableStateOf("") }
    var duplicateHint by remember { mutableStateOf<String?>(null) }

    fun commitInput(raw: String) {
        val parts = raw.split(',', '，', '、', '\n')
            .map { it.trim().take(20) }
            .filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) {
            val existingLower = draftTags.map { it.lowercase() }.toMutableSet()
            val added = mutableListOf<String>()
            val dupes = mutableListOf<String>()
            for (p in parts) {
                if (existingLower.add(p.lowercase())) {
                    added.add(p)
                } else {
                    dupes.add(p)
                }
            }
            if (added.isNotEmpty()) {
                draftTags = draftTags + added
            }
            duplicateHint = if (dupes.isNotEmpty()) "已存在「${dupes.first()}」" else null
        }
        input = ""
    }

    fun finishAndSave() {
        val pending = input.split(',', '，', '、', '\n')
            .map { it.trim().take(20) }
            .filter { it.isNotEmpty() }
        val existingLower = draftTags.map { it.lowercase() }.toMutableSet()
        val extra = pending.filter { existingLower.add(it.lowercase()) }
        onSave(draftTags + extra)
    }

    IosModalSheet(
        onDismissRequest = { finishAndSave() },
        containerColor = palette.background,
        dismissOnScrimClick = input.isBlank() && draftTags == initialTags,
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
                    text = "规格标签",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                TextButton(onClick = { dismissAnd { finishAndSave() } }) {
                    Text(
                        text = "完成",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                }
            }

            // Full-width left-aligned input + clear Add pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.card)
                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (input.isEmpty()) {
                        Text(
                            text = "输入规格，如 256G、13.6寸",
                            fontSize = 15.sp,
                            color = palette.textTertiary,
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { next ->
                            duplicateHint = null
                            if (next.any { it == ',' || it == '，' || it == '、' || it == '\n' }) {
                                commitInput(next)
                            } else {
                                input = next.take(40)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { commitInput(input) }),
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 15.sp,
                            color = palette.textPrimary,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                val canAdd = input.trim().isNotEmpty()
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (canAdd) palette.accent else palette.secondaryContainer)
                        .clickable(enabled = canAdd) { commitInput(input) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "添加",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canAdd) palette.onAccent else palette.textTertiary,
                    )
                }
            }

            Text(
                text = duplicateHint ?: "支持用 、或逗号一次拆分多个",
                fontSize = 12.sp,
                color = if (duplicateHint != null) palette.amber else palette.textTertiary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            if (draftTags.isNotEmpty()) {
                WrapFlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = EverthingMotion.spatialSpring()),
                    horizontalSpacing = 8.dp,
                    verticalSpacing = 8.dp,
                ) {
                    draftTags.forEachIndexed { idx, tag ->
                        SpecTagChip(
                            text = tag,
                            index = idx,
                            onRemove = { draftTags = draftTags.filterNot { it == tag } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PredecessorPickerSheet(
    candidates: List<ItemWithDetails>,
    selectedId: Long?,
    preferredSubcategory: String?,
    preferredCategoryName: String?,
    resolveImage: (String?) -> File?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    var query by remember { mutableStateOf("") }
    val recommended = remember(candidates, preferredSubcategory) {
        if (preferredSubcategory.isNullOrBlank()) emptyList()
        else candidates.filter {
            it.status == ItemStatus.ACTIVE && it.item.subcategory == preferredSubcategory
        }
    }
    var showAll by remember(recommended.size) { mutableStateOf(recommended.isEmpty()) }
    val visibleList = remember(candidates, recommended, showAll, query) {
        val q = query.trim().lowercase()
        val base = if (q.isNotEmpty() || showAll) candidates else recommended
        if (q.isEmpty()) base
        else base.filter {
            it.item.name.lowercase().contains(q) ||
                it.category.name.lowercase().contains(q) ||
                (it.item.subcategory?.lowercase()?.contains(q) == true)
        }
    }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = query.isBlank(),
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "选择接替的旧物",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                if (selectedId != null) {
                    TextButton(
                        onClick = { dismissAnd { onSelect(null) } },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = "取消关联",
                            fontSize = 13.sp,
                            color = palette.textSecondary,
                        )
                    }
                }
            }

            if (candidates.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "没有可接替的旧物",
                        fontSize = 14.sp,
                        color = palette.textTertiary,
                    )
                }
            } else {
                // Search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.card)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = IosIcons.Search,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = "搜索旧物名称或分类",
                                fontSize = 14.sp,
                                color = palette.textTertiary,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = palette.textPrimary),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (recommended.isNotEmpty() && query.isBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (showAll) "全部旧物 (${candidates.size})" else "同细分类在役 (${recommended.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                        )
                        Text(
                            text = if (showAll) "仅看推荐" else "查看全部 (${candidates.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.signal,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showAll = !showAll }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (visibleList.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                text = "没有匹配的旧物",
                                fontSize = 13.sp,
                                color = palette.textTertiary,
                                modifier = Modifier.padding(vertical = 20.dp, horizontal = 4.dp),
                            )
                        }
                    } else {
                        items(visibleList.size, key = { visibleList[it].item.id }) { idx ->
                            val entry = visibleList[idx]
                            val isSelected = entry.item.id == selectedId
                            IosCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                onClick = { dismissAnd { onSelect(entry.item.id) } },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ItemThumbnail(
                                        imageFile = resolveImage(entry.item.imagePath),
                                        iconKey = entry.item.iconKey,
                                        fallbackText = entry.item.name,
                                        size = 40.dp,
                                        cornerRadius = 10.dp,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = entry.item.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val subLabel = entry.item.subcategory?.takeIf { it.isNotBlank() }
                                        val sameSub = !preferredSubcategory.isNullOrBlank() && subLabel == preferredSubcategory
                                        val catText = subLabel ?: entry.category.name
                                        Text(
                                            text = if (sameSub) "$catText · 同细分类 · ${CostCalculator.formatEpochDay(entry.item.purchaseDate)} · ${entry.status.label}"
                                            else "$catText · ${CostCalculator.formatEpochDay(entry.item.purchaseDate)} · ${entry.status.label}",
                                            fontSize = 11.sp,
                                            color = if (sameSub) palette.textPrimary else palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = IosIcons.Check,
                                            contentDescription = null,
                                            tint = palette.signal,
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
}

@Composable
private fun WarrantyPickerSheet(
    currentMonths: Int?,
    purchaseDate: Long,
    supportsDefaultWarranty: Boolean = true,
    onSelect: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    fun expiryText(months: Int): String? {
        if (months <= 0) return null
        val expiryEpoch = java.time.LocalDate.ofEpochDay(purchaseDate).plusMonths(months.toLong()).toEpochDay()
        return "至 ${CostCalculator.formatEpochDay(expiryEpoch)}"
    }
    val effectiveCurrent = currentMonths ?: if (supportsDefaultWarranty) {
        WarrantyAndIdleEngine.DEFAULT_ELECTRONICS_WARRANTY_MONTHS
    } else {
        0
    }
    var customText by remember(currentMonths) {
        mutableStateOf(
            if (effectiveCurrent !in listOf(0, 12, 24, 36) && effectiveCurrent > 0) {
                effectiveCurrent.toString()
            } else {
                ""
            }
        )
    }
    val presets = listOf(
        0 to "无保修",
        12 to "1 年",
        24 to "2 年",
        36 to "3 年",
    )

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        dismissOnScrimClick = customText.isBlank(),
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "质保期",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                presets.forEachIndexed { idx, (months, label) ->
                    if (idx > 0) IosGroupedDivider()
                    val isSelected = effectiveCurrent == months
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextVal = when {
                                    months == 12 && supportsDefaultWarranty && currentMonths == null -> null
                                    months == 0 && !supportsDefaultWarranty -> null
                                    else -> months
                                }
                                dismissAnd { onSelect(nextVal) }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = label,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = palette.textPrimary,
                            )
                            expiryText(months)?.let { exp ->
                                Text(
                                    text = exp,
                                    fontSize = 12.sp,
                                    color = palette.textTertiary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                        if (isSelected) {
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

            IosCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        IosFormInputRow(
                            label = "自定义",
                            value = customText,
                            onValueChange = { customText = it.filter { c -> c.isDigit() }.take(3) },
                            placeholder = "输入月数（如 18）",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                    val parsed = customText.toIntOrNull()?.takeIf { it in 1..120 }
                    if (parsed != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            expiryText(parsed)?.let { exp ->
                                Text(
                                    text = exp,
                                    fontSize = 11.5.sp,
                                    color = palette.textTertiary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.accent)
                                    .clickable { dismissAnd { onSelect(parsed) } }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "确定",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.onAccent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
