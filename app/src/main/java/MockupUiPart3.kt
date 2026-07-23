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

// Aufgeteilt aus MockupUiPart3.kt – Teil 1 von 3. Funktional unverändert.

@Composable
fun BpMockKundenStartseite(
    modifier: Modifier = Modifier,
    kunden: List<Kunde>,
    projekte: List<BauProjekt>,
    benutzerName: String = "BauPlanner",
    heutigeTermine: List<String> = emptyList(),
    onHeuteTerminClick: () -> Unit = {},
    sucheAktiv: Boolean,
    suchText: String,
    onSuchText: (String) -> Unit,
    onSucheSchliessen: () -> Unit,
    bearbeitungsModus: Boolean = false,
    ausgewaehlteKunden: MutableList<String> = mutableListOf(),
    onKundeLongClick: (Kunde) -> Unit = {},
    onKundeClick: (Kunde) -> Unit,
    onKundeEdit: (Kunde) -> Unit,
    onKundeFavorit: (Kunde) -> Unit,
    onKundeArchiv: (Kunde) -> Unit,
    onKundeDelete: (Kunde) -> Unit
) {
    var filter by remember { mutableStateOf("Alle") }
    fun kp(k: Kunde) = projekte.filter { it.kundeName == k.name || it.ansprechpartner == k.name }
    val liste = kunden.filter { !it.istArchiviert }.filter { k ->
        val matches = suchText.isBlank() || k.name.contains(suchText, true) || k.adresse.contains(suchText, true)
        val byFilter = when (filter) {
            "Mit Projekten" -> kp(k).isNotEmpty()
            "Offene Wartung" -> kp(k).any { it.wiedervorlageAktiv }
            "Heute" -> kp(k).any { it.naechsterTermin.isNotBlank() }
            else -> true
        }
        matches && byFilter
    }
    LazyColumn(modifier.fillMaxSize().background(BpBg).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(top = 14.dp, bottom = 112.dp)) {
        item {
            BpHeader(actionText = "+  Kunde") { }
            Spacer(Modifier.height(14.dp))
            Text("Kunden", color = BpText, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Deine Kundenübersicht", color = BpMuted, fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            BpSearch(suchText, onSuchText, "Kunden suchen...")
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("Alle", "Mit Projekten", "Offene Wartung", "Heute").forEach { f ->
                    BpMiniChip(if (f == "Alle") "☰  Alle" else if (f == "Heute") "□  Heute" else f, filter == f) { filter = f }
                }
            }
        }
        items(liste) { kunde ->
            BpCustomerCard(kunde, kp(kunde), onClick = { onKundeClick(kunde) }, onLong = { onKundeLongClick(kunde) })
        }
        if (liste.isEmpty()) item { BpCardBox { Text("Keine passenden Kunden gefunden.", color = BpMuted) } }
    }
}


@Composable
fun BpCustomerCard(kunde: Kunde, projekte: List<BauProjekt>, onClick: () -> Unit, onLong: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLong),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BpCard),
        border = BorderStroke(1.dp, BpLine),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(62.dp).background(Color(0xFFEFEFEF), CircleShape), contentAlignment = Alignment.Center) {
                Text(kunde.name.take(1).uppercase(), color = BpText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(kunde.name, color = BpText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    BpStatusChip(kunde.baustellenStatus.ifBlank { "Aktiv" }, if (kunde.baustellenStatus.contains("arbeit", true)) "orange" else "green")
                }
                Text(adresseMitPlz(kunde.adresse, kunde.plz).ifBlank { "Adresse nicht hinterlegt" }, color = BpMuted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    BpSmallInfo("▣", "${projekte.size} Projekte")
                    BpSmallInfo("□", if (projekte.any { it.naechsterTermin.isNotBlank() }) "1 Termin heute" else "kein Termin")
                    BpSmallInfo("◇", if (projekte.any { it.kalkulationIstFestpreis }) "Festpreis" else "Std.-Preis")
                }
            }
            Text("›", color = PrimaryOrange, fontSize = 34.sp)
        }
    }
}


@Composable
fun BpSmallInfo(icon: String, text: String) {
    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFBFBFB), border = BorderStroke(1.dp, BpLine)) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = PrimaryOrange, fontSize = 13.sp)
            Spacer(Modifier.width(5.dp))
            Text(text, color = BpMuted, fontSize = 12.sp, maxLines = 1)
        }
    }
}


@Composable
fun BpMockKalenderSeite(
    modifier: Modifier = Modifier,
    termine: List<KalenderTermin>,
    bearbeitungsModus: Boolean = false,
    onTerminDelete: (KalenderTermin) -> Unit,
    onTerminErledigt: (KalenderTermin) -> Unit
) {
    val liste = if (termine.isNotEmpty()) termine else listOf(
        KalenderTermin("demo1", "", "Hr. Müller", "Vor-Ort-Termin", "Heute", "08:30", "Musterstraße 12, 12345 Berlin", "60 Min.", false),
        KalenderTermin("demo2", "", "Fr. Schmitt", "Angebot vor Ort", "Heute", "11:00", "Ahornweg 7, 12345 Berlin", "90 Min.", false),
        KalenderTermin("demo3", "", "TechHub GmbH", "Nachkontrolle", "Heute", "14:30", "Hauptstraße 45, 12345 Berlin", "45 Min.", false)
    )
    LazyColumn(modifier.fillMaxSize().background(BpBg).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(top = 14.dp, bottom = 112.dp)) {
        item {
            BpHeader(actionText = "+  Termin") { }
            Spacer(Modifier.height(14.dp))
            Text("Termine", color = BpText, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Alle Termine und heutigen Einsätze", color = BpMuted, fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(14.dp), color = BpCard, border = BorderStroke(1.dp, BpLine)) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("□", color = PrimaryOrange, fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Text("Heute, 27. Mai 2026", color = BpText, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(12.dp))
                    Text("▾", color = PrimaryOrange)
                }
            }
        }
        items(liste) { t -> BpAppointmentCard(t) }
        item { BpAddMoreCard("Noch etwas geplant?", "Erstelle einen neuen Termin oder füge\nspontan einen Einsatz hinzu.", "□") }
    }
}


@Composable
fun BpAppointmentCard(t: KalenderTermin) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(BpCard), border = BorderStroke(1.dp, BpLine), elevation = CardDefaults.cardElevation(2.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 104.dp)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(PrimaryOrange))
            Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp).fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Text(t.uhrzeit.ifBlank { "08:30" }, color = BpText, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(74.dp), maxLines = 1)
                Column(Modifier.weight(1f)) {
                    Text(t.kundenName.ifBlank { t.projektName }, color = BpText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
                    Text(t.projektName, color = BpMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                    Text("⌖  ${t.adresse.ifBlank { "Adresse nicht hinterlegt" }}", color = BpMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("◷  ${t.notiz.ifBlank { "60 Min." }}", color = BpMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("›", color = PrimaryOrange, fontSize = 30.sp)
                    Spacer(Modifier.height(22.dp))
                    BpStatusChip(if (t.erledigt) "Fertig" else "Geplant", "green")
                }
            }
        }
    }
}


@Composable
fun BpAddMoreCard(title: String, text: String, icon: String) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(BpCard), border = BorderStroke(1.dp, BpLine)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            BpIconCircle("", 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = BpText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text.replace("\n", " "), color = BpMuted, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text("›", color = PrimaryOrange, fontSize = 30.sp)
        }
    }
}
