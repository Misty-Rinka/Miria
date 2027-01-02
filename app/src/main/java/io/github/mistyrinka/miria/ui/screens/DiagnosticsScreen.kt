package io.github.mistyrinka.miria.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.data.CrashLogEntry
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors

@Composable
fun DiagnosticsScreen(
    logs: List<CrashLogEntry>,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val context = LocalContext.current
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiriaBackButton(onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.diagnostics_title),
                fontFamily = font,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiriaColors.BodyDark
            )
        }
        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Text(
                text = stringResource(R.string.diagnostics_privacy_note),
                fontFamily = font,
                fontSize = 13.sp,
                color = MiriaColors.SecondaryText,
                lineHeight = 19.sp
            )
        }

        if (copiedNotice != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = copiedNotice.orEmpty(),
                fontFamily = font,
                fontSize = 13.sp,
                color = MiriaColors.BodyDark
            )
        }

        Spacer(Modifier.height(16.dp))
        if (logs.isEmpty()) {
            Text(
                text = stringResource(R.string.diagnostics_empty),
                fontFamily = font,
                fontSize = 14.sp,
                color = MiriaColors.SecondaryText
            )
        } else {
            OutlinedButton(onClick = onClearAll) {
                Text(stringResource(R.string.diagnostics_clear_all), fontFamily = font)
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                logs.forEach { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MiriaColors.CardMuted)
                            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = entry.fileName,
                            fontFamily = font,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiriaColors.BodyDark
                        )
                        Text(
                            text = entry.summary,
                            fontFamily = font,
                            fontSize = 12.5.sp,
                            color = MiriaColors.SecondaryText
                        )
                        Text(
                            text = entry.content.take(900),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MiriaColors.BodyDark,
                            lineHeight = 15.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Miria Crash Log: ${entry.fileName}")
                                        putExtra(Intent.EXTRA_TEXT, entry.content)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(share, null)) }
                                }
                            ) {
                                Text(stringResource(R.string.diagnostics_share), fontFamily = font, fontSize = 13.sp)
                            }
                            val copiedMsg = stringResource(R.string.diagnostics_copied)
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Miria Crash Log", entry.content))
                                    copiedNotice = copiedMsg
                                }
                            ) {
                                Text(stringResource(R.string.diagnostics_copy), fontFamily = font, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}
