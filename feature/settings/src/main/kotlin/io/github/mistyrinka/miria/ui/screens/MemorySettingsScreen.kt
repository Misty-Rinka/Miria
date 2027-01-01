package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.buttonAccent
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun MemorySettingsScreen(
    memories: List<MemoryEntry>,
    storageMode: MemoryStorageMode,
    autoExtractEnabled: Boolean,
    onSelectStorageMode: (MemoryStorageMode) -> Unit,
    onToggleAutoExtract: (Boolean) -> Unit,
    onAddManualMemory: (String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onUpdateMemory: (MemoryEntry) -> Unit = {},
    onTogglePin: (MemoryEntry) -> Unit = { onUpdateMemory(it.copy(pinned = !it.pinned)) },
    onBulkDeleteMemories: (List<String>) -> Unit = { ids -> ids.forEach(onDeleteMemory) },
    onOpenSourceConversation: (String) -> Unit = {},
    onExportJson: () -> String = { "" },
    onImportJson: (String) -> Int = { 0 },
    initialEditingMemoryId: String? = null
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf<MemoryKind?>(null) }
    var draft by remember { mutableStateOf("") }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    var editingMemory by remember(initialEditingMemoryId, memories) {
        mutableStateOf(initialEditingMemoryId?.let { id -> memories.firstOrNull { it.id == id } })
    }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }

    val filtered = remember(memories, searchQuery, selectedKind) {
        val q = searchQuery.trim().lowercase()
        memories
            .filter { selectedKind == null || it.kind == selectedKind }
            .filter { q.isEmpty() || it.content.lowercase().contains(q) }
            .sortedWith(
                compareByDescending<MemoryEntry> { it.pinned }
                    .thenByDescending { it.importance }
                    .thenByDescending { maxOf(it.lastUsedAtMs, it.createdAtMs) }
            )
    }

    val activeEdit = editingMemory
    if (activeEdit != null) {
        MemoryDetailEditView(
            entry = activeEdit,
            onSave = { updated ->
                onUpdateMemory(updated)
                editingMemory = null
            },
            onDelete = {
                onDeleteMemory(activeEdit.id)
                editingMemory = null
            },
            onOpenSourceConversation = { cid ->
                editingMemory = null
                onOpenSourceConversation(cid)
            },
            onBack = { editingMemory = null },
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(statusTop + 14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiriaBackButton(onClick = onBack)
                Column {
                    Text(
                        text = stringResource(R.string.memory_what_miria_remembers),
                        fontFamily = fontFamily,
                        fontSize = 20.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.memory_count_summary, memories.size),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        color = MiriaColors.BodyDark.copy(alpha = 0.58f)
                    )
                }
            }
            if (memories.isNotEmpty()) {
                Text(
                    text = if (selectionMode) stringResource(R.string.memory_done_select) else stringResource(R.string.memory_manage_select),
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectionMode = !selectionMode
                            selectedIds = emptySet()
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MiriaColors.ChipUnselected)
                .border(1.dp, MiriaColors.BodyDark.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MiriaColors.BodyDark.copy(alpha = 0.58f),
                modifier = Modifier.size(18.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.memory_search_placeholder),
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        color = MiriaColors.BodyDark.copy(alpha = 0.58f)
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = fontFamily, fontSize = 14.sp, color = MiriaColors.BodyDark),
                    cursorBrush = SolidColor(MiriaColors.BodyDark),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        val filterOptions: List<Pair<MemoryKind?, Int>> = listOf(
            null to R.string.memory_filter_all,
            MemoryKind.CORE_FACT to R.string.memory_kind_fact,
            MemoryKind.PREFERENCE to R.string.memory_kind_preference,
            MemoryKind.PEOPLE to R.string.memory_kind_people,
            MemoryKind.EVENT to R.string.memory_kind_event
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filterOptions.forEach { (kind, labelRes) ->
                val isSelected = selectedKind == kind
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) MiriaColors.BodyDark else MiriaColors.ChipUnselected)
                        .clickable { selectedKind = kind }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(labelRes),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = miriaWeight(if (isSelected) FontWeight.SemiBold else FontWeight.Normal),
                        color = if (isSelected) MiriaColors.Card else MiriaColors.BodyDark
                    )
                }
            }
        }

        if (selectionMode) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiriaColors.ChipUnselected)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.memory_selected_count, selectedIds.size),
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    color = MiriaColors.BodyDark
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.memory_select_all),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        color = MiriaColors.BodyDark,
                        modifier = Modifier.clickable {
                            selectedIds = filtered.map { it.id }.toSet()
                        }
                    )
                    Text(
                        text = stringResource(R.string.memory_bulk_delete),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = if (selectedIds.isEmpty()) MiriaColors.BodyDark.copy(alpha = 0.58f) else Color(0xFFD9383A),
                        modifier = Modifier.clickable(enabled = selectedIds.isNotEmpty()) {
                            confirmBulkDelete = true
                        }
                    )
                }
            }
        }

        statusBanner?.let { msg ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = msg,
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.58f)
            )
        }

        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.ChipUnselected)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.memory_empty_state),
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        color = MiriaColors.BodyDark.copy(alpha = 0.58f)
                    )
                }
            } else {
                filtered.forEach { entry ->
                    val isChecked = entry.id in selectedIds
                    MemoryEntryCard(
                        entry = entry,
                        selectionMode = selectionMode,
                        selected = isChecked,
                        onClick = {
                            if (selectionMode) {
                                selectedIds = if (isChecked) selectedIds - entry.id else selectedIds + entry.id
                            } else {
                                editingMemory = entry
                            }
                        },
                        onTogglePin = { onTogglePin(entry) },
                        onDelete = { onDeleteMemory(entry.id) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MiriaColors.BodyDark.copy(alpha = 0.10f))
            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiriaColors.ChipUnselected)
                    .border(1.dp, MiriaColors.BodyDark.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (draft.isEmpty()) {
                        Text(
                            text = stringResource(R.string.memory_add_placeholder),
                            fontFamily = fontFamily,
                            fontSize = 13.5.sp,
                            color = MiriaColors.BodyDark.copy(alpha = 0.58f)
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        textStyle = TextStyle(fontFamily = fontFamily, fontSize = 13.5.sp, color = MiriaColors.BodyDark),
                        cursorBrush = SolidColor(MiriaColors.BodyDark),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiriaColors.BodyDark)
                        .clickable(enabled = draft.isNotBlank()) {
                            onAddManualMemory(draft.trim())
                            draft = ""
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.memory_add_button),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.Card
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiriaColors.ChipUnselected)
                        .clickable {
                            val jsonStr = onExportJson()
                            statusBanner = if (jsonStr.isNotBlank()) "JSON (" + memories.size + ")" else null
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(16.dp))
                    Text(
                        text = stringResource(R.string.memory_export_json),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        color = MiriaColors.BodyDark
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiriaColors.ChipUnselected)
                        .clickable { showImportDialog = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.FileUpload, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(16.dp))
                    Text(
                        text = stringResource(R.string.memory_import_json),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        color = MiriaColors.BodyDark
                    )
                }
            }

            Text(
                text = stringResource(R.string.memory_semantic_engine_section),
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                fontWeight = miriaWeight(FontWeight.Medium),
                color = MiriaColors.BodyDark.copy(alpha = 0.58f)
            )
            MemoryModeCard(
                title = stringResource(R.string.memory_mode_on_device_title),
                description = stringResource(R.string.memory_mode_on_device_desc),
                icon = Icons.Rounded.PhoneAndroid,
                selected = storageMode == MemoryStorageMode.ON_DEVICE,
                onClick = { onSelectStorageMode(MemoryStorageMode.ON_DEVICE) }
            )
            MemoryModeCard(
                title = stringResource(R.string.memory_mode_cloud_title),
                description = stringResource(R.string.memory_mode_cloud_desc),
                icon = Icons.Rounded.CloudQueue,
                selected = storageMode == MemoryStorageMode.CLOUD_EMBEDDING,
                onClick = { onSelectStorageMode(MemoryStorageMode.CLOUD_EMBEDDING) }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.ChipUnselected)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.memory_auto_extract_label),
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    color = MiriaColors.BodyDark,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = autoExtractEnabled, onCheckedChange = onToggleAutoExtract)
            }

            Spacer(Modifier.height(navBottom + 20.dp))
        }
    }

    if (confirmBulkDelete) {
        AlertDialog(
            onDismissRequest = { confirmBulkDelete = false },
            title = { Text(stringResource(R.string.memory_bulk_delete_confirm_title), fontFamily = fontFamily) },
            text = { Text(stringResource(R.string.memory_bulk_delete_confirm_body, selectedIds.size), fontFamily = fontFamily) },
            confirmButton = {
                TextButton(onClick = {
                    onBulkDeleteMemories(selectedIds.toList())
                    selectedIds = emptySet()
                    selectionMode = false
                    confirmBulkDelete = false
                }) {
                    Text(stringResource(R.string.memory_bulk_delete), color = Color(0xFFD9383A), fontFamily = fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBulkDelete = false }) {
                    Text(stringResource(R.string.cancel), fontFamily = fontFamily)
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(stringResource(R.string.memory_import_json), fontFamily = fontFamily) },
            text = {
                BasicTextField(
                    value = importJsonText,
                    onValueChange = { importJsonText = it },
                    textStyle = TextStyle(fontFamily = fontFamily, fontSize = 12.5.sp, color = MiriaColors.BodyDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MiriaColors.ChipUnselected)
                        .padding(10.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val count = onImportJson(importJsonText)
                    statusBanner = "Imported " + count
                    importJsonText = ""
                    showImportDialog = false
                }) {
                    Text(stringResource(R.string.memory_import_json), fontFamily = fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(stringResource(R.string.cancel), fontFamily = fontFamily)
                }
            }
        )
    }
}

@Composable
private fun MemoryEntryCard(
    entry: MemoryEntry,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MiriaColors.ChipUnselected)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MiriaColors.BodyDark else MiriaColors.BodyDark.copy(alpha = 0.10f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) MiriaColors.BodyDark else Color.Transparent)
                    .border(1.5.dp, MiriaColors.BodyDark, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MiriaColors.Card, modifier = Modifier.size(13.dp))
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(memoryKindLabelRes(entry.kind)),
                    fontFamily = fontFamily,
                    fontSize = 11.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MiriaColors.Card)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = stringResource(R.string.memory_importance_badge, entry.importance),
                    fontFamily = fontFamily,
                    fontSize = 11.sp,
                    color = MiriaColors.BodyDark.copy(alpha = 0.58f)
                )
                if (entry.pinned) {
                    Text(
                        text = stringResource(R.string.memory_pinned_badge),
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                }
            }
            Text(
                text = entry.content,
                fontFamily = fontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = MiriaColors.BodyDark,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!selectionMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = if (entry.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null,
                    tint = if (entry.pinned) MiriaColors.BodyDark else MiriaColors.BodyDark.copy(alpha = 0.58f),
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onTogglePin)
                )
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MiriaColors.BodyDark.copy(alpha = 0.58f),
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onDelete)
                )
            }
        }
    }
}

