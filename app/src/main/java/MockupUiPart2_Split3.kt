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

// Aufgeteilt aus MockupUiPart2.kt – Teil 3 von 3. Funktional unverändert.



@Composable
fun SchnellNotizDialog(initialText: String = "", onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        title = { Text("Schnellnotiz", color = BpText, fontWeight = FontWeight.ExtraBold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(160) },
                label = { Text("Notiz") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = BpCard,
                    unfocusedContainerColor = BpCard,
                    focusedTextColor = BpText,
                    unfocusedTextColor = BpText,
                    focusedIndicatorColor = PrimaryOrange,
                    unfocusedIndicatorColor = BpLine,
                    cursorColor = PrimaryOrange
                ),
                shape = RoundedCornerShape(14.dp)
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen", color = BpMuted) } },
        containerColor = BpCard
    )
}


@Composable
fun OffeneNachweiseDialog(
    projekte: List<BauProjekt>,
    onDismiss: () -> Unit,
    onProjektClick: (BauProjekt) -> Unit,
    onProjektDelete: (BauProjekt) -> Unit = {}
) {
    var nachweisAktionProjekt by remember { mutableStateOf<BauProjekt?>(null) }
    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        title = { Text("Offene Nachweise", color = BpText, fontWeight = FontWeight.ExtraBold) },
        text = {
            if (projekte.isEmpty()) {
                Text("Aktuell gibt es keine offenen Nachweise.", color = BpMuted)
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(projekte) { projekt ->
                        Card(
                            modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { onProjektClick(projekt) }, onLongClick = { nachweisAktionProjekt = projekt }),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = BpBg),
                            border = BorderStroke(1.dp, BpLine)
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                val titel = projekt.kundeName.ifBlank { projekt.ansprechpartner.ifBlank { projekt.name } }
                                if (projekt.projektLogoUri.isNotBlank()) {
                                    ZuschneidbaresBildAusUri(
                                        uriString = projekt.projektLogoUri,
                                        modifier = Modifier.size(42.dp),
                                        rund = true,
                                        scale = projekt.projektLogoScale,
                                        offsetX = projekt.projektLogoOffsetX,
                                        offsetY = projekt.projektLogoOffsetY,
                                        platzhalter = "Logo"
                                    )
                                } else {
                                    Box(Modifier.size(42.dp).clip(CircleShape).background(BpSoftOrange), contentAlignment = Alignment.Center) {
                                        Text(titel.take(1).uppercase(), color = PrimaryOrange, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(titel, color = BpText, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${projekt.name} · Nachweis offen", color = BpMuted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(projekt.objektAdresse.ifBlank { projekt.standort }, color = BpMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("›", color = PrimaryOrange, fontSize = 28.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Schließen", color = BpMuted) } },
        containerColor = BpCard
    )
    val aktionsProjekt = nachweisAktionProjekt
    if (aktionsProjekt != null) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { nachweisAktionProjekt = null },
            modifier = Modifier.fillMaxWidth(0.94f),
            containerColor = BpCard,
            title = { Text("Nachweis", color = BpText, fontWeight = FontWeight.Bold) },
            text = { Text("Nachweis von ${aktionsProjekt.name} öffnen oder aus der offenen Liste entfernen?", color = BpMuted) },
            confirmButton = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { nachweisAktionProjekt = null; onProjektClick(aktionsProjekt) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange), modifier = Modifier.fillMaxWidth()) { Text("Nachweis öffnen") }
                    OutlinedButton(onClick = { nachweisAktionProjekt = null; onProjektDelete(aktionsProjekt) }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red), border = BorderStroke(1.dp, Color.Red), modifier = Modifier.fillMaxWidth()) { Text("Nachweis aus Liste löschen") }
                    TextButton(onClick = { nachweisAktionProjekt = null }, modifier = Modifier.fillMaxWidth()) { Text("Abbrechen", color = BpMuted) }
                }
            },
            dismissButton = {}
        )
    }
}
