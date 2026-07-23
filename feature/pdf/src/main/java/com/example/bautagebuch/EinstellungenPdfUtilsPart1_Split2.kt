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

@Composable
fun MaterialVerwaltungSeite(
    modifier: Modifier = Modifier,
    materialien: MutableList<GlobalMaterial>,
    nurNiedrigeMaterialien: Boolean = false,
    onNurNiedrigeMaterialien: (Boolean) -> Unit = {},
    sucheAktiv: Boolean,
    suchText: String,
    bearbeitungsModus: Boolean,
    ausgewaehlteMaterialien: MutableList<String> = mutableListOf(),
    onMaterialLongClick: (GlobalMaterial) -> Unit = {},
    onSuchText: (String) -> Unit,
    onSucheSchliessen: () -> Unit,
    onEdit: (GlobalMaterial) -> Unit,
    onDelete: (GlobalMaterial) -> Unit,
    onDeleteAuswahl: () -> Unit = {},
    onFotoAktion: (GlobalMaterial) -> Unit = {}
) {
    val gefiltert = materialien.filter {
        val passtZurSuche = suchText.isBlank() ||
                it.name.contains(suchText, true) ||
                it.gruppe.contains(suchText, true) ||
                String.format("%.2f", it.standardPreis).contains(suchText, true)
        val istNiedrig = !it.warnungIgnorieren && it.bestand <= it.warnGrenze
        passtZurSuche && (!nurNiedrigeMaterialien || istNiedrig)
    }
    var offeneGruppe by remember { mutableStateOf("Sonstige") }
    var filterOffen by remember { mutableStateOf(false) }
    var niedrigerBestandOffen by remember { mutableStateOf(false) }
    val niedrigeMaterialien = materialien.filter { !it.warnungIgnorieren && it.bestand <= it.warnGrenze }
    val standardGruppen = listOf("Maler", "Trockenbau", "Sanitär", "Gartenbau", "Elektro", "Sonstige")
    val gruppen = gefiltert.groupBy { it.gruppe.ifBlank { "Sonstige" } }
    val reihenfolge = (standardGruppen + gruppen.keys).distinct()

    LazyColumn(
        modifier = modifier.padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Materialverwaltung", color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                Text(
                    "☰ Filter",
                    color = PrimaryOrange,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { filterOffen = !filterOffen }
                )
            }

            val niedrigeGesamt = niedrigeMaterialien.size
            if (bearbeitungsModus && ausgewaehlteMaterialien.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Surface(color = PrimaryOrange.copy(alpha = 0.10f), border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.35f)), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${ausgewaehlteMaterialien.size} ausgewählt", color = TextWhite, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Löschen", color = Color.Red, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onDeleteAuswahl() }.padding(horizontal = 8.dp, vertical = 6.dp))
                    }
                }
            }
            if (niedrigeGesamt > 0) {
                Spacer(Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { niedrigerBestandOffen = !niedrigerBestandOffen },
                    colors = CardDefaults.cardColors(containerColor = PrimaryOrange.copy(alpha = if (niedrigerBestandOffen || nurNiedrigeMaterialien) 0.16f else 0.10f)),
                    border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(32.dp).background(PrimaryOrange, CircleShape), contentAlignment = Alignment.Center) { Text("!", color = Color.White, fontWeight = FontWeight.Bold) }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Niedriger Bestand", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("$niedrigeGesamt Material${if (niedrigeGesamt == 1) "" else "ien"} bei/unter Warn-Grenze", color = TextGray, fontSize = 12.sp)
                            }
                            Text(if (niedrigerBestandOffen) "▴" else "▾", color = PrimaryOrange, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        if (niedrigerBestandOffen) {
                            Spacer(Modifier.height(10.dp))
                            niedrigeMaterialien.take(8).forEach { mat ->
                                Row(Modifier.fillMaxWidth().clickable { onEdit(mat) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(mat.name, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${mat.bestand}/${mat.warnGrenze} ${mat.standardEinheit}", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (niedrigeMaterialien.size > 8) Text("+ ${niedrigeMaterialien.size - 8} weitere", color = TextGray, fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { onNurNiedrigeMaterialien(!nurNiedrigeMaterialien) }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, PrimaryOrange), colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange), shape = RoundedCornerShape(10.dp)) {
                                Text(if (nurNiedrigeMaterialien) "Filter entfernen" else "Nur niedrige Bestände anzeigen")
                            }
                        }
                    }
                }
            }

            if (filterOffen) {
                Spacer(Modifier.height(10.dp))
                InfoCard {
                    Text("Material suchen", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    DarkTextField(suchText, onSuchText, "Name, Gruppe oder Preis")
                    if (suchText.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onSucheSchliessen,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGray),
                            border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(CardBorder)),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Suche löschen") }
                    }
                }
            }
        }

        if (suchText.isNotBlank() || nurNiedrigeMaterialien) {
            item {
                InfoCard {
                    Text(if (nurNiedrigeMaterialien) "Materialien mit niedrigem Bestand" else "Suchergebnisse", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("${gefiltert.size} Materialien gefunden", color = TextGray, fontSize = 12.sp)
                }
            }

            items(gefiltert) { material ->
                InfoCard(
                    modifier = Modifier.combinedClickable(
                        onClick = { onEdit(material) },
                        onLongClick = { onMaterialLongClick(material) }
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (bearbeitungsModus || ausgewaehlteMaterialien.contains(material.name)) {
                            Text(if (ausgewaehlteMaterialien.contains(material.name)) "✓" else "○", color = PrimaryOrange, fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                        }

                        if (material.fotoUri.isNotBlank()) {
                            FotoVorschau(
                                uriString = material.fotoUri,
                                modifier = Modifier.size(50.dp),
                                onFotoAktion = { onFotoAktion(material) }
                            )
                            Spacer(Modifier.width(10.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(PrimaryOrange.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) { Text("📦", fontSize = 20.sp) }
                            Spacer(Modifier.width(10.dp))
                        }

                        Column(Modifier.weight(1f)) {
                            Text(material.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(material.gruppe.ifBlank { "Sonstige" }, color = TextGray, fontSize = 12.sp)
                            val niedrig = !material.warnungIgnorieren && material.bestand <= material.warnGrenze
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Bestand: ${material.bestand} ${material.standardEinheit.ifBlank { "Stk" }}",
                                    color = if (niedrig) PrimaryOrange else TextGray,
                                    fontSize = 11.sp,
                                    fontWeight = if (niedrig) FontWeight.Bold else FontWeight.Normal
                                )
                                if (niedrig) {
                                    Spacer(Modifier.width(5.dp))
                                    Text("!", color = PrimaryOrange, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            if (material.barcode.isNotBlank()) Text("Barcode: ${material.barcode}", color = TextGray, fontSize = 11.sp)
                        }

                        Text("${String.format("%.2f", material.standardPreis)} €", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        } else {
            reihenfolge.filter { gruppen[it].orEmpty().isNotEmpty() }.forEach { gruppe ->
                val liste = gruppen[gruppe].orEmpty()
                item {
                    NachweisAufklappKarte(
                        titel = gruppe,
                        kurzText = "${liste.size} Materialien",
                        icon = "📦",
                        offen = nurNiedrigeMaterialien || offeneGruppe == gruppe,
                        onToggle = { offeneGruppe = if (offeneGruppe == gruppe) "" else gruppe }
                    ) {
                        liste.forEach { material ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onEdit(material) },
                                        onLongClick = { onMaterialLongClick(material) }
                                    )
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (bearbeitungsModus || ausgewaehlteMaterialien.contains(material.name)) {
                                    Text(if (ausgewaehlteMaterialien.contains(material.name)) "✓" else "○", color = PrimaryOrange, fontSize = 22.sp)
                                    Spacer(Modifier.width(8.dp))
                                }

                                if (material.fotoUri.isNotBlank()) {
                                    FotoVorschau(
                                        uriString = material.fotoUri,
                                        modifier = Modifier.size(50.dp),
                                        onFotoAktion = { onFotoAktion(material) }
                                    )
                                    Spacer(Modifier.width(10.dp))
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .background(PrimaryOrange.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) { Text("📦", fontSize = 20.sp) }
                                    Spacer(Modifier.width(10.dp))
                                }

                                Column(Modifier.weight(1f)) {
                                    Text(material.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(material.gruppe.ifBlank { "Sonstige" }, color = TextGray, fontSize = 12.sp)
                                    val niedrig = !material.warnungIgnorieren && material.bestand <= material.warnGrenze
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "Bestand: ${material.bestand} ${material.standardEinheit.ifBlank { "Stk" }}",
                                            color = if (niedrig) PrimaryOrange else TextGray,
                                            fontSize = 11.sp,
                                            fontWeight = if (niedrig) FontWeight.Bold else FontWeight.Normal
                                        )
                                        if (niedrig) {
                                            Spacer(Modifier.width(5.dp))
                                            Text("!", color = PrimaryOrange, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    if (material.barcode.isNotBlank()) Text("Barcode: ${material.barcode}", color = TextGray, fontSize = 11.sp)
                                }

                                Text("${String.format("%.2f", material.standardPreis)} €", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Divider(color = CardBorder)
                        }
                    }
                }
            }
        }

        if (gefiltert.isEmpty()) {
            item { InfoCard { Text(if (suchText.isNotBlank()) "Keine Materialien gefunden." else "Noch kein Material angelegt.", color = TextGray) } }
        }
    }
}