@Composable
fun MemoryDetailEditView(
    entry: MemoryEntry,
    onSave: (MemoryEntry) -> Unit,
    onDelete: () -> Unit,
    onOpenSourceConversation: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current

    var content by remember(entry.id) { mutableStateOf(entry.content) }
    var kind by remember(entry.id) { mutableStateOf(entry.kind) }
    var importance by remember(entry.id) { mutableStateOf(entry.importance.coerceIn(1, 10)) }
    var pinned by remember(entry.id) { mutableStateOf(entry.pinned) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(statusTop + 14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiriaBackButton(onClick = onBack)
                Text(
                    text = stringResource(R.string.memory_detail_title),
                    fontFamily = fontFamily,
                    fontSize = 19.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiriaColors.BodyDark)
                    .clickable(enabled = content.isNotBlank()) {
                        onSave(entry.copy(content = content.trim(), kind = kind, importance = importance, pinned = pinned))
                    }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(R.string.memory_save_button),
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.Card
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.memory_content_label),
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.58f)
            )
            BasicTextField(
                value = content,
                onValueChange = { content = it },
                textStyle = TextStyle(fontFamily = fontFamily, fontSize = 15.sp, lineHeight = 22.sp, color = MiriaColors.BodyDark),
                cursorBrush = SolidColor(MiriaColors.BodyDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.ChipUnselected)
                    .border(1.dp, MiriaColors.BodyDark.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            )

            Text(
                text = stringResource(R.string.memory_type_label),
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.58f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(MemoryKind.CORE_FACT, MemoryKind.PREFERENCE, MemoryKind.PEOPLE, MemoryKind.EVENT).forEach { k ->
                    val sel = kind == k
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) MiriaColors.BodyDark else MiriaColors.ChipUnselected)
                            .clickable { kind = k }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = stringResource(memoryKindLabelRes(k)),
                            fontFamily = fontFamily,
                            fontSize = 13.sp,
                            color = if (sel) MiriaColors.Card else MiriaColors.BodyDark
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.ChipUnselected)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.memory_importance_label, importance),
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    color = MiriaColors.BodyDark
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 8, 10).forEach { level ->
                        val sel = importance == level
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) MiriaColors.BodyDark else MiriaColors.Card)
                                .clickable { importance = level }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = level.toString(),
                                fontFamily = fontFamily,
                                fontSize = 12.5.sp,
                                color = if (sel) MiriaColors.Card else MiriaColors.BodyDark
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.ChipUnselected)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.memory_pin_label),
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.memory_pin_desc),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        color = MiriaColors.BodyDark.copy(alpha = 0.58f)
                    )
                }
                Switch(checked = pinned, onCheckedChange = { pinned = it })
            }

            val sourceCid = entry.sourceConversationId
            if (!sourceCid.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.ChipUnselected)
                        .clickable { onOpenSourceConversation(sourceCid) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Forum, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.memory_view_source_conversation),
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        color = MiriaColors.BodyDark
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0x44D9383A), RoundedCornerShape(14.dp))
                    .clickable(onClick = onDelete)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.memory_delete_single),
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = Color(0xFFD9383A)
                )
            }

            Spacer(Modifier.height(navBottom + 20.dp))
        }
    }
}

private fun memoryKindLabelRes(kind: MemoryKind): Int = when (kind) {
    MemoryKind.CORE_FACT -> R.string.memory_kind_fact
    MemoryKind.PREFERENCE -> R.string.memory_kind_preference
    MemoryKind.PEOPLE -> R.string.memory_kind_people
    MemoryKind.EVENT -> R.string.memory_kind_event
    MemoryKind.NOTE -> R.string.memory_kind_fact
}

@Composable
internal fun MemoryModeCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) MiriaColors.Card else MiriaColors.ChipUnselected)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MiriaColors.BodyDark else MiriaColors.BodyDark.copy(alpha = 0.10f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MiriaColors.BodyDark,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontFamily = fontFamily,
                fontSize = 14.5.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Text(
                text = description,
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.58f)
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MiriaColors.BodyDark,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
