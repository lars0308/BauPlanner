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
fun BpMockProjektDetailScreen(
    projekt: BauProjekt,
    tagebuchEintraege: MutableList<TagebuchEintrag>,
    termine: MutableList<TerminEintrag>,
    materialien: MutableList<MaterialEintrag>,
    globalerKatalog: MutableList<GlobalMaterial>,
    pdfSettings: PdfSettings,
    initialTab: String = "Infos",
    tutorialAktiv: Boolean = false,
    onTutorialFertig: () -> Unit = {},
    onProjektUpdate: (BauProjekt) -> Unit,
    onBack: () -> Unit,
    bottomTab: Int = 0,
    kundenAnzahl: Int = 0,
    kalenderAnzahl: Int = 0,
    materialAnzahl: Int = 0,
    serviceAnzahl: Int = 0,
    archivAnzahl: Int = 0,
    onBottomTabClick: (Int) -> Unit = {}
) {
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    val tabs = listOf("Infos", "Tagebuch", "Termine", "Material", "Kalkulation", "Nachweis")
    Scaffold(
        bottomBar = { BauBottomBar(
            aktuellerTab = bottomTab,
            zeigeStartseite = false,
            kundenAnzahl = kundenAnzahl,
            kalenderAnzahl = kalenderAnzahl,
            materialAnzahl = materialAnzahl,
            serviceAnzahl = serviceAnzahl,
            archivAnzahl = archivAnzahl,
            hatTerminHeute = false,
            onTab = onBottomTabClick
        ) },
        containerColor = BpBg
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize().background(BpBg), contentPadding = PaddingValues(bottom = 18.dp)) {
            item {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("‹", color = PrimaryOrange, fontSize = 34.sp, modifier = Modifier.clickable { onBack() })
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(projekt.name, color = BpText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("⌖ ${projekt.standort}", color = BpMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("⋯", color = PrimaryOrange, fontSize = 26.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        tabs.forEach { t ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { tab = t }) {
                                Text(t, color = if (tab == t) PrimaryOrange else BpText, fontSize = 13.sp, fontWeight = if (tab == t) FontWeight.Bold else FontWeight.Normal)
                                Spacer(Modifier.height(10.dp))
                                Box(Modifier.width(48.dp).height(2.dp).background(if (tab == t) PrimaryOrange else Color.Transparent))
                            }
                        }
                    }
                }
            }
            item { BpProjectTabContent(tab, projekt, tagebuchEintraege, termine, materialien) }
        }
    }
}


@Composable
fun BpProjectTabContent(tab: String, projekt: BauProjekt, tagebuch: List<TagebuchEintrag>, termine: List<TerminEintrag>, materialien: List<MaterialEintrag>) {
    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (tab) {
            "Infos" -> {
                BpCardBox {
                    Row {
                        if (projekt.projektLogoUri.isNotBlank()) {
                            ZuschneidbaresBildAusUri(
                                projekt.projektLogoUri,
                                Modifier.size(160.dp),
                                rund = false,
                                scale = projekt.projektLogoScale,
                                offsetX = projekt.projektLogoOffsetX,
                                offsetY = projekt.projektLogoOffsetY,
                                platzhalter = "Haus"
                            )
                        } else {
                            Box(Modifier.size(160.dp).background(Color(0xFFE8ECEF), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text("Haus", color = BpMuted, fontWeight = FontWeight.Bold) }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Row { Text("Status", color = BpText, fontSize = 13.sp, modifier = Modifier.weight(1f)); BpStatusChip(projekt.status.ifBlank { "Geplant" }, "green") }
                            Spacer(Modifier.height(14.dp))
                            Text("Kunde", color = BpMuted, fontSize = 13.sp)
                            Text("♙ ${projekt.kundeName.ifBlank { projekt.ansprechpartner }}", color = BpText, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(12.dp))
                            Text("Nächster Termin", color = BpMuted, fontSize = 13.sp)
                            Text("□ ${projekt.naechsterTermin.ifBlank { "06.06.2026 08:00" }}", color = BpText, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(12.dp))
                            Text("Preis (Festpreis)", color = BpMuted, fontSize = 13.sp)
                            Text("${String.format("%.2f", projekt.festpreis).replace('.', ',')} €", color = BpText, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BpProjectStat("▤", tagebuch.size.toString(), "Tagebuch", Modifier.weight(1f))
                    BpProjectStat("□", termine.size.toString(), "Termin", Modifier.weight(1f))
                    BpProjectStat("▣", materialien.size.toString(), "Material", Modifier.weight(1f))
                    BpProjectStat("▯", "1", "Nachweis\noffen", Modifier.weight(1f))
                }
                BpCardBox {
                    Row(Modifier.fillMaxWidth()) { Text(projekt.name, color = BpText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f)); Text("⌃", color = PrimaryOrange) }
                    Text(projekt.beschreibung.ifBlank { "Umfassende Sanierung inklusive Dokumentation." }, color = BpMuted, lineHeight = 21.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("□  Leistungszeitraum        Mai 2026 - Nov. 2026", color = BpMuted, fontSize = 13.sp)
                    Text("⌕  Gewerk                  Sanierung", color = BpMuted, fontSize = 13.sp)
                    Text("♙  Verantwortlich          BauPlanner Team", color = BpMuted, fontSize = 13.sp)
                }
            }
            "Tagebuch" -> {
                BpOutlineButton("+  Eintrag", {})
                BpProjectSummaryRow(tagebuch.size, "Eintrag", 3, "Fotos", 0, "Vorher/Nachher")
                val eintrag = tagebuch.firstOrNull()
                BpTimelineCard(eintrag?.datum ?: "30.05.2026", eintrag?.text ?: "Absprache Mülltonne\n\nMit Hr. Müller besprochen, dass die Mülltonne während der Bauphase auf der Nordseite platziert werden kann.")
            }
            "Termine" -> {
                BpOutlineButton("+  Termin", {})
                termine.ifEmpty { listOf(TerminEintrag("demo", "Vor-Ort-Termin", "06.06.2026 08:00", "Besprechung vor Ort zur Abstimmung der weiteren Schritte.")) }.forEach {
                    BpDetailAppointment(it)
                }
            }
            "Material" -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { BpOutlineButton("+  Material", {}) }
                materialien.ifEmpty { listOf(MaterialEintrag("m1", "Schraube Edelstahl 6x15mm", 15, 0.25), MaterialEintrag("m2", "Regenrinne", 6, 5.0)) }.forEach { m ->
                    BpCardBox { Text(m.name, color = BpText, fontWeight = FontWeight.Bold, fontSize = 15.sp); Text("${m.menge} ${m.einheit} · ${String.format("%.2f", m.preisNetto)} €", color = BpMuted, fontSize = 13.sp) }
                }
            }
            "Kalkulation" -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { BpOutlineButton("Bearbeiten", {}) }
                BpCardBox { Text("Kalkulation", color = BpText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold); Text("Festpreis: ${String.format("%.2f", projekt.festpreis)} €", color = BpMuted, fontSize = 14.sp) }
            }
            "Nachweis" -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) { BpOutlineButton("Unterschrift", {}); BpOutlineButton("PDF", {}) }
                BpCardBox { Text("Leistungsnachweis", color = BpText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold); Text("Nachweis für Kunde/Mieter erstellen, unterschreiben und später an die Firmen-E-Mail senden.", color = BpMuted, fontSize = 14.sp, lineHeight = 19.sp) }
            }
        }
    }
}


