package de.tvtransfer.ui

// Gemeinsame Oberfläche für Windows (Compose Desktop) und Android (Jetpack Compose).
// Nur androidx.compose.* verwenden – Gerätespezifisches läuft über [UiHost].

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.tvtransfer.app.Legal
import de.tvtransfer.app.TargetPlatform
import de.tvtransfer.app.TransferController
import de.tvtransfer.app.UiState
import de.tvtransfer.convert.SourceType
import de.tvtransfer.net.DeviceKind
import de.tvtransfer.tv.TvModel

/** Was nur die jeweilige Plattform kann. */
interface UiHost {
    /** Datei auswählen (.apk/.wgt/.tpk …). */
    fun pickFile()
    /** Installierte App vom Handy wählen – nur Android, sonst null. */
    val pickInstalledApp: (() -> Unit)?
    /** Ordner/Speicherort für "Konvertieren (.wgt speichern)"; [draft] = Entwurf aus Android-App. */
    fun exportWgt(draft: Boolean = false)
    /** Hinweis im Ablagebereich (z. B. "Datei hierher ziehen"). */
    val dropHint: String
}

object Brand {
    val bg = Color(0xFF0B1220)
    val card = Color(0xFF131C2E)
    val border = Color(0xFF24324D)
    val accent = Color(0xFF4DA3FF)
    val ok = Color(0xFF34D399)
    val warn = Color(0xFFFBBF24)
    val bad = Color(0xFFF87171)
    val text = Color(0xFFE2E8F0)
    val muted = Color(0xFF94A3B8)
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Brand.accent, onPrimary = Color(0xFF0B1220), background = Brand.bg, surface = Brand.card,
            onSurface = Brand.text, onBackground = Brand.text, secondary = Brand.ok, error = Brand.bad,
        ),
    ) {
        Surface(color = Brand.bg, modifier = Modifier.fillMaxSize()) { content() }
    }
}

@Composable
fun MainScreen(controller: TransferController, host: UiHost, wide: Boolean, dropHighlight: Boolean = false) {
    val s by controller.state.collectAsState()
    if (wide) {
        Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1.4f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Header()
                PlatformTabs(s, controller)
                HelpCard()
                UpdateBanner(s, controller)
                SourceCard(s, controller, host, dropHighlight)
                TargetCard(s, controller)
                ActionCard(s, controller, host)
                UpdateCard(s, controller)
                LegalCard()
            }
            Column(Modifier.weight(1f)) { LogCard(s, Modifier.fillMaxSize()) }
        }
    } else {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header()
            PlatformTabs(s, controller)
            HelpCard()
            UpdateBanner(s, controller)
            SourceCard(s, controller, host, dropHighlight)
            TargetCard(s, controller)
            ActionCard(s, controller, host)
            LogCard(s, Modifier.fillMaxWidth().height(260.dp))
            UpdateCard(s, controller)
            LegalCard()
        }
    }
    LoginDialog(s, controller)
    TermsDialog(s, controller)
}

@Composable
private fun Header() {
    Column {
        Text("TV-App-Transfer", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Brand.text)
        Text(Legal.POSITIONING, color = Brand.muted, fontSize = 14.sp)
        Text("Kompatibel mit Samsung- und LG-Smart-TVs, Android-TV-Geräten (Philips, Sony, TCL …) und Philips Titan OS (über das Partner-Portal).", color = Brand.muted, fontSize = 12.sp)
    }
}

