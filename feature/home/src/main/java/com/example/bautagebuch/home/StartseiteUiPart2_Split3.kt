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

// Aufgeteilt aus StartseiteUiPart2.kt – Teil 3 von 3. Funktional unverändert.





@Composable
fun KundenListenKarte(
    kunde: Kunde,
    projekte: List<BauProjekt>,
    bearbeitungsModus: Boolean,
    ausgewaehlteKunden: MutableList<String>,
    onKundeClick: (Kunde) -> Unit,
    onKundeLongClick: (Kunde) -> Unit,
    onKundeFavorit: (Kunde) -> Unit,
    tutorialHighlight: Boolean = false
) {
    val context = LocalContext.current
    val kundenProjekte = projekte.filter { it.kundeName == kunde.name || it.ansprechpartner == kunde.name }
    val wartungen = kundenProjekte.count { it.wiedervorlageAktiv }
    val statusText = when {
        kunde.istArchiviert -> "Archiviert"
        kunde.baustellenStatus.isNotBlank() -> kunde.baustellenStatus
        kundenProjekte.isNotEmpty() -> "Aktiv"
        else -> "Angebot"
    }
    val adresse = kunde.adresse.ifBlank { kunde.objektAdresse }.ifBlank { "Keine Adresse" }
    val nummer = kundenNummerAnzeige(kunde)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    if (bearbeitungsModus) {
                        if (ausgewaehlteKunden.contains(kunde.id)) ausgewaehlteKunden.remove(kunde.id) else ausgewaehlteKunden.add(kunde.id)
                    } else onKundeClick(kunde)
                },
                onLongClick = { onKundeLongClick(kunde) }
            ),
        colors = CardDefaults.cardColors(containerColor = if (tutorialHighlight) PrimaryOrange.copy(alpha = 0.10f) else CardBackground),
        border = BorderStroke(if (tutorialHighlight) 2.dp else 1.dp, if (tutorialHighlight) PrimaryOrange else CardBorder),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                KundenLogoAnzeige(kunde = kunde, modifier = Modifier.size(58.dp), rund = true)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = kunde.name.ifBlank { "Kunde" },
                            color = TextWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (kunde.istFavorit) Text("★", color = PrimaryOrange, fontSize = 16.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(nummer, color = TextGray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📍", fontSize = 12.sp, color = PrimaryOrange)
                        Spacer(Modifier.width(4.dp))
                        Text(adresse, color = TextGray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KundenStatusBadge(statusText)
                    if (bearbeitungsModus) {
                        Text(if (ausgewaehlteKunden.contains(kunde.id)) "✓" else "○", color = PrimaryOrange, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Box(
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(PrimaryOrange.copy(alpha = 0.10f)).clickable { onKundeClick(kunde) },
                            contentAlignment = Alignment.Center
                        ) { Text("›", color = PrimaryOrange, fontSize = 25.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            HorizontalDivider(color = CardBorder.copy(alpha = 0.85f), thickness = 0.6.dp)

            if (wartungen > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KundenMiniInfo("🔧", "$wartungen offen")
                    Spacer(Modifier.weight(1f))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KundenActionChip(
                    icon = "☎",
                    label = "Anrufen",
                    enabled = kunde.telefon.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { starteAnruf(context, kunde.telefon) }
                KundenActionChip(
                    icon = "✉",
                    label = "E-Mail",
                    enabled = kunde.email.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { starteEmail(context, kunde.email) }
                KundenActionChip(
                    icon = "📍",
                    label = "Standort",
                    enabled = adresse != "Keine Adresse",
                    modifier = Modifier.weight(1f)
                ) { starteNavigation(context, adresse) }
            }
        }
    }
}

@Composable
private fun KundenActionChip(
    icon: String,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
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

private fun kundenNummerAnzeige(kunde: Kunde): String {
    val nummerFeld = kunde.eigeneFelder.firstOrNull { it.titel.contains("kundennummer", true) || it.titel.equals("Kundennummer", true) }?.wert.orEmpty()
    if (nummerFeld.isNotBlank()) return nummerFeld
    val ziffern = kunde.id.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
    return "KDN-$ziffern"
}

@Composable
fun KundenMiniInfo(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 14.sp)
        Spacer(Modifier.width(4.dp))
        Text(text, color = TextGray, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}


@Composable
fun KundenStatusBadge(text: String) {
    val bg = when (text) { "Aktiv" -> Color(0xFFE5F6DD); "In Arbeit" -> Color(0xFFFFF0C8); else -> Color(0xFFE8F1FF) }
    val fg = when (text) { "Aktiv" -> Color(0xFF2F7D32); "In Arbeit" -> Color(0xFF9B6500); else -> Color(0xFF2866C7) }
    Surface(color = bg, shape = RoundedCornerShape(10.dp)) {
        Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
    }
}


@Composable
fun InfoPill(icon: String, text: String, warn: Boolean = false) {
    Surface(color = if (warn) Color(0xFFFFF1E8) else BauBackground, border = BorderStroke(1.dp, if (warn) Color(0xFFFFD0BB) else BauBorder), shape = RoundedCornerShape(9.dp)) {
        Row(Modifier.padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = if (warn) PrimaryOrange else BauTextMuted, fontSize = 10.5.sp)
            Spacer(Modifier.width(4.dp))
            Text(text, color = if (warn) PrimaryOrange else BauTextMuted, fontSize = 10.5.sp, fontWeight = if (warn) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}