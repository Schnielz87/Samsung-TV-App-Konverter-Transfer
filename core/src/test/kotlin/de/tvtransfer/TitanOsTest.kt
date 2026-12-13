package de.tvtransfer

import de.tvtransfer.app.TargetPlatform
import de.tvtransfer.convert.Analyzer
import de.tvtransfer.convert.TitanOsBuilder
import de.tvtransfer.convert.WgtBuilder
import de.tvtransfer.convert.WgtOptions
import de.tvtransfer.convert.Zip
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TitanOsTest {
    @Test
    fun webAppZipHasNoTizenConfigButKeepsFiles() {
        val wgt = WgtBuilder.fromWebFiles(
            linkedMapOf("index.html" to "<html><head></head><body>Hallo</body></html>".toByteArray(), "js/app.js" to "1".toByteArray()),
            "index.html", WgtOptions("Meine App", "1.0.0"), seed = "x", icon = null, cordova = false,
        ).wgt
        val web = TitanOsBuilder.fromWgt(wgt, "Meine App")
        val files = Zip.read(web.zip)
        assertFalse(files.containsKey("config.xml"), "Tizen-config.xml darf nicht enthalten sein")
        assertTrue(files.containsKey("index.html"))
        assertTrue(files.containsKey("js/app.js"))
        assertTrue(files.containsKey("TITAN-OS-EINREICHEN.txt"))
        assertTrue(String(files["TITAN-OS-EINREICHEN.txt"]!!).contains("partners.titanos.tv"))
    }

    @Test
    fun websiteBecomesRedirectPage() {
        val a = Analyzer.website("https://example.org/tv")
        val web = TitanOsBuilder.fromWgt(WgtBuilder.build(a, WgtOptions("Beispiel")).wgt, "Beispiel")
        val index = String(Zip.read(web.zip)["index.html"]!!)
        assertTrue(index.contains("location.replace"))
        assertTrue(index.contains("example.org"))
    }

    @Test
    fun platformSupport() {
        assertTrue(TargetPlatform.TITAN_OS.support(Analyzer.website("https://example.org")).first)
        assertFalse(TargetPlatform.TITAN_OS.needsDevice)
        assertTrue(TargetPlatform.SAMSUNG.needsDevice)
    }
}