@Composable
private fun Section(title: String, step: Int, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Brand.card),
        border = BorderStroke(1.dp, Brand.border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).background(Brand.accent, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                    Text("$step", color = Brand.bg, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Brand.text)
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceCard(s: UiState, c: TransferController, host: UiHost, dropHighlight: Boolean) {
    Section("Was soll auf den Fernseher?", 1) {
        Box(
            Modifier.fillMaxWidth()
                .background(if (dropHighlight) Brand.accent.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(10.dp))
                .clickable(enabled = !s.busy) { host.pickFile() }
                .padding(4.dp),
        ) {
            Surface(
                color = Color.Transparent,
                border = BorderStroke(2.dp, if (dropHighlight) Brand.accent else Brand.border),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(host.dropHint, color = Brand.text, fontWeight = FontWeight.Medium)
                    Text(".apk · .apks/.xapk · .wgt · .tpk", color = Brand.muted, fontSize = 12.sp)
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = host::pickFile, enabled = !s.busy) { Text("Datei wählen") }
            host.pickInstalledApp?.let { pick -> OutlinedButton(onClick = pick, enabled = !s.busy) { Text("Installierte App vom Handy") } }
        }
        var url by remember { mutableStateOf("") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = url, onValueChange = { url = it }, singleLine = true,
                label = { Text("…oder Webadresse (z. B. Web-Player, Mediathek)") },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { c.openWebsite(url) }, enabled = url.isNotBlank() && !s.busy) { Text("Übernehmen") }
        }

        val a = s.analysis ?: return@Section
        HorizontalDivider(color = Brand.border)
        val (supported, why) = s.platform.support(a)
        val color = when {
            supported -> Brand.ok
            a.stickCompatible || a.canDraft -> Brand.warn
            else -> Brand.bad
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(color, RoundedCornerShape(50)))
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    supported && s.platform == TargetPlatform.ANDROID_TV -> "Für Android TV geeignet (ohne Umwandlung)"
                    supported -> "Für ${s.platform.tab} (${s.platform.system}) umwandelbar"
                    a.canDraft -> "Nicht direkt für ${s.platform.tab} umwandelbar – Entwurf möglich, oder Android-TV-Gerät"
                    a.stickCompatible -> "Nicht für ${s.platform.tab} umwandelbar – aber für Android-TV-Geräte geeignet"
                    else -> "Nicht unterstützt"
                },
                color = color, fontWeight = FontWeight.SemiBold,
            )
        }
        Text("${a.framework}${a.packageName?.let { " · $it" } ?: ""}${a.versionName?.let { " · Version $it" } ?: ""}", color = Brand.muted, fontSize = 12.sp)
        Text(if (s.platform == TargetPlatform.SAMSUNG) a.verdict else why, color = Brand.text, fontSize = 14.sp)
        a.notes.forEach { Text("• $it", color = Brand.muted, fontSize = 13.sp) }
        if (a.findings.isNotEmpty()) AnalysisReport(a.findings)
        if (a.canDraft && s.platform != TargetPlatform.ANDROID_TV) DraftBox(s, c, host)
        if (a.canConvert) {
            OutlinedTextField(value = s.appName, onValueChange = c::setAppName, singleLine = true, label = { Text("Name auf dem Fernseher") }, modifier = Modifier.fillMaxWidth())
        }
        if (a.urls.size > 1 || (a.type == SourceType.WEBVIEW_WRAPPER && a.urls.isNotEmpty())) {
            Text("Welche Adresse soll die App öffnen?", color = Brand.text, fontSize = 14.sp)
            a.urls.forEach { u ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { c.chooseUrl(u) }) {
                    RadioButton(selected = s.chosenUrl == u, onClick = { c.chooseUrl(u) })
                    Text(u, fontSize = 13.sp, color = Brand.text)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetCard(s: UiState, c: TransferController) {
    Section("Wohin?", 2) {
        if (!s.platform.needsDevice) {
            // Titan OS: kein Gerät im Heimnetz – die fertige Web-App wird über das Partner-Portal eingereicht
            Text(
                "Philips Titan OS hat keinen Entwicklermodus – eine direkte Installation auf einen einzelnen Fernseher ist " +
                    "nicht vorgesehen. Der offizielle Weg: Erzeugen Sie unten die HTML-Web-App (.zip), laden Sie deren Inhalt " +
                    "auf einen eigenen Webspace (HTTPS) und reichen Sie die Web-Adresse im Titan-OS-Partner-Portal ein.",
                color = Brand.text, fontSize = 14.sp,
            )
            DevGuide(
                "Anleitung: App bei Philips Titan OS einreichen (Schritt für Schritt)",
                listOf(
                    "Unten auf „Web-App erzeugen (.zip)“ tippen und die .zip speichern.",
                    "Den Inhalt der .zip auf einen eigenen Webspace laden (HTTPS), sodass die Startseite unter einer Adresse wie https://ihre-domain.de/app/ erreichbar ist.",
                    "Am PC/Handy unter partners.titanos.tv (kostenlos) als Partner registrieren.",
                    "Im Partner-Portal „Add new app“: die Web-Adresse (Test-URL), Testzugang/DRM-Infos und Grafiken (Symbol, Beschreibung) angeben.",
                    "Titan OS prüft die App (Wiedergabe, Fernbedienung). Gemeldete Punkte beheben.",
                    "Produktions-Adresse einreichen, Geschäftsbedingungen festlegen – nach Freigabe ist die App auf allen Titan-OS-Fernsehern verfügbar.",
                ),
                note = "Schneller ohne Portal: einen Android-TV-Stick (Fire TV, Google TV) an den Fernseher anschließen und im Reiter „Android TV“ direkt übertragen. Eine Kurzanleitung liegt auch in der erzeugten .zip (TITAN-OS-EINREICHEN.txt).",
            )
            return@Section
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = c::scan, enabled = !s.scanning && !s.busy) { Text(if (s.scanning) "Suche läuft …" else "Im WLAN suchen") }
        }
        if (s.scanning) LinearProgressIndicator(progress = { s.scanProgress }, modifier = Modifier.fillMaxWidth())
        var ip by remember { mutableStateOf("") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = ip, onValueChange = { ip = it.trim() }, singleLine = true, label = { Text("IP-Adresse manuell (z. B. 192.168.178.40)") }, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { c.addHost(ip) }, enabled = ip.isNotBlank() && !s.busy) { Text("Hinzufügen") }
        }
        Text(
            "Tipp: Meist findet „Im WLAN suchen“ das Gerät von selbst – die IP müssen Sie dann nicht eingeben. " + ipHint(s.platform),
            color = Brand.muted, fontSize = 12.sp,
        )
        val shown = s.devices.filter { it.kind == s.platform.deviceKind }
        if (shown.isEmpty()) Text("Noch kein ${s.platform.title}-Gerät gefunden. Gerät einschalten und \"Im WLAN suchen\" drücken." +
            (if (s.devices.isNotEmpty()) " (Andere gefundene Geräte sehen Sie in den anderen Reitern.)" else ""), color = Brand.muted, fontSize = 13.sp)
        shown.forEach { d ->
            val selected = s.selected?.host == d.host && s.selected?.kind == d.kind
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .background(if (selected) Brand.accent.copy(alpha = 0.12f) else Color.Transparent, RoundedCornerShape(8.dp))
                    .clickable { c.select(d) }.padding(6.dp),
            ) {
                RadioButton(selected = selected, onClick = { c.select(d) })
                Column {
                    Text(d.title, color = Brand.text, fontWeight = FontWeight.Medium)
                    val sub = when (d.kind) {
                        DeviceKind.SAMSUNG_TV -> listOfNotNull(
                            d.tvInfo?.modelName,
                            d.tvInfo?.let { if (it.developerMode) "Entwicklermodus an" else "Entwicklermodus AUS" },
                            if (d.sdbOpen) "bereit" else null,
                        ).joinToString(" · ")
                        DeviceKind.LG_TV -> if (d.sdbOpen) "Entwicklermodus aktiv – bereit" else "Entwicklermodus noch nicht aktiv (siehe Anleitung unten)"
                        DeviceKind.ANDROID_STICK -> "Philips/Sony/TCL mit Android TV, Fire TV, Google TV – APKs direkt"
                    }
                    if (sub.isNotEmpty()) Text(sub, color = Brand.muted, fontSize = 12.sp)
                }
            }
        }

        s.deviceWarning?.takeIf { s.selected?.kind == DeviceKind.SAMSUNG_TV }?.let { Message(it, Brand.warn) }
        if (s.selected?.kind == DeviceKind.SAMSUNG_TV) {
            HorizontalDivider(color = Brand.border)
            ModelPicker(s, c)
            Text(s.certInfo, color = if (s.hasCertificate) Brand.ok else Brand.muted, fontSize = 12.sp)
            DevModeHelp(s)
        }
        if (s.platform == TargetPlatform.LG) {
            HorizontalDivider(color = Brand.border)
            OutlinedTextField(
                value = s.lgPassphrase, onValueChange = c::setLgPassphrase, singleLine = true,
                label = { Text("Passphrase aus der App „Developer Mode“ am LG-Fernseher") }, modifier = Modifier.fillMaxWidth(),
            )
            DevGuide(
                "Anleitung: Entwicklermodus am LG-Fernseher einschalten (einmalig)",
                listOf(
                    "Fernseher und dieses Gerät müssen im selben WLAN sein.",
                    "Vorab am PC/Handy ein kostenloses LG-Entwicklerkonto anlegen: webostv.developer.lge.com → „Sign Up“.",
                    "Am Fernseher den „LG Content Store“ öffnen, nach „Developer Mode“ suchen und die App installieren.",
                    "Die App „Developer Mode“ öffnen und mit Ihrem LG-Konto anmelden.",
                    "„Dev Mode Status“ auf EIN stellen – der Fernseher startet neu.",
                    "„Developer Mode“ erneut öffnen und „Key Server“ auf EIN stellen.",
                    "Die angezeigte 6-stellige Passphrase oben in das Feld eintragen.",
                    "Hier „Im WLAN suchen“ drücken – der Fernseher erscheint meist automatisch. Falls nicht, die IP eingeben: am LG-Fernseher unter Einstellungen → Verbindung/Netzwerk → WLAN-Verbindung → Erweiterte Einstellungen.",
                    "Fernseher auswählen und übertragen.",
                ),
                note = "Der LG-Entwicklermodus läuft nach ca. 50 Stunden ab. Zum Verlängern in der App „Developer Mode“ auf „Extend“ (bzw. „Dev Mode Session verlängern“) tippen. Darüber installierte Apps bleiben nur, solange der Modus aktiv ist.",
            )
        } else if (s.platform == TargetPlatform.ANDROID_TV) {
            HorizontalDivider(color = Brand.border)
            DevGuide(
                "Anleitung: Entwicklermodus am Android-TV / Fire TV einschalten (einmalig)",
                listOf(
                    "Fernseher bzw. Stick und dieses Gerät müssen im selben WLAN sein.",
                    "Android TV / Google TV: Einstellungen → System → Info (bzw. Geräteeinstellungen → Info). Fire TV: Einstellungen → Mein Fire TV → Info/Über.",
                    "7× hintereinander auf „Build-Nummer“ bzw. den Gerätenamen tippen, bis „Sie sind jetzt Entwickler“ erscheint.",
                    "Zurück → „Entwickleroptionen“ öffnen und „USB-Debugging“ bzw. „ADB-Debugging“ auf EIN stellen.",
                    "Nur bei manchen Philips-/Sony-Modellen zusätzlich: „Netzwerk-Debugging“ bzw. „WLAN-Debugging“ auf EIN.",
                    "Hier „Im WLAN suchen“ drücken – das Gerät erscheint meist automatisch. Falls nicht, die IP-Adresse eingeben: Fire TV: Einstellungen → Mein Fire TV → Info → Netzwerk (Zeile „IP-Adresse“); Android/Google TV: Einstellungen → Netzwerk & Internet → auf das verbundene WLAN tippen.",
                    "Gerät auswählen und übertragen.",
                    "Beim ersten Übertragen erscheint am Fernseher „USB-Debugging zulassen?“ – „Immer von diesem Computer zulassen“ anhaken und OK.",
                ),
                note = "Philips mit Titan OS: eigener Reiter „Titan OS“. Nicht unterstützt: VIDAA (Hisense), Roku, Panasonic „my Home Screen“ – dort hilft nur ein Android-TV-Stick am Fernseher.",
            )
        }
    }
}

