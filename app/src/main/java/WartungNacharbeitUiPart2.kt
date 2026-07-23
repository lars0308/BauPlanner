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
fun NacharbeitDialog(
    projekt: BauProjekt,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean) -> Unit
) {
    var datum by remember { mutableStateOf(heutigesDatum()) }
    var notiz by remember { mutableStateOf("") }
    var wartung by remember { mutableStateOf(false) }
    var wartungMaterial by remember { mutableStateOf("") }
    var wartungInfos by remember { mutableStateOf("") }

    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f),
        containerColor = CardBackground,
        title = { Text("Weitere Arbeit / Wartung", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Text(projekt.name, color = TextWhite, fontWeight = FontWeight.Bold) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AuswahlButton("Nacharbeit", !wartung, Modifier.weight(1f)) { wartung = false }
                        AuswahlButton("Wartung", wartung, Modifier.weight(1f)) { wartung = true }
                    }
                }
                item { DatumAuswahlFeld(datum, { datum = it }, "Datum auswählen", pflicht = true) }
                item { DarkTextField(notiz, { notiz = it }, if (wartung) "Wartungsnotiz" else "Notiz z. B. Nacharbeiten / weiterer Einsatz", minHeight = 90.dp) }

                if (wartung) {
                    item { DarkTextField(wartungMaterial, { wartungMaterial = it }, "Material / Ersatzteile", minHeight = 80.dp) }
                    item { DarkTextField(wartungInfos, { wartungInfos = it }, "Wichtige Wartungsinfos", minHeight = 90.dp) }
                }

                item {
                    Text(
                        "Das Projekt wird archiviert und am gewählten Datum wieder aktiv.",
                        color = TextGray,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                onClick = {
                    if (datum.isNotBlank()) {
                        val volleNotiz = buildString {
                            append(notiz)
                            if (wartung && wartungMaterial.isNotBlank()) append("\n\nMaterial:\n").append(wartungMaterial)
                            if (wartung && wartungInfos.isNotBlank()) append("\n\nWichtige Infos:\n").append(wartungInfos)
                        }
                        onSave(datum, volleNotiz, wartung)
                    }
                }
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen", color = TextGray) } }
    )
}
