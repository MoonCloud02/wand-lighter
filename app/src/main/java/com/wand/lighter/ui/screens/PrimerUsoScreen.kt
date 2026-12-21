package com.wand.lighter.ui.screens

import android.app.Activity
import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import com.wand.lighter.AppLanguage
import com.wand.lighter.AppLanguages
import com.wand.lighter.R
import com.wand.lighter.ui.grimorio.LedMode
import com.wand.lighter.ui.grimorio.LedStrokes
import com.wand.lighter.ui.grimorio.rememberAnimationsEnabled
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType

private const val STEPS = 5
private val LedYellow = Color(0xFFF2D36B)

/** First run: language, what the app is, risk and terms, community sharing, how to hold the wand. */
@Composable
fun PrimerUsoScreen(onFinish: (share: Boolean) -> Unit) {
    var step by rememberSaveable { mutableStateOf(1) }
    var terms by rememberSaveable { mutableStateOf(false) }
    var risk by rememberSaveable { mutableStateOf(false) }
    var share by rememberSaveable { mutableStateOf(true) }
    BackHandler(step > 1) { step-- }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 1) {
                IconButton(onClick = { step-- }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = WandColors.Ivory)
                }
            } else {
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(stringResource(R.string.fr_step, step, STEPS), color = WandColors.Muted, fontSize = 12.sp)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(STEPS) { i ->
                        Box(Modifier.weight(1f).height(4.dp).background(if (i < step) WandColors.Gilt else WandColors.Rule, CircleShape))
                    }
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)) {
            when (step) {
                1 -> LanguageStep()
                2 -> WhatStep()
                3 -> RiskStep(terms, { terms = it }, risk, { risk = it })
                4 -> ShareStep()
                else -> HoldStep()
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (step == 3 && !(terms && risk)) {
                Text(stringResource(R.string.fr_check_both), color = WandColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            }
            when (step) {
                4 -> {
                    FooterButton(R.string.fr_share_yes, true) { share = true; step = 5 }
                    TextButton(
                        onClick = { share = false; step = 5 },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt),
                    ) { Text(stringResource(R.string.fr_share_no)) }
                }
                5 -> FooterButton(R.string.fr_finish, true) { onFinish(share) }
                else -> FooterButton(R.string.fr_continue, step != 3 || (terms && risk)) { step++ }
            }
        }
    }
}

@Composable
private fun FooterButton(label: Int, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(label)) }
}

@Composable
private fun StepTitle(text: Int, size: Int = 34) {
    Text(stringResource(text), style = WandType.display(size), color = WandColors.Ivory, modifier = Modifier.padding(top = 8.dp, bottom = 10.dp))
}

@Composable
private fun StepBody(text: Int) {
    Text(stringResource(text), color = WandColors.Muted, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 18.dp))
}

@Composable
private fun LanguageStep() {
    val activity = LocalContext.current as Activity
    val phone = ConfigurationCompat.getLocales(Resources.getSystem().configuration)[0]?.language.orEmpty()
    val selected = AppLanguages.current(activity).effective(phone)
    val animate = rememberAnimationsEnabled()
    Box(Modifier.padding(top = 20.dp, bottom = 16.dp)) { LedStrokes(LedYellow, LedMode.SEQUENCE, 72.dp, animate) }
    StepTitle(R.string.fr_lang_title, 36)
    StepBody(R.string.fr_lang_hint)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(AppLanguage.ES to R.string.language_es, AppLanguage.EN to R.string.language_en).forEach { (lang, name) ->
            val on = lang == selected
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp)
                    .background(WandColors.Surface, RoundedCornerShape(16.dp))
                    .border(if (on) BorderStroke(2.dp, WandColors.Gilt) else BorderStroke(1.dp, WandColors.Rule), RoundedCornerShape(16.dp))
                    .selectable(selected = on, role = Role.RadioButton, onClick = { if (!on) AppLanguages.set(activity, lang) })
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(name), color = WandColors.Ivory, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                if (on) Icon(Icons.Rounded.Check, contentDescription = null, tint = WandColors.Gilt)
            }
        }
    }
}

@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(WandColors.Surface, RoundedCornerShape(16.dp)).border(1.dp, WandColors.Rule, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
        content = content,
    )
}

