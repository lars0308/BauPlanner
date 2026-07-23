package com.example.bautagebuch.ui.common

import com.example.bautagebuch.*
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
import androidx.compose.ui.graphics.SolidColor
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
fun ProjektLogoAnzeige(
    projekt: BauProjekt,
    modifier: Modifier = Modifier.size(64.dp),
    rund: Boolean = true
) {
    if (projekt.projektLogoUri.isNotBlank()) {
        ZuschneidbaresBildAusUri(
            uriString = projekt.projektLogoUri,
            modifier = modifier,
            rund = rund,
            scale = projekt.projektLogoScale.coerceAtLeast(0.70f),
            offsetX = projekt.projektLogoOffsetX,
            offsetY = projekt.projektLogoOffsetY,
            platzhalter = "Logo"
        )
    } else {
        Box(
            modifier = modifier.clip(if (rund) CircleShape else RoundedCornerShape(12.dp)).background(PrimaryOrange.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(projekt.name.take(1).uppercase(), color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}


@Composable
fun ProjektCard(
    projekt: BauProjekt,
    ausgewaehlt: Boolean,
    auswahlModus: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onEdit: () -> Unit,
    onArchive: () -> Unit = {},
    onDelete: () -> Unit = {},
    onErledigt: () -> Unit,
    onVerknuepfungClick: (() -> Unit)? = null,
    onNachweisClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var aufgeklappt by remember(projekt.id) { mutableStateOf(false) }
    val terminText = projekt.naechsterTermin.ifBlank { projekt.wiedervorlageDatum }.ifBlank { "Kein Termin" }
    val adresseText = projekt.objektAdresse.ifBlank { projekt.standort }.ifBlank { projekt.rechnungsAdresse }.ifBlank { "Keine Objektadresse" }
    val aufgabeText = projekt.beschreibung.ifBlank { projekt.wiedervorlageProblem }.ifBlank { "Keine Aufgabe hinterlegt" }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = { if (auswahlModus || ausgewaehlt) onClick() else onClick() }, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(containerColor = if (ausgewaehlt) PrimaryOrange.copy(alpha = 0.18f) else CardBackground),
        border = BorderStroke(1.dp, if (ausgewaehlt) PrimaryOrange else CardBorder),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                ProjektLogoAnzeige(projekt = projekt, modifier = Modifier.size(58.dp), rund = true)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            projekt.name.ifBlank { "Projekt" },
                            color = TextWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📍", fontSize = 12.sp, color = PrimaryOrange)
                        Spacer(Modifier.width(4.dp))
                        Text(adresseText, color = TextGray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📋", fontSize = 12.sp, color = PrimaryOrange)
                        Spacer(Modifier.width(4.dp))
                        Text(aufgabeText, color = TextGray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (auswahlModus) {
                        Text(if (ausgewaehlt) "✓" else "○", color = PrimaryOrange, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                    } else {
                        StatusBadge(projekt.status)
                    }
                    Box(
                        modifier = Modifier.size(38.dp).clip(CircleShape).background(PrimaryOrange.copy(alpha = 0.10f)).clickable { aufgeklappt = !aufgeklappt },
                        contentAlignment = Alignment.Center
                    ) { Text(if (aufgeklappt) "⌃" else "›", color = PrimaryOrange, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                }
            }

            HorizontalDivider(color = CardBorder.copy(alpha = 0.85f), thickness = 0.6.dp)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("📅", fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                Text(
                    terminText,
                    color = if (terminText != "Kein Termin") PrimaryOrange else TextGray,
                    fontSize = 14.sp,
                    fontWeight = if (terminText != "Kein Termin") FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ProjektActionChip("☎", "Anrufen", projekt.kundeTelefon.isNotBlank(), Modifier.weight(1f)) { starteAnruf(context, projekt.kundeTelefon) }
                ProjektActionChip("✉", "E-Mail", projekt.kundeEmail.isNotBlank(), Modifier.weight(1f)) { starteEmail(context, projekt.kundeEmail) }
                ProjektActionChip("📍", "Standort", adresseText != "Keine Objektadresse", Modifier.weight(1f)) { starteNavigation(context, adresseText) }
            }

            if (!projekt.istErledigt && !projekt.istArchiviert) {
                Surface(
                    color = PrimaryOrange.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onNachweisClick() }
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("📄", fontSize = 14.sp)
                        Spacer(Modifier.width(8.dp))
                        Text("Zum Nachweis", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (aufgeklappt) {
                Surface(color = DarkBackground.copy(alpha = 0.35f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, CardBorder)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Projektinfos", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Aufgabe: $aufgabeText", color = TextGray, fontSize = 13.sp)
                        Text("Adresse: $adresseText", color = TextGray, fontSize = 13.sp)
                        if (projekt.kundennummer.isNotBlank()) Text("Kundennummer: ${projekt.kundennummer}", color = TextGray, fontSize = 13.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1.2f).height(42.dp)) {
                        Text("Projekt öffnen", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    OutlinedButton(onClick = onEdit, border = BorderStroke(1.dp, CardBorder), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).height(42.dp)) {
                        Text("Bearbeiten", color = TextGray, fontSize = 13.sp)
                    }
                }

                if (projekt.wiedervorlageAktiv || projekt.istServiceProjekt) {
                    Surface(
                        color = PrimaryOrange.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().clickable { (onVerknuepfungClick ?: onClick)() }
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (projekt.istServiceProjekt) "🔧" else "↳", fontSize = 16.sp)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(if (projekt.istServiceProjekt) "Wartung offen" else "Nacharbeit offen", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (projekt.wiedervorlageDatum.isNotBlank()) Text(projekt.wiedervorlageDatum, color = TextGray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjektActionChip(icon: String, label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = if (enabled) PrimaryOrange.copy(alpha = 0.075f) else CardBackground,
        border = BorderStroke(1.dp, if (enabled) PrimaryOrange.copy(alpha = 0.22f) else CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(38.dp).clickable(enabled = enabled) { onClick() }
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(icon, color = if (enabled) PrimaryOrange else TextGray, fontSize = 14.sp)
            Spacer(Modifier.width(5.dp))
            Text(label, color = if (enabled) TextWhite else TextGray, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

