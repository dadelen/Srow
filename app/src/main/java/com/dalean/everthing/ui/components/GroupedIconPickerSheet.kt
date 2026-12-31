package com.dalean.everthing.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.LocalEverthingPalette

private const val ICON_PICKER_PREFS = "icon_picker_prefs"
private const val KEY_RECENT_ICONS = "recent_icon_keys"
private const val MAX_RECENT_ICONS = 8

private fun loadRecentIconSpecs(context: Context): List<ObjectIconSpec> {
    val raw = context.getSharedPreferences(ICON_PICKER_PREFS, Context.MODE_PRIVATE)
        .getString(KEY_RECENT_ICONS, null)
        .orEmpty()
    if (raw.isBlank()) return emptyList()
    val byKey = ItemIconCatalog.all.associateBy { it.key }
    return raw.split(',').mapNotNull { byKey[it.trim()] }.distinctBy { it.key }.take(MAX_RECENT_ICONS)
}

private fun recordRecentIconKey(context: Context, key: String) {
    val prefs = context.getSharedPreferences(ICON_PICKER_PREFS, Context.MODE_PRIVATE)
    val existing = prefs.getString(KEY_RECENT_ICONS, null).orEmpty()
        .split(',').map { it.trim() }.filter { it.isNotEmpty() && it != key }
    val updated = (listOf(key) + existing).take(MAX_RECENT_ICONS)
    prefs.edit().putString(KEY_RECENT_ICONS, updated.joinToString(",")).apply()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GroupedIconPickerSheet(
    selectedKey: String?,
    hasCustomIcon: Boolean = false,
    onSelect: (String) -> Unit,
    onPickGallery: (() -> Unit)? = null,
    onResetDefault: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val palette = LocalEverthingPalette.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val iconPx = with(LocalDensity.current) { 56.dp.roundToPx() }
    val resolvedSelected = ItemIconCatalog.resolveKeyOrNull(selectedKey)
    val recentIcons = remember(context) { loadRecentIconSpecs(context) }
    var inspectedSpec by remember { mutableStateOf<ObjectIconSpec?>(null) }
    val allGroups = remember {
        listOf(IconGroupSpec("全部", ItemIconCatalog.all)) + ItemIconCatalog.groups
    }
    var selectedGroupIdx by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    val isSearching = searchQuery.isNotBlank()
    val gridState = rememberLazyGridState()
    val filteredIcons = remember(searchQuery, selectedGroupIdx) {
        if (isSearching) {
            ItemIconCatalog.search(searchQuery)
        } else {
            allGroups[selectedGroupIdx.coerceIn(allGroups.indices)].icons
        }
    }

    LaunchedEffect(selectedGroupIdx, isSearching) {
        gridState.scrollToItem(0)
    }

    LaunchedEffect(iconPx) {
        val loader = SingletonImageLoader.get(context)
        ItemIconCatalog.groups.forEach { group ->
            group.icons.take(12).forEach { spec ->
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(ItemIconCatalog.assetUriFor(spec.key))
                        .memoryCacheKey("picker_icon_${spec.key}_$iconPx")
                        .size(iconPx, iconPx)
                        .crossfade(false)
                        .build()
                )
            }
        }
    }

    IosModalSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        dismissOnScrimClick = searchQuery.isBlank(),
    ) {
        val dismissAnd = LocalIosSheetDismiss.current ?: { it() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "选择图标",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasCustomIcon && onResetDefault != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.secondaryContainer)
                                .clickable {
                                    onResetDefault()
                                    dismissAnd(onDismiss)
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "默认",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                    if (onPickGallery != null) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.secondaryContainer)
                                .clickable {
                                    dismissAnd {
                                        onDismiss()
                                        onPickGallery()
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = IosIcons.PhotoLibrary,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "相册选图",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // iOS-style Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.secondaryContainer)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = IosIcons.Search,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "搜索图标（如 耳机、相机、鞋）",
                            fontSize = 14.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 14.sp,
                            color = palette.textPrimary,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { searchQuery = "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(palette.textTertiary.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IosIcons.Close,
                                contentDescription = "清除搜索",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }

            // Group pills (smoothly collapse while searching)
            AnimatedVisibility(
                visible = !isSearching,
                enter = EverthingMotion.expandVertical(),
                exit = EverthingMotion.shrinkVertical(),
            ) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(allGroups) { idx, group ->
                            val selected = idx == selectedGroupIdx
                            val chipBg = if (selected) {
                                if (palette.isVintage) palette.stampAccent else palette.accent
                            } else {
                                palette.secondaryContainer
                            }
                            val chipFg = if (selected) {
                                if (palette.isVintage) Color(0xFFFCFBF7) else palette.onAccent
                            } else {
                                palette.textSecondary
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(chipBg)
                                    .clickable { selectedGroupIdx = idx }
                                    .padding(horizontal = 13.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = group.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = chipFg,
                                )
                            }
                        }
                    }
                }
            }

            // Recent icons strip (compact single row, hidden while searching)
            AnimatedVisibility(
                visible = !isSearching && recentIcons.isNotEmpty(),
                enter = EverthingMotion.expandVertical(),
                exit = EverthingMotion.shrinkVertical(),
            ) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "最近使用",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textTertiary,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        lazyRowItems(recentIcons, key = { "recent_${it.key}" }) { spec ->
                            val isSelected = spec.key == resolvedSelected
                            val request = remember(spec.key, iconPx) {
                                ImageRequest.Builder(context)
                                    .data(ItemIconCatalog.assetUriFor(spec.key))
                                    .memoryCacheKey("picker_icon_${spec.key}_$iconPx")
                                    .size(iconPx, iconPx)
                                    .crossfade(false)
                                    .build()
                            }
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (isSelected) palette.secondaryContainer else palette.background)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                1.5.dp,
                                                if (palette.isVintage) palette.stampAccent else palette.accent,
                                                RoundedCornerShape(13.dp),
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            recordRecentIconKey(context, spec.key)
                                            onSelect(spec.key)
                                            dismissAnd(onDismiss)
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            inspectedSpec = spec
                                        },
                                    )
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                AsyncImage(
                                    model = request,
                                    contentDescription = spec.label,
                                    modifier = Modifier.size(36.dp),
                                    contentScale = ContentScale.Fit,
                                    colorFilter = vintageImageColorFilter(palette),
                                )
                            }
                        }
                    }
                }
            }

            // Long-press icon name bar
            AnimatedVisibility(
                visible = inspectedSpec != null,
                enter = EverthingMotion.expandVertical(),
                exit = EverthingMotion.shrinkVertical(),
            ) {
                inspectedSpec?.let { spec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.secondaryContainer.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${spec.label} · ${spec.group}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "长按预览名称",
                            fontSize = 11.sp,
                            color = palette.textTertiary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Icons Grid (single persistent LazyVerticalGrid avoids recreation & flicker on group switch)
            if (filteredIcons.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "未找到相关图标",
                        fontSize = 14.sp,
                        color = palette.textSecondary,
                    )
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filteredIcons, key = { it.key }) { spec ->
                        val isSelected = spec.key == resolvedSelected
                        val selectedAccent = if (palette.isVintage) palette.stampAccent else palette.accent
                        val request = remember(spec.key, iconPx) {
                            ImageRequest.Builder(context)
                                .data(ItemIconCatalog.assetUriFor(spec.key))
                                .memoryCacheKey("picker_icon_${spec.key}_$iconPx")
                                .size(iconPx, iconPx)
                                .crossfade(false)
                                .build()
                        }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) palette.secondaryContainer else palette.background
                                )
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            1.8.dp,
                                            selectedAccent,
                                            RoundedCornerShape(16.dp),
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .combinedClickable(
                                    onClick = {
                                        recordRecentIconKey(context, spec.key)
                                        onSelect(spec.key)
                                        dismissAnd(onDismiss)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        inspectedSpec = spec
                                    },
                                )
                                .padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = request,
                                contentDescription = spec.label,
                                modifier = Modifier.size(56.dp),
                                contentScale = ContentScale.Fit,
                                colorFilter = vintageImageColorFilter(palette),
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(selectedAccent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = IosIcons.Check,
                                        contentDescription = "已选中",
                                        tint = if (palette.isVintage) Color(0xFFFCFBF7) else palette.onAccent,
                                        modifier = Modifier.size(11.dp),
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
