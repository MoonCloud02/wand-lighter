package com.wand.lighter.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val NightScheme = darkColorScheme(
    background = WandColors.Fascia,
    surface = WandColors.Fascia,
    surfaceContainer = WandColors.Surface,
    surfaceContainerLow = WandColors.Surface,
    surfaceContainerHigh = WandColors.Raised,
    surfaceContainerHighest = WandColors.Raised,
    surfaceVariant = WandColors.Raised,
    onBackground = WandColors.Ivory,
    onSurface = WandColors.Ivory,
    onSurfaceVariant = WandColors.Muted,
    primary = WandColors.Gilt,
    onPrimary = WandColors.GiltText,
    secondary = WandColors.Gilt,
    onSecondary = WandColors.GiltText,
    secondaryContainer = WandColors.Gilt.copy(alpha = 0.22f),
    onSecondaryContainer = WandColors.Gilt,
    outline = WandColors.Rule,
    outlineVariant = WandColors.Rule,
    tertiary = WandColors.Ivory,
    onTertiary = WandColors.Ink,
    error = WandColors.Danger,
    onError = WandColors.Ink,
    inverseSurface = androidx.compose.ui.graphics.Color(0xFFEFE6F2),
    inverseOnSurface = androidx.compose.ui.graphics.Color(0xFF2A2030),
    inversePrimary = androidx.compose.ui.graphics.Color(0xFF6B4B14),
)

@Composable
fun WandTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NightScheme,
        typography = MaterialTheme.typography,
        content = content,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF261C31)
@Composable
private fun WandThemePreview() {
    WandTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.padding(24.dp)) {
                Text("VARITA GEN 2", style = WandType.fascia, color = WandColors.Gilt)
                Text("Lanzar", style = WandType.spellName, color = WandColors.Ivory)
                Text("Efecto.", style = WandType.efecto, color = WandColors.Muted)
            }
        }
    }
}
