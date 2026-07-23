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

// Aufgeteilt aus StartseiteUiPart2.kt – Teil 2 von 3. Funktional unverändert.

@Composable
fun ProjektLogoEditor(
    logoUri: String,
    onLogoUri: (String) -> Unit,
    logoScale: Float,
    onLogoScale: (Float) -> Unit,
    logoOffsetX: Float,
    onLogoOffsetX: (Float) -> Unit,
    logoOffsetY: Float,
    onLogoOffsetY: (Float) -> Unit
) {
    val context = LocalContext.current
    var kameraUri by remember { mutableStateOf<Uri?>(null) }

    val galerieLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
                // Einige Galerie-Apps liefern keine dauerhafte Berechtigung.
            }
            onLogoUri(uri.toString())
            onLogoScale(1f)
            onLogoOffsetX(0f)
            onLogoOffsetY(0f)
        }
    }

    val kameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { erfolgreich ->
        if (erfolgreich && kameraUri != null) {
            onLogoUri(kameraUri.toString())
            onLogoScale(1f)
            onLogoOffsetX(0f)
            onLogoOffsetY(0f)
        }
        kameraUri = null
    }

    fun kameraStarten() {
        val uri = erstelleKameraBildUri(context)
        if (uri != null) {
            kameraUri = uri
            kameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Kamera konnte nicht vorbereitet werden", Toast.LENGTH_SHORT).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text("Projektlogo / Objektbild", color = PrimaryOrange, fontWeight = FontWeight.Bold)
        Text("Wähle ein Bild oder nimm eins mit der Kamera auf. Danach kannst du es für die Visitenkarte verschieben und zoomen.", color = TextGray, fontSize = 12.sp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                .background(if (BauPlannerDarkMode) Color(0xFF0B0B0B) else Color(0xFFF6F4F0), RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (logoUri.isNotBlank()) {
                ZuschneidbaresBildAusUri(
                    uriString = logoUri,
                    modifier = Modifier.fillMaxSize(),
                    rund = false,
                    scale = logoScale,
                    offsetX = logoOffsetX,
                    offsetY = logoOffsetY,
                    platzhalter = "Logo"
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🖼", fontSize = 34.sp)
                    Text("Noch kein Projektlogo", color = TextGray, fontSize = 13.sp)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { galerieLauncher.launch(arrayOf("image/*")) },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Galerie") }

            OutlinedButton(
                onClick = { kameraStarten() },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                border = BorderStroke(1.dp, PrimaryOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Kamera") }
        }

        if (logoUri.isNotBlank()) {
            TextButton(onClick = {
                onLogoUri("")
                onLogoScale(1f)
                onLogoOffsetX(0f)
                onLogoOffsetY(0f)
            }) { Text("Logo entfernen", color = TextGray) }
            BildAusrichtungRegler(logoScale, logoOffsetX, logoOffsetY, onLogoScale, onLogoOffsetX, onLogoOffsetY)
        }
    }
}


@Composable
fun KundenLogoAnzeige(
    kunde: Kunde,
    modifier: Modifier = Modifier.size(42.dp),
    rund: Boolean = true
) {
    if (kunde.kundenLogoUri.isNotBlank()) {
        ZuschneidbaresBildAusUri(
            uriString = kunde.kundenLogoUri,
            modifier = modifier,
            rund = rund,
            scale = kunde.logoScale,
            offsetX = kunde.logoOffsetX,
            offsetY = kunde.logoOffsetY,
            platzhalter = "Logo"
        )
    } else {
        val form = if (rund) CircleShape else RoundedCornerShape(12.dp)
        Box(modifier = modifier.clip(form).background(PrimaryOrange.copy(alpha = 0.18f), form), contentAlignment = Alignment.Center) {
            Text(kunde.name.take(1).uppercase(), color = PrimaryOrange, fontWeight = FontWeight.Bold)
        }
    }
}


fun kundenOrtAusAdresse(adresse: String): String {
    val clean = adresse.trim()
    if (clean.isBlank()) return "Adresse nicht hinterlegt"
    val parts = clean.split(",").map { it.trim() }.filter { it.isNotBlank() }
    if (parts.size >= 2) return parts.last()
    val tokens = clean.split(" ").filter { it.isNotBlank() }
    val plzIndex = tokens.indexOfFirst { it.length == 5 && it.all { c -> c.isDigit() } }
    return if (plzIndex >= 0 && plzIndex + 1 < tokens.size) tokens.drop(plzIndex + 1).joinToString(" ") else clean
}


fun adresseMitPlz(adresse: String, plz: String): String {
    val a = adresse.trim()
    val p = plz.trim()
    return when {
        a.isBlank() -> p
        p.isBlank() -> a
        a.contains(p) -> a
        else -> "$p $a"
    }
}


fun kundenPreisChipText(projekte: List<BauProjekt>): Pair<String, Boolean>? {
    if (projekte.isEmpty()) return null
    val festpreisSumme = projekte.filter { it.kalkulationIstFestpreis }.sumOf { it.festpreis }
    if (festpreisSumme > 0.0) {
        val betrag = String.format(Locale.GERMANY, "%,.2f", festpreisSumme)
        return "Festpreis: $betrag €" to false
    }
    val stunden = projekte.mapNotNull { it.kalkulationStundensatz.replace(",", ".").toDoubleOrNull() }.firstOrNull { it > 0.0 }
    if (stunden != null) {
        val betrag = String.format(Locale.GERMANY, "%.0f", stunden)
        return "Stundenpreis: $betrag €/Std." to true
    }
    return null
}


@Composable
fun KundenFilterChipNeu(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .height(36.dp)
            .clickable { onClick() },
        color = if (selected) Color(0xFFFFF8F3) else BauCard,
        contentColor = if (selected) PrimaryOrange else BauTextDark,
        border = BorderStroke(1.dp, if (selected) PrimaryOrange else BauBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
