package com.example.bautagebuch

import com.example.bautagebuch.ui.common.*
import com.example.bautagebuch.project.ProjektDetailScreen
import com.example.bautagebuch.home.KundenStartseite
import com.example.bautagebuch.home.BauPlannerHeader
import com.example.bautagebuch.home.BauPlannerPageHeader
import com.example.bautagebuch.home.*
import com.example.bautagebuch.project.*
import com.example.bautagebuch.service.*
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BauPlanerApp() {
    val context = LocalContext.current
    var zeigeAppStartIntro by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2400L)
        zeigeAppStartIntro = false
    }
    val berechtigungsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        // Kein Toast beim App-Start. Berechtigungen werden still verarbeitet, damit das Intro sauber bleibt.
    }

    LaunchedEffect(Unit) {
        val berechtigungen = mutableListOf<String>()
        if (context.checkSelfPermission(Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            berechtigungen.add(Manifest.permission.CAMERA)
        }
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            berechtigungen.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (berechtigungen.isNotEmpty()) {
            berechtigungsLauncher.launch(berechtigungen.toTypedArray())
        }
    }
    val gespeicherteDaten = remember { ladeBauPlannerDaten(context) }
    var datenGeladen by remember { mutableStateOf(false) }
    var mainSwipeOffset by remember { mutableStateOf(0f) }

    var aktuellerHauptTab by remember { mutableStateOf(0) } // intern: 0 Kundenbereich, 1 Termine, 2 Material, 3 Wartung, 4 Optionen
    var zeigeStartseite by remember { mutableStateOf(true) } // neues helles Dashboard vor der Kundenliste
    var projektStartTab by remember { mutableStateOf("Infos") } // steuert, welcher Projekttab beim Öffnen aktiv ist
    var aktuellerKundeId by remember { mutableStateOf<String?>(null) }
    var aktuellesProjektId by remember { mutableStateOf<String?>(null) }
    var zeigeStartSprechblase by remember { mutableStateOf(false) }
    var zeigeSchnellNotizDialog by remember { mutableStateOf(false) }
    var schnellNotizBearbeitenIndex by remember { mutableStateOf<Int?>(null) }
    var zeigeOffeneNachweiseDialog by remember { mutableStateOf(false) }
    val schnellNotizenPrefs = remember { context.getSharedPreferences("bauplanner_schnellnotizen", Context.MODE_PRIVATE) }
    val schnellNotizen = remember {
        mutableStateListOf<SchnellNotizPin>().apply {
            val gespeicherteJson = schnellNotizenPrefs.getString("notizen_json", null)
            if (!gespeicherteJson.isNullOrBlank()) {
                addAll(runCatching { JSONArray(gespeicherteJson).toSchnellNotizPinList() }.getOrDefault(emptyList()).filter { it.text.isNotBlank() })
            } else {
                addAll(schnellNotizenPrefs.getStringSet("notizen", emptySet()).orEmpty().filter { it.isNotBlank() }.mapIndexed { index, text ->
                    SchnellNotizPin(text = text, offsetX = (index % 2) * 120f - 20f, offsetY = (index / 2) * 110f)
                })
            }
        }
    }
    fun speichereSchnellNotizen() {
        val json = JSONArray().also { arr -> schnellNotizen.forEach { arr.put(it.toJson()) } }.toString()
        schnellNotizenPrefs.edit().putString("notizen_json", json).apply()
    }

    var zeigeKundenDialog by remember { mutableStateOf(false) }
    var kundeBearbeitenId by remember { mutableStateOf<String?>(null) }
    var zeigeProjektDialog by remember { mutableStateOf(false) }
    var zeigeKalenderTerminDialog by remember { mutableStateOf(false) }
    var zeigeProjektBearbeitenDialog by remember { mutableStateOf(false) }
    var zeigeGlobalMaterialDialog by remember { mutableStateOf(false) }
    var zeigeServiceDialog by remember { mutableStateOf(false) }
    var zeigeGlobalMaterialFotoAktion by remember { mutableStateOf(false) }
    var globalMaterialFotoAktionName by remember { mutableStateOf<String?>(null) }
    var zeigeKundenWartungDialog by remember { mutableStateOf(false) }
    var wartungNacharbeitBearbeitenId by remember { mutableStateOf<String?>(null) }
    var nacharbeitDetailProjekt by remember { mutableStateOf<BauProjekt?>(null) }
    var serviceAuswahl by remember { mutableStateOf<ServiceAuftrag?>(null) }
    var globalMaterialBearbeitenName by remember { mutableStateOf<String?>(null) }
    var projektZumBearbeitenId by remember { mutableStateOf<String?>(null) }
    var zeigeKundenFotoAuswahlDialog by remember { mutableStateOf(false) }
    var zeigeKundenFotoDetailsDialog by remember { mutableStateOf(false) }
    var kundenFotoTopProjektId by remember { mutableStateOf<String?>(null) }
    var kundenKameraTopUri by remember { mutableStateOf<Uri?>(null) }
    var kundenFotoNeueUri by remember { mutableStateOf<String?>(null) }
    var kundenFotoTyp by remember { mutableStateOf("Dokumentation") }
    var kundenFotoOrdner by remember { mutableStateOf("Dokumentation") }
    var kundenFotoNotiz by remember { mutableStateOf("") }
    var kundenFotoBemerkung by remember { mutableStateOf("") }

    val tutorialPrefs = remember { context.getSharedPreferences("bauplanner_tutorial", Context.MODE_PRIVATE) }
    var zeigeWillkommen by remember { mutableStateOf(false) }
    var zeigeTutorial by remember { mutableStateOf(false) }
    var zeigeUnternehmerSetup by remember { mutableStateOf(false) }
    var zeigeTestdatenLoeschenOption by remember { mutableStateOf(false) } // FIX82: nach Setup abfragen, ob Testdaten gelöscht werden sollen
    var tutorialSchritt by remember { mutableStateOf(0) }
    var tutorialStartTabIndex by remember { mutableStateOf(0) }
    var tutorialKundenTabIndex by remember { mutableStateOf(0) }
    var setupFirmenName by remember { mutableStateOf("") }
    var setupFirmenAdresse by remember { mutableStateOf("") }
    var setupFirmenTelefon by remember { mutableStateOf("") }
    var setupFirmenEmail by remember { mutableStateOf("") }
    var setupIban by remember { mutableStateOf("") }
    var setupBic by remember { mutableStateOf("") }
    var setupKleinunternehmer by remember { mutableStateOf(false) }

    LaunchedEffect(zeigeAppStartIntro) {
        // FIX83: Willkommen/Tutorial erst nach dem Ladebildschirm anzeigen.
        // Sonst liegt der Tutorial-Dialog optisch über dem Intro/Ladebildschirm.
        if (!zeigeAppStartIntro && !tutorialPrefs.getBoolean("tutorial_erledigt", false) && !zeigeTutorial && !zeigeUnternehmerSetup) {
            zeigeWillkommen = true
        }
    }

    var statusFilter by remember { mutableStateOf<String?>(null) }
    var sucheAktiv by remember { mutableStateOf(false) }
    var suchText by remember { mutableStateOf("") }
    var auswahlModusAktiv by remember { mutableStateOf(false) }
    var archivUnterTab by remember { mutableStateOf("Projekte") }
    var kundenDetailTab by remember { mutableStateOf("Projekte") }
    var materialUnterTab by remember { mutableStateOf("Materialien") }
    var nurNiedrigeMaterialien by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val activity = context as? ComponentActivity
        val startTab = activity?.intent?.getStringExtra("bauplanner_start_tab")
        if (startTab == "kalender") {
            aktuellerHauptTab = 1
            aktuellerKundeId = null
            aktuellesProjektId = null
            sucheAktiv = false
            suchText = ""
            auswahlModusAktiv = false
            kundenDetailTab = "Projekte"
            activity.intent.removeExtra("bauplanner_start_tab")
        }
    }
    fun bauPlannerZurueck() {
        when {
            zeigeAppStartIntro -> zeigeAppStartIntro = false
            zeigeWillkommen -> zeigeWillkommen = false
            zeigeTutorial -> { zeigeTutorial = false; tutorialSchritt = 0 }
            zeigeUnternehmerSetup -> zeigeUnternehmerSetup = false
            zeigeKundenDialog -> { zeigeKundenDialog = false; kundeBearbeitenId = null }
            zeigeProjektDialog -> zeigeProjektDialog = false
            zeigeProjektBearbeitenDialog -> { zeigeProjektBearbeitenDialog = false; projektZumBearbeitenId = null }
            zeigeKalenderTerminDialog -> zeigeKalenderTerminDialog = false
            zeigeGlobalMaterialDialog -> { zeigeGlobalMaterialDialog = false; globalMaterialBearbeitenName = null }
            zeigeServiceDialog -> { zeigeServiceDialog = false; wartungNacharbeitBearbeitenId = null }
            zeigeOffeneNachweiseDialog -> zeigeOffeneNachweiseDialog = false
            zeigeSchnellNotizDialog -> { zeigeSchnellNotizDialog = false; schnellNotizBearbeitenIndex = null }
            aktuellesProjektId != null -> aktuellesProjektId = null
            aktuellerKundeId != null -> {
                aktuellerKundeId = null
                kundenDetailTab = "Projekte"
                sucheAktiv = false
                suchText = ""
            }
            aktuellerHauptTab != 0 || !zeigeStartseite -> {
                aktuellerHauptTab = 0
                zeigeStartseite = true
                sucheAktiv = false
                suchText = ""
                nurNiedrigeMaterialien = false
            }
        }
    }

    BackHandler(
        enabled = zeigeAppStartIntro || zeigeWillkommen || zeigeTutorial || zeigeUnternehmerSetup ||
                zeigeKundenDialog || zeigeProjektDialog || zeigeProjektBearbeitenDialog ||
                zeigeKalenderTerminDialog || zeigeGlobalMaterialDialog || zeigeServiceDialog ||
                zeigeOffeneNachweiseDialog || zeigeSchnellNotizDialog ||
                aktuellesProjektId != null || aktuellerKundeId != null || aktuellerHauptTab != 0 || !zeigeStartseite
    ) {
        bauPlannerZurueck()
    }

    val serviceAuftraege = remember {
        mutableStateListOf<ServiceAuftrag>().apply {
            if (gespeicherteDaten.serviceAuftraege.isNotEmpty()) {
                addAll(gespeicherteDaten.serviceAuftraege)
            }
            // Keine Beispiel-Wartung mehr automatisch anlegen.
            // Alte Demo-Einträge werden unten beim Start bereinigt.
        }
    }
    val ausgewaehlteProjekte = remember { mutableStateListOf<String>() }
    val ausgewaehlteKunden = remember { mutableStateListOf<String>() }
    val ausgewaehlteGlobalMaterialien = remember { mutableStateListOf<String>() }

    val globalerMaterialKatalog = remember {
        mutableStateListOf<GlobalMaterial>().apply {
            if (gespeicherteDaten.materialKatalog.isNotEmpty()) {
                addAll(gespeicherteDaten.materialKatalog)
            } else {
                addAll(
                    listOf(
                        GlobalMaterial("Fußleisten MDF weiß", 4.50, gruppe = "Maler"),
                        GlobalMaterial("Trockenbauwand Profil", 8.90, gruppe = "Trockenbau"),
                        GlobalMaterial("Fliesenkleber 25kg", 18.75, gruppe = "Sanitär"),
                        GlobalMaterial("Kabel NYM-J 3x1.5", 1.20, gruppe = "Elektro")
                    )
                )
            }
        }
    }

    val kunden = remember {
        mutableStateListOf<Kunde>().apply {
            if (gespeicherteDaten.kunden.isNotEmpty()) {
                addAll(gespeicherteDaten.kunden)
            }
            // Keine Demo-/Testkunden mehr automatisch anlegen.
            // Neue Installationen starten leer; echte gespeicherte Kunden bleiben erhalten.
        }
    }

    val projekte = remember {
        mutableStateListOf<BauProjekt>().apply {
            if (gespeicherteDaten.projekte.isNotEmpty()) {
                addAll(gespeicherteDaten.projekte)
            }
            // Keine Beispielprojekte mehr automatisch anlegen.
        }
    }
    val tagebuchMappen = remember {
        mutableStateMapOf<String, List<TagebuchEintrag>>().apply {
            if (gespeicherteDaten.tagebuchMappen.isNotEmpty()) putAll(gespeicherteDaten.tagebuchMappen)
        }
    }
    val termineMappen = remember {
        mutableStateMapOf<String, List<TerminEintrag>>().apply {
            if (gespeicherteDaten.termineMappen.isNotEmpty()) putAll(gespeicherteDaten.termineMappen)
        }
    }
    val materialMappen = remember {
        mutableStateMapOf<String, List<MaterialEintrag>>().apply {
            if (gespeicherteDaten.materialMappen.isNotEmpty()) putAll(gespeicherteDaten.materialMappen)
        }
    }

    val pdfSettings = remember { mutableStateOf(gespeicherteDaten.pdfSettings ?: PdfSettings()) }

    LaunchedEffect(pdfSettings.value.darkMode) {
        BauPlannerDarkMode = pdfSettings.value.darkMode
    }

    fun aktuellesKundenFotoProjekt(): BauProjekt? {
        val kunde = kunden.firstOrNull { it.id == aktuellerKundeId } ?: return null
        return projekte.firstOrNull { it.kundeName == kunde.name || it.ansprechpartner == kunde.name }
    }

    fun kundenTopFotoSpeichern(projektId: String?, uri: Uri?) {
        if (uri != null) {
            kundenFotoNeueUri = uri.toString()
            kundenFotoTopProjektId = projektId ?: aktuellesKundenFotoProjekt()?.id ?: projekte.firstOrNull { p ->
                kunden.firstOrNull { it.id == aktuellerKundeId }?.let { k -> p.kundeName == k.name || p.ansprechpartner == k.name } == true
            }?.id
            kundenFotoTyp = pdfSettings.value.standardFotoTyp
            kundenFotoOrdner = pdfSettings.value.standardFotoTyp.ifBlank { "Dokumentation" }
            kundenFotoNotiz = ""
            kundenFotoBemerkung = ""
            zeigeKundenFotoDetailsDialog = true
        }
        kundenKameraTopUri = null
        zeigeKundenFotoAuswahlDialog = false
    }

    fun kundenTopFotosDirektSpeichern(projektId: String?, uris: List<Uri>) {
        val zielId = projektId ?: aktuellesKundenFotoProjekt()?.id ?: projekte.firstOrNull { p ->
            kunden.firstOrNull { it.id == aktuellerKundeId }?.let { k -> p.kundeName == k.name || p.ansprechpartner == k.name } == true
        }?.id
        if (zielId != null && uris.isNotEmpty()) {
            val alterStand = tagebuchMappen[zielId].orEmpty()
            val neueEintraege = uris.mapIndexed { index, uri ->
                TagebuchEintrag(
                    id = "${System.currentTimeMillis()}_${index}",
                    datum = heutigesDatum(),
                    text = if (uris.size == 1) "Foto hinzugefügt" else "Foto ${index + 1} hinzugefügt",
                    hatBild = true,
                    fotoUri = uri.toString(),
                    fotoOrdner = "Dokumentation"
                )
            }
            tagebuchMappen[zielId] = alterStand + neueEintraege
        }
        kundenKameraTopUri = null
        zeigeKundenFotoAuswahlDialog = false
    }

    val kundenTopGalerieLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        if (uris.size <= 1) kundenTopFotoSpeichern(kundenFotoTopProjektId, uris.firstOrNull())
        else kundenTopFotosDirektSpeichern(kundenFotoTopProjektId, uris)
    }

    val kundenTopKameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { erfolgreich ->
        kundenTopFotoSpeichern(kundenFotoTopProjektId, if (erfolgreich) kundenKameraTopUri else null)
    }

    fun kundenTopKameraStarten() {
        val ziel = aktuellesKundenFotoProjekt()
        if (ziel == null) {
            Toast.makeText(context, "Bitte zuerst ein Projekt anlegen", Toast.LENGTH_SHORT).show()
            zeigeKundenFotoAuswahlDialog = false
            return
        }
        val uri = erstelleKameraBildUri(context)
        if (uri != null) {
            kundenFotoTopProjektId = ziel.id
            kundenKameraTopUri = uri
            kundenTopKameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Kamera konnte nicht vorbereitet werden", Toast.LENGTH_SHORT).show()
        }
    }

    fun kundenTopGalerieStarten() {
        val ziel = aktuellesKundenFotoProjekt()
        if (ziel == null) {
            Toast.makeText(context, "Bitte zuerst ein Projekt anlegen", Toast.LENGTH_SHORT).show()
            zeigeKundenFotoAuswahlDialog = false
            return
        }
        kundenFotoTopProjektId = ziel.id
        kundenTopGalerieLauncher.launch("image/*")
    }

    LaunchedEffect(zeigeTutorial, tutorialSchritt, tutorialStartTabIndex, tutorialKundenTabIndex) {
        // FIX90: Tutorial-Zustand zentral steuern, damit Bildschirm und Erklärung immer zusammenpassen.
        if (zeigeTutorial) {
            sucheAktiv = false
            suchText = ""
            auswahlModusAktiv = false
            when (tutorialSchritt) {
                0 -> {
                    // FIX84: Start-Tutorial wirklich in der sichtbaren Reihenfolge durch die Bereiche führen.
                    // Nur Schritt 1 zeigt das Dashboard, danach werden die echten Hauptbereiche geöffnet.
                    aktuellerHauptTab = tutorialStartTabIndex.coerceIn(0, 4)
                    zeigeStartseite = tutorialStartTabIndex == 0
                    aktuellerKundeId = null
                    kundenDetailTab = "Projekte"
                    aktuellesProjektId = null
                }
                1 -> {
                    aktuellerHauptTab = 0
                    zeigeStartseite = false
                    aktuellerKundeId = null
                    kundenDetailTab = "Projekte"
                    aktuellesProjektId = null
                }
                2 -> {
                    aktuellerHauptTab = 0
                    zeigeStartseite = false
                    if (aktuellerKundeId == null) aktuellerKundeId = kunden.firstOrNull { it.name.contains("Schmitt", true) }?.id ?: kunden.firstOrNull()?.id
                    kundenDetailTab = listOf("Projekte", "Wartung", "Fotos", "Historie").getOrElse(tutorialKundenTabIndex) { "Projekte" }
                    aktuellesProjektId = null
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        // FIX70: alte Demo-/Geistereinträge entfernen, damit sie nicht mehr auf der Startseite nerven.
        // Besonders: Frau Kostka / Terrassen-Reinigung und die alte Wartung Waschmaschine.
        val geisterWoerter = listOf(
            "kostka",
            "frau kostka",
            "terrassen reinigung",
            "terrassenreinigung",
            "terrassen reinigung usw",
            "fürst-ernst",
            "fuerst-ernst",
            "bückeburg",
            "bueckeburg",
            "wartung waschmaschine",
            "service: wartung waschmaschine",
            "dichtung waschmaschine"
        )
        fun istGeisterText(vararg teile: String): Boolean {
            val text = teile.joinToString(" ").lowercase()
            return geisterWoerter.any { text.contains(it) }
        }

        var wurdeBereinigt = false

        val alteServiceGroesse = serviceAuftraege.size
        serviceAuftraege.removeAll { auftrag ->
            istGeisterText(
                auftrag.kundeName,
                auftrag.titel,
                auftrag.beschreibung,
                auftrag.adresse,
                auftrag.notiz,
                auftrag.materialName,
                auftrag.materialListe
            )
        }
        if (serviceAuftraege.size != alteServiceGroesse) wurdeBereinigt = true

        projekte.indices.forEach { index ->
            val projekt = projekte[index]
            if (istGeisterText(
                    projekt.wiedervorlageTitel,
                    projekt.wiedervorlageNotiz,
                    projekt.wiedervorlageMaterial,
                    projekt.wiedervorlageProblem,
                    projekt.wiedervorlageStandort,
                    projekt.wiedervorlageGegebenheiten
                )
            ) {
                projekte[index] = projekt.ohneWartungsOderNacharbeitsVerknuepfung()
                wurdeBereinigt = true
            }
        }

        termineMappen.keys.toList().forEach { projektId ->
            val projektNochVorhanden = projekte.any { it.id == projektId }
            val vorher = termineMappen[projektId].orEmpty()
            val nachher = if (!projektNochVorhanden) emptyList() else vorher.filterNot { termin ->
                istGeisterText(termin.gewerk, termin.notizen, termin.datum)
            }
            if (nachher.size != vorher.size) {
                termineMappen[projektId] = nachher
                wurdeBereinigt = true
            }
            if (nachher.isEmpty() && !projektNochVorhanden) {
                termineMappen.remove(projektId)
            }
        }

        if (wurdeBereinigt) {
            speichereBauPlannerDaten(
                context = context,
                kunden = kunden,
                projekte = projekte,
                materialKatalog = globalerMaterialKatalog,
                serviceAuftraege = serviceAuftraege,
                tagebuchMappen = tagebuchMappen,
                termineMappen = termineMappen,
                materialMappen = materialMappen,
                pdfSettings = pdfSettings.value
            )
        }

        datenGeladen = true
    }

    LaunchedEffect(
        kunden.toList(),
        projekte.toList(),
        globalerMaterialKatalog.toList(),
        serviceAuftraege.toList(),
        tagebuchMappen.toMap(),
        termineMappen.toMap(),
        materialMappen.toMap(),
        pdfSettings.value
    ) {
        if (datenGeladen) {
            speichereBauPlannerDaten(
                context = context,
                kunden = kunden,
                projekte = projekte,
                materialKatalog = globalerMaterialKatalog,
                serviceAuftraege = serviceAuftraege,
                tagebuchMappen = tagebuchMappen,
                termineMappen = termineMappen,
                materialMappen = materialMappen,
                pdfSettings = pdfSettings.value
            )
        }
    }

    LaunchedEffect(termineMappen.toMap()) {
        termineMappen.keys.toList().forEach { projektId ->
            val bereinigt = termineMappen[projektId].orEmpty().filterNot { istMehrAlsFuenfTageVergangen(it.datum) }
            termineMappen[projektId] = bereinigt
        }
    }

    // FIX42: Wartungen/Nacharbeiten dürfen nicht automatisch deaktiviert werden.
    // Vorher wurde bei fälligem Datum `wiedervorlageAktiv = false` gesetzt. Dadurch sah es so aus,
    // als könnten Wartungen nicht erstellt werden, weil sie direkt wieder aus den Listen verschwanden.
    // Fällige Wartungen bleiben jetzt aktiv und werden über Datum/Status angezeigt.

    if (aktuellesProjektId != null) {
        val pId = aktuellesProjektId!!
        val projektIndex = projekte.indexOfFirst { it.id == pId }
        if (projektIndex == -1) {
            aktuellesProjektId = null
            Toast.makeText(context, "Projekt wurde nicht gefunden", Toast.LENGTH_SHORT).show()
            return
        }
        val projekt = projekte[projektIndex]

        val tList = remember(pId) { mutableStateListOf<TagebuchEintrag>().apply { addAll(tagebuchMappen[pId] ?: emptyList()) } }
        val termList = remember(pId) { mutableStateListOf<TerminEintrag>().apply { addAll(termineMappen[pId] ?: emptyList()) } }
        val mList = remember(pId) { mutableStateListOf<MaterialEintrag>().apply { addAll(materialMappen[pId] ?: emptyList()) } }

        ProjektDetailScreen(
            projekt = projekt,
            tagebuchEintraege = tList,
            termine = termList,
            materialien = mList,
            globalerKatalog = globalerMaterialKatalog,
            pdfSettings = pdfSettings.value,
            initialTab = projektStartTab,
            tutorialAktiv = zeigeTutorial && tutorialSchritt == 3,
            onTutorialFertig = {
                tagebuchMappen[pId] = tList
                termineMappen[pId] = termList
                materialMappen[pId] = mList
                tutorialPrefs.edit().putBoolean("tutorial_erledigt", true).apply()
                zeigeTutorial = false
                tutorialSchritt = 0
                aktuellesProjektId = null
                aktuellerKundeId = null
                aktuellerHauptTab = 0
                kundenDetailTab = "Projekte"
                zeigeUnternehmerSetup = true
            },
            onProjektUpdate = { neu -> projekte[projektIndex] = neu },
            onTermineChanged = { neueTermine -> termineMappen[pId] = neueTermine },
            onMaterialienChanged = { neuesMaterial -> materialMappen[pId] = neuesMaterial },
            onProjektDelete = { zuLoeschen ->
                projekte.removeAll { it.id == zuLoeschen.id }
                tagebuchMappen.remove(zuLoeschen.id)
                termineMappen.remove(zuLoeschen.id)
                materialMappen.remove(zuLoeschen.id)
                aktuellesProjektId = null
                Toast.makeText(context, "Projekt gelöscht", Toast.LENGTH_SHORT).show()
            },
            onBack = {
                tagebuchMappen[pId] = tList
                termineMappen[pId] = termList
                materialMappen[pId] = mList
                aktuellesProjektId = null
            },
            bottomTab = aktuellerHauptTab,
            kundenAnzahl = kunden.size,
            kalenderAnzahl = termineMappen.values.sumOf { it.size },
            materialAnzahl = globalerMaterialKatalog.size,
            serviceAnzahl = serviceAuftraege.size,
            archivAnzahl = projekte.count { it.istArchiviert } + kunden.count { it.istArchiviert },
            onBottomTabClick = { sichtTab ->
                tagebuchMappen[pId] = tList
                termineMappen[pId] = termList
                materialMappen[pId] = mList
                aktuellesProjektId = null
                when (sichtTab) {
                    0 -> { aktuellerHauptTab = 0; zeigeStartseite = true }
                    1 -> { aktuellerHauptTab = 0; zeigeStartseite = false }
                    2 -> { aktuellerHauptTab = 1; zeigeStartseite = false }
                    3 -> { aktuellerHauptTab = 3; zeigeStartseite = false }
                    4 -> { aktuellerHauptTab = 2; zeigeStartseite = false }
                    5 -> { aktuellerHauptTab = 4; zeigeStartseite = false }
                }
                aktuellerKundeId = null
                sucheAktiv = false
                suchText = ""
                kundenDetailTab = "Projekte"
                auswahlModusAktiv = false
                ausgewaehlteKunden.clear()
                ausgewaehlteProjekte.clear()
                ausgewaehlteGlobalMaterialien.clear()
            }
        )
        return
    }

    val heutigeTerminHinweise = ermittleHeutigeTerminHinweise(projekte, termineMappen)
    val hatTerminHeute = heutigeTerminHinweise.isNotEmpty()

    LaunchedEffect(heutigeTerminHinweise.joinToString("|"), pdfSettings.value.benachrichtigungenAktiv, pdfSettings.value.appStartTerminHinweis) {
        if (pdfSettings.value.benachrichtigungenAktiv && pdfSettings.value.appStartTerminHinweis) {
            sendeHeuteTerminBenachrichtigung(context, heutigeTerminHinweise)
        }
    }

    Scaffold(
        modifier = Modifier.pointerInput(aktuellerHauptTab, zeigeStartseite, aktuellerKundeId) {
            var edgeStartX = 0f
            var edgeDragX = 0f
            var edgeDragY = 0f
            detectDragGestures(
                onDragStart = { pos ->
                    edgeStartX = pos.x
                    edgeDragX = 0f
                    edgeDragY = 0f
                },
                onDragEnd = {
                    val vonLinkemRand = edgeStartX < 72.dp.toPx()
                    val klarNachRechts = edgeDragX > 45f && edgeDragX > abs(edgeDragY) * 1.0f
                    if (vonLinkemRand && klarNachRechts) {
                        when {
                            aktuellerKundeId != null -> {
                                aktuellerKundeId = null
                                kundenDetailTab = "Projekte"
                                sucheAktiv = false
                                suchText = ""
                            }
                            aktuellerHauptTab != 0 || !zeigeStartseite -> {
                                aktuellerHauptTab = 0
                                zeigeStartseite = true
                                sucheAktiv = false
                                suchText = ""
                                nurNiedrigeMaterialien = false
                            }
                        }
                    } else {
                        val sichtbar = when {
                            aktuellerHauptTab == 0 && zeigeStartseite -> 0
                            aktuellerHauptTab == 0 && !zeigeStartseite -> 1
                            aktuellerHauptTab == 1 -> 2
                            aktuellerHauptTab == 3 -> 3
                            aktuellerHauptTab == 2 -> 4
                            aktuellerHauptTab == 4 -> 5
                            else -> 0
                        }
                        val klarHorizontal = abs(edgeDragX) > 55f && abs(edgeDragX) > abs(edgeDragY) * 1.08f
                        if (klarHorizontal && aktuellerKundeId == null) {
                            val ziel = (sichtbar + if (edgeDragX < 0f) 1 else -1).coerceIn(0, 5)
                            when (ziel) {
                                0 -> { aktuellerHauptTab = 0; zeigeStartseite = true }
                                1 -> { aktuellerHauptTab = 0; zeigeStartseite = false }
                                2 -> { aktuellerHauptTab = 1; zeigeStartseite = false }
                                3 -> { aktuellerHauptTab = 3; zeigeStartseite = false }
                                4 -> { aktuellerHauptTab = 2; zeigeStartseite = false; nurNiedrigeMaterialien = false }
                                5 -> { aktuellerHauptTab = 4; zeigeStartseite = false }
                            }
                            sucheAktiv = false
                            suchText = ""
                        }
                    }
                    edgeDragX = 0f
                    edgeDragY = 0f
                },
                onDragCancel = {
                    edgeDragX = 0f
                    edgeDragY = 0f
                },
                onDrag = { change, dragAmount ->
                    edgeDragX += dragAmount.x
                    edgeDragY += dragAmount.y
                    if (edgeStartX < 72.dp.toPx() && edgeDragX > 8f && edgeDragX > abs(edgeDragY) * 1.0f) {
                        change.consume()
                    } else if (abs(edgeDragX) > 12f && abs(edgeDragX) > abs(edgeDragY) * 1.08f) {
                        change.consume()
                    }
                }
            )
        },
        topBar = {
            if (false) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (aktuellerHauptTab == 0 && aktuellerKundeId == null) {
                                HelmetLogo(
                                    modifier = Modifier.size(48.dp),
                                    zeigeTagesSpruch = zeigeStartSprechblase && !zeigeAppStartIntro,
                                    onTagesSpruchFertig = { zeigeStartSprechblase = false }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(BauCard, RoundedCornerShape(14.dp))
                                        .clickable {
                                            aktuellerHauptTab = 0
                                            aktuellerKundeId = null
                                            sucheAktiv = false
                                            suchText = ""
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("←", color = BauTextDark, fontSize = 20.sp)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                when {
                                    aktuellerHauptTab == 1 -> "Kalender"
                                    aktuellerHauptTab == 2 -> "Material"
                                    aktuellerHauptTab == 3 -> "Wartung"
                                    aktuellerHauptTab == 4 -> "Einstellungen"
                                    aktuellerKundeId != null -> kunden.firstOrNull { it.id == aktuellerKundeId }?.name ?: "Kunde"
                                    else -> "BauPlanner"
                                },
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        if (auswahlModusAktiv) {
                            val anzahl = when {
                                aktuellerHauptTab == 0 && aktuellerKundeId == null -> ausgewaehlteKunden.size
                                aktuellerHauptTab == 2 -> ausgewaehlteGlobalMaterialien.size
                                else -> ausgewaehlteProjekte.size
                            }

                            if (anzahl == 1) {
                                IconTextButton("✎") {
                                    when {
                                        aktuellerHauptTab == 0 && aktuellerKundeId == null -> {
                                            kundeBearbeitenId = ausgewaehlteKunden.firstOrNull()
                                            zeigeKundenDialog = true
                                        }
                                        aktuellerHauptTab == 2 -> {
                                            globalMaterialBearbeitenName = ausgewaehlteGlobalMaterialien.firstOrNull()
                                            zeigeGlobalMaterialDialog = true
                                        }
                                        aktuellerHauptTab == 0 && aktuellerKundeId != null && kundenDetailTab == "Wartung" -> {
                                            wartungNacharbeitBearbeitenId = ausgewaehlteProjekte.firstOrNull()
                                            zeigeKundenWartungDialog = true
                                        }
                                        else -> {
                                            projektZumBearbeitenId = ausgewaehlteProjekte.firstOrNull()
                                            zeigeProjektBearbeitenDialog = true
                                        }
                                    }
                                    ausgewaehlteKunden.clear()
                                    ausgewaehlteProjekte.clear()
                                    ausgewaehlteGlobalMaterialien.clear()
                                    auswahlModusAktiv = false
                                }
                            }

                            IconTextButton("📦") {
                                if (aktuellerHauptTab == 2) {
                                    Toast.makeText(context, "Material kann nicht archiviert werden · bitte löschen nutzen", Toast.LENGTH_SHORT).show()
                                } else if (aktuellerHauptTab == 0 && aktuellerKundeId == null) {
                                    ausgewaehlteKunden.forEach { id ->
                                        val idx = kunden.indexOfFirst { it.id == id }
                                        if (idx != -1) kunden[idx] = kunden[idx].copy(istArchiviert = true)
                                    }
                                    ausgewaehlteKunden.clear()
                                } else if (aktuellerHauptTab == 0 && aktuellerKundeId != null && kundenDetailTab == "Wartung") {
                                    ausgewaehlteProjekte.forEach { id ->
                                        val idx = projekte.indexOfFirst { it.id == id }
                                        if (idx != -1) {
                                            val p = projekte[idx]
                                            projekte[idx] = p.copy(
                                                istServiceProjekt = false,
                                                wiedervorlageAktiv = false,
                                                wiedervorlageDatum = "",
                                                wiedervorlageUhrzeit = "",
                                                wiedervorlageNotiz = "",
                                                wiedervorlageFotoUri = ""
                                            )
                                        }
                                    }
                                    ausgewaehlteProjekte.clear()
                                    Toast.makeText(context, "Verknüpfungen entfernt", Toast.LENGTH_SHORT).show()
                                } else {
                                    ausgewaehlteProjekte.forEach { id ->
                                        val idx = projekte.indexOfFirst { it.id == id }
                                        if (idx != -1) projekte[idx] = projekte[idx].copy(status = "Abgeschlossen", istErledigt = true, istArchiviert = true)
                                    }
                                    ausgewaehlteProjekte.clear()
                                }
                                auswahlModusAktiv = false
                            }

                            IconTextButton("🗑") {
                                if (aktuellerHauptTab == 2) {
                                    globalerMaterialKatalog.removeAll { ausgewaehlteGlobalMaterialien.contains(it.name) }
                                    ausgewaehlteGlobalMaterialien.clear()
                                    Toast.makeText(context, "Material gelöscht", Toast.LENGTH_SHORT).show()
                                } else if (aktuellerHauptTab == 0 && aktuellerKundeId == null) {
                                    kunden.removeAll { ausgewaehlteKunden.contains(it.id) }
                                    ausgewaehlteKunden.clear()
                                } else if (aktuellerHauptTab == 0 && aktuellerKundeId != null && kundenDetailTab == "Wartung") {
                                    ausgewaehlteProjekte.forEach { id ->
                                        val idx = projekte.indexOfFirst { it.id == id }
                                        if (idx != -1) {
                                            val p = projekte[idx]
                                            projekte[idx] = p.copy(
                                                istServiceProjekt = false,
                                                wiedervorlageAktiv = false,
                                                wiedervorlageDatum = "",
                                                wiedervorlageUhrzeit = "",
                                                wiedervorlageNotiz = "",
                                                wiedervorlageFotoUri = ""
                                            )
                                        }
                                    }
                                    ausgewaehlteProjekte.clear()
                                    Toast.makeText(context, "Verknüpfungen gelöscht", Toast.LENGTH_SHORT).show()
                                } else {
                                    projekte.removeAll { ausgewaehlteProjekte.contains(it.id) }
                                    ausgewaehlteProjekte.clear()
                                }
                                auswahlModusAktiv = false
                            }

                            IconTextButton("✕") {
                                ausgewaehlteKunden.clear()
                                ausgewaehlteProjekte.clear()
                                ausgewaehlteGlobalMaterialien.clear()
                                auswahlModusAktiv = false
                            }
                        } else {
                            // FIX74: Obere Plus-Buttons entfernt. Hinzufügen läuft einheitlich über den Floating-Button unten rechts.
                        }
                        Spacer(Modifier.width(12.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BauBackground)
                )
            }
        },
        floatingActionButton = {
            val plusText = when {
                aktuellerHauptTab == 1 -> "+ Termin"
                aktuellerHauptTab == 2 -> "+ Material"
                aktuellerHauptTab == 3 -> "+ Wartung"
                aktuellerHauptTab == 0 && aktuellerKundeId == null && !zeigeStartseite -> "+ Kunde"
                aktuellerHauptTab == 0 && aktuellerKundeId != null && kundenDetailTab == "Wartung" -> "+ Wartung"
                aktuellerHauptTab == 0 && aktuellerKundeId != null && kundenDetailTab == "Fotos" -> "+ Foto"
                aktuellerHauptTab == 0 && aktuellerKundeId != null -> "+ Projekt"
                else -> ""
            }
            if (plusText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .shadow(6.dp, RoundedCornerShape(22.dp))
                        .background(PrimaryOrange, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            auswahlModusAktiv = false
                            ausgewaehlteKunden.clear()
                            ausgewaehlteProjekte.clear()
                            ausgewaehlteGlobalMaterialien.clear()
                            when {
                                aktuellerHauptTab == 1 -> {
                                    zeigeKalenderTerminDialog = true
                                }
                                aktuellerHauptTab == 2 -> {
                                    globalMaterialBearbeitenName = null
                                    nurNiedrigeMaterialien = false
                                    sucheAktiv = false
                                    suchText = ""
                                    zeigeGlobalMaterialDialog = true
                                }
                                aktuellerHauptTab == 3 -> {
                                    wartungNacharbeitBearbeitenId = null
                                    zeigeKundenWartungDialog = true
                                }
                                aktuellerHauptTab == 0 && aktuellerKundeId == null && !zeigeStartseite -> {
                                    kundeBearbeitenId = null
                                    zeigeKundenDialog = true
                                }
                                aktuellerHauptTab == 0 && aktuellerKundeId != null && kundenDetailTab == "Wartung" -> {
                                    wartungNacharbeitBearbeitenId = null
                                    zeigeKundenWartungDialog = true
                                }
                                aktuellerHauptTab == 0 && aktuellerKundeId != null && kundenDetailTab == "Fotos" -> {
                                    zeigeKundenFotoAuswahlDialog = true
                                }
                                aktuellerHauptTab == 0 && aktuellerKundeId != null -> {
                                    projektZumBearbeitenId = null
                                    zeigeProjektDialog = true
                                }
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(plusText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        },
        bottomBar = {
            BauBottomBar(
                aktuellerTab = aktuellerHauptTab,
                zeigeStartseite = zeigeStartseite,
                kundenAnzahl = kunden.size,
                kalenderAnzahl = termineMappen.values.sumOf { it.size },
                materialAnzahl = globalerMaterialKatalog.size,
                serviceAnzahl = serviceAuftraege.size,
                archivAnzahl = projekte.count { it.istArchiviert } + kunden.count { it.istArchiviert },
                hatTerminHeute = false,
                onTab = { sichtTab ->
                    when (sichtTab) {
                        0 -> { aktuellerHauptTab = 0; zeigeStartseite = true }
                        1 -> { aktuellerHauptTab = 0; zeigeStartseite = false }
                        2 -> { aktuellerHauptTab = 1; zeigeStartseite = false }
                        3 -> { aktuellerHauptTab = 3; zeigeStartseite = false }
                        4 -> { aktuellerHauptTab = 2; zeigeStartseite = false }
                        5 -> { aktuellerHauptTab = 4; zeigeStartseite = false }
                    }
                    aktuellerKundeId = null
                    aktuellesProjektId = null
                    kundenDetailTab = "Projekte"
                    sucheAktiv = false
                    suchText = ""
                    nurNiedrigeMaterialien = false
                    auswahlModusAktiv = false
                    ausgewaehlteKunden.clear()
                    ausgewaehlteProjekte.clear()
                    ausgewaehlteGlobalMaterialien.clear()
                }
            )
        },
        containerColor = BauBackground
    ) { padding ->

        when (aktuellerHauptTab) {
            0 -> {
                if (zeigeStartseite && aktuellerKundeId == null) {
                    BpMockDashboardScreen(
                        modifier = Modifier.padding(padding),
                        kunden = kunden,
                        projekte = projekte,
                        materialien = globalerMaterialKatalog,
                        heutigeTermine = heutigeTerminHinweise,
                        offeneNachweise = projekte.count { !it.istArchiviert && !it.istErledigt },
                        offeneNachweisProjekte = projekte.filter { !it.istArchiviert && !it.istErledigt },
                        schnellNotizen = schnellNotizen,
                        onSchnellNotiz = { zeigeSchnellNotizDialog = true },
                        onNotizDelete = { index ->
                            if (index in schnellNotizen.indices) {
                                schnellNotizen.removeAt(index)
                                speichereSchnellNotizen()
                            }
                        },
                        onNotizEdit = { index ->
                            if (index in schnellNotizen.indices) {
                                schnellNotizBearbeitenIndex = index
                                zeigeSchnellNotizDialog = true
                            }
                        },
                        onKundenClick = { zeigeStartseite = false },
                        onTermineClick = { aktuellerHauptTab = 1; zeigeStartseite = false },
                        onWartungenClick = { aktuellerHauptTab = 3; zeigeStartseite = false },
                        onWartungProjektClick = { projekt -> nacharbeitDetailProjekt = projekt },
                        onNachweiseClick = { zeigeOffeneNachweiseDialog = true },
                        onNachweisProjektClick = { projekt ->
                            aktuellerKundeId = kunden.firstOrNull { it.name == projekt.kundeName || it.name == projekt.ansprechpartner }?.id ?: kunden.firstOrNull { it.name == projekt.kundeName }?.id
                            aktuellesProjektId = projekt.id
                            projektStartTab = "Nachweis"
                            zeigeStartseite = false
                        },
                        onNachweisDelete = { projekt ->
                            val idx = projekte.indexOfFirst { it.id == projekt.id }
                            if (idx != -1) {
                                projekte[idx] = projekt.copy(istErledigt = true)
                                Toast.makeText(context, "Nachweis entfernt", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onMaterialClick = {
                            aktuellerHauptTab = 2
                            zeigeStartseite = false
                            materialUnterTab = "Materialien"
                            sucheAktiv = false
                            suchText = ""
                            nurNiedrigeMaterialien = true
                        },
                        zeigeTagesSpruch = zeigeStartSprechblase && !zeigeAppStartIntro,
                        onTagesSpruchFertig = { zeigeStartSprechblase = false }
                    )
                } else if (aktuellerKundeId == null) {
                    KundenStartseite(
                        modifier = Modifier.padding(padding),
                        kunden = kunden,
                        projekte = projekte,
                        benutzerName = pdfSettings.value.firmenName.ifBlank { "BauPlanner" },
                        heutigeTermine = heutigeTerminHinweise,
                        onHeuteTerminClick = { aktuellerHauptTab = 1; zeigeStartseite = false },
                        sucheAktiv = sucheAktiv,
                        suchText = suchText,
                        onSuchText = { suchText = it },
                        onSucheSchliessen = { sucheAktiv = false; suchText = "" },
                        bearbeitungsModus = auswahlModusAktiv,
                        ausgewaehlteKunden = ausgewaehlteKunden,
                        onKundeLongClick = { k ->
                            // Langdruck auf Kundenkarte öffnet wieder direkt die Kunden-/Visitenkarten-Bearbeitung
                            kundeBearbeitenId = k.id
                            zeigeKundenDialog = true
                        },
                        onKundeClick = { k ->
                            val idx = kunden.indexOfFirst { it.id == k.id }
                            if (idx != -1) kunden[idx] = k.copy(zuletztGeoeffnet = System.currentTimeMillis())
                            aktuellerKundeId = k.id
                            zeigeStartseite = false
                            kundenDetailTab = "Projekte"
                            if (zeigeTutorial && tutorialSchritt == 1) {
                                tutorialKundenTabIndex = 0
                                tutorialSchritt = 2
                            }
                        },
                        onKundeEdit = {
                            kundeBearbeitenId = it.id
                            zeigeKundenDialog = true
                        },
                        onKundeFavorit = { k ->
                            val idx = kunden.indexOfFirst { it.id == k.id }
                            if (idx != -1) kunden[idx] = k.copy(istFavorit = !k.istFavorit, zuletztGeoeffnet = System.currentTimeMillis())
                        },
                        onKundeArchiv = { k ->
                            val idx = kunden.indexOfFirst { it.id == k.id }
                            if (idx != -1) kunden[idx] = k.copy(istArchiviert = true)
                            Toast.makeText(context, "Kunde archiviert", Toast.LENGTH_SHORT).show()
                        },
                        onKundeDelete = { k ->
                            val projektIds = projekte.filter { it.kundeName == k.name || it.ansprechpartner == k.name }.map { it.id }
                            kunden.removeAll { it.id == k.id }
                            projekte.removeAll { projektIds.contains(it.id) }
                            projektIds.forEach { id ->
                                tagebuchMappen.remove(id)
                                termineMappen.remove(id)
                                materialMappen.remove(id)
                            }
                            Toast.makeText(context, "Kunde gelöscht", Toast.LENGTH_SHORT).show()
                        },
                        onAddKunde = {
                            kundeBearbeitenId = null
                            zeigeKundenDialog = true
                        },
                        tutorialHighlightKundeName = if (zeigeTutorial && tutorialSchritt == 1) (kunden.firstOrNull { it.name.contains("Schmitt", true) } ?: kunden.firstOrNull())?.name else null
                    )
                } else {
                    val kunde = kunden.firstOrNull { it.id == aktuellerKundeId }
                    if (kunde != null) {
                        val kundenAlleProjekte = projekte.filter { it.kundeName == kunde.name || it.ansprechpartner == kunde.name }
                        KundenDetailSeite(
                            modifier = Modifier.padding(padding),
                            kunde = kunde,
                            projekte = kundenAlleProjekte,
                            tagebuchMappen = tagebuchMappen,
                            materialMappen = materialMappen,
                            aktuellerTab = kundenDetailTab,
                            statusFilter = statusFilter,
                            sucheAktiv = sucheAktiv,
                            suchText = suchText,
                            auswahlModusAktiv = auswahlModusAktiv,
                            ausgewaehlteProjekte = ausgewaehlteProjekte,
                            onTab = { kundenDetailTab = it },
                            onSuchText = { suchText = it },
                            onSucheSchliessen = { sucheAktiv = false; suchText = "" },
                            onStatusFilter = { statusFilter = it },
                            onProjektClick = {
                                aktuellesProjektId = it.id
                                projektStartTab = "Infos"
                                if (zeigeTutorial && tutorialSchritt == 2) {
                                    tutorialSchritt = 3
                                }
                            },
                            onProjektNachweisClick = {
                                aktuellesProjektId = it.id
                                projektStartTab = "Nachweis"
                            },
                            onProjektLongClick = { projekt ->
                                projektZumBearbeitenId = projekt.id
                                zeigeProjektBearbeitenDialog = true
                            },
                            onWartungEdit = {
                                wartungNacharbeitBearbeitenId = it.id
                                zeigeKundenWartungDialog = true
                            },
                            onWartungDelete = { projekt ->
                                val idx = projekte.indexOfFirst { it.id == projekt.id }
                                if (idx != -1) {
                                    projekte[idx] = projekt.ohneWartungsOderNacharbeitsVerknuepfung()
                                    Toast.makeText(context, "Verknüpfung gelöscht", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onProjektEdit = {
                                projektZumBearbeitenId = it.id
                                zeigeProjektBearbeitenDialog = true
                            },
                            onProjektArchiv = { projekt ->
                                val idx = projekte.indexOfFirst { it.id == projekt.id }
                                if (idx != -1) {
                                    projekte[idx] = projekt.copy(status = "Abgeschlossen", istErledigt = true, istArchiviert = true)
                                    Toast.makeText(context, "Projekt archiviert", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onProjektDelete = { projekt ->
                                projekte.removeAll { it.id == projekt.id }
                                Toast.makeText(context, "Projekt gelöscht", Toast.LENGTH_SHORT).show()
                            },
                            onErledigt = { projekt ->
                                val idx = projekte.indexOfFirst { it.id == projekt.id }
                                if (idx != -1) {
                                    projekte[idx] = projekt.copy(status = "Abgeschlossen", istErledigt = true, istArchiviert = true)
                                    Toast.makeText(context, "Auftrag abgeschlossen und archiviert", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onAddProjekt = {
                                projektZumBearbeitenId = null
                                zeigeProjektDialog = true
                            },
                            onAddWartung = {
                                wartungNacharbeitBearbeitenId = null
                                zeigeKundenWartungDialog = true
                            },
                            onAddFoto = {
                                zeigeKundenFotoAuswahlDialog = true
                            },
                            onKundeUpdate = { neu ->
                                val idx = kunden.indexOfFirst { it.id == neu.id }
                                if (idx != -1) kunden[idx] = neu
                            },
                            onKundeEdit = { k ->
                                kundeBearbeitenId = k.id
                                zeigeKundenDialog = true
                            }
                        )
                    }
                }
            }

            1 -> Column(
                modifier = Modifier.padding(padding).fillMaxSize().background(BpBg)
            ) {
                Box(Modifier.fillMaxWidth().zIndex(100f).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    BauPlannerPageHeader(title = "Terminkalender", buttonText = "+  Termin") {
                        auswahlModusAktiv = false
                        ausgewaehlteKunden.clear()
                        ausgewaehlteProjekte.clear()
                        ausgewaehlteGlobalMaterialien.clear()
                        zeigeKalenderTerminDialog = true
                    }
                }
                KalenderSeite(
                    modifier = Modifier.fillMaxSize(),
                    termine = erstelleKalenderTermine(projekte, termineMappen),
                    bearbeitungsModus = auswahlModusAktiv,
                    onTerminDelete = { termin ->
                        val alteListe = termineMappen[termin.projektId] ?: emptyList()
                        val neueListe = alteListe.filter { it.id != termin.id }
                        termineMappen[termin.projektId] = neueListe
                        val pIdx = projekte.indexOfFirst { it.id == termin.projektId }
                        if (pIdx != -1) {
                            val naechsterOffenerTermin = neueListe.firstOrNull { !it.erledigt }
                            projekte[pIdx] = projekte[pIdx].copy(naechsterTermin = naechsterOffenerTermin?.datum ?: "")
                        }
                        Toast.makeText(context, "Termin gelöscht", Toast.LENGTH_SHORT).show()
                    },
                    onTerminErledigt = { termin ->
                        val alteListe = termineMappen[termin.projektId] ?: emptyList()
                        val wirdErledigt = !termin.erledigt
                        termineMappen[termin.projektId] = alteListe.map {
                            if (it.id == termin.id) it.copy(erledigt = wirdErledigt) else it
                        }

                        if (wirdErledigt) {
                            val pIdx = projekte.indexOfFirst { it.id == termin.projektId }
                            if (pIdx != -1 && projekte[pIdx].naechsterTermin.contains(termin.datum)) {
                                projekte[pIdx] = projekte[pIdx].copy(naechsterTermin = "")
                            }
                        }

                        Toast.makeText(context, if (wirdErledigt) "Termin erledigt" else "Termin wieder offen", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            2 -> Column(
                modifier = Modifier.padding(padding).fillMaxSize().background(BpBg)
            ) {
                Box(Modifier.fillMaxWidth().zIndex(100f).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    BauPlannerPageHeader(title = "Materialverwaltung", buttonText = "+  Material") {
                        auswahlModusAktiv = false
                        ausgewaehlteKunden.clear()
                        ausgewaehlteProjekte.clear()
                        ausgewaehlteGlobalMaterialien.clear()
                        globalMaterialBearbeitenName = null
                        nurNiedrigeMaterialien = false
                        sucheAktiv = false
                        suchText = ""
                        zeigeGlobalMaterialDialog = true
                    }
                }
                MaterialBereichSeite(
                    modifier = Modifier.fillMaxSize(),
                    materialUnterTab = materialUnterTab,
                    onMaterialUnterTab = { materialUnterTab = it },
                    materialien = globalerMaterialKatalog,
                    nurNiedrigeMaterialien = nurNiedrigeMaterialien,
                    onNurNiedrigeMaterialien = { nurNiedrigeMaterialien = it },
                    sucheAktiv = sucheAktiv,
                    suchText = suchText,
                    bearbeitungsModus = auswahlModusAktiv,
                    ausgewaehlteMaterialien = ausgewaehlteGlobalMaterialien,
                    onMaterialLongClick = { material ->
                        auswahlModusAktiv = true
                        if (!ausgewaehlteGlobalMaterialien.contains(material.name)) ausgewaehlteGlobalMaterialien.add(material.name)
                    },
                    onSuchText = { suchText = it },
                    onSucheSchliessen = { sucheAktiv = false; suchText = "" },
                    onEdit = { material ->
                        if (auswahlModusAktiv || ausgewaehlteGlobalMaterialien.isNotEmpty()) {
                            if (ausgewaehlteGlobalMaterialien.contains(material.name)) ausgewaehlteGlobalMaterialien.remove(material.name) else ausgewaehlteGlobalMaterialien.add(material.name)
                            auswahlModusAktiv = ausgewaehlteGlobalMaterialien.isNotEmpty()
                        } else {
                            globalMaterialBearbeitenName = material.name
                            zeigeGlobalMaterialDialog = true
                        }
                    },
                    onDelete = { material ->
                        globalerMaterialKatalog.removeAll { it.name == material.name }
                        Toast.makeText(context, "Material gelöscht", Toast.LENGTH_SHORT).show()
                    },
                    onDeleteAuswahl = {
                        globalerMaterialKatalog.removeAll { ausgewaehlteGlobalMaterialien.contains(it.name) }
                        ausgewaehlteGlobalMaterialien.clear()
                        auswahlModusAktiv = false
                        Toast.makeText(context, "Ausgewählte Materialien gelöscht", Toast.LENGTH_SHORT).show()
                    },
                    onFotoAktion = { material ->
                        globalMaterialFotoAktionName = material.name
                        zeigeGlobalMaterialFotoAktion = true
                    }
                )
            }

            3 -> Column(
                modifier = Modifier.padding(padding).fillMaxSize().background(BpBg)
            ) {
                Box(Modifier.fillMaxWidth().zIndex(100f).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    BauPlannerPageHeader(title = "Wartung & Nacharbeit", buttonText = "+  Eintrag") {
                        auswahlModusAktiv = false
                        ausgewaehlteKunden.clear()
                        ausgewaehlteProjekte.clear()
                        ausgewaehlteGlobalMaterialien.clear()
                        wartungNacharbeitBearbeitenId = null
                        zeigeKundenWartungDialog = true
                    }
                }
                ServiceSeite(
                    modifier = Modifier.fillMaxSize(),
                    serviceAuftraege = serviceAuftraege,
                    wartungProjekte = projekte.filter { it.wiedervorlageAktiv && it.istServiceProjekt },
                    nacharbeitProjekte = projekte.filter { it.wiedervorlageAktiv && !it.istServiceProjekt },
                    onServiceClick = { serviceAuswahl = it },
                    onServiceEdit = { serviceAuswahl = it; zeigeServiceDialog = true },
                    onServiceDelete = { s -> serviceAuftraege.removeAll { it.id == s.id } },
                    onNacharbeitClick = { projekt ->
                        nacharbeitDetailProjekt = projekt
                    },
                    onNacharbeitEdit = { projekt ->
                        wartungNacharbeitBearbeitenId = projekt.id
                        zeigeKundenWartungDialog = true
                    },
                    onNacharbeitDelete = { projekt ->
                        val idx = projekte.indexOfFirst { it.id == projekt.id }
                        if (idx != -1) {
                            projekte[idx] = projekt.ohneWartungsOderNacharbeitsVerknuepfung()
                        }
                    },
                    onInProjektBuchen = { service ->
                        val neuesProjekt = service.toProjekt()
                        projekte.add(neuesProjekt)
                        tagebuchMappen[neuesProjekt.id] = listOf(
                            TagebuchEintrag(
                                id = System.currentTimeMillis().toString(),
                                datum = heutigesDatum(),
                                text = "Serviceauftrag gestartet:\n${service.beschreibung}\n\nNotiz: ${service.notiz}"
                            )
                        )
                        if (service.materialName.isNotBlank()) {
                            materialMappen[neuesProjekt.id] = listOf(
                                MaterialEintrag(
                                    id = System.currentTimeMillis().toString(),
                                    name = service.materialName,
                                    menge = service.materialMenge,
                                    preisNetto = 0.0
                                )
                            )
                        }
                        termineMappen[neuesProjekt.id] = listOf(
                            TerminEintrag(
                                id = System.currentTimeMillis().toString(),
                                gewerk = service.titel,
                                datum = heutigesDatum(),
                                notizen = "Service gebucht"
                            )
                        )
                        aktuellesProjektId = neuesProjekt.id
                        serviceAuswahl = null
                    }
                )
            }

            4 -> EinstellungenScreen(
                modifier = Modifier.padding(padding),
                pdfSettings = pdfSettings.value,
                archivierteProjekte = projekte.filter { it.istArchiviert },
                archivierteKunden = kunden.filter { it.istArchiviert },
                onProjektWiederherstellen = { projekt ->
                    val idx = projekte.indexOfFirst { it.id == projekt.id }
                    if (idx != -1) projekte[idx] = projekt.copy(status = "In Arbeit", istErledigt = false, istArchiviert = false)
                },
                onKundeWiederherstellen = { kunde ->
                    val idx = kunden.indexOfFirst { it.id == kunde.id }
                    if (idx != -1) kunden[idx] = kunde.copy(istArchiviert = false)
                },
                onTutorialStarten = {
                    tutorialPrefs.edit().putBoolean("tutorial_erledigt", false).apply()
                    aktuellerHauptTab = 0
                    aktuellerKundeId = null
                    aktuellesProjektId = null
                    kundenDetailTab = "Projekte"
                    tutorialSchritt = 0
                    tutorialStartTabIndex = 0
                    tutorialKundenTabIndex = 0
                    zeigeStartseite = true
                    zeigeTutorial = true
                },
                onDatenExportieren = {
                    exportiereBauPlannerDaten(
                        context = context,
                        kunden = kunden,
                        projekte = projekte,
                        materialKatalog = globalerMaterialKatalog,
                        serviceAuftraege = serviceAuftraege,
                        tagebuchMappen = tagebuchMappen,
                        termineMappen = termineMappen,
                        materialMappen = materialMappen,
                        pdfSettings = pdfSettings.value
                    )
                },
                kundenFuerCsv = kunden,
                materialFuerCsv = globalerMaterialKatalog,
                onKundenImportiert = { neueKunden ->
                    if (neueKunden.isNotEmpty()) {
                        kunden.addAll(neueKunden)
                    }
                },
                onMaterialImportiert = { neuesMaterial ->
                    if (neuesMaterial.isNotEmpty()) {
                        globalerMaterialKatalog.addAll(neuesMaterial)
                    }
                },
                onAlleDatenLoeschen = {
                    kunden.clear()
                    projekte.clear()
                    globalerMaterialKatalog.clear()
                    serviceAuftraege.clear()
                    tagebuchMappen.clear()
                    termineMappen.clear()
                    materialMappen.clear()
                    context.getSharedPreferences(BAUPLANNER_PREFS, Context.MODE_PRIVATE).edit().remove(BAUPLANNER_DATA_KEY).apply()
                    aktuellerKundeId = null
                    aktuellesProjektId = null
                    aktuellerHauptTab = 0
                    kundenDetailTab = "Projekte"
                    Toast.makeText(context, "Alle Daten gelöscht", Toast.LENGTH_SHORT).show()
                },
                onSettingsChange = { pdfSettings.value = it }
            )
        }
    }

    if (zeigeKundenFotoAuswahlDialog) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigeKundenFotoAuswahlDialog = false },
            modifier = Modifier.fillMaxWidth(0.96f),
            containerColor = CardBackground,
            title = { Text("Foto hinzufügen", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Möchtest du ein neues Foto mit der Kamera aufnehmen oder ein vorhandenes Foto auswählen?",
                    color = TextGray,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { kundenTopKameraStarten() },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Kamera", fontWeight = FontWeight.Bold) }

                    OutlinedButton(
                        onClick = { kundenTopGalerieStarten() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
                        border = BorderStroke(1.dp, CardBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Fotos auswählen") }

                    TextButton(
                        onClick = { zeigeKundenFotoAuswahlDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Abbrechen", color = TextGray) }
                }
            },
            dismissButton = {}
        )
    }

    if (zeigeKundenFotoDetailsDialog) {
        val kunde = kunden.firstOrNull { it.id == aktuellerKundeId }
        val kundenProjekte = if (kunde != null) {
            projekte.filter { it.kundeName == kunde.name || it.ansprechpartner == kunde.name }
        } else {
            emptyList()
        }
        val uriString = kundenFotoNeueUri.orEmpty()

        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = {
                zeigeKundenFotoDetailsDialog = false
                kundenFotoNeueUri = null
            },
            modifier = Modifier.fillMaxWidth(0.96f),
            containerColor = CardBackground,
            title = { Text("Foto einordnen", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        PflichtText("Projekt auswählen", fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        if (kundenProjekte.isEmpty()) {
                            Text("Bitte zuerst ein Projekt für diesen Kunden anlegen.", color = TextGray, fontSize = 12.sp)
                        } else {
                            kundenProjekte.forEach { projekt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { kundenFotoTopProjektId = projekt.id }
                                        .background(
                                            if (kundenFotoTopProjektId == projekt.id) PrimaryOrange.copy(alpha = 0.16f) else Color.Transparent,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (kundenFotoTopProjektId == projekt.id) "●" else "○", color = PrimaryOrange, fontSize = 18.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(projekt.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        if (projekt.standort.isNotBlank()) Text(projekt.standort, color = TextGray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Foto-Typ", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            listOf("Dokumentation", "Vorher", "Nachher").forEach { typ ->
                                AuswahlButton(typ, kundenFotoTyp == typ, Modifier.width(132.dp)) {
                                    kundenFotoTyp = typ
                                    if (kundenFotoOrdner.isBlank() || kundenFotoOrdner in listOf("Dokumentation", "Vorher/Nachher", "Baustellenbesichtigung")) {
                                        kundenFotoOrdner = when (typ) {
                                            "Vorher", "Nachher" -> "Vorher/Nachher"
                                            else -> "Dokumentation"
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Foto-Ordner", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            listOf("Dokumentation", "Baustellenbesichtigung", "Vorher/Nachher", "Material", "Mängel").forEach { ordner ->
                                AuswahlButton(ordner, kundenFotoOrdner == ordner, Modifier.widthIn(min = 128.dp)) { kundenFotoOrdner = ordner }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(kundenFotoOrdner, { kundenFotoOrdner = it }, "Eigener Ordner z. B. Fotos Baustellenbesichtigung")
                    }

                    item { DarkTextField(kundenFotoNotiz, { kundenFotoNotiz = it }, "Notiz zum Foto", minHeight = 90.dp) }
                    item { DarkTextField(kundenFotoBemerkung, { kundenFotoBemerkung = it }, "Bemerkung / Ort / Raum", minHeight = 80.dp) }

                    if (uriString.isNotBlank()) {
                        item {
                            Text("Vorschau", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Spacer(Modifier.height(6.dp))
                            FotoVorschau(uriString = uriString, modifier = Modifier.fillMaxWidth().height(180.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val zielProjektId = kundenFotoTopProjektId
                        if (zielProjektId != null && uriString.isNotBlank()) {
                            val textNotiz = listOf(
                                kundenFotoNotiz.ifBlank { "Foto hinzugefügt" },
                                kundenFotoBemerkung
                            ).filter { it.isNotBlank() }.joinToString("\n\n")

                            val neuerEintrag = when (kundenFotoTyp) {
                                "Vorher" -> TagebuchEintrag(
                                    id = System.currentTimeMillis().toString(),
                                    datum = heutigesDatum(),
                                    text = textNotiz,
                                    vorherFotoUri = uriString,
                                    fotoOrdner = kundenFotoOrdner.ifBlank { "Vorher/Nachher" }
                                )
                                "Nachher" -> TagebuchEintrag(
                                    id = System.currentTimeMillis().toString(),
                                    datum = heutigesDatum(),
                                    text = textNotiz,
                                    nachherFotoUri = uriString,
                                    fotoOrdner = kundenFotoOrdner.ifBlank { "Vorher/Nachher" }
                                )
                                else -> TagebuchEintrag(
                                    id = System.currentTimeMillis().toString(),
                                    datum = heutigesDatum(),
                                    text = textNotiz,
                                    hatBild = true,
                                    fotoUri = uriString,
                                    fotoOrdner = kundenFotoOrdner.ifBlank { "Dokumentation" }
                                )
                            }

                            val alterStand = tagebuchMappen[zielProjektId].orEmpty()
                            tagebuchMappen[zielProjektId] = alterStand + neuerEintrag

                            zeigeKundenFotoDetailsDialog = false
                            kundenFotoNeueUri = null
                            kundenFotoTopProjektId = null
                            kundenFotoNotiz = ""
                            kundenFotoBemerkung = ""
                            kundenFotoOrdner = pdfSettings.value.standardFotoTyp.ifBlank { "Dokumentation" }
                            kundenFotoTyp = pdfSettings.value.standardFotoTyp
                            Toast.makeText(context, "Foto gespeichert", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = kundenFotoTopProjektId != null && uriString.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Speichern", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        zeigeKundenFotoDetailsDialog = false
                        kundenFotoNeueUri = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Abbrechen", color = TextGray) }
            }
        )
    }

    if (!zeigeAppStartIntro && zeigeWillkommen) {
        val entenBildId = remember {
            context.resources.getIdentifier("bauente_easter_egg", "drawable", context.packageName)
        }

        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { },
            modifier = Modifier.fillMaxWidth(0.96f),
            containerColor = CardBackground,
            title = { Text("Willkommen bei BauPlanner", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (entenBildId != 0) {
                        Image(
                            painter = painterResource(id = entenBildId),
                            contentDescription = "BauEnte",
                            modifier = Modifier.size(86.dp).background(Color.Black, RoundedCornerShape(16.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(86.dp).background(PrimaryOrange.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🦆", fontSize = 42.sp)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Text("Hallo, ich bin BauEnte. Quak!", color = PrimaryOrange, fontWeight = FontWeight.Bold)
                        Text("Vielen Dank, dass du meine App benutzt. Ich erkläre dir jetzt alles Schritt für Schritt.", color = TextGray, fontSize = 13.sp)
                        Text("Das Tutorial begleitet dich erst über die Startseite und führt dich dann vom Kunden bis ins Projekt.", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        aktuellerHauptTab = 0
                        zeigeStartseite = true
                        aktuellerKundeId = null
                        aktuellesProjektId = null
                        kundenDetailTab = "Projekte"
                        zeigeWillkommen = false
                        zeigeTutorial = true
                        tutorialSchritt = 0
                        tutorialStartTabIndex = 0
                        tutorialKundenTabIndex = 0
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)
                ) { Text("Kurz zeigen") }
            },
            dismissButton = {
                TextButton(onClick = {
                    tutorialPrefs.edit().putBoolean("tutorial_erledigt", true).apply()
                    zeigeWillkommen = false
                }) { Text("Überspringen", color = TextGray) }
            }
        )
    }

    if (!zeigeAppStartIntro && zeigeTutorial && tutorialSchritt < 3) {
        val entenBildId = remember {
            context.resources.getIdentifier("bauente_easter_egg", "drawable", context.packageName)
        }
        val startTutorialTabs = listOf("Startseite", "Termine", "Material", "Wartung", "Optionen")
        val startTutorialTitel = listOf("1. Startseite", "2. Termine", "3. Material", "4. Wartung", "5. Optionen")
        val startTutorialText = listOf(
            "Wir starten auf der Startseite. Oben siehst du die komplette Reihenfolge als Chips. Der aktive Schritt ist orange. Der Hintergrund bleibt sichtbar und der erwähnte Bereich wird zusätzlich orange umrahmt.",
            "Jetzt siehst du im Hintergrund den Kalender. Unten in der Leiste ist Kalender markiert. Oben rechts kannst du über den orangenen Button + Termin einen neuen Termin anlegen. In der Mitte erscheinen deine Termine als Karten.",
            "Jetzt wechseln wir in den Materialbereich. Unten in der Leiste ist Material markiert. Hier verwaltest du Materialien und Gruppen. Oben rechts legst du mit + Material neue Einträge an und über die Bereiche Materialien und Rechner wechselst du zwischen Verwaltung und Berechnung.",
            "Jetzt ist der Bereich Wartung geöffnet. Unten in der Leiste ist Wartung markiert. Hier richtest du Wartungen, Services und Nacharbeiten ein. Oben rechts kannst du über das orange Plus neue Service- oder Wartungseinträge anlegen.",
            "Zum Schluss siehst du die Optionen. Unten in der Leiste ist Optionen markiert. Hier verwaltest du Einstellungen, Unternehmensdaten, Bankdaten, PDF-Vorlagen und Datensicherung. Von hier kannst du auch das Tutorial später jederzeit erneut starten."
        )
        val kundenTutorialTabs = listOf("Projekte", "Wartung", "Fotos", "Historie")
        val gesamteTutorialReihenfolge = listOf(
            "1 Startseite", "2 Termine", "3 Material", "4 Wartung", "5 Optionen",
            "6 Kundenkarte", "7 Projekte", "8 Wartung", "9 Fotos", "10 Historie", "11 Projekt"
        )
        val aktuellerGesamtIndex = when (tutorialSchritt) {
            0 -> tutorialStartTabIndex
            1 -> 5
            2 -> 6 + tutorialKundenTabIndex
            else -> 10
        }
        val kundenTutorialText = listOf(
            "Jetzt bist du im Kundenbereich. Oben siehst du die Kundendaten. Direkt darunter befindet sich die Reiter-Leiste des Kunden. Im Bereich Projekte siehst du alle Projekte dieses Kunden. Tippe später ein Projekt an, dann erkläre ich dir Infos, Tagebuch, Termine, Material, Kalkulation und Nachweis.",
            "Jetzt ist im Hintergrund der Bereich Wartung geöffnet. Hier verwaltest du Wartungen, Services und Nacharbeiten des Kunden. Die Einträge erscheinen mittig als Karten unterhalb der Reiter-Leiste.",
            "Jetzt ist im Hintergrund der Bereich Fotos geöffnet. Hier findest du alle Fotos des Kunden. Neue Fotos fügst du oben rechts über den Foto-Button hinzu und per Langdruck kannst du vorhandene Fotos auswählen.",
            "Jetzt ist im Hintergrund die Historie geöffnet. Hier siehst du frühere Aktivitäten und einen Überblick zum Kunden. Danach wechselst du wieder zurück zu Projekte und kannst ein Projekt öffnen."
        )
        val titel = when (tutorialSchritt) {
            0 -> startTutorialTitel.getOrElse(tutorialStartTabIndex) { "Startseite" }
            1 -> "Kunden"
            else -> kundenTutorialTabs.getOrElse(tutorialKundenTabIndex) { "Projektbereich" }
        }
        val textTutorial = when (tutorialSchritt) {
            0 -> startTutorialText.getOrElse(tutorialStartTabIndex) { startTutorialText.first() }
            1 -> "Du bist jetzt in der Kundenübersicht. Die passende Kundenkarte wird im Hintergrund orange hervorgehoben. Tippe später echte Karten direkt an – im Tutorial kannst du auch unten auf „Kundenkarte öffnen“ drücken."
            else -> kundenTutorialText.getOrElse(tutorialKundenTabIndex) { kundenTutorialText.first() }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.18f))
                .padding(14.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val fokusText = when (tutorialSchritt) {
                0 -> when (tutorialStartTabIndex) {
                    0 -> "Startseite: Heute-Karten, Materialhinweise und angepinnte Notizen"
                    1 -> "Termine: Liste/Kalender und + Termin oben rechts"
                    2 -> "Material: Materialien, Gruppen, Bestand und Rechner"
                    3 -> "Wartung: Services, Wartungen und Nacharbeiten"
                    else -> "Optionen: Einstellungen, PDF, Firma, Backup und Tutorial"
                }
                1 -> "Kundenkarte Fr. Schmitt antippen"
                else -> "Kunden-Reiter ${kundenTutorialTabs.getOrElse(tutorialKundenTabIndex) { "Projekte" }}"
            }
            // FIX90: stabiles Tutorial-Highlight. Die Markierung liegt immer in einem sicheren Bereich,
            // damit sie nicht halb unter der Bottom-Navigation oder hinter dem Erklärungskasten verschwindet.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 78.dp)
                    .fillMaxWidth(0.92f)
                    .height(
                        when {
                            tutorialSchritt == 1 -> 118.dp
                            tutorialSchritt == 2 -> 82.dp
                            tutorialSchritt == 0 && tutorialStartTabIndex in 1..3 -> 104.dp
                            tutorialSchritt == 0 && tutorialStartTabIndex == 4 -> 128.dp
                            else -> 96.dp
                        }
                    )
                    .border(3.dp, PrimaryOrange, RoundedCornerShape(22.dp))
                    .background(PrimaryOrange.copy(alpha = 0.10f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    fokusText,
                    color = PrimaryOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground.copy(alpha = 0.96f)),
                border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.70f)),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 0.dp)
            ) {
                Column(Modifier.padding(18.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(titel, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 22.sp)

                    Text(
                        "Reihenfolge im Tutorial",
                        color = TextGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        gesamteTutorialReihenfolge.forEachIndexed { index, schrittName ->
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (index == aktuellerGesamtIndex) PrimaryOrange.copy(alpha = 0.30f) else DarkBackground,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (index == aktuellerGesamtIndex) PrimaryOrange else CardBorder,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    schrittName,
                                    color = if (index == aktuellerGesamtIndex) TextWhite else TextGray,
                                    fontSize = 10.sp,
                                    fontWeight = if (index == aktuellerGesamtIndex) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (entenBildId != 0) {
                            Image(
                                painter = painterResource(id = entenBildId),
                                contentDescription = "BauEnte",
                                modifier = Modifier
                                    .size(86.dp)
                                    .background(Color.Black, RoundedCornerShape(16.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier.size(86.dp).background(PrimaryOrange.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) { Text("🦆", fontSize = 42.sp) }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            color = DarkBackground,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(
                                textTutorial,
                                color = TextWhite,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }

                    if (tutorialSchritt == 0 || tutorialSchritt == 2) {
                        val anzeigeTabs = if (tutorialSchritt == 0) startTutorialTabs else kundenTutorialTabs
                        val aktiverIndex = if (tutorialSchritt == 0) tutorialStartTabIndex else tutorialKundenTabIndex
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            anzeigeTabs.forEachIndexed { index, tab ->
                                Box(
                                    modifier = Modifier
                                        .background(if (index == aktiverIndex) PrimaryOrange.copy(alpha = 0.28f) else DarkBackground, RoundedCornerShape(10.dp))
                                        .border(1.dp, if (index == aktiverIndex) PrimaryOrange else CardBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (tutorialSchritt == 0) tutorialStartTabIndex = index else tutorialKundenTabIndex = index
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        tab,
                                        color = if (index == aktiverIndex) TextWhite else TextGray,
                                        fontSize = 11.sp,
                                        fontWeight = if (index == aktiverIndex) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = {
                                tutorialPrefs.edit().putBoolean("tutorial_erledigt", true).apply()
                                zeigeTutorial = false
                                tutorialSchritt = 0
                                tutorialStartTabIndex = 0
                                tutorialKundenTabIndex = 0
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Überspringen", color = TextGray) }

                        when (tutorialSchritt) {
                            0 -> {
                                Button(
                                    onClick = {
                                        if (tutorialStartTabIndex < startTutorialTabs.lastIndex) {
                                            tutorialStartTabIndex++
                                        } else {
                                            aktuellerHauptTab = 0
                                            aktuellerKundeId = null
                                            aktuellesProjektId = null
                                            kundenDetailTab = "Projekte"
                                            tutorialKundenTabIndex = 0
                                            tutorialSchritt = 1
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text(if (tutorialStartTabIndex < startTutorialTabs.lastIndex) "Weiter" else "Zu Kunden") }
                            }
                            1 -> {
                                Button(
                                    onClick = {
                                        val zielKunde = kunden.firstOrNull { it.name.contains("Schmitt", true) } ?: kunden.firstOrNull()
                                        aktuellerHauptTab = 0
                                        zeigeStartseite = false
                                        aktuellerKundeId = zielKunde?.id
                                        kundenDetailTab = "Projekte"
                                        tutorialKundenTabIndex = 0
                                        tutorialSchritt = 2
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Kundenkarte öffnen") }
                            }
                            2 -> {
                                TextButton(
                                    onClick = {
                                        if (tutorialKundenTabIndex > 0) {
                                            tutorialKundenTabIndex--
                                        } else {
                                            aktuellerKundeId = null
                                            kundenDetailTab = "Projekte"
                                            tutorialSchritt = 1
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (tutorialKundenTabIndex > 0) "Zurück" else "Kundenliste", color = TextGray) }

                                Button(
                                    onClick = {
                                        if (tutorialKundenTabIndex < kundenTutorialTabs.lastIndex) {
                                            tutorialKundenTabIndex++
                                        } else {
                                            kundenDetailTab = "Projekte"
                                            val kunde = kunden.firstOrNull { it.id == aktuellerKundeId }
                                            val zielProjekt = projekte.firstOrNull { p -> kunde != null && (p.kundeName == kunde.name || p.ansprechpartner == kunde.name) } ?: projekte.firstOrNull()
                                            if (zielProjekt != null) {
                                                projektStartTab = "Infos"
                                                aktuellesProjektId = zielProjekt.id
                                                tutorialSchritt = 3
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text(if (tutorialKundenTabIndex < kundenTutorialTabs.lastIndex) "Weiter" else "Projekt öffnen") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (zeigeUnternehmerSetup) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { },
            modifier = Modifier.fillMaxWidth(0.96f),
            containerColor = CardBackground,
            title = { Text("Eigene Firmendaten eintragen?", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Text("Das Tutorial ist fertig. Möchtest du jetzt deine eigenen Firmendaten hinterlegen? Diese Daten werden direkt für PDFs, Nachweise und Dokumente verwendet.", color = TextGray) }
                    item { DarkTextField(setupFirmenName, { setupFirmenName = it }, "Firmenname") }
                    item { DarkTextField(setupFirmenAdresse, { setupFirmenAdresse = it }, "Firmenadresse", minHeight = 70.dp) }
                    item { DarkTextField(setupFirmenTelefon, { setupFirmenTelefon = it }, "Telefon") }
                    item { DarkTextField(setupFirmenEmail, { setupFirmenEmail = it }, "E-Mail") }
                    item { DarkTextField(setupIban, { setupIban = it }, "IBAN") }
                    item { DarkTextField(setupBic, { setupBic = it }, "BIC") }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Kleinunternehmer-Regelung", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("PDFs zeigen dann Nettopreise und den §19-Hinweis.", color = TextGray, fontSize = 12.sp)
                            }
                            Checkbox(
                                checked = setupKleinunternehmer,
                                onCheckedChange = { setupKleinunternehmer = it },
                                colors = CheckboxDefaults.colors(checkedColor = PrimaryOrange)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pdfSettings.value = pdfSettings.value.copy(
                            firmenName = setupFirmenName.ifBlank { pdfSettings.value.firmenName },
                            firmenAdresse = setupFirmenAdresse,
                            firmenTelefon = setupFirmenTelefon,
                            firmenEmail = setupFirmenEmail,
                            iban = setupIban,
                            bic = setupBic,
                            kleinunternehmer = setupKleinunternehmer,
                            standardMwst = if (setupKleinunternehmer) "0" else pdfSettings.value.standardMwst
                        )
                        tutorialPrefs.edit().putBoolean("tutorial_erledigt", true).apply()
                        zeigeUnternehmerSetup = false
                        aktuellerHauptTab = 0
                        aktuellerKundeId = null
                        aktuellesProjektId = null
                        kundenDetailTab = "Projekte"
                        zeigeTestdatenLoeschenOption = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Speichern & weiter") }
            },
            dismissButton = {
                TextButton(onClick = {
                    tutorialPrefs.edit().putBoolean("tutorial_erledigt", true).apply()
                    zeigeUnternehmerSetup = false
                    aktuellerHauptTab = 0
                    aktuellerKundeId = null
                    aktuellesProjektId = null
                    zeigeTestdatenLoeschenOption = true
                }) { Text("Nein, später", color = TextGray) }
            }
        )
    }


    if (zeigeTestdatenLoeschenOption) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigeTestdatenLoeschenOption = false },
            modifier = Modifier.fillMaxWidth(0.96f),
            containerColor = CardBackground,
            title = { Text("Testbeispiele löschen?", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Möchtest du jetzt alle Testdaten löschen? Beispielkunden, Beispielprojekte, Beispieltermine, Beispielwartungen und Beispielmaterialien werden entfernt. Deine gerade eingetragenen Firmendaten bleiben erhalten.",
                    color = TextGray,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val beispielKundenIds = setOf("k1", "k2", "k3")
                        val beispielKundenNamen = setOf("Hr. Müller", "Fr. Schmitt", "TechHub GmbH")
                        val beispielProjektIds = setOf("1", "2", "3", "4")
                        val beispielMaterialNamen = setOf("Fußleisten MDF weiß", "Trockenbauwand Profil", "Fliesenkleber 25kg", "Kabel NYM-J 3x1.5")

                        kunden.removeAll { it.id in beispielKundenIds || it.name in beispielKundenNamen }
                        projekte.removeAll { it.id in beispielProjektIds || it.kundeName in beispielKundenNamen || it.ansprechpartner in beispielKundenNamen }
                        serviceAuftraege.removeAll { it.kundeName in beispielKundenNamen || it.titel == "Wartung Waschmaschine" }
                        globalerMaterialKatalog.removeAll { it.name in beispielMaterialNamen }

                        beispielProjektIds.forEach { id ->
                            tagebuchMappen.remove(id)
                            termineMappen.remove(id)
                            materialMappen.remove(id)
                        }

                        zeigeTestdatenLoeschenOption = false
                        Toast.makeText(context, "Testbeispiele gelöscht", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Ja, Testdaten löschen") }
            },
            dismissButton = {
                TextButton(onClick = { zeigeTestdatenLoeschenOption = false }) {
                    Text("Noch behalten", color = TextGray)
                }
            }
        )
    }

    if (zeigeKundenWartungDialog) {
        val kunde = kunden.firstOrNull { it.id == aktuellerKundeId }
        val kundenProjekte = if (kunde != null) {
            projekte.filter { it.kundeName == kunde.name || it.ansprechpartner == kunde.name }
        } else {
            projekte.filter { !it.istArchiviert }
        }
        val vorhandenesProjekt = projekte.firstOrNull { it.id == wartungNacharbeitBearbeitenId }

        WartungNacharbeitKundenDialog(
            kunde = kunde,
            kunden = kunden.toList(),
            projekte = kundenProjekte,
            materialKatalog = globalerMaterialKatalog.toList(),
            eintrag = vorhandenesProjekt,
            onDismiss = {
                zeigeKundenWartungDialog = false
                wartungNacharbeitBearbeitenId = null
            },
            onSave = { zielProjekt, datum, uhrzeit, notiz, fotoUri, istWartung, titel, intervall, material, problem, seriennummer, standort, gegebenheiten ->
                val aktualisierteWartung = zielProjekt.copy(
                    status = if (istWartung) "Wartung" else "Nacharbeit",
                    istServiceProjekt = istWartung,
                    wiedervorlageAktiv = true,
                    wiedervorlageDatum = datum,
                    wiedervorlageUhrzeit = uhrzeit,
                    wiedervorlageNotiz = notiz,
                    wiedervorlageFotoUri = fotoUri,
                    wiedervorlageTitel = titel,
                    wiedervorlageIntervall = intervall,
                    wiedervorlageMaterial = material,
                    wiedervorlageProblem = problem,
                    wiedervorlageSeriennummer = seriennummer,
                    wiedervorlageStandort = standort,
                    wiedervorlageGegebenheiten = gegebenheiten,
                    istArchiviert = false,
                    istErledigt = false
                )
                val idx = projekte.indexOfFirst { it.id == zielProjekt.id }
                if (idx != -1) {
                    projekte[idx] = aktualisierteWartung
                } else {
                    projekte.add(aktualisierteWartung)
                }
                if (istWartung && notiz.contains("Regelmäßigkeit als Termin übernehmen: Ja")) {
                    val alterStand = termineMappen[zielProjekt.id] ?: emptyList()
                    val terminText = listOf(uhrzeit, titel.ifBlank { "Wartung" }).filter { it.isNotBlank() }.joinToString(" ")
                    val schonVorhanden = alterStand.any { it.datum == datum && it.notizen.contains(uhrzeit) && it.gewerk.contains("Wartung", true) }
                    if (!schonVorhanden) {
                        termineMappen[zielProjekt.id] = alterStand + TerminEintrag(
                            id = System.currentTimeMillis().toString(),
                            gewerk = "Wartung",
                            datum = datum,
                            notizen = terminText
                        )
                    }
                }
                Toast.makeText(context, if (istWartung) "Wartung gespeichert" else "Nacharbeit gespeichert", Toast.LENGTH_SHORT).show()
                zeigeKundenWartungDialog = false
                wartungNacharbeitBearbeitenId = null
                zeigeStartseite = false
                if (aktuellerKundeId != null) kundenDetailTab = "Wartung" else aktuellerHauptTab = 3
            }
        )
    }

    if (nacharbeitDetailProjekt != null) {
        NacharbeitWartungDetailKarte(
            projekt = nacharbeitDetailProjekt!!,
            onDismiss = { nacharbeitDetailProjekt = null },
            onBearbeiten = {
                wartungNacharbeitBearbeitenId = nacharbeitDetailProjekt!!.id
                zeigeKundenWartungDialog = true
                nacharbeitDetailProjekt = null
            },
            onLoeschen = {
                val p = nacharbeitDetailProjekt!!
                val idx = projekte.indexOfFirst { it.id == p.id }
                if (idx != -1) {
                    projekte[idx] = p.ohneWartungsOderNacharbeitsVerknuepfung()
                    Toast.makeText(context, "Verknüpfung gelöscht", Toast.LENGTH_SHORT).show()
                }
                nacharbeitDetailProjekt = null
            }
        )
    }

    if (zeigeKundenDialog) {
        val kunde = kunden.find { it.id == kundeBearbeitenId }
        KundeDialog(
            kunde = kunde,
            kunden = kunden,
            onDismiss = { zeigeKundenDialog = false },
            onSave = { neu ->
                if (kunde == null) {
                    kunden.add(neu)
                } else {
                    val idx = kunden.indexOfFirst { it.id == neu.id }
                    if (idx != -1) kunden[idx] = neu
                }
                zeigeKundenDialog = false
            },
            onDelete = { zuLoeschen ->
                val projektIds = projekte.filter { it.kundeName == zuLoeschen.name || it.ansprechpartner == zuLoeschen.name }.map { it.id }
                kunden.removeAll { it.id == zuLoeschen.id }
                projekte.removeAll { projektIds.contains(it.id) }
                projektIds.forEach { id ->
                    tagebuchMappen.remove(id)
                    termineMappen.remove(id)
                    materialMappen.remove(id)
                }
                if (aktuellerKundeId == zuLoeschen.id) aktuellerKundeId = null
                zeigeStartseite = false
                zeigeKundenDialog = false
                Toast.makeText(context, "Kunde gelöscht", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (zeigeProjektDialog) {
        val kunde = kunden.firstOrNull { it.id == aktuellerKundeId }
        ProjektNeuDialog(
            kunde = kunde,
            onDismiss = { zeigeProjektDialog = false },
            onSave = { neu ->
                projekte.add(
                    neu.copy(
                        status = pdfSettings.value.standardProjektStatus,
                        kalkulationStundensatz = pdfSettings.value.standardStundensatz,
                        kalkulationAufschlag = pdfSettings.value.standardAufschlag,
                        kalkulationAnfahrtPauschale = pdfSettings.value.standardAnfahrt,
                        kalkulationKmSatz = pdfSettings.value.standardKmSatz
                    )
                )
                zeigeProjektDialog = false
            }
        )
    }

    if (zeigeKalenderTerminDialog) {
        KalenderTerminDialog(
            kunden = kunden.filter { !it.istArchiviert },
            projekte = projekte.filter { !it.istArchiviert },
            onDismiss = { zeigeKalenderTerminDialog = false },
            onSave = { projekt, datum, uhrzeit, notiz ->
                val alterStand = termineMappen[projekt.id] ?: emptyList()
                termineMappen[projekt.id] = alterStand + TerminEintrag(
                    id = System.currentTimeMillis().toString(),
                    gewerk = notiz.ifBlank { "Termin" },
                    datum = datum,
                    notizen = listOf(uhrzeit, notiz).filter { it.isNotBlank() }.joinToString(" ")
                )
                val idx = projekte.indexOfFirst { it.id == projekt.id }
                if (idx != -1) projekte[idx] = projekte[idx].copy(naechsterTermin = listOf(datum, uhrzeit).filter { it.isNotBlank() }.joinToString(" "))
                zeigeStartseite = false
                aktuellerHauptTab = 1
                planeTerminBenachrichtigung(
                    context = context,
                    titel = "Termin heute",
                    text = "${projekt.kundeName.ifBlank { projekt.ansprechpartner }} - ${projekt.name} um $uhrzeit",
                    datum = datum,
                    uhrzeit = uhrzeit,
                    requestCode = projekt.id.hashCode() + datum.hashCode(),
                    erinnerungStunde = pdfSettings.value.terminErinnerungStunde.toIntOrNull() ?: 7,
                    erinnerungMinute = pdfSettings.value.terminErinnerungMinute.toIntOrNull() ?: 0,
                    zusaetzlichVortag = pdfSettings.value.terminVortagAktiv,
                    aktiv = pdfSettings.value.benachrichtigungenAktiv
                )
                zeigeKalenderTerminDialog = false
                Toast.makeText(context, "Termin gespeichert · Erinnerung geplant", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (zeigeSchnellNotizDialog) {
        val editIndex = schnellNotizBearbeitenIndex
        SchnellNotizDialog(
            initialText = editIndex?.let { schnellNotizen.getOrNull(it)?.text }.orEmpty(),
            onDismiss = {
                schnellNotizBearbeitenIndex = null
                zeigeSchnellNotizDialog = false
            },
            onSave = { text ->
                if (text.isNotBlank()) {
                    if (editIndex != null && editIndex in schnellNotizen.indices) {
                        val alt = schnellNotizen[editIndex]
                        schnellNotizen[editIndex] = alt.copy(text = text.trim())
                    } else {
                        val basisY = (schnellNotizen.size / 2) * 108f
                        val basisX = if (schnellNotizen.size % 2 == 0) -18f else 118f
                        schnellNotizen.add(0, SchnellNotizPin(text = text.trim(), offsetX = basisX, offsetY = basisY))
                    }
                    speichereSchnellNotizen()
                }
                schnellNotizBearbeitenIndex = null
                zeigeSchnellNotizDialog = false
            }
        )
    }

    if (zeigeOffeneNachweiseDialog) {
        OffeneNachweiseDialog(
            projekte = projekte.filter { !it.istArchiviert && !it.istErledigt },
            onDismiss = { zeigeOffeneNachweiseDialog = false },
            onProjektClick = { projekt ->
                projektStartTab = "Nachweis"
                aktuellesProjektId = projekt.id
                zeigeStartseite = false
                zeigeOffeneNachweiseDialog = false
            },
            onProjektDelete = { projekt ->
                val idx = projekte.indexOfFirst { it.id == projekt.id }
                if (idx != -1) {
                    projekte[idx] = projekt.copy(istErledigt = true)
                    Toast.makeText(context, "Nachweis entfernt", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (zeigeGlobalMaterialDialog) {
        val vorhandenesMaterial = globalerMaterialKatalog.firstOrNull { it.name == globalMaterialBearbeitenName }
        GlobalMaterialDialog(
            material = vorhandenesMaterial,
            onDismiss = { zeigeGlobalMaterialDialog = false },
            onSave = { neu ->
                val idx = globalerMaterialKatalog.indexOfFirst { it.name.equals(vorhandenesMaterial?.name ?: neu.name, ignoreCase = true) }
                if (idx == -1) {
                    globalerMaterialKatalog.add(neu)
                    Toast.makeText(context, "Material gespeichert", Toast.LENGTH_SHORT).show()
                } else {
                    globalerMaterialKatalog[idx] = neu
                    Toast.makeText(context, "Material aktualisiert", Toast.LENGTH_SHORT).show()
                }
                zeigeStartseite = false
                aktuellerHauptTab = 2
                nurNiedrigeMaterialien = false
                sucheAktiv = false
                suchText = ""
                zeigeGlobalMaterialDialog = false
                globalMaterialBearbeitenName = null
            }
        )
    }

    if (zeigeGlobalMaterialFotoAktion) {
        val material = globalerMaterialKatalog.firstOrNull { it.name == globalMaterialFotoAktionName }
        if (material != null) {
            FotoAktionDialog(
                titel = "Materialfoto",
                onDismiss = {
                    zeigeGlobalMaterialFotoAktion = false
                    globalMaterialFotoAktionName = null
                },
                onErsetzen = {
                    globalMaterialBearbeitenName = material.name
                    zeigeGlobalMaterialDialog = true
                    zeigeGlobalMaterialFotoAktion = false
                },
                onLoeschen = {
                    val idx = globalerMaterialKatalog.indexOfFirst { it.name == material.name }
                    if (idx != -1) globalerMaterialKatalog[idx] = material.copy(fotoUri = "")
                    Toast.makeText(context, "Foto gelöscht", Toast.LENGTH_SHORT).show()
                    zeigeGlobalMaterialFotoAktion = false
                    globalMaterialFotoAktionName = null
                }
            )
        } else {
            zeigeGlobalMaterialFotoAktion = false
        }
    }

    if (zeigeServiceDialog) {
        ServiceDialog(
            service = serviceAuswahl,
            kunden = kunden.filter { !it.istArchiviert },
            materialien = globalerMaterialKatalog,
            onDismiss = { zeigeServiceDialog = false; serviceAuswahl = null },
            onSave = { neu ->
                val idx = serviceAuftraege.indexOfFirst { it.id == neu.id }
                if (idx == -1) serviceAuftraege.add(neu) else serviceAuftraege[idx] = neu
                zeigeServiceDialog = false
                serviceAuswahl = null
            }
        )
    }

    if (serviceAuswahl != null && !zeigeServiceDialog) {
        ServiceDetailDialog(
            service = serviceAuswahl!!,
            onDismiss = { serviceAuswahl = null },
            onEdit = { zeigeServiceDialog = true },
            onDelete = { service ->
                serviceAuftraege.removeAll { it.id == service.id }
                serviceAuswahl = null
                Toast.makeText(context, "Wartung gelöscht", Toast.LENGTH_SHORT).show()
            },
            onInProjektBuchen = { service ->
                val neuesProjekt = service.toProjekt()
                projekte.add(neuesProjekt)
                tagebuchMappen[neuesProjekt.id] = listOf(
                    TagebuchEintrag(
                        id = System.currentTimeMillis().toString(),
                        datum = heutigesDatum(),
                        text = "Serviceauftrag gestartet:\n${service.beschreibung}\n\nNotiz: ${service.notiz}"
                    )
                )
                if (service.materialName.isNotBlank()) {
                    materialMappen[neuesProjekt.id] = listOf(
                        MaterialEintrag(
                            id = System.currentTimeMillis().toString(),
                            name = service.materialName,
                            menge = service.materialMenge,
                            preisNetto = 0.0
                        )
                    )
                }
                termineMappen[neuesProjekt.id] = listOf(
                    TerminEintrag(
                        id = System.currentTimeMillis().toString(),
                        gewerk = service.titel,
                        datum = heutigesDatum(),
                        notizen = "Service gebucht"
                    )
                )
                aktuellesProjektId = neuesProjekt.id
                serviceAuswahl = null
            }
        )
    }

    if (zeigeProjektBearbeitenDialog) {
        val projekt = projekte.find { it.id == projektZumBearbeitenId }
        if (projekt != null) {
            ProjektBearbeitenDialog(
                projekt = projekt,
                onDismiss = { zeigeProjektBearbeitenDialog = false },
                onSave = { neu ->
                    val idx = projekte.indexOfFirst { it.id == neu.id }
                    if (idx != -1) projekte[idx] = neu
                    zeigeProjektBearbeitenDialog = false
                },
                onDelete = { zuLoeschen ->
                    projekte.removeAll { it.id == zuLoeschen.id }
                    tagebuchMappen.remove(zuLoeschen.id)
                    termineMappen.remove(zuLoeschen.id)
                    materialMappen.remove(zuLoeschen.id)
                    if (aktuellesProjektId == zuLoeschen.id) aktuellesProjektId = null
                    zeigeProjektBearbeitenDialog = false
                    Toast.makeText(context, "Projekt gelöscht", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }


    if (zeigeAppStartIntro) {
        BauPlannerStartIntroOverlay(
            unternehmerName = pdfSettings.value.firmenAnsprechpartner.ifBlank { pdfSettings.value.firmenName }.ifBlank { "BauPlanner" }
        )
    }
}
