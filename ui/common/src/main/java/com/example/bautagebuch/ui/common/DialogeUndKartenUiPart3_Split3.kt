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

// Aufgeteilt aus DialogeUndKartenUiPart3.kt – Teil 3 von 3. Funktional unverändert.



@Composable
fun ProjektBearbeitenDialog(
    projekt: BauProjekt,
    onDismiss: () -> Unit,
    onSave: (BauProjekt) -> Unit,
    onDelete: ((BauProjekt) -> Unit)? = null
) {
    var name by remember { mutableStateOf(projekt.name) }
    var standort by remember { mutableStateOf(projekt.standort) }
    var standortPlz by remember { mutableStateOf(projekt.standortPlz) }
    var beschreibung by remember { mutableStateOf(projekt.beschreibung) }
    var status by remember { mutableStateOf(projekt.status) }
    var kundeName by remember { mutableStateOf(projekt.kundeName.ifBlank { projekt.ansprechpartner }) }
    var kundeEmail by remember { mutableStateOf(projekt.kundeEmail) }
    var kundeTelefon by remember { mutableStateOf(projekt.kundeTelefon) }
    var objektAdresse by remember { mutableStateOf(projekt.objektAdresse.ifBlank { projekt.standort }) }
    var objektPlz by remember { mutableStateOf(projekt.objektPlz.ifBlank { projekt.standortPlz }) }
    var rechnungsAdresse by remember { mutableStateOf(projekt.rechnungsAdresse) }
    var rechnungsPlz by remember { mutableStateOf(projekt.rechnungsPlz) }
    var kundennummer by remember { mutableStateOf(projekt.kundennummer) }
    var notizKunde by remember { mutableStateOf(projekt.notizKunde) }
    val projektEigeneFelder = remember(projekt.id) { mutableStateListOf<EigenesFeld>().apply { addAll(projekt.eigeneFelder) } }
    var projektFeldTitel by remember { mutableStateOf("") }
    var projektFeldWert by remember { mutableStateOf("") }
    var projektFeldTyp by remember { mutableStateOf("Text") }
    var projektLogoUri by remember(projekt.id) { mutableStateOf(projekt.projektLogoUri) }
    var projektLogoScale by remember(projekt.id) { mutableStateOf(projekt.projektLogoScale) }
    var projektLogoOffsetX by remember(projekt.id) { mutableStateOf(projekt.projektLogoOffsetX) }
    var projektLogoOffsetY by remember(projekt.id) { mutableStateOf(projekt.projektLogoOffsetY) }
    val dialogContext = LocalContext.current
    var zeigeProjektLoeschBestaetigung by remember { mutableStateOf(false) }

    if (zeigeProjektLoeschBestaetigung && onDelete != null) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigeProjektLoeschBestaetigung = false },
            modifier = Modifier.fillMaxWidth(0.94f),
            containerColor = CardBackground,
            title = { Text("Projekt wirklich löschen?", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("Dieses Projekt inklusive zugehöriger Einträge, Termine, Materialbuchungen und Nachweise wird gelöscht. Das kann nicht rückgängig gemacht werden.", color = TextGray) },
            confirmButton = {
                Button(
                    onClick = {
                        zeigeProjektLoeschBestaetigung = false
                        onDelete(projekt)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Ja, Projekt löschen", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { zeigeProjektLoeschBestaetigung = false },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGray),
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Abbrechen") }
            }
        )
    }

    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        containerColor = CardBackground,
        title = { Text("Projekt bearbeiten", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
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
                item { DarkTextField(name, { name = it }, "Projektname", pflicht = true) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DarkTextField(standortPlz, { standortPlz = it.filter { ch -> ch.isDigit() }.take(5) }, "PLZ", numpad = true, modifier = Modifier.weight(0.32f))
                        DarkTextField(standort, { standort = it }, "Standort", modifier = Modifier.weight(0.68f))
                    }
                }
                item { DarkTextField(beschreibung, { beschreibung = it }, "Beschreibung", minHeight = 80.dp) }
                item {
                    Text("Status", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        KompaktTabButton("In Arbeit", status == "In Arbeit") { status = "In Arbeit" }
                        KompaktTabButton("Geplant", status == "Geplant") { status = "Geplant" }
                        KompaktTabButton("Erledigt", status == "Abgeschlossen") { status = "Abgeschlossen" }
                    }
                }
                item { Divider(color = CardBorder) }
                item { Text("Kundendaten", color = PrimaryOrange, fontWeight = FontWeight.Bold) }
                item { DarkTextField(kundeName, { kundeName = it }, "Kundenname") }
                item { DarkTextField(kundeEmail, { kundeEmail = it }, "E-Mail") }
                item { DarkTextField(kundeTelefon, { kundeTelefon = it }, "Telefonnummer") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DarkTextField(objektPlz, { objektPlz = it.filter { ch -> ch.isDigit() }.take(5) }, "PLZ", numpad = true, modifier = Modifier.weight(0.32f))
                        DarkTextField(objektAdresse, { objektAdresse = it }, "Objektadresse", modifier = Modifier.weight(0.68f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DarkTextField(rechnungsPlz, { rechnungsPlz = it.filter { ch -> ch.isDigit() }.take(5) }, "PLZ", numpad = true, modifier = Modifier.weight(0.32f))
                        DarkTextField(rechnungsAdresse, { rechnungsAdresse = it }, "Rechnungsadresse", modifier = Modifier.weight(0.68f))
                    }
                }
                item { DarkTextField(kundennummer, { kundennummer = it }, "Kundennummer") }
                item { DarkTextField(notizKunde, { notizKunde = it }, "Notiz", minHeight = 80.dp) }
                item { Divider(color = CardBorder) }
                item { Text("Eigene Projektfelder", color = PrimaryOrange, fontWeight = FontWeight.Bold) }
                items(projektEigeneFelder) { feld ->
                    InfoCard {
                        DarkTextField(feld.titel, { feld.titel = it }, "Feldname")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(feld.wert, { feld.wert = it }, "Wert")
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Text", "Telefon", "E-Mail", "Adresse").forEach { typ ->
                                AuswahlButton(typ, feld.typ == typ, Modifier.weight(1f)) { feld.typ = typ }
                            }
                        }
                    }
                }
                item {
                    InfoCard {
                        Text("Neues Projektfeld", color = TextWhite, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(projektFeldTitel, { projektFeldTitel = it }, "Feldname", pflicht = true)
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(projektFeldWert, { projektFeldWert = it }, "Wert")
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (projektFeldTitel.isNotBlank()) {
                                    projektEigeneFelder.add(EigenesFeld(titel = projektFeldTitel, wert = projektFeldWert, typ = projektFeldTyp))
                                    projektFeldTitel = ""
                                    projektFeldWert = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("+ Feld hinzufügen") }
                    }
                }
            }
        },
        confirmButton = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    onClick = {
                        if (name.isBlank()) {
                            Toast.makeText(dialogContext, "Pflichtfeld ausfüllen: Projektname", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        onSave(
                            projekt.copy(
                                name = name,
                                standort = standort,
                                standortPlz = standortPlz,
                                beschreibung = beschreibung,
                                status = status,
                                istArchiviert = status == "Abgeschlossen",
                                istErledigt = status == "Abgeschlossen",
                                ansprechpartner = kundeName,
                                kundeName = kundeName,
                                kundeEmail = kundeEmail,
                                kundeTelefon = kundeTelefon,
                                objektAdresse = objektAdresse,
                                objektPlz = objektPlz,
                                rechnungsAdresse = rechnungsAdresse,
                                rechnungsPlz = rechnungsPlz,
                                kundennummer = kundennummer,
                                notizKunde = notizKunde,
                                projektLogoUri = projektLogoUri,
                                projektLogoScale = projektLogoScale,
                                projektLogoOffsetX = projektLogoOffsetX,
                                projektLogoOffsetY = projektLogoOffsetY,
                                eigeneFelder = projektEigeneFelder.toList()
                            )
                        )
                    }
                ) { Text("Speichern", fontWeight = FontWeight.Bold) }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = { zeigeProjektLoeschBestaetigung = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                        border = BorderStroke(1.dp, Color.Red),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Projekt löschen", fontWeight = FontWeight.Bold) }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGray),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(CardBorder)),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Abbrechen") }
            }
        },
        dismissButton = {}
    )
}
