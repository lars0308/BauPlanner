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

// Aufgeteilt aus MockupUiPart2.kt – Teil 1 von 3. Funktional unverändert.

@Composable
fun BpStickyNotesBoard(
    notes: List<SchnellNotizPin>,
    onDelete: (Int) -> Unit,
    onEdit: (Int) -> Unit
) {
    val boardHeight = (220 + ((notes.size.coerceAtLeast(1) - 1) / 2) * 110).dp
    BpCardBox(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Schnellnotizen", color = BpText, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("Post-its verschieben, vergrößern oder antippen", color = BpMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(boardHeight)
        ) {
            notes.forEachIndexed { index, note ->
                key(note.id) {
                    BpStickyNoteItem(
                        note = note,
                        index = index,
                        onDelete = { onDelete(index) },
                        onEdit = { onEdit(index) }
                    )
                }
            }
        }
    }
}


@Composable
fun BpStickyNoteItem(
    note: SchnellNotizPin,
    index: Int,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    var offsetX by remember(note.id) { mutableStateOf(note.offsetX) }
    var offsetY by remember(note.id) { mutableStateOf(note.offsetY) }
    var scale by remember(note.id) { mutableStateOf(note.scale.coerceIn(0.75f, 1.6f)) }
    val width = 132.dp * scale
    val height = 118.dp * scale

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .width(width)
            .height(height)
            .shadow(5.dp, RoundedCornerShape(6.dp))
            .background(BpSoftOrange, RoundedCornerShape(6.dp))
            .border(1.dp, PrimaryOrange.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .combinedClickable(onClick = onEdit, onLongClick = onEdit)
            .pointerInput(note.id) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .padding(10.dp)
    ) {
        Text(
            note.text,
            color = BpText,
            fontSize = (13f * scale.coerceAtMost(1.25f)).sp,
            lineHeight = (16f * scale.coerceAtMost(1.25f)).sp,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(end = 16.dp)
        )
        Text(
            "×",
            color = BpText,
            fontSize = (18f * scale.coerceAtMost(1.15f)).sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clickable { onDelete() }
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(24.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(PrimaryOrange.copy(alpha = 0.16f))
                .pointerInput(note.id + "_resize") {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        scale = (scale + (dragAmount.x + dragAmount.y) / 300f).coerceIn(0.75f, 1.6f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text("⇲", color = BpText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}


@Composable
fun BpSpeechBubble(title: String, text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.heightIn(min = 104.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BpCard),
        border = BorderStroke(1.dp, BpLine),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, color = BpText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text(text, color = BpText, fontSize = 12.5.sp, lineHeight = 16.sp)
        }
    }
}


@Composable
fun BpTodayCard(termine: Int, wartungen: Int, modifier: Modifier, onTermineClick: () -> Unit, onWartungenClick: () -> Unit) {
    BpCardBox(modifier.heightIn(min = 172.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Heute", color = BpText, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BpIconCircle("", 40.dp)
        }
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onTermineClick() }.padding(vertical = 2.dp)
        ) {
            Text("$termine", color = BpText, fontSize = 28.sp, fontWeight = FontWeight.Light)
            Text("Termine", color = BpMuted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(8.dp))
        Divider(color = BpLine)
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onWartungenClick() }.padding(vertical = 2.dp)
        ) {
            Text("$wartungen", color = BpText, fontSize = 26.sp, fontWeight = FontWeight.Light)
            Text("Wartungen", color = BpMuted, fontSize = 13.sp)
        }
    }
}
