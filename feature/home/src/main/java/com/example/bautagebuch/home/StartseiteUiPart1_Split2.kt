package com.example.bautagebuch.home

import com.example.bautagebuch.ui.common.*
import com.example.bautagebuch.*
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

// Aufgeteilt aus StartseiteUiPart1.kt – Teil 2 von 3. Funktional unverändert.
@Composable
fun KundenStartseite(
    modifier: Modifier = Modifier,
    kunden: List<Kunde>,
    projekte: List<BauProjekt>,
    benutzerName: String = "BauPlanner",
    heutigeTermine: List<String> = emptyList(),
    onHeuteTerminClick: () -> Unit = {},
    sucheAktiv: Boolean,
    suchText: String,
    onSuchText: (String) -> Unit,
    onSucheSchliessen: () -> Unit,
    bearbeitungsModus: Boolean = false,
    ausgewaehlteKunden: MutableList<String> = mutableListOf(),
    onKundeLongClick: (Kunde) -> Unit = {},
    onKundeClick: (Kunde) -> Unit,
    onKundeEdit: (Kunde) -> Unit,
    onKundeFavorit: (Kunde) -> Unit,
    onKundeArchiv: (Kunde) -> Unit,
    onKundeDelete: (Kunde) -> Unit,
    onAddKunde: () -> Unit = {},
    tutorialHighlightKundeName: String? = null
) {
    var kundenFilter by remember { mutableStateOf("Alle") }
    var lokaleSucheAktiv by remember { mutableStateOf(false) }
    val sucheOffen = lokaleSucheAktiv || suchText.isNotBlank()
    fun kundenProjekte(k: Kunde) =
        projekte.filter { it.kundeName == k.name || it.ansprechpartner == k.name }

    val aktive = kunden.filter { !it.istArchiviert }
    val gefiltert = aktive.filter {
        (suchText.isBlank() || it.name.contains(suchText, true) || it.adresse.contains(
            suchText,
            true
        ) || it.email.contains(suchText, true)) &&
                when (kundenFilter) {
                    "Mit Projekten" -> kundenProjekte(it).isNotEmpty()
                    "Offene Wartung" -> kundenProjekte(it).any { p -> p.wiedervorlageAktiv }
                    "Heute" -> kundenProjekte(it).any { p ->
                        p.naechsterTermin.contains(
                            heutigesDatum()
                        )
                    }

                    else -> true
                }
    }.sortedWith(compareByDescending<Kunde> { it.istFavorit }.thenBy { it.name.lowercase() })

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BauBackground)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp)
    ) {
        item {
            BauPlannerPageHeader(
                title = "Kundenübersicht",
                buttonText = "+  Kunde",
                onButtonClick = onAddKunde,
                showSearch = true,
                onSearchClick = { lokaleSucheAktiv = true }
            )
            Spacer(Modifier.height(10.dp))
            if (sucheOffen) {
                ModernSearchField(
                    value = suchText,
                    onValueChange = onSuchText,
                    placeholder = "Kunden suchen..."
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Suche schließen",
                    color = PrimaryOrange,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable {
                        lokaleSucheAktiv = false
                        onSucheSchliessen()
                    })
                Spacer(Modifier.height(10.dp))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                KundenFilterChipNeu("Alle", kundenFilter == "Alle") { kundenFilter = "Alle" }
                KundenFilterChipNeu(
                    "Mit Projekten",
                    kundenFilter == "Mit Projekten"
                ) { kundenFilter = "Mit Projekten" }
                KundenFilterChipNeu(
                    "Offene Wartung",
                    kundenFilter == "Offene Wartung"
                ) { kundenFilter = "Offene Wartung" }
                KundenFilterChipNeu("Heute", kundenFilter == "Heute") { kundenFilter = "Heute" }
            }
        }
        if (gefiltert.isEmpty()) {
            item {
                InfoCard {
                    Text(
                        "Noch keine passenden Kunden gefunden.",
                        color = BauTextMuted
                    )
                }
            }
        } else {
            items(gefiltert) { kunde ->
                KundenListenKarte(
                    kunde = kunde,
                    projekte = projekte,
                    bearbeitungsModus = bearbeitungsModus,
                    ausgewaehlteKunden = ausgewaehlteKunden,
                    onKundeClick = onKundeClick,
                    onKundeLongClick = onKundeLongClick,
                    onKundeFavorit = onKundeFavorit,
                    tutorialHighlight = tutorialHighlightKundeName?.let {
                        kunde.name.contains(
                            it,
                            true
                        )
                    } == true
                )
            }
        }
    }
}


