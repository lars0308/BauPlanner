package com.example.bautagebuch

import com.example.bautagebuch.ui.common.*
import com.example.bautagebuch.home.BpSafeActionButton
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

// Aufgeteilt aus MockupUiPart1.kt – Teil 2 von 3. Funktional unverändert.



@Composable
fun BpSearch(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        singleLine = true,
        leadingIcon = { Text("⌕", color = BpMuted, fontSize = 24.sp) },
        placeholder = { Text(placeholder, color = BpMuted) },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = BpCard,
            unfocusedContainerColor = BpCard,
            focusedTextColor = BpText,
            unfocusedTextColor = BpText,
            cursorColor = PrimaryOrange,
            focusedIndicatorColor = BpLine,
            unfocusedIndicatorColor = BpLine
        ),
        shape = RoundedCornerShape(16.dp)
    )
}


@Composable
fun BpIconCircle(icon: String, size: androidx.compose.ui.unit.Dp = 48.dp) {
    Box(
        modifier = Modifier.size(size).background(BpSoftOrange, CircleShape),
        contentAlignment = Alignment.Center
    ) { Text(icon, color = PrimaryOrange, fontSize = (size.value / 2).sp, fontWeight = FontWeight.Bold) }
}


@Composable
fun BpMockDashboardScreen(
    modifier: Modifier = Modifier,
    kunden: List<Kunde>,
    projekte: List<BauProjekt>,
    materialien: List<GlobalMaterial>,
    heutigeTermine: List<String>,
    offeneNachweise: Int,
    offeneNachweisProjekte: List<BauProjekt> = emptyList(),
    schnellNotizen: List<SchnellNotizPin> = emptyList(),
    onSchnellNotiz: () -> Unit,
    onNotizDelete: (Int) -> Unit = {},
    onNotizEdit: (Int) -> Unit = {},
    onKundenClick: () -> Unit,
    onTermineClick: () -> Unit,
    onWartungenClick: () -> Unit = onTermineClick,
    onWartungProjektClick: (BauProjekt) -> Unit = { onWartungenClick() },
    onNachweiseClick: () -> Unit,
    onNachweisProjektClick: (BauProjekt) -> Unit = {},
    onNachweisDelete: (BauProjekt) -> Unit = {},
    onMaterialClick: () -> Unit,
    zeigeTagesSpruch: Boolean = false,
    onTagesSpruchFertig: () -> Unit = {}
) {
    val heute = heutigesDatum()
    val wartungenHeute = projekte.filter {
        !it.istArchiviert &&
                (it.wiedervorlageDatum == heute || it.naechsterTermin == heute || (it.wiedervorlageAktiv && it.naechsterTermin == heute))
    }
    val materialWarnungen = materialien.count { !it.warnungIgnorieren && it.bestand <= it.warnGrenze }
    val erstesNiedrigesMaterial = materialien.firstOrNull { !it.warnungIgnorieren && it.bestand <= it.warnGrenze }
    Box(modifier = modifier.fillMaxSize().background(BpBg)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 112.dp)
        ) {
        item { BpHeader(actionText = "✎  Schnell-Notiz", onAction = onSchnellNotiz, zeigeTagesSpruch = zeigeTagesSpruch, onTagesSpruchFertig = onTagesSpruchFertig) }
        item {
            BpTodayOverviewCard(
                termine = heutigeTermine,
                wartungen = emptyList(),
                onTerminClick = onTermineClick,
                onWartungClick = onWartungenClick,
                onWartungProjektClick = onWartungProjektClick
            )
        }
        if (wartungenHeute.isNotEmpty()) {
            item {
                BpWartungNacharbeitHeuteCard(
                    eintraege = wartungenHeute,
                    onWartungClick = onWartungenClick,
                    onWartungProjektClick = onWartungProjektClick
                )
            }
        }
        // Offene Nachweise werden nicht mehr als eigener Startseiten-Block angezeigt.
        // Der Einstieg läuft jetzt projektbezogen über den Chip „Zum Nachweis“ auf Projektkarten.
        if (materialWarnungen > 0) {
            item {
                BpDuckMaterialWarningCard(
                    materialName = erstesNiedrigesMaterial?.name ?: "Material",
                    count = materialWarnungen,
                    onClick = onMaterialClick
                )
            }
        }
        }

        // FIX81: Schnellnotizen liegen jetzt als echte Post-its im Vordergrund über der gesamten Startseite.
        // Sie sind nicht mehr auf eine kleine Karte begrenzt.
        if (schnellNotizen.isNotEmpty()) {
            Box(Modifier.fillMaxSize().padding(horizontal = 12.dp).padding(bottom = 92.dp).zIndex(5f)) {
                schnellNotizen.forEachIndexed { index, note ->
                    key(note.id) {
                        BpStickyNoteItem(
                            note = note,
                            index = index,
                            onDelete = { onNotizDelete(index) },
                            onEdit = { onNotizEdit(index) }
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun BpDuckMaterialWarningCard(materialName: String, count: Int, onClick: () -> Unit) {
    BpCardBox(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val context = LocalContext.current
            val entenBildId = remember { context.resources.getIdentifier("bauente_easter_egg", "drawable", context.packageName) }
            Box(Modifier.size(58.dp).background(BpSoftOrange, CircleShape).padding(4.dp), contentAlignment = Alignment.Center) {
                if (entenBildId != 0) {
                    Image(
                        painter = painterResource(id = entenBildId),
                        contentDescription = "BauEnte Materialwarnung",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text("🦆", fontSize = 26.sp)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Materialwarnung", color = BpText, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text(
                    "Quak quak: $materialName ist leer oder fast leer. Nachkaufen, nachkaufen, quak!",
                    color = PrimaryOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (count > 1) {
                    Spacer(Modifier.height(3.dp))
                    Text("Noch ${count - 1} weitere Materialien niedrig", color = BpMuted, fontSize = 12.sp)
                }
            }
            Text("›", color = PrimaryOrange, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }
}
