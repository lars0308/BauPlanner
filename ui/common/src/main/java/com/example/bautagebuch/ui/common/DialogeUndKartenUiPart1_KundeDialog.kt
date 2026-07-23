package com.example.bautagebuch.ui.common

import com.example.bautagebuch.*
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

// Aufgeteilt aus DialogeUndKartenUiPart1.kt – Teil 2 von 2. Funktional unverändert.



fun bauplannerOrtVorschlag(plz: String): String = when (plz.trim()) {
    "31698" -> "Lindhorst"
    "31655", "31656", "31657" -> "Stadthagen"
    "31675" -> "Bückeburg"
    "31542" -> "Bad Nenndorf"
    "30926" -> "Seelze"
    "30952" -> "Ronnenberg"
    "30989" -> "Gehrden"
    "30974" -> "Wennigsen"
    "30419", "30449", "30451", "30453", "30455", "30457", "30459", "30519", "30521", "30625", "30627", "30629", "30655", "30657", "30659", "30669" -> "Hannover"
    else -> ""
}

@Composable
fun KundeDialog(
    kunde: Kunde?,
    kunden: List<Kunde> = emptyList(),
    kundennummerVorschlag: String = "",
    onDismiss: () -> Unit,
    onSave: (Kunde) -> Unit,
    onDelete: ((Kunde) -> Unit)? = null
) {
    var name by remember { mutableStateOf(kunde?.name ?: "") }
    val effektiverKundennummerVorschlag = remember(kunde?.id, kunden.size, kundennummerVorschlag) {
        kundennummerVorschlag.ifBlank {
            val maxNummer = kunden.mapNotNull { k ->
                k.eigeneFelder.firstOrNull { it.titel.equals("Kundennummer", true) || it.titel.contains("kundennummer", true) }?.wert
                    ?.let { Regex("KDN-(\\d+)", RegexOption.IGNORE_CASE).find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() }
            }.maxOrNull() ?: 0
            "KDN-" + (maxNummer + 1).toString().padStart(4, '0')
        }
    }
    var kundennummer by remember(kunde?.id, effektiverKundennummerVorschlag) { mutableStateOf(kunde?.eigeneFelder?.firstOrNull { it.titel.equals("Kundennummer", true) || it.titel.contains("kundennummer", true) }?.wert ?: effektiverKundennummerVorschlag) }
    var email by remember { mutableStateOf(kunde?.email ?: "") }
    var telefon by remember { mutableStateOf(kunde?.telefon ?: "") }
    var adresse by remember { mutableStateOf(kunde?.adresse ?: "") }
    var plz by remember { mutableStateOf(kunde?.plz ?: "") }
    var notiz by remember { mutableStateOf(kunde?.notiz ?: "") }
    var baustellenStatus by remember { mutableStateOf(kunde?.baustellenStatus ?: "Aktiv") }
    var ansprechpartnerVorOrt by remember { mutableStateOf(kunde?.ansprechpartnerVorOrt ?: "") }
    var ansprechpartnerTelefon by remember { mutableStateOf(kunde?.ansprechpartnerTelefon ?: "") }
    var ansprechpartnerEmail by remember { mutableStateOf(kunde?.ansprechpartnerEmail ?: "") }
    var objektAdresse by remember { mutableStateOf(kunde?.objektAdresse ?: kunde?.adresse ?: "") }
    var objektPlz by remember { mutableStateOf(kunde?.objektPlz ?: kunde?.plz ?: "") }
    var rechnungsAdresse by remember { mutableStateOf(kunde?.rechnungsAdresse ?: kunde?.adresse ?: "") }
    var rechnungsPlz by remember { mutableStateOf(kunde?.rechnungsPlz ?: kunde?.plz ?: "") }
    var zugangscode by remember { mutableStateOf(kunde?.zugangscode ?: "") }
    var schluesselInfo by remember { mutableStateOf(kunde?.schluesselInfo ?: "") }
    var parkInfo by remember { mutableStateOf(kunde?.parkInfo ?: "") }
    var bodenStandard by remember { mutableStateOf(kunde?.bodenStandard ?: "") }
    var wandStandard by remember { mutableStateOf(kunde?.wandStandard ?: "") }
    var silikonStandard by remember { mutableStateOf(kunde?.silikonStandard ?: "") }
    var herstellerStandard by remember { mutableStateOf(kunde?.herstellerStandard ?: "") }
    var kundenLogoUri by remember { mutableStateOf(kunde?.kundenLogoUri ?: "") }
    var logoScale by remember { mutableStateOf(kunde?.logoScale ?: 1f) }
    var logoOffsetX by remember { mutableStateOf(kunde?.logoOffsetX ?: 0f) }
    var logoOffsetY by remember { mutableStateOf(kunde?.logoOffsetY ?: 0f) }

    val context = LocalContext.current
    val kundenLogoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Manche Galerie-Apps vergeben keine persistierbare Berechtigung.
            }
            kundenLogoUri = uri.toString()
        }
    }

    // FIX81: Kundenlogo kann jetzt nicht nur aus der Galerie gewählt, sondern auch direkt mit der Kamera aufgenommen werden.
    var kundenLogoKameraUri by remember { mutableStateOf<Uri?>(null) }
    val kundenLogoKameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { erfolgreich ->
        if (erfolgreich && kundenLogoKameraUri != null) {
            kundenLogoUri = kundenLogoKameraUri.toString()
        }
        kundenLogoKameraUri = null
    }

    fun kundenLogoMitKameraAufnehmen() {
        val uri = erstelleKameraBildUri(context)
        if (uri != null) {
            kundenLogoKameraUri = uri
            kundenLogoKameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Kamera konnte nicht vorbereitet werden", Toast.LENGTH_SHORT).show()
        }
    }

    val eigeneFelder = remember(kunde?.id) { mutableStateListOf<EigenesFeld>().apply { addAll(kunde?.eigeneFelder ?: emptyList()) } }
    var neuesFeldTitel by remember { mutableStateOf("") }
    var neuesFeldWert by remember { mutableStateOf("") }
    var neuesFeldTyp by remember { mutableStateOf("Text") }
    var offenerBereich by remember { mutableStateOf("Basis") }
    var zeigeKundeLoeschBestaetigung by remember { mutableStateOf(false) }

    fun kundeSpeichern() {
        if (name.isNotBlank()) {
            onSave(
                Kunde(
                    id = kunde?.id ?: System.currentTimeMillis().toString(),
                    name = name,
                    email = email,
                    telefon = telefon,
                    adresse = adresse,
                    plz = plz,
                    notiz = notiz,
                    istArchiviert = kunde?.istArchiviert ?: false,
                    istFavorit = kunde?.istFavorit ?: false,
                    zuletztGeoeffnet = kunde?.zuletztGeoeffnet ?: 0L,
                    baustellenStatus = baustellenStatus,
                    ansprechpartnerVorOrt = ansprechpartnerVorOrt,
                    ansprechpartnerTelefon = ansprechpartnerTelefon,
                    ansprechpartnerEmail = ansprechpartnerEmail,
                    objektAdresse = objektAdresse,
                    objektPlz = objektPlz,
                    rechnungsAdresse = rechnungsAdresse,
                    rechnungsPlz = rechnungsPlz,
                    zugangscode = zugangscode,
                    schluesselInfo = schluesselInfo,
                    parkInfo = parkInfo,
                    bodenStandard = bodenStandard,
                    wandStandard = wandStandard,
                    silikonStandard = silikonStandard,
                    herstellerStandard = herstellerStandard,
                    kundenLogoUri = kundenLogoUri,
                    logoScale = logoScale,
                    logoOffsetX = logoOffsetX,
                    logoOffsetY = logoOffsetY,
                    eigeneFelder = (eigeneFelder.filterNot { it.titel.equals("Kundennummer", true) || it.titel.contains("kundennummer", true) } + if (kundennummer.isNotBlank()) listOf(EigenesFeld(titel = "Kundennummer", wert = kundennummer, typ = "Text")) else emptyList())
                )
            )
        }
    }

    if (zeigeKundeLoeschBestaetigung && kunde != null && onDelete != null) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigeKundeLoeschBestaetigung = false },
            modifier = Modifier.fillMaxWidth(0.94f),
            containerColor = CardBackground,
            title = { Text("Kunde wirklich löschen?", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("Der Kunde und alle zugehörigen Projekte werden gelöscht. Das kann nicht rückgängig gemacht werden.", color = TextGray) },
            confirmButton = {
                Button(
                    onClick = {
                        zeigeKundeLoeschBestaetigung = false
                        onDelete(kunde)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Ja, Kunde löschen", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { zeigeKundeLoeschBestaetigung = false },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGray),
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Abbrechen") }
            }
        )
    }

    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        containerColor = CardBackground,
        title = { Text(if (kunde == null) "+ Kunde" else "Kunde bearbeiten", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    NachweisAufklappKarte(
                        titel = "Kundendaten",
                        kurzText = name.ifBlank { "Name, Telefon, E-Mail" },
                        icon = "👤",
                        offen = offenerBereich == "Basis",
                        onToggle = { offenerBereich = if (offenerBereich == "Basis") "" else "Basis" }
                    ) {
                        DarkTextField(name, { name = it }, "Name", pflicht = true)
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(kundennummer, { kundennummer = it }, "Kundennummer")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(email, { email = it }, "E-Mail")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(telefon, { telefon = it }, "Telefon")
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DarkTextField(plz, { plz = it.filter { ch -> ch.isDigit() }.take(5) }, "PLZ", numpad = true, modifier = Modifier.weight(0.32f))
                            DarkTextField(adresse, { adresse = it }, "Straße / Ort", modifier = Modifier.weight(0.68f))
                        }
                        val ortVorschlag = bauplannerOrtVorschlag(plz)
                        if (ortVorschlag.isNotBlank() && !adresse.contains(ortVorschlag, ignoreCase = true)) {
                            Spacer(Modifier.height(6.dp))
                            Surface(color = PrimaryOrange.copy(alpha = 0.10f), border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.35f)), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { adresse = listOf(adresse, ortVorschlag).filter { it.isNotBlank() }.joinToString(" ").trim() }) {
                                Text("Ort-Vorschlag: $ortVorschlag übernehmen", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                            }
                        }
                    }
                }

                item {
                    NachweisAufklappKarte(
                        titel = "Kundenlogo / Bild",
                        kurzText = if (kundenLogoUri.isBlank()) "Noch kein Logo hinterlegt" else "Logo ist hinterlegt",
                        icon = "🖼",
                        offen = offenerBereich == "Logo",
                        onToggle = { offenerBereich = if (offenerBereich == "Logo") "" else "Logo" }
                    ) {
                        Text("Dieses Bild erscheint in der Kundenkarte und im Kundenprofil.", color = TextGray, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))

                        if (kundenLogoUri.isNotBlank()) {
                            ZuschneidbaresBildAusUri(kundenLogoUri, Modifier.size(120.dp), rund = true, scale = logoScale, offsetX = logoOffsetX, offsetY = logoOffsetY, platzhalter = "Logo")
                            Spacer(Modifier.height(10.dp))
                            BildAusrichtungRegler(logoScale, logoOffsetX, logoOffsetY, { logoScale = it }, { logoOffsetX = it }, { logoOffsetY = it })
                            Spacer(Modifier.height(8.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { kundenLogoMitKameraAufnehmen() },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Kamera", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { kundenLogoLauncher.launch(arrayOf("image/*")) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                                border = BorderStroke(1.dp, PrimaryOrange),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(if (kundenLogoUri.isBlank()) "Galerie" else "Ändern", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        if (kundenLogoUri.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { kundenLogoUri = "" },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                border = BorderStroke(1.dp, Color.Red),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Logo entfernen", fontSize = 12.sp)
                            }
                        }
                    }
                }

                item {
                    NachweisAufklappKarte(
                        titel = "Status",
                        kurzText = baustellenStatus,
                        icon = "●",
                        offen = offenerBereich == "Status",
                        onToggle = { offenerBereich = if (offenerBereich == "Status") "" else "Status" }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            listOf("Aktiv", "Material fehlt", "Wartet Kunde").forEach { s ->
                                KompaktTabButton(s, baustellenStatus == s) { baustellenStatus = s }
                            }
                        }
                    }
                }

                item {
                    NachweisAufklappKarte(
                        titel = "Ansprechpartner vor Ort",
                        kurzText = ansprechpartnerVorOrt.ifBlank { "Name, Telefon, E-Mail" },
                        icon = "☎",
                        offen = offenerBereich == "Ansprechpartner",
                        onToggle = { offenerBereich = if (offenerBereich == "Ansprechpartner") "" else "Ansprechpartner" }
                    ) {
                        DarkTextField(ansprechpartnerVorOrt, { ansprechpartnerVorOrt = it }, "Name")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(ansprechpartnerTelefon, { ansprechpartnerTelefon = it }, "Telefon")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(ansprechpartnerEmail, { ansprechpartnerEmail = it }, "E-Mail")
                    }
                }

                item {
                    NachweisAufklappKarte(
                        titel = "Baustelleninfos",
                        kurzText = listOf(objektAdresse, zugangscode, parkInfo).filter { it.isNotBlank() }.take(2).joinToString(" · ").ifBlank { "Objekt, Zugang, Parken" },
                        icon = "🏗",
                        offen = offenerBereich == "Baustelle",
                        onToggle = { offenerBereich = if (offenerBereich == "Baustelle") "" else "Baustelle" }
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DarkTextField(objektPlz, { objektPlz = it.filter { ch -> ch.isDigit() }.take(5) }, "PLZ", numpad = true, modifier = Modifier.weight(0.32f))
                            DarkTextField(objektAdresse, { objektAdresse = it }, "Objektadresse", modifier = Modifier.weight(0.68f))
                        }
                        bauplannerOrtVorschlag(objektPlz).takeIf { it.isNotBlank() && !objektAdresse.contains(it, true) }?.let { ort ->
                            Spacer(Modifier.height(6.dp))
                            Surface(color = PrimaryOrange.copy(alpha = 0.10f), border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.35f)), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { objektAdresse = listOf(objektAdresse, ort).filter { it.isNotBlank() }.joinToString(" ").trim() }) {
                                Text("Ort-Vorschlag: $ort übernehmen", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DarkTextField(rechnungsPlz, { rechnungsPlz = it.filter { ch -> ch.isDigit() }.take(5) }, "PLZ", numpad = true, modifier = Modifier.weight(0.32f))
                            DarkTextField(rechnungsAdresse, { rechnungsAdresse = it }, "Rechnungsadresse", modifier = Modifier.weight(0.68f))
                        }
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(zugangscode, { zugangscode = it }, "Zugangscode / Klingel / Schlüsselkasten")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(schluesselInfo, { schluesselInfo = it }, "Schlüssel / Alarmanlage / Hund", minHeight = 70.dp)
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(parkInfo, { parkInfo = it }, "Parkmöglichkeiten", minHeight = 70.dp)
                    }
                }

                item {
                    NachweisAufklappKarte(
                        titel = "Ausstattung merken",
                        kurzText = listOf(bodenStandard, wandStandard, silikonStandard).filter { it.isNotBlank() }.take(2).joinToString(" · ").ifBlank { "Boden, Farbe, Silikon, Hersteller" },
                        icon = "📌",
                        offen = offenerBereich == "Ausstattung",
                        onToggle = { offenerBereich = if (offenerBereich == "Ausstattung") "" else "Ausstattung" }
                    ) {
                        DarkTextField(bodenStandard, { bodenStandard = it }, "Standard Fußboden")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(wandStandard, { wandStandard = it }, "Standard Wandfarbe / RAL")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(silikonStandard, { silikonStandard = it }, "Standard Silikon")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(herstellerStandard, { herstellerStandard = it }, "Hersteller / Serien")
                    }
                }

                item {
                    NachweisAufklappKarte(
                        titel = "Eigene Felder",
                        kurzText = "${eigeneFelder.size} Felder",
                        icon = "➕",
                        offen = offenerBereich == "Eigene",
                        onToggle = { offenerBereich = if (offenerBereich == "Eigene") "" else "Eigene" }
                    ) {
                        eigeneFelder.forEach { feld ->
                            InfoCard {
                                DarkTextField(feld.titel, { feld.titel = it }, "Feldname")
                                Spacer(Modifier.height(8.dp))
                                DarkTextField(feld.wert, { feld.wert = it }, "Wert")
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    listOf("Text", "Telefon", "E-Mail", "Adresse").forEach { typ ->
                                        KompaktTabButton(typ, feld.typ == typ) { feld.typ = typ }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        InfoCard {
                            Text("Neues Feld", color = TextWhite, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            DarkTextField(neuesFeldTitel, { neuesFeldTitel = it }, "Feldname", pflicht = true)
                            Spacer(Modifier.height(8.dp))
                            DarkTextField(neuesFeldWert, { neuesFeldWert = it }, "Wert")
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("Text", "Telefon", "E-Mail", "Adresse").forEach { typ ->
                                    KompaktTabButton(typ, neuesFeldTyp == typ) { neuesFeldTyp = typ }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (neuesFeldTitel.isNotBlank()) {
                                        eigeneFelder.add(EigenesFeld(titel = neuesFeldTitel, wert = neuesFeldWert, typ = neuesFeldTyp))
                                        neuesFeldTitel = ""
                                        neuesFeldWert = ""
                                        neuesFeldTyp = "Text"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("+ Feld hinzufügen") }
                        }
                    }
                }

                item {
                    NachweisAufklappKarte(
                        titel = "Notiz",
                        kurzText = notiz.ifBlank { "Keine Notiz" },
                        icon = "📝",
                        offen = offenerBereich == "Notiz",
                        onToggle = { offenerBereich = if (offenerBereich == "Notiz") "" else "Notiz" }
                    ) {
                        DarkTextField(notiz, { notiz = it }, "Notiz", minHeight = 90.dp)
                    }
                }
            }
        },
        confirmButton = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    onClick = { kundeSpeichern() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Speichern", fontWeight = FontWeight.Bold) }

                if (kunde != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { zeigeKundeLoeschBestaetigung = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                        border = BorderStroke(1.dp, Color.Red),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Kunde löschen", fontWeight = FontWeight.Bold) }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGray),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(CardBorder))
                ) { Text("Abbrechen") }
            }
        },
        dismissButton = {}
    )
}


