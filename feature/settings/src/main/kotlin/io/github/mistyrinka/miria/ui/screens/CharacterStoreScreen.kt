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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.CharacterAccentColors
import io.github.mistyrinka.miria.core.model.CharacterIndexEntry
import io.github.mistyrinka.miria.core.model.CharacterManifest
import io.github.mistyrinka.miria.core.model.InstalledCharacter
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import java.util.Locale

enum class CharacterStoreSubView { LIST, DETAIL, CREATOR }

@Composable
fun CharacterStoreScreen(
    catalog: List<CharacterIndexEntry>,
    installed: List<InstalledCharacter>,
    activeCharacterId: String,
    statusMessage: String? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRefreshCatalog: () -> Unit = {},
    onInstallFromStore: (CharacterIndexEntry) -> Unit = {},
    onApplyCharacter: (String) -> Unit = {},
    onUninstallCharacter: (String) -> Unit = {},
    onResetToDefault: () -> Unit = {},
    onImportLocalZip: () -> Unit = {},
    onCreateCustomCharacter: (CharacterManifest) -> Unit = {},
    onOpenSubmitPrGuide: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialSubView: CharacterStoreSubView = CharacterStoreSubView.LIST,
    initialDetailId: String? = null,
    disclaimerAccepted: Boolean = true,
    onAcceptDisclaimer: () -> Unit = {},
    onOpenReportIssue: () -> Unit = {}
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    val langTag = remember { Locale.getDefault().toLanguageTag() }

    var subView by remember(initialSubView) { mutableStateOf(initialSubView) }
    var viewingDisclaimerFromMenu by remember { mutableStateOf(false) }

    if (!disclaimerAccepted || viewingDisclaimerFromMenu) {
        CharacterStoreDisclaimerView(
            requiresAcceptance = !disclaimerAccepted,
            onAccept = {
                onAcceptDisclaimer()
                viewingDisclaimerFromMenu = false
            },
            onOpenReportIssue = onOpenReportIssue,
            onBack = {
                if (viewingDisclaimerFromMenu) viewingDisclaimerFromMenu = false else onBack()
            },
            modifier = modifier
        )
        return
    }
    var detailId by remember(initialDetailId) { mutableStateOf(initialDetailId) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }

    val installedById = remember(installed) { installed.associateBy { it.manifest.id } }

    if (subView == CharacterStoreSubView.CREATOR) {
        CharacterCreatorView(
            onCreateAndExport = { manifest ->
                onCreateCustomCharacter(manifest)
                subView = CharacterStoreSubView.LIST
            },
            onOpenSubmitPrGuide = onOpenSubmitPrGuide,
            onBack = { subView = CharacterStoreSubView.LIST },
            modifier = modifier
        )
        return
    }

    if (subView == CharacterStoreSubView.DETAIL) {
        val entry = catalog.firstOrNull { it.id == detailId }
        val inst = installedById[detailId]
        if (entry != null || inst != null) {
            CharacterDetailView(
                entry = entry,
                installed = inst,
                isActive = activeCharacterId == detailId,
                langTag = langTag,
                onInstallOrUpdate = { if (entry != null) onInstallFromStore(entry) },
                onApply = { detailId?.let(onApplyCharacter) },
                onUninstall = {
                    detailId?.let(onUninstallCharacter)
                    subView = CharacterStoreSubView.LIST
                },
                onBack = { subView = CharacterStoreSubView.LIST },
                modifier = modifier
            )
            return
        }
    }

    // Merge catalog entries + any local custom installed characters not in remote catalog
    val mergedItems = remember(catalog, installed) {
        val catalogIds = catalog.map { it.id }.toSet()
        val localExtras = installed
            .filter { it.manifest.id !in catalogIds }
            .map { inst ->
                CharacterIndexEntry(
                    id = inst.manifest.id,
                    name = inst.manifest.name,
                    author = inst.manifest.author,
                    license = inst.manifest.license,
                    version = inst.manifest.version,
                    description = inst.manifest.description,
                    tags = inst.manifest.tags + "local",
                    isExample = inst.manifest.isExample,
                    isDefault = inst.isDefault
                )
            }
        catalog + localExtras
    }

    val filtered = remember(mergedItems, searchQuery, selectedTag, installedById, langTag) {
        val q = searchQuery.trim().lowercase()
        mergedItems.filter { item ->
            val tagOk = when (selectedTag) {
                null -> true
                "installed" -> item.id in installedById
                else -> selectedTag in item.tags
            }
            val qOk = q.isEmpty() ||
                item.localizedName(langTag).lowercase().contains(q) ||
                item.author.lowercase().contains(q) ||
                item.localizedDescription(langTag).lowercase().contains(q) ||
                item.tags.any { it.lowercase().contains(q) }
            tagOk && qOk
        }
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
                        text = stringResource(R.string.character_store_title),
                        fontFamily = fontFamily,
                        fontSize = 20.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.character_store_subtitle),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        color = MiriaColors.BodyDark.copy(alpha = 0.58f)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MiriaColors.ChipUnselected)
                        .clickable { viewingDisclaimerFromMenu = true }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = stringResource(R.string.store_disclaimer_menu_button),
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    tint = MiriaColors.BodyDark,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onRefreshCatalog)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Search input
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
            Icon(Icons.Outlined.Search, contentDescription = null, tint = MiriaColors.BodyDark.copy(alpha = 0.58f), modifier = Modifier.size(18.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.character_store_search_placeholder),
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

        // Tag filter row
        val tagOptions: List<Pair<String?, Int>> = listOf(
            null to R.string.character_tag_all,
            "installed" to R.string.character_tag_installed,
            "default" to R.string.character_tag_default,
            "example" to R.string.character_tag_example,
            "cozy" to R.string.character_tag_cozy
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tagOptions.forEach { (tag, labelRes) ->
                val sel = selectedTag == tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (sel) MiriaColors.BodyDark else MiriaColors.ChipUnselected)
                        .clickable { selectedTag = tag }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(labelRes),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = miriaWeight(if (sel) FontWeight.SemiBold else FontWeight.Normal),
                        color = if (sel) MiriaColors.Card else MiriaColors.BodyDark
                    )
                }
            }
        }

        if (isLoading) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.character_store_loading),
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.65f)
            )
        }

        errorMessage?.let { err ->
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiriaColors.ChipUnselected)
                    .border(1.dp, MiriaColors.BodyDark.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = err,
                    fontFamily = fontFamily,
                    fontSize = 12.sp,
                    color = MiriaColors.BodyDark.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.character_store_retry),
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onRefreshCatalog)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        statusMessage?.let { msg ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = msg,
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.65f)
            )
        }

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Make your own + Import ZIP quick action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiriaColors.ChipUnselected)
                        .clickable { subView = CharacterStoreSubView.CREATOR }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(16.dp))
                    Text(
                        text = stringResource(R.string.character_make_your_own),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiriaColors.ChipUnselected)
                        .clickable(onClick = onImportLocalZip)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.FileUpload, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(16.dp))
                    Text(
                        text = stringResource(R.string.character_import_zip),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                }
            }

            if (activeCharacterId != "miria") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MiriaColors.BodyDark.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onResetToDefault)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.character_reset_default),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        color = MiriaColors.BodyDark
                    )
                }
            }

            filtered.forEach { item ->
                val inst = installedById[item.id]
                val isActive = activeCharacterId == item.id
                CharacterStoreCard(
                    item = item,
                    langTag = langTag,
                    isInstalled = inst != null,
                    isActive = isActive,
                    onClick = {
                        detailId = item.id
                        subView = CharacterStoreSubView.DETAIL
                    }
                )
            }

            Spacer(Modifier.height(navBottom + 20.dp))
        }
    }
}

