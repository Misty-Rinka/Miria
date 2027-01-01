package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.availableModels
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun MiriaModelChip(
    model: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    multiple: Boolean = false
) {
    val dark = LocalMiriaDark.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (isSelected) MiriaColors.ChipSelectedPurple
                else if (dark) Color(0xFF1E2230) else Color.White
            )
            .border(
                1.dp,
                if (isSelected) MiriaColors.BodyDark.copy(alpha = 0.55f)
                else if (dark) Color(0xFF474D5E) else Color(0x18000000),
                shape
            )
            .semantics { selected = isSelected }
            .clickable(role = if (multiple) Role.Checkbox else Role.RadioButton, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp)
    ) {
        Text(
            text = if (isSelected) "✓ $model" else model,
            fontFamily = LocalMiriaFontFamily.current,
            fontSize = 12.5.sp,
            fontWeight = miriaWeight(if (isSelected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (dark) Color(0xFFE8ECF4) else MiriaColors.BodyDark
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MiriaModelChips(
    models: List<String>,
    selectedModels: List<String>,
    onSelect: (String) -> Unit,
    multiple: Boolean = false,
    enabled: Boolean = true
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        models.forEach { model ->
            MiriaModelChip(
                model = model,
                isSelected = model in selectedModels,
                onClick = { if (enabled) onSelect(model) },
                multiple = multiple
            )
        }
    }
}

@Composable
fun MiriaModelSwitcher(
    providers: List<ProviderConfig>,
    activeProviderId: String?,
    onSwitchModel: (String, String) -> Unit,
    onManageModels: () -> Unit,
    enabled: Boolean = true
) {
    val font = LocalMiriaFontFamily.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.models_switch_title),
            fontFamily = font,
            fontSize = 15.5.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.BodyDark
        )
        if (providers.isEmpty()) {
            Text(
                text = stringResource(R.string.models_switch_empty),
                fontFamily = font,
                fontSize = 13.5.sp,
                color = MiriaColors.SecondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onManageModels)
                    .padding(vertical = 8.dp)
            )
        } else {
            providers.forEach { provider ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = provider.displayName,
                        fontFamily = font,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.SecondaryText
                    )
                    MiriaModelChips(
                        models = provider.availableModels(),
                        selectedModels = if (provider.id == activeProviderId) listOf(provider.modelName) else emptyList(),
                        onSelect = { onSwitchModel(provider.id, it) },
                        enabled = enabled
                    )
                }
            }
        }
    }
}