@Composable
fun HeroDuckLogo(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val entenBildId = remember {
        context.resources.getIdentifier("bauente_easter_egg", "drawable", context.packageName)
    }
    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        if (entenBildId != 0) {
            Image(
                painter = painterResource(id = entenBildId),
                contentDescription = "BauEnte",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BpSoftOrange, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) { Text("🦆", fontSize = 22.sp) }
        }
    }
}


@Composable
fun BauPlannerDashboardScreen(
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
    onNachweiseClick: () -> Unit,
    onNachweisProjektClick: (BauProjekt) -> Unit = {},
    onNachweisDelete: (BauProjekt) -> Unit = {},
    onMaterialClick: () -> Unit,
    zeigeTagesSpruch: Boolean = false,
    onTagesSpruchFertig: () -> Unit = {}
) {
    val termineHeute = heutigeTermine.size
    val wartungen = projekte.count { it.wiedervorlageAktiv && !it.istArchiviert }
    val niedrigeMaterialien =
        materialien.count { !it.warnungIgnorieren && it.bestand <= it.warnGrenze }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BauBackground)
            .padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 92.dp)
    ) {
        item { BauPlannerHeader(buttonText = "✎  Schnell-Notiz", onButtonClick = onSchnellNotiz) }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                HeroDuckLogo(
                    modifier = Modifier
                        .width(190.dp)
                        .height(205.dp)
                )
                Spacer(Modifier.width(8.dp))
                SpeechBubble(
                    title = "Quak!",
                    text = if (niedrigeMaterialien > 0) "Fast keine\nSchrauben mehr\nim Lager!" else "Alles sauber\nauf dem Plan!",
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 34.dp)
                )
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DashboardStatCard(
                    title = "Heute",
                    icon = "□",
                    main = termineHeute.coerceAtLeast(0).toString(),
                    mainLabel = "Termine",
                    second = wartungen.toString(),
                    secondLabel = "Wartungen",
                    modifier = Modifier.weight(1f),
                    onClick = onTermineClick
                )
            }
        }
        if (niedrigeMaterialien > 0) {
            item {
                WarningCard(
                    title = "Materialwarnung",
                    text = "$niedrigeMaterialien Materialien mit\nniedrigem Bestand",
                    onClick = onMaterialClick
                )
            }
        }
    }
}


@Composable
fun BauPlannerHeader(buttonText: String, onButtonClick: () -> Unit) {
    // Nur Startseite: vollständiger BauPlanner-Schriftzug bleibt hier erhalten.
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            HelmetLogo(modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Bau", color = BauTextDark, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("Planner", color = PrimaryOrange, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (buttonText.isNotBlank()) {
            BpSafeActionButton(text = buttonText, onClick = onButtonClick, modifier = Modifier.widthIn(min = 118.dp))
        }
    }
}

@Composable
fun BauPlannerPageHeader(
    title: String,
    buttonText: String = "",
    onButtonClick: () -> Unit = {},
    showSearch: Boolean = false,
    onSearchClick: () -> Unit = {}
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HelmetLogo(modifier = Modifier.size(34.dp))
        Spacer(Modifier.width(9.dp))
        Text(
            title,
            color = BauTextDark,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (showSearch) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(BauCard, RoundedCornerShape(14.dp))
                    .border(BorderStroke(1.dp, BauBorder), RoundedCornerShape(14.dp))
                    .clickable { onSearchClick() },
                contentAlignment = Alignment.Center
            ) {
                Text("⌕", color = PrimaryOrange, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
        }
        if (buttonText.isNotBlank()) {
            BpSafeActionButton(text = buttonText, onClick = onButtonClick, modifier = Modifier.widthIn(min = 92.dp))
        }
    }
}
