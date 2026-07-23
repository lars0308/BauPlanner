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
import com.example.feature.pdf.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.net.URL
import java.net.URLEncoder


@Composable
fun GlobalMaterialDialog(
    material: GlobalMaterial?,
    onDismiss: () -> Unit,
    onSave: (GlobalMaterial) -> Unit
) {
    var name by remember(material) { mutableStateOf(material?.name ?: "") }
    var preis by remember(material) { mutableStateOf(material?.standardPreis?.toString() ?: "") }
    var fotoUri by remember(material) { mutableStateOf(material?.fotoUri ?: "") }
    var fotoScale by remember(material) { mutableStateOf(material?.fotoScale ?: 1f) }
    var fotoOffsetX by remember(material) { mutableStateOf(material?.fotoOffsetX ?: 0f) }
    var fotoOffsetY by remember(material) { mutableStateOf(material?.fotoOffsetY ?: 0f) }
    var barcode by remember(material) { mutableStateOf(material?.barcode ?: "") }
    var gruppe by remember(material) { mutableStateOf(material?.gruppe ?: "Sonstige") }
    var einheit by remember(material) { mutableStateOf(material?.standardEinheit ?: "Stk") }
    var bestand by remember(material) { mutableStateOf((material?.bestand ?: 0).toString()) }
    var bestandZugang by remember(material) { mutableStateOf("") }
    var warnGrenze by remember(material) { mutableStateOf((material?.warnGrenze ?: 10).toString()) }
    var warnungIgnorieren by remember(material) { mutableStateOf(material?.warnungIgnorieren ?: false) }
    var eigeneGruppe by remember { mutableStateOf("") }
    var eigeneEinheit by remember { mutableStateOf("") }
    var materialGruppenOffen by remember { mutableStateOf(false) }
    var materialEinheitenOffen by remember { mutableStateOf(false) }
    var webSucheOffen by remember { mutableStateOf(false) }

    val materialEinheitenGlobal = remember {
        listOf("Stk", "Std", "m", "mm", "cm", "m²", "m³", "g", "kg", "t", "Tonne", "Tonnen", "l", "ml", "km", "Rolle", "Paket", "Sack", "Eimer", "Kartusche")
    }

    val context = LocalContext.current
    var kameraUri by remember { mutableStateOf<Uri?>(null) }

    val kameraMaterialLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { erfolgreich ->
        if (erfolgreich) kameraUri?.let { fotoUri = it.toString() }
    }

    val fotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) fotoUri = uri.toString()
    }

    fun materialKameraStarten() {
        val uri = erstelleKameraBildUri(context)
        if (uri != null) {
            kameraUri = uri
            kameraMaterialLauncher.launch(uri)
        }
    }

    if (webSucheOffen) {
        GlobalMaterialWebBildSucheDialog(
            startSuchbegriff = name.ifBlank { "Material Produktbild" },
            onDismiss = { webSucheOffen = false },
            onBildUebernehmen = { url ->
                fotoUri = url
                webSucheOffen = false
            }
        )
    }

    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        containerColor = CardBackground,
        title = { Text(if (material == null) "Material hinzufügen" else "Material bearbeiten", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    InfoCard {
                        Text("Materialdaten", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(name, { name = it }, "Materialname", pflicht = true)
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(preis, { preis = it }, "Stückpreis (€)", numpad = true)
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(barcode, { barcode = it }, "Barcode / Artikelnummer")
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(bestand, { bestand = it.filter { c -> c.isDigit() }.take(6) }, "Aktueller Bestand", numpad = true)
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(bestandZugang, { bestandZugang = it.filter { c -> c.isDigit() }.take(6) }, "Bestand hinzufügen", numpad = true)
                        if (bestandZugang.toIntOrNull()?.let { it > 0 } == true) {
                            Spacer(Modifier.height(4.dp))
                            Text("Wird beim Speichern zum aktuellen Bestand addiert.", color = TextGray, fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        DarkTextField(warnGrenze, { warnGrenze = it.filter { c -> c.isDigit() }.take(4) }, "Warnung ab Bestand unter", numpad = true)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = warnungIgnorieren, onCheckedChange = { warnungIgnorieren = it })
                            Text("Bestandswarnung ignorieren", color = TextGray, fontSize = 12.sp)
                        }
                    }
                }
                item {
                    InfoCard {
                        SuchAuswahlBox(
                            label = "Materialgruppe",
                            suche = eigeneGruppe,
                            onSuche = { eigeneGruppe = it },
                            aktuellerWert = gruppe.ifBlank { "Sonstige" },
                            optionen = listOf("Maler", "Trockenbau", "Sanitär", "Gartenbau", "Elektro", "Sonstige"),
                            onAuswahl = {
                                gruppe = it
                                eigeneGruppe = ""
                                materialGruppenOffen = false
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (eigeneGruppe.isNotBlank()) {
                                    gruppe = eigeneGruppe.trim()
                                    eigeneGruppe = ""
                                    materialGruppenOffen = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                            border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(PrimaryOrange))
                        ) { Text("Eigene Gruppe übernehmen") }
                    }
                }
                item {
                    InfoCard {
                        SuchAuswahlBox(
                            label = "Einheit",
                            suche = eigeneEinheit,
                            onSuche = { eigeneEinheit = it },
                            aktuellerWert = einheit.ifBlank { "Stk" },
                            optionen = materialEinheitenGlobal,
                            onAuswahl = {
                                einheit = it
                                eigeneEinheit = ""
                                materialEinheitenOffen = false
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (eigeneEinheit.isNotBlank()) {
                                    einheit = eigeneEinheit.trim()
                                    eigeneEinheit = ""
                                    materialEinheitenOffen = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                            border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(PrimaryOrange))
                        ) { Text("Eigene Einheit übernehmen") }
                    }
                }
                item {
                    InfoCard {
                    Text("Foto", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { materialKameraStarten() },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                        ) { Text("Kamera", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                        Button(
                            onClick = { fotoLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                        ) { Text("Fotos", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { webSucheOffen = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                        border = BorderStroke(1.dp, PrimaryOrange),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Im Web suchen", fontWeight = FontWeight.Bold) }
                    if (fotoUri.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        if (fotoUri.startsWith("http://") || fotoUri.startsWith("https://")) {
                            FotoVorschau(fotoUri, Modifier.size(110.dp))
                        } else {
                            ZuschneidbaresBildAusUri(fotoUri, Modifier.size(110.dp), rund = true, scale = fotoScale, offsetX = fotoOffsetX, offsetY = fotoOffsetY, platzhalter = "Foto")
                            Spacer(Modifier.height(8.dp))
                            BildAusrichtungRegler(fotoScale, fotoOffsetX, fotoOffsetY, { fotoScale = it }, { fotoOffsetX = it }, { fotoOffsetY = it })
                        }
                    }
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
                            Toast.makeText(context, "Bitte Materialname eingeben", Toast.LENGTH_SHORT).show()
                        } else {
                            val aktuellerBestand = bestand.toIntOrNull() ?: 0
                            val zugang = bestandZugang.toIntOrNull() ?: 0
                            onSave(
                                GlobalMaterial(
                                    name = name,
                                    standardPreis = preis.toDoubleOrNull() ?: 0.0,
                                    fotoUri = fotoUri,
                                    barcode = barcode,
                                    gruppe = gruppe.ifBlank { "Sonstige" },
                                    standardEinheit = einheit.ifBlank { "Stk" },
                                    bestand = (aktuellerBestand + zugang).coerceAtLeast(0),
                                    warnGrenze = warnGrenze.toIntOrNull() ?: 10,
                                    warnungIgnorieren = warnungIgnorieren,
                                    fotoScale = fotoScale,
                                    fotoOffsetX = fotoOffsetX,
                                    fotoOffsetY = fotoOffsetY
                                )
                            )
                        }
                    }
                ) { Text("Speichern", fontWeight = FontWeight.Bold) }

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


