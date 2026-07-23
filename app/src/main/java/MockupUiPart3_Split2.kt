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
fun BpMockServiceSeite(
    modifier: Modifier,
    serviceAuftraege: List<ServiceAuftrag>,
    wartungProjekte: List<BauProjekt> = emptyList(),
    nacharbeitProjekte: List<BauProjekt> = emptyList(),
    onServiceClick: (ServiceAuftrag) -> Unit,
    onServiceEdit: (ServiceAuftrag) -> Unit,
    onServiceDelete: (ServiceAuftrag) -> Unit,
    onNacharbeitClick: (BauProjekt) -> Unit = {},
    onNacharbeitEdit: (BauProjekt) -> Unit = {},
    onNacharbeitDelete: (BauProjekt) -> Unit = {},
    onInProjektBuchen: (ServiceAuftrag) -> Unit
) {
    val demo = if (wartungProjekte.isNotEmpty()) wartungProjekte else nacharbeitProjekte
    LazyColumn(modifier.fillMaxSize().background(BpBg).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(top = 14.dp, bottom = 112.dp)) {
        item {
            BpHeader(actionText = "+  Wartung") { }
            Spacer(Modifier.height(14.dp))
            Text("Wartung", color = BpText, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Wartungen, Nacharbeiten und Wiedervorlagen", color = BpMuted, fontSize = 14.sp)
        }
        if (demo.isNotEmpty()) {
            items(demo) { p -> BpMaintenanceCard(p.name, p.kundeName.ifBlank { p.ansprechpartner }, p.wiedervorlageNotiz.ifBlank { p.beschreibung }, p.wiedervorlageDatum.ifBlank { p.naechsterTermin.ifBlank { "Heute" } }, p.status) }
        } else {
            item { BpMaintenanceCard("Heizungswartung", "Müller Hausverwaltung", "Jährliche Wartung der Heizungsanlage\nim Keller.", "20.05.2025", "Heute") }
            item { BpMaintenanceCard("Lüftungscheck", "Praxis Dr. Klein", "Filter prüfen und Lüftungsanlage\nauf Funktion kontrollieren.", "22.05.2025", "Offen") }
            item { BpMaintenanceCard("Nacharbeit Bad", "Familie Schneider", "Fugenausbesserung und Silikon\nersetzen an der Dusche.", "23.05.2025", "Wartet") }
            item { BpMaintenanceCard("Wiedervorlage Fenster", "Hausservice Weber", "Justierung der Fensterbeschläge\nim Obergeschoss.", "28.05.2025", "Fertig") }
        }
    }
}


@Composable
fun BpMaintenanceCard(title: String, customer: String, desc: String, date: String, status: String) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(BpCard), border = BorderStroke(1.dp, BpLine), elevation = CardDefaults.cardElevation(2.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            BpIconCircle("", 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text(title, color = BpText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(8.dp))
                    Text(date, color = BpMuted, fontSize = 12.sp, maxLines = 1)
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(customer, color = BpMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    BpStatusChip(status, if (status.contains("fertig", true)) "green" else "orange")
                }
                Spacer(Modifier.height(8.dp))
                Text(desc.replace("\n", " "), color = BpMuted, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}


@Composable
fun BpMockMaterialBereichSeite(
    modifier: Modifier,
    materialUnterTab: String,
    onMaterialUnterTab: (String) -> Unit,
    materialien: MutableList<GlobalMaterial>,
    sucheAktiv: Boolean,
    suchText: String,
    bearbeitungsModus: Boolean,
    ausgewaehlteMaterialien: MutableList<String> = mutableListOf(),
    onMaterialLongClick: (GlobalMaterial) -> Unit = {},
    onSuchText: (String) -> Unit,
    onSucheSchliessen: () -> Unit,
    onEdit: (GlobalMaterial) -> Unit,
    onDelete: (GlobalMaterial) -> Unit,
    onFotoAktion: (GlobalMaterial) -> Unit = {}
) {
    LazyColumn(modifier.fillMaxSize().background(BpBg).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(top = 14.dp, bottom = 112.dp)) {
        item {
            BpHeader(actionText = "+  Material") { }
            Spacer(Modifier.height(14.dp))
            Text("Material", color = BpText, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Globaler Materialbereich mit Bestand und Warnungen", color = BpMuted, fontSize = 14.sp)
        }
        item {
            val niedrige = materialien.count { !it.warnungIgnorieren && it.bestand in 1 until it.warnGrenze }
            BpWarnCard(
                if (niedrige > 0) "$niedrige Materialien" else "Alles im grünen Bereich",
                if (niedrige > 0) "mit niedrigem Bestand" else "kein Material niedrig",
                {}
            )
        }
        val liste = materialien.ifEmpty { mutableListOf(GlobalMaterial("Fußleisten MDF weiß", 4.5, gruppe = "Innenausbau")) }
        items(liste) { mat -> BpMaterialCard(mat, onClick = { onEdit(mat) }, onLong = { onMaterialLongClick(mat) }) }
    }
}


@Composable
fun BpMaterialCard(mat: GlobalMaterial, onClick: () -> Unit, onLong: () -> Unit) {
    val bestand = mat.bestand
    val einheit = mat.standardEinheit.ifBlank { "Stk" }
    val niedrig = !mat.warnungIgnorieren && bestand in 1 until mat.warnGrenze
    Card(modifier = Modifier.fillMaxWidth().heightIn(min = 92.dp).combinedClickable(onClick = onClick, onLongClick = onLong), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(BpCard), border = BorderStroke(1.dp, BpLine), elevation = CardDefaults.cardElevation(2.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(72.dp), contentAlignment = Alignment.Center) {
                if (mat.fotoUri.isNotBlank()) {
                    ZuschneidbaresBildAusUri(mat.fotoUri, Modifier.size(56.dp), rund = true, scale = mat.fotoScale, offsetX = mat.fotoOffsetX, offsetY = mat.fotoOffsetY, platzhalter = "Foto")
                } else {
                    Box(Modifier.size(56.dp).background(Color(0xFFEDEBE7), CircleShape), contentAlignment = Alignment.Center) { Text("—", color = BpMuted, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(mat.name, color = BpText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(mat.gruppe.ifBlank { "Sonstiges" }, color = BpMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bestand: $bestand $einheit", color = if (niedrig) PrimaryOrange else BpMuted, fontSize = 12.sp, fontWeight = if (niedrig) FontWeight.Bold else FontWeight.Normal)
                    if (niedrig) {
                        Spacer(Modifier.width(5.dp))
                        Text("!", color = PrimaryOrange, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${String.format("%.2f", mat.standardPreis)} €", color = PrimaryOrange, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(einheit, color = BpMuted, fontSize = 12.sp)
            }
        }
    }
}
