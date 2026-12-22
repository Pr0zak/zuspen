package io.github.pr0zak.zuspen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    private val base = "https://github.com/Pr0zak/zuspen/releases/download"

    private fun rel(v: String, url: String = "$base/v$v/zuspen-$v.apk", size: Long = 1000, extra: String = "") =
        """{"tag_name":"v$v",$extra"assets":[{"name":"zuspen-$v.aab","browser_download_url":"$base/v$v/zuspen-$v.aab","size":5},
            {"name":"zuspen-$v.apk","browser_download_url":"$url","size":$size}]}"""

    @Test
    fun highest_version_wins_whatever_the_order() {
        val r = Updater.newest("[${rel("0.9.0")},${rel("0.10.2")},${rel("0.2.11")}]")!!
        assertEquals("0.10.2", r.version)
        assertEquals(1002, r.code)
        assertEquals("$base/v0.10.2/zuspen-0.10.2.apk", r.url)
    }

    @Test
    fun drafts_other_tags_and_releases_without_an_apk_are_skipped() {
        assertNull(Updater.newest("[]"))
        assertNull(Updater.newest("""[${rel("1.0.0", extra = "\"draft\":true,")},${rel("1.0.0", extra = "\"prerelease\":true,")},
            {"tag_name":"v1.0.0","assets":[]},{"tag_name":"nightly","assets":[{"name":"a.apk"}]}]"""))
        assertNull(Updater.newest("[${rel("1.0.0", size = 0)}]"))
    }

    @Test
    fun only_this_repos_downloads_are_taken() {
        assertTrue(Updater.isOurs("$base/v0.2.0/zuspen-0.2.0.apk"))
        for (u in listOf(
            "http://github.com/Pr0zak/zuspen/releases/download/v1/a.apk", "https://github.com/other/zuspen/releases/download/v1/a.apk",
            "https://github.com.evil.example/Pr0zak/zuspen/releases/download/v1/a.apk", "https://x@github.com/Pr0zak/zuspen/releases/download/v1/a.apk",
            "$base/../../../../other/a.apk", "$base/%2e%2e/%2e%2e/a.apk", "",
        )) assertFalse(u, Updater.isOurs(u))
        assertNull(Updater.newest("[${rel("1.0.0", url = "https://example.com/a.apk")}]"))
    }
}
