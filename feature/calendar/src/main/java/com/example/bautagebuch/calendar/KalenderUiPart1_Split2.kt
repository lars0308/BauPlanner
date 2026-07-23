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

// Aufgeteilt aus KalenderUiPart1.kt – Teil 2 von 2. Funktional unverändert.

@Composable
fun BpMonthCalendarCard(
    monthStartMillis: Long,
    selectedDateKey: String,
    markedDateKeys: Set<String>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val dayNames = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
    val cells = remember(monthStartMillis, markedDateKeys) { bpBuildMonthCells(monthStartMillis, markedDateKeys) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Kalender",
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onPreviousMonth, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Text("‹", color = PrimaryOrange, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = bpMonthLabel(monthStartMillis),
                    color = TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onNextMonth, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Text("›", color = PrimaryOrange, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth()) {
                dayNames.forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        color = TextGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    week.forEach { cell ->
                        val isSelected = cell.dateKey == selectedDateKey
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.88f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSelected -> PrimaryOrange
                                        cell.isToday -> MutedOrange
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable(enabled = cell.dayNumber > 0) { onSelectDate(cell.dateKey) }
                                .padding(vertical = 8.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (cell.dayNumber > 0) cell.dayNumber.toString() else "",
                                color = when {
                                    isSelected -> Color.White
                                    cell.isCurrentMonth -> TextWhite
                                    else -> TextGray.copy(alpha = 0.55f)
                                },
                                fontSize = 13.sp,
                                fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            cell.hasEntry && isSelected && cell.dayNumber > 0 -> Color.White
                                            cell.hasEntry && cell.dayNumber > 0 -> PrimaryOrange
                                            else -> Color.Transparent
                                        }
                                    )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}


@Composable
fun BpKalenderTerminKarte(
    termin: KalenderTermin,
    ausgewaehlt: Boolean,
    auswahlModus: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleErledigt: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(
            containerColor = when {
                ausgewaehlt -> PrimaryOrange.copy(alpha = 0.14f)
                termin.erledigt -> CardBackground.copy(alpha = 0.72f)
                else -> CardBackground
            }
        ),
        border = BorderStroke(1.dp, if (termin.erledigt) SuccessGreen.copy(alpha = 0.5f) else CardBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(84.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = termin.datum,
                    color = if (termin.erledigt) SuccessGreen else PrimaryOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = termin.uhrzeit.ifBlank { "Termin" },
                    color = TextWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(termin.kundenName.ifBlank { "Kunde" }, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (termin.projektName.isNotBlank()) Text(termin.projektName, color = TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (termin.adresse.isNotBlank()) Text(termin.adresse, color = TextGray, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (termin.notiz.isNotBlank()) Text(termin.notiz, color = PrimaryOrange, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
                if (auswahlModus || ausgewaehlt) {
                    Text(if (ausgewaehlt) "✓" else "○", color = PrimaryOrange, fontSize = 20.sp)
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = if (termin.erledigt) "✓" else "○",
                    color = if (termin.erledigt) SuccessGreen else TextGray,
                    fontSize = 22.sp,
                    modifier = Modifier.clickable { onToggleErledigt() }
                )
            }
        }
    }
}
