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

// Aufgeteilt aus EinstellungenPdfUtilsPart3.kt – Teil 1 von 2. Funktional unverändert.

@Composable
fun InfoZusammenfassung(label: String, wert: String, orange: Boolean = false, big: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextWhite, fontSize = if (big) 16.sp else 14.sp, fontWeight = if (big) FontWeight.Bold else FontWeight.Normal)
        Text(wert, color = if (orange) PrimaryOrange else TextWhite, fontSize = if (big) 22.sp else 14.sp, fontWeight = FontWeight.Bold)
    }
}


@Composable
fun StatusBadge(status: String) {
    val color = when (status) {
        "In Arbeit" -> PrimaryOrange
        "Nacharbeit" -> PrimaryOrange
        "Geplant" -> PlannedBlue
        else -> Color(0xFF009B45)
    }

    Row(
        modifier = Modifier.background(color.copy(alpha = 0.10f), shape = RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(6.dp).background(color, CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(text = status, color = color, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}


@Composable
fun UnterschriftenPad(
    triggerClear: Int,
    modifier: Modifier = Modifier,
    onBitmapChanged: (Bitmap?) -> Unit = {}
) {
    val linienZuege = remember { mutableStateListOf<List<Offset>>() }
    var aktuellerLinienZug by remember { mutableStateOf<List<Offset>>(emptyList()) }

    fun erstelleUnterschriftBitmap(zuege: List<List<Offset>>, breite: Int = 900, hoehe: Int = 260): Bitmap? {
        if (zuege.isEmpty()) return null
        val bitmap = Bitmap.createBitmap(breite, hoehe, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = Paint().apply {
            color = android.graphics.Color.BLACK
            strokeWidth = 7f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        val allePunkte = zuege.flatten()
        if (allePunkte.isEmpty()) return null
        val maxX = allePunkte.maxOf { it.x }.coerceAtLeast(1f)
        val maxY = allePunkte.maxOf { it.y }.coerceAtLeast(1f)
        val scaleX = breite / maxX
        val scaleY = hoehe / maxY

        zuege.forEach { zug ->
            if (zug.isNotEmpty()) {
                val path = android.graphics.Path()
                path.moveTo(zug.first().x * scaleX, zug.first().y * scaleY)
                for (i in 1 until zug.size) path.lineTo(zug[i].x * scaleX, zug[i].y * scaleY)
                canvas.drawPath(path, paint)
            }
        }
        return bitmap
    }

    LaunchedEffect(triggerClear) {
        if (triggerClear > 0) {
            linienZuege.clear()
            aktuellerLinienZug = emptyList()
            onBitmapChanged(null)
        }
    }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { startOffset -> aktuellerLinienZug = listOf(startOffset) },
                onDrag = { change, _ -> aktuellerLinienZug = aktuellerLinienZug + change.position },
                onDragEnd = {
                    if (aktuellerLinienZug.isNotEmpty()) linienZuege.add(aktuellerLinienZug)
                    aktuellerLinienZug = emptyList()
                    onBitmapChanged(erstelleUnterschriftBitmap(linienZuege))
                }
            )
        }
    ) {
        linienZuege.forEach { zug ->
            if (zug.isNotEmpty()) {
                val pfad = Path()
                pfad.moveTo(zug.first().x, zug.first().y)
                for (i in 1 until zug.size) pfad.lineTo(zug[i].x, zug[i].y)
                drawPath(pfad, color = Color.Black, style = Stroke(width = 5f))
            }
        }

        if (aktuellerLinienZug.isNotEmpty()) {
            val pfad = Path()
            pfad.moveTo(aktuellerLinienZug.first().x, aktuellerLinienZug.first().y)
            for (i in 1 until aktuellerLinienZug.size) pfad.lineTo(aktuellerLinienZug[i].x, aktuellerLinienZug[i].y)
            drawPath(pfad, color = PrimaryOrange, style = Stroke(width = 6f))
        }
    }
}


@Composable
fun BpPdfEinstellungenVorschau(settings: PdfSettings) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, Color(0xFFE6E2DD)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("PDF-Vorschau", color = BauTextDark, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .background(Color(0xFFF7F7F7), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (settings.logoUri.isNotBlank()) {
                            FotoVorschau(settings.logoUri, Modifier.size(44.dp))
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(settings.pdfTitel.ifBlank { "Leistungsnachweis" }, color = BauTextDark, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(settings.pdfUntertitel.ifBlank { "Baustellen-Dokumentation und Abnahme" }, color = BauTextMuted, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    BpPdfPreviewBox(settings.pdfFeldProjekt.ifBlank { "Projekt" }, "Projektname · Objektadresse · Leistungsdatum")
                    Spacer(Modifier.height(8.dp))
                    BpPdfPreviewBox(settings.pdfFeldKunde.ifBlank { "Kundendaten" }, "Name · Telefon · E-Mail · Rechnungsadresse")
                    Spacer(Modifier.height(8.dp))
                    BpPdfPreviewBox(settings.pdfFeldBeschreibung.ifBlank { "Beschreibung" }, "Hier stehen die ausgeführten Arbeiten.")
                    Spacer(Modifier.height(8.dp))
                    BpPdfPreviewBox(settings.pdfFeldAbrechnung.ifBlank { "Abrechnung" }, "Material · Arbeitszeit · Anfahrt · Gesamtbetrag")
                    Spacer(Modifier.height(8.dp))
                    BpPdfPreviewBox(settings.pdfFeldUnterschrift.ifBlank { "Abnahme / Unterschrift" }, "Unterschrift Kunde / Mieter")
                    Spacer(Modifier.weight(1f))
                    Text(
                        settings.fussText.ifBlank { "Vielen Dank." },
                        color = BauTextMuted,
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Diese Vorschau nutzt deine aktuellen PDF-Einstellungen.", color = BauTextMuted, fontSize = 12.sp)
        }
    }
}


@Composable
fun BpPdfPreviewBox(title: String, text: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFFE6E2DD), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text(title, color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        Text(text, color = BauTextMuted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