@Composable
fun BpProjectStat(icon: String, value: String, label: String, modifier: Modifier) {
    BpCardBox(modifier) { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) { Text(icon, color = PrimaryOrange, fontSize = 22.sp); Text(value, color = BpText, fontSize = 20.sp, fontWeight = FontWeight.Bold); Text(label, color = BpMuted, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
}


@Composable
fun BpProjectSummaryRow(a: Int, al: String, b: Int, bl: String, c: Int, cl: String) {
    BpCardBox { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) { BpSummaryItem("▤", "$a", al); BpSummaryItem("▣", "$b", bl); BpSummaryItem("▯", "$c", cl) } }
}


@Composable
fun BpSummaryItem(icon: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(icon, color = PrimaryOrange, fontSize = 22.sp); Text(value, color = BpText, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text(label, color = BpMuted, fontSize = 12.sp) }
}


@Composable
fun BpTimelineCard(date: String, text: String) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(BpCard), border = BorderStroke(1.dp, BpLine), elevation = CardDefaults.cardElevation(2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(PrimaryOrange))
            Column(Modifier.padding(18.dp)) {
                Row(Modifier.fillMaxWidth()) { Text("□  $date", color = BpMuted, modifier = Modifier.weight(1f)); Text("⌃", color = PrimaryOrange) }
                Spacer(Modifier.height(14.dp))
                Text(text.lines().firstOrNull() ?: "Eintrag", color = BpText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                Text(text.lines().drop(1).joinToString("\n").ifBlank { text }, color = BpMuted, lineHeight = 21.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { BpStatusChip("Mit Foto", "orange"); BpStatusChip("Vorher/Nachher", "blue") }
            }
        }
    }
}


@Composable
fun BpDetailAppointment(t: TerminEintrag) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(BpCard), border = BorderStroke(1.dp, BpLine), elevation = CardDefaults.cardElevation(2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(PrimaryOrange))
            Column(Modifier.padding(18.dp)) {
                Row(Modifier.fillMaxWidth()) { Text("□  ${t.datum}", color = BpText, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Text("⌃", color = PrimaryOrange) }
                Spacer(Modifier.height(12.dp))
                Text(t.gewerk, color = BpText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(10.dp))
                Text("⌖ Adresse aus Projekt", color = BpMuted)
                Text("▤ ${t.notizen.ifBlank { "Besprechung vor Ort." }}", color = BpMuted)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { BpStatusChip(if (t.erledigt) "Fertig" else "Geplant", "green"); Spacer(Modifier.weight(1f)); BpOutlineButton("⌁  Route", {}) }
            }
        }
    }
}
