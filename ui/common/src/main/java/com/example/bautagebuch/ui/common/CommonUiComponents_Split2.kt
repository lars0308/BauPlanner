package com.example.bautagebuch.ui.common

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.bautagebuch.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

// Aufgeteilt aus CommonUiComponents.kt – Teil 2 von 3. Funktional unverändert.

@Composable
fun ProjektListeSeite(
    modifier: Modifier, titel: String, projekte: List<BauProjekt>, alleProjekte: List<BauProjekt>, statusFilter: String?, sucheAktiv: Boolean, suchText: String, auswahlModusAktiv: Boolean, ausgewaehlteProjekte: MutableList<String>, onSuchText: (String) -> Unit, onSucheSchliessen: () -> Unit, onStatusFilter: (String?) -> Unit, onAuswahlStart: (BauProjekt) -> Unit = {}, zeigeStatusFilter: Boolean = true, onProjektClick: (BauProjekt) -> Unit, onProjektEdit: (BauProjekt) -> Unit, onProjektArchiv: (BauProjekt) -> Unit = {}, onProjektDelete: (BauProjekt) -> Unit = {}, onVerknuepfungEdit: (BauProjekt) -> Unit = {}, onVerknuepfungDelete: (BauProjekt) -> Unit = {}, onErledigt: (BauProjekt) -> Unit,
    onProjektNachweisClick: (BauProjekt) -> Unit = {}
) {
    var filterOffen by remember { mutableStateOf(false) }
    var detailProjekt by remember { mutableStateOf<BauProjekt?>(null) }
    LazyColumn(modifier = modifier.padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(titel, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("☰ Filter", color = PrimaryOrange, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { filterOffen = !filterOffen })
            }
            if (zeigeStatusFilter && filterOffen) {
                Spacer(Modifier.height(12.dp)); InfoCard { DarkTextField(suchText, onSuchText, "Projekte suchen")
                    if (suchText.isNotBlank()) { Spacer(Modifier.height(6.dp)); Text("Suche löschen", color = TextGray, fontSize = 12.sp, modifier = Modifier.clickable { onSucheSchliessen() }) } }
                Spacer(Modifier.height(12.dp)); Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardBox(zahl = alleProjekte.count { it.status == "In Arbeit" && !it.istArchiviert }, label = "In Arbeit", background = SoftOrange, textColor = PrimaryOrange, aktiv = statusFilter == "In Arbeit", modifier = Modifier.weight(1f)) { onStatusFilter(if (statusFilter == "In Arbeit") null else "In Arbeit") }
                    DashboardBox(zahl = alleProjekte.count { it.status == "Geplant" && !it.istArchiviert }, label = "Geplant", background = SoftBlue, textColor = PlannedBlue, aktiv = statusFilter == "Geplant", modifier = Modifier.weight(1f)) { onStatusFilter(if (statusFilter == "Geplant") null else "Geplant") }
                    DashboardBox(zahl = alleProjekte.count { it.status == "Abgeschlossen" || it.istArchiviert || it.istErledigt }, label = "Erledigt", background = SoftGreen, textColor = Color(0xFF009B45), aktiv = statusFilter == "Abgeschlossen", modifier = Modifier.weight(1f)) { onStatusFilter(if (statusFilter == "Abgeschlossen") null else "Abgeschlossen") }
                }
                Spacer(Modifier.height(10.dp)); Text("Filter: Status über die Kacheln wählen.", color = TextGray, fontSize = 12.sp); Spacer(Modifier.height(8.dp))
            } else { Spacer(Modifier.height(8.dp)) }
            Text("${projekte.size} Projekte", color = TextGray, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        items(projekte) { projekt ->
            ProjektCard(
                projekt = projekt,
                ausgewaehlt = ausgewaehlteProjekte.contains(projekt.id),
                auswahlModus = auswahlModusAktiv,
                onClick = { if (auswahlModusAktiv || ausgewaehlteProjekte.isNotEmpty()) { if (ausgewaehlteProjekte.contains(projekt.id)) ausgewaehlteProjekte.remove(projekt.id) else ausgewaehlteProjekte.add(projekt.id) } else onProjektClick(projekt) },
                onLongClick = { onProjektEdit(projekt) },
                onEdit = { onProjektEdit(projekt) },
                onArchive = { onProjektArchiv(projekt) },
                onDelete = { onProjektDelete(projekt) },
                onErledigt = { onErledigt(projekt) },
                onVerknuepfungClick = { if (projekt.wiedervorlageAktiv || projekt.istServiceProjekt) detailProjekt = projekt else onProjektClick(projekt) },
                onNachweisClick = { onProjektNachweisClick(projekt) }
            )
        }
    }
    if (detailProjekt != null) { NacharbeitWartungDetailKarte(projekt = detailProjekt!!, onDismiss = { detailProjekt = null }, onBearbeiten = { val p = detailProjekt!!; detailProjekt = null; onVerknuepfungEdit(p) }, onLoeschen = { val p = detailProjekt!!; detailProjekt = null; onVerknuepfungDelete(p) }) }
}

@Composable
fun BauBottomBar(
    aktuellerTab: Int,
    zeigeStartseite: Boolean = false,
    kundenAnzahl: Int = 0,
    kalenderAnzahl: Int = 0,
    materialAnzahl: Int = 0,
    serviceAnzahl: Int = 0,
    archivAnzahl: Int = 0,
    hatTerminHeute: Boolean = false,
    onTab: (Int) -> Unit
) {
    val sichtTab = when {
        aktuellerTab == 0 && zeigeStartseite -> 0
        aktuellerTab == 0 -> 1
        aktuellerTab == 1 -> 2
        aktuellerTab == 3 -> 3
        aktuellerTab == 2 -> 4
        else -> 5
    }
    val tabs = listOf(
        "🏠" to "Startseite",
        "👤" to "Kunden",
        "📅" to "Termine",
        "🔧" to "Wartung",
        "📦" to "Material",
        "⋯" to "Optionen"
    )
    Surface(
        color = BpCard,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, BpLine)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .padding(horizontal = 4.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                val active = sichtTab == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) BauSoftOrange.copy(alpha = 0.72f) else Color.Transparent)
                        .clickable { onTab(index) }
                        .padding(horizontal = 1.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(tab.first, color = if (active) PrimaryOrange else BpText, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        tab.second,
                        color = if (active) PrimaryOrange else BpText,
                        fontSize = 9.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}


@Composable
fun BpFolderTile(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(112.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(PrimaryOrange.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Text("🗂", fontSize = 20.sp)
            }
            Column {
                Text(title, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = TextGray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