@Composable
private fun CharacterStoreCard(
    item: CharacterIndexEntry,
    langTag: String,
    isInstalled: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    val badgeColor = if (item.id == "example-kumo") Color(0xFF5E9A8B) else Color(0xFF6F89C8)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MiriaColors.ChipUnselected)
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) MiriaColors.BodyDark else MiriaColors.BodyDark.copy(alpha = 0.10f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(badgeColor.copy(alpha = 0.22f))
                .border(1.dp, badgeColor.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.localizedName(langTag).take(1).uppercase(),
                fontFamily = fontFamily,
                fontSize = 18.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = badgeColor
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.localizedName(langTag),
                    fontFamily = fontFamily,
                    fontSize = 15.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isActive) {
                    Text(
                        text = stringResource(R.string.character_badge_active),
                        fontFamily = fontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.Card,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MiriaColors.BodyDark)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                } else if (isInstalled) {
                    Text(
                        text = stringResource(R.string.character_badge_installed),
                        fontFamily = fontFamily,
                        fontSize = 10.5.sp,
                        color = MiriaColors.BodyDark,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MiriaColors.Card)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = item.author + " · " + item.license + " · v" + item.version,
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.58f)
            )
            Text(
                text = item.localizedDescription(langTag),
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CharacterDetailView(
    entry: CharacterIndexEntry?,
    installed: InstalledCharacter?,
    isActive: Boolean,
    langTag: String = Locale.getDefault().toLanguageTag(),
    onInstallOrUpdate: () -> Unit,
    onApply: () -> Unit,
    onUninstall: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current

    val id = installed?.manifest?.id ?: entry?.id.orEmpty()
    val name = installed?.manifest?.localizedName(langTag) ?: entry?.localizedName(langTag).orEmpty()
    val author = installed?.manifest?.author ?: entry?.author.orEmpty()
    val license = installed?.manifest?.license ?: entry?.license.orEmpty()
    val version = entry?.version ?: installed?.manifest?.version ?: "1.0.0"
    val desc = installed?.manifest?.localizedDescription(langTag) ?: entry?.localizedDescription(langTag).orEmpty()
    val tags = installed?.manifest?.tags ?: entry?.tags.orEmpty()
    val greeting = installed?.manifest?.localizedGreeting(langTag).orEmpty()
    val persona = installed?.manifest?.personaSnippet.orEmpty()
    val isDefault = id == "miria"
    val accentColor = if (id == "example-kumo") Color(0xFF5E9A8B) else Color(0xFF6F89C8)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(statusTop + 14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiriaBackButton(onClick = onBack)
            Text(
                text = name,
                fontFamily = fontFamily,
                fontSize = 19.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Preview header card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.30f), RoundedCornerShape(22.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name.take(1).uppercase(),
                        fontFamily = fontFamily,
                        fontSize = 28.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = accentColor
                    )
                }
                Text(
                    text = name,
                    fontFamily = fontFamily,
                    fontSize = 18.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
                Text(
                    text = stringResource(R.string.character_detail_meta, author, license, version),
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    color = MiriaColors.BodyDark.copy(alpha = 0.65f)
                )
                if (tags.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tags.take(4).forEach { t ->
                            Text(
                                text = t,
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                color = MiriaColors.BodyDark,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MiriaColors.Card.copy(alpha = 0.85f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = desc,
                fontFamily = fontFamily,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = MiriaColors.BodyDark
            )

            if (greeting.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.ChipUnselected)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.character_greeting_label),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        color = MiriaColors.BodyDark.copy(alpha = 0.58f)
                    )
                    Text(
                        text = greeting,
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        color = MiriaColors.BodyDark
                    )
                }
            }

            if (persona.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.ChipUnselected)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.character_persona_label),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        color = MiriaColors.BodyDark.copy(alpha = 0.58f)
                    )
                    Text(
                        text = persona,
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.character_persona_safety_note),
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        color = MiriaColors.BodyDark.copy(alpha = 0.55f)
                    )
                }
            }

            // Action buttons
            if (installed == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.BodyDark)
                        .clickable(onClick = onInstallOrUpdate)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.character_action_install),
                        fontFamily = fontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.Card
                    )
                }
            } else {
                if (!isActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MiriaColors.BodyDark)
                            .clickable(onClick = onApply)
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.character_action_apply),
                            fontFamily = fontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = MiriaColors.Card
                        )
                    }
                }
                if (!isDefault) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, Color(0x44D9383A), RoundedCornerShape(16.dp))
                            .clickable(onClick = onUninstall)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.character_action_uninstall),
                            fontFamily = fontFamily,
                            fontSize = 14.sp,
                            color = Color(0xFFD9383A)
                        )
                    }
                }
            }

            Spacer(Modifier.height(navBottom + 20.dp))
        }
    }
}

