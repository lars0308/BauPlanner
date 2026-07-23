package com.example.bautagebuch.project

import com.example.bautagebuch.ui.common.*
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bautagebuch.*

@Composable
fun NachweisTabInhalt(
    projekt: BauProjekt,
    materialien: List<MaterialEintrag>,
    pdfSettings: PdfSettings,
    beschreibung: String,
    onBeschreibungChange: (String) -> Unit,
    datum: String,
    onDatumChange: (String) -> Unit,
    kundenName: String,
    onKundenNameChange: (String) -> Unit,
    kundenEmail: String,
    onKundenEmailChange: (String) -> Unit,
    objektAdresse: String,
    onObjektAdresseChange: (String) -> Unit,
    unterschrift: Bitmap?,
    onClearUnterschrift: () -> Unit,
    onUnterschriftChange: (Bitmap?) -> Unit,
    preiseAusblenden: Boolean,
    onPreiseToggle: (Boolean) -> Unit,
    stunden: String,
    stundensatz: String,
    abrechnungPerKm: Boolean,
    kilometer: String,
    kmSatz: String,
    pauschale: String,
    aufschlag: String,
    artIstFestpreis: Boolean,
    onSaveKundeninfos: () -> Unit,
    onNachweisAbgeschlossen: () -> Unit = {}
) {
    val context = LocalContext.current
    var descOffen by remember { mutableStateOf(true) }
    var kundenOffen by remember { mutableStateOf(false) }
    var materialOffen by remember { mutableStateOf(false) }
    var abrechnungOffen by remember { mutableStateOf(false) }
    var signOffen by remember { mutableStateOf(false) }
    var pdfRefresh by remember { mutableStateOf(0) }
    val gespeichertePdfs = remember(projekt.id, pdfRefresh) { listeProjektNachweisPdfs(projekt) }
    var pdfAuswahlModus by remember { mutableStateOf(false) }
    val ausgewaehltePdfPfade = remember { mutableStateListOf<String>() }
    var zeigePdfLoeschDialog by remember { mutableStateOf(false) }

    fun erstellePdfUndMelde(versenden: Boolean) {
        val datei = erstelleProjektNachweisPdf(
            context = context,
            projekt = projekt,
            materialien = materialien,
            settings = pdfSettings,
            beschreibung = beschreibung,
            datum = datum,
            kundenName = kundenName,
            kundenEmail = kundenEmail,
            objektAdresse = objektAdresse,
            stunden = stunden,
            stundensatz = stundensatz,
            abrechnungPerKm = abrechnungPerKm,
            kilometer = kilometer,
            kmSatz = kmSatz,
            pauschale = pauschale,
            aufschlag = aufschlag,
            artIstFestpreis = artIstFestpreis,
            unterschrift = unterschrift,
            preiseAusblenden = preiseAusblenden
        )
        if (datei != null) {
            Toast.makeText(context, "Nachweis gespeichert: ${datei.name}", Toast.LENGTH_LONG).show()
            onNachweisAbgeschlossen()
            pdfRefresh++
            if (versenden) sendeProjektNachweisPerEmail(context, datei, kundenEmail, projekt.name)
        }
    }

    val materialSumme = materialien.sumOf { it.preisNetto * it.menge }
    val lohnSumme = (stunden.replace(",", ".").toDoubleOrNull() ?: 0.0) * (stundensatz.replace(",", ".").toDoubleOrNull() ?: 0.0)

    if (zeigePdfLoeschDialog) {
        AlertDialog(
            onDismissRequest = { zeigePdfLoeschDialog = false },
            containerColor = CardBackground,
            title = { Text("PDFs löschen?", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("${ausgewaehltePdfPfade.size} gespeicherte Nachweis-PDF(s) wirklich löschen?", color = TextGray) },
            confirmButton = {
                Button(
                    onClick = {
                        gespeichertePdfs.filter { it.absolutePath in ausgewaehltePdfPfade }.forEach { it.delete() }
                        ausgewaehltePdfPfade.clear()
                        pdfAuswahlModus = false
                        zeigePdfLoeschDialog = false
                        pdfRefresh++
                        Toast.makeText(context, "PDF(s) gelöscht", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Löschen") }
            },
            dismissButton = { TextButton(onClick = { zeigePdfLoeschDialog = false }) { Text("Abbrechen", color = TextGray) } }
        )
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            InfoCard {
                Text("Leistungsnachweis", color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text("Text, Material, Stunden, Preise und Unterschrift werden direkt in die PDF übernommen.", color = TextGray, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { erstellePdfUndMelde(false) },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                        modifier = Modifier.weight(1f)
                    ) { Text("PDF speichern", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { erstellePdfUndMelde(true) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                        border = ButtonDefaults.outlinedButtonBorder,
                        modifier = Modifier.weight(1f)
                    ) { Text("Per E-Mail", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val datei = erstelleProjektNachweisPdf(context, projekt, materialien, pdfSettings, beschreibung, datum, kundenName, kundenEmail, objektAdresse, stunden, stundensatz, abrechnungPerKm, kilometer, kmSatz, pauschale, aufschlag, artIstFestpreis, unterschrift, preiseAusblenden)
                        if (datei != null) { onNachweisAbgeschlossen(); pdfRefresh++; oeffneProjektNachweisPdf(context, datei) }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                    border = ButtonDefaults.outlinedButtonBorder,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("PDF Vorschau", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
        }
        item {
            NachweisAufklappKarte("Gespeicherte PDFs", "${gespeichertePdfs.size} Datei${if (gespeichertePdfs.size == 1) "" else "en"}", "📄", gespeichertePdfs.isNotEmpty(), { pdfRefresh++ }) {
                if (gespeichertePdfs.isEmpty()) {
                    Text("Noch keine PDF für dieses Projekt gespeichert.", color = TextGray, fontSize = 13.sp)
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                pdfAuswahlModus = !pdfAuswahlModus
                                if (!pdfAuswahlModus) ausgewaehltePdfPfade.clear()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                            modifier = Modifier.weight(1f)
                        ) { Text(if (pdfAuswahlModus) "Auswahl beenden" else "Mehrfachauswahl", fontSize = 12.sp) }
                        if (pdfAuswahlModus) {
                            Button(
                                onClick = { zeigePdfLoeschDialog = true },
                                enabled = ausgewaehltePdfPfade.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Red, disabledContainerColor = CardBorder, disabledContentColor = TextGray),
                                modifier = Modifier.weight(1f)
                            ) { Text("Löschen (${ausgewaehltePdfPfade.size})", fontSize = 12.sp) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    gespeichertePdfs.forEach { pdf ->
                        val istAusgewaehlt = pdf.absolutePath in ausgewaehltePdfPfade
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (istAusgewaehlt) PrimaryOrange.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable {
                                    if (pdfAuswahlModus) {
                                        if (istAusgewaehlt) ausgewaehltePdfPfade.remove(pdf.absolutePath) else ausgewaehltePdfPfade.add(pdf.absolutePath)
                                    }
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (pdfAuswahlModus) {
                                Checkbox(
                                    checked = istAusgewaehlt,
                                    onCheckedChange = { checked ->
                                        if (checked) ausgewaehltePdfPfade.add(pdf.absolutePath) else ausgewaehltePdfPfade.remove(pdf.absolutePath)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = PrimaryOrange)
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(pdf.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Text(java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.GERMANY).format(java.util.Date(pdf.lastModified())), color = TextGray, fontSize = 11.sp)
                            }
                            if (!pdfAuswahlModus) {
                                Text("Ansehen", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.clickable { oeffneProjektNachweisPdf(context, pdf) }.padding(8.dp))
                                Text("E-Mail", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.clickable { sendeProjektNachweisPerEmail(context, pdf, kundenEmail, projekt.name) }.padding(8.dp))
                            }
                        }
                    }
                }
            }
        }
        item {
            NachweisAufklappKarte("Beschreibung der Arbeiten", beschreibung.ifBlank { "Was wurde gemacht?" }, "📝", descOffen, { descOffen = !descOffen }) {
                DarkTextField(beschreibung, onBeschreibungChange, "Tätigkeitsbericht / Arbeiten", minHeight = 100.dp)
            }
        }
        item {
            NachweisAufklappKarte("Datum & Kunde", kundenName.ifBlank { "Kundeninfos" }, "👤", kundenOffen, { kundenOffen = !kundenOffen }) {
                DatumAuswahlFeld(datum, onDatumChange, "Leistungsdatum")
                Spacer(Modifier.height(10.dp))
                DarkTextField(kundenName, onKundenNameChange, "Name Kunde")
                DarkTextField(kundenEmail, onKundenEmailChange, "E-Mail für Versand")
                DarkTextField(objektAdresse, onObjektAdresseChange, "Objektadresse")
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onSaveKundeninfos, modifier = Modifier.fillMaxWidth()) { Text("Infos im Projekt speichern") }
            }
        }
        item {
            NachweisAufklappKarte("Material", "${materialien.size} Positionen · ${String.format(java.util.Locale.GERMANY, "%.2f", materialSumme)} €", "📦", materialOffen, { materialOffen = !materialOffen }) {
                if (materialien.isEmpty()) {
                    Text("Im Projekt ist noch kein Material hinterlegt.", color = TextGray, fontSize = 13.sp)
                } else {
                    materialien.forEach { m ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${m.menge} ${m.einheit} · ${m.gruppe}", color = TextGray, fontSize = 12.sp)
                            }
                            if (!preiseAusblenden) Text(String.format(java.util.Locale.GERMANY, "%.2f €", m.preisNetto * m.menge), color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
        item {
            NachweisAufklappKarte("Stunden & Preise", if (preiseAusblenden) "Preise ausgeblendet" else "${stunden.ifBlank { "0" }} Std. · ${String.format(java.util.Locale.GERMANY, "%.2f", lohnSumme)} € Lohn", "€", abrechnungOffen, { abrechnungOffen = !abrechnungOffen }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Preise in PDF ausblenden", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Materialpreise, Stundenpreise und Gesamtsumme werden dann nicht angezeigt.", color = TextGray, fontSize = 11.sp)
                    }
                    Checkbox(preiseAusblenden, onPreiseToggle, colors = CheckboxDefaults.colors(checkedColor = PrimaryOrange))
                }
                Spacer(Modifier.height(8.dp))
                if (preiseAusblenden) {
                    Text("Arbeitszeit wird auf Wunsch weiter angezeigt, aber ohne Preisberechnung.", color = TextGray, fontSize = 12.sp)
                } else {
                    Text("Stunden: ${stunden.ifBlank { "0" }} × ${stundensatz.ifBlank { "0" }} €/Std.", color = TextWhite, fontSize = 13.sp)
                    Text("Material: ${String.format(java.util.Locale.GERMANY, "%.2f €", materialSumme)}", color = TextWhite, fontSize = 13.sp)
                    Text(if (abrechnungPerKm) "Anfahrt: ${kilometer.ifBlank { "0" }} km × ${kmSatz.ifBlank { "0" }} €/km" else "Anfahrtspauschale: ${pauschale.ifBlank { "0" }} €", color = TextWhite, fontSize = 13.sp)
                    if (artIstFestpreis) Text("Aufschlag: ${aufschlag.ifBlank { "0" }} %", color = TextWhite, fontSize = 13.sp)
                }
            }
        }
        item {
            NachweisAufklappKarte("Unterschrift", if (unterschrift == null) "Kunde unterschreiben lassen" else "Unterschrift vorhanden", "✍", signOffen, { signOffen = !signOffen }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Unterschriftfeld", Modifier.weight(1f), fontWeight = FontWeight.Bold, color = TextWhite)
                    Text("♲ Löschen", Modifier.clickable { onClearUnterschrift() }, color = TextGray, fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                if (unterschrift != null) {
                    Image(bitmap = unterschrift.asImageBitmap(), contentDescription = "Unterschrift", modifier = Modifier.fillMaxWidth().height(130.dp).background(Color.White, RoundedCornerShape(8.dp)).border(1.dp, Color.Black, RoundedCornerShape(8.dp)))
                } else {
                    UnterschriftenPad(triggerClear = 0, onBitmapChanged = onUnterschriftChange, modifier = Modifier.fillMaxWidth().height(130.dp).background(Color.White, RoundedCornerShape(8.dp)).border(1.dp, Color.Black, RoundedCornerShape(8.dp)))
                }
            }
        }
    }
}
