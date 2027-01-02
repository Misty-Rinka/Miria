package io.github.mistyrinka.miria.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.CharacterAvatarAssets
import io.github.mistyrinka.miria.core.model.CharacterIndexEntry
import io.github.mistyrinka.miria.core.model.CharacterManifest
import io.github.mistyrinka.miria.core.model.InstalledCharacter
import io.github.mistyrinka.miria.data.CharacterManifestValidator
import io.github.mistyrinka.miria.data.CharacterStoreClient
import io.github.mistyrinka.miria.data.CharacterUploadPrResult
import io.github.mistyrinka.miria.data.GitHubAccount
import io.github.mistyrinka.miria.data.GitHubDeviceCodeResponse
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaCharacterPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CharacterHubTab { CURRENT, STORE, UPLOAD }

data class GitHubUploadUiState(
    val clientIdConfigured: Boolean = false,
    val boundAccount: GitHubAccount? = null,
    val deviceCode: GitHubDeviceCodeResponse? = null,
    val isAuthorizing: Boolean = false,
    val authError: String? = null,
    val isUploading: Boolean = false,
    val uploadError: String? = null,
    val prResult: CharacterUploadPrResult? = null
)

@Composable
fun CharacterHubScreen(
    selectedPalette: MiriaCharacterPalette,
    onSelectPalette: (MiriaCharacterPalette) -> Unit,
    catalog: List<CharacterIndexEntry>,
    installed: List<InstalledCharacter>,
    activeCharacterId: String,
    isStoreLoading: Boolean = false,
    storeErrorMessage: String? = null,
    installingCharacterId: String? = null,
    installErrorMessage: String? = null,
    disclaimerAccepted: Boolean = false,
    onAcceptDisclaimer: () -> Unit = {},
    onOpenReportIssue: () -> Unit = {},
    onRefreshCatalog: () -> Unit = {},
    onLoadPreviewBytes: suspend (CharacterIndexEntry) -> ByteArray? = { null },
    onInstallFromStore: (CharacterIndexEntry) -> Unit = {},
    onApplyCharacter: (String) -> Unit = {},
    onUninstallCharacter: (String) -> Unit = {},
    onResetToDefault: () -> Unit = {},
    onCreateLocalCharacter: (CharacterManifest) -> Unit = {},
    githubState: GitHubUploadUiState = GitHubUploadUiState(),
    onStartGitHubBind: () -> Unit = {},
    onCancelGitHubBind: () -> Unit = {},
    onOpenGitHubDevicePage: (String) -> Unit = {},
    onUnbindGitHub: () -> Unit = {},
    onUploadToGitHub: (CharacterManifest) -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
    initialTab: CharacterHubTab = CharacterHubTab.CURRENT,
    initialDetailEntry: CharacterIndexEntry? = null,
    onBack: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val langTag = stringResource(R.string.miria_locale)
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedDetail by remember(initialDetailEntry) { mutableStateOf(initialDetailEntry) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var showDisclaimerSheet by remember { mutableStateOf(false) }

    // Cache decoded preview bitmaps across tab/scroll recompositions
    val previewBitmaps = remember { mutableStateMapOf<String, ImageBitmap?>() }
    val previewFailed = remember { mutableStateMapOf<String, Boolean>() }

    // If user is inspecting a store character detail, render detail view with back to hub
    val detailEntry = selectedDetail
    if (detailEntry != null) {
        LaunchedEffect(detailEntry.id) {
            if (!previewBitmaps.containsKey(detailEntry.id) && previewFailed[detailEntry.id] != true) {
                val bytes = onLoadPreviewBytes(detailEntry)
                val bmp = bytes?.let { decodeBitmapSafely(it) }
                if (bmp != null) {
                    previewBitmaps[detailEntry.id] = bmp
                } else {
                    previewFailed[detailEntry.id] = true
                }
            }
        }
        val isInstalled = installed.any { it.manifest.id == detailEntry.id }
        val isActive = activeCharacterId == detailEntry.id
        val isInstalling = installingCharacterId == detailEntry.id
        CharacterHubDetailView(
            entry = detailEntry,
            langTag = langTag,
            previewBitmap = previewBitmaps[detailEntry.id],
            previewLoadFailed = previewFailed[detailEntry.id] == true,
            isInstalled = isInstalled,
            isActive = isActive,
            isInstalling = isInstalling,
            installError = if (installErrorMessage != null && !isInstalling) installErrorMessage else null,
            onInstall = { onInstallFromStore(detailEntry) },
            onApply = { onApplyCharacter(detailEntry.id) },
            onUninstall = { onUninstallCharacter(detailEntry.id) },
            onReportIssue = onOpenReportIssue,
            onBack = { selectedDetail = null }
        )
        return
    }

    if (showDisclaimerSheet) {
        CharacterStoreDisclaimerView(
            requiresAcceptance = !disclaimerAccepted,
            onAccept = {
                onAcceptDisclaimer()
                showDisclaimerSheet = false
            },
            onOpenReportIssue = onOpenReportIssue,
            onBack = { showDisclaimerSheet = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header with back button + title
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiriaBackButton(onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.character_hub_title),
                fontFamily = font,
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiriaColors.BodyDark,
                modifier = Modifier.weight(1f)
            )
            if (activeTab == CharacterHubTab.STORE && disclaimerAccepted) {
                IconButton(onClick = { showDisclaimerSheet = true }) {
                    Icon(Icons.Outlined.Flag, contentDescription = stringResource(R.string.store_disclaimer_title), tint = MiriaColors.SecondaryText)
                }
                IconButton(onClick = onRefreshCatalog) {
                    Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.character_store_refresh), tint = MiriaColors.BodyDark)
                }
            }
        }

        // 3-tab segmented switcher: Current / Store / Create & Upload
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                CharacterHubTab.CURRENT to stringResource(R.string.character_hub_tab_current),
                CharacterHubTab.STORE to stringResource(R.string.character_hub_tab_store),
                CharacterHubTab.UPLOAD to stringResource(R.string.character_hub_tab_upload)
            ).forEach { (tab, label) ->
                val selected = activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) MiriaColors.BodyDark else Color.Transparent)
                        .clickable { activeTab = tab }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = font,
                        fontSize = 13.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) MiriaColors.Card else MiriaColors.SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when (activeTab) {
            CharacterHubTab.CURRENT -> {
                CharacterCurrentTab(
                    selectedPalette = selectedPalette,
                    onSelectPalette = onSelectPalette,
                    installed = installed,
                    activeCharacterId = activeCharacterId,
                    langTag = langTag,
                    onApplyCharacter = onApplyCharacter,
                    onUninstallCharacter = onUninstallCharacter,
                    onResetToDefault = onResetToDefault
                )
            }

            CharacterHubTab.STORE -> {
                if (!disclaimerAccepted) {
                    CharacterStoreDisclaimerView(
                        requiresAcceptance = true,
                        onAccept = onAcceptDisclaimer,
                        onOpenReportIssue = onOpenReportIssue,
                        onBack = { activeTab = CharacterHubTab.CURRENT }
                    )
                } else {
                    CharacterStoreBrowseTab(
                        catalog = catalog,
                        installed = installed,
                        activeCharacterId = activeCharacterId,
                        langTag = langTag,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        selectedTag = selectedTag,
                        onSelectTag = { selectedTag = it },
                        isLoading = isStoreLoading,
                        errorMessage = storeErrorMessage,
                        installingCharacterId = installingCharacterId,
                        installErrorMessage = installErrorMessage,
                        previewBitmaps = previewBitmaps,
                        previewFailed = previewFailed,
                        onLoadPreviewBytes = onLoadPreviewBytes,
                        onRefresh = onRefreshCatalog,
                        onOpenDetail = { selectedDetail = it }
                    )
                }
            }

            CharacterHubTab.UPLOAD -> {
                CharacterUploadTab(
                    githubState = githubState,
                    onStartGitHubBind = onStartGitHubBind,
                    onCancelGitHubBind = onCancelGitHubBind,
                    onOpenGitHubDevicePage = onOpenGitHubDevicePage,
                    onUnbindGitHub = onUnbindGitHub,
                    onCreateLocalCharacter = onCreateLocalCharacter,
                    onUploadToGitHub = onUploadToGitHub,
                    onOpenUrl = onOpenUrl
                )
            }
        }
    }
}

