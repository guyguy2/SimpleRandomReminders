package com.happypuppy.simplerandomreminders.ui.screen.settings

import android.content.ActivityNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class PlayStoreLauncherTest {

    private fun resDir(): File =
        listOf(File("src/main/res"), File("app/src/main/res"))
            .firstOrNull { it.isDirectory }
            ?: error("Could not locate app/src/main/res from ${File(".").absolutePath}")

    private fun settingsScreenFile(): File =
        listOf(
            File("src/main/java/com/happypuppy/simplerandomreminders/ui/screen/settings/SettingsScreen.kt"),
            File("app/src/main/java/com/happypuppy/simplerandomreminders/ui/screen/settings/SettingsScreen.kt"),
        ).firstOrNull { it.isFile }
            ?: error("Could not locate SettingsScreen.kt from ${File(".").absolutePath}")

    @Test
    fun openPlayStore_launchesMarketUriFirst() {
        val launched = mutableListOf<String>()
        var unavailableCount = 0

        openPlayStore(
            packageName = "com.happypuppy.simplerandomreminders",
            launchUri = { uri -> launched.add(uri) },
            onUnavailable = { unavailableCount++ },
        )

        assertEquals(listOf("market://details?id=com.happypuppy.simplerandomreminders"), launched)
        assertEquals(0, unavailableCount)
    }

    @Test
    fun openPlayStore_fallsBackToWebUrlWhenMarketUnavailable() {
        val launched = mutableListOf<String>()
        var unavailableCount = 0

        openPlayStore(
            packageName = "com.happypuppy.simplerandomreminders",
            launchUri = { uri ->
                launched.add(uri)
                if (uri.startsWith("market://")) {
                    throw ActivityNotFoundException()
                }
            },
            onUnavailable = { unavailableCount++ },
        )

        assertEquals(
            listOf(
                "market://details?id=com.happypuppy.simplerandomreminders",
                "https://play.google.com/store/apps/details?id=com.happypuppy.simplerandomreminders",
            ),
            launched,
        )
        assertEquals(0, unavailableCount)
    }

    @Test
    fun openPlayStore_invokesOnUnavailableWhenBothFail() {
        val launched = mutableListOf<String>()
        var unavailableCount = 0

        openPlayStore(
            packageName = "com.happypuppy.simplerandomreminders",
            launchUri = { uri ->
                launched.add(uri)
                throw ActivityNotFoundException()
            },
            onUnavailable = { unavailableCount++ },
        )

        assertEquals(
            listOf(
                "market://details?id=com.happypuppy.simplerandomreminders",
                "https://play.google.com/store/apps/details?id=com.happypuppy.simplerandomreminders",
            ),
            launched,
        )
        assertEquals(1, unavailableCount)
    }

    @Test
    fun rateAppErrorString_isDedicatedStoreMessage() {
        val stringsFile = File(resDir(), "values/strings.xml")
        assertTrue("Missing ${stringsFile.path}", stringsFile.isFile)

        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(stringsFile)
        val strings = doc.getElementsByTagName("string")
        var storeError: String? = null
        for (i in 0 until strings.length) {
            val el = strings.item(i) as Element
            if (el.getAttribute("name") == "settings_error_open_store") {
                storeError = el.textContent.trim()
                break
            }
        }

        assertNotNull("Expected settings_error_open_store in strings.xml", storeError)
        assertTrue("settings_error_open_store must not be blank", storeError!!.isNotBlank())
        assertFalse(
            "settings_error_open_store must not mention Privacy Policy",
            storeError.contains("Privacy Policy", ignoreCase = true),
        )

        val settingsSource = settingsScreenFile().readText()
        val rateBlock = settingsSource.substringAfter("onRateApp = {").substringBefore("modifier = modifier")
        assertTrue(
            "onRateApp must reference R.string.settings_error_open_store",
            rateBlock.contains("R.string.settings_error_open_store"),
        )
    }
}
