package com.wand.lighter.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wand.lighter.R
import com.wand.lighter.ui.grimorio.LedMode
import com.wand.lighter.ui.grimorio.LedStrokes
import com.wand.lighter.ui.grimorio.rememberAnimationsEnabled
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType

/** One-time question for people who already used the app; closing it without answering sends nothing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityNoticeSheet(onAnswer: (share: Boolean) -> Unit, onDismiss: () -> Unit) {
    val animate = rememberAnimationsEnabled()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = WandColors.Surface, contentColor = WandColors.Ivory) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Row(Modifier.padding(top = 4.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                LedStrokes(Color(0xFFF2D36B), LedMode.SEQUENCE, 56.dp, animate)
                LedStrokes(Color(0xFF93B8F2), LedMode.PULSE, 56.dp, animate)
                LedStrokes(Color(0xFFF0A582), LedMode.ASYNC, 56.dp, animate)
            }
            Text(stringResource(R.string.notice_label), color = WandColors.Gilt, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
            Text(stringResource(R.string.notice_title), style = WandType.display(30), modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            Text(stringResource(R.string.notice_body_one), color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 10.dp))
            Text(stringResource(R.string.notice_body_two), color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 18.dp))
            Button(
                onClick = { onAnswer(true) },
                colors = ButtonDefaults.buttonColors(containerColor = WandColors.Gilt, contentColor = WandColors.GiltText),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) { Text(stringResource(R.string.notice_accept)) }
            TextButton(
                onClick = { onAnswer(false) },
                colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 6.dp),
            ) { Text(stringResource(R.string.notice_decline)) }
            Text(
                stringResource(R.string.notice_foot), color = WandColors.Muted, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp), textAlign = TextAlign.Center,
            )
        }
    }
}
