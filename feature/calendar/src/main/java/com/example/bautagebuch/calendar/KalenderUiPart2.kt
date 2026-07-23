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
fun KalenderSeite(
    modifier: Modifier = Modifier,
    termine: List<KalenderTermin>,
    bearbeitungsModus: Boolean = false,
    onTerminDelete: (KalenderTermin) -> Unit,
    onTerminErledigt: (KalenderTermin) -> Unit
) {
    var detailTermin by remember { mutableStateOf<KalenderTermin?>(null) }
    var kalenderAuswahlAktiv by remember { mutableStateOf(false) }
    val ausgewaehlteTermine = remember { mutableStateListOf<String>() }
    val sortierteTermine = remember(termine) {
        termine.sortedWith(compareBy<KalenderTermin> { it.erledigt }.thenBy { it.datum }.thenBy { it.uhrzeit })
    }

    val markedDateKeys = remember(sortierteTermine) { sortierteTermine.mapNotNull { bpNormalizeDateKey(it.datum) }.toSet() }
    val initialSelectedDate = remember(sortierteTermine) { markedDateKeys.minOrNull() ?: bpTodayDateKey() }
    var selectedDateKey by remember(sortierteTermine) { mutableStateOf(initialSelectedDate) }
    var currentMonthMillis by remember(sortierteTermine) { mutableStateOf(bpMonthStartMillis(initialSelectedDate)) }

    val gefilterteTermine = remember(sortierteTermine, selectedDateKey) {
        sortierteTermine.filter { bpNormalizeDateKey(it.datum) == selectedDateKey }
    }

    fun kalenderAuswahlLeeren() {
        kalenderAuswahlAktiv = false
        ausgewaehlteTermine.clear()
    }

    LazyColumn(
        modifier = modifier.padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            // FIX91: Doppelten Kalender-Titel entfernt.
            // Die Monatskarte enthält bereits die Überschrift „Kalender“,
            // deshalb bleibt hier nur ein kleiner Abstand unter dem Header.
            Spacer(Modifier.height(8.dp))
        }

        item {
            BpMonthCalendarCard(
                monthStartMillis = currentMonthMillis,
                selectedDateKey = selectedDateKey,
                markedDateKeys = markedDateKeys,
                onPreviousMonth = { currentMonthMillis = bpShiftMonth(currentMonthMillis, -1) },
                onNextMonth = { currentMonthMillis = bpShiftMonth(currentMonthMillis, 1) },
                onSelectDate = {
                    selectedDateKey = it
                    currentMonthMillis = bpMonthStartMillis(it)
                }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Termine am $selectedDateKey",
                        color = TextWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (gefilterteTermine.isEmpty()) "Für diesen Tag sind keine Termine eingetragen." else "${gefilterteTermine.size} Eintrag${if (gefilterteTermine.size == 1) "" else "e"}",
                        color = TextGray,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (kalenderAuswahlAktiv && ausgewaehlteTermine.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardBackground, RoundedCornerShape(12.dp))
                        .border(1.dp, PrimaryOrange.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${ausgewaehlteTermine.size} ausgewählt", color = TextGray, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        sortierteTermine.filter { ausgewaehlteTermine.contains(it.id) }.forEach { termin ->
                            if (!termin.erledigt) onTerminErledigt(termin)
                        }
                        kalenderAuswahlLeeren()
                    }) { Text("Erledigt", color = SuccessGreen, fontSize = 12.sp) }

                    TextButton(onClick = {
                        sortierteTermine.filter { ausgewaehlteTermine.contains(it.id) }.forEach { onTerminDelete(it) }
                        kalenderAuswahlLeeren()
                    }) { Text("Löschen", color = Color.Red, fontSize = 12.sp) }

                    TextButton(onClick = { kalenderAuswahlLeeren() }) { Text("Abbrechen", color = TextGray, fontSize = 12.sp) }
                }
            }
        }

        if (sortierteTermine.isEmpty()) {
            item { InfoCard { Text("Keine Termine eingetragen", color = TextGray) } }
        } else if (gefilterteTermine.isEmpty()) {
            item { InfoCard { Text("An diesem Tag sind keine Termine vorhanden.", color = TextGray) } }
        } else {
            items(gefilterteTermine) { t ->
                BpKalenderTerminKarte(
                    termin = t,
                    ausgewaehlt = ausgewaehlteTermine.contains(t.id),
                    auswahlModus = kalenderAuswahlAktiv,
                    onClick = {
                        if (kalenderAuswahlAktiv || ausgewaehlteTermine.isNotEmpty()) {
                            if (ausgewaehlteTermine.contains(t.id)) ausgewaehlteTermine.remove(t.id) else ausgewaehlteTermine.add(t.id)
                            kalenderAuswahlAktiv = ausgewaehlteTermine.isNotEmpty()
                        } else {
                            detailTermin = t
                        }
                    },
                    onLongClick = {
                        // FIX49: Langdruck soll nicht mehr nur Auswahlmodus starten,
                        // sondern den Termin zur Bearbeitung/Detailansicht öffnen.
                        detailTermin = t
                    },
                    onToggleErledigt = { onTerminErledigt(t) }
                )
            }
        }
    }

    if (detailTermin != null) {
        val t = detailTermin!!
        AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { detailTermin = null },
            modifier = Modifier.fillMaxWidth(0.96f),
            containerColor = CardBackground,
            title = { Text(if (t.erledigt) "Termin erledigt" else "Termin", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoText("Kunde", t.kundenName)
                    InfoText("Projekt", t.projektName)
                    InfoText("Datum", t.datum)
                    InfoText("Uhrzeit", t.uhrzeit.ifBlank { "nicht gesetzt" })
                    InfoText("Adresse", t.adresse)
                    InfoText("Notiz", t.notiz)
                }
            },
            confirmButton = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onTerminErledigt(t)
                            detailTermin = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (t.erledigt) CardBorder else SuccessGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(if (t.erledigt) "Wieder offen" else "Erledigt") }

                    OutlinedButton(
                        onClick = {
                            onTerminDelete(t)
                            detailTermin = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                        border = BorderStroke(1.dp, Color.Red),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Termin löschen", fontWeight = FontWeight.Bold) }

                    OutlinedButton(
                        onClick = { detailTermin = null },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGray),
                        border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(CardBorder)),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Schließen") }
                }
            },
            dismissButton = {}
        )
    }
}
