package com.example.bautagebuch.project

import com.example.bautagebuch.ui.common.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bautagebuch.*
import java.util.Locale

@Composable
fun ProjektInfosInhalt(
    projekt: BauProjekt,
    materialien: List<MaterialEintrag>,
    tagebuchEintraege: List<TagebuchEintrag>,
    termine: List<TerminEintrag>,
    onProjektBearbeiten: () -> Unit,
    onFolgeeinsatz: () -> Unit
) {
    val context = LocalContext.current
    val objektAdresse = projekt.objektAdresse.ifBlank { projekt.standort }.ifBlank { "Keine Objektadresse" }
    val naechsterTermin = projekt.naechsterTermin.ifBlank { projekt.wiedervorlageDatum }.ifBlank { "Kein Termin" }
    val aufgabe = projekt.beschreibung.ifBlank { projekt.wiedervorlageProblem }.ifBlank { "Keine Aufgabe hinterlegt" }
    val materialwert = materialien.sumOf { it.preisNetto * it.menge }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            InfoCard {
                Row(verticalAlignment = Alignment.Top) {
                    ProjektLogoAnzeige(projekt = projekt, modifier = Modifier.size(82.dp), rund = false)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(projekt.name.ifBlank { "Projekt" }, color = TextWhite, fontWeight = FontWeight.ExtraBold, fontSize = 23.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            StatusBadge(projekt.status)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Aufgabe: $aufgabe", color = TextGray, fontSize = 13.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("📅", color = PrimaryOrange, fontSize = 13.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(naechsterTermin, color = if (naechsterTermin != "Kein Termin") PrimaryOrange else TextGray, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ProjektInfoActionChip("☎", "Anrufen", projekt.kundeTelefon.isNotBlank(), Modifier.weight(1f)) { starteAnruf(context, projekt.kundeTelefon) }
                    ProjektInfoActionChip("✉", "E-Mail", projekt.kundeEmail.isNotBlank(), Modifier.weight(1f)) { starteEmail(context, projekt.kundeEmail) }
                    ProjektInfoActionChip("📍", "Standort", objektAdresse != "Keine Objektadresse", Modifier.weight(1f)) { starteNavigation(context, objektAdresse) }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onFolgeeinsatz,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("📅  Weitere Arbeit / Wartung planen", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }

        item {
            ProjektInfoSimpleCard(
                icon = "📌",
                titel = "Projektinfos"
            ) {
                ProjektInfoZeile(icon = "●", label = "Status", wert = projekt.status)
                ProjektInfoZeile(icon = "☰", label = "Aufgabe", wert = aufgabe)
                ProjektInfoZeile(icon = "📅", label = "Nächster Termin", wert = naechsterTermin, wertOrange = naechsterTermin != "Kein Termin")
            }
        }

        item {
            ProjektInfoSimpleCard(
                icon = "🏗",
                titel = "Baustelleninfos"
            ) {
                ProjektInfoZeile(
                    icon = "📍",
                    label = "Objektadresse",
                    wert = objektAdresse,
                    onClick = if (objektAdresse != "Keine Objektadresse") ({ starteNavigation(context, objektAdresse) }) else null
                )
                if (projekt.standortPlz.isNotBlank() || projekt.objektPlz.isNotBlank()) {
                    ProjektInfoZeile(icon = "🏙", label = "PLZ / Ort", wert = projekt.objektPlz.ifBlank { projekt.standortPlz })
                }
            }
        }

        item {
            ProjektInfoSimpleCard(
                icon = "👤",
                titel = "Kundeninfos"
            ) {
                ProjektInfoZeile(icon = "👤", label = "Auftraggeber", wert = projekt.kundeName.ifBlank { projekt.ansprechpartner }.ifBlank { "Kein Kunde" })
                ProjektInfoZeile(icon = "☎", label = "Telefon", wert = projekt.kundeTelefon.ifBlank { "Keine Telefonnummer" }, onClick = if (projekt.kundeTelefon.isNotBlank()) ({ starteAnruf(context, projekt.kundeTelefon) }) else null)
                ProjektInfoZeile(icon = "✉", label = "E-Mail", wert = projekt.kundeEmail.ifBlank { "Keine E-Mail" }, onClick = if (projekt.kundeEmail.isNotBlank()) ({ starteEmail(context, projekt.kundeEmail) }) else null)
                if (projekt.notizKunde.isNotBlank()) ProjektInfoZeile(icon = "📝", label = "Notiz", wert = projekt.notizKunde)
            }
        }

        item {
            ProjektInfoSimpleCard(
                icon = "📊",
                titel = "Projektübersicht"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ProjektStatBox("📄", tagebuchEintraege.size.toString(), "Einträge", Modifier.weight(1f))
                    ProjektStatBox("📅", termine.size.toString(), "Termine", Modifier.weight(1f))
                    ProjektStatBox("📦", materialien.size.toString(), "Material", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                ProjektInfoZeile(icon = "€", label = "Materialwert", wert = "${String.format(Locale.GERMANY, "%.2f", materialwert)} €")
                ProjektInfoZeile(icon = "Σ", label = "Kalkulierter Wert", wert = "${String.format(Locale.GERMANY, "%.2f", projekt.festpreis)} €")
            }
        }
    }
}

@Composable
private fun ProjektInfoActionChip(icon: String, label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = if (enabled) PrimaryOrange.copy(alpha = 0.075f) else CardBackground,
        border = BorderStroke(1.dp, if (enabled) PrimaryOrange.copy(alpha = 0.22f) else CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(38.dp).clickable(enabled = enabled) { onClick() }
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(icon, color = if (enabled) PrimaryOrange else TextGray, fontSize = 14.sp)
            Spacer(Modifier.width(5.dp))
            Text(label, color = if (enabled) TextWhite else TextGray, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ProjektInfoSimpleCard(
    icon: String,
    titel: String,
    content: @Composable ColumnScope.() -> Unit
) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(PrimaryOrange.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = 21.sp)
            }
            Spacer(Modifier.width(12.dp))
            Text(titel, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun ProjektInfoZeile(
    icon: String,
    label: String,
    wert: String,
    wertOrange: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 5.dp)
    ) {
        Text(icon, color = if (wertOrange) PrimaryOrange else TextGray, fontSize = 15.sp, modifier = Modifier.width(28.dp))
        Text(label, color = TextGray, fontSize = 13.sp, modifier = Modifier.width(118.dp))
        Text(
            wert.ifBlank { "-" },
            color = if (wertOrange) PrimaryOrange else TextWhite,
            fontSize = 13.5.sp,
            fontWeight = if (wertOrange) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ProjektStatBox(icon: String, zahl: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(70.dp)
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(PrimaryOrange.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                Text(icon, fontSize = 17.sp)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(zahl, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(label, color = TextGray, fontSize = 11.sp)
            }
        }
    }
}
