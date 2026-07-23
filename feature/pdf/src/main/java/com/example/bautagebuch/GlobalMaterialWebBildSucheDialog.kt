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


internal data class GlobalWebBildTreffer(
    val titel: String,
    val bildUrl: String,
    val quelle: String
)

internal suspend fun sucheGlobaleMaterialBilder(suchbegriff: String): List<GlobalWebBildTreffer> = withContext(Dispatchers.IO) {
    val apiKey = BuildConfig.SERPAPI_KEY
    if (apiKey.isBlank() || suchbegriff.isBlank()) return@withContext emptyList()
    runCatching {
        val query = URLEncoder.encode(suchbegriff, "UTF-8")
        val url = URL("https://serpapi.com/search.json?engine=google_images&q=$query&api_key=$apiKey&ijn=0")
        val text = url.readText()
        val root = JSONObject(text)
        val images = root.optJSONArray("images_results") ?: JSONArray()
        (0 until images.length()).mapNotNull { index ->
            val item = images.optJSONObject(index) ?: return@mapNotNull null
            val imageUrl = item.optString("thumbnail").ifBlank { item.optString("original") }
            if (imageUrl.isBlank()) null else GlobalWebBildTreffer(
                titel = item.optString("title").ifBlank { "Materialbild" },
                bildUrl = imageUrl,
                quelle = item.optString("source").ifBlank { "Google Images" }
            )
        }.take(24)
    }.getOrElse { emptyList() }
}


@Composable
fun GlobalMaterialWebBildSucheDialog(
    startSuchbegriff: String,
    onDismiss: () -> Unit,
    onBildUebernehmen: (String) -> Unit
) {
    var suchtext by remember(startSuchbegriff) { mutableStateOf(startSuchbegriff) }
    var treffer by remember { mutableStateOf<List<GlobalWebBildTreffer>>(emptyList()) }
    var ausgewaehlt by remember { mutableStateOf<String?>(null) }
    var laedt by remember { mutableStateOf(false) }
    var fehler by remember { mutableStateOf<String?>(null) }

    suspend fun starten() {
        laedt = true
        fehler = null
        treffer = sucheGlobaleMaterialBilder(suchtext)
        if (treffer.isEmpty()) fehler = "Keine Bilder gefunden oder API-Key fehlt."
        laedt = false
    }

    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { starten() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        title = { Text("Materialbild suchen", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 620.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkTextField(suchtext, { suchtext = it }, "Suchbegriff")
                Button(
                    onClick = { scope.launch { starten() } },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Suchen") }
                if (laedt) Text("Suche läuft...", color = TextGray, fontSize = 12.sp)
                fehler?.let { Text(it, color = PrimaryOrange, fontSize = 12.sp) }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f, fill = false)) {
                    items(treffer) { bild ->
                        val aktiv = ausgewaehlt == bild.bildUrl
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { ausgewaehlt = bild.bildUrl },
                            colors = CardDefaults.cardColors(containerColor = if (aktiv) PrimaryOrange.copy(alpha = 0.16f) else DarkBackground),
                            border = BorderStroke(1.dp, if (aktiv) PrimaryOrange else CardBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                FotoVorschau(bild.bildUrl, Modifier.size(64.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(bild.titel, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(bild.quelle, color = TextGray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (aktiv) Text("✓", color = PrimaryOrange, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { ausgewaehlt?.let(onBildUebernehmen) },
                enabled = ausgewaehlt != null,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)
            ) { Text("Bild übernehmen") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen", color = TextGray) } }
    )
}

