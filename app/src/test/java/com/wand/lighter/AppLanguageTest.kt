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

    @Test fun observationLanguageIsTheAppsChoiceOrTheFallback() {
        assertEquals("es", AppLanguage.ES.languageOr("fr"))
        assertEquals("en", AppLanguage.EN.languageOr("es"))
        assertEquals("fr", AppLanguage.SYSTEM.languageOr("fr"))
    }

    @Test fun effectiveResolvesFollowThePhoneToTheAppsTwoLanguages() {
        assertEquals(AppLanguage.ES, AppLanguage.SYSTEM.effective("es"))
        assertEquals(AppLanguage.EN, AppLanguage.SYSTEM.effective("fr"))
        assertEquals(AppLanguage.EN, AppLanguage.EN.effective("es"))
        assertEquals(AppLanguage.ES, AppLanguage.ES.effective("en"))
    }
}
