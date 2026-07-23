package com.example.bautagebuch

import com.example.bautagebuch.ui.common.*
import com.example.bautagebuch.home.BpSafeActionButton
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
fun BpTodayOverviewCard(
    termine: List<String>,
    wartungen: List<BauProjekt>,
    onTerminClick: () -> Unit,
    onWartungClick: () -> Unit,
    onWartungProjektClick: (BauProjekt) -> Unit = { onWartungClick() }
) {
    // FIX100: Termine sind wieder ein eigener Startseiten-Punkt.
    // Wartung/Nacharbeit wird separat darunter angezeigt und nur, wenn heute wirklich etwas ansteht.
    // Der Parameter wartungen bleibt absichtlich in der Signatur, damit alte Aufrufe kompatibel bleiben.
    var termineOffen by remember(termine.size) { mutableStateOf(termine.isNotEmpty()) }
    val kundenKurz = remember(termine) {
        termine
            .map { it.replace("📅", "").trim() }
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(" · ")
    }

    BpCardBox(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { termineOffen = !termineOffen },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(38.dp).background(BpSoftOrange, CircleShape), contentAlignment = Alignment.Center) {
                Text("📅", color = PrimaryOrange, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("Heute · Termine", color = BpText, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                Text(
                    when {
                        termine.isEmpty() -> "Keine Termine heute"
                        kundenKurz.isNotBlank() -> kundenKurz
                        else -> "${termine.size} Termine heute"
                    },
                    color = if (termine.isEmpty()) BpMuted else PrimaryOrange,
                    fontSize = 12.5.sp,
                    fontWeight = if (termine.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(if (termine.isEmpty()) "0" else termine.size.toString(), color = PrimaryOrange, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(8.dp))
            BpAufklappChevron(termineOffen)
        }

        if (termineOffen) {
            Spacer(Modifier.height(8.dp))
            if (termine.isEmpty()) {
                BpHeuteMiniRow("Keine Termine heute", "Termin-Kalender öffnen", "›", onTerminClick)
            } else {
                termine.take(4).forEach { eintrag ->
                    BpHeuteMiniRow(
                        title = eintrag.replace("📅", "").trim().ifBlank { "Termin" },
                        subtitle = "Zum Termin-Kalender",
                        end = "›",
                        onClick = onTerminClick
                    )
                }
                if (termine.size > 4) {
                    BpHeuteMiniRow("+ ${termine.size - 4} weitere Termine", "Alle Termine anzeigen", "›", onTerminClick)
                }
            }
        }
    }
}

@Composable
fun BpWartungNacharbeitHeuteCard(
    eintraege: List<BauProjekt>,
    onWartungClick: () -> Unit,
    onWartungProjektClick: (BauProjekt) -> Unit = { onWartungClick() }
) {
    if (eintraege.isEmpty()) return

    var offen by remember(eintraege.size) { mutableStateOf(false) }
    val wartungen = eintraege.filter { it.status.equals("Wartung", true) || it.istServiceProjekt }
    val nacharbeiten = eintraege.filter { it.status.equals("Nacharbeit", true) || (!it.istServiceProjekt && !it.status.equals("Wartung", true)) }
    val kundenKurz = remember(eintraege) {
        eintraege
            .map { it.kundeName.ifBlank { it.ansprechpartner.ifBlank { it.standort } } }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
            .joinToString(" · ")
    }

    BpCardBox(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { offen = !offen },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(38.dp).background(BpSoftOrange, CircleShape), contentAlignment = Alignment.Center) {
                Text("🔧", color = PrimaryOrange, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("Heute · Wartung/Nacharbeit", color = BpText, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                Text(
                    buildString {
                        if (wartungen.isNotEmpty()) append(if (wartungen.size == 1) "1 Wartung" else "${wartungen.size} Wartungen")
                        if (nacharbeiten.isNotEmpty()) {
                            if (isNotEmpty()) append(" · ")
                            append(if (nacharbeiten.size == 1) "1 Nacharbeit" else "${nacharbeiten.size} Nacharbeiten")
                        }
                        if (kundenKurz.isNotBlank()) append(" · $kundenKurz")
                    },
                    color = PrimaryOrange,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(eintraege.size.toString(), color = PrimaryOrange, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(8.dp))
            BpAufklappChevron(offen)
        }

        if (offen) {
            Spacer(Modifier.height(8.dp))
            eintraege.take(4).forEach { projekt ->
                val istNacharbeit = projekt.status.equals("Nacharbeit", true) || (!projekt.istServiceProjekt && !projekt.status.equals("Wartung", true))
                val titel = projekt.wiedervorlageTitel.ifBlank { projekt.name.ifBlank { if (istNacharbeit) "Nacharbeit" else "Wartung" } }
                val kunde = projekt.kundeName.ifBlank { projekt.ansprechpartner.ifBlank { projekt.standort } }
                BpHeuteMiniRow(
                    title = titel,
                    subtitle = listOf(if (istNacharbeit) "Nacharbeit" else "Wartung", kunde).filter { it.isNotBlank() }.joinToString(" · "),
                    end = "›"
                ) { onWartungProjektClick(projekt) }
            }
            if (eintraege.size > 4) {
                BpHeuteMiniRow("+ ${eintraege.size - 4} weitere", "Wartung/Nacharbeit öffnen", "›", onWartungClick)
            }
        }
    }
}

@Composable
fun BpHeuteAufklappHeader(
    title: String,
    subtitle: String,
    icon: String,
    offen: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).background(BpSoftOrange, CircleShape), contentAlignment = Alignment.Center) {
            Text(icon, color = PrimaryOrange, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = if (title.startsWith("Keine")) BpText else PrimaryOrange,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(subtitle, color = BpMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BpAufklappChevron(offen)
    }
}


@Composable
fun BpHeuteMiniRow(title: String, subtitle: String, end: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(30.dp).background(BpSoftOrange, CircleShape), contentAlignment = Alignment.Center) {
            Text("•", color = PrimaryOrange, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = BpText, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = BpMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(end, color = PrimaryOrange, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
