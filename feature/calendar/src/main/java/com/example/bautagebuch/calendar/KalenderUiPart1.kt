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

// Aufgeteilt aus KalenderUiPart1.kt – Teil 1 von 2. Funktional unverändert.

fun erstelleKalenderTermine(
    projekte: List<BauProjekt>,
    termineMappen: Map<String, List<TerminEintrag>>
): List<KalenderTermin> {
    return termineMappen.flatMap { (projektId, termine) ->
        val projekt = projekte.firstOrNull { it.id == projektId }
        termine.map { termin ->
            val teile = termin.notizen.split(" ")
            val uhrzeit = teile.firstOrNull { it.contains(":") } ?: ""
            KalenderTermin(
                id = termin.id,
                projektId = projektId,
                kundenName = projekt?.kundeName?.ifBlank { projekt.ansprechpartner } ?: "",
                projektName = projekt?.name ?: termin.gewerk,
                datum = termin.datum,
                uhrzeit = uhrzeit,
                adresse = projekt?.standort ?: "",
                notiz = termin.gewerk,
                erledigt = termin.erledigt
            )
        }
    }.sortedBy { it.datum }
}


data class BpCalendarDayCell(
    val dateKey: String,
    val dayNumber: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val hasEntry: Boolean
)


fun bpNormalizeDateKey(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    val parser = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
    parser.isLenient = false
    return runCatching { parser.format(parser.parse(trimmed)!!) }.getOrNull()
}


fun bpTodayDateKey(): String {
    return SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(Calendar.getInstance().time)
}


fun bpMonthStartMillis(dateKey: String): Long {
    val parser = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
    parser.isLenient = false
    val cal = Calendar.getInstance()
    val parsed = runCatching { parser.parse(dateKey) }.getOrNull()
    if (parsed != null) cal.time = parsed
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}


fun bpShiftMonth(monthStartMillis: Long, delta: Int): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = monthStartMillis }
    cal.add(Calendar.MONTH, delta)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}


fun bpMonthLabel(monthStartMillis: Long): String {
    return SimpleDateFormat("MMMM yyyy", Locale.GERMANY).format(java.util.Date(monthStartMillis))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.GERMANY) else it.toString() }
}


fun bpBuildMonthCells(monthStartMillis: Long, markedDateKeys: Set<String>): List<BpCalendarDayCell> {
    val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
    val todayKey = bpTodayDateKey()
    val monthCal = Calendar.getInstance().apply { timeInMillis = monthStartMillis }
    val firstDay = monthCal.clone() as Calendar
    firstDay.set(Calendar.DAY_OF_MONTH, 1)
    val firstDayOfWeek = (firstDay.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Montag=0
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val cells = mutableListOf<BpCalendarDayCell>()

    // Leere Felder vor dem 1. des Monats, damit der Monat korrekt unter Mo-So sitzt.
    repeat(firstDayOfWeek) {
        cells.add(
            BpCalendarDayCell(
                dateKey = "",
                dayNumber = 0,
                isCurrentMonth = false,
                isToday = false,
                hasEntry = false
            )
        )
    }

    // Nur echte Tage des aktuellen Monats anzeigen: 1 bis 28/29/30/31.
    repeat(daysInMonth) { index ->
        val dayCal = monthCal.clone() as Calendar
        dayCal.set(Calendar.DAY_OF_MONTH, index + 1)
        val key = formatter.format(dayCal.time)
        cells.add(
            BpCalendarDayCell(
                dateKey = key,
                dayNumber = index + 1,
                isCurrentMonth = true,
                isToday = key == todayKey,
                hasEntry = markedDateKeys.contains(key)
            )
        )
    }

    // Leere Felder am Ende, aber keine Folgemonats-Zahlen anzeigen.
    while (cells.size % 7 != 0) {
        cells.add(
            BpCalendarDayCell(
                dateKey = "",
                dayNumber = 0,
                isCurrentMonth = false,
                isToday = false,
                hasEntry = false
            )
        )
    }

    return cells
}