@Composable
private fun CharacterCurrentTab(
    selectedPalette: MiriaCharacterPalette,
    onSelectPalette: (MiriaCharacterPalette) -> Unit,
    installed: List<InstalledCharacter>,
    activeCharacterId: String,
    langTag: String,
    onApplyCharacter: (String) -> Unit,
    onUninstallCharacter: (String) -> Unit,
    onResetToDefault: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val activeInstalled = installed.firstOrNull { it.manifest.id == activeCharacterId } ?: installed.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active character hero card
        Text(
            text = stringResource(R.string.character_hub_active_section),
            fontFamily = font,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MiriaColors.SecondaryText
        )
        if (activeInstalled != null) {
            val activeBitmap = remember(activeInstalled.manifest.id, activeInstalled.localDirPath) {
                CharacterStoreClient.readInstalledPreviewBytes(activeInstalled)?.let {
                    runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull()
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CharacterAvatarThumbnail(
                    bitmap = activeBitmap,
                    fallbackInitial = activeInstalled.manifest.localizedName(langTag).take(1).uppercase(),
                    size = 56.dp
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = activeInstalled.manifest.localizedName(langTag),
                        fontFamily = font,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = "${activeInstalled.manifest.author} · ${activeInstalled.manifest.license}",
                        fontFamily = font,
                        fontSize = 12.5.sp,
                        color = MiriaColors.SecondaryText
                    )
                    Text(
                        text = activeInstalled.manifest.localizedDescription(langTag),
                        fontFamily = font,
                        fontSize = 13.sp,
                        color = MiriaColors.SecondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Color palette selector (from original CharacterPickerScreen)
        Text(
            text = stringResource(R.string.character_hub_palette_section),
            fontFamily = font,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MiriaColors.SecondaryText
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiriaPalettes.PickerOrder.forEach { palette ->
                val isSelected = palette.id == selectedPalette.id
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiriaColors.CardMuted)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MiriaColors.BodyDark else MiriaColors.Hairline,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectPalette(palette) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.avatarPrimary)
                    )
                    Text(
                        text = palette.name,
                        fontFamily = font,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = MiriaColors.BodyDark
                    )
                }
            }
        }

        // Installed characters list
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.character_hub_installed_section),
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MiriaColors.SecondaryText,
                modifier = Modifier.weight(1f)
            )
            if (activeCharacterId != "miria") {
                OutlinedButton(onClick = onResetToDefault) {
                    Text(stringResource(R.string.character_store_reset_miria), fontFamily = font, fontSize = 12.sp)
                }
            }
        }

        installed.forEach { item ->
            val isActive = item.manifest.id == activeCharacterId
            val localBmp = remember(item.manifest.id, item.localDirPath) {
                CharacterStoreClient.readInstalledPreviewBytes(item)?.let {
                    runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull()
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.CardMuted)
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) MiriaColors.BodyDark else MiriaColors.Hairline,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onApplyCharacter(item.manifest.id) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CharacterAvatarThumbnail(
                    bitmap = localBmp,
                    fallbackInitial = item.manifest.localizedName(langTag).take(1).uppercase(),
                    size = 44.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.manifest.localizedName(langTag),
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = "${item.manifest.author} · ${item.manifest.license}",
                        fontFamily = font,
                        fontSize = 12.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
                if (isActive) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(20.dp))
                } else {
                    OutlinedButton(onClick = { onApplyCharacter(item.manifest.id) }) {
                        Text(stringResource(R.string.character_store_apply), fontFamily = font, fontSize = 12.sp)
                    }
                }
                if (!item.isDefault) {
                    IconButton(onClick = { onUninstallCharacter(item.manifest.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.character_store_uninstall), tint = MiriaColors.SecondaryText)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun CharacterStoreBrowseTab(
    catalog: List<CharacterIndexEntry>,
    installed: List<InstalledCharacter>,
    activeCharacterId: String,
    langTag: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    installingCharacterId: String?,
    installErrorMessage: String?,
    previewBitmaps: MutableMap<String, ImageBitmap?>,
    previewFailed: MutableMap<String, Boolean>,
    onLoadPreviewBytes: suspend (CharacterIndexEntry) -> ByteArray?,
    onRefresh: () -> Unit,
    onOpenDetail: (CharacterIndexEntry) -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val allTags = remember(catalog) { catalog.flatMap { it.tags }.distinct().sorted() }
    val filtered = remember(catalog, searchQuery, selectedTag, langTag) {
        catalog.filter { entry ->
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                entry.localizedName(langTag).lowercase().contains(q) ||
                entry.localizedDescription(langTag).lowercase().contains(q) ||
                entry.author.lowercase().contains(q) ||
                entry.tags.any { it.lowercase().contains(q) }
            val matchesTag = selectedTag == null || selectedTag in entry.tags
            matchesQuery && matchesTag
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.character_store_search_hint), fontFamily = font) },
            shape = RoundedCornerShape(14.dp)
        )

        if (allTags.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TagChip(label = stringResource(R.string.character_store_all_tags), selected = selectedTag == null) {
                    onSelectTag(null)
                }
                allTags.forEach { tag ->
                    TagChip(label = tag, selected = selectedTag == tag) {
                        onSelectTag(if (selectedTag == tag) null else tag)
                    }
                }
            }
        }

        if (isLoading) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            ErrorBanner(
                message = errorMessage,
                onRetry = onRefresh
            )
        }

        if (!installErrorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            ErrorBanner(
                message = stringResource(R.string.character_store_download_error, installErrorMessage),
                onRetry = null
            )
        }

        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { entry ->
                LaunchedEffect(entry.id) {
                    if (!previewBitmaps.containsKey(entry.id) && previewFailed[entry.id] != true) {
                        val bytes = onLoadPreviewBytes(entry)
                        val bmp = bytes?.let { decodeBitmapSafely(it) }
                        if (bmp != null) {
                            previewBitmaps[entry.id] = bmp
                        } else {
                            previewFailed[entry.id] = true
                        }
                    }
                }
                val isInstalled = installed.any { it.manifest.id == entry.id }
                val isActive = activeCharacterId == entry.id
                val isInstalling = installingCharacterId == entry.id

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.CardMuted)
                        .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(16.dp))
                        .clickable { onOpenDetail(entry) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CharacterAvatarThumbnail(
                        bitmap = previewBitmaps[entry.id],
                        fallbackInitial = entry.localizedName(langTag).take(1).uppercase(),
                        size = 52.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = entry.localizedName(langTag),
                            fontFamily = font,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiriaColors.BodyDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = entry.localizedDescription(langTag),
                            fontFamily = font,
                            fontSize = 12.5.sp,
                            color = MiriaColors.SecondaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entry.author} · ${entry.license} · ${formatPackSize(entry.packSizeBytes)}",
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            color = MiriaColors.SecondaryText
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (isInstalling) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else if (isActive) {
                        Text(
                            text = stringResource(R.string.character_store_active_badge),
                            fontFamily = font,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiriaColors.BodyDark
                        )
                    } else if (isInstalled) {
                        Text(
                            text = stringResource(R.string.character_store_installed_badge),
                            fontFamily = font,
                            fontSize = 12.sp,
                            color = MiriaColors.SecondaryText
                        )
                    } else {
                        Icon(Icons.Outlined.Download, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(20.dp))
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun CharacterHubDetailView(
    entry: CharacterIndexEntry,
    langTag: String,
    previewBitmap: ImageBitmap?,
    previewLoadFailed: Boolean,
    isInstalled: Boolean,
    isActive: Boolean,
    isInstalling: Boolean,
    installError: String?,
    onInstall: () -> Unit,
    onApply: () -> Unit,
    onUninstall: () -> Unit,
    onReportIssue: () -> Unit,
    onBack: () -> Unit
) {
    val font = LocalMiriaFontFamily.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiriaBackButton(onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(
                text = entry.localizedName(langTag),
                fontFamily = font,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiriaColors.BodyDark,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onReportIssue) {
                Icon(Icons.Outlined.Flag, contentDescription = stringResource(R.string.character_store_report_issue), tint = MiriaColors.SecondaryText)
            }
        }

        Spacer(Modifier.height(18.dp))

        // Full preview portrait card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = entry.localizedName(langTag),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else if (previewLoadFailed) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CharacterAvatarThumbnail(
                        bitmap = null,
                        fallbackInitial = entry.localizedName(langTag).take(1).uppercase(),
                        size = 72.dp
                    )
                    Text(
                        text = stringResource(R.string.character_store_preview_unavailable),
                        fontFamily = font,
                        fontSize = 12.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
            } else {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "${entry.author} · v${entry.version} · ${entry.license} · ${formatPackSize(entry.packSizeBytes)}",
            fontFamily = font,
            fontSize = 13.sp,
            color = MiriaColors.SecondaryText
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = entry.localizedDescription(langTag),
            fontFamily = font,
            fontSize = 15.sp,
            color = MiriaColors.BodyDark,
            lineHeight = 22.sp
        )

        if (isInstalling) {
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.character_store_downloading),
                fontFamily = font,
                fontSize = 13.sp,
                color = MiriaColors.SecondaryText
            )
        }

        if (!installError.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            ErrorBanner(
                message = stringResource(R.string.character_store_download_error, installError),
                onRetry = onInstall
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isInstalled) {
                Button(
                    onClick = onInstall,
                    enabled = !isInstalling,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.character_store_install), fontFamily = font)
                }
            } else {
                if (!isActive) {
                    Button(
                        onClick = onApply,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.character_store_apply), fontFamily = font)
                    }
                }
                if (entry.id != "miria") {
                    OutlinedButton(
                        onClick = onUninstall,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.character_store_uninstall), fontFamily = font)
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun CharacterUploadTab(
    githubState: GitHubUploadUiState,
    onStartGitHubBind: () -> Unit,
    onCancelGitHubBind: () -> Unit,
    onOpenGitHubDevicePage: (String) -> Unit,
    onUnbindGitHub: () -> Unit,
    onCreateLocalCharacter: (CharacterManifest) -> Unit,
    onUploadToGitHub: (CharacterManifest) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val context = LocalContext.current

    var id by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var nameZh by remember { mutableStateOf("") }
    var author by remember(githubState.boundAccount?.login) {
        mutableStateOf(githubState.boundAccount?.login.orEmpty())
    }
    var license by remember { mutableStateOf("CC-BY-NC-4.0") }
    var description by remember { mutableStateOf("") }
    var persona by remember { mutableStateOf("") }
    var greeting by remember { mutableStateOf("") }

    var confirmOriginal by remember { mutableStateOf(false) }
    var confirmLicense by remember { mutableStateOf(false) }
    var confirmDisclaimer by remember { mutableStateOf(false) }
    var localValidationErrors by remember { mutableStateOf<List<String>>(emptyList()) }

    fun buildManifest(): CharacterManifest {
        val names = buildMap {
            if (nameEn.isNotBlank()) put("en", nameEn.trim())
            if (nameZh.isNotBlank()) put("zh-TW", nameZh.trim())
            if (isEmpty()) put("en", id.trim())
        }
        val desc = mapOf("en" to description.trim(), "zh-TW" to description.trim())
        val greet = mapOf("en" to greeting.trim(), "zh-TW" to greeting.trim())
        return CharacterManifest(
            id = id.trim().lowercase(),
            version = "1.0.0",
            author = author.trim(),
            license = license,
            name = names,
            description = desc,
            personaSnippet = persona.trim(),
            greeting = greet,
            avatarAssets = CharacterAvatarAssets()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. GitHub Account Binding Card
        Text(
            text = stringResource(R.string.github_bind_section),
            fontFamily = font,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MiriaColors.SecondaryText
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!githubState.clientIdConfigured) {
                Text(
                    text = stringResource(R.string.github_bind_not_configured),
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiriaColors.BodyDark
                )
                Text(
                    text = stringResource(R.string.github_bind_not_configured_hint),
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    color = MiriaColors.SecondaryText
                )
            } else if (githubState.boundAccount != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Link, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.github_bound_as, githubState.boundAccount.login),
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiriaColors.BodyDark,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = onUnbindGitHub) {
                        Text(stringResource(R.string.github_unbind_button), fontFamily = font, fontSize = 12.5.sp)
                    }
                }
            } else if (githubState.deviceCode != null) {
                val dc = githubState.deviceCode
                Text(
                    text = stringResource(R.string.github_device_code_prompt),
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    color = MiriaColors.SecondaryText
                )
                Text(
                    text = dc.userCode,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiriaColors.BodyDark
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onOpenGitHubDevicePage(dc.verificationUri) }) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.github_open_device_page), fontFamily = font, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("GitHub Device Code", dc.userCode))
                        }
                    ) {
                        Text(stringResource(R.string.github_copy_code), fontFamily = font, fontSize = 13.sp)
                    }
                }
                if (githubState.isAuthorizing) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.github_waiting_auth), fontFamily = font, fontSize = 12.5.sp, color = MiriaColors.SecondaryText)
                    }
                }
                OutlinedButton(onClick = onCancelGitHubBind) {
                    Text(stringResource(android.R.string.cancel), fontFamily = font, fontSize = 12.5.sp)
                }
            } else {
                Button(
                    onClick = onStartGitHubBind,
                    enabled = !githubState.isAuthorizing
                ) {
                    Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.github_bind_button), fontFamily = font)
                }
            }

            if (!githubState.authError.isNullOrBlank()) {
                ErrorBanner(message = githubState.authError, onRetry = null)
            }
        }

        // 2. Pack Authoring & Upload Form
        Text(
            text = stringResource(R.string.github_upload_section),
            fontFamily = font,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MiriaColors.SecondaryText
        )

        OutlinedTextField(
            value = id,
            onValueChange = { id = it },
            placeholder = { Text("Character ID (e.g. star-cat)", fontFamily = font) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = nameZh,
                onValueChange = { nameZh = it },
                placeholder = { Text("名稱 (中文)", fontFamily = font) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = nameEn,
                onValueChange = { nameEn = it },
                placeholder = { Text("Name (EN)", fontFamily = font) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = author,
            onValueChange = { author = it },
            placeholder = { Text("Author", fontFamily = font) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // License selector pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("CC-BY-NC-4.0", "CC-BY-4.0", "CC0-1.0", "MIT", "Apache-2.0").forEach { lic ->
                TagChip(label = lic, selected = license == lic) { license = lic }
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            placeholder = { Text("Description", fontFamily = font) },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = persona,
            onValueChange = { persona = it },
            placeholder = { Text("Persona snippet", fontFamily = font) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = greeting,
            onValueChange = { greeting = it },
            placeholder = { Text("Greeting", fontFamily = font) },
            modifier = Modifier.fillMaxWidth()
        )

        // 3 Required Confirmations
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ConfirmationRow(
                checked = confirmOriginal,
                onCheckedChange = { confirmOriginal = it },
                label = stringResource(R.string.github_upload_confirm_original)
            )
            ConfirmationRow(
                checked = confirmLicense,
                onCheckedChange = { confirmLicense = it },
                label = stringResource(R.string.github_upload_confirm_license)
            )
            ConfirmationRow(
                checked = confirmDisclaimer,
                onCheckedChange = { confirmDisclaimer = it },
                label = stringResource(R.string.github_upload_confirm_disclaimer)
            )
        }

        if (localValidationErrors.isNotEmpty()) {
            ErrorBanner(message = localValidationErrors.joinToString("\n"), onRetry = null)
        }
        if (!githubState.uploadError.isNullOrBlank()) {
            ErrorBanner(message = githubState.uploadError, onRetry = null)
        }
        if (githubState.isUploading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.github_uploading), fontFamily = font, fontSize = 13.sp, color = MiriaColors.SecondaryText)
        }
        if (githubState.prResult != null) {
            val pr = githubState.prResult
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, MiriaColors.BodyDark, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.github_upload_success, pr.prNumber),
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiriaColors.BodyDark
                )
                Text(
                    text = pr.prUrl,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = MiriaColors.SecondaryText
                )
                Button(onClick = { onOpenUrl(pr.prUrl) }) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.github_open_pr), fontFamily = font)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val m = buildManifest()
                    val v = CharacterManifestValidator.validate(m)
                    if (v.valid) {
                        localValidationErrors = emptyList()
                        onCreateLocalCharacter(m)
                    } else {
                        localValidationErrors = v.errors
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.character_store_creator_save), fontFamily = font, fontSize = 13.sp)
            }

            val canUpload = githubState.clientIdConfigured &&
                githubState.boundAccount != null &&
                confirmOriginal && confirmLicense && confirmDisclaimer &&
                !githubState.isUploading

            Button(
                onClick = {
                    val m = buildManifest()
                    val v = CharacterManifestValidator.validate(m)
                    if (v.valid) {
                        localValidationErrors = emptyList()
                        onUploadToGitHub(m)
                    } else {
                        localValidationErrors = v.errors
                    }
                },
                enabled = canUpload,
                modifier = Modifier.weight(1.2f)
            ) {
                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.github_upload_button), fontFamily = font, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ConfirmationRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String
) {
    val font = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            fontFamily = font,
            fontSize = 12.5.sp,
            color = MiriaColors.BodyDark,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun CharacterAvatarThumbnail(
    bitmap: ImageBitmap?,
    fallbackInitial: String,
    size: Dp
) {
    val font = LocalMiriaFontFamily.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MiriaColors.Card)
            .border(1.dp, MiriaColors.Hairline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = fallbackInitial.ifBlank { "M" },
                fontFamily = font,
                fontSize = (size.value * 0.4f).sp,
                fontWeight = FontWeight.SemiBold,
                color = MiriaColors.BodyDark
            )
        }
    }
}

@Composable
private fun TagChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MiriaColors.BodyDark else MiriaColors.CardMuted)
            .border(1.dp, if (selected) MiriaColors.BodyDark else MiriaColors.Hairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontFamily = font,
            fontSize = 12.5.sp,
            color = if (selected) MiriaColors.Card else MiriaColors.BodyDark
        )
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onRetry: (() -> Unit)?
) {
    val font = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MiriaColors.CardMuted)
            .border(1.dp, MiriaColors.SignOut, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MiriaColors.SignOut, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = message,
            fontFamily = font,
            fontSize = 12.5.sp,
            color = MiriaColors.BodyDark,
            modifier = Modifier.weight(1f)
        )
        if (onRetry != null) {
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onRetry) {
                Text(stringResource(R.string.character_store_refresh), fontFamily = font, fontSize = 12.sp)
            }
        }
    }
}

private suspend fun decodeBitmapSafely(bytes: ByteArray): ImageBitmap? = withContext(Dispatchers.Default) {
    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
}

private fun formatPackSize(bytes: Long): String {
    if (bytes <= 0L) return "—"
    return if (bytes < 1024 * 1024) "${(bytes / 1024L).coerceAtLeast(1)} KB"
    else String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}
