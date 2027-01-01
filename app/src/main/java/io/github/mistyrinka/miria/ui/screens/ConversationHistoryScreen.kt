package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.data.ConversationHistoryItem
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConversationHistoryScreen(
    conversations: List<ConversationHistoryItem>,
    activeConversationId: String?,
    mainConversationId: String?,
    onNewSideChat: () -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    val locale = Locale.forLanguageTag(stringResource(R.string.miria_locale))
    val formatter = remember(locale) {
        java.time.format.DateTimeFormatter.ofPattern(when (locale.language) {
            "zh" -> "yyyy年M月d日 HH:mm"
            "ko" -> "yyyy년 M월 d일 HH:mm"
            else -> "MMM d, yyyy, h:mm a"
        }, locale)
    }
    val dark = LocalMiriaDark.current
    val danger = if (dark) Color(0xFFFF9C9C) else Color(0xFFB3261E)
    var deleting by remember { mutableStateOf<ConversationHistoryItem?>(null) }
    val mainChat = conversations.firstOrNull { it.id == mainConversationId }
    val sideChats = conversations.filterNot { it.id == mainConversationId }
    var clearing by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MiriaColors.BodyDark
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.history_title),
                fontFamily = fontFamily,
                fontSize = 28.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark,
                modifier = Modifier.weight(1f)
            )
            if (sideChats.isNotEmpty()) {
                TextButton(onClick = { clearing = true }) {
                    Text(
                        stringResource(R.string.history_clear_all),
                        fontFamily = fontFamily,
                        color = danger
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        // Main chat stays pinned above the scrolling side-chat list.
        val mainShape = RoundedCornerShape(18.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(mainShape)
                .background(if (dark) Color(0xFF28263F) else Color(0xFFEEEBF9))
                .border(1.dp, if (dark) Color(0xFF514B78) else Color(0xFFD6D0EF), mainShape)
                .clickable { mainConversationId?.let(onOpen) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.chat_main_title),
                        fontFamily = fontFamily,
                        fontSize = 17.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                    if (mainConversationId != null && mainConversationId == activeConversationId) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.history_current),
                            fontFamily = fontFamily,
                            fontSize = 11.5.sp,
                            color = if (dark) Color(0xFFD5D0FF) else Color(0xFF554C99)
                        )
                    }
                }
                Text(
                    text = mainChat?.snippet?.ifBlank { stringResource(R.string.history_no_messages) }
                        ?: stringResource(R.string.history_no_messages),
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    color = MiriaColors.SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (mainChat != null) {
                    Text(
                        text = pluralStringResource(R.plurals.history_message_count, mainChat.messageCount, mainChat.messageCount),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MiriaColors.SecondaryText
            )
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.history_title),
                fontFamily = fontFamily,
                fontSize = 16.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onNewSideChat) {
                Text(
                    text = stringResource(R.string.chat_new_side),
                    fontFamily = fontFamily,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = if (dark) Color(0xFFD5D0FF) else Color(0xFF554C99)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (sideChats.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.history_empty),
                    fontFamily = fontFamily,
                    fontSize = 15.sp,
                    color = MiriaColors.SecondaryText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(sideChats, key = { it.id }) { conversation ->
                    val title = if (conversation.title == "New chat" && conversation.messageCount == 0) {
                        stringResource(R.string.chat_untitled_side)
                    } else conversation.title
                    val active = conversation.id == activeConversationId
                    val shape = RoundedCornerShape(18.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(MiriaColors.CardMuted)
                            .border(1.dp, MiriaColors.Hairline, shape)
                            .clickable { onOpen(conversation.id) }
                            .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = title,
                                    fontFamily = fontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = miriaWeight(FontWeight.SemiBold),
                                    color = MiriaColors.BodyDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (active) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.history_current),
                                        fontFamily = fontFamily,
                                        fontSize = 11.5.sp,
                                        color = if (dark) Color(0xFFD5D0FF) else Color(0xFF554C99),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (dark) Color(0xFF34304F) else Color(0xFFECE8FA))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = conversation.snippet.ifBlank { stringResource(R.string.history_no_messages) },
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = MiriaColors.SecondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.history_message_count,
                                    conversation.messageCount,
                                    conversation.messageCount
                                ) + " · " + formatter.format(java.time.Instant.ofEpochMilli(conversation.updatedAtMs).atZone(java.time.ZoneId.systemDefault())),
                                fontFamily = fontFamily,
                                fontSize = 12.sp,
                                color = MiriaColors.SecondaryText
                            )
                        }
                        IconButton(onClick = { deleting = conversation }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.history_delete_title),
                                tint = MiriaColors.SecondaryText
                            )
                        }
                    }
                }
            }
        }
    }

    if (deleting != null || clearing) {
        val target = deleting
        AlertDialog(
            onDismissRequest = { deleting = null; clearing = false },
            containerColor = MiriaColors.Sheet,
            title = {
                Text(
                    stringResource(if (clearing) R.string.history_clear_title else R.string.history_delete_title),
                    fontFamily = fontFamily,
                    color = MiriaColors.BodyDark
                )
            },
            text = {
                Text(
                    if (clearing) stringResource(R.string.history_clear_body)
                    else stringResource(
                        R.string.history_delete_body,
                        if (target?.title == "New chat" && target.messageCount == 0)
                            stringResource(R.string.chat_untitled_side) else target?.title.orEmpty()
                    ),
                    fontFamily = fontFamily,
                    color = MiriaColors.SecondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (clearing) onClearAll() else target?.let { onDelete(it.id) }
                    deleting = null
                    clearing = false
                }) {
                    Text(stringResource(R.string.delete), color = danger, fontFamily = fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null; clearing = false }) {
                    Text(stringResource(R.string.cancel), color = MiriaColors.BodyDark, fontFamily = fontFamily)
                }
            }
        )
    }
}
