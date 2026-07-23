package com.example.bautagebuch

import com.example.bautagebuch.ui.common.*
import android.Manifest
import android.app.DatePickerDialog
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.os.Build
import androidx.core.app.NotificationCompat
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.roundToInt
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun EinstellungenScreen(
    modifier: Modifier = Modifier,
    pdfSettings: PdfSettings,
    archivierteProjekte: List<BauProjekt> = emptyList(),
    archivierteKunden: List<Kunde> = emptyList(),
    onProjektWiederherstellen: (BauProjekt) -> Unit = {},
    onKundeWiederherstellen: (Kunde) -> Unit = {},
    onTutorialStarten: () -> Unit = {},
    onDatenExportieren: () -> Unit = {},
    kundenFuerCsv: List<Kunde> = emptyList(),
    materialFuerCsv: List<GlobalMaterial> = emptyList(),
    onKundenImportiert: (List<Kunde>) -> Unit = {},
    onMaterialImportiert: (List<GlobalMaterial>) -> Unit = {},
    onAlleDatenLoeschen: () -> Unit = {},
    onSettingsChange: (PdfSettings) -> Unit
) {
    var offenerBereich by remember { mutableStateOf("") }
    var settings by remember(pdfSettings) { mutableStateOf(pdfSettings.copy()) }
    var zeigeDatenLoeschenDialog by remember { mutableStateOf(false) }
    var datenLoeschenBestaetigung by remember { mutableStateOf("") }
    var zeigePdfVorschau by remember { mutableStateOf(false) }
    var pdfVorschauBitmapEinstellungen by remember { mutableStateOf<Bitmap?>(null) }

    fun speichern(neu: PdfSettings = settings) {
        settings = neu
        onSettingsChange(neu)
    }

    fun ordnerAnzeige(uri: String): String {
        return uri
            .substringAfterLast("/tree/")
            .replace("%3A", "/")
            .replace("%2F", "/")
            .ifBlank { uri }
    }

    val context = LocalContext.current

    val pdfLogoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Manche Galerie-Apps vergeben keine persistierbare Berechtigung.
            }
            speichern(settings.copy(logoUri = uri.toString()))
        }
    }

    val pdfOrdnerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            speichern(settings.copy(speicherOrdnerUri = uri.toString()))
        }
    }
    val backupOrdnerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            speichern(settings.copy(backupOrdnerUri = uri.toString()))
        }
    }

    if (zeigeDatenLoeschenDialog) {
        AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigeDatenLoeschenDialog = false },
            modifier = Modifier.fillMaxWidth(0.96f),
            containerColor = CardBackground,
            title = { Text("Alle Daten löschen?", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Das löscht Kunden, Projekte, Termine, Material, Fotos-Verknüpfungen, Wartungen und Nacharbeiten aus BauPlanner. Diese Aktion kann nicht rückgängig gemacht werden.",
                        color = TextGray,
                        fontSize = 13.sp
                    )
                    Text(
                        "Zum Bestätigen bitte genau eingeben: Bauente ist Toll",
                        color = PrimaryOrange,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    DarkTextField(
                        value = datenLoeschenBestaetigung,
                        onValueChange = { datenLoeschenBestaetigung = it },
                        label = "Bestätigung eingeben"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (datenLoeschenBestaetigung.trim() == "Bauente ist Toll") {
                            zeigeDatenLoeschenDialog = false
                            datenLoeschenBestaetigung = ""
                            onAlleDatenLoeschen()
                        }
                    },
                    enabled = datenLoeschenBestaetigung.trim() == "Bauente ist Toll",
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red,
                        disabledContainerColor = CardBorder,
                        disabledContentColor = TextGray
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Ja, alle Daten löschen") }
            },
            dismissButton = {
                TextButton(onClick = {
                    zeigeDatenLoeschenDialog = false
                    datenLoeschenBestaetigung = ""
                }) {
                    Text("Abbrechen", color = TextGray)
                }
            }
        )
    }

    if (zeigePdfVorschau) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigePdfVorschau = false },
            modifier = Modifier.fillMaxWidth(0.96f),
            containerColor = CardBackground,
            title = { Text("PDF-Vorschau", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val bitmap = pdfVorschauBitmapEinstellungen
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "PDF-Vorschau",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        BpPdfEinstellungenVorschau(settings)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { zeigePdfVorschau = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Schließen") }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text("Einstellungen", color = TextWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
        }

        item {
            NachweisAufklappKarte("Design", "Hellmodus, Dunkelmodus, Akzentfarbe", "🎨", offenerBereich == "Design", { offenerBereich = if (offenerBereich == "Design") "" else "Design" }) {
                Text("Darstellung", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(if (settings.darkMode) "Dunkelmodus" else "Hellmodus", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Schaltet das neue BauPlanner-Layout zwischen hell und dunkel um.", color = TextGray, fontSize = 12.sp)
                    }
                    Switch(
                        checked = settings.darkMode,
                        onCheckedChange = { aktiv ->
                            BauPlannerDarkMode = aktiv
                            speichern(settings.copy(darkMode = aktiv))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PrimaryOrange,
                            checkedTrackColor = PrimaryOrange.copy(alpha = 0.35f),
                            uncheckedThumbColor = TextGray,
                            uncheckedTrackColor = CardBorder
                        )
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AuswahlButton("Hellmodus", !settings.darkMode, Modifier.weight(1f)) {
                        BauPlannerDarkMode = false
                        speichern(settings.copy(darkMode = false))
                    }
                    AuswahlButton("Dunkelmodus", settings.darkMode, Modifier.weight(1f)) {
                        BauPlannerDarkMode = true
                        speichern(settings.copy(darkMode = true))
                    }
                }

                Spacer(Modifier.height(14.dp))
                Divider(color = CardBorder)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("App-Sperre", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Beim Start per Fingerabdruck, Gesichtserkennung oder Geräte-PIN entsperren.", color = TextGray, fontSize = 12.sp)
                    }
                    Switch(
                        checked = settings.biometrischeAppSperreAktiv,
                        onCheckedChange = { aktiv -> speichern(settings.copy(biometrischeAppSperreAktiv = aktiv)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PrimaryOrange,
                            checkedTrackColor = PrimaryOrange.copy(alpha = 0.35f),
                            uncheckedThumbColor = TextGray,
                            uncheckedTrackColor = CardBorder
                        )
                    )
                }

                FarbEinstellungsZeile("Akzentfarbe", "Buttons und Markierungen", PrimaryOrange) {
                    PrimaryOrange = it
                    MutedOrange = it.copy(alpha = 0.70f)
                }
                Spacer(Modifier.height(12.dp))
                Text("Haupt- und Nebenschrift werden automatisch passend zum Hell-/Dunkelmodus gesetzt.", color = TextGray, fontSize = 12.sp)
            }
        }

        item {
            NachweisAufklappKarte("PDF & Dokumente", "PDF-Logo, Fußtext, Speicherort", "📄", offenerBereich == "PDF", { offenerBereich = if (offenerBereich == "PDF") "" else "PDF" }) {
                Text("PDF-Logo", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(if (settings.logoUri.isBlank()) "Noch kein Logo hinterlegt" else "Logo ist hinterlegt", color = TextGray, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))

                if (settings.logoUri.isNotBlank()) {
                    FotoVorschau(settings.logoUri, Modifier.size(96.dp))
                    Spacer(Modifier.height(8.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { pdfLogoLauncher.launch(arrayOf("image/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(if (settings.logoUri.isBlank()) "Logo auswählen" else "Logo ändern", fontWeight = FontWeight.Bold, fontSize = 12.sp) }

                    if (settings.logoUri.isNotBlank()) {
                        OutlinedButton(
                            onClick = { speichern(settings.copy(logoUri = "")) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                            border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color.Red)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Logo entfernen", fontSize = 12.sp) }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Divider(color = CardBorder)
                Spacer(Modifier.height(12.dp))

                DarkTextField(settings.fussText, { settings = settings.copy(fussText = it) }, "PDF-Fußtext", minHeight = 80.dp)

                Spacer(Modifier.height(12.dp))
                Text("PDF-Vorlage", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Wähle das Layout für Leistungsnachweise.", color = TextGray, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    KompaktTabButton("Modern", settings.pdfVorlage == "Modern") { speichern(settings.copy(pdfVorlage = "Modern")) }
                    KompaktTabButton("Kompakt", settings.pdfVorlage == "Kompakt") { speichern(settings.copy(pdfVorlage = "Kompakt")) }
                    KompaktTabButton("Klassisch", settings.pdfVorlage == "Klassisch") { speichern(settings.copy(pdfVorlage = "Klassisch")) }
                }

                Spacer(Modifier.height(12.dp))
                Text("Vorlage anpassen", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Diese Texte erscheinen direkt im Leistungsnachweis.", color = TextGray, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.pdfTitel, { settings = settings.copy(pdfTitel = it) }, "Titel im PDF")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.pdfUntertitel, { settings = settings.copy(pdfUntertitel = it) }, "Untertitel im PDF")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.pdfFeldBeschreibung, { settings = settings.copy(pdfFeldBeschreibung = it) }, "Überschrift Arbeitsbeschreibung")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.pdfFeldAbrechnung, { settings = settings.copy(pdfFeldAbrechnung = it) }, "Überschrift Abrechnung")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.pdfFeldMaterial, { settings = settings.copy(pdfFeldMaterial = it) }, "Überschrift Material")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.pdfFeldUnterschrift, { settings = settings.copy(pdfFeldUnterschrift = it) }, "Überschrift Unterschrift")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.pdfHinweisNachSpeichern, { settings = settings.copy(pdfHinweisNachSpeichern = it) }, "Hinweis nach Speichern", minHeight = 64.dp)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Bankdaten im PDF anzeigen", color = TextWhite, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(checked = settings.pdfZeigeBankdaten, onCheckedChange = { speichern(settings.copy(pdfZeigeBankdaten = it)) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Firmenzeile im PDF anzeigen", color = TextWhite, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(checked = settings.pdfZeigeFirmenzeile, onCheckedChange = { speichern(settings.copy(pdfZeigeFirmenzeile = it)) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Preise im Nachweis standardmäßig ausblenden", color = TextWhite, fontSize = 13.sp)
                        Text("Kann im Projekt-Nachweis jederzeit überschrieben werden.", color = TextGray, fontSize = 11.sp)
                    }
                    Switch(checked = settings.nachweisPreiseStandardAusblenden, onCheckedChange = { speichern(settings.copy(nachweisPreiseStandardAusblenden = it)) })
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        speichern(settings.copy(
                            pdfTitel = "Leistungsnachweis",
                            pdfUntertitel = "Baustellen-Dokumentation und Abnahme",
                            pdfFeldProjekt = "Projekt",
                            pdfFeldKunde = "Kundendaten",
                            pdfFeldBeschreibung = "Beschreibung der ausgeführten Arbeiten",
                            pdfFeldAbrechnung = "Abrechnung",
                            pdfFeldMaterial = "Material",
                            pdfFeldUnterschrift = "Abnahme / Unterschrift",
                            pdfHinweisNachSpeichern = "Nach dem PDF-Speichern verschwindet der Nachweis von der Startseite.",
                            pdfZeigeBankdaten = true,
                            pdfZeigeFirmenzeile = true,
                            nachweisPreiseStandardAusblenden = false
                        ))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange)
                ) { Text("PDF-Texte zurücksetzen") }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        try {
                            val uri = erstellePdfEinstellungenVorschauUri(context, settings)
                            pdfVorschauBitmapEinstellungen = renderPdfErsteSeite(context, uri)
                        } catch (_: Throwable) {
                            pdfVorschauBitmapEinstellungen = null
                        }
                        zeigePdfVorschau = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("PDF-Vorschau öffnen", fontWeight = FontWeight.Bold)
                }
                Text(
                    "Öffnet eine echte PDF mit deinen aktuellen Einstellungen – so wie im Nachweis.",
                    color = TextGray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )

                Spacer(Modifier.height(12.dp))
                Text("PDF-Speicherort", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    if (settings.speicherOrdnerUri.isBlank()) "Noch kein Ordner gewählt" else ordnerAnzeige(settings.speicherOrdnerUri),
                    color = TextGray,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { pdfOrdnerLauncher.launch(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("PDF-Speicherort auswählen")
                }
            }
        }


        item {
            NachweisAufklappKarte("Unternehmensdaten", "Firmenname, Ansprechpartner, Adresse, Telefon, E-Mail", "🏢", offenerBereich == "Firma", { offenerBereich = if (offenerBereich == "Firma") "" else "Firma" }) {
                DarkTextField(settings.firmenName, { settings = settings.copy(firmenName = it) }, "Firmenname")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.firmenAnsprechpartner, { settings = settings.copy(firmenAnsprechpartner = it) }, "Name / Ansprechpartner")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.firmenAdresse, { settings = settings.copy(firmenAdresse = it) }, "Adresse")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.firmenTelefon, { settings = settings.copy(firmenTelefon = it) }, "Telefonnummer")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.firmenEmail, { settings = settings.copy(firmenEmail = it) }, "E-Mail")
            }
        }

        item {
            NachweisAufklappKarte("Bankdaten", "Bankname, Kontoinhaber, IBAN, BIC", "💳", offenerBereich == "Bank", { offenerBereich = if (offenerBereich == "Bank") "" else "Bank" }) {
                DarkTextField(settings.bankName, { settings = settings.copy(bankName = it) }, "Bankname")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.kontoInhaber, { settings = settings.copy(kontoInhaber = it) }, "Kontoinhaber")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.iban, { settings = settings.copy(iban = it) }, "IBAN")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.bic, { settings = settings.copy(bic = it) }, "BIC")
            }
        }

        item {
            NachweisAufklappKarte("E-Mail", "Standard-Absender und weitere Konten", "📧", offenerBereich == "Email", { offenerBereich = if (offenerBereich == "Email") "" else "Email" }) {
                DarkTextField(settings.standardAbsender, { settings = settings.copy(standardAbsender = it) }, "Standard-Absender")
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.weitereEmailKonten, { settings = settings.copy(weitereEmailKonten = it) }, "Weitere E-Mail-Konten", minHeight = 80.dp)
            }
        }

        item {
            DatenImportExportKarte(
                offen = offenerBereich == "CsvImportExport",
                onToggle = { offenerBereich = if (offenerBereich == "CsvImportExport") "" else "CsvImportExport" },
                kunden = kundenFuerCsv,
                materialKatalog = materialFuerCsv,
                onKundenImportiert = onKundenImportiert,
                onMaterialImportiert = onMaterialImportiert
            )
        }

        item {
            NachweisAufklappKarte("Datensicherung", "Lokales Backup und Wiederherstellung", "💾", offenerBereich == "Backup", { offenerBereich = if (offenerBereich == "Backup") "" else "Backup" }) {
                Text("BauPlanner bleibt lokal. Kein Online-Support, keine Cloud-Pflicht.", color = TextGray, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))

                Text("Backup-Ordner", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    if (settings.backupOrdnerUri.isBlank()) "Noch kein Backup-Ordner gewählt" else ordnerAnzeige(settings.backupOrdnerUri),
                    color = TextGray,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { backupOrdnerLauncher.launch(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Backup-Ordner auswählen")
                }

                Spacer(Modifier.height(12.dp))
                Text("Lokale Sicherung und Wiederherstellung als Datei.", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Text("Hinweis: Deine Daten bleiben lokal auf diesem Gerät. Es wird keine Cloud verwendet.", color = TextGray, fontSize = 12.sp)

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onDatenExportieren,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Alle Daten exportieren", fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { datenLoeschenBestaetigung = ""; zeigeDatenLoeschenDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color.Red)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Alle Daten löschen", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            NachweisAufklappKarte("Archiv", "${archivierteProjekte.size} Projekte · ${archivierteKunden.size} Kunden", "🗄", offenerBereich == "Archiv", { offenerBereich = if (offenerBereich == "Archiv") "" else "Archiv" }) {
                Text("Zum Wiederherstellen lange auf den Eintrag drücken.", color = TextGray, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Text("Archivierte Projekte", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (archivierteProjekte.isEmpty()) Text("Keine archivierten Projekte.", color = TextGray, fontSize = 12.sp)
                archivierteProjekte.forEach { projekt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { onProjektWiederherstellen(projekt) }
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(projekt.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(projekt.kundeName.ifBlank { projekt.standort }, color = TextGray, fontSize = 12.sp)
                        }
                        Text("↩", color = PrimaryOrange, fontSize = 18.sp)
                    }
                    Divider(color = CardBorder)
                }

                Spacer(Modifier.height(12.dp))
                Text("Archivierte Kunden", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (archivierteKunden.isEmpty()) Text("Keine archivierten Kunden.", color = TextGray, fontSize = 12.sp)
                archivierteKunden.forEach { kunde ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { onKundeWiederherstellen(kunde) }
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KundenLogoAnzeige(kunde = kunde, modifier = Modifier.size(36.dp), rund = true)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(kunde.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(kunde.adresse, color = TextGray, fontSize = 12.sp)
                        }
                        Text("↩", color = PrimaryOrange, fontSize = 18.sp)
                    }
                    Divider(color = CardBorder)
                }
            }
        }

        item {
            NachweisAufklappKarte("App-Standards", "Standardwerte für neue Projekte und Kalkulationen", "⚙", offenerBereich == "App", { offenerBereich = if (offenerBereich == "App") "" else "App" }) {
                Text("Neue Projekte", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AuswahlButton("In Arbeit", settings.standardProjektStatus == "In Arbeit", Modifier.weight(1f)) { settings = settings.copy(standardProjektStatus = "In Arbeit") }
                    AuswahlButton("Geplant", settings.standardProjektStatus == "Geplant", Modifier.weight(1f)) { settings = settings.copy(standardProjektStatus = "Geplant") }
                }

                Spacer(Modifier.height(12.dp))
                Text("Kalkulation", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.standardStundensatz, { settings = settings.copy(standardStundensatz = it) }, "Standard-Stundensatz (€)", numpad = true)
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.standardAufschlag, { settings = settings.copy(standardAufschlag = it) }, "Standard-Aufschlag (%)", numpad = true)
                Spacer(Modifier.height(8.dp))
                Text("Aufschlag-Schnellauswahl", color = TextGray, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    DarkTextField(settings.aufschlagPreset1, { settings = settings.copy(aufschlagPreset1 = it) }, "Option 1 (%)", numpad = true, modifier = Modifier.weight(1f))
                    DarkTextField(settings.aufschlagPreset2, { settings = settings.copy(aufschlagPreset2 = it) }, "Option 2 (%)", numpad = true, modifier = Modifier.weight(1f))
                    DarkTextField(settings.aufschlagPreset3, { settings = settings.copy(aufschlagPreset3 = it) }, "Option 3 (%)", numpad = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.standardAnfahrt, { settings = settings.copy(standardAnfahrt = it) }, "Standard-Anfahrt (€)", numpad = true)
                Spacer(Modifier.height(8.dp))
                DarkTextField(settings.standardKmSatz, { settings = settings.copy(standardKmSatz = it) }, "Kilometersatz (€)", numpad = true)

                Spacer(Modifier.height(12.dp))
                Text("Tutorial", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onTutorialStarten,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tutorial erneut starten")
                }

                Spacer(Modifier.height(12.dp))
                Divider(color = CardBorder)
                Spacer(Modifier.height(12.dp))

                Text("Benachrichtigungen", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Termin-Erinnerungen aktiv", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("BauPlanner erinnert dich an eingetragene Termine.", color = TextGray, fontSize = 12.sp)
                    }
                    Checkbox(
                        checked = settings.benachrichtigungenAktiv,
                        onCheckedChange = { settings = settings.copy(benachrichtigungenAktiv = it) },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryOrange)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Beim App-Start auf heutige Termine hinweisen", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Wenn heute ein Termin ansteht, erscheint eine Benachrichtigung beim Öffnen der App.", color = TextGray, fontSize = 12.sp)
                    }
                    Checkbox(
                        checked = settings.appStartTerminHinweis,
                        onCheckedChange = { settings = settings.copy(appStartTerminHinweis = it) },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryOrange)
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text("Erinnerungszeit am Termintag", color = TextGray, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    DarkTextField(
                        settings.terminErinnerungStunde,
                        { settings = settings.copy(terminErinnerungStunde = it.filter { c -> c.isDigit() }.take(2)) },
                        "Stunde",
                        numpad = true,
                        modifier = Modifier.weight(1f)
                    )
                    DarkTextField(
                        settings.terminErinnerungMinute,
                        { settings = settings.copy(terminErinnerungMinute = it.filter { c -> c.isDigit() }.take(2)) },
                        "Minute",
                        numpad = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Zusätzlich 1 Tag vorher erinnern", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Plant zusätzlich eine Erinnerung am Vortag zur gleichen Uhrzeit.", color = TextGray, fontSize = 12.sp)
                    }
                    Checkbox(
                        checked = settings.terminVortagAktiv,
                        onCheckedChange = { settings = settings.copy(terminVortagAktiv = it) },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryOrange)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Divider(color = CardBorder)
                Spacer(Modifier.height(12.dp))

                Text("Foto-Einstellungen", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Standardwerte für neue Fotos im Kunden- und Projektbereich.", color = TextGray, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))

                Text("Standard-Foto-Typ", color = TextGray, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    AuswahlButton("Dokumentation", settings.standardFotoTyp == "Dokumentation", Modifier.width(150.dp)) { settings = settings.copy(standardFotoTyp = "Dokumentation") }
                    AuswahlButton("Vorher", settings.standardFotoTyp == "Vorher", Modifier.width(110.dp)) { settings = settings.copy(standardFotoTyp = "Vorher") }
                    AuswahlButton("Nachher", settings.standardFotoTyp == "Nachher", Modifier.width(110.dp)) { settings = settings.copy(standardFotoTyp = "Nachher") }
                }

                Spacer(Modifier.height(8.dp))
                Text("Fotoqualität", color = TextGray, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AuswahlButton("Normal", settings.fotoQualitaet == "Normal", Modifier.weight(1f)) { settings = settings.copy(fotoQualitaet = "Normal") }
                    AuswahlButton("Hoch", settings.fotoQualitaet == "Hoch", Modifier.weight(1f)) { settings = settings.copy(fotoQualitaet = "Hoch") }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Fotos nach Projekt sortieren", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Die Fotoübersicht bleibt übersichtlicher, wenn Bilder nach Projekt gefiltert werden.", color = TextGray, fontSize = 12.sp)
                    }
                    Checkbox(
                        checked = settings.fotosNachProjektSortieren,
                        onCheckedChange = { settings = settings.copy(fotosNachProjektSortieren = it) },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryOrange)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Divider(color = CardBorder)
                Spacer(Modifier.height(12.dp))

                Text("Wartung / Nacharbeit", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Standardwerte für neue Wartungen und Nacharbeiten.", color = TextGray, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))

                DarkTextField(
                    settings.standardWartungsIntervall,
                    { settings = settings.copy(standardWartungsIntervall = it.filter { c -> c.isDigit() }.take(3)) },
                    "Standard-Wartungsintervall Monate",
                    numpad = true
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Wartungen im Kalender anzeigen", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Wartungstermine sollen als Erinnerung/Termin mitgeführt werden.", color = TextGray, fontSize = 12.sp)
                    }
                    Checkbox(
                        checked = settings.wartungInKalenderAnzeigen,
                        onCheckedChange = { settings = settings.copy(wartungInKalenderAnzeigen = it) },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryOrange)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text("Kleinunternehmer / Steuer", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Kleinunternehmer-Regelung", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Alle Preise werden als Netto angezeigt. Der Hinweis erscheint automatisch im PDF.", color = TextGray, fontSize = 12.sp)
                    }
                    Checkbox(
                        checked = settings.kleinunternehmer,
                        onCheckedChange = {
                            settings = settings.copy(
                                kleinunternehmer = it,
                                standardMwst = if (it) "0" else settings.standardMwst
                            )
                        },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryOrange)
                    )
                }

                Spacer(Modifier.height(8.dp))
                DarkTextField(
                    settings.kleinunternehmerText,
                    { settings = settings.copy(kleinunternehmerText = it) },
                    "PDF-Hinweis Kleinunternehmer",
                    minHeight = 80.dp
                )

                Spacer(Modifier.height(10.dp))
                Text("Standard-MwSt.", color = TextGray, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AuswahlButton("0 %", settings.standardMwst == "0", Modifier.weight(1f)) { settings = settings.copy(standardMwst = "0") }
                    AuswahlButton("7 %", settings.standardMwst == "7", Modifier.weight(1f)) { settings = settings.copy(standardMwst = "7") }
                    AuswahlButton("19 %", settings.standardMwst == "19", Modifier.weight(1f)) { settings = settings.copy(standardMwst = "19") }
                }

                Spacer(Modifier.height(12.dp))
                Text("Berechtigungen", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Beim Start fragt BauPlanner Kamera und Benachrichtigungen ab, damit Fotos und Erinnerungen funktionieren.", color = TextGray, fontSize = 12.sp)
            }
        }

        item {
            Button(
                onClick = { speichern(settings) },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Einstellungen speichern", fontWeight = FontWeight.Bold) }
        }

        item {
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("BauPlanner", color = TextGray.copy(alpha = 0.70f), fontSize = 10.sp)
                Text("App erstellt von Lars Battermann", color = TextGray.copy(alpha = 0.55f), fontSize = 9.sp)
                Text("lars.batt13@gmail.com", color = TextGray.copy(alpha = 0.48f), fontSize = 9.sp)
            }
        }
    }
}