@Composable
fun CharacterCreatorView(
    onCreateAndExport: (CharacterManifest) -> Unit,
    onOpenSubmitPrGuide: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current

    var displayName by remember { mutableStateOf("小空 Sora") }
    var author by remember { mutableStateOf("James") }
    var license by remember { mutableStateOf("CC-BY-4.0") }
    var greeting by remember { mutableStateOf("嗨！我是小空，今天想聊點什麼？") }
    var persona by remember { mutableStateOf("語氣溫和、簡潔有條理，像可靠的讀書夥伴一樣回應。") }
    var selectedHex by remember { mutableStateOf("#5E9A8B") }

    val licenses = listOf("CC0-1.0", "CC-BY-4.0", "CC-BY-SA-4.0", "MIT")
    val swatches = listOf("#6F89C8", "#5E9A8B", "#B87A90", "#A68A64")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(statusTop + 14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiriaBackButton(onClick = onBack)
            Text(
                text = stringResource(R.string.character_creator_title),
                fontFamily = fontFamily,
                fontSize = 19.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CreatorField(label = stringResource(R.string.character_creator_name_label), value = displayName, onValueChange = { displayName = it })
            CreatorField(label = stringResource(R.string.character_creator_author_label), value = author, onValueChange = { author = it })

            Text(
                text = stringResource(R.string.character_creator_license_label),
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.58f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                licenses.forEach { lic ->
                    val sel = license == lic
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) MiriaColors.BodyDark else MiriaColors.ChipUnselected)
                            .clickable { license = lic }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = lic,
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            color = if (sel) MiriaColors.Card else MiriaColors.BodyDark
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.character_creator_accent_label),
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = MiriaColors.BodyDark.copy(alpha = 0.58f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                swatches.forEach { hex ->
                    val c = Color(android.graphics.Color.parseColor(hex))
                    val sel = selectedHex == hex
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) MiriaColors.BodyDark else Color.Transparent, CircleShape)
                            .clickable { selectedHex = hex }
                    )
                }
            }

            CreatorField(label = stringResource(R.string.character_greeting_label), value = greeting, onValueChange = { greeting = it })
            CreatorField(label = stringResource(R.string.character_persona_label), value = persona, onValueChange = { persona = it })

            // Image picker row placeholder for pack assets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiriaColors.ChipUnselected)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.Image, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.character_creator_pick_images_hint),
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    color = MiriaColors.BodyDark
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.BodyDark)
                    .clickable(enabled = displayName.isNotBlank() && persona.isNotBlank()) {
                        val slug = displayName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "custom-character" }
                        val manifest = CharacterManifest(
                            id = slug,
                            name = mapOf("en" to displayName.trim(), "zh-TW" to displayName.trim()),
                            author = author.trim().ifBlank { "Community" },
                            license = license,
                            description = mapOf("en" to persona.trim(), "zh-TW" to persona.trim()),
                            tags = listOf("custom"),
                            personaSnippet = persona.trim(),
                            greeting = mapOf("en" to greeting.trim(), "zh-TW" to greeting.trim()),
                            accentColors = CharacterAccentColors(primary = selectedHex)
                        )
                        onCreateAndExport(manifest)
                    }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.character_creator_export_button),
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.Card
                )
            }

            HorizontalDivider(color = MiriaColors.BodyDark.copy(alpha = 0.10f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MiriaColors.BodyDark.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenSubmitPrGuide)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(16.dp))
                Text(
                    text = stringResource(R.string.character_creator_submit_pr),
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark
                )
            }

            Spacer(Modifier.height(navBottom + 20.dp))
        }
    }
}

