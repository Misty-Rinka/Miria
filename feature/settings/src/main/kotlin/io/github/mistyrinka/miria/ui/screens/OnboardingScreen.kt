package io.github.mistyrinka.miria.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.ProviderType
import io.github.mistyrinka.miria.data.MiriaFontWeightSetting
import io.github.mistyrinka.miria.data.MiriaLanguageOption
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.MiriaSoftButton
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaCharacterPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * 5-step Iris-style restrained first-run onboarding flow:
 * 0: Welcome with companion avatar + skip/demo option
 * 1: Choose AI provider (OpenAI-compatible / Anthropic / Gemini)
 * 2: Enter API key (+ Base URL / model, clipboard paste, Test connection)
 * 3: Memory storage choice (On-device vs Cloud embeddings)
 * 4: Optional language & font weight quick pick -> Finish into Chat
 */
@Composable
fun OnboardingScreen(
    palette: MiriaCharacterPalette,
    languageOption: MiriaLanguageOption,
    fontWeightSetting: MiriaFontWeightSetting,
    initialStep: Int = 0,
    onSelectLanguage: (MiriaLanguageOption) -> Unit,
    onSelectFontWeight: (MiriaFontWeightSetting) -> Unit,
    onTestConnection: suspend (ProviderConfig, String) -> ConnectionTestResult,
    onSkipDemoMode: () -> Unit,
    permissionStatus: MiriaPermissionStatus = MiriaPermissionStatus(),
    onGrantPermission: (String) -> Unit = {},
    onGrantAllPermissions: () -> Unit = {},
    onComplete: (provider: ProviderConfig?, apiKey: String, memoryMode: MemoryStorageMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(initialStep.coerceIn(0, 5)) }
    var selectedType by remember { mutableStateOf(ProviderType.OPENAI_COMPATIBLE) }
    var baseUrl by remember { mutableStateOf(ProviderType.OPENAI_COMPATIBLE.defaultBaseUrl) }
    var modelName by remember { mutableStateOf(ProviderType.OPENAI_COMPATIBLE.defaultModel) }
    var apiKey by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<ConnectionTestResult?>(null) }
    var memoryMode by remember { mutableStateOf(MemoryStorageMode.ON_DEVICE) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.chatBackground())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(Modifier.height(statusTop + 18.dp))

            // Minimal step progress dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(6) { idx ->
                    val active = idx == step
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = if (active) 22.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MiriaColors.BodyDark
                                else MiriaColors.BodyDark.copy(alpha = 0.18f)
                            )
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInHorizontally(tween(MiriaMotion.SUMMARY_MS, easing = MiriaMotion.Easing)) {
                        if (forward) it / 4 else -it / 4
                    } + fadeIn(tween(MiriaMotion.SUMMARY_MS, easing = MiriaMotion.Easing))) togetherWith
                        (slideOutHorizontally(tween(MiriaMotion.SUMMARY_MS, easing = MiriaMotion.Easing)) {
                            if (forward) -it / 4 else it / 4
                        } + fadeOut(tween(220, easing = MiriaMotion.Easing)))
                },
                label = "onboardingStep",
                modifier = Modifier.weight(1f)
            ) { currentStep ->
                when (currentStep) {
                    // Step 0: Welcome
                    0 -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            PlaceholderAvatar(
                                palette = palette,
                                fadeBottom = true,
                                cropLeft = false,
                                verticalCenterFraction = 0.50f,
                                modifier = Modifier.size(210.dp)
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.onboarding_welcome_title),
                                fontFamily = fontFamily,
                                fontSize = 26.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                letterSpacing = (-0.5f).sp,
                                color = MiriaColors.BodyDark,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.onboarding_welcome_body),
                                fontFamily = fontFamily,
                                fontSize = 15.sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = MiriaColors.SecondaryText,
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }

                    // Step 1: Permissions review
                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.perm_title),
                                fontFamily = fontFamily,
                                fontSize = 24.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                letterSpacing = (-0.5f).sp,
                                color = MiriaColors.BodyDark
                            )
                            Text(
                                text = stringResource(R.string.perm_subtitle),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = MiriaColors.SecondaryText,
                                lineHeight = 20.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            PermissionsReviewContent(status = permissionStatus, onGrant = onGrantPermission)
                            Spacer(Modifier.height(4.dp))
                            val optionalPending = permissionStatus.notifications == PermissionGrantState.NOT_GRANTED ||
                                permissionStatus.microphone == PermissionGrantState.NOT_GRANTED ||
                                permissionStatus.location == PermissionGrantState.NOT_GRANTED
                            if (optionalPending) {
                            MiriaSoftButton(
                                text = stringResource(R.string.perm_grant_all),
                                onClick = onGrantAllPermissions,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = stringResource(R.string.perm_later),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = MiriaColors.SecondaryText,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .clickable { step = 2 }
                                    .padding(vertical = 6.dp, horizontal = 12.dp)
                            )
                            } else {
                                Text(
                                    text = stringResource(R.string.perm_all_ready),
                                    fontFamily = fontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = miriaWeight(FontWeight.Medium),
                                    color = MiriaColors.SecondaryText,
                                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Step 2: Choose provider
                    2 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.onboarding_provider_title),
                                fontFamily = fontFamily,
                                fontSize = 24.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.BodyDark
                            )
                            Text(
                                text = stringResource(R.string.onboarding_provider_subtitle),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = MiriaColors.SecondaryText
                            )
                            Spacer(Modifier.height(6.dp))

                            ProviderOptionCard(
                                title = stringResource(R.string.provider_openai_name),
                                hint = stringResource(R.string.provider_openai_hint),
                                selected = selectedType == ProviderType.OPENAI_COMPATIBLE,
                                onClick = {
                                    selectedType = ProviderType.OPENAI_COMPATIBLE
                                    baseUrl = selectedType.defaultBaseUrl
                                    modelName = selectedType.defaultModel
                                    testResult = null
                                }
                            )
                            ProviderOptionCard(
                                title = stringResource(R.string.provider_anthropic_name),
                                hint = stringResource(R.string.provider_anthropic_hint),
                                selected = selectedType == ProviderType.ANTHROPIC,
                                onClick = {
                                    selectedType = ProviderType.ANTHROPIC
                                    baseUrl = selectedType.defaultBaseUrl
                                    modelName = selectedType.defaultModel
                                    testResult = null
                                }
                            )
                            ProviderOptionCard(
                                title = stringResource(R.string.provider_gemini_name),
                                hint = stringResource(R.string.provider_gemini_hint),
                                selected = selectedType == ProviderType.GEMINI,
                                onClick = {
                                    selectedType = ProviderType.GEMINI
                                    baseUrl = selectedType.defaultBaseUrl
                                    modelName = selectedType.defaultModel
                                    testResult = null
                                }
                            )
                        }
                    }

                    // Step 3: Enter API Key + Base URL / Model + Test Connection
                    3 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.onboarding_key_title),
                                fontFamily = fontFamily,
                                fontSize = 24.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.BodyDark
                            )
                            Text(
                                text = stringResource(R.string.onboarding_key_subtitle),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = MiriaColors.SecondaryText,
                                lineHeight = 20.sp
                            )

                            Spacer(Modifier.height(4.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.models_api_key),
                                        fontFamily = fontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = miriaWeight(FontWeight.SemiBold),
                                        color = MiriaColors.SecondaryText
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MiriaColors.Card)
                                            .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x18000000)), RoundedCornerShape(8.dp))
                                            .clickable {
                                                clipboard.getText()?.text?.trim()?.let { apiKey = it }
                                            }
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentPaste,
                                            contentDescription = null,
                                            tint = MiriaColors.BodyDark,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.models_paste_key),
                                            fontFamily = fontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = miriaWeight(FontWeight.Medium),
                                            color = MiriaColors.BodyDark
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MiriaColors.Card)
                                        .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x1A000000)), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 13.dp)
                                ) {
                                    BasicTextField(
                                        value = apiKey,
                                        onValueChange = { apiKey = it },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        textStyle = TextStyle(
                                            fontFamily = fontFamily,
                                            fontSize = 14.5.sp,
                                            color = MiriaColors.BodyDark
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (selectedType == ProviderType.OPENAI_COMPATIBLE) {
                                LabeledField(
                                    label = stringResource(R.string.models_base_url),
                                    value = baseUrl,
                                    onValueChange = { baseUrl = it }
                                )
                            }
                            LabeledField(
                                label = stringResource(R.string.models_model_name),
                                value = modelName,
                                onValueChange = { modelName = it }
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MiriaColors.Card)
                                    .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x22000000)), RoundedCornerShape(14.dp))
                                    .clickable(enabled = !testing) {
                                        val draft = ProviderConfig(
                                            id = "onboarding_test",
                                            displayName = selectedType.name,
                                            type = selectedType,
                                            baseUrl = baseUrl.trim(),
                                            modelName = modelName.trim()
                                        )
                                        testing = true
                                        testResult = null
                                        scope.launch {
                                            testResult = onTestConnection(draft, apiKey.trim())
                                            testing = false
                                        }
                                    }
                                    .padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (testing) stringResource(R.string.models_testing)
                                    else stringResource(R.string.models_test_connection),
                                    fontFamily = fontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = miriaWeight(FontWeight.SemiBold),
                                    color = MiriaColors.BodyDark
                                )
                            }

                            testResult?.let { r ->
                                Text(
                                    text = if (r.success) stringResource(R.string.models_test_ok, r.latencyMs)
                                    else stringResource(R.string.models_test_failed, r.message),
                                    fontFamily = fontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = miriaWeight(FontWeight.Medium),
                                    color = if (r.success) (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFA9E5BE) else Color(0xFF1F6E43)) else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFFF9C9C) else Color(0xFFB3261E))
                                )
                            }
                        }
                    }

                    // Step 4: Memory storage choice
                    4 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.onboarding_memory_title),
                                fontFamily = fontFamily,
                                fontSize = 24.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.BodyDark
                            )
                            Text(
                                text = stringResource(R.string.onboarding_memory_subtitle),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = MiriaColors.SecondaryText
                            )
                            Spacer(Modifier.height(6.dp))
                            MemoryModeCard(
                                title = stringResource(R.string.memory_mode_on_device),
                                description = stringResource(R.string.memory_mode_on_device_desc),
                                icon = Icons.Rounded.PhoneAndroid,
                                selected = memoryMode == MemoryStorageMode.ON_DEVICE,
                                onClick = { memoryMode = MemoryStorageMode.ON_DEVICE }
                            )
                            MemoryModeCard(
                                title = stringResource(R.string.memory_mode_cloud),
                                description = stringResource(R.string.memory_mode_cloud_desc),
                                icon = Icons.Rounded.CloudQueue,
                                selected = memoryMode == MemoryStorageMode.CLOUD_EMBEDDING,
                                onClick = { memoryMode = MemoryStorageMode.CLOUD_EMBEDDING }
                            )
                        }
                    }

                    // Step 5: Optional Language + Font Weight quick pick
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.onboarding_appearance_title),
                                fontFamily = fontFamily,
                                fontSize = 24.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.BodyDark
                            )
                            Text(
                                text = stringResource(R.string.onboarding_appearance_subtitle),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = MiriaColors.SecondaryText
                            )

                            Text(
                                text = stringResource(R.string.drawer_language),
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.SecondaryText
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                MiriaLanguageOption.entries.forEach { opt ->
                                    val selected = opt == languageOption
                                    val label = if (opt == MiriaLanguageOption.FOLLOW_SYSTEM) {
                                        stringResource(R.string.language_follow_system)
                                    } else {
                                        opt.nativeLabel
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) MiriaColors.Card else MiriaColors.ChipUnselected)
                                            .border(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) MiriaColors.BodyDark else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x12000000)),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable { onSelectLanguage(opt) }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = fontFamily,
                                            fontSize = 14.5.sp,
                                            fontWeight = miriaWeight(if (selected) FontWeight.SemiBold else FontWeight.Medium),
                                            color = MiriaColors.BodyDark
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MiriaColors.BodyDark,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.display_font_title),
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.SecondaryText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    MiriaFontWeightSetting.FOLLOW_SYSTEM,
                                    MiriaFontWeightSetting.LIGHT,
                                    MiriaFontWeightSetting.REGULAR,
                                    MiriaFontWeightSetting.MEDIUM,
                                    MiriaFontWeightSetting.BOLD
                                ).forEach { w ->
                                    val selected = w == fontWeightSetting
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) MiriaColors.BodyDark else if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF1E2230) else Color.White)
                                            .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x16000000)), RoundedCornerShape(12.dp))
                                            .clickable { onSelectFontWeight(w) }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (w == MiriaFontWeightSetting.FOLLOW_SYSTEM) "Auto" else w.labelZh,
                                            fontFamily = fontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = miriaWeight(FontWeight.SemiBold),
                                            color = if (selected) MiriaColors.Card else MiriaColors.BodyDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom action controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = navBottom + 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (step == 0) {
                    MiriaSoftButton(
                        text = stringResource(R.string.onboarding_get_started),
                        onClick = { step = 1 },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.onboarding_skip_demo),
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.SecondaryText,
                        modifier = Modifier
                            .clickable(onClick = onSkipDemoMode)
                            .padding(vertical = 6.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .tactilePress(onClick = { step = (step - 1).coerceAtLeast(0) })
                                .clip(RoundedCornerShape(16.dp))
                                .background(MiriaColors.ChipUnselected)
                                .padding(vertical = 15.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.back),
                                fontFamily = fontFamily,
                                fontSize = 15.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.BodyDark
                            )
                        }
                        MiriaSoftButton(
                            text = if (step < 5) stringResource(R.string.next)
                            else stringResource(R.string.onboarding_finish),
                            onClick = {
                                if (step < 5) {
                                    step++
                                } else {
                                    val provider = if (apiKey.isNotBlank() || baseUrl.isNotBlank()) {
                                        ProviderConfig(
                                            id = UUID.randomUUID().toString(),
                                            displayName = when (selectedType) {
                                                ProviderType.OPENAI_COMPATIBLE -> "OpenAI"
                                                ProviderType.ANTHROPIC -> "Anthropic"
                                                ProviderType.GEMINI -> "Gemini"
                                            },
                                            type = selectedType,
                                            baseUrl = baseUrl.trim().ifBlank { selectedType.defaultBaseUrl },
                                            modelName = modelName.trim().ifBlank { selectedType.defaultModel }
                                        )
                                    } else {
                                        null
                                    }
                                    onComplete(provider, apiKey.trim(), memoryMode)
                                }
                            },
                            modifier = Modifier.weight(2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderOptionCard(
    title: String,
    hint: String,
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
                color = if (selected) MiriaColors.BodyDark else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x14000000)),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                fontFamily = fontFamily,
                fontSize = 15.5.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Text(
                text = hint,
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
