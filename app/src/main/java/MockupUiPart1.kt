package com.example.bautagebuch

import com.example.bautagebuch.ui.common.*
import com.example.bautagebuch.home.BpSafeActionButton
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

// Aufgeteilt aus MockupUiPart1.kt – Teil 1 von 3. Funktional unverändert.

@Composable
fun BpAufklappChevron(offen: Boolean, modifier: Modifier = Modifier) {
    // FIX80: schöner, ruhiger Aufklapp-Indikator statt Text-Pfeil.
    // Kein rekursiver Composable-Aufruf, nur kleine Card + Canvas-Chevron.
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (offen) PrimaryOrange.copy(alpha = 0.14f) else BauSoftOrange)
            .border(1.dp, PrimaryOrange.copy(alpha = if (offen) 0.40f else 0.22f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(15.dp)) {
            val stroke = 2.4.dp.toPx()
            val w = size.width
            val h = size.height
            if (offen) {
                drawLine(
                    color = PrimaryOrange,
                    start = Offset(w * 0.18f, h * 0.62f),
                    end = Offset(w * 0.50f, h * 0.34f),
                    strokeWidth = stroke
                )
                drawLine(
                    color = PrimaryOrange,
                    start = Offset(w * 0.50f, h * 0.34f),
                    end = Offset(w * 0.82f, h * 0.62f),
                    strokeWidth = stroke
                )
            } else {
                drawLine(
                    color = PrimaryOrange,
                    start = Offset(w * 0.18f, h * 0.38f),
                    end = Offset(w * 0.50f, h * 0.66f),
                    strokeWidth = stroke
                )
                drawLine(
                    color = PrimaryOrange,
                    start = Offset(w * 0.50f, h * 0.66f),
                    end = Offset(w * 0.82f, h * 0.38f),
                    strokeWidth = stroke
                )
            }
        }
    }
}


@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun AppVorschau() {
    BauPlanerApp()
}


// =====================================================================================
// BAUPLANNER 1.1.2 - KOMPLETTES HELL-DESIGN NACH MOCKUP
// Alles bewusst in EINER Datei: wiederverwendbare UI-Bausteine + neue Screens.
// Die alte Logik/Datenhaltung bleibt im Hintergrund erhalten; diese Screens ersetzen nur die Optik.
// =====================================================================================


val BpBg: Color
    @Composable
    get() = if (BauPlannerDarkMode) Color(0xFF050505) else Color(0xFFFAFAFA)


val BpCard: Color
    @Composable
    get() = if (BauPlannerDarkMode) Color(0xFF101010) else Color.White


val BpText: Color
    @Composable
    get() = if (BauPlannerDarkMode) Color.White else Color(0xFF171717)


val BpMuted: Color
    @Composable
    get() = if (BauPlannerDarkMode) Color(0xFFA8A8A8) else Color(0xFF5F6570)


val BpLine: Color
    @Composable
    get() = if (BauPlannerDarkMode) Color(0xFF2A2A2A) else Color(0xFFE8E8E8)


val BpSoftOrange: Color
    @Composable
    get() = if (BauPlannerDarkMode) Color(0xFF2A1608) else Color(0xFFFFF1E8)


val BpSoftGreen: Color
    @Composable
    get() = if (BauPlannerDarkMode) Color(0xFF102314) else Color(0xFFEAF8E4)


val BpSoftBlue: Color
    @Composable
    get() = if (BauPlannerDarkMode) Color(0xFF0E1B33) else Color(0xFFEAF2FF)


val BpSoftYellow: Color
    @Composable
    get() = if (BauPlannerDarkMode) Color(0xFF2A2108) else Color(0xFFFFF1D5)


@Composable
fun BpScreenShell(
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().background(BpBg).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 96.dp)
    ) {
        item { BpHeader(actionText = actionText, onAction = onAction) }
        item { Column(content = content) }
    }
}


@Composable
fun BpHeader(
    actionText: String? = null,
    onAction: () -> Unit = {},
    zeigeTagesSpruch: Boolean = false,
    onTagesSpruchFertig: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            HelmetLogo(
                modifier = Modifier.size(42.dp),
                zeigeTagesSpruch = zeigeTagesSpruch,
                onTagesSpruchFertig = onTagesSpruchFertig
            )
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Bau", color = BpText, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text("Planner", color = PrimaryOrange, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
        if (!actionText.isNullOrBlank()) {
            BpOutlineButton(text = actionText, onClick = onAction)
        }
    }
}


@Composable
fun BpOutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BpSafeActionButton(
        text = text,
        onClick = onClick,
        modifier = modifier
    )
}


@Composable
fun BpCardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BpCard),
        border = BorderStroke(1.dp, BpLine),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) { Column(Modifier.padding(12.dp), content = content) }
}


@Composable
fun BpStatusChip(text: String, colorType: String = "orange") {
    val bg = when (colorType.lowercase()) {
        "green", "aktiv", "geplant", "fertig" -> BpSoftGreen
        "blue", "bestätigt" -> BpSoftBlue
        "yellow" -> BpSoftYellow
        else -> BpSoftOrange
    }
    val fg = when (colorType.lowercase()) {
        "green", "aktiv", "geplant", "fertig" -> Color(0xFF2E7D32)
        "blue", "bestätigt" -> Color(0xFF2563EB)
        else -> PrimaryOrange
    }
    Box(
        modifier = Modifier.background(bg, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
}


@Composable
fun BpMiniChip(text: String, selected: Boolean = false, onClick: () -> Unit = {}) {
    Surface(
        modifier = Modifier.height(36.dp).clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) BpSoftOrange else BpCard,
        border = BorderStroke(1.dp, if (selected) PrimaryOrange else BpLine)
    ) {
        Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(text, color = if (selected) PrimaryOrange else BpText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
