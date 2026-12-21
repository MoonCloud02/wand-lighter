package com.wand.lighter.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.wand.lighter.R

private val Bodoni = FontFamily(
    Font(R.font.bodoni_moda_medium, FontWeight.Medium),
    Font(R.font.bodoni_moda_bold, FontWeight.Bold),
)

private val OldStandard = FontFamily(
    Font(R.font.old_standard_tt_regular, FontWeight.Normal),
    Font(R.font.old_standard_tt_italic, FontWeight.Normal, FontStyle.Italic),
)

object WandType {
    val fascia = TextStyle(
        fontFamily = Bodoni,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = 0.08.em,
    )
    val spellName = TextStyle(
        fontFamily = Bodoni,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
    )
    val ticketNumber = TextStyle(
        fontFamily = Bodoni,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        letterSpacing = 0.18.em,
    )
    val efecto = TextStyle(
        fontFamily = OldStandard,
        fontWeight = FontWeight.Normal,
        fontStyle = FontStyle.Italic,
        fontSize = 17.sp,
    )
    val sectionLabel = TextStyle(
        fontFamily = Bodoni,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        letterSpacing = 0.06.em,
    )

    fun display(sizeSp: Int) = TextStyle(
        fontFamily = Bodoni,
        fontWeight = FontWeight.Medium,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 1.1f).sp,
    )
}
