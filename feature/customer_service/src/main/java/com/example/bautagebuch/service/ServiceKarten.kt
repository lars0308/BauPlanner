package com.example.bautagebuch.service

import com.example.bautagebuch.*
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
fun ServiceKarte(
    service: ServiceAuftrag,
    kategorie: String,
    ausgewaehlt: Boolean = false,
    auswahlModusAktiv: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onDelete: () -> Unit = {},
    onInProjektBuchen: () -> Unit
) {
    var zeigeAktionen by remember(service.id) { mutableStateOf(false) }
    if (zeigeAktionen) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigeAktionen = false },
            modifier = Modifier.fillMaxWidth(0.94f),
            containerColor = CardBackground,
            title = { Text("$kategorie bearbeiten/löschen", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("Was möchtest du mit dieser Servicekarte machen?", color = TextGray) },
            confirmButton = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { zeigeAktionen = false; onLongClick() }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange), modifier = Modifier.fillMaxWidth()) { Text("Bearbeiten") }
                    OutlinedButton(onClick = { zeigeAktionen = false; onDelete() }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red), border = BorderStroke(1.dp, Color.Red), modifier = Modifier.fillMaxWidth()) { Text("Löschen") }
                    TextButton(onClick = { zeigeAktionen = false }, modifier = Modifier.fillMaxWidth()) { Text("Abbrechen", color = TextGray) }
                }
            },
            dismissButton = {}
        )
    }
    InfoCard(
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = { zeigeAktionen = true }
        )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (auswahlModusAktiv || ausgewaehlt) {
                Text(if (ausgewaehlt) "✓" else "○", color = PrimaryOrange, fontSize = 22.sp)
                Spacer(Modifier.width(8.dp))
            }

            Column(Modifier.weight(1f)) {
                Text(kategorie, color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(service.kundeName.ifBlank { "Kunde" }, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(service.titel, color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Nächster Einsatz: ${service.naechsterTermin.ifBlank { "nicht gesetzt" }}", color = TextGray, fontSize = 12.sp)
                if (service.materialListe.isNotBlank()) Text("Material: ${service.materialListe.lines().filter { it.isNotBlank() }.size} Positionen", color = TextGray, fontSize = 12.sp)
                if (service.notiz.isNotBlank()) Text(service.notiz, color = TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (!auswahlModusAktiv) {
                Text("Buchen", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onInProjektBuchen() })
            }
        }
    }
}

@Composable
fun ServiceDetailDialog(
    service: ServiceAuftrag,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (ServiceAuftrag) -> Unit = {},
    onInProjektBuchen: (ServiceAuftrag) -> Unit
) {
    var offenerBereich by remember(service.id) { mutableStateOf("") }

    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        containerColor = CardBackground,
        title = { Text(service.titel, color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kunde: ${service.kundeName}", color = TextWhite, fontWeight = FontWeight.Bold)
                Text("Nächster Einsatz: ${service.naechsterTermin.ifBlank { "nicht gesetzt" }}", color = PrimaryOrange, fontSize = 13.sp, fontWeight = FontWeight.Bold)

                NachweisAufklappKarte(
                    titel = "Wartungsdetails",
                    kurzText = "alle ${service.intervallMonate} Monate",
                    icon = "🔧",
                    offen = offenerBereich == "Details",
                    onToggle = { offenerBereich = if (offenerBereich == "Details") "" else "Details" }
                ) {
                    service.beschreibung.lines().filter { it.isNotBlank() }.forEach {
                        Text("✓ $it", color = TextGray, fontSize = 13.sp)
                    }
                }

                NachweisAufklappKarte(
                    titel = "Material",
                    kurzText = service.materialListe.ifBlank { if (service.materialName.isNotBlank()) "${service.materialMenge}× ${service.materialName}" else "Kein Material hinterlegt" },
                    icon = "📦",
                    offen = offenerBereich == "Material",
                    onToggle = { offenerBereich = if (offenerBereich == "Material") "" else "Material" }
                ) {
                    Text(service.materialListe.ifBlank { if (service.materialName.isNotBlank()) "${service.materialMenge}× ${service.materialName}" else "Kein Material hinterlegt" }, color = TextGray, fontSize = 13.sp)
                    if (service.fotoUri.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        FotoVorschau(service.fotoUri, Modifier.size(90.dp))
                    }
                }

                NachweisAufklappKarte(
                    titel = "Notiz",
                    kurzText = service.notiz.ifBlank { "Keine Notiz" },
                    icon = "📝",
                    offen = offenerBereich == "Notiz",
                    onToggle = { offenerBereich = if (offenerBereich == "Notiz") "" else "Notiz" }
                ) {
                    Text(service.notiz.ifBlank { "Keine Notiz" }, color = TextGray, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                onClick = { onInProjektBuchen(service) }
            ) { Text("In Projekt buchen") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onEdit) { Text("Bearbeiten", color = PrimaryOrange) }
                TextButton(onClick = { onDelete(service) }) { Text("Löschen", color = Color.Red) }
                TextButton(onClick = onDismiss) { Text("Abbrechen", color = TextGray) }
            }
        }
    )
}