@Composable
private fun CreatorField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            color = MiriaColors.BodyDark.copy(alpha = 0.58f)
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontFamily = fontFamily, fontSize = 14.sp, color = MiriaColors.BodyDark),
            cursorBrush = SolidColor(MiriaColors.BodyDark),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MiriaColors.ChipUnselected)
                .border(1.dp, MiriaColors.BodyDark.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}


@Composable
fun CharacterStoreDisclaimerView(
    requiresAcceptance: Boolean = true,
    onAccept: () -> Unit = {},
    onOpenReportIssue: () -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    val dark = io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current
    val borderCol = if (dark) Color(0xFF3E4455) else Color(0x16000000)
    var checked by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))
        MiriaBackButton(onClick = onBack)
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.store_disclaimer_title),
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            letterSpacing = (-0.5f).sp,
            color = MiriaColors.BodyDark
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.store_disclaimer_subtitle),
            fontFamily = fontFamily,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            color = MiriaColors.SecondaryText
        )
        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, borderCol, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.store_disclaimer_body),
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.5.sp,
                    color = MiriaColors.BodyDark
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenReportIssue)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.store_disclaimer_report_issue),
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Outlined.OpenInNew,
                    contentDescription = null,
                    tint = MiriaColors.SecondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (requiresAcceptance) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = navBottom + 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { checked = !checked }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = checked,
                        onCheckedChange = { checked = it }
                    )
                    Text(
                        text = stringResource(R.string.store_disclaimer_checkbox),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MiriaColors.BodyDark
                    )
                }
                io.github.mistyrinka.miria.ui.components.MiriaSoftButton(
                    text = stringResource(R.string.store_disclaimer_agree),
                    onClick = onAccept,
                    enabled = checked,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Spacer(Modifier.height(navBottom + 20.dp))
        }
    }
}
