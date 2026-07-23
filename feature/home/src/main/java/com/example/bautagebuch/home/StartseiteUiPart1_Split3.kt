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

// Aufgeteilt aus StartseiteUiPart1.kt – Teil 3 von 3. Funktional unverändert.



@Composable
fun BpSafeActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .zIndex(200f)
            .clip(RoundedCornerShape(22.dp))
            .background(BpCard, RoundedCornerShape(22.dp))
            .border(1.3.dp, PrimaryOrange, RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = PrimaryOrange,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


@Composable
fun SpeechBubble(title: String, text: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier.heightIn(min = 118.dp).shadow(2.dp, RoundedCornerShape(16.dp)), colors = CardDefaults.cardColors(containerColor = BauCard), border = BorderStroke(1.dp, BauBorder), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(title, color = BauTextDark, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text(text, color = BauTextDark, fontSize = 17.sp, lineHeight = 25.sp)
        }
    }
}


@Composable
fun DashboardStatCard(title: String, icon: String, main: String, mainLabel: String, second: String, secondLabel: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(modifier = modifier.height(178.dp).clickable { onClick() }.shadow(2.dp, RoundedCornerShape(20.dp)), colors = CardDefaults.cardColors(containerColor = BauCard), border = BorderStroke(1.dp, BauBorder), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = BauTextDark, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                CircleIcon(icon)
            }
            Spacer(Modifier.height(12.dp))
            Text(main, color = BauTextDark, fontSize = 34.sp, fontWeight = FontWeight.Medium)
            Text(mainLabel, color = BauTextMuted, fontSize = 14.sp)
            Divider(color = BauBorder, modifier = Modifier.padding(vertical = 10.dp))
            Text(second, color = BauTextDark, fontSize = 26.sp, fontWeight = FontWeight.Medium)
            Text(secondLabel, color = BauTextMuted, fontSize = 14.sp)
        }
    }
}


@Composable
fun OpenNachweiseCard(count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(modifier = modifier.height(178.dp).clickable { onClick() }.shadow(2.dp, RoundedCornerShape(20.dp)), colors = CardDefaults.cardColors(containerColor = BauCard), border = BorderStroke(1.dp, BauBorder), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Offene Nachweise", color = BauTextDark, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                CircleIcon("▯")
            }
            Spacer(Modifier.height(12.dp))
            Text(count.toString(), color = BauTextDark, fontSize = 34.sp)
            Text("Nachweise\noffen", color = BauTextMuted, fontSize = 16.sp, lineHeight = 22.sp)
            Divider(color = BauBorder, modifier = Modifier.padding(vertical = 10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Anzeigen", color = PrimaryOrange, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("›", color = PrimaryOrange, fontSize = 30.sp)
            }
        }
    }
}


@Composable
fun CircleIcon(text: String) {
    Box(modifier = Modifier.size(48.dp).background(BauSoftOrange, CircleShape), contentAlignment = Alignment.Center) {
        Text(text, color = PrimaryOrange, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}


@Composable
fun WarningCard(title: String, text: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().height(90.dp).clickable { onClick() }.shadow(2.dp, RoundedCornerShape(18.dp)), colors = CardDefaults.cardColors(containerColor = BauCard), border = BorderStroke(1.dp, BauBorder), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(54.dp).background(PrimaryOrange, CircleShape), contentAlignment = Alignment.Center) { Text("!", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = BauTextDark, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(text, color = BauTextMuted, fontSize = 13.sp, lineHeight = 18.sp)
            }
            Text("›", color = PrimaryOrange, fontSize = 34.sp)
        }
    }
}


@Composable
fun PinnedNotesCard() {
    Card(modifier = Modifier.fillMaxWidth().shadow(2.dp, RoundedCornerShape(18.dp)), colors = CardDefaults.cardColors(containerColor = BauCard), border = BorderStroke(1.dp, BauBorder), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⌖", color = PrimaryOrange, fontSize = 26.sp)
                Spacer(Modifier.width(14.dp))
                Text("Angepinnt", color = BauTextDark, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                PostIt("Material für\nMüller nachbestellen", Modifier.weight(1f).rotateSafe(-3f))
                PostIt("Fotos später\nhochladen", Modifier.weight(1f).rotateSafe(3f))
            }
        }
    }
}


fun Modifier.rotateSafe(degrees: Float): Modifier = this


@Composable
fun PostIt(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.height(84.dp).background(BpSoftOrange, RoundedCornerShape(2.dp)).shadow(5.dp), contentAlignment = Alignment.Center) {
        Text(text, color = BauTextDark, fontSize = 17.sp, textAlign = TextAlign.Center, lineHeight = 24.sp)
        Text("×", color = BauTextDark, fontSize = 22.sp, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
    }
}


@Composable
fun ModernSearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = BauTextMuted) },
        leadingIcon = { Text("⌕", color = BauTextDark, fontSize = 26.sp) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().height(58.dp),
        colors = TextFieldDefaults.colors(
            focusedTextColor = BauTextDark,
            unfocusedTextColor = BauTextDark,
            focusedContainerColor = BauCard,
            unfocusedContainerColor = BauCard,
            focusedIndicatorColor = BauBorder,
            unfocusedIndicatorColor = BauBorder,
            cursorColor = PrimaryOrange
        ),
        shape = RoundedCornerShape(18.dp)
    )
}


@Composable
fun BauFilterChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        color = if (selected) Color.White else BauBackground,
        contentColor = if (selected) PrimaryOrange else BauTextDark,
        border = BorderStroke(1.dp, if (selected) PrimaryOrange else BauBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(text, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}
