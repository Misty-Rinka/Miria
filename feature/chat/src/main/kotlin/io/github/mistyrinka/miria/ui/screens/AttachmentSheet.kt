package io.github.mistyrinka.miria.ui.screens

import io.github.mistyrinka.miria.ui.theme.buttonAccent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.mistyrinka.miria.core.designsystem.R
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.pt

/**
 * Restrained glass/feathered attachment sheet triggered by the '+' button.
 */
@Composable
fun AttachmentSheet(
    onDismiss: () -> Unit,
    onSelectAttachment: (String) -> Unit,
    onStartCallDemo: () -> Unit,
    onTryBrowserDemo: () -> Unit = {},
    modifier: Modifier = Modifier,
    providers: List<io.github.mistyrinka.miria.core.model.ProviderConfig> = emptyList(),
    activeProviderId: String? = null,
    onSwitchModel: ((String, String) -> Unit)? = null,
    onManageModels: () -> Unit = {},
    canSwitchModel: Boolean = true,
    tokenSaverEnabled: Boolean = false,
    tokenSaverRecentTurns: Int = 6,
    onToggleTokenSaver: ((Boolean) -> Unit)? = null,
    onViewSummary: (() -> Unit)? = null
) {
    val palette = LocalMiriaPalette.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1F1C2E).copy(alpha = 0.16f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.pt)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .clip(RoundedCornerShape(topStart = 36.pt, topEnd = 36.pt))
                .background(MiriaColors.Sheet.copy(alpha = 0.96f))
                .border(
                    width = 1.dp,
                    color = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF343948) else Color(0xFFECEAF3),
                    shape = RoundedCornerShape(topStart = 36.pt, topEnd = 36.pt)
                )
                .padding(horizontal = 20.pt)
                .then(
                    if (onSwitchModel != null) {
                        Modifier
                            .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.85f).dp)
                            .verticalScroll(rememberScrollState())
                    } else Modifier
                )
                .padding(bottom = navBottom + 26.pt),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.pt))

            // Grabber bar
            Box(
                modifier = Modifier
                    .size(width = 56.pt, height = 4.pt)
                    .clip(CircleShape)
                    .background(Color(0xFFC8C7CE))
            )

            Spacer(modifier = Modifier.height(14.pt))

            // Header
            Box(modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else Color(0xFF3E3D45),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(20.pt)
                        .tactilePress(onClick = onDismiss)
                )

                Text(
                    text = stringResource(R.string.attach_title),
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                    letterSpacing = (-0.015).em,
                    color = MiriaColors.BodyDark,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(20.pt))

            if (onSwitchModel != null) {
                io.github.mistyrinka.miria.ui.components.MiriaModelSwitcher(
                    providers = providers,
                    activeProviderId = activeProviderId,
                    onSwitchModel = onSwitchModel,
                    onManageModels = onManageModels,
                    enabled = canSwitchModel
                )
                Spacer(modifier = Modifier.height(if (onToggleTokenSaver != null) 14.pt else 20.pt))
            }

            if (onToggleTokenSaver != null) {
                val dark = io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.pt))
                        .background(MiriaColors.CardMuted)
                        .border(1.dp, if (dark) Color(0xFF3E4455) else Color(0x14000000), RoundedCornerShape(18.pt))
                        .padding(horizontal = 14.pt, vertical = 10.pt),
                    verticalArrangement = Arrangement.spacedBy(6.pt)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.pt)) {
                            Text(
                                text = stringResource(R.string.token_saver_title),
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MiriaColors.BodyDark
                            )
                            Text(
                                text = if (tokenSaverEnabled) {
                                    stringResource(R.string.token_saver_sheet_subtitle_on, tokenSaverRecentTurns)
                                } else {
                                    stringResource(R.string.token_saver_sheet_subtitle_off)
                                },
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 12.sp,
                                color = MiriaColors.SecondaryText
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = tokenSaverEnabled,
                            onCheckedChange = onToggleTokenSaver
                        )
                    }
                    if (onViewSummary != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.pt))
                                .clickable(onClick = onViewSummary)
                                .padding(vertical = 4.pt),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.token_saver_view_summary),
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = MiriaColors.BodyDark
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MiriaColors.SecondaryText,
                                modifier = Modifier.size(18.pt)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.pt))
            }

            // 2x2 feathered quick tiles: Photos, Camera, Files, Location
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.pt)
            ) {
                AttachmentTile(
                    icon = Icons.Outlined.PhotoLibrary,
                    label = stringResource(R.string.attach_photos),
                    tint = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else palette.micStroke,
                    onClick = { onSelectAttachment("Photo attached") },
                    modifier = Modifier.weight(1f)
                )
                AttachmentTile(
                    icon = Icons.Outlined.PhotoCamera,
                    label = stringResource(R.string.attach_camera),
                    tint = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else palette.micStroke,
                    onClick = { onSelectAttachment("Camera snapshot") },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.pt))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.pt)
            ) {
                AttachmentTile(
                    icon = Icons.Outlined.Description,
                    label = stringResource(R.string.attach_files),
                    tint = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else palette.micStroke,
                    onClick = { onSelectAttachment("Document attached") },
                    modifier = Modifier.weight(1f)
                )
                AttachmentTile(
                    icon = Icons.Outlined.LocationOn,
                    label = stringResource(R.string.attach_location),
                    tint = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else palette.micStroke,
                    onClick = { onSelectAttachment("Current location") },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.pt))

            // Quick AI browser demo prompt row
            MiriaFeatheredPill(
                color = MiriaColors.OptionRow,
                cornerRadius = 18.pt,
                featherRadius = 6.dp,
                inset = 1.5.dp,
                contentPadding = PaddingValues(horizontal = 14.pt, vertical = 12.pt),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.pt)
                    .tactilePress(onClick = onTryBrowserDemo)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.attach_browser_demo),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = MiriaColors.BodyDark,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else Color(0xFF56555E),
                        modifier = Modifier.size(18.pt)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.pt))

            // Call assistant action row
            MiriaFeatheredPill(
                color = palette.buttonAccent.copy(alpha = 0.55f),
                cornerRadius = 18.pt,
                featherRadius = 6.dp,
                inset = 1.5.dp,
                contentPadding = PaddingValues(horizontal = 14.pt, vertical = 12.pt),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.pt)
                    .tactilePress(onClick = onStartCallDemo)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.pt)
                                .clip(CircleShape)
                                .background(MiriaColors.Card),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                tint = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else palette.micStroke,
                                modifier = Modifier.size(16.pt)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.pt))
                        Text(
                            text = stringResource(R.string.attach_call),
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            letterSpacing = (-0.015).em,
                            color = MiriaColors.BodyDark
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else Color(0xFF56555E),
                        modifier = Modifier.size(18.pt)
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachmentTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MiriaFeatheredPill(
        color = MiriaColors.OptionRow,
        cornerRadius = 20.pt,
        featherRadius = 6.dp,
        inset = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 14.pt, vertical = 14.pt),
        modifier = modifier
            .height(66.pt)
            .tactilePress(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.pt)
                    .clip(CircleShape)
                    .background(MiriaColors.Card),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(18.pt)
                )
            }
            Spacer(modifier = Modifier.width(11.pt))
            Text(
                text = label,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                letterSpacing = (-0.015).em,
                color = MiriaColors.BodyDark
            )
        }
    }
}
