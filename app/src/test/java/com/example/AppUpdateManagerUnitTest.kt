package com.example

import com.example.updater.AppUpdateInfo
import com.example.updater.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerUnitTest {

    @Test
    fun compareVersionNames_handlesNumericMultiDigitVersions() {
        assertTrue(AppUpdateManager.compareVersionNames("v1.0.11", "1.0.2") > 0)
        assertTrue(AppUpdateManager.compareVersionNames("1.0.10", "1.0.9") > 0)
        assertTrue(AppUpdateManager.compareVersionNames("1.1.0", "1.0.99") > 0)
        assertEquals(0, AppUpdateManager.compareVersionNames("v1.0.10", "1.0.10"))
        assertTrue(AppUpdateManager.compareVersionNames("1.0.2", "1.0.10") < 0)
    }

    @Test
    fun isUpdateNewer_checksVersionCodeVersionNameAndSafeUrl() {
        val newerByCode = AppUpdateInfo(
            versionCode = 21,
            versionName = "1.0.11",
            tagName = "v1.0.11",
            apkUrl = "https://github.com/garvkatara123/Khushi-Beauty-Parlour-App-/releases/latest/download/KhushiBeautyParlour.apk",
            releaseNotes = "Added auto update"
        )
        assertTrue(AppUpdateManager.isUpdateNewer(newerByCode, 20, "1.0.10"))
        assertFalse(AppUpdateManager.isUpdateNewer(newerByCode, 21, "1.0.11"))
        assertFalse(AppUpdateManager.isUpdateNewer(newerByCode, 25, "1.0.15"))

        val unsafe = newerByCode.copy(apkUrl = "http://evil.example.com/app.apk")
        assertFalse(AppUpdateManager.isUpdateNewer(unsafe, 1, "1.0.0"))
    }

    @Test
    fun extractGitHubRepoFromUrl_parsesStandardReleaseUrl() {
        assertEquals(
            "garvkatara123/Khushi-Beauty-Parlour-App-",
            AppUpdateManager.extractGitHubRepoFromUrl(
                "https://github.com/garvkatara123/Khushi-Beauty-Parlour-App-/releases/latest/download/KhushiBeautyParlour.apk"
            )
        )
        assertNull(AppUpdateManager.extractGitHubRepoFromUrl("https://example.com/app.apk"))
        assertNull(AppUpdateManager.extractGitHubRepoFromUrl(""))
    }

    @Test
    fun parseLatestVersionJson_validatesAndExtractsFields() {
        val json = """
            {
              "versionCode": 22,
              "versionName": "1.0.12",
              "tagName": "v1.0.12",
              "apkUrl": "https://github.com/garvkatara123/Khushi-Beauty-Parlour-App-/releases/latest/download/KhushiBeautyParlour.apk",
              "releaseNotes": "Instant UPI auto-confirm & mehndi hand icon",
              "mandatory": false
            }
        """.trimIndent()
        val info = AppUpdateManager.parseLatestVersionJson(json)
        assertNotNull(info)
        assertEquals(22, info!!.versionCode)
        assertEquals("1.0.12", info.versionName)
        assertEquals("v1.0.12", info.tagName)
        assertEquals("Instant UPI auto-confirm & mehndi hand icon", info.releaseNotes)

        val badJson = """{"versionCode": 22, "apkUrl": "http://insecure.com/a.apk"}"""
        assertNull(AppUpdateManager.parseLatestVersionJson(badJson))
    }

    @Test
    fun parseGitHubReleaseApiJson_findsApkAsset() {
        val json = """
            {
              "tag_name": "v1.0.10",
              "body": "## Khushi Beauty Parlour\n\nLatest bug fixes and faster booking",
              "assets": [
                {
                  "name": "KhushiBeautyParlour-Download-QR.png",
                  "browser_download_url": "https://github.com/garvkatara123/Khushi-Beauty-Parlour-App-/releases/download/v1.0.10/KhushiBeautyParlour-Download-QR.png"
                },
                {
                  "name": "KhushiBeautyParlour.apk",
                  "browser_download_url": "https://github.com/garvkatara123/Khushi-Beauty-Parlour-App-/releases/download/v1.0.10/KhushiBeautyParlour.apk"
                }
              ]
            }
        """.trimIndent()
        val info = AppUpdateManager.parseGitHubReleaseApiJson(json)
        assertNotNull(info)
        assertEquals("1.0.10", info!!.versionName)
        assertEquals("v1.0.10", info.tagName)
        assertTrue(info.apkUrl.endsWith("/KhushiBeautyParlour.apk"))
    }
}
