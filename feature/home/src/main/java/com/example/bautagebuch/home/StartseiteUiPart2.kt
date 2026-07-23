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

// Aufgeteilt aus StartseiteUiPart2.kt – Teil 1 von 3. Funktional unverändert.

@Composable
fun RundesBildAusUri(
    uriString: String,
    modifier: Modifier = Modifier.size(110.dp)
) {
    val context = LocalContext.current
    val bitmap = remember(uriString) {
        try {
            if (uriString.isNotBlank()) {
                context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input ->
                    BitmapFactory.decodeStream(input)
                }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(PrimaryOrange.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Kundenlogo",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Text("Logo", color = PrimaryOrange, fontWeight = FontWeight.Bold)
        }
    }
}


@Composable
fun ZuschneidbaresBildAusUri(
    uriString: String,
    modifier: Modifier = Modifier,
    rund: Boolean = true,
    scale: Float = 1f,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
    platzhalter: String = "Logo"
) {
    val context = LocalContext.current
    val bitmap = remember(uriString) {
        try {
            if (uriString.isNotBlank()) {
                context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input -> BitmapFactory.decodeStream(input) }
            } else null
        } catch (_: Exception) { null }
    }
    val form = if (rund) CircleShape else RoundedCornerShape(12.dp)
    Box(
        modifier = modifier.clip(form).background(PrimaryOrange.copy(alpha = 0.12f), form),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = platzhalter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Wichtig: Das Bild wird hinter der Kreis-/Kartenmaske verschoben.
                        // Die Verschiebung wird begrenzt, damit niemals der App-Hintergrund sichtbar wird.
                        // Logos/Materialbilder sollen nicht mehr zu stark zugeschnitten werden.
                        // Standard ist jetzt eher "Logo komplett zeigen". Zoomen/Verschieben bleibt möglich.
                        val safeScale = scale.coerceIn(0.70f, 2.40f)
                        val maxX = (this.size.width * safeScale * 0.35f).coerceAtLeast(0f)
                        val maxY = (this.size.height * safeScale * 0.35f).coerceAtLeast(0f)
                        scaleX = safeScale
                        scaleY = safeScale
                        translationX = offsetX.coerceIn(-maxX, maxX)
                        translationY = offsetY.coerceIn(-maxY, maxY)
                    },
                contentScale = ContentScale.Fit
            )
        } else {
            Text(platzhalter.take(8), color = PrimaryOrange, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}


@Composable
fun BildAusrichtungRegler(
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    onScale: (Float) -> Unit,
    onOffsetX: (Float) -> Unit,
    onOffsetY: (Float) -> Unit
) {
    Text("Bild ausrichten", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    Text("Zoomen und verschieben. Standardmäßig wird das Logo kleiner angezeigt, damit nichts unnötig abgeschnitten wird.", color = TextGray, fontSize = 11.sp)
    Spacer(Modifier.height(6.dp))
    Text("Zoom", color = TextGray, fontSize = 12.sp)
    Slider(value = scale.coerceIn(0.70f, 2.4f), onValueChange = onScale, valueRange = 0.70f..2.4f)
    Text("Links / Rechts", color = TextGray, fontSize = 12.sp)
    Slider(value = offsetX.coerceIn(-80f, 80f), onValueChange = onOffsetX, valueRange = -80f..80f)
    Text("Hoch / Runter", color = TextGray, fontSize = 12.sp)
    Slider(value = offsetY.coerceIn(-80f, 80f), onValueChange = onOffsetY, valueRange = -80f..80f)
}