@Composable
private fun ModelPicker(s: UiState, c: TransferController) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text("Fernseher-Modelljahr", color = Brand.text, fontWeight = FontWeight.Medium)
        Box {
            OutlinedButton(onClick = { open = true }) {
                Text(s.model.label + if (s.modelAutoDetected) "  (erkannt)" else "  ▾")
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                TvModel.entries.forEach { m ->
                    DropdownMenuItem(text = { Text(m.label) }, onClick = { c.setModel(m); open = false })
                }
            }
        }
        Text(s.model.note, color = if (s.model.supported && s.model.chromium >= 60) Brand.muted else Brand.warn, fontSize = 12.sp)
    }
}

@Composable
private fun DevModeHelp(s: UiState) {
    val ip = s.ownAddresses.firstOrNull() ?: "(IP dieses Geräts)"
    DevGuide(
        "Anleitung: Entwicklermodus am Samsung-Fernseher einschalten (einmalig)",
        listOf(
            "Fernseher und dieses Gerät müssen im selben WLAN/Netz sein.",
            "Am Fernseher „Apps“ öffnen (bei neueren Modellen: Home → Apps).",
            "Auf der Fernbedienung nacheinander 1 2 3 4 5 drücken (Fernbedienung ohne Zahlen: Ziffernfeld über die 123-Taste öffnen).",
            "„Developer mode“ auf EIN stellen.",
            "Als „Host PC IP“ diese Adresse eintragen: $ip",
            "OK drücken und den Fernseher komplett neu starten (Ein/Aus-Taste ca. 3 Sekunden gedrückt halten, bis das Samsung-Logo erscheint).",
            "Hier „Im WLAN suchen“ drücken und den Fernseher auswählen. Fertig – das ist nur einmal nötig.",
        ),
        note = if (s.ownAddresses.size > 1) "Dieses Gerät hat mehrere Adressen: ${s.ownAddresses.joinToString()} – nehmen Sie die aus Ihrem Heimnetz (meist 192.168.…)." else null,
    )
}

