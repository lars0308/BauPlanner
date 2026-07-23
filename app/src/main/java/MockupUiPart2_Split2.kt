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

@Composable
fun BpOpenProofCard(
    anzahl: Int,
    projekte: List<BauProjekt>,
    modifier: Modifier,
    onClick: () -> Unit,
    onProjektClick: (BauProjekt) -> Unit = {},
    onProjektDelete: (BauProjekt) -> Unit = {}
) {
    var offen by remember(anzahl) { mutableStateOf(anzahl > 0) }
    val sichtbareProjekte = projekte.take(2)
    BpCardBox(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { offen = !offen }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(BpSoftOrange), contentAlignment = Alignment.Center) {
                Text("📄", color = PrimaryOrange, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (anzahl <= 0) "Offene Nachweise" else "Offene Nachweise ($anzahl)",
                    color = BpText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (offen) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (anzahl <= 0) "Alles erledigt" else "Zum Bearbeiten antippen · gedrückt halten zum Löschen",
                        color = BpMuted,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BpAufklappChevron(offen)
        }
        if (offen) {
            Spacer(Modifier.height(12.dp))
            if (anzahl <= 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BpSoftGreen, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text("Keine offenen Nachweise", color = Color(0xFF2E7D32), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BpLine, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    sichtbareProjekte.forEachIndexed { index, projekt ->
                        BpProofListRow(projekt = projekt, muted = false, onClick = { onProjektClick(projekt) }, onDelete = { onProjektDelete(projekt) })
                        if (index < sichtbareProjekte.lastIndex || anzahl > sichtbareProjekte.size) Divider(color = BpLine)
                    }
                    val weitere = anzahl - sichtbareProjekte.size
                    if (weitere > 0) {
                        BpProofMoreRow(name = "Noch $weitere weitere", onClick = onClick)
                    }
                }
            }
        }
    }
}


@Composable
fun BpProofListRow(projekt: BauProjekt, muted: Boolean, onClick: () -> Unit, onDelete: () -> Unit = {}) {
    var zeigeAktionen by remember(projekt.id) { mutableStateOf(false) }
    val title = projekt.kundeName.ifBlank { projekt.ansprechpartner.ifBlank { projekt.name } }
    val subtitle = "${projekt.name.ifBlank { "Projekt" }} · Nachweis offen"
    if (zeigeAktionen) {
        AlertDialog(
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { zeigeAktionen = false },
            modifier = Modifier.fillMaxWidth(0.94f),
            containerColor = BpCard,
            title = { Text("Nachweis", color = BpText, fontWeight = FontWeight.Bold) },
            text = { Text("Was möchtest du mit diesem offenen Nachweis machen?", color = BpMuted) },
            confirmButton = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { zeigeAktionen = false; onClick() }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange), modifier = Modifier.fillMaxWidth()) { Text("Nachweis öffnen") }
                    OutlinedButton(onClick = { zeigeAktionen = false; onDelete() }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red), border = BorderStroke(1.dp, Color.Red), modifier = Modifier.fillMaxWidth()) { Text("Nachweis aus Liste löschen") }
                    TextButton(onClick = { zeigeAktionen = false }, modifier = Modifier.fillMaxWidth()) { Text("Abbrechen", color = BpMuted) }
                }
            },
            dismissButton = {}
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = { onClick() }, onLongClick = { zeigeAktionen = true })
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (projekt.projektLogoUri.isNotBlank()) {
            ZuschneidbaresBildAusUri(
                uriString = projekt.projektLogoUri,
                modifier = Modifier.size(34.dp),
                rund = true,
                scale = projekt.projektLogoScale,
                offsetX = projekt.projektLogoOffsetX,
                offsetY = projekt.projektLogoOffsetY,
                platzhalter = "Logo"
            )
        } else {
            Box(Modifier.size(34.dp).clip(CircleShape).background(BpSoftOrange), contentAlignment = Alignment.Center) {
                Text(title.take(1).uppercase(), color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "$title Nachweis",
                color = if (muted) BpMuted else BpText,
                fontSize = 13.2.sp,
                fontWeight = if (muted) FontWeight.Medium else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(subtitle, color = BpMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("›", color = PrimaryOrange, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}


@Composable
fun BpProofMoreRow(name: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(BpSoftOrange), contentAlignment = Alignment.Center) {
            Text("▯", color = PrimaryOrange, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(name, color = BpMuted, fontSize = 13.2.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("›", color = PrimaryOrange, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}


@Composable
fun BpWarnCard(title: String, text: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BpCard),
        border = BorderStroke(1.dp, BpLine),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).background(PrimaryOrange, CircleShape), contentAlignment = Alignment.Center) {
                Text("!", color = BpCard, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = BpText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(text, color = BpMuted, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text("›", color = PrimaryOrange, fontSize = 30.sp)
        }
    }
}


@Composable
fun BpPostIt(text: String, modifier: Modifier = Modifier, onDelete: () -> Unit = {}, onEdit: () -> Unit = {}) {
    Box(
        modifier = modifier
            .height(62.dp)
            .background(BpSoftOrange, RoundedCornerShape(2.dp))
            .combinedClickable(onClick = onEdit, onLongClick = onEdit)
            .padding(8.dp)
    ) {
        Text(text, color = Color(0xFF2A2A2A), fontSize = 12.sp, lineHeight = 15.sp, modifier = Modifier.align(Alignment.Center), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("×", color = Color(0xFF1D1D1D), fontSize = 18.sp, modifier = Modifier.align(Alignment.TopEnd).clickable { onDelete() })
    }
}
