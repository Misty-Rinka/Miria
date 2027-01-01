package io.github.mistyrinka.miria.ui.screens

import io.github.mistyrinka.miria.ui.theme.buttonAccent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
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
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))

        Box(
            modifier = Modifier
                .size(38.dp)
                .tactilePress(onClick = onBack)
                .clip(CircleShape)
                .background(Color(0x12000000)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = MiriaColors.BodyDark,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.memory_title),
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            letterSpacing = (-0.5f).sp,
            color = MiriaColors.BodyDark
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.memory_subtitle),
            fontFamily = fontFamily,
            fontSize = 14.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.SecondaryText
        )

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.memory_storage_label),
                fontFamily = fontFamily,
                fontSize = 13.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.SecondaryText
            )

            MemoryModeCard(
                title = stringResource(R.string.memory_mode_on_device),
                description = stringResource(R.string.memory_mode_on_device_desc),
                icon = Icons.Rounded.PhoneAndroid,
                selected = storageMode == MemoryStorageMode.ON_DEVICE,
                onClick = { onSelectStorageMode(MemoryStorageMode.ON_DEVICE) }
            )
            MemoryModeCard(
                title = stringResource(R.string.memory_mode_cloud),
                description = stringResource(R.string.memory_mode_cloud_desc),
                icon = Icons.Rounded.CloudQueue,
                selected = storageMode == MemoryStorageMode.CLOUD_EMBEDDING,
                onClick = { onSelectStorageMode(MemoryStorageMode.CLOUD_EMBEDDING) }
            )

            // Auto-extract toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.Card)
                    .border(1.dp, Color(0x16000000), RoundedCornerShape(16.dp))
                    .clickable { onToggleAutoExtract(!autoExtractEnabled) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.memory_auto_extract),
                        fontFamily = fontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.memory_auto_extract_desc),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (autoExtractEnabled) MiriaColors.ChipSelectedPurple else MiriaColors.ChipUnselected)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (autoExtractEnabled) stringResource(R.string.privacy_enabled)
                        else stringResource(R.string.privacy_off),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                }
            }

            // Manual memory entry bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiriaColors.InputFill)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = stringResource(R.string.memory_add_placeholder),
                            fontFamily = fontFamily,
                            fontSize = 14.sp,
                            color = MiriaColors.Placeholder
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = fontFamily,
                            fontSize = 14.sp,
                            color = MiriaColors.BodyDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette.current.buttonAccent)
                        .clickable {
                            val trimmed = draft.trim()
                            if (trimmed.isNotEmpty()) {
                                onAddManualMemory(trimmed)
                                draft = ""
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.memory_add_action),
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                }
            }

            if (memories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.ChipUnselected)
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.memory_empty),
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
            } else {
                memories.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MiriaColors.Card)
                            .border(1.dp, Color(0x16000000), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = entry.content,
                                fontFamily = fontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = MiriaColors.BodyDark
                            )
                            Text(
                                text = "${entry.kind.name} · ${entry.source}",
                                fontFamily = fontFamily,
                                fontSize = 11.5.sp,
                                color = MiriaColors.SecondaryText
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.delete),
                            tint = MiriaColors.SecondaryText,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onDeleteMemory(entry.id) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = navBottom + 20.dp)
                .tactilePress(onClick = onBack)
                .clip(RoundedCornerShape(16.dp))
                .background(io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette.current.buttonAccent)
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.done),
                fontFamily = fontFamily,
                fontSize = 15.5.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
        }
    }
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
                color = if (selected) MiriaColors.BodyDark else Color(0x14000000),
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
                color = MiriaColors.SecondaryText,
                lineHeight = 17.sp
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = MiriaColors.BodyDark,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