/** Wo man die IP-Adresse des jeweiligen Geräts am Fernseher findet. */
private fun ipHint(p: TargetPlatform): String = when (p) {
    TargetPlatform.SAMSUNG ->
        "IP des Fernsehers (falls nötig): Einstellungen → Allgemein → Netzwerk → Netzwerkstatus → IP-Einstellungen."
    TargetPlatform.LG ->
        "IP des Fernsehers (falls nötig): Einstellungen → Verbindung/Netzwerk → WLAN-Verbindung → Erweiterte Einstellungen."
    TargetPlatform.ANDROID_TV ->
        "IP des Geräts: Fire TV: Einstellungen → Mein Fire TV → Info → Netzwerk (Zeile „IP-Adresse“). " +
            "Android/Google TV: Einstellungen → Netzwerk & Internet → auf das verbundene WLAN tippen → „IP-Adresse“."
    TargetPlatform.TITAN_OS -> ""
}

/** Einheitliche, ausklappbare Schritt-für-Schritt-Anleitung je Reiter. */
@Composable
private fun DevGuide(buttonText: String, steps: List<String>, note: String? = null) {
    var open by remember(buttonText) { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) { Text((if (open) "▴ " else "▾ ") + buttonText) }
    if (open) {
        steps.forEachIndexed { i, t ->
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 2.dp)) {
                Text("${i + 1}.", color = Brand.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
                Text(t, color = Brand.text, fontSize = 13.sp)
            }
        }
        note?.let { Text(it, color = Brand.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionCard(s: UiState, c: TransferController, host: UiHost) {
    Section("Übertragen", 3) {
        val target = s.selected
        val supported = s.analysis?.let { s.platform.support(it).first } == true
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!s.platform.needsDevice) {
                // Titan OS: kein Gerät – fertige Web-App erzeugen (zum Einreichen)
                Button(
                    onClick = { host.exportWgt(false) }, enabled = !s.busy && supported,
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.ok, contentColor = Brand.bg),
                ) { Text("Web-App erzeugen (.zip)", fontWeight = FontWeight.Bold) }
            } else {
                val label = when (target?.kind) {
                    DeviceKind.ANDROID_STICK -> "Auf das Android-TV-Gerät übertragen"
                    DeviceKind.LG_TV -> "Auf den LG-Fernseher übertragen"
                    DeviceKind.SAMSUNG_TV -> "Auf den Samsung-Fernseher übertragen"
                    null -> "Übertragen"
                }
                Button(
                    onClick = c::transfer, enabled = !s.busy && target != null,
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.ok, contentColor = Brand.bg),
                ) { Text(label, fontWeight = FontWeight.Bold) }
                val exportable = supported && s.platform.fileExt != null && !(s.platform == TargetPlatform.SAMSUNG && s.analysis?.type == SourceType.TIZEN_PACKAGE)
                if (exportable)
                    OutlinedButton(onClick = { host.exportWgt(false) }, enabled = !s.busy) { Text("Konvertieren (.${s.platform.fileExt} speichern)") }
            }
        }
        if (s.busy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(s.status, color = Brand.text)
            }
            s.progress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
        } else {
            Text(s.status, color = Brand.muted, fontSize = 13.sp)
        }
        if (s.waitingForStickConfirm) Message("Bitte jetzt am Fernseher \"USB-Debugging zulassen\" bestätigen.", Brand.warn)
        s.error?.let { Message(it, Brand.bad) }
        s.success?.let { Message(it, Brand.ok) }
    }
}

