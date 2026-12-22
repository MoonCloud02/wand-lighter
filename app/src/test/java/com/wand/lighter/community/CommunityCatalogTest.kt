package com.wand.lighter.community

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityCatalogTest {
    private val hours12 = 12 * 60 * 60 * 1000L

    private fun body(version: Int, vararg effects: String) =
        """{"version":$version,"effects":[${effects.joinToString(",")}]}"""

    private fun eff(hi: Int, lo: Int, extra: String = "") =
        """{"hi":$hi,"lo":$lo,"name":"Lumos","wandCount":3$extra}"""

    @Test fun parsesPublishedEffects() {
        val c = CommunityCatalogJson.parse(
            body(4, eff(1, 2, ""","description":"d","color":"blue","pattern":"pulse","vibrates":true""")),
        )!!
        assertEquals(4, c.version)
        assertEquals(
            CommunityEffect(1, 2, "Lumos", "d", "blue", "pulse", true, 3),
            c.find(1, 2),
        )
        assertNull(c.find(2, 1))
    }

    @Test fun badEntryIsSkippedOthersKept() {
        val c = CommunityCatalogJson.parse(
            body(
                1, eff(1, 1), eff(300, 1),
                """{"hi":1,"lo":2,"name":"","wandCount":1}""",
                """{"hi":1,"lo":3,"name":"x","wandCount":-1}""",
                """"x"""", eff(2, 2),
            ),
        )!!
        assertEquals(listOf(1 to 1, 2 to 2), c.effects.map { it.hi to it.lo })
    }

    @Test fun unknownColorBecomesNullEntryKept() {
        val c = CommunityCatalogJson.parse(body(1, eff(1, 1, ""","color":"teal","pattern":"zig"""")))!!
        val e = c.find(1, 1)!!
        assertNull(e.color)
        assertNull(e.pattern)
    }

    // The live server sends JSON null for absent fields; Android's optString would read it as the text "null".
    @Test fun jsonNullFieldsAreAbsent() {
        val e = CommunityCatalogJson.parse(
            body(1, eff(1, 1, ""","description":null,"color":null,"pattern":null,"vibrates":null""")),
        )!!.find(1, 1)!!
        assertEquals(CommunityEffect(1, 1, "Lumos", null, null, null, null, 3), e)
    }

    @Test fun nullOrNonStringNameSkipsEntry() {
        val c = CommunityCatalogJson.parse(
            body(
                1,
                """{"hi":1,"lo":1,"name":null,"wandCount":1}""",
                """{"hi":1,"lo":2,"name":5,"wandCount":1}""",
                """{"hi":1,"lo":3,"wandCount":1}""",
                eff(2, 2),
            ),
        )!!
        assertEquals(listOf(2 to 2), c.effects.map { it.hi to it.lo })
    }

    @Test fun nonStringOptionalFieldsBecomeNull() {
        val e = CommunityCatalogJson.parse(
            body(1, eff(1, 1, ""","description":7,"color":true,"pattern":{}""")),
        )!!.find(1, 1)!!
        assertNull(e.description)
        assertNull(e.color)
        assertNull(e.pattern)
    }

    @Test fun notJsonOrNoEffectsArrayIsRejected() {
        assertNull(CommunityCatalogJson.parse("nope"))
        assertNull(CommunityCatalogJson.parse("""{"version":1}"""))
    }

    @Test fun lowerVersionStillReplacesCache() {
        val kv = MemoryKeyValue()
        val cache = CatalogCache(kv)
        val api = FakeCommunityApi(catalog = CatalogFetch.Updated(body(5, eff(1, 1)), "\"v5\""))
        cache.refresh(api, 0L)
        api.catalog = CatalogFetch.Updated(body(2, eff(2, 2)), "\"v2\"")
        val shown = cache.refresh(api, 1L)!!
        assertEquals(2, shown.version)
        assertEquals(2, cache.load()!!.version)
        assertEquals("\"v2\"", kv.getString("catalog_etag"))
    }

    @Test fun emptyCatalogClearsBadges() {
        val cache = CatalogCache(MemoryKeyValue())
        val api = FakeCommunityApi(catalog = CatalogFetch.Updated(body(1, eff(1, 1)), null))
        cache.refresh(api, 0L)
        api.catalog = CatalogFetch.Updated(body(2), null)
        val shown = cache.refresh(api, 1L)!!
        assertTrue(shown.effects.isEmpty())
        assertNull(cache.load()!!.find(1, 1))
    }

    @Test fun dueAfter12HoursNotBefore() {
        val kv = MemoryKeyValue()
        val cache = CatalogCache(kv)
        assertTrue(cache.isDue(5L))
        kv.putLong("catalog_fetched_at", 1000L)
        assertEquals(false, cache.isDue(1000L + hours12 - 1))
        assertTrue(cache.isDue(1000L + hours12))
    }

    @Test fun fetchTimeInTheFutureIsDue() {
        val kv = MemoryKeyValue()
        kv.putLong("catalog_fetched_at", 5000L)
        assertTrue(CatalogCache(kv).isDue(4999L))
    }

    @Test fun notModifiedOnlyTouchesFetchTime() {
        val kv = MemoryKeyValue()
        val cache = CatalogCache(kv)
        cache.refresh(FakeCommunityApi(catalog = CatalogFetch.Updated(body(1, eff(1, 1)), "\"v1\"")), 10L)
        val shown = cache.refresh(FakeCommunityApi(catalog = CatalogFetch.NotModified), 99L)
        assertNotNull(shown!!.find(1, 1))
        assertEquals(99L, kv.getLong("catalog_fetched_at"))
        assertEquals("\"v1\"", kv.getString("catalog_etag"))
    }

    @Test fun failedFetchKeepsCacheAndStaysDue() {
        val kv = MemoryKeyValue()
        val cache = CatalogCache(kv)
        cache.refresh(FakeCommunityApi(catalog = CatalogFetch.Updated(body(1, eff(1, 1)), "\"v1\"")), 10L)
        val shown = cache.refresh(FakeCommunityApi(catalog = CatalogFetch.Failed), 10L + hours12)
        assertNotNull(shown!!.find(1, 1))
        assertEquals(10L, kv.getLong("catalog_fetched_at"))
        assertTrue(cache.isDue(10L + hours12))
    }

    @Test fun unparsableUpdateKeepsOldCache() {
        val kv = MemoryKeyValue()
        val cache = CatalogCache(kv)
        cache.refresh(FakeCommunityApi(catalog = CatalogFetch.Updated(body(1, eff(1, 1)), "\"v1\"")), 10L)
        val shown = cache.refresh(FakeCommunityApi(catalog = CatalogFetch.Updated("garbage", "\"v9\"")), 20L)
        assertNotNull(shown!!.find(1, 1))
        assertEquals("\"v1\"", kv.getString("catalog_etag"))
    }

    @Test fun sendsStoredEtagAsIfNoneMatch() {
        val cache = CatalogCache(MemoryKeyValue())
        val api = FakeCommunityApi(catalog = CatalogFetch.Updated(body(1), "\"v1\""))
        cache.refresh(api, 0L)
        assertNull(api.lastEtag)
        cache.refresh(api, 1L)
        assertEquals("\"v1\"", api.lastEtag)
    }

    private fun effect(hi: Int, lo: Int, name: String, wandCount: Int) =
        CommunityEffect(hi, lo, name, null, "yellow", "sequence", null, wandCount)

    @Test fun serverEntriesWinAndBundledOnesStay() {
        val server = CommunityCatalog(3, listOf(effect(0x2A, 0x10, "Servidor", wandCount = 4)))
        val bundled = CommunityCatalog(1, listOf(effect(0x2A, 0x10, "Incluido", 0), effect(0xDE, 0x10, "Atardecer", 0)))
        val merged = server.plus(bundled)
        assertEquals(3, merged.version)
        assertEquals("Servidor", merged.find(0x2A, 0x10)!!.name)
        assertEquals("Atardecer", merged.find(0xDE, 0x10)!!.name)
        assertEquals(2, merged.effects.size)
    }

    private val white = eff(16, 16, ""","description":"Sube.","nameEn":"White sequence","descriptionEn":"Rises."""")

    @Test fun parsesEnglish() {
        val e = CommunityCatalogJson.parse(body(1, white))!!.find(16, 16)!!
        assertEquals("White sequence", e.nameEn)
        assertEquals("Rises.", e.descriptionEn)
    }

    @Test fun badEnglishDropsOnlyTheField() {
        for (bad in listOf("\"${"x".repeat(61)}\"", "null", "5", "\"  \"")) {
            val e = CommunityCatalogJson.parse(body(1, eff(1, 2, ""","nameEn":$bad,"descriptionEn":null""")))!!.find(1, 2)!!
            assertEquals("Lumos", e.name)
            assertNull(bad, e.nameEn)
            assertNull(e.descriptionEn)
        }
    }

    @Test fun localizedPicksLanguage() {
        val c = CommunityCatalogJson.parse(body(1, white))!!
        c.localized(spanish = false).find(16, 16)!!.let { assertEquals("White sequence" to "Rises.", it.name to it.description) }
        c.localized(spanish = true).find(16, 16)!!.let { assertEquals("Lumos" to "Sube.", it.name to it.description) }
    }

    @Test fun localizedFallsBack() {
        val c = CommunityCatalogJson.parse(body(1, eff(1, 2, ""","description":"Sube.""""), eff(3, 4, ""","descriptionEn":"Rises."""")))!!
        c.localized(spanish = false).find(1, 2)!!.let { assertEquals("Lumos" to "Sube.", it.name to it.description) }
        assertEquals("Rises.", c.localized(spanish = true).find(3, 4)!!.description)
    }
}
