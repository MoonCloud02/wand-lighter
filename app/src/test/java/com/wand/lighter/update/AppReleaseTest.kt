package com.wand.lighter.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppReleaseTest {
    private val apk = "https://github.com/MoonCloud02/wand-lighter/releases/download/v2.0-alpha2/WandLighter-v2.0-alpha2.apk"
    private val sha = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"
    private val notes = "https://github.com/MoonCloud02/wand-lighter/releases/tag/v2.0-alpha2"

    private fun json(
        code: String = "5",
        name: String = "\"2.0-alpha2\"",
        url: String = "\"$apk\"",
        hash: String = "\"$sha\"",
        size: String = "12345678",
        notesUrl: String = "\"$notes\"",
    ) = """{"versionCode":$code,"versionName":$name,"apkUrl":$url,"sha256":$hash,"size":$size,"notesUrl":$notesUrl}"""

    @Test fun parsesServerFixture() {
        val fixture = """{"versionCode":5,"versionName":"2.0-alpha2","apkUrl":"https://github.com/MoonCloud02/wand-lighter/releases/download/v2.0-alpha2/WandLighter-v2.0-alpha2.apk","sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08","size":12345678,"notesUrl":"https://github.com/MoonCloud02/wand-lighter/releases/tag/v2.0-alpha2"}"""
        assertEquals(AppRelease(5, "2.0-alpha2", apk, sha, 12345678L, notes), AppReleaseJson.parse(fixture))
    }

    @Test fun acceptsLimits() {
        assertEquals(209715200L, AppReleaseJson.parse(json(size = "209715200"))?.size)
        assertEquals(1L, AppReleaseJson.parse(json(size = "1"))?.size)
    }

    @Test fun rejectsHttpUrl() = assertNull(AppReleaseJson.parse(json(url = "\"${apk.replace("https", "http")}\"")))
    @Test fun rejectsOtherHost() = assertNull(AppReleaseJson.parse(json(url = "\"${apk.replace("github.com", "evil.com")}\"")))
    @Test fun rejectsNoApkSuffix() = assertNull(AppReleaseJson.parse(json(url = "\"${apk.removeSuffix(".apk")}.zip\"")))
    @Test fun rejectsUppercaseSha() = assertNull(AppReleaseJson.parse(json(hash = "\"${sha.uppercase()}\"")))
    @Test fun rejects63CharSha() = assertNull(AppReleaseJson.parse(json(hash = "\"${sha.drop(1)}\"")))
    @Test fun rejectsSizeZero() = assertNull(AppReleaseJson.parse(json(size = "0")))
    @Test fun rejectsSizeOverLimit() = assertNull(AppReleaseJson.parse(json(size = "209715201")))
    @Test fun rejectsFractionalSize() = assertNull(AppReleaseJson.parse(json(size = "100.5")))
    @Test fun rejectsVersionCodeZero() = assertNull(AppReleaseJson.parse(json(code = "0")))
    @Test fun rejectsVersionCodeAsText() = assertNull(AppReleaseJson.parse(json(code = "\"5\"")))
    @Test fun rejectsNullName() = assertNull(AppReleaseJson.parse(json(name = "null")))
    @Test fun rejects21CharName() = assertNull(AppReleaseJson.parse(json(name = "\"${"a".repeat(21)}\"")))
    @Test fun rejectsNameWithNewline() = assertNull(AppReleaseJson.parse(json(name = "\"2.0\\nx\"")))
    @Test fun rejectsNameWithLineSeparatorOrInvisibleFormatChars() {
        for (bad in listOf("\\u2028", "\\u2029", "\\u200b", "\\u202e")) {
            assertNull(bad, AppReleaseJson.parse(json(name = "\"2.0${bad}x\"")))
        }
    }
    @Test fun rejectsEmptyName() = assertNull(AppReleaseJson.parse(json(name = "\"\"")))
    @Test fun rejectsNotesOnAnotherRepo() =
        assertNull(AppReleaseJson.parse(json(notesUrl = "\"${notes.replace("wand-lighter", "other")}\"")))
    @Test fun rejectsDotSegmentsInApkUrl() =
        assertNull(AppReleaseJson.parse(json(url = "\"${AppReleaseJson.APK_PREFIX}../../../../x/y/releases/download/v/a.apk\"")))
    @Test fun rejectsEncodedQueryFragmentOrBackslashInApkUrl() {
        for (bad in listOf("%2e%2e", "?x=1", "#f", "\\\\")) {
            assertNull(bad, AppReleaseJson.parse(json(url = "\"${apk.replace("v2.0-alpha2/", "v2.0-alpha2/$bad")}\"")))
        }
    }
    @Test fun rejectsDotSegmentsInNotesUrl() =
        assertNull(AppReleaseJson.parse(json(notesUrl = "\"https://github.com/MoonCloud02/wand-lighter/releases/../../other/x\"")))
    @Test fun rejectsMalformedJson() = assertNull(AppReleaseJson.parse("{not json"))
}