/** Reiter für die Zielplattform: Samsung (Tizen), LG (webOS), Android TV (Philips, Sony, TCL …). */
@Composable
private fun PlatformTabs(s: UiState, c: TransferController) {
    // Zwei Reihen à zwei Reiter, damit auch auf schmalen Handys alle vier gut lesbar bleiben
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        TargetPlatform.entries.chunked(2).forEach { reihe ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                reihe.forEach { p ->
                    val active = s.platform == p
                    Surface(
                        color = if (active) Brand.accent else Brand.card,
                        border = BorderStroke(1.dp, if (active) Brand.accent else Brand.border),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).clickable(enabled = !s.busy) { c.setPlatform(p) },
                    ) {
                        Column(Modifier.padding(vertical = 10.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(p.tab, color = if (active) Brand.bg else Brand.text, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(p.system, color = if (active) Brand.bg else Brand.muted, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
    Text("Ziel: ${s.platform.title} – ${s.platform.brands}", color = Brand.muted, fontSize = 12.sp)
}

/** Entwurf-Konverter für echte Android-Apps: Oberfläche nachbauen, Logik muss nachprogrammiert werden. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraftBox(s: UiState, c: TransferController, host: UiHost) {
    Surface(color = Brand.warn.copy(alpha = 0.08f), border = BorderStroke(1.dp, Brand.warn), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Entwurf-Konverter", color = Brand.text, fontWeight = FontWeight.SemiBold)
            Text(
                "Die App wird zerlegt: Bildschirme, Texte, Farben, Bilder und Symbol werden ausgelesen und als ${s.platform.tab}-TV-App nachgebaut " +
                    "(mit Fernbedienungssteuerung). Die Programmlogik (Wiedergabe, Anmeldung, Daten laden …) steckt im Android-Code und " +
                    "kann nicht übernommen werden – der Entwurf zeigt die Oberfläche, Funktionen müssen nachprogrammiert werden. " +
                    "Ein Bericht in der App listet genau auf, was fehlt. Nur für Apps verwenden, an denen Sie die Rechte haben (z. B. eigene Apps).",
                color = Brand.muted, fontSize = 12.sp,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { host.exportWgt(true) }, enabled = !s.busy) { Text("Als Entwurf konvertieren (.${s.platform.fileExt})") }
                if (s.selected?.kind == DeviceKind.SAMSUNG_TV || s.selected?.kind == DeviceKind.LG_TV)
                    OutlinedButton(onClick = c::transferDraft, enabled = !s.busy) { Text("Entwurf auf den Fernseher") }
            }
        }
    }
}

/** Aufklappbarer Analysebericht: jeder Bestandteil der App mit Bewertung für Samsung-TV (Bereiche einzeln aufklappbar). */
@Composable
private fun AnalysisReport(findings: List<de.tvtransfer.convert.Finding>) {
    var open by remember(findings) { mutableStateOf(false) }
    val blockers = findings.count { it.status == de.tvtransfer.convert.Portability.BLOCKER }
    val limited = findings.count { it.status == de.tvtransfer.convert.Portability.LIMITED }
    fun colorOf(p: de.tvtransfer.convert.Portability) = when (p) {
        de.tvtransfer.convert.Portability.OK -> Brand.ok
        de.tvtransfer.convert.Portability.LIMITED -> Brand.warn
        de.tvtransfer.convert.Portability.BLOCKER -> Brand.bad
        de.tvtransfer.convert.Portability.INFO -> Brand.muted
    }
    Surface(
        color = Color.Transparent, border = BorderStroke(1.dp, Brand.border), shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { open = !open }.padding(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Analysebericht", color = Brand.text, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${findings.size} Punkte" + (if (blockers > 0) " · $blockers nicht portierbar" else "") +
                            (if (limited > 0) " · $limited eingeschränkt" else ""),
                        color = Brand.muted, fontSize = 12.sp,
                    )
                }
                Text(if (open) "Zuklappen ▴" else "Aufklappen ▾", color = Brand.accent, fontSize = 13.sp)
            }
            if (open) {
                HorizontalDivider(color = Brand.border)
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    findings.groupBy { it.area }.forEach { (area, list) ->
                        var areaOpen by remember(findings, area) { mutableStateOf(false) }
                        val worst = list.minByOrNull { it.status.ordinal.let { o -> listOf(2, 1, 0, 3)[o] } }?.status
                            ?: de.tvtransfer.convert.Portability.INFO
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { areaOpen = !areaOpen }.padding(vertical = 8.dp),
                        ) {
                            Box(Modifier.size(10.dp).background(colorOf(worst), RoundedCornerShape(50)))
                            Spacer(Modifier.width(8.dp))
                            Text("$area (${list.size})", color = Brand.text, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Text(if (areaOpen) "▴" else "▾", color = Brand.accent)
                        }
                        if (areaOpen) list.forEach { f ->
                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(start = 18.dp, bottom = 6.dp)) {
                                Box(Modifier.padding(top = 5.dp).size(8.dp).background(colorOf(f.status), RoundedCornerShape(50)))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("${f.title} – ${f.status.label}", color = Brand.text, fontSize = 13.sp)
                                    if (f.detail.isNotBlank()) Text(f.detail, color = Brand.muted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    TextButton(onClick = { open = false }) { Text("Bericht zuklappen ▴") }
                }
            }
        }
    }
}

/** Rechte-Bestätigung vor der ersten Verarbeitung (Bestandteil der Nutzungsbedingungen). */
@Composable
private fun TermsDialog(s: UiState, c: TransferController) {
    if (!s.askTerms) return
    var checked by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = c::declineTerms,
        title = { Text("Bevor es losgeht") },
        text = {
            Column(Modifier.widthIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(Legal.POSITIONING, fontSize = 13.sp, color = Brand.muted)
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.clickable { checked = !checked }) {
                    androidx.compose.material3.Checkbox(checked = checked, onCheckedChange = { checked = it })
                    Text(Legal.RIGHTS_CONFIRMATION, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
                }
                TextButton(onClick = { showTerms = !showTerms }) { Text(if (showTerms) "Nutzungsbedingungen ausblenden" else "Nutzungsbedingungen lesen") }
                if (showTerms) Text(Legal.text("nutzungsbedingungen"), fontSize = 12.sp, color = Brand.text)
                Text("Mit „Zustimmen“ akzeptieren Sie die Nutzungsbedingungen. Diese Abfrage erscheint nur einmal.", fontSize = 12.sp, color = Brand.muted)
            }
        },
        confirmButton = { Button(onClick = c::acceptTerms, enabled = checked) { Text("Zustimmen") } },
        dismissButton = { TextButton(onClick = c::declineTerms) { Text("Abbrechen") } },
    )
}

/** Rechtliches: Nutzungsbedingungen, Datenschutz, Marken/Lizenzen, Anbieter. */
@Composable
private fun LegalCard() {
    var open by remember { mutableStateOf<String?>(null) }
    Card(colors = CardDefaults.cardColors(containerColor = Brand.card), border = BorderStroke(1.dp, Brand.border), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Rechtliches", color = Brand.text, fontWeight = FontWeight.SemiBold)
            Legal.SECTIONS.forEach { (key, title) ->
                TextButton(onClick = { open = if (open == key) null else key }) { Text((if (open == key) "▴ " else "▾ ") + title) }
                if (open == key) SelectionContainer { Text(Legal.text(key), color = Brand.text, fontSize = 12.sp) }
            }
            Spacer(Modifier.height(4.dp))
            Text(Legal.TRADEMARK_NOTICE, color = Brand.muted, fontSize = 11.sp)
        }
    }
}

/** Aufklappbare Schritt-für-Schritt-Anleitung (Text: core/.../help/anleitung.txt). */
@Composable
private fun HelpCard() {
    var open by remember { mutableStateOf(false) }
    val text = remember {
        TransferController::class.java.getResourceAsStream("/de/tvtransfer/help/anleitung.txt")?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
    }
    Card(colors = CardDefaults.cardColors(containerColor = Brand.card), border = BorderStroke(1.dp, Brand.border), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            TextButton(onClick = { open = !open }) { Text(if (open) "Anleitung ausblenden ▴" else "Anleitung: So funktioniert es Schritt für Schritt ▾") }
            if (open) {
                text.lines().filter { it.isNotBlank() }.forEach { line ->
                    if (line.startsWith("# ")) {
                        Spacer(Modifier.height(8.dp))
                        Text(line.removePrefix("# "), color = Brand.accent, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text(if (line.first().isDigit()) line else "• $line", color = Brand.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** Hinweis oben, sobald eine neue Version bereitsteht (wie in PowerIPTV/Portiva). */
@Composable
private fun UpdateBanner(s: UiState, c: TransferController) {
    val u = s.update ?: return
    Surface(color = Brand.accent.copy(alpha = 0.14f), border = BorderStroke(1.dp, Brand.accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Neue Version ${u.version} verfügbar", color = Brand.text, fontWeight = FontWeight.Bold)
            Text("Installiert: ${s.appVersion}. Ihre Zertifikate, Geräte und Einstellungen bleiben beim Update erhalten.", color = Brand.muted, fontSize = 13.sp)
            UpdateProgress(s)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = c::updateNow, enabled = s.updateProgress == null) { Text("Jetzt aktualisieren") }
                TextButton(onClick = c::dismissUpdate) { Text("Später") }
            }
        }
    }
}

@Composable
private fun UpdateProgress(s: UiState) {
    s.updateProgress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
    s.updateStatus?.let { Text(it, color = Brand.muted, fontSize = 12.sp) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UpdateCard(s: UiState, c: TransferController) {
    Card(colors = CardDefaults.cardColors(containerColor = Brand.card), border = BorderStroke(1.dp, Brand.border), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Version ${s.appVersion}", color = Brand.text, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val u = s.update
                if (u != null) {
                    // Neue Version gefunden: direkt hier installieren – kein Hochscrollen nötig
                    Button(onClick = c::updateNow, enabled = s.updateProgress == null) {
                        Text(if (s.updateProgress != null) "Wird geladen …" else "Jetzt auf ${u.version} aktualisieren")
                    }
                } else {
                    OutlinedButton(onClick = { c.checkForUpdates() }, enabled = !s.checkingUpdate && s.updateProgress == null) {
                        Text(if (s.checkingUpdate) "Suche …" else "Nach Updates suchen")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { c.setAutoUpdateCheck(!s.autoUpdateCheck) }) {
                    androidx.compose.material3.Checkbox(checked = s.autoUpdateCheck, onCheckedChange = c::setAutoUpdateCheck)
                    Text("Automatisch prüfen (alle 24 Stunden)", color = Brand.text, fontSize = 13.sp)
                }
            }
            UpdateProgress(s)
        }
    }
}

@Composable
private fun Message(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.12f), border = BorderStroke(1.dp, color), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        SelectionContainer { Text(text, color = Brand.text, modifier = Modifier.padding(12.dp), fontSize = 14.sp) }
    }
}

@Composable
private fun LogCard(s: UiState, modifier: Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0F1A)), border = BorderStroke(1.dp, Brand.border), modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            var copied by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Protokoll", color = Brand.muted, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = {
                        val text = "TV-App-Transfer ${s.appVersion}\n" + s.log.joinToString("\n")
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(text))
                        copied = true
                    },
                    enabled = s.log.isNotEmpty(),
                ) { Text(if (copied) "Kopiert ✓" else "Kopieren") }
            }
            androidx.compose.runtime.LaunchedEffect(copied) { if (copied) { kotlinx.coroutines.delay(2000); copied = false } }
            Spacer(Modifier.height(6.dp))
            SelectionContainer {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    s.log.forEach { Text(it, color = Brand.muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoginDialog(s: UiState, c: TransferController) {
    if (!s.waitingForLogin) return
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Samsung-Anmeldung") },
        text = {
            Column(Modifier.widthIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Im Browser hat sich die offizielle Samsung-Anmeldung geöffnet. Melden Sie sich dort mit Ihrem (kostenlosen) Samsung-Konto an. " +
                    "Danach geht es hier automatisch weiter.")
                Text("Ihr Passwort geben Sie nur bei Samsung ein – dieses Programm sieht es nie.", color = Brand.muted, fontSize = 12.sp)
                Text("Bleibt die Samsung-Seite weiß bzw. lädt nicht weiter?", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(
                    "• Seite im Browser einmal neu laden oder unten „Anmeldeseite erneut öffnen“ tippen.\n" +
                        "• Werbe-/Trackingfilter verhindern oft die Sicherheitsprüfung (reCAPTCHA) der Samsung-Seite: Privates DNS bzw. " +
                        "Werbeblocker kurz ausschalten (Samsung Internet: Menü → Werbeblocker).\n" +
                        "• Anderen Browser verwenden: „Link kopieren“ und z. B. in Chrome einfügen.\n" +
                        "• Diese App dabei nicht schließen – sie wartet im Hintergrund auf die Anmeldung.",
                    fontSize = 12.sp, color = Brand.text,
                )
                val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                var copied by remember { mutableStateOf(false) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = c::reopenLoginPage) { Text("Anmeldeseite erneut öffnen") }
                    OutlinedButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(c.loginUrl)); copied = true }) {
                        Text(if (copied) "Link kopiert ✓" else "Link kopieren")
                    }
                }
                Text("Falls die Samsung-Seite stattdessen einen Text wie {\"access_token\": …} anzeigt, diesen hier einfügen:", fontSize = 13.sp)
                OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth().height(100.dp))
            }
        },
        confirmButton = { Button(onClick = { c.submitLoginText(text) }, enabled = text.isNotBlank()) { Text("Text übernehmen") } },
        dismissButton = { TextButton(onClick = c::cancelLogin) { Text("Abbrechen") } },
    )
}
