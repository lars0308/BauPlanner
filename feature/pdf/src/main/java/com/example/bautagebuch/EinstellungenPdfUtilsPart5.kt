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

fun erstellePdfEinstellungenVorschauUri(context: Context, settings: PdfSettings): Uri {
    val demoProjekt = BauProjekt(
        id = "pdf-vorschau",
        name = "PDF-Vorschau Projekt",
        standort = settings.firmenAdresse.ifBlank { "Musterstraße 1" },
        beschreibung = "Beispielhafte Leistungsbeschreibung für die PDF-Vorschau.",
        ansprechpartner = settings.firmenAnsprechpartner.ifBlank { settings.firmenName }.ifBlank { "BauPlanner" },
        status = "In Arbeit",
        kundeName = "Musterkunde",
        kundeEmail = settings.firmenEmail,
        kundeTelefon = settings.firmenTelefon,
        objektAdresse = settings.firmenAdresse.ifBlank { "Musterstraße 1" },
        rechnungsAdresse = settings.firmenAdresse.ifBlank { "Musterstraße 1" },
        festpreis = 123.45,
        kalkulationIstFestpreis = true
    )
    return erstelleLeistungsnachweisPdf(
        context = context,
        projekt = demoProjekt,
        kunde = "Musterkunde",
        email = settings.firmenEmail,
        telefon = settings.firmenTelefon,
        objektAdresse = demoProjekt.objektAdresse,
        rechnungsAdresse = demoProjekt.rechnungsAdresse,
        beschreibung = "Beispielhafte Leistungsbeschreibung für die PDF-Vorschau.",
        datum = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.GERMANY).format(java.util.Date()),
        stunden = "2",
        gesamt = 123.45,
        preiseAusblenden = false,
        unterschriftBitmap = null,
        settings = settings,
        materialien = listOf(MaterialEintrag("pdf-vorschau-mat", "Beispielmaterial", 1, 12.50, gruppe = "Sonstiges", einheit = "Stk")),
        istFestpreis = true,
        materialImPdfAnzeigen = true,
        nurInterneDatei = true
    )
}


fun oeffnePdfEinstellungenVorschau(context: Context, settings: PdfSettings) {
    try {
        val demoProjekt = BauProjekt(
            id = "pdf-vorschau",
            name = "PDF-Vorschau Projekt",
            standort = settings.firmenAdresse.ifBlank { "Musterstraße 1" },
            beschreibung = "Beispielhafte Leistungsbeschreibung für die PDF-Vorschau.",
            ansprechpartner = settings.firmenAnsprechpartner.ifBlank { settings.firmenName }.ifBlank { "BauPlanner" },
            status = "In Arbeit",
            kundeName = "Musterkunde",
            kundeEmail = settings.firmenEmail,
            kundeTelefon = settings.firmenTelefon,
            objektAdresse = settings.firmenAdresse.ifBlank { "Musterstraße 1" },
            rechnungsAdresse = settings.firmenAdresse.ifBlank { "Musterstraße 1" },
            festpreis = 123.45,
            kalkulationIstFestpreis = true
        )
        val uri = erstelleLeistungsnachweisPdf(
            context = context,
            projekt = demoProjekt,
            kunde = "Musterkunde",
            email = settings.firmenEmail,
            telefon = settings.firmenTelefon,
            objektAdresse = demoProjekt.objektAdresse,
            rechnungsAdresse = demoProjekt.rechnungsAdresse,
            beschreibung = "Beispielhafte Leistungsbeschreibung für die PDF-Vorschau.",
            datum = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.GERMANY).format(java.util.Date()),
            stunden = "2",
            gesamt = 123.45,
            preiseAusblenden = false,
            unterschriftBitmap = null,
            settings = settings,
            materialien = listOf(MaterialEintrag("pdf-vorschau-mat", "Beispielmaterial", 1, 12.50, gruppe = "Sonstiges", einheit = "Stk")),
            istFestpreis = true,
            materialImPdfAnzeigen = true,
            nurInterneDatei = true
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = android.content.ClipData.newUri(context.contentResolver, "PDF-Vorschau", uri)
        }
        context.startActivity(Intent.createChooser(intent, "PDF-Vorschau öffnen"))
    } catch (e: Throwable) {
        Toast.makeText(context, "PDF-Vorschau konnte nicht geöffnet werden", Toast.LENGTH_LONG).show()
    }
}


fun starteAnruf(context: Context, telefon: String) {
    if (telefon.isBlank()) return
    try {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${telefon.trim()}")
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Telefon-App konnte nicht geöffnet werden", Toast.LENGTH_SHORT).show()
    }
}


fun starteEmail(context: Context, email: String) {
    if (email.isBlank()) return
    try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${email.trim()}")
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "E-Mail-App konnte nicht geöffnet werden", Toast.LENGTH_SHORT).show()
    }
}


fun starteNavigation(context: Context, adresse: String) {
    if (adresse.isBlank()) return
    try {
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(adresse)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Navigation konnte nicht geöffnet werden", Toast.LENGTH_SHORT).show()
    }
}
