package com.example.bautagebuch.service

import com.example.bautagebuch.*
import com.example.bautagebuch.ui.common.*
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


@Composable
fun KundenDetailKopfkarteModern(
    kunde: Kunde,
    projektAnzahl: Int,
    visitenkarteOffen: Boolean,
    onToggleOffen: () -> Unit,
    onKundeUpdate: (Kunde) -> Unit,
    onKundeEdit: (Kunde) -> Unit
) {
    val context = LocalContext.current
    val kundenAdresse = kunde.adresse.ifBlank { kunde.objektAdresse }.ifBlank { "Keine Adresse" }
    val kundennummer = kundenNummerAnzeigeDetail(kunde)

    InfoCard(
        modifier = Modifier.combinedClickable(
            onClick = onToggleOffen,
            onLongClick = { onKundeEdit(kunde) }
        )
    ) {
        Row(verticalAlignment = Alignment.Top) {
            KundenLogoAnzeige(kunde = kunde, modifier = Modifier.size(70.dp), rund = true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(kunde.name.ifBlank { "Kunde" }, color = TextWhite, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(kunde.baustellenStatus.ifBlank { "Aktiv" })
                    Text(kundennummer, color = TextGray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
            Text(
                if (kunde.istFavorit) "★" else "☆",
                color = PrimaryOrange,
                fontSize = 30.sp,
                modifier = Modifier.clickable { onKundeUpdate(kunde.copy(istFavorit = !kunde.istFavorit)) }
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            KundenDetailActionChip("☎", "Anrufen", kunde.telefon.isNotBlank(), Modifier.weight(1f)) { starteAnruf(context, kunde.telefon) }
            KundenDetailActionChip("✉", "E-Mail", kunde.email.isNotBlank(), Modifier.weight(1f)) { starteEmail(context, kunde.email) }
            KundenDetailActionChip("📍", "Standort", kundenAdresse != "Keine Adresse", Modifier.weight(1f)) { starteNavigation(context, kundenAdresse) }
        }

        if (visitenkarteOffen) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = CardBorder)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                KundenDetailInfoChip("💼", "$projektAnzahl ${if (projektAnzahl == 1) "Projekt" else "Projekte"}", Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                KundenDetailInfoChip("#", kundennummer, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            KundenDetailKontaktZeile("☎", kunde.telefon.ifBlank { "Keine Telefonnummer" }) { if (kunde.telefon.isNotBlank()) starteAnruf(context, kunde.telefon) }
            KundenDetailKontaktZeile("📍", kundenAdresse) { if (kundenAdresse != "Keine Adresse") starteNavigation(context, kundenAdresse) }
            KundenDetailKontaktZeile("✉", kunde.email.ifBlank { "Keine E-Mail" }) { if (kunde.email.isNotBlank()) starteEmail(context, kunde.email) }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = CardBorder)
            Spacer(Modifier.height(12.dp))
            KundenInfoInhalt(kunde, kompakt = true)
            Spacer(Modifier.height(10.dp))
            Surface(
                color = Color.Transparent,
                border = BorderStroke(1.dp, PrimaryOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().clickable { onKundeEdit(kunde) }
            ) {
                Text(
                    text = "Visitenkarte bearbeiten",
                    color = PrimaryOrange,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun KundenDetailInfoChip(icon: String, text: String, modifier: Modifier = Modifier) {
    Surface(color = PrimaryOrange.copy(alpha = 0.07f), border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.16f)), shape = RoundedCornerShape(12.dp), modifier = modifier.height(36.dp)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = PrimaryOrange, fontSize = 13.sp)
            Spacer(Modifier.width(6.dp))
            Text(text, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun KundenDetailActionChip(icon: String, label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = if (enabled) PrimaryOrange.copy(alpha = 0.08f) else CardBackground,
        border = BorderStroke(1.dp, if (enabled) PrimaryOrange.copy(alpha = 0.22f) else CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(40.dp).clickable(enabled = enabled) { onClick() }
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(icon, color = if (enabled) PrimaryOrange else TextGray, fontSize = 14.sp)
            Spacer(Modifier.width(6.dp))
            Text(label, color = if (enabled) TextWhite else TextGray, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

fun kundenNummerAnzeigeDetail(kunde: Kunde): String {
    val nummerFeld = kunde.eigeneFelder.firstOrNull { it.titel.contains("kundennummer", true) || it.titel.equals("Kundennummer", true) }?.wert.orEmpty()
    if (nummerFeld.isNotBlank()) return nummerFeld
    val ziffern = kunde.id.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
    return "KDN-$ziffern"
}

@Composable
fun KundenDetailKontaktZeile(icon: String, text: String, onClick: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(PrimaryOrange.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) { Text(icon, fontSize = 15.sp) }
        Spacer(Modifier.width(12.dp))
        Text(text.ifBlank { "-" }, color = TextWhite, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
