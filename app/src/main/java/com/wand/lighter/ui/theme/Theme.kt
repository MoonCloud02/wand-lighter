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
    onBackground = WandColors.Ivory,
    onSurface = WandColors.Ivory,
    onSurfaceVariant = WandColors.Muted,
    primary = WandColors.Oxblood,
    onPrimary = WandColors.Ivory,
    secondary = WandColors.Gilt,
    onSecondary = WandColors.Ink,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF2E4A3E),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFE2C46F),
    outline = WandColors.Gilt,
    outlineVariant = WandColors.Rule,
    tertiary = WandColors.Ivory,
    onTertiary = WandColors.Ink,
)

@Composable
fun WandTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NightScheme,
        typography = MaterialTheme.typography,
        content = content,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0F2A22)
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
