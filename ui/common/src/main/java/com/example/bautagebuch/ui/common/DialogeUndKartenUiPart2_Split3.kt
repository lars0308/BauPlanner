package com.example.bautagebuch.ui.common

import com.example.bautagebuch.*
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

// Aufgeteilt aus DialogeUndKartenUiPart2.kt – Teil 3 von 3. Funktional unverändert.

@Composable
fun DatumAuswahlFeld(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    pflicht: Boolean = false
) {
    val context = LocalContext.current
    val kalender = Calendar.getInstance()

    Row(verticalAlignment = Alignment.CenterVertically) {
        DarkTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            modifier = Modifier.weight(1f),
            pflicht = pflicht
        )
        Spacer(Modifier.width(8.dp))
        Button(
            onClick = {
                DatePickerDialog(
                    context,
                    { _, jahr, monat, tag ->
                        onValueChange("%02d.%02d.%04d".format(tag, monat + 1, jahr))
                    },
                    kalender.get(Calendar.YEAR),
                    kalender.get(Calendar.MONTH),
                    kalender.get(Calendar.DAY_OF_MONTH)
                ).show()
            },
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
            shape = RoundedCornerShape(9.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text("📅")
        }
    }
}


@Composable
fun KalenderTerminDialog(
    kunden: List<Kunde>,
    projekte: List<BauProjekt>,
    onDismiss: () -> Unit,
    onSave: (BauProjekt, String, String, String) -> Unit
) {
    var kundeSuche by remember { mutableStateOf("") }
    var projektSuche by remember { mutableStateOf("") }
    var projektListeOffen by remember { mutableStateOf(false) }
    var kundenName by remember { mutableStateOf(kunden.firstOrNull()?.name ?: projekte.firstOrNull()?.kundeName.orEmpty()) }
    val projekteZumKundenDirekt = projekte.filter { it.kundeName == kundenName || it.ansprechpartner == kundenName }
    val projekteZumKunden = if (projekteZumKundenDirekt.isNotEmpty()) projekteZumKundenDirekt else projekte
    var projektName by remember(kundenName, projekte.size) { mutableStateOf(projekteZumKunden.firstOrNull()?.name ?: "") }
    var datum by remember { mutableStateOf("") }
    var uhrzeit by remember { mutableStateOf("") }
    var notiz by remember { mutableStateOf("") }
    val dialogContext = LocalContext.current

    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        containerColor = CardBackground,
        title = { Text("Termin hinzufügen", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    SuchAuswahlBox(
                        label = "Kunde auswählen",
                        suche = kundeSuche,
                        onSuche = { kundeSuche = it },
                        aktuellerWert = kundenName,
                        optionen = kunden.map { it.name },
                        onAuswahl = {
                            kundenName = it
                            projektSuche = ""
                            val direkte = projekte.filter { p -> p.kundeName == it || p.ansprechpartner == it }
                            projektName = (direkte.ifEmpty { projekte }).firstOrNull()?.name.orEmpty()
                        }
                    )
                }

                item {
                    SuchAuswahlBox(
                        label = "Projekt auswählen",
                        suche = projektSuche,
                        onSuche = { projektSuche = it },
                        aktuellerWert = projektName,
                        optionen = projekteZumKunden.map { it.name },
                        onAuswahl = { projektName = it }
                    )
                }

                item { DatumAuswahlFeld(datum, { datum = it }, "Datum auswählen", pflicht = true) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DarkTextField(uhrzeit, { uhrzeit = it }, "Uhrzeit", modifier = Modifier.weight(1f))
                        Button(
                            onClick = {
                                val startStunde = uhrzeit.substringBefore(":").toIntOrNull() ?: 8
                                val startMinute = uhrzeit.substringAfter(":", "00").toIntOrNull() ?: 0
                                android.app.TimePickerDialog(
                                    dialogContext,
                                    { _, stunde, minute -> uhrzeit = "%02d:%02d".format(stunde, minute) },
                                    startStunde,
                                    startMinute,
                                    true
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)
                        ) { Text("🕒") }
                    }
                }
                item { DarkTextField(notiz, { notiz = it }, "Notiz", minHeight = 80.dp) }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                enabled = true,
                onClick = {
                    val projekt = projekte.firstOrNull { it.name == projektName && (it.kundeName == kundenName || it.ansprechpartner == kundenName) }
                        ?: projekteZumKunden.firstOrNull()
                        ?: projekte.firstOrNull()
                    if (projekt != null) {
                        onSave(projekt, datum.ifBlank { heutigesDatum() }, uhrzeit, notiz.ifBlank { "Termin" })
                    } else {
                        Toast.makeText(dialogContext, "Bitte zuerst ein Projekt anlegen", Toast.LENGTH_SHORT).show()
                    }
                }
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen", color = TextGray) } }
    )
}
