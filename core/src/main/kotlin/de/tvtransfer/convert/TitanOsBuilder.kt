package de.tvtransfer.convert

import de.tvtransfer.sign.WidgetSigner

/**
 * Bereitet eine (für Samsung gebaute) Web-App als HTML-Web-App für Philips **Titan OS** auf.
 *
 * Titan OS erlaubt keinen Entwicklermodus und keine direkte Installation auf einen einzelnen Fernseher.
 * Der offizielle Weg ist das Titan-OS-Partner-Portal (partners.titanos.tv): Dort reicht man eine gehostete
 * HTML5-App als Web-Adresse ein. Dieses Werkzeug erzeugt dafür die fertigen Web-Dateien als .zip – zum
 * Hochladen auf den eigenen Webspace und anschließenden Einreichen im Portal.
 *
 * Tizen-spezifische Teile (config.xml, Signaturen) werden entfernt; eine Kurzanleitung wird beigelegt.
 */
object TitanOsBuilder {

    class WebApp(val zip: ByteArray, val title: String, val startPage: String)

    fun fromWgt(wgt: ByteArray, title: String): WebApp {
        val files = Zip.read(wgt)
        val start = startPageOf(files["config.xml"]) ?: "index.html"
        val out = LinkedHashMap<String, ByteArray>()
        for ((name, data) in files) {
            if (name == "config.xml" || WidgetSigner.isSignatureFile(name)) continue
            out[name] = data
        }
        // Falls die Startseite eine externe Web-Adresse ist (WebView-/Webseiten-App): kleine Weiterleitung anlegen.
        if (start.startsWith("http://") || start.startsWith("https://")) {
            out["index.html"] = ("<!doctype html><html lang=\"de\"><head><meta charset=\"utf-8\">" +
                "<title>${esc(title)}</title></head><body style=\"margin:0;background:#000\">" +
                "<script>location.replace(${jsString(start)});</script></body></html>").toByteArray()
        }
        out["TITAN-OS-EINREICHEN.txt"] = anleitung(title, if (start.startsWith("http")) "index.html" else start).toByteArray()
        return WebApp(Zip.write(out), title, if (start.startsWith("http")) "index.html" else start)
    }

    private fun startPageOf(configXml: ByteArray?): String? {
        val xml = configXml?.toString(Charsets.UTF_8) ?: return null
        return Regex("<content[^>]*\\ssrc=\"([^\"]+)\"").find(xml)?.groupValues?.get(1)
    }

    private fun anleitung(title: String, start: String) = """
TV-App-Transfer – Web-App für Philips Titan OS

Diese .zip enthält Ihre App als HTML-Web-App ("$title", Startseite: $start).

Titan OS hat KEINEN Entwicklermodus und keine direkte Installation auf einen einzelnen
Fernseher. Der offizielle Weg ist das Titan-OS-Partner-Portal:

1. Laden Sie den Inhalt dieser .zip auf Ihren eigenen Webspace (HTTPS), sodass die
   Startseite unter einer Adresse wie https://ihre-domain.de/app/$start erreichbar ist.
2. Registrieren Sie sich (einmalig, kostenlos) unter https://partners.titanos.tv
3. Im Partner-Portal "Add new app": die Web-Adresse (Test-URL), Testzugang/DRM-Infos
   und Veröffentlichungs-Grafiken (Symbol, Beschreibung) angeben.
4. Titan OS prüft die App (Wiedergabe, Fernbedienung). Gemeldete Punkte beheben.
5. Produktions-URL einreichen, Geschäftsbedingungen festlegen, Freigabe.

Fragen zum Portal: apponboarding@titanos.tv
Doku: https://docs.titanos.tv/publishing

Hinweis: Dies ist der vom Hersteller vorgesehene, legale Weg. Eine direkte Installation
ohne dieses Portal ist bei Titan OS nicht vorgesehen. Alternative: einen Android-TV-Stick
(Fire TV, Google TV) an den Fernseher anschließen – dorthin überträgt dieses Programm
Ihre App direkt (Reiter "Android TV").
""".trimIndent()

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    private fun jsString(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("<", "\\u003c") + "\""
}
