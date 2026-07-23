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

// Aufgeteilt aus DialogeUndKartenUiPart2.kt – Teil 2 von 3. Funktional unverändert.

@Composable
fun MaterialAuswahlBox(
    katalog: List<GlobalMaterial>,
    aktuellerName: String,
    onNameChange: (String) -> Unit,
    onAuswahl: (GlobalMaterial) -> Unit
) {
    var offen by remember { mutableStateOf(false) }
    var suche by remember(aktuellerName) { mutableStateOf(aktuellerName) }

    val gefiltert = katalog
        .distinctBy { it.name.lowercase() }
        .filter {
            suche.isBlank() ||
                    it.name.contains(suche, ignoreCase = true) ||
                    String.format("%.2f", it.standardPreis).contains(suche, ignoreCase = true)
        }
        .take(8)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DarkTextField(
                value = suche,
                onValueChange = {
                    suche = it
                    onNameChange(it)
                    offen = true
                },
                label = "Material suchen oder neu eingeben",
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = { offen = !offen },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Text(if (offen) "▲" else "▼", color = TextWhite, fontWeight = FontWeight.Bold)
            }
        }

        if (offen) {
            Spacer(Modifier.height(10.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkBackground),
                border = CardDefaults.outlinedCardBorder().copy(
                    width = 1.dp,
                    brush = androidx.compose.ui.graphics.SolidColor(CardBorder)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (gefiltert.isEmpty()) {
                        Text(
                            "Kein Material gefunden – wird beim Speichern neu angelegt.",
                            color = TextGray,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }

                    gefiltert.forEach { material ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (material.name == aktuellerName) PrimaryOrange.copy(alpha = 0.18f) else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    suche = material.name
                                    onAuswahl(material)
                                    offen = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (material.fotoUri.isNotBlank()) {
                                FotoVorschau(material.fotoUri, Modifier.size(42.dp))
                                Spacer(Modifier.width(8.dp))
                            }

                            Column(Modifier.weight(1f)) {
                                Text(
                                    material.name,
                                    color = TextWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    material.gruppe.ifBlank { "Ohne Gruppe" },
                                    color = TextGray,
                                    fontSize = 11.sp
                                )
                            }

                            Text(
                                "${String.format("%.2f", material.standardPreis)} €",
                                color = PrimaryOrange,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun SuchAuswahlBox(
    label: String,
    suche: String,
    onSuche: (String) -> Unit,
    aktuellerWert: String,
    optionen: List<String>,
    onAuswahl: (String) -> Unit
) {
    var offen by remember { mutableStateOf(false) }
    val gefiltert = optionen
        .distinct()
        .filter { suche.isBlank() || it.contains(suche, true) }
        .take(8)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DarkTextField(
                value = suche.ifBlank { aktuellerWert },
                onValueChange = {
                    onSuche(it)
                    offen = true
                },
                label = "Suchen / auswählen",
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = { offen = !offen },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Text(if (offen) "▲" else "▼", color = TextWhite, fontWeight = FontWeight.Bold)
            }
        }

        if (offen || suche.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkBackground),
                border = CardDefaults.outlinedCardBorder().copy(
                    width = 1.dp,
                    brush = androidx.compose.ui.graphics.SolidColor(CardBorder)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (gefiltert.isEmpty()) {
                        Text("Keine Auswahl gefunden.", color = TextGray, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
                    }
                    gefiltert.forEach { option ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (option == aktuellerWert) PrimaryOrange.copy(alpha = 0.22f) else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    onAuswahl(option)
                                    onSuche("")
                                    offen = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(option, color = TextWhite, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
