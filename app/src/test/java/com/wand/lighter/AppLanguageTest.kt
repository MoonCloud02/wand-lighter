package com.wand.lighter

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test fun fromTagMatchesLanguageOnly() {
        assertEquals(AppLanguage.ES, AppLanguage.fromTag("es-CO"))
        assertEquals(AppLanguage.EN, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("fr"))
    }
}
