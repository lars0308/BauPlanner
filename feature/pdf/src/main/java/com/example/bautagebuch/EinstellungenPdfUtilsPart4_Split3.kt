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

// Aufgeteilt aus EinstellungenPdfUtilsPart4.kt – Teil 3 von 3. Funktional unverändert.



fun parseTerminZeitMillis(datum: String, uhrzeit: String): Long? {
    return try {
        val teile = datum.split(".")
        if (teile.size < 3) return null

        val tag = teile[0].toInt()
        val monat = teile[1].toInt() - 1
        val jahr = teile[2].toInt()

        val zeit = uhrzeit.ifBlank { "08:00" }.split(":")
        val stunde = zeit.getOrNull(0)?.filter { it.isDigit() }?.toIntOrNull() ?: 8
        val minute = zeit.getOrNull(1)?.filter { it.isDigit() }?.toIntOrNull() ?: 0

        Calendar.getInstance().apply {
            set(Calendar.YEAR, jahr)
            set(Calendar.MONTH, monat)
            set(Calendar.DAY_OF_MONTH, tag)
            set(Calendar.HOUR_OF_DAY, stunde)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    } catch (_: Exception) {
        null
    }
}


fun planeTerminBenachrichtigung(
    context: Context,
    titel: String,
    text: String,
    datum: String,
    uhrzeit: String,
    requestCode: Int,
    erinnerungStunde: Int = 7,
    erinnerungMinute: Int = 0,
    zusaetzlichVortag: Boolean = false,
    aktiv: Boolean = true
) {
    if (!aktiv) return

    fun alarmPlanen(zeitMillis: Long, code: Int, titelText: String, inhaltText: String) {
        if (zeitMillis < System.currentTimeMillis()) return

        val intent = Intent(context, TerminReminderReceiver::class.java).apply {
            putExtra("titel", titelText)
            putExtra("text", inhaltText)
            putExtra("requestCode", code)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Absichtlich KEIN setExactAndAllowWhileIdle:
        // das crasht auf manchen Geräten ohne SCHEDULE_EXACT_ALARM Berechtigung.
        alarmManager.set(
            AlarmManager.RTC_WAKEUP,
            zeitMillis,
            pendingIntent
        )
    }

    try {
        val terminZeit = parseTerminZeitMillis(datum, uhrzeit) ?: return
        val stunde = erinnerungStunde.coerceIn(0, 23)
        val minute = erinnerungMinute.coerceIn(0, 59)

        val erinnerung = Calendar.getInstance().apply {
            timeInMillis = terminZeit
            set(Calendar.HOUR_OF_DAY, stunde)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        alarmPlanen(erinnerung, requestCode, titel, text)

        if (zusaetzlichVortag) {
            val vortag = Calendar.getInstance().apply {
                timeInMillis = erinnerung
                add(Calendar.DAY_OF_MONTH, -1)
            }.timeInMillis
            alarmPlanen(vortag, requestCode + 100000, "Termin morgen", text)
        }
    } catch (_: Exception) {
        // App darf wegen einer Erinnerung niemals abstürzen.
    }
}


fun bauPlannerKalenderPendingIntent(context: Context, requestCode: Int): PendingIntent {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
        putExtra("bauplanner_start_tab", "kalender")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    } ?: Intent()

    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}


fun sendeHeuteTerminBenachrichtigung(context: Context, hinweise: List<String>) {
    if (hinweise.isEmpty()) return

    val heute = heutigesDatum()
    val prefs = context.getSharedPreferences("bauplanner_notifications", Context.MODE_PRIVATE)
    if (prefs.getString("heute_termin_$heute", "") == hinweise.joinToString("|")) return

    val channelId = "bauplaner_termine"
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager.createNotificationChannel(
            NotificationChannel(channelId, "BauPlaner Termine", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    val notification = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Termin heute")
        .setContentText(hinweise.first().removePrefix("📅 "))
        .setStyle(NotificationCompat.BigTextStyle().bigText(hinweise.joinToString("\n") { it.removePrefix("📅 ") }))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(bauPlannerKalenderPendingIntent(context, heute.hashCode()))
        .setAutoCancel(true)
        .build()

    try {
        manager.notify(heute.hashCode(), notification)
        prefs.edit().putString("heute_termin_$heute", hinweise.joinToString("|")).apply()
    } catch (_: SecurityException) {
        // Keine Berechtigung für Benachrichtigungen.
    } catch (_: Exception) {
        // Benachrichtigung darf die App nicht stoppen.
    }
}


class TerminReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val channelId = "bauplaner_termine"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "BauPlaner Termine",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val requestCode = intent.getIntExtra("requestCode", System.currentTimeMillis().toInt())

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(intent.getStringExtra("titel") ?: "Termin heute")
            .setContentText(intent.getStringExtra("text") ?: "Du hast heute einen Termin.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(bauPlannerKalenderPendingIntent(context, requestCode))
            .setAutoCancel(true)
            .build()

        try {
            manager.notify(System.currentTimeMillis().toInt(), notification)
        } catch (_: SecurityException) {
            // Android 13+: Wenn POST_NOTIFICATIONS fehlt, nicht crashen.
        } catch (_: Exception) {
            // Keine Benachrichtigung darf die App stoppen.
        }
    }
}
