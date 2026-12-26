package com.maestrovpn.tv.utils

import com.maestrovpn.tv.compose.screen.tvhome.tvShareUrl
import com.maestrovpn.tv.whitelist.SubXhttpNode
import com.maestrovpn.tv.whitelist.SubXhttpRuntime
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafePolishRegressionTest {
    private fun appFile(path: String): File {
        val matches = listOf(File(path), File("app", path)).filter(File::exists)
        require(matches.size == 1) { "expected one file for $path, found ${matches.size}" }
        return matches.single()
    }

    @Test
    fun russianStringsLiveInValuesRuWithoutRegionalSplit() {
        val regional = listOf(
            File("src/main/res/values-ru-rRU/strings.xml"),
            File("app/src/main/res/values-ru-rRU/strings.xml"),
        )
        assertTrue("values-ru-rRU must stay merged into values-ru", regional.none(File::exists))

        val ruFile = appFile("src/main/res/values-ru/strings.xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ruFile)
        val nodes = doc.getElementsByTagName("string")
        val map = HashMap<String, String>(nodes.length)
        for (i in 0 until nodes.length) {
            val el = nodes.item(i)
            val name = el.attributes?.getNamedItem("name")?.nodeValue ?: continue
            map[name] = el.textContent
        }
        assertTrue("expected >= 550 Russian strings, got ${map.size}", map.size >= 550)
        assertEquals("Параметры", map["title_settings"])
        assertEquals("Отмена", map["cancel"])
        assertEquals("Сохранить", map["save"])
        assertEquals("НейроПротокол", map["aivpn_settings"])
        assertEquals("Приложения и VPN", map["per_app_proxy"])
    }

    @Test
    fun tvShareUrlStripsDeviceAndPlatformMetadata() {
        val raw = "https://wapmixx.ru:8911/sub/tok123?device=tv-abc&platform=tv"
        assertEquals("https://wapmixx.ru:8911/sub/tok123", tvShareUrl(raw, androidMode = true))
        assertEquals("https://wapmixx.ru:8911/sub/tok123?app=karing", tvShareUrl(raw, androidMode = false))
    }

    @Test
    fun subXhttpPortReadsManifestVnextPortAndFallsBackTo443() {
        val customOutbound = Json.parseToJsonElement(
            """{"protocol":"vless","settings":{"vnext":[{"address":"1.2.3.4","port":8443}]}}""",
        ) as JsonObject
        val customNode = SubXhttpNode("xhttp:fi", "FI", 20801, "1.2.3.4", customOutbound)
        assertEquals(8443, SubXhttpRuntime.portOf(customNode))

        val emptyOutbound = Json.parseToJsonElement("""{"protocol":"vless"}""") as JsonObject
        val defaultNode = SubXhttpNode("xhttp:nl", "NL", 20802, "1.2.3.5", emptyOutbound)
        assertEquals(443, SubXhttpRuntime.portOf(defaultNode))
        assertFalse(SubXhttpRuntime.portOf(customNode) == 443)
    }
}