@Composable
private fun IconLine(icon: ImageVector, tint: Color, content: @Composable () -> Unit) {
    Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun WhatStep() {
    StepTitle(R.string.fr_what_title, 36)
    StepBody(R.string.fr_what_body)
    InfoCard {
        Text(stringResource(R.string.fr_need_title), color = WandColors.Ivory, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))
        IconLine(Icons.Rounded.Check, WandColors.Ok) { Text(stringResource(R.string.fr_need_nfc), color = WandColors.Ivory) }
        IconLine(Icons.Rounded.Check, WandColors.Ok) { Text(stringResource(R.string.fr_need_wand), color = WandColors.Ivory) }
        IconLine(Icons.Rounded.Info, WandColors.Gilt) { Text(stringResource(R.string.fr_need_chip), color = WandColors.Ivory) }
    }
    Text(stringResource(R.string.fr_independent), color = WandColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp))
}

@Composable
private fun RiskStep(terms: Boolean, onTerms: (Boolean) -> Unit, risk: Boolean, onRisk: (Boolean) -> Unit) {
    val uriHandler = LocalUriHandler.current
    val termsUrl = stringResource(R.string.terms_url)
    val privacyUrl = stringResource(R.string.privacy_url)
    StepTitle(R.string.fr_risk_title)
    StepBody(R.string.fr_risk_body)
    InfoCard {
        Text(stringResource(R.string.fr_never_title), color = WandColors.Ivory, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
        Text(stringResource(R.string.fr_never_body), color = WandColors.Muted)
    }
    TextButton(onClick = { runCatching { uriHandler.openUri(termsUrl) } }, modifier = Modifier.heightIn(min = 52.dp)) {
        Text(stringResource(R.string.terms_link), color = WandColors.Gilt)
    }
    TextButton(onClick = { runCatching { uriHandler.openUri(privacyUrl) } }, modifier = Modifier.heightIn(min = 52.dp)) {
        Text(stringResource(R.string.privacy_link), color = WandColors.Gilt)
    }
    CheckLine(terms, onTerms, R.string.fr_terms_check)
    CheckLine(risk, onRisk, R.string.fr_risk_check)
    Text(stringResource(R.string.fr_draft), color = WandColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun CheckLine(checked: Boolean, onChange: (Boolean) -> Unit, label: Int) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked, onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = WandColors.Gilt, checkmarkColor = WandColors.Ink, uncheckedColor = WandColors.Muted),
        )
        Text(stringResource(label), color = WandColors.Ivory, modifier = Modifier.padding(start = 12.dp).weight(1f))
    }
}

@Composable
private fun ShareStep() {
    val animate = rememberAnimationsEnabled()
    Row(Modifier.padding(top = 16.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        LedStrokes(LedYellow, LedMode.SEQUENCE, 56.dp, animate)
        LedStrokes(Color(0xFF93B8F2), LedMode.PULSE, 56.dp, animate)
        LedStrokes(Color(0xFFF0A582), LedMode.ASYNC, 56.dp, animate)
    }
    StepTitle(R.string.fr_share_title)
    StepBody(R.string.fr_share_body)
    InfoCard {
        IconLine(Icons.AutoMirrored.Rounded.Send, WandColors.Gilt) { Text(stringResource(R.string.fr_share_sent), color = WandColors.Ivory) }
        IconLine(Icons.Rounded.Lock, WandColors.Gilt) { Text(stringResource(R.string.fr_share_never), color = WandColors.Ivory) }
        IconLine(Icons.Rounded.CheckCircle, WandColors.Gilt) { Text(stringResource(R.string.fr_share_review), color = WandColors.Ivory) }
    }
    Text(stringResource(R.string.fr_share_note), color = WandColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp))
}

@Composable
private fun HoldStep() {
    StepTitle(R.string.fr_hold_title, 36)
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
        // A phone seen from behind: the antenna mark and the wand resting on it.
        Box(Modifier.size(width = 96.dp, height = 150.dp).border(2.dp, WandColors.Muted, RoundedCornerShape(18.dp))) {
            Box(Modifier.offset(x = 24.dp, y = 46.dp).size(22.dp).border(2.dp, WandColors.Gilt, CircleShape))
            Box(
                Modifier.offset(x = 58.dp, y = 20.dp).size(width = 10.dp, height = 120.dp).rotate(-28f)
                    .background(LedYellow, RoundedCornerShape(5.dp)),
            )
        }
        Text(stringResource(R.string.fr_antenna), color = WandColors.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    HoldLine(1, R.string.fr_hold_1, R.string.fr_hold_1_hint)
    HoldLine(2, R.string.fr_hold_2, R.string.fr_hold_2_hint)
    HoldLine(3, R.string.fr_hold_3, R.string.fr_hold_3_hint)
}

@Composable
private fun HoldLine(n: Int, title: Int, hint: Int) {
    Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(n.toString(), style = WandType.display(22), color = WandColors.Gilt, modifier = Modifier.width(24.dp))
        Column {
            Text(stringResource(title), color = WandColors.Ivory, fontWeight = FontWeight.SemiBold)
            Text(stringResource(hint), color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
