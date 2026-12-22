package com.wand.lighter.ui.grimorio

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wand.lighter.R
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType
import kotlin.math.PI
import kotlin.math.cos

private val SoftIvory = Color(0xFFE4D6EA)
private val StrokeTrack = Color(0xFF3A2B45)
private val OffOutline = Color(0xFF7D6A86)
private val UnknownOutline = Color(0xFF8F7C98)
private val SwatchBg = Color(0xFF2B2035)
private val ErrorBorder = Color(0xFF7A4A52)

@Composable
fun rememberAnimationsEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun read() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    var enabled by remember(resolver) { mutableStateOf(read()) }
    // Follows the system setting while the screen is open.
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { enabled = read() }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return enabled
}

fun effectColor(view: EffectView): Color = swatchArgb(view.colorId)?.let { Color(it) } ?: WandColors.Ivory

@StringRes fun colorLabelRes(id: String?): Int? = when (id) {
    "none" -> R.string.color_none
    "red" -> R.string.color_red
    "orange" -> R.string.color_orange
    "yellow" -> R.string.color_yellow
    "green" -> R.string.color_green
    "cyan" -> R.string.color_cyan
    "blue" -> R.string.color_blue
    "purple" -> R.string.color_purple
    "white" -> R.string.color_white
    "multicolor" -> R.string.color_multicolor
    else -> null
}

@StringRes fun patternLabelRes(id: String?): Int? = when (id) {
    "steady" -> R.string.pattern_steady
    "pulse" -> R.string.pattern_pulse
    "blink" -> R.string.pattern_blink
    "sequence" -> R.string.pattern_sequence
    "other" -> R.string.pattern_other
    else -> null
}

@Composable
fun effectName(view: EffectView): String = view.name ?: stringResource(R.string.effect_code_name, view.codeLabel)

/** «Amarillo · Secuencia», optionally with vibration; «Sin describir todavía» when nothing was observed. */
@Composable
fun effectSubtitle(view: EffectView, withVibration: Boolean): String {
    val parts = listOfNotNull(
        colorLabelRes(view.colorId)?.let { stringResource(it) },
        patternLabelRes(view.patternId)?.let { stringResource(it) },
        if (withVibration) vibrationLabel(view.vibrates) else null,
    )
    return if (parts.isEmpty()) stringResource(R.string.effect_undescribed) else parts.joinToString(" · ")
}

@Composable
private fun vibrationLabel(vibrates: Boolean?): String? = when (vibrates) {
    true -> stringResource(R.string.effect_vibrates)
    false -> stringResource(R.string.effect_no_vibration)
    null -> null
}

