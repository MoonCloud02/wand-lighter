package com.wand.lighter.update

import com.wand.lighter.community.FakeCommunityApi
import com.wand.lighter.community.LatestFetch
import com.wand.lighter.community.MemoryKeyValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckTest {
    private fun body(code: Int) =
        """{"versionCode":$code,"versionName":"2.0-a$code","apkUrl":"https://github.com/MoonCloud02/wand-lighter/releases/download/v$code/a.apk","sha256":"${"a".repeat(64)}","size":1000,"notesUrl":"https://github.com/MoonCloud02/wand-lighter/releases/tag/v$code"}"""

    private val day = 24 * 60 * 60 * 1000L

    private val hour = 60 * 60 * 1000L

    @Test fun dueAfterOneHour() {
        val kv = MemoryKeyValue()
        val c = UpdateCheck(kv)
        assertTrue(c.isDue(1000))
        c.refresh(FakeCommunityApi(latest = LatestFetch.None), 1000)
        assertFalse(c.isDue(1000 + hour - 1))
        assertTrue(c.isDue(1000 + hour))
    }

    @Test fun dueWhenClockSetBack() {
        val c = UpdateCheck(MemoryKeyValue())
        c.refresh(FakeCommunityApi(latest = LatestFetch.None), 5000)
        assertTrue(c.isDue(4000))
    }

    @Test fun updatedIsStored() {
        val kv = MemoryKeyValue()
        val r = UpdateCheck(kv).refresh(FakeCommunityApi(latest = LatestFetch.Updated(body(5), "\"e1\"")), 10)
        assertEquals(5, r?.versionCode)
        assertEquals(5, UpdateCheck(kv).load()?.versionCode)
        assertEquals("\"e1\"", kv.getString("update_etag"))
    }

    @Test fun invalidBodyIsNotStored() {
        val kv = MemoryKeyValue()
        val c = UpdateCheck(kv)
        c.refresh(FakeCommunityApi(latest = LatestFetch.Updated("{}", "\"e\"")), 10)
        assertNull(c.load())
        assertNull(kv.getString("update_json"))
    }

    @Test fun noneClearsStored() {
        val kv = MemoryKeyValue()
        val c = UpdateCheck(kv)
        c.refresh(FakeCommunityApi(latest = LatestFetch.Updated(body(5), "\"e1\"")), 10)
        c.refresh(FakeCommunityApi(latest = LatestFetch.None), 20)
        assertNull(c.load())
        assertNull(kv.getString("update_etag"))
    }

    @Test fun notModifiedKeepsStoredAndTouchesTime() {
        val kv = MemoryKeyValue()
        val c = UpdateCheck(kv)
        c.refresh(FakeCommunityApi(latest = LatestFetch.Updated(body(5), "\"e1\"")), 10)
        val api = FakeCommunityApi(latest = LatestFetch.NotModified)
        assertEquals(5, c.refresh(api, 10 + day)?.versionCode)
        assertEquals("\"e1\"", api.latestEtag)
        assertFalse(c.isDue(10 + day + 1))
    }

    @Test fun failedKeepsStored() {
        val c = UpdateCheck(MemoryKeyValue())
        c.refresh(FakeCommunityApi(latest = LatestFetch.Updated(body(5), null)), 10)
        assertEquals(5, c.refresh(FakeCommunityApi(latest = LatestFetch.Failed), 20)?.versionCode)
        assertTrue(c.isDue(10 + day))
    }

    @Test fun offerOnlyWhenNewer() {
        val c = UpdateCheck(MemoryKeyValue())
        c.refresh(FakeCommunityApi(latest = LatestFetch.Updated(body(5), null)), 10)
        assertNull(c.offer(5))
        assertNull(c.offer(6))
        assertEquals(5, c.offer(4)?.versionCode)
    }

    @Test fun hideRemembersCode() {
        val c = UpdateCheck(MemoryKeyValue())
        assertNull(c.hiddenCode())
        c.hide(5)
        assertEquals(5, c.hiddenCode())
    }

    @Test fun checkedOkFalseUntilFirstSuccess() {
        val c = UpdateCheck(MemoryKeyValue())
        assertFalse(c.checkedOk())
        c.refresh(FakeCommunityApi(latest = LatestFetch.Failed), 10)
        assertFalse(c.checkedOk())
        c.refresh(FakeCommunityApi(latest = LatestFetch.None), 20)
        assertTrue(c.checkedOk())
    }

    @Test fun checkedOkMeansLastCheckSucceeded() {
        val c = UpdateCheck(MemoryKeyValue())
        c.refresh(FakeCommunityApi(latest = LatestFetch.Updated(body(5), null)), 10)
        assertTrue(c.checkedOk())
        c.refresh(FakeCommunityApi(latest = LatestFetch.Failed), 20)
        assertFalse(c.checkedOk())
        c.refresh(FakeCommunityApi(latest = LatestFetch.NotModified), 30)
        assertTrue(c.checkedOk())
    }

    @Test fun invalidBodyClearsStoredOffer() {
        val kv = MemoryKeyValue()
        val c = UpdateCheck(kv)
        c.refresh(FakeCommunityApi(latest = LatestFetch.Updated(body(5), "\"e1\"")), 10)
        assertNull(c.refresh(FakeCommunityApi(latest = LatestFetch.Updated("{}", "\"e2\"")), 20))
        assertNull(kv.getString("update_json"))
        assertNull(kv.getString("update_etag"))
    }

    @Test fun hiddenCodeOutsideIntRangeIsNull() {
        val kv = MemoryKeyValue()
        kv.putLong("update_hidden_code", Int.MAX_VALUE.toLong() + 1)
        assertNull(UpdateCheck(kv).hiddenCode())
    }
}
