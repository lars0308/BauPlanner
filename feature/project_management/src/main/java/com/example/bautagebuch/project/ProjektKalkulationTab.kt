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

@Composable
fun KalkulationTabInhalt(
    artIstFestpreis: Boolean,
    onArtToggle: (Boolean) -> Unit,
    abrechnungPerKm: Boolean,
    onAbrechnungToggle: (Boolean) -> Unit,
    stunden: String,
    onStundenChange: (String) -> Unit,
    stundensatz: String,
    onStundensatzChange: (String) -> Unit,
    kilometer: String,
    onKmChange: (String) -> Unit,
    kmSatz: String,
    onKmSatzChange: (String) -> Unit,
    pauschale: String,
    onPauschaleChange: (String) -> Unit,
    aufschlag: String,
    onAufschlagChange: (String) -> Unit,
    matKosten: Double,
    kleinunternehmer: Boolean,
    aufschlagPresets: List<String> = listOf("0", "15", "25")
) {
    val std = stunden.toDoubleOrNull() ?: 0.0
    val satz = stundensatz.toDoubleOrNull() ?: 0.0
    val km = kilometer.toDoubleOrNull() ?: 0.0
    val kms = kmSatz.toDoubleOrNull() ?: 0.0
    val pau = pauschale.toDoubleOrNull() ?: 0.0
    val auf = aufschlag.toDoubleOrNull() ?: 0.0

    val fahrtKosten = if (abrechnungPerKm) km * kms else pau
    val lohnKosten = std * satz
    val zwischensumme = matKosten + lohnKosten + fahrtKosten
    val endbetrag = if (artIstFestpreis) zwischensumme + (zwischensumme * (auf / 100.0)) else zwischensumme

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AuswahlButton("Stundensatz", !artIstFestpreis, Modifier.weight(1f)) { onArtToggle(false) }
                AuswahlButton("Festpreis", artIstFestpreis, Modifier.weight(1f)) { onArtToggle(true) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AuswahlButton("KM-Abrechnung", abrechnungPerKm, Modifier.weight(1f)) { onAbrechnungToggle(true) }
                AuswahlButton("Pauschale", !abrechnungPerKm, Modifier.weight(1f)) { onAbrechnungToggle(false) }
            }
        }
        item {
            InfoCard {
                Text("Arbeitszeit", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) { DarkTextField(stunden, onStundenChange, "Stunden", numpad = true) }
                    Box(Modifier.weight(1f)) { DarkTextField(stundensatz, onStundensatzChange, "€/Std.", numpad = true) }
                }
                Spacer(Modifier.height(14.dp))
                Text(if (abrechnungPerKm) "Anfahrt (KM)" else "Anfahrtspauschale", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (abrechnungPerKm) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.weight(1f)) { DarkTextField(kilometer, onKmChange, "Kilometer", numpad = true) }
                        Box(Modifier.weight(1f)) { DarkTextField(kmSatz, onKmSatzChange, "€/km", numpad = true) }
                    }
                } else {
                    DarkTextField(pauschale, onPauschaleChange, "Pauschale in €", numpad = true)
                }
                if (artIstFestpreis) {
                    Spacer(Modifier.height(14.dp))
                    Text("Gewinnaufschlag", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        aufschlagPresets.filter { it.isNotBlank() }.take(3).forEach { preset ->
                            AuswahlButton("$preset %", aufschlag == preset, Modifier.weight(1f)) { onAufschlagChange(preset) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    DarkTextField(aufschlag, onAufschlagChange, "Aufschlag in %", numpad = true)
                }
                Spacer(Modifier.height(14.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, SolidColor(PrimaryOrange.copy(alpha = 0.5f))),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoZusammenfassung(if (kleinunternehmer) "Material (Netto)" else "Material", "${String.format(Locale.GERMANY, "%.2f", matKosten)} €")
                        InfoZusammenfassung(if (kleinunternehmer) "Lohnkosten (Netto)" else "Lohnkosten", "${String.format(Locale.GERMANY, "%.2f", lohnKosten)} €")
                        InfoZusammenfassung(if (kleinunternehmer) "Anfahrt (Netto)" else "Anfahrt", "${String.format(Locale.GERMANY, "%.2f", fahrtKosten)} €")
                        if (artIstFestpreis) InfoZusammenfassung("Aufschlag ($aufschlag%)", "+${String.format(Locale.GERMANY, "%.2f", zwischensumme * (auf/100.0))} €")
                        HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 4.dp))
                        InfoZusammenfassung(if (artIstFestpreis) "Festpreis" else "Gesamt", "${String.format(Locale.GERMANY, "%.2f", endbetrag)} €", orange = true, big = true)
                    }
                }
            }
        }
    }
}
