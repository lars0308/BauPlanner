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
fun WartungNacharbeitKundenDialog(
    kunde: Kunde?,
    kunden: List<Kunde> = emptyList(),
    projekte: List<BauProjekt>,
    materialKatalog: List<GlobalMaterial> = emptyList(),
    eintrag: BauProjekt?,
    onDismiss: () -> Unit,
    onSave: (BauProjekt, String, String, String, String, Boolean, String, String, String, String, String, String, String) -> Unit
) {
    val verfuegbareKunden = remember(kunden, kunde) { if (kunden.isNotEmpty()) kunden else listOfNotNull(kunde) }
    var ausgewaehlteKundeId by remember(eintrag?.id, kunde?.id, verfuegbareKunden.size) { mutableStateOf(kunde?.id ?: verfuegbareKunden.firstOrNull { k -> eintrag?.kundeName == k.name || eintrag?.ansprechpartner == k.name }?.id ?: verfuegbareKunden.firstOrNull()?.id.orEmpty()) }
    var ausgewProjektId by remember(eintrag?.id, projekte.size) { mutableStateOf(eintrag?.id ?: "") }
    var istWartung by remember(eintrag?.id) { mutableStateOf(eintrag == null || eintrag.istServiceProjekt || eintrag.status == "Wartung") }

    var frageSchritt by remember(eintrag?.id) { mutableStateOf(0) }
    var titel by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageTitel ?: "") }
    var datum by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageDatum ?: heutigesDatum()) }
    var uhrzeit by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageUhrzeit ?: "") }
    var intervall by remember(eintrag?.id) { mutableStateOf(bpIntervallZahl(eintrag?.wiedervorlageIntervall ?: "12 Monate")) }
    var intervallEinheit by remember(eintrag?.id) { mutableStateOf(bpIntervallEinheit(eintrag?.wiedervorlageIntervall ?: "12 Monate")) }
    var intervallAlsTerminUebernehmen by remember(eintrag?.id) { mutableStateOf(false) }
    var material by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageMaterial ?: "") }
    var materialSuche by remember { mutableStateOf("") }
    var materialListeOffen by remember { mutableStateOf(true) }
    val ausgewaehlteMaterialNamen = remember(eintrag?.id) { mutableStateListOf<String>() }
    val materialMengen = remember(eintrag?.id) { mutableStateMapOf<String, String>() }
    var problem by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageProblem ?: "") }
    var seriennummer by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageSeriennummer ?: "") }
    var standort by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageStandort ?: "") }
    var gegebenheiten by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageGegebenheiten ?: "") }
    var notiz by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageNotiz ?: "") }
    var fotoUri by remember(eintrag?.id) { mutableStateOf(eintrag?.wiedervorlageFotoUri ?: "") }
    var vorOrtVon by remember(eintrag?.id) { mutableStateOf("") }
    var vorOrtBis by remember(eintrag?.id) { mutableStateOf("") }
    var arbeitsdauer by remember(eintrag?.id) { mutableStateOf("") }
    var durchgefuehrteArbeiten by remember(eintrag?.id) { mutableStateOf("") }
    var neueHinweise by remember(eintrag?.id) { mutableStateOf("") }
    var gibtHinweise by remember(eintrag?.id) { mutableStateOf(false) }
    var ersatzmaterialNoetig by remember(eintrag?.id) { mutableStateOf(false) }
    var nachkaufMaterial by remember(eintrag?.id) { mutableStateOf("") }
    var maschinen by remember(eintrag?.id) { mutableStateOf("") }
    var nacharbeitPlanOffen by remember(eintrag?.id) { mutableStateOf(true) }
    var nacharbeitMaschinenOffen by remember(eintrag?.id) { mutableStateOf(false) }
    var kundenSuche by remember { mutableStateOf("") }
    var kundenListeOffen by remember { mutableStateOf(kunde == null) }
    var projektSuche by remember { mutableStateOf("") }
    var projektListeOffen by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var kameraUri by remember { mutableStateOf<Uri?>(null) }

    val kameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { erfolgreich ->
        if (erfolgreich) kameraUri?.let { fotoUri = it.toString() }
    }

    fun kameraStarten() {
        val uri = erstelleKameraBildUri(context)
        if (uri != null) {
            kameraUri = uri
            kameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Kamera konnte nicht vorbereitet werden", Toast.LENGTH_SHORT).show()
        }
    }

    val fotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) fotoUri = uri.toString()
    }

    val ausgewaehlterKunde = verfuegbareKunden.firstOrNull { it.id == ausgewaehlteKundeId } ?: kunde
    val gefilterteProjekte = remember(projekte, ausgewaehlterKunde) {
        if (ausgewaehlterKunde == null) projekte else projekte.filter { it.kundeName == ausgewaehlterKunde.name || it.ansprechpartner == ausgewaehlterKunde.name }
    }
    LaunchedEffect(ausgewaehlteKundeId, gefilterteProjekte.size) {
        if (ausgewProjektId.isBlank() || gefilterteProjekte.none { it.id == ausgewProjektId }) {
            ausgewProjektId = gefilterteProjekte.firstOrNull()?.id.orEmpty()
        }
    }
    val projekt = gefilterteProjekte.firstOrNull { it.id == ausgewProjektId } ?: eintrag
    val berechneteDauer = remember(vorOrtVon, vorOrtBis) { bpBerechneDauerAusUhrzeiten(vorOrtVon, vorOrtBis) }
    val maxSchritt = 9
    val schrittTitel = listOf(
        "Art wählen",
        "Kunde",
        "Projekt",
        "Termin",
        "Aufgabe",
        if (istWartung) "Vorbereitung" else "Planung",
        if (istWartung) "Material" else "Material & Maschinen",
        if (istWartung) "Hinweise" else "Klärung",
        "Foto",
        "Prüfen"
    )

    fun kannWeiter(): Boolean {
        // FIX46: Der Fragebogen darf nicht mehr scheinbar hängen bleiben.
        // Fehlende Pflichtwerte werden beim Speichern mit sinnvollen Standards ersetzt.
        return true
    }

    fun speichern() {
        val ziel = projekt ?: gefilterteProjekte.firstOrNull() ?: eintrag
        if (ziel == null) {
            Toast.makeText(context, "Pflichtfeld ausfüllen: Projekt auswählen", Toast.LENGTH_SHORT).show()
            frageSchritt = 1
            return
        }
        if (titel.isBlank()) {
            Toast.makeText(context, "Pflichtfeld ausfüllen: Titel", Toast.LENGTH_SHORT).show()
            frageSchritt = 2
            return
        }
        if (datum.isBlank()) {
            Toast.makeText(context, "Pflichtfeld ausfüllen: Datum", Toast.LENGTH_SHORT).show()
            frageSchritt = 2
            return
        }
        val finalesDatum = datum.ifBlank { heutigesDatum() }
        if (ziel != null) {
            val finaleDauer = arbeitsdauer.ifBlank { berechneteDauer }
            val protokollNotiz = buildList {
                if (notiz.isNotBlank()) add(notiz.trim())
                if (vorOrtVon.isNotBlank() || vorOrtBis.isNotBlank()) add("Geplanter Zeitraum: ${vorOrtVon.ifBlank { "?" }} - ${vorOrtBis.ifBlank { "?" }}")
                if (finaleDauer.isNotBlank()) add("Dauer: ${finaleDauer.trim()}")
                if (durchgefuehrteArbeiten.isNotBlank()) add(if (istWartung) "Nächster Einsatz: ${durchgefuehrteArbeiten.trim()}" else "Geplant: ${durchgefuehrteArbeiten.trim()}")
                if (neueHinweise.isNotBlank()) add("Hinweis Zukunft: ${neueHinweise.trim()}")
                if (ersatzmaterialNoetig) add("Nachkauf erforderlich: ${nachkaufMaterial.ifBlank { "Ja" }}")
                if (!istWartung && maschinen.isNotBlank()) add("Benötigte Maschinen/Werkzeug: ${maschinen.trim()}")
                if (intervallAlsTerminUebernehmen && istWartung) add("Regelmäßigkeit als Termin übernehmen: Ja")
            }.joinToString("\n")

            val materialAusListe = ausgewaehlteMaterialNamen.joinToString("\n") { name ->
                val menge = materialMengen[name]?.ifBlank { "1" } ?: "1"
                "${menge}× ${name}"
            }

            val materialMitNachkauf = buildList {
                if (materialAusListe.isNotBlank()) add(materialAusListe)
                if (material.isNotBlank()) add(material.trim())
                if (ersatzmaterialNoetig && nachkaufMaterial.isNotBlank()) add("Nachkauf: ${nachkaufMaterial.trim()}")
                if (!istWartung && maschinen.isNotBlank()) add("Maschinen/Werkzeug: ${maschinen.trim()}")
            }.joinToString("\n")

            val problemMitProtokoll = buildList {
                if (problem.isNotBlank()) add(problem.trim())
                if (durchgefuehrteArbeiten.isNotBlank()) add(if (istWartung) "Nächster Einsatz: ${durchgefuehrteArbeiten.trim()}" else "Geplant: ${durchgefuehrteArbeiten.trim()}")
                if (neueHinweise.isNotBlank()) add("Neue Hinweise: ${neueHinweise.trim()}")
            }.joinToString("\n")

            onSave(
                ziel,
                finalesDatum,
                uhrzeit,
                protokollNotiz,
                fotoUri,
                istWartung,
                titel.ifBlank { if (istWartung) "Wartung" else "Nacharbeit" },
                if (istWartung) bpIntervallText(intervall, intervallEinheit) else "",
                materialMitNachkauf,
                problemMitProtokoll,
                seriennummer,
                standort,
                gegebenheiten
            )
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.96f)
                .padding(horizontal = 6.dp),
            colors = CardDefaults.cardColors(containerColor = CardBackground),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (eintrag == null) "Wartung / Nacharbeit" else "Wartung / Nacharbeit bearbeiten",
                            color = TextWhite,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Frage ${frageSchritt + 1} von ${maxSchritt + 1} · ${schrittTitel[frageSchritt]}",
                            color = PrimaryOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = onDismiss) { Text("✕", color = TextGray, fontSize = 18.sp) }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    repeat(maxSchritt + 1) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (index <= frageSchritt) PrimaryOrange else CardBorder)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        when (frageSchritt) {
                            0 -> {
                                item {
                                    Text("Was möchtest du anlegen?", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text("Wähle aus, ob es eine geplante Wartung oder eine Nacharbeit ist.", color = TextGray, fontSize = 12.sp)
                                }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        AuswahlButton("Wartung", istWartung, Modifier.weight(1f).height(58.dp)) { istWartung = true }
                                        AuswahlButton("Nacharbeit", !istWartung, Modifier.weight(1f).height(58.dp)) { istWartung = false }
                                    }
                                }
                            }

                            1 -> {
                                item {
                                    PflichtText("Um welchen Kunden geht es?", fontSize = 18.sp)
                                    Text("Wähle zuerst den Kunden. Danach werden nur dessen Projekte angezeigt.", color = TextGray, fontSize = 12.sp)
                                }
                                item {
                                    if (verfuegbareKunden.isEmpty()) {
                                        InfoCard { Text("Es ist noch kein Kunde angelegt.", color = TextGray) }
                                    } else {
                                        val ausgewaehlter = verfuegbareKunden.firstOrNull { it.id == ausgewaehlteKundeId }
                                        InfoCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { kundenListeOffen = !kundenListeOffen }
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(if (ausgewaehlter == null) "○" else "●", color = PrimaryOrange, fontSize = 20.sp)
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(ausgewaehlter?.name ?: "Kunde auswählen", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(ausgewaehlter?.adresse?.ifBlank { ausgewaehlter.telefon } ?: "Antippen zum Öffnen", color = TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                BpAufklappChevron(kundenListeOffen)
                                            }
                                        }
                                    }
                                }
                                if (kundenListeOffen && verfuegbareKunden.isNotEmpty()) {
                                    item { DarkTextField(kundenSuche, { kundenSuche = it }, "Kunde suchen") }
                                    val sichtbareKunden = verfuegbareKunden.filter { k ->
                                        kundenSuche.isBlank() || k.name.contains(kundenSuche, true) || k.adresse.contains(kundenSuche, true) || k.telefon.contains(kundenSuche, true) || k.email.contains(kundenSuche, true)
                                    }
                                    if (sichtbareKunden.isEmpty()) {
                                        item { Text("Kein Kunde gefunden.", color = TextGray, fontSize = 12.sp) }
                                    } else {
                                        items(sichtbareKunden.take(20)) { k ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        ausgewaehlteKundeId = k.id
                                                        kundenListeOffen = false
                                                        kundenSuche = ""
                                                        projektListeOffen = true
                                                        ausgewProjektId = ""
                                                    }
                                                    .background(if (ausgewaehlteKundeId == k.id) PrimaryOrange.copy(alpha = 0.14f) else CardBackground, RoundedCornerShape(14.dp))
                                                    .border(1.dp, if (ausgewaehlteKundeId == k.id) PrimaryOrange.copy(alpha = 0.45f) else CardBorder, RoundedCornerShape(14.dp))
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(if (ausgewaehlteKundeId == k.id) "●" else "○", color = PrimaryOrange, fontSize = 20.sp)
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(k.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(k.adresse.ifBlank { k.telefon }.ifBlank { k.email }, color = TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            2 -> {
                                item {
                                    PflichtText("Zu welchem Projekt gehört der Einsatz?", fontSize = 18.sp)
                                    Text("Es werden nur Projekte des ausgewählten Kunden angezeigt.", color = TextGray, fontSize = 12.sp)
                                }
                                item {
                                    if (gefilterteProjekte.isEmpty()) {
                                        InfoCard { Text("Für diesen Kunden gibt es noch kein Projekt. Bitte zuerst ein Projekt anlegen.", color = TextGray) }
                                    } else {
                                        val ausgewaehltesProjekt = gefilterteProjekte.firstOrNull { it.id == ausgewProjektId }
                                        InfoCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { projektListeOffen = !projektListeOffen }
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(if (ausgewaehltesProjekt == null) "○" else "●", color = PrimaryOrange, fontSize = 20.sp)
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(ausgewaehltesProjekt?.name ?: "Projekt auswählen", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(ausgewaehltesProjekt?.standort?.ifBlank { ausgewaehltesProjekt.status } ?: "Antippen zum Öffnen", color = TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                BpAufklappChevron(projektListeOffen)
                                            }
                                        }
                                    }
                                }
                                if (projektListeOffen && projekte.isNotEmpty()) {
                                    item { DarkTextField(projektSuche, { projektSuche = it }, "Projekt suchen") }
                                    val sichtbareProjekte = gefilterteProjekte.filter { p ->
                                        projektSuche.isBlank() || p.name.contains(projektSuche, true) || p.standort.contains(projektSuche, true) || p.kundeName.contains(projektSuche, true)
                                    }
                                    if (sichtbareProjekte.isEmpty()) {
                                        item { Text("Kein Projekt gefunden.", color = TextGray, fontSize = 12.sp) }
                                    } else {
                                        items(sichtbareProjekte.take(12)) { p ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        ausgewProjektId = p.id
                                                        projektListeOffen = false
                                                        projektSuche = ""
                                                    }
                                                    .background(if (ausgewProjektId == p.id) PrimaryOrange.copy(alpha = 0.14f) else CardBackground, RoundedCornerShape(14.dp))
                                                    .border(1.dp, if (ausgewProjektId == p.id) PrimaryOrange.copy(alpha = 0.45f) else CardBorder, RoundedCornerShape(14.dp))
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(if (ausgewProjektId == p.id) "●" else "○", color = PrimaryOrange, fontSize = 20.sp)
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(p.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(p.standort.ifBlank { p.status }, color = TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            3 -> {
                                item {
                                    PflichtText(if (istWartung) "Wann ist der nächste Einsatz?" else "Wann soll die Nacharbeit stattfinden?", fontSize = 18.sp)
                                    Text("Titel und Datum sind Pflichtfelder.", color = TextGray, fontSize = 12.sp)
                                }
                                item { DarkTextField(titel, { titel = it }, if (istWartung) "Titel z. B. Wartung Waschmaschine" else "Titel z. B. Nacharbeit Klingelanlage", pflicht = true) }
                                item { DatumAuswahlFeld(datum, { datum = it }, if (istWartung) "Nächster Einsatz" else "Datum", pflicht = true) }
                                item {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        DarkTextField(uhrzeit, { uhrzeit = it }, "Uhrzeit", modifier = Modifier.weight(1f))
                                        Button(
                                            onClick = {
                                                val jetzt = Calendar.getInstance()
                                                android.app.TimePickerDialog(
                                                    context,
                                                    { _, stunde, minute -> uhrzeit = "%02d:%02d".format(stunde, minute) },
                                                    jetzt.get(Calendar.HOUR_OF_DAY),
                                                    jetzt.get(Calendar.MINUTE),
                                                    true
                                                ).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.width(68.dp).heightIn(min = 56.dp)
                                        ) { Text("🕒", fontSize = 18.sp) }
                                    }
                                }
                                if (istWartung) item {
                                    InfoCard {
                                        Text("Wartungsintervall", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            DarkTextField(intervall, { intervall = it.filter { c -> c.isDigit() }.take(3) }, "Alle", numpad = true, modifier = Modifier.weight(0.8f))
                                            Column(Modifier.weight(1.6f)) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                                    listOf("Wochen", "Monate", "Jahre").forEach { einheitOption ->
                                                        AuswahlButton(einheitOption, intervallEinheit == einheitOption, Modifier.weight(1f)) { intervallEinheit = einheitOption }
                                                    }
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Text("Beispiel: alle 2 Wochen oder alle 3 Monate", color = TextGray, fontSize = 11.sp)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Checkbox(checked = intervallAlsTerminUebernehmen, onCheckedChange = { intervallAlsTerminUebernehmen = it })
                                            Text("Diese Regelmäßigkeit auch als Termin übernehmen", color = TextGray, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            4 -> {
                                item { Text(if (istWartung) "Was wird gewartet oder geprüft?" else "Was muss nachgearbeitet werden?", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                                item { DarkTextField(problem, { problem = it }, if (istWartung) "Was wird gewartet? / Problem" else "Was ist nachzuarbeiten?", minHeight = 120.dp) }
                                if (istWartung) item { DarkTextField(seriennummer, { seriennummer = it }, "Seriennummer / Gerätedaten") }
                                item { DarkTextField(standort, { standort = it }, "Standort / Raum / Wohnung", minHeight = 78.dp) }
                                item { DarkTextField(gegebenheiten, { gegebenheiten = it }, "Gegebenheiten / Besonderheiten / Zugang", minHeight = 90.dp) }
                            }

                            5 -> {
                                item { Text(if (istWartung) "Was muss für den nächsten Einsatz vorbereitet werden?" else "Was ist für die Nacharbeit geplant?", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                                if (false && istWartung) item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.weight(1f)) {
                                            DarkTextField(vorOrtVon, { vorOrtVon = it }, "Vor Ort von")
                                            Spacer(Modifier.height(6.dp))
                                            OutlinedButton(
                                                onClick = {
                                                    val jetzt = Calendar.getInstance()
                                                    android.app.TimePickerDialog(
                                                        context,
                                                        { _, stunde, minute -> vorOrtVon = "%02d:%02d".format(stunde, minute) },
                                                        jetzt.get(Calendar.HOUR_OF_DAY),
                                                        jetzt.get(Calendar.MINUTE),
                                                        true
                                                    ).show()
                                                },
                                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.65f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange)
                                            ) { Text("🕒 Von wählen", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                        }
                                        Column(Modifier.weight(1f)) {
                                            DarkTextField(vorOrtBis, { vorOrtBis = it }, "Bis")
                                            Spacer(Modifier.height(6.dp))
                                            OutlinedButton(
                                                onClick = {
                                                    val jetzt = Calendar.getInstance()
                                                    android.app.TimePickerDialog(
                                                        context,
                                                        { _, stunde, minute -> vorOrtBis = "%02d:%02d".format(stunde, minute) },
                                                        jetzt.get(Calendar.HOUR_OF_DAY),
                                                        jetzt.get(Calendar.MINUTE),
                                                        true
                                                    ).show()
                                                },
                                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.65f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange)
                                            ) { Text("🕒 Bis wählen", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                        }
                                    }
                                }
                                if (false && istWartung) item {
                                    InfoCard {
                                        Text("Dauer", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            if (berechneteDauer.isNotBlank()) berechneteDauer else "Trage Von und Bis ein, dann berechnet BauPlanner die Dauer automatisch.",
                                            color = if (berechneteDauer.isNotBlank()) TextWhite else TextGray,
                                            fontSize = if (berechneteDauer.isNotBlank()) 20.sp else 13.sp,
                                            fontWeight = if (berechneteDauer.isNotBlank()) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                                if (istWartung) {
                                    item { DarkTextField(durchgefuehrteArbeiten, { durchgefuehrteArbeiten = it }, "Was soll beim nächsten Einsatz erledigt / geprüft / vorbereitet werden?", minHeight = 130.dp) }
                                    item { DarkTextField(notiz, { notiz = it }, "Vorbereitung, Hinweise oder offene Punkte für den nächsten Einsatz", minHeight = 95.dp) }
                                } else {
                                    item {
                                        InfoCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { nacharbeitPlanOffen = !nacharbeitPlanOffen }
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("🛠️", fontSize = 22.sp)
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text("Nacharbeitsplan", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                    Text("Was soll beim zukünftigen Termin vorbereitet und erledigt werden?", color = TextGray, fontSize = 12.sp)
                                                }
                                                BpAufklappChevron(nacharbeitPlanOffen)
                                            }
                                        }
                                    }
                                    if (nacharbeitPlanOffen) {
                                        item { DarkTextField(durchgefuehrteArbeiten, { durchgefuehrteArbeiten = it }, "Geplante Arbeiten / Arbeitsschritte", minHeight = 130.dp) }
                                        item { DarkTextField(notiz, { notiz = it }, "Vorbereitung / offene Rückfragen / Terminabsprache", minHeight = 95.dp) }
                                    }
                                }
                            }

                            6 -> {
                                item {
                                    Text(if (istWartung) "Welches Material wurde genutzt?" else "Welches Material wird voraussichtlich benötigt?", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text(if (istWartung) "Wähle mehrere Materialien aus deiner globalen Materialliste aus und trage die Menge ein." else "Für Nacharbeit planst du Material vorab. Die Mengen sind eine Vorbereitung, keine fertige Abrechnung.", color = TextGray, fontSize = 12.sp)
                                }

                                item {
                                    InfoCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { materialListeOffen = !materialListeOffen }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("📦", fontSize = 22.sp)
                                            Spacer(Modifier.width(10.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text("Materialliste", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                Text(
                                                    if (ausgewaehlteMaterialNamen.isEmpty()) "Noch kein Material ausgewählt" else "${ausgewaehlteMaterialNamen.size} Material${if (ausgewaehlteMaterialNamen.size == 1) "" else "ien"} ausgewählt",
                                                    color = TextGray,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            BpAufklappChevron(materialListeOffen)
                                        }
                                    }
                                }

                                if (materialListeOffen) {
                                    item { DarkTextField(materialSuche, { materialSuche = it }, "Material suchen") }
                                    val sichtbaresMaterial = materialKatalog.filter { gm ->
                                        materialSuche.isBlank() || gm.name.contains(materialSuche, true) || gm.gruppe.contains(materialSuche, true) || gm.barcode.contains(materialSuche, true)
                                    }
                                    if (sichtbaresMaterial.isEmpty()) {
                                        item { Text("Kein Material gefunden. Du kannst unten ein freies Material als Notiz eintragen.", color = TextGray, fontSize = 12.sp) }
                                    } else {
                                        items(sichtbaresMaterial.take(20)) { gm ->
                                            val istAusgewaehlt = ausgewaehlteMaterialNamen.contains(gm.name)
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(if (istAusgewaehlt) PrimaryOrange.copy(alpha = 0.12f) else CardBackground, RoundedCornerShape(14.dp))
                                                    .border(1.dp, if (istAusgewaehlt) PrimaryOrange.copy(alpha = 0.5f) else CardBorder, RoundedCornerShape(14.dp))
                                                    .padding(12.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(if (istAusgewaehlt) "●" else "○", color = PrimaryOrange, fontSize = 20.sp)
                                                    Spacer(Modifier.width(10.dp))
                                                    Column(Modifier.weight(1f)) {
                                                        Text(gm.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("${gm.gruppe} · Bestand: ${gm.bestand} ${gm.standardEinheit}", color = TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    TextButton(
                                                        onClick = {
                                                            if (istAusgewaehlt) {
                                                                ausgewaehlteMaterialNamen.remove(gm.name)
                                                                materialMengen.remove(gm.name)
                                                            } else {
                                                                ausgewaehlteMaterialNamen.add(gm.name)
                                                                materialMengen[gm.name] = "1"
                                                            }
                                                        }
                                                    ) { Text(if (istAusgewaehlt) "Entfernen" else "Hinzufügen", color = PrimaryOrange, fontSize = 12.sp) }
                                                }

                                                if (istAusgewaehlt) {
                                                    Spacer(Modifier.height(8.dp))
                                                    DarkTextField(
                                                        materialMengen[gm.name] ?: "1",
                                                        { materialMengen[gm.name] = it.filter { c -> c.isDigit() }.take(4) },
                                                        "Menge in ${gm.standardEinheit}",
                                                        numpad = true
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (ausgewaehlteMaterialNamen.isNotEmpty()) {
                                    item {
                                        InfoCard {
                                            Text("Ausgewählt", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Spacer(Modifier.height(6.dp))
                                            ausgewaehlteMaterialNamen.forEach { name ->
                                                Text("${materialMengen[name]?.ifBlank { "1" } ?: "1"}× $name", color = TextWhite, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }

                                item { DarkTextField(material, { material = it }, if (istWartung) "Sonstiges Material / Freitext optional" else "Sonstiges geplantes Material / Freitext optional", minHeight = 80.dp) }
                                if (!istWartung) {
                                    item {
                                        InfoCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { nacharbeitMaschinenOffen = !nacharbeitMaschinenOffen }
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("⚙️", fontSize = 22.sp)
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text("Maschinen & Werkzeug", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                    Text(if (maschinen.isBlank()) "Noch nichts eingetragen" else maschinen, color = TextGray, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                                BpAufklappChevron(nacharbeitMaschinenOffen)
                                            }
                                        }
                                    }
                                    if (nacharbeitMaschinenOffen) item { DarkTextField(maschinen, { maschinen = it }, "Welche Maschinen / Werkzeuge werden benötigt?", minHeight = 100.dp) }
                                }
                                item { Text("Ersatzmaterial / Nachkauf erforderlich?", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        AuswahlButton("Nein", !ersatzmaterialNoetig, Modifier.weight(1f)) { ersatzmaterialNoetig = false }
                                        AuswahlButton("Ja", ersatzmaterialNoetig, Modifier.weight(1f)) { ersatzmaterialNoetig = true }
                                    }
                                }
                                if (ersatzmaterialNoetig) item { DarkTextField(nachkaufMaterial, { nachkaufMaterial = it }, "Was muss nachgekauft werden?", minHeight = 90.dp) }
                            }

                            7 -> {
                                item {
                                    Text(if (istWartung) "Gibt es Hinweise für die Zukunft?" else "Was muss vor der Nacharbeit beachtet werden?", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text(if (istWartung) "Bei Nein bleibt die Abfrage kurz. Bei Ja kannst du Probleme oder Hinweise notieren." else "Notiere Risiken, Zugang, Freigaben oder Dinge, die vor dem Termin geklärt werden müssen.", color = TextGray, fontSize = 12.sp)
                                }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        AuswahlButton("Nein", !gibtHinweise, Modifier.weight(1f)) {
                                            gibtHinweise = false
                                            neueHinweise = ""
                                            if (istWartung) notiz = ""
                                        }
                                        AuswahlButton("Ja", gibtHinweise, Modifier.weight(1f)) { gibtHinweise = true }
                                    }
                                }
                                if (gibtHinweise) {
                                    item { DarkTextField(neueHinweise, { neueHinweise = it }, if (istWartung) "Probleme oder neue Hinweise für die Zukunft" else "Hinweise / Risiken / noch zu klären", minHeight = 130.dp) }
                                    if (istWartung) item { DarkTextField(notiz, { notiz = it }, "Zusätzliche Notiz / Hinweise", minHeight = 100.dp) }
                                }
                            }

                            8 -> {
                                item { Text("Möchtest du ein Foto hinzufügen?", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                                if (fotoUri.isNotBlank()) {
                                    item { FotoVorschau(uriString = fotoUri, modifier = Modifier.fillMaxWidth().height(210.dp)) }
                                }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(onClick = { kameraStarten() }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange), modifier = Modifier.weight(1f).heightIn(min = 50.dp), shape = RoundedCornerShape(12.dp)) { Text("Kamera") }
                                        Button(onClick = { fotoLauncher.launch("image/*") }, colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray), modifier = Modifier.weight(1f).heightIn(min = 50.dp), shape = RoundedCornerShape(12.dp)) { Text("Galerie") }
                                    }
                                }
                                if (fotoUri.isNotBlank()) item { OutlinedButton(onClick = { fotoUri = "" }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red), border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color.Red)), shape = RoundedCornerShape(12.dp)) { Text("Bild löschen") } }
                            }

                            9 -> {
                                item { Text("Zusammenfassung", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                                item {
                                    InfoCard {
                                        InfoText("Typ", if (istWartung) "Wartung" else "Nacharbeit")
                                        InfoText("Projekt", projekt?.name ?: "Nicht gewählt")
                                        InfoText("Titel", titel.ifBlank { "Fehlt noch" })
                                        InfoText("Datum", datum.ifBlank { heutigesDatum() })
                                        InfoText("Uhrzeit", uhrzeit.ifBlank { "Nicht gesetzt" })
                                        if (istWartung) InfoText("Dauer", berechneteDauer.ifBlank { "Nicht gesetzt" })
                                        InfoText("Nachkauf", if (ersatzmaterialNoetig) nachkaufMaterial.ifBlank { "Ja" } else "Nein")
                                        if (!istWartung) InfoText("Maschinen", maschinen.ifBlank { "Nicht gesetzt" })
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { if (frageSchritt > 0) frageSchritt-- else onDismiss() },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGray),
                        border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(CardBorder)),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(if (frageSchritt == 0) "Abbrechen" else "Zurück") }

                    Button(
                        onClick = { if (frageSchritt < maxSchritt) frageSchritt++ else speichern() },
                        enabled = true,
                        modifier = Modifier.weight(1.25f).heightIn(min = 50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(if (frageSchritt < maxSchritt) "Weiter" else "Speichern", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
