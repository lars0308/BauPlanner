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
fun ServiceDialog(
    service: ServiceAuftrag?,
    kunden: List<Kunde>,
    materialien: List<GlobalMaterial> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (ServiceAuftrag) -> Unit
) {
    var kundeName by remember(service) { mutableStateOf(service?.kundeName ?: kunden.firstOrNull()?.name ?: "") }
    val kunde = kunden.firstOrNull { it.name == kundeName }
    var titel by remember(service) { mutableStateOf(service?.titel ?: "") }
    var beschreibung by remember(service) { mutableStateOf(service?.beschreibung ?: "") }
    var intervall by remember(service) { mutableStateOf((service?.intervallMonate ?: 12).toString()) }
    var naechsterTermin by remember(service) { mutableStateOf(service?.naechsterTermin ?: "") }
    var notiz by remember(service) { mutableStateOf(service?.notiz ?: "") }
    var materialName by remember(service) { mutableStateOf(service?.materialName ?: "") }
    var materialMenge by remember(service) { mutableStateOf((service?.materialMenge ?: 1).toString()) }

    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        containerColor = CardBackground,
        title = { Text(if (service == null) "Service anlegen" else "Service bearbeiten", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    SuchAuswahlBox(
                        label = "Kunde",
                        suche = kundeName,
                        onSuche = { kundeName = it },
                        aktuellerWert = kundeName,
                        optionen = kunden.map { it.name },
                        onAuswahl = { kundeName = it }
                    )
                }
                item { DarkTextField(titel, { titel = it }, "Titel z. B. Wartung Waschmaschine", pflicht = true) }
                item { DarkTextField(beschreibung, { beschreibung = it }, "Was wird gewartet?", minHeight = 110.dp) }
                item { DatumAuswahlFeld(naechsterTermin, { naechsterTermin = it }, "Nächster Einsatz", pflicht = true) }
                item { DarkTextField(intervall, { intervall = it }, "Intervall Monate", numpad = true) }
                item { DarkTextField(notiz, { notiz = it }, "Notiz", minHeight = 80.dp) }
                item { Divider(color = CardBorder) }
                item { Text("Optionales Material", color = PrimaryOrange, fontWeight = FontWeight.Bold) }
                item { DarkTextField(materialName, { materialName = it }, "Material z. B. Dichtung") }
                item { DarkTextField(materialMenge, { materialMenge = it }, "Menge", numpad = true) }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                enabled = titel.isNotBlank() && naechsterTermin.isNotBlank(),
                onClick = {
                    if (titel.isNotBlank() && naechsterTermin.isNotBlank()) {
                        onSave(
                            ServiceAuftrag(
                                id = service?.id ?: System.currentTimeMillis().toString(),
                                kundeName = kundeName,
                                kundeTelefon = kunde?.telefon ?: service?.kundeTelefon ?: "",
                                kundeEmail = kunde?.email ?: service?.kundeEmail ?: "",
                                adresse = kunde?.adresse ?: service?.adresse ?: "",
                                titel = titel,
                                beschreibung = beschreibung,
                                intervallMonate = intervall.toIntOrNull() ?: 12,
                                naechsterTermin = naechsterTermin,
                                notiz = notiz,
                                materialName = materialName,
                                materialMenge = materialMenge.toIntOrNull() ?: 1
                            )
                        )
                    }
                }
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen", color = TextGray) } }
    )
}

fun bpBerechneDauerAusUhrzeiten(von: String, bis: String): String {
    fun minuten(raw: String): Int? {
        val teile = raw.trim().split(":")
        if (teile.size != 2) return null
        val h = teile[0].toIntOrNull() ?: return null
        val m = teile[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }
    val start = minuten(von) ?: return ""
    var ende = minuten(bis) ?: return ""
    if (ende < start) ende += 24 * 60
    val diff = ende - start
    if (diff <= 0) return ""
    val std = diff / 60
    val min = diff % 60
    return when {
        std > 0 && min > 0 -> "${std} Std. ${min} Min."
        std > 0 -> "${std} Std."
        else -> "${min} Min."
    }
}

fun bpIntervallZahl(raw: String): String {
    val zahl = Regex("\\d+").find(raw)?.value
    return zahl ?: "12"
}

fun bpIntervallEinheit(raw: String): String {
    val t = raw.lowercase()
    return when {
        "woche" in t -> "Wochen"
        "jahr" in t -> "Jahre"
        "monat" in t -> "Monate"
        else -> "Monate"
    }
}

fun bpIntervallText(zahl: String, einheit: String): String {
    val z = zahl.filter { it.isDigit() }.ifBlank { "1" }
    return "$z $einheit"
}

fun formatiereWartungsIntervall(raw: String): String {
    if (raw.isBlank()) return "nicht gesetzt"
    val t = raw.trim()
    return if (t.any { it.isLetter() }) "alle $t" else "alle $t Monate"
}
