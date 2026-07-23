package com.example.bautagebuch.home

import com.example.bautagebuch.ui.common.*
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

// Aufgeteilt aus StartseiteUiPart1.kt – Teil 1 von 3. Funktional unverändert.

@Composable
fun BauPlannerStartIntroOverlay(unternehmerName: String = "BauPlanner") {
    val context = LocalContext.current
    val entenBildId = remember {
        context.resources.getIdentifier("bauente_easter_egg", "drawable", context.packageName)
    }
    var animationStart by remember { mutableStateOf(false) }
    var entenWinkelZiel by remember { mutableStateOf(0f) }
    var quakSichtbar by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        animationStart = true
        kotlinx.coroutines.delay(260L)
        quakSichtbar = true
        // Kleiner Winkeffekt mit einem einzelnen PNG: Die Ente wackelt freundlich hin und her.
        listOf(-8f, 8f, -6f, 6f, -3f, 3f, 0f).forEach { ziel ->
            entenWinkelZiel = ziel
            kotlinx.coroutines.delay(140L)
        }
    }

    val logoScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (animationStart) 1f else 0.88f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 650)
    )
    val logoAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (animationStart) 1f else 0.15f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 650)
    )
    val entenRotation by androidx.compose.animation.core.animateFloatAsState(
        targetValue = entenWinkelZiel,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 120)
    )
    val quakAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (quakSichtbar) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 360)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9999f)
            .background(BauBackground)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                        alpha = logoAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(if (BauPlannerDarkMode) Color(0xFF111111) else Color.White)
                        .border(1.dp, BauBorder, RoundedCornerShape(32.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (entenBildId != 0) {
                        Image(
                            painter = painterResource(id = entenBildId),
                            contentDescription = "BauEnte winkt",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = entenRotation }
                        )
                    } else {
                        Text(
                            "🦆",
                            fontSize = 58.sp,
                            modifier = Modifier.graphicsLayer { rotationZ = entenRotation }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 8.dp, y = 4.dp)
                        .graphicsLayer { alpha = quakAlpha }
                        .clip(RoundedCornerShape(999.dp))
                        .background(PrimaryOrange)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Quak!", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                "Hallo ${unternehmerName.ifBlank { "BauPlanner" }}",
                color = BauTextDark,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text("Bau", color = BauTextDark, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Text("Planner", color = PrimaryOrange, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            }

            Spacer(Modifier.height(8.dp))

            Text(
                "deine Baustelle in der Hosentasche",
                color = BauTextMuted,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(26.dp))

            Box(
                modifier = Modifier
                    .width(150.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(PrimaryOrange.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(if (animationStart) 1f else 0.25f)
                        .background(PrimaryOrange)
                )
            }
        }
    }
}
