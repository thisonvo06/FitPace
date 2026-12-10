package com.fitness.agent.data

import com.fitness.agent.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateManagerTest {

    private fun releaseJson(tag: String, version: String, body: String = "更新说明") = """
        {
          "tag_name": "$tag",
          "draft": false,
          "prerelease": false,
          "body": "$body",
          "assets": [
            {"name": "remote_config.json", "browser_download_url": "https://example.com/config.json"},
            {"name": "FitPace-release.apk", "browser_download_url": "https://example.com/$version.apk"}
          ]
        }
    """.trimIndent()

    @Test
    fun versionCodeExpandsSemanticVersion() {
        assertEquals(206, UpdateManager.versionCode("v0.2.6"))
        assertEquals(204, UpdateManager.versionCode("0.2.4"))
        assertEquals(10000, UpdateManager.versionCode("v1.0.0"))
        assertEquals(10203, UpdateManager.versionCode("v1.2.3"))
    }

    @Test
    fun parseReleaseFindsApkAsset() {
        val info = UpdateManager.parseRelease(releaseJson("v0.2.6", "206"))
        assertNotNull(info)
        assertEquals("0.2.6", info!!.versionName)
        assertEquals(206, info.versionCode)
        assertEquals("https://example.com/206.apk", info.downloadUrl)
        assertEquals("更新说明", info.notes)
    }

    @Test
    fun parseReleaseRejectsOldDraftAndMissingApk() {
        assertNull(UpdateManager.parseRelease("not json"))
        assertNull(UpdateManager.parseRelease(releaseJson("v0.2.4", "204")))
        assertNull(UpdateManager.parseRelease(releaseJson("v0.2.6", "205").replace("\"draft\": false", "\"draft\": true")))
        assertNull(UpdateManager.parseRelease(releaseJson("v0.2.6", "205").replace("FitPace-release.apk", "other.apk")))
    }

    @Test
    fun currentVersionCodeIsExpected() {
        // 发布 0.2.5 前这里应为 6；发布后改为 7。防止误改版本号。
        assertEquals(7, BuildConfig.VERSION_CODE)
    }
}
