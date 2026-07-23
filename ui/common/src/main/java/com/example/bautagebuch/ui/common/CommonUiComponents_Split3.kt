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

// Aufgeteilt aus CommonUiComponents.kt – Teil 3 von 3. Funktional unverändert.

@Composable
fun UnterschriftenPad(
    triggerClear: Int,
    modifier: Modifier = Modifier,
    onBitmapChanged: (android.graphics.Bitmap?) -> Unit = {}
) {
    val linienZuege = remember { mutableStateListOf<List<androidx.compose.ui.geometry.Offset>>() }
    var aktuellerLinienZug by remember { mutableStateOf<List<androidx.compose.ui.geometry.Offset>>(emptyList()) }

    LaunchedEffect(triggerClear) {
        if (triggerClear > 0) {
            linienZuege.clear()
            onBitmapChanged(null)
        }
    }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { aktuellerLinienZug = listOf(it) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val n = aktuellerLinienZug + (aktuellerLinienZug.last() + dragAmount)
                        aktuellerLinienZug = n
                    },
                    onDragEnd = {
                        linienZuege.add(aktuellerLinienZug)
                        aktuellerLinienZug = emptyList()
                        // Hier könnte man das Bitmap generieren, aber für die Vorschau reicht Canvas
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            (linienZuege + listOf(aktuellerLinienZug)).forEach { zug ->
                if (zug.size > 1) {
                    val p = androidx.compose.ui.graphics.Path()
                    p.moveTo(zug[0].x, zug[0].y)
                    for (i in 1 until zug.size) p.lineTo(zug[i].x, zug[i].y)
                    drawPath(p, color = Color.Black, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
            }
        }
    }
}


@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MaterialAufklappListe(
    materialien: MutableList<MaterialEintrag>,
    globalerKatalog: List<GlobalMaterial> = emptyList(),
    bearbeitungsModus: Boolean = false,
    ausgewaehlteMaterialien: MutableList<String> = mutableListOf(),
    onMaterialLongClick: (MaterialEintrag) -> Unit = {},
    onMaterialClick: (MaterialEintrag) -> Unit,
    onMaterialDelete: (MaterialEintrag) -> Unit,
    onBildClick: (String) -> Unit,
    onFotoAktion: (MaterialEintrag) -> Unit = {}
) {
    var offenerBereich by remember(materialien.size) { mutableStateOf("Sonstiges") }
    val gruppen = materialien.groupBy { it.gruppe.ifBlank { materialKategorie(it.name) } }
    val reihenfolge = (listOf("Maler", "Trockenbau", "Sanitär", "Gartenbau", "Elektro", "Farben", "Silikon & Fugen", "Spachtel & Putz", "Fliesen", "Sonstiges") + gruppen.keys).distinct()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InfoCard {
            InfoZusammenfassung("Gesamt Materialwert", "${String.format(java.util.Locale.GERMANY, "%.2f", materialien.sumOf { it.preisNetto * it.menge })} €", orange = true)
        }

        reihenfolge.filter { gruppen[it].orEmpty().isNotEmpty() }.forEach { gruppe ->
            val liste = gruppen[gruppe].orEmpty()
            NachweisAufklappKarte(
                titel = gruppe,
                kurzText = "${liste.size} Positionen · ${String.format(java.util.Locale.GERMANY, "%.2f", liste.sumOf { it.preisNetto * it.menge })} €",
                icon = "📦",
                offen = offenerBereich == gruppe,
                onToggle = { offenerBereich = if (offenerBereich == gruppe) "" else gruppe }
            ) {
                liste.forEach { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onMaterialClick(m) },
                                onLongClick = { onMaterialLongClick(m) }
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (bearbeitungsModus || ausgewaehlteMaterialien.contains(m.id)) {
                            Text(if (ausgewaehlteMaterialien.contains(m.id)) "✓" else "○", color = PrimaryOrange, fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(m.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${m.gruppe.ifBlank { "Sonstiges" }} · Menge: ${m.menge} ${m.einheit.ifBlank { "Stk" }} × ${String.format(java.util.Locale.GERMANY, "%.2f", m.preisNetto)} €", color = TextGray, fontSize = 12.sp)
                        }
                        if (m.hatBild && m.fotoUri.isNotBlank()) {
                            FotoVorschau(
                                uriString = m.fotoUri,
                                modifier = Modifier.size(50.dp),
                                onFotoAktion = { onFotoAktion(m) }
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${String.format(java.util.Locale.GERMANY, "%.2f", m.preisNetto * m.menge)} €", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                }
            }
        }

        if (materialien.isEmpty()) {
            InfoCard { Text("Noch kein Material gebucht.", color = TextGray) }
        }
    }
}
