package com.example.bautagebuch.service

import com.example.bautagebuch.*
import com.example.bautagebuch.ui.common.*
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
fun KundenWartungNacharbeitInhalt(
    projekte: List<BauProjekt>,
    auswahlModusAktiv: Boolean = false,
    ausgewaehlteProjekte: MutableList<String> = mutableListOf(),
    onProjektClick: (BauProjekt) -> Unit,
    onProjektLongClick: (BauProjekt) -> Unit = {},
    onWartungEdit: (BauProjekt) -> Unit = {},
    onWartungDelete: (BauProjekt) -> Unit = {}
) {
    var detailProjekt by remember { mutableStateOf<BauProjekt?>(null) }

    val wartungen = projekte.filter { it.istServiceProjekt }
    val nacharbeiten = projekte.filter { !it.istServiceProjekt }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        if (projekte.isEmpty()) {
            item {
                InfoCard {
                    Text("Noch keine Wartung oder Nacharbeit verknüpft.", color = TextGray)
                    Spacer(Modifier.height(6.dp))
                    Text("Unten rechts mit + Wartung kannst du eine Wartung oder Nacharbeit anlegen.", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (nacharbeiten.isNotEmpty()) {
            item {
                Text("Nacharbeiten", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Antippen öffnet die Nacharbeitskarte, nicht das ganze Projekt.", color = TextGray, fontSize = 12.sp)
            }
            items(nacharbeiten) { projekt ->
                NacharbeitWartungKarte(
                    projekt = projekt,
                    typ = "Nacharbeit",
                    icon = "↳",
                    ausgewaehlt = ausgewaehlteProjekte.contains(projekt.id),
                    auswahlModusAktiv = auswahlModusAktiv,
                    onCardClick = {
                        if (auswahlModusAktiv || ausgewaehlteProjekte.isNotEmpty()) {
                            if (ausgewaehlteProjekte.contains(projekt.id)) ausgewaehlteProjekte.remove(projekt.id) else ausgewaehlteProjekte.add(projekt.id)
                        } else {
                            detailProjekt = projekt
                        }
                    },
                    onCardLongClick = {
                        onWartungEdit(projekt)
                    },
                    onWartungEdit = onWartungEdit,
                    onWartungDelete = onWartungDelete
                )
            }
        }

        if (wartungen.isNotEmpty()) {
            item {
                Text("Wartungen", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Antippen öffnet die Wartungskarte, nicht das ganze Projekt.", color = TextGray, fontSize = 12.sp)
            }
            items(wartungen) { projekt ->
                NacharbeitWartungKarte(
                    projekt = projekt,
                    typ = "Wartung",
                    icon = "🔧",
                    ausgewaehlt = ausgewaehlteProjekte.contains(projekt.id),
                    auswahlModusAktiv = auswahlModusAktiv,
                    onCardClick = {
                        if (auswahlModusAktiv || ausgewaehlteProjekte.isNotEmpty()) {
                            if (ausgewaehlteProjekte.contains(projekt.id)) ausgewaehlteProjekte.remove(projekt.id) else ausgewaehlteProjekte.add(projekt.id)
                        } else {
                            detailProjekt = projekt
                        }
                    },
                    onCardLongClick = {
                        onWartungEdit(projekt)
                    },
                    onWartungEdit = onWartungEdit,
                    onWartungDelete = onWartungDelete
                )
            }
        }
    }

    if (detailProjekt != null) {
        NacharbeitWartungDetailKarte(
            projekt = detailProjekt!!,
            onDismiss = { detailProjekt = null },
            onBearbeiten = {
                val p = detailProjekt!!
                detailProjekt = null
                onWartungEdit(p)
            },
            onLoeschen = {
                val p = detailProjekt!!
                detailProjekt = null
                onWartungDelete(p)
            }
        )
    }
}


@Composable
fun NacharbeitWartungKarte(
    projekt: BauProjekt,
    typ: String,
    icon: String,
    ausgewaehlt: Boolean = false,
    auswahlModusAktiv: Boolean = false,
    onCardClick: () -> Unit,
    onCardLongClick: () -> Unit = {},
    onWartungEdit: (BauProjekt) -> Unit = {},
    onWartungDelete: (BauProjekt) -> Unit = {}
) {
    var zeigeAktionen by remember(projekt.id) { mutableStateOf(false) }
    if (zeigeAktionen) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigeAktionen = false },
            modifier = Modifier.fillMaxWidth(0.94f),
            containerColor = CardBackground,
            title = { Text("$typ bearbeiten/löschen", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("Was möchtest du mit dieser ${typ.lowercase()} machen?", color = TextGray) },
            confirmButton = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { zeigeAktionen = false; onWartungEdit(projekt) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange), modifier = Modifier.fillMaxWidth()) { Text("Bearbeiten") }
                    OutlinedButton(onClick = { zeigeAktionen = false; onWartungDelete(projekt) }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red), border = BorderStroke(1.dp, Color.Red), modifier = Modifier.fillMaxWidth()) { Text("$typ löschen") }
                    TextButton(onClick = { zeigeAktionen = false }, modifier = Modifier.fillMaxWidth()) { Text("Abbrechen", color = TextGray) }
                }
            },
            dismissButton = {}
        )
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onCardClick,
                onLongClick = { zeigeAktionen = true }
            ),
        colors = CardDefaults.cardColors(containerColor = if (ausgewaehlt) PrimaryOrange.copy(alpha = 0.22f) else if (typ == "Nacharbeit") PrimaryOrange.copy(alpha = 0.12f) else CardBackground),
        border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(if (ausgewaehlt) PrimaryOrange else if (typ == "Nacharbeit") PrimaryOrange.copy(alpha = 0.70f) else CardBorder)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$icon  ${if (typ == "Wartung") "WARTUNG OFFEN" else typ.uppercase()}",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier = Modifier.background(PrimaryOrange, RoundedCornerShape(9.dp)).padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Spacer(Modifier.weight(1f))
                if (auswahlModusAktiv || ausgewaehlt) {
                    Text(if (ausgewaehlt) "✓" else "○", color = PrimaryOrange, fontSize = 22.sp, modifier = Modifier.padding(horizontal = 8.dp))
                }
            }
            Text(projekt.wiedervorlageTitel.ifBlank { projekt.name }, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("Projekt: ${projekt.name}", color = TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Datum: ${projekt.wiedervorlageDatum.ifBlank { "nicht gesetzt" }}${if (projekt.wiedervorlageUhrzeit.isNotBlank()) " · ${projekt.wiedervorlageUhrzeit} Uhr" else ""}", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            val kurzInfo = listOf(projekt.wiedervorlageProblem, projekt.wiedervorlageMaterial, projekt.wiedervorlageNotiz).firstOrNull { it.isNotBlank() }.orEmpty()
            if (kurzInfo.isNotBlank()) Text(kurzInfo, color = TextGray, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (projekt.wiedervorlageFotoUri.isNotBlank()) Text("📷 Bild vorhanden", color = TextGray, fontSize = 12.sp)
            Text("Antippen öffnet die Karte · Lange drücken: bearbeiten/löschen", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}


