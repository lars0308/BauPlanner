package com.example.bautagebuch.service

import com.example.bautagebuch.*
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
fun ServiceSeite(
    modifier: Modifier,
    serviceAuftraege: List<ServiceAuftrag>,
    wartungProjekte: List<BauProjekt> = emptyList(),
    nacharbeitProjekte: List<BauProjekt> = emptyList(),
    onServiceClick: (ServiceAuftrag) -> Unit,
    onServiceEdit: (ServiceAuftrag) -> Unit,
    onServiceDelete: (ServiceAuftrag) -> Unit,
    onNacharbeitClick: (BauProjekt) -> Unit = {},
    onNacharbeitEdit: (BauProjekt) -> Unit = {},
    onNacharbeitDelete: (BauProjekt) -> Unit = {},
    onInProjektBuchen: (ServiceAuftrag) -> Unit
) {
    var tab by remember { mutableStateOf("Wartung") }

    val wartungsServices = serviceAuftraege.filter {
        it.titel.contains("wartung", true) || it.beschreibung.contains("wartung", true)
    }
    val nachauftragServices = serviceAuftraege.filterNot { it in wartungsServices }

    var serviceAuswahlAktiv by remember { mutableStateOf(false) }
    val ausgewaehlteServices = remember { mutableStateListOf<String>() }

    fun serviceAuswahlLeeren() {
        serviceAuswahlAktiv = false
        ausgewaehlteServices.clear()
    }

    fun serviceToggle(service: ServiceAuftrag) {
        if (ausgewaehlteServices.contains(service.id)) ausgewaehlteServices.remove(service.id) else ausgewaehlteServices.add(service.id)
        serviceAuswahlAktiv = ausgewaehlteServices.isNotEmpty()
    }

    LazyColumn(
        modifier = modifier.padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("Wartung", color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AuswahlButton("Wartung (${wartungProjekte.size + wartungsServices.size})", tab == "Wartung", Modifier.weight(1f)) { tab = "Wartung" }
                AuswahlButton("Nacharbeit (${nacharbeitProjekte.size + nachauftragServices.size})", tab == "Nacharbeit", Modifier.weight(1f)) { tab = "Nacharbeit" }
            }
        }

        if (serviceAuswahlAktiv && ausgewaehlteServices.isNotEmpty()) {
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
                    Spacer(Modifier.weight(1f))

                    if (ausgewaehlteServices.size == 1) {
                        TextButton(onClick = {
                            serviceAuftraege.firstOrNull { it.id == ausgewaehlteServices.firstOrNull() }?.let(onServiceEdit)
                            serviceAuswahlLeeren()
                        }) { Text("Bearbeiten", color = TextWhite, fontSize = 12.sp) }
                    }

                    TextButton(onClick = {
                        serviceAuftraege.filter { ausgewaehlteServices.contains(it.id) }.forEach { onServiceDelete(it) }
                        serviceAuswahlLeeren()
                    }) { Text("Löschen", color = Color.Red, fontSize = 12.sp) }

                    TextButton(onClick = { serviceAuswahlLeeren() }) { Text("Abbrechen", color = TextGray, fontSize = 12.sp) }
                }
            }
        }

        if (tab == "Wartung") {
            if (wartungProjekte.isEmpty() && wartungsServices.isEmpty()) {
                item {
                    InfoCard {
                        Text("Noch keine Wartung angelegt.", color = TextGray)
                        Spacer(Modifier.height(6.dp))
                        Text("Unten rechts mit + Wartung kannst du eine Wartung oder Nacharbeit anlegen.", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(wartungProjekte) { projekt ->
                NacharbeitWartungKarte(
                    projekt = projekt,
                    typ = "Wartung",
                    icon = "🔧",
                    ausgewaehlt = false,
                    auswahlModusAktiv = false,
                    onCardClick = { onNacharbeitClick(projekt) },
                    onCardLongClick = { onNacharbeitEdit(projekt) },
                    onWartungEdit = { onNacharbeitEdit(projekt) },
                    onWartungDelete = { onNacharbeitDelete(projekt) }
                )
            }

            if (wartungsServices.isNotEmpty()) {
                item {
                    Text("Ältere Servicekarten", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Antippen öffnet Details · lange drücken bearbeitet.", color = TextGray, fontSize = 12.sp)
                }
            }

            items(wartungsServices) { service ->
                ServiceKarte(
                    service = service,
                    kategorie = "Wartung",
                    ausgewaehlt = ausgewaehlteServices.contains(service.id),
                    auswahlModusAktiv = serviceAuswahlAktiv,
                    onClick = {
                        if (serviceAuswahlAktiv || ausgewaehlteServices.isNotEmpty()) serviceToggle(service) else onServiceClick(service)
                    },
                    onLongClick = {
                        onServiceEdit(service)
                    },
                    onDelete = { onServiceDelete(service) },
                    onInProjektBuchen = { onInProjektBuchen(service) }
                )
            }
        } else {
            if (nacharbeitProjekte.isEmpty() && nachauftragServices.isEmpty()) {
                item {
                    InfoCard {
                        Text("Noch keine Nacharbeit vorhanden.", color = TextGray)
                        Spacer(Modifier.height(6.dp))
                        Text("Unten rechts mit + Wartung kannst du zwischen Wartung und Nacharbeit wählen.", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(nacharbeitProjekte) { projekt ->
                NacharbeitWartungKarte(
                    projekt = projekt,
                    typ = "Nacharbeit",
                    icon = "↳",
                    ausgewaehlt = false,
                    auswahlModusAktiv = false,
                    onCardClick = { onNacharbeitClick(projekt) },
                    onCardLongClick = { onNacharbeitEdit(projekt) },
                    onWartungEdit = { onNacharbeitEdit(projekt) },
                    onWartungDelete = { onNacharbeitDelete(projekt) }
                )
            }

            if (nachauftragServices.isNotEmpty()) {
                item {
                    Text("Ältere Nachauftragskarten", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Antippen öffnet Details · lange drücken bearbeitet.", color = TextGray, fontSize = 12.sp)
                }
            }

            items(nachauftragServices) { service ->
                ServiceKarte(
                    service = service,
                    kategorie = "Nachauftrag",
                    ausgewaehlt = ausgewaehlteServices.contains(service.id),
                    auswahlModusAktiv = serviceAuswahlAktiv,
                    onClick = {
                        if (serviceAuswahlAktiv || ausgewaehlteServices.isNotEmpty()) serviceToggle(service) else onServiceClick(service)
                    },
                    onLongClick = {
                        onServiceEdit(service)
                    },
                    onDelete = { onServiceDelete(service) },
                    onInProjektBuchen = { onInProjektBuchen(service) }
                )
            }
        }
    }
}

