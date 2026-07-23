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

// Aufgeteilt aus DialogeUndKartenUiPart1.kt – Teil 2 von 2. Funktional unverändert.



@Composable
fun ProjektNeuDialog(
    kunde: Kunde?,
    onDismiss: () -> Unit,
    onSave: (BauProjekt) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var adresse by remember { mutableStateOf(kunde?.adresse ?: "") }
    var plz by remember { mutableStateOf(kunde?.plz ?: "") }
    var beschreibung by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("In Arbeit") }
    var projektLogoUri by remember { mutableStateOf("") }
    var projektLogoScale by remember { mutableStateOf(1f) }
    var projektLogoOffsetX by remember { mutableStateOf(0f) }
    var projektLogoOffsetY by remember { mutableStateOf(0f) }
    val dialogContext = LocalContext.current
    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        containerColor = CardBackground,
        title = { Text("Neues Projekt", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkTextField(name, { name = it }, "Projektname", pflicht = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    DarkTextField(plz, { plz = it.filter { ch -> ch.isDigit() }.take(5) }, "PLZ", numpad = true, modifier = Modifier.weight(0.32f))
                    DarkTextField(adresse, { adresse = it }, "Objektadresse", modifier = Modifier.weight(0.68f))
                }
                DarkTextField(beschreibung, { beschreibung = it }, "Beschreibung", minHeight = 80.dp)
                Text("Status", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AuswahlButton("In Arbeit", status == "In Arbeit", Modifier.weight(1f)) { status = "In Arbeit" }
                    AuswahlButton("Geplant", status == "Geplant", Modifier.weight(1f)) { status = "Geplant" }
                }
                InfoCard {
                    ProjektLogoEditor(
                        logoUri = projektLogoUri,
                        onLogoUri = { projektLogoUri = it },
                        logoScale = projektLogoScale,
                        onLogoScale = { projektLogoScale = it },
                        logoOffsetX = projektLogoOffsetX,
                        onLogoOffsetX = { projektLogoOffsetX = it },
                        logoOffsetY = projektLogoOffsetY,
                        onLogoOffsetY = { projektLogoOffsetY = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                onClick = {
                    if (name.isBlank()) {
                        Toast.makeText(dialogContext, "Pflichtfeld ausfüllen: Projektname", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (name.isNotBlank()) {
                        onSave(
                            BauProjekt(
                                id = System.currentTimeMillis().toString(),
                                name = name,
                                standort = adresse,
                                standortPlz = plz,
                                beschreibung = beschreibung,
                                ansprechpartner = kunde?.name ?: "",
                                kundeName = kunde?.name ?: "",
                                kundeEmail = kunde?.email ?: "",
                                kundeTelefon = kunde?.telefon ?: "",
                                objektAdresse = adresse,
                                objektPlz = plz,
                                rechnungsAdresse = kunde?.adresse ?: adresse,
                                rechnungsPlz = kunde?.plz ?: plz,
                                status = status,
                                projektLogoUri = projektLogoUri,
                                projektLogoScale = projektLogoScale,
                                projektLogoOffsetX = projektLogoOffsetX,
                                projektLogoOffsetY = projektLogoOffsetY
                            )
                        )
                    }
                }
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen", color = TextGray) } }
    )
}
