package com.wand.lighter.ui

import com.wand.lighter.CommandWord
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class CommandFieldsUiTest {
    @Test fun everyFieldHasOneNamePerValueInBothLanguages() {
        for (path in listOf("src/main/res/values/strings.xml", "src/main/res/values-es/strings.xml")) {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(path))
            val arrays = doc.getElementsByTagName("string-array")
            val sizes = (0 until arrays.length).associate { i ->
                val e = arrays.item(i) as Element
                e.getAttribute("name") to e.getElementsByTagName("item").length
            }
            for ((field, name) in commandFieldArrayNames) assertEquals("$path $name", field.size, sizes[name])
        }
    }

    @Test fun irAndNoLightHaveNoSwatchAndVisibleColorsDo() {
        assertNull(colorSwatchArgb(14))
        assertNull(colorSwatchArgb(15))
        assertEquals(0xFF8FE0A0, colorSwatchArgb(3))
        for (c in 0..13) assertNotNull(colorSwatchArgb(c))
    }

    @Test fun speedHintOnlyForWavesAndFlashesWithVibrationBits() {
        assertTrue(showsVibrationHint(CommandWord.decode(0x5D, 0x10)))
        assertTrue(showsVibrationHint(CommandWord.decode(0xDE, 0x10)))
        assertFalse(showsVibrationHint(CommandWord.decode(0x4B, 0x38)))
        assertFalse(showsVibrationHint(CommandWord.decode(0x1A, 0x10)))
        assertFalse(showsVibrationHint(CommandWord.decode(0xAA, 0x10)))
        assertFalse(showsVibrationHint(CommandWord.decode(0x58, 0x87)))
    }

    @Test fun optionLabelPrefixesTheIndex() {
        assertEquals("6 · Rosa", optionLabel(6, "Rosa"))
    }
}
