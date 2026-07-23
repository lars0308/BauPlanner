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
fun KundenFotosInhalt(
    projekte: List<BauProjekt>,
    fotos: List<KundenFoto>,
    onFotoDelete: (KundenFoto) -> Unit = {}
) {
    var filterProjekt by remember { mutableStateOf("Alle Fotos") }
    var filterOrdner by remember { mutableStateOf("Alle Ordner") }
    var zeigeOrdnerDialog by remember { mutableStateOf(false) }
    var neuerOrdnerName by remember { mutableStateOf("") }
    var fotoAuswahlAktiv by remember { mutableStateOf(false) }
    val ausgewaehlteFotos = remember { mutableStateListOf<String>() }
    val eigeneOrdner = remember { mutableStateListOf<String>() }

    val projektOptionen = listOf("Alle Fotos") + projekte.map { it.name }.distinct()
    val projektGefilterteFotos = fotos.filter { filterProjekt == "Alle Fotos" || it.projektName == filterProjekt }
    val sichtbareFotos = projektGefilterteFotos.filter { filterOrdner == "Alle Ordner" || it.ordner == filterOrdner }
    val ordnerGruppen = projektGefilterteFotos
        .groupBy { it.ordner.ifBlank { "Dokumentation" } }
        .toSortedMap()

    fun fotoKey(foto: KundenFoto) = "${foto.projektId}_${foto.quelle}_${foto.eintragId}_${foto.uri}"

    fun fotoAuswahlLeeren() {
        fotoAuswahlAktiv = false
        ausgewaehlteFotos.clear()
    }

    fun fotoAuswahlToggle(foto: KundenFoto) {
        val key = fotoKey(foto)
        if (ausgewaehlteFotos.contains(key)) ausgewaehlteFotos.remove(key) else ausgewaehlteFotos.add(key)
        fotoAuswahlAktiv = ausgewaehlteFotos.isNotEmpty()
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text("Projekte", color = TextGray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                projektOptionen.forEach { option ->
                    KompaktTabButton(
                        text = if (option == "Alle Fotos") "Alle (${fotos.size})" else option,
                        aktiv = filterProjekt == option
                    ) {
                        filterProjekt = option
                        filterOrdner = "Alle Ordner"
                        fotoAuswahlLeeren()
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (filterOrdner == "Alle Ordner") "Foto-Ordner" else filterOrdner,
                    color = TextWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (filterOrdner != "Alle Ordner") {
                    Text(
                        "Alle Ordner",
                        color = PrimaryOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            filterOrdner = "Alle Ordner"
                            fotoAuswahlLeeren()
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    "+ Ordner",
                    color = PrimaryOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { zeigeOrdnerDialog = true }
                )
            }
        }

        if (fotoAuswahlAktiv && ausgewaehlteFotos.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardBackground, RoundedCornerShape(12.dp))
                        .border(1.dp, PrimaryOrange.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${ausgewaehlteFotos.size} ausgewählt", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        sichtbareFotos
                            .filter { ausgewaehlteFotos.contains(fotoKey(it)) }
                            .forEach { onFotoDelete(it) }
                        fotoAuswahlLeeren()
                    }) { Text("Löschen", color = Color.Red, fontSize = 12.sp) }
                    TextButton(onClick = { fotoAuswahlLeeren() }) { Text("Abbrechen", color = TextGray, fontSize = 12.sp) }
                }
            }
        }

        if (filterOrdner == "Alle Ordner") {
            if (ordnerGruppen.isEmpty()) {
                item { InfoCard { Text("Noch keine Fotos vorhanden.", color = TextGray) } }
            } else {
                items(ordnerGruppen.keys.toList().chunked(2)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { ordner ->
                            BpFolderTile(
                                title = ordner,
                                subtitle = "${ordnerGruppen[ordner].orEmpty().size} Fotos",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    filterOrdner = ordner
                                    fotoAuswahlLeeren()
                                }
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            if (sichtbareFotos.isEmpty()) {
                item { InfoCard { Text("Noch keine Fotos in diesem Ordner.", color = TextGray) } }
            }
            items(sichtbareFotos.chunked(2)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { foto ->
                        val key = fotoKey(foto)
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(156.dp)
                                .combinedClickable(
                                    onClick = {
                                        if (fotoAuswahlAktiv || ausgewaehlteFotos.isNotEmpty()) fotoAuswahlToggle(foto)
                                    },
                                    onLongClick = {
                                        fotoAuswahlAktiv = true
                                        if (!ausgewaehlteFotos.contains(key)) ausgewaehlteFotos.add(key)
                                    }
                                ),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBackground),
                            border = BorderStroke(1.dp, if (ausgewaehlteFotos.contains(key)) PrimaryOrange else CardBorder)
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                FotoVorschau(
                                    foto.uri,
                                    Modifier
                                        .fillMaxWidth()
                                        .height(96.dp)
                                        .align(Alignment.TopCenter)
                                )
                                Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                                    Text(foto.typ, color = PrimaryOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(foto.projektName, color = TextWhite, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (fotoAuswahlAktiv || ausgewaehlteFotos.contains(key)) {
                                    Text(
                                        if (ausgewaehlteFotos.contains(key)) "✓" else "○",
                                        color = PrimaryOrange,
                                        fontSize = 22.sp,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    if (zeigeOrdnerDialog) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigeOrdnerDialog = false },
            modifier = Modifier.fillMaxWidth(0.96f),
            containerColor = CardBackground,
            title = { Text("Foto-Ordner anlegen", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Lege einen eigenen Ordner an, z. B. Fotos Baustellenbesichtigung, Mängel Bad oder Übergabe.", color = TextGray, fontSize = 13.sp)
                    DarkTextField(neuerOrdnerName, { neuerOrdnerName = it }, "Ordnername")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = neuerOrdnerName.trim()
                        if (name.isNotBlank() && !eigeneOrdner.contains(name)) eigeneOrdner.add(name)
                        if (name.isNotBlank()) filterOrdner = name
                        neuerOrdnerName = ""
                        zeigeOrdnerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Anlegen") }
            },
            dismissButton = {
                TextButton(onClick = { zeigeOrdnerDialog = false }) { Text("Abbrechen", color = TextGray) }
            }
        )
    }
}


@Composable
fun KundenHistorieInhalt(
    projekte: List<BauProjekt>,
    tagebuchMappen: Map<String, List<TagebuchEintrag>>,
    materialMappen: Map<String, List<MaterialEintrag>>
) {
    val eintraege = buildList {
        projekte.forEach { p ->
            add("Projekt: ${p.name} · Status: ${p.status}")
            val tagebuch = tagebuchMappen[p.id].orEmpty()
            if (tagebuch.isNotEmpty()) add("${tagebuch.size} Tagebucheinträge in ${p.name}")
            val material = materialMappen[p.id].orEmpty()
            if (material.isNotEmpty()) add("${material.size} Materialpositionen in ${p.name}")
            if (p.istArchiviert) add("Projekt abgeschlossen/archiviert: ${p.name}")
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        if (eintraege.isEmpty()) {
            item { InfoCard { Text("Noch keine Historie vorhanden.", color = TextGray) } }
        }
        items(eintraege) { e ->
            InfoCard {
                Text(e, color = TextWhite, fontSize = 13.sp)
            }
        }
    }
}


@Composable
fun EigenesFeldAnzeige(feld: EigenesFeld) {
    val context = LocalContext.current
    val icon = when (feld.typ) {
        "Telefon" -> "☎"
        "E-Mail" -> "✉"
        "Adresse" -> "📍"
        else -> "•"
    }
    Text(feld.titel, color = PrimaryOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    if (feld.typ == "Telefon") {
        KontaktZeile(icon, feld.wert) { starteAnruf(context, feld.wert) }
    } else if (feld.typ == "E-Mail") {
        KontaktZeile(icon, feld.wert) { starteEmail(context, feld.wert) }
    } else if (feld.typ == "Adresse") {
        KontaktZeile(icon, feld.wert) { starteNavigation(context, feld.wert) }
    } else {
        Text(feld.wert.ifBlank { "Kein Wert" }, color = TextGray, fontSize = 13.sp)
    }
    Spacer(Modifier.height(8.dp))
}


@Composable
fun KontaktZeile(
    icon: String,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PrimaryOrange.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .border(1.dp, PrimaryOrange.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 14.sp)
        Spacer(Modifier.width(10.dp))
        Text(label, color = PrimaryOrange, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        Text("Öffnen", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}


fun ServiceAuftrag.toProjekt(): BauProjekt {
    return BauProjekt(
        id = System.currentTimeMillis().toString(),
        name = "Service: $titel",
        standort = adresse,
        beschreibung = beschreibung,
        ansprechpartner = kundeName,
        kundeName = kundeName,
        kundeEmail = kundeEmail,
        kundeTelefon = kundeTelefon,
        objektAdresse = adresse,
        rechnungsAdresse = adresse,
        status = "In Arbeit",
        istServiceProjekt = true
    )
}


fun datumZuMillisOderNull(datum: String): Long? {
    return try {
        val teile = datum.split(".")
        if (teile.size < 3) return null
        Calendar.getInstance().apply {
            set(Calendar.YEAR, teile[2].toInt())
            set(Calendar.MONTH, teile[1].toInt() - 1)
            set(Calendar.DAY_OF_MONTH, teile[0].toInt())
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    } catch (_: Exception) {
        null
    }
}


fun istMehrAlsFuenfTageVergangen(datum: String): Boolean {
    val zeit = datumZuMillisOderNull(datum) ?: return false
    val heute = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return zeit < heute - 5L * 24L * 60L * 60L * 1000L
}


fun istDatumFaellig(datum: String): Boolean {
    return try {
        val parts = datum.split(".")
        if (parts.size != 3) return false
        val d = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, parts[0].toInt())
            set(Calendar.MONTH, parts[1].toInt() - 1)
            set(Calendar.YEAR, parts[2].toInt())
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        d.timeInMillis <= System.currentTimeMillis()
    } catch (_: Exception) {
        false
    }
}


fun ermittleHeutigeTerminHinweise(
    projekte: List<BauProjekt>,
    termineMappen: Map<String, List<TerminEintrag>>
): List<String> {
    val heute = heutigesDatum()

    val ausTerminen = termineMappen.flatMap { (projektId, termine) ->
        val projekt = projekte.firstOrNull { it.id == projektId }
        termine.filter { it.datum == heute && !it.erledigt }.map { termin ->
            val uhrzeit = termin.notizen
                .split(" ", "\n", "\t")
                .firstOrNull { it.contains(":") }
                .orEmpty()
            val projektName = projekt?.name?.ifBlank { termin.gewerk } ?: termin.gewerk.ifBlank { "Termin" }
            if (uhrzeit.isNotBlank()) {
                "📅 Heute: $projektName – $uhrzeit Uhr"
            } else {
                "📅 Heute: $projektName"
            }
        }
    }

    val ausProjektTerminen = projekte
        .filter { projekt ->
            val hatErledigtenTerminHeute = termineMappen[projekt.id].orEmpty().any { it.datum == heute && it.erledigt }
            !projekt.istArchiviert &&
                    projekt.naechsterTermin.isNotBlank() &&
                    projekt.naechsterTermin.contains(heute) &&
                    !hatErledigtenTerminHeute
        }
        .map { projekt ->
            val uhrzeit = projekt.naechsterTermin
                .split(" ", "\n", "\t")
                .firstOrNull { it.contains(":") }
                .orEmpty()
            if (uhrzeit.isNotBlank()) {
                "📅 Heute: ${projekt.name} – $uhrzeit Uhr"
            } else {
                "📅 Heute: ${projekt.name}"
            }
        }

    return (ausTerminen + ausProjektTerminen).distinct()
}
