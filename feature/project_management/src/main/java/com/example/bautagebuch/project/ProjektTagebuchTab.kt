package com.example.bautagebuch.project

import com.example.bautagebuch.ui.common.*
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bautagebuch.*
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TagebuchTabInhalt(
    eintraege: List<TagebuchEintrag>,
    ordnerFilter: String,
    auswahlAktiv: Boolean,
    ausgewaehlteIds: List<String>,
    onOrdnerClick: (String) -> Unit,
    onEintragClick: (TagebuchEintrag) -> Unit,
    onEintragLongClick: (TagebuchEintrag) -> Unit,
    onFotoAktion: (String, String) -> Unit
) {
    val gruppen = eintraege.groupBy { it.fotoOrdner.ifBlank { "Dokumentation" } }
    
    if (ordnerFilter == "Alle Ordner") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (gruppen.isEmpty()) item { InfoCard { Text("Noch keine Einträge vorhanden.", color = TextGray) } }
            items(gruppen.keys.sorted().chunked(2)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { ordner ->
                        BpFolderTile(
                            title = ordner,
                            subtitle = "${gruppen[ordner].orEmpty().size} Einträge",
                            modifier = Modifier.weight(1f),
                            onClick = { onOrdnerClick(ordner) }
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        val liste = eintraege.filter { it.fotoOrdner.ifBlank { "Dokumentation" } == ordnerFilter }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(liste) { eintrag ->
                val istAusgewaehlt = ausgewaehlteIds.contains(eintrag.id)
                InfoCard(
                    modifier = Modifier.combinedClickable(
                        onClick = { onEintragClick(eintrag) },
                        onLongClick = { onEintragLongClick(eintrag) }
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (auswahlAktiv) {
                            Text(if (istAusgewaehlt) "✓" else "○", color = PrimaryOrange, fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(eintrag.datum, color = TextGray, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(eintrag.text, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    
                    if (eintrag.vorherFotoUri.isNotBlank() || eintrag.nachherFotoUri.isNotBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (eintrag.vorherFotoUri.isNotBlank()) {
                                Column {
                                    Text("Vorher", color = TextGray, fontSize = 11.sp)
                                    Spacer(Modifier.height(4.dp))
                                    FotoVorschau(eintrag.vorherFotoUri, Modifier.size(72.dp)) { onFotoAktion("tagebuch_vorher", eintrag.id) }
                                }
                            }
                            if (eintrag.nachherFotoUri.isNotBlank()) {
                                Column {
                                    Text("Nachher", color = TextGray, fontSize = 11.sp)
                                    Spacer(Modifier.height(4.dp))
                                    FotoVorschau(eintrag.nachherFotoUri, Modifier.size(72.dp)) { onFotoAktion("tagebuch_nachher", eintrag.id) }
                                }
                            }
                        }
                    } else if (eintrag.hatBild && eintrag.fotoUri.isNotBlank()) {
                        Spacer(Modifier.height(14.dp))
                        FotoVorschau(eintrag.fotoUri, Modifier.size(72.dp)) { onFotoAktion("tagebuch_foto", eintrag.id) }
                    }
                }
            }
        }
    }
}