@Composable
fun WandMark(modifier: Modifier = Modifier) {
    Row(modifier.height(18.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        listOf(0.4f, 0.6f, 0.8f, 1f).forEach { h ->
            Box(Modifier.width(3.dp).height(18.dp * h).background(WandColors.Gilt, RoundedCornerShape(1.5.dp)))
        }
    }
}

private val strokeHeights = listOf(0.38f, 0.58f, 0.79f, 1f)
private val asyncOffsets = listOf(0, -600, -1100, -300)

private fun wave(phase: Float, low: Float) = low + (1f - low) * (0.5f - 0.5f * cos(2 * PI.toFloat() * phase))

/** Brightness of stroke [i] at time [t] ms (canvas keyframes wl-seq, wl-pulse, wl-steady, wl-flick). */
private fun strokeAlpha(mode: LedMode, i: Int, t: Float): Float {
    fun phase(period: Int, delay: Int) = (((t - delay) % period + period) % period) / period
    return when (mode) {
        LedMode.SEQUENCE -> phase(2800, i * 180).let { p ->
            when {
                p < 0.25f -> 0.07f + 0.93f * (p / 0.25f)
                p < 0.6f -> 1f
                p < 0.85f -> 1f - 0.93f * ((p - 0.6f) / 0.25f)
                else -> 0.07f
            }
        }
        LedMode.PULSE -> wave(phase(1900, 0), 0.16f)
        LedMode.ASYNC -> wave(phase(1700, asyncOffsets[i]), 0.16f)
        LedMode.STEADY -> wave(phase(3600, 0), 0.9f)
        LedMode.FLICK -> if (i < 3) 0.07f else if (phase(400, 0) < 0.5f) 1f else 0.2f
        else -> 1f
    }
}

private fun staticAlpha(mode: LedMode, i: Int) = if (mode == LedMode.FLICK && i < 3) 0.07f else 1f

/** [bottomColor], when set, lights the first two strokes (the bottom LED pairs) in their own color. */
@Composable
fun LedStrokes(color: Color, mode: LedMode, size: Dp, animate: Boolean, modifier: Modifier = Modifier, bottomColor: Color? = null) {
    val width = size * (14f / 116f)
    val looping = animate && mode in setOf(LedMode.SEQUENCE, LedMode.PULSE, LedMode.ASYNC, LedMode.STEADY, LedMode.FLICK)
    // shortcut: clock restarts every ~16 min, a one-frame jump in the loop; fine for a status animation.
    // Animated values are read inside graphicsLayer, so frames redraw without recomposing.
    val clock = if (looping) {
        rememberInfiniteTransition(label = "leds").animateFloat(
            initialValue = 0f,
            targetValue = 1_000_000f,
            animationSpec = infiniteRepeatable(tween(1_000_000, easing = LinearEasing), RepeatMode.Restart),
            label = "t",
        )
    } else null
    val ignite = remember(mode) { Animatable(if (animate && mode == LedMode.IGNITE) 0f else 1_200f) }
    if (animate && mode == LedMode.IGNITE) {
        LaunchedEffect(mode) { ignite.animateTo(1_200f, tween(1_200, easing = LinearEasing)) }
    }
    Row(modifier.height(size), horizontalArrangement = Arrangement.spacedBy(width), verticalAlignment = Alignment.Bottom) {
        strokeHeights.forEachIndexed { i, h ->
            val shape = RoundedCornerShape(width / 2)
            val stroke = Modifier.width(width).height(size * h)
            when (mode) {
                LedMode.OFF -> Box(stroke.border(1.5.dp, OffOutline, shape))
                LedMode.UNKNOWN -> Box(stroke.drawBehind {
                    val r = this.size.width / 2
                    drawRoundRect(
                        UnknownOutline, cornerRadius = CornerRadius(r, r),
                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                    )
                })
                else -> {
                    val lit = if (i < 2 && bottomColor != null) bottomColor else color
                    Box(stroke.background(lerp(StrokeTrack, lit, 0.16f), shape)) {
                        Box(
                            Modifier.matchParentSize()
                                .graphicsLayer {
                                    val progress = if (mode == LedMode.IGNITE) ((ignite.value - i * 140f) / 700f).coerceIn(0f, 1f) else 1f
                                    this.alpha = when {
                                        mode == LedMode.IGNITE -> progress
                                        clock != null -> strokeAlpha(mode, i, clock.value)
                                        else -> staticAlpha(mode, i)
                                    }
                                    scaleY = 0.3f + 0.7f * progress
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                                }
                                .background(lit, shape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ListenRing(kind: CastKind, animate: Boolean) {
    val done = kind == CastKind.ACK
    val tint = if (done) WandColors.Ok else WandColors.Gilt
    val period = if (kind == CastKind.READING) 1100 else 3000
    val ring = if (animate && !done) {
        rememberInfiniteTransition(label = "ring").animateFloat(
            0f, 1f, infiniteRepeatable(tween(period, easing = LinearEasing)), label = "p",
        )
    } else null
    Box(
        Modifier.size(44.dp)
            .drawBehind {
                ring?.value?.let { r -> listOf(r, (r + 0.5f) % 1f) }?.forEach { p ->
                    drawCircle(tint.copy(alpha = 0.7f * (1f - p)), radius = this.size.minDimension / 2 * (0.9f + 0.6f * p), style = Stroke(1.5.dp.toPx()))
                }
            }
            .background(tint.copy(alpha = if (done) 0.14f else 0.12f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (done) Icons.Rounded.Check else Icons.Rounded.Nfc, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun presentationTitle(p: CastPresentation): String =
    if (p.titleArg != null) stringResource(p.title, p.titleArg) else stringResource(p.title)

@Composable
private fun presentationBody(p: CastPresentation): String =
    if (p.bodyArg != null) stringResource(p.body, p.bodyArg) else stringResource(p.body)

/** Lanzar and Lab show this instead of the status line while NFC is off; it goes away by itself when NFC comes back. */
@Composable
fun NfcOffLine(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(44.dp).background(WandColors.Gilt.copy(alpha = 0.08f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Rounded.Nfc, contentDescription = null, tint = WandColors.Gilt,
                modifier = Modifier.size(22.dp).drawWithContent {
                    drawContent()
                    drawLine(WandColors.Gilt, Offset(0f, 0f), Offset(size.width, size.height), strokeWidth = 2.dp.toPx())
                },
            )
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.nfc_off_title), color = WandColors.Gilt, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(stringResource(R.string.nfc_off_body), color = WandColors.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp))
            Button(
                onClick = { openNfcSettings(context) },
                colors = ButtonDefaults.buttonColors(containerColor = WandColors.Gilt, contentColor = WandColors.GiltText),
                modifier = Modifier.padding(top = 12.dp).heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.nfc_off_action)) }
            Text(stringResource(R.string.nfc_off_note), color = WandColors.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** Android won't let an app switch NFC on; this opens the system setting. */
fun openNfcSettings(context: android.content.Context) {
    val nfc = android.content.Intent(Settings.ACTION_NFC_SETTINGS)
    runCatching { context.startActivity(nfc) }.onFailure {
        runCatching { context.startActivity(android.content.Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
    }
}

@Composable
fun StatusLine(p: CastPresentation, animate: Boolean, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ListenRing(p.kind, animate)
        Column(Modifier.weight(1f)) {
            val color = when (p.kind) {
                CastKind.ACK -> WandColors.Ok
                CastKind.READING -> WandColors.Gilt
                else -> WandColors.Ivory
            }
            Text(presentationTitle(p), color = color, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(presentationBody(p), color = WandColors.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp))
            if (p.kind == CastKind.READING) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(4.dp),
                    color = WandColors.Gilt,
                    trackColor = WandColors.Rule,
                )
            }
        }
    }
}

@Composable
fun ErrorCard(p: CastPresentation, onRecovery: (Recovery) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = WandColors.Surface,
        border = BorderStroke(1.dp, ErrorBorder),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WandColors.Danger, modifier = Modifier.size(20.dp))
                Text(presentationTitle(p), color = WandColors.Danger, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            Text(presentationBody(p), color = WandColors.Muted, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 4.dp))
            p.recovery?.let { r ->
                val label = when (r) {
                    Recovery.DESCRIBE -> R.string.cast_noack_action
                    Recovery.SETTINGS -> R.string.cast_action_settings
                    Recovery.PASSWORD -> R.string.cast_action_password
                }
                TextButton(onClick = { onRecovery(r) }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text(stringResource(label) + " →", color = WandColors.Gilt, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun Badge(text: String, color: Color, mono: Boolean = false) {
    Text(
        text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = if (mono) FontFamily.Monospace else null,
        modifier = Modifier.background(WandColors.Raised, RoundedCornerShape(12.dp)).padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

@Composable
private fun Seal(time: String, animate: Boolean) {
    val pop = remember { Animatable(if (animate) 0f else 1f) }
    if (animate) LaunchedEffect(Unit) { pop.animateTo(1f, tween(320)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(72.dp)
                .graphicsLayer {
                    alpha = pop.value
                    val s = 1.8f - 0.8f * pop.value
                    scaleX = s; scaleY = s
                    rotationZ = -28f * (1f - pop.value)
                }
                .background(
                    Brush.radialGradient(
                        0f to Color(0xFFFDECC4), 0.4f to WandColors.Gilt, 1f to Color(0xFFB48D3D),
                        center = Offset.Unspecified,
                    ),
                    CircleShape,
                )
                .border(3.dp, Color(0xFFE9CB8E), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF3A2A16), modifier = Modifier.size(30.dp))
        }
        Text(stringResource(R.string.effect_ack_seal, time), color = WandColors.Gilt, fontSize = 12.sp)
    }
}

@Composable
fun EffectHero(
    view: EffectView,
    kind: CastKind,
    ackAtMillis: Long?,
    showCode: Boolean,
    onToggleFavorite: (() -> Unit)?,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = effectColor(view)
    val context = LocalContext.current
    val flare = remember(ackAtMillis) { Animatable(if (animate && ackAtMillis != null) 0.7f else 1f) }
    if (animate && ackAtMillis != null) LaunchedEffect(ackAtMillis) { flare.animateTo(1f, tween(1600)) }
    Box(modifier.fillMaxWidth()) {
        Canvas(Modifier.matchParentSize().graphicsLayer { scaleX = flare.value; scaleY = flare.value }) {
            val dim = if (kind == CastKind.ERROR) 0.28f else 1f
            val center = Offset(size.width * 0.42f, size.height * 0.56f)
            val radius = size.maxDimension * 0.75f
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = 0.30f * dim), Color.Transparent), center = center, radius = radius),
                radius = radius,
                center = center,
            )
        }
        Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).background(color, CircleShape))
                Text(effectSubtitle(view, withVibration = false), color = SoftIvory, fontSize = 13.sp, modifier = Modifier.weight(1f))
                if (showCode) Badge(view.codeLabel, WandColors.Muted, mono = true)
                if (onToggleFavorite != null) IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (view.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(if (view.favorite) R.string.favorite_remove else R.string.favorite_add),
                        tint = WandColors.Gilt,
                    )
                }
            }
            Text(effectName(view), style = WandType.display(42), color = WandColors.Ivory, modifier = Modifier.padding(top = 14.dp, bottom = 26.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                val mode = when (kind) {
                    CastKind.ACK -> LedMode.IGNITE
                    CastKind.ERROR -> LedMode.OFF
                    else -> ledModeOf(view)
                }
                LedStrokes(color, mode, 116.dp, animate)
                if (ackAtMillis != null) Seal(android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(ackAtMillis)), animate)
            }
            view.note?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = SoftIvory, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 22.dp))
            }
            vibrationLabel(view.vibrates)?.let {
                Text(it, color = WandColors.Gilt, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
fun CommunityBadge(count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.border(1.dp, WandColors.Gilt, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Groups, contentDescription = null, tint = WandColors.Gilt, modifier = Modifier.size(14.dp))
        Text(pluralStringResource(R.plurals.community_badge, count, count), color = WandColors.Gilt, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun EffectRow(
    view: EffectView,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    action: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    community: Int? = null,
    // Replaces the colour/pattern summary line.
    lines: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp, 48.dp).background(SwatchBg, RoundedCornerShape(10.dp)), contentAlignment = Alignment.BottomCenter) {
                LedStrokes(effectColor(view), ledModeOf(view), 30.dp, animate = false, modifier = Modifier.padding(bottom = 9.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(effectName(view), color = WandColors.Ivory, fontWeight = FontWeight.Medium)
                if (lines != null) lines()
                else Text(effectSubtitle(view, withVibration = true), color = WandColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                community?.let { CommunityBadge(it, Modifier.padding(top = 6.dp)) }
            }
            if (selected) Badge(stringResource(R.string.effect_selected), WandColors.Gilt)
            action?.let { Text("$it →", color = WandColors.Gilt, fontWeight = FontWeight.Medium, fontSize = 14.sp) }
            trailing?.invoke()
        }
        HorizontalDivider(color = WandColors.Rule)
    }
}
