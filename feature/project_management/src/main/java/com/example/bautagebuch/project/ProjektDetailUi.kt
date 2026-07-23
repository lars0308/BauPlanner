package com.example.bautagebuch.project

import com.example.bautagebuch.ui.common.*
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bautagebuch.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjektDetailScreen(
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
    onTermineChanged: (List<TerminEintrag>) -> Unit = {},
    onMaterialienChanged: (List<MaterialEintrag>) -> Unit = {},
    onBack: () -> Unit,
    bottomTab: Int = 0,
    kundenAnzahl: Int = 0,
    kalenderAnzahl: Int = 0,
    materialAnzahl: Int = 0,
    serviceAnzahl: Int = 0,
    archivAnzahl: Int = 0,
    onProjektDelete: (BauProjekt) -> Unit = {},
    onBottomTabClick: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    var aktuellerTab by remember(projekt.id, initialTab) { mutableStateOf(initialTab.ifBlank { "Infos" }) }
    val projektTabs = listOf("Infos", "Tagebuch", "Termine", "Material", "Kalkulation", "Nachweis")

    var zeigeTagebuchDialog by remember { mutableStateOf(false) }
    var tagebuchOrdnerFilter by remember(projekt.id) { mutableStateOf("Alle Ordner") }
    var zeigeTerminDialog by remember { mutableStateOf(false) }
    var zeigeMaterialDialog by remember { mutableStateOf(false) }
    var zeigeNacharbeitDialog by remember { mutableStateOf(false) }
    var zeigeProjektBearbeitenDialog by remember { mutableStateOf(false) }
    var editierId by remember { mutableStateOf<String?>(null) }
    var detailAuswahlAktiv by remember { mutableStateOf(false) }
    val ausgewaehlteIds = remember { mutableStateListOf<String>() }

    var arbeitsBeschreibung by remember { mutableStateOf(projekt.beschreibung) }
    var leistungsDatum by remember { mutableStateOf(heutigesDatum()) }
    var kundenName by remember { mutableStateOf(projekt.kundeName.ifBlank { projekt.ansprechpartner }) }
    var kundenEmail by remember { mutableStateOf(projekt.kundeEmail) }
    var kundenTelefon by remember { mutableStateOf(projekt.kundeTelefon) }
    var objektAdresse by remember { mutableStateOf(projekt.objektAdresse.ifBlank { projekt.standort }) }
    var unterschriftBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var preiseAusblenden by remember { mutableStateOf(pdfSettings.nachweisPreiseStandardAusblenden) }

    var artIstFestpreis by remember(projekt.id) { mutableStateOf(projekt.kalkulationIstFestpreis) }
    var abrechnungPerKm by remember(projekt.id) { mutableStateOf(projekt.kalkulationAbrechnungPerKm) }
    var inputStunden by remember(projekt.id) { mutableStateOf(projekt.kalkulationStunden) }
    var inputStundensatz by remember(projekt.id, pdfSettings.standardStundensatz) { mutableStateOf(projekt.kalkulationStundensatz.takeIf { it.isNotBlank() && it != "0.00" } ?: pdfSettings.standardStundensatz) }
    var inputKilometer by remember(projekt.id) { mutableStateOf(projekt.kalkulationKilometer) }
    var inputKmSatz by remember(projekt.id, pdfSettings.standardKmSatz) { mutableStateOf(projekt.kalkulationKmSatz.takeIf { it.isNotBlank() && it != "0.45" } ?: pdfSettings.standardKmSatz) }
    var inputPauschale by remember(projekt.id, pdfSettings.standardAnfahrt) { mutableStateOf(projekt.kalkulationAnfahrtPauschale.takeIf { it.isNotBlank() && it != "25.00" } ?: pdfSettings.standardAnfahrt) }
    var inputAufschlag by remember(projekt.id, pdfSettings.standardAufschlag) { mutableStateOf(projekt.kalkulationAufschlag.takeIf { it.isNotBlank() && it != "15" } ?: pdfSettings.standardAufschlag) }

    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }
    val kameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { _ -> }

    Scaffold(
        bottomBar = { BauBottomBar(bottomTab, kundenAnzahl = kundenAnzahl, kalenderAnzahl = kalenderAnzahl, materialAnzahl = materialAnzahl, serviceAnzahl = serviceAnzahl, archivAnzahl = archivAnzahl, onTab = onBottomTabClick) },
        floatingActionButton = {
            if (aktuellerTab in listOf("Tagebuch", "Termine", "Material")) {
                FloatingActionButton(onClick = { 
                    editierId = null
                    when(aktuellerTab) {
                        "Tagebuch" -> zeigeTagebuchDialog = true
                        "Termine" -> zeigeTerminDialog = true
                        "Material" -> zeigeMaterialDialog = true
                    }
                }, containerColor = PrimaryOrange) { Text("+", color = Color.White, fontSize = 24.sp) }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().background(DarkBackground)) {
            ProjektDetailHeader(projekt, onBack = onBack)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
                projektTabs.forEach { tab ->
                    val aktiv = aktuellerTab == tab
                    Text(tab, color = if(aktiv) PrimaryOrange else Color.Gray, modifier = Modifier.clickable { aktuellerTab = tab; detailAuswahlAktiv = false; ausgewaehlteIds.clear() }.padding(12.dp), fontWeight = if(aktiv) FontWeight.Bold else FontWeight.Normal)
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.weight(1f).padding(horizontal = 18.dp)) {
                when (aktuellerTab) {
                    "Infos" -> ProjektInfosInhalt(projekt, materialien, tagebuchEintraege, termine, { zeigeProjektBearbeitenDialog = true }, { zeigeNacharbeitDialog = true })
                    "Tagebuch" -> TagebuchTabInhalt(tagebuchEintraege, tagebuchOrdnerFilter, detailAuswahlAktiv, ausgewaehlteIds, { tagebuchOrdnerFilter = it }, { editierId = it.id; zeigeTagebuchDialog = true }, { detailAuswahlAktiv = true; ausgewaehlteIds.add(it.id) }, { _, _ -> })
                    "Termine" -> TermineTabInhalt(termine, detailAuswahlAktiv, ausgewaehlteIds, { editierId = it.id; zeigeTerminDialog = true }, { detailAuswahlAktiv = true; ausgewaehlteIds.add(it.id) })
                    "Material" -> MaterialAufklappListe(materialien, globalerKatalog, detailAuswahlAktiv, ausgewaehlteIds, { detailAuswahlAktiv = true; ausgewaehlteIds.add(it.id) }, { editierId = it.id; zeigeMaterialDialog = true }, { materialien.remove(it); onMaterialienChanged(materialien.toList()) }, { }, { })
                    "Kalkulation" -> KalkulationTabInhalt(
                        artIstFestpreis,
                        { wert -> artIstFestpreis = wert; onProjektUpdate(projekt.copy(kalkulationIstFestpreis = wert)) },
                        abrechnungPerKm,
                        { wert -> abrechnungPerKm = wert; onProjektUpdate(projekt.copy(kalkulationAbrechnungPerKm = wert)) },
                        inputStunden,
                        { wert -> inputStunden = wert; onProjektUpdate(projekt.copy(kalkulationStunden = wert)) },
                        inputStundensatz,
                        { wert -> inputStundensatz = wert; onProjektUpdate(projekt.copy(kalkulationStundensatz = wert)) },
                        inputKilometer,
                        { wert -> inputKilometer = wert; onProjektUpdate(projekt.copy(kalkulationKilometer = wert)) },
                        inputKmSatz,
                        { wert -> inputKmSatz = wert; onProjektUpdate(projekt.copy(kalkulationKmSatz = wert)) },
                        inputPauschale,
                        { wert -> inputPauschale = wert; onProjektUpdate(projekt.copy(kalkulationAnfahrtPauschale = wert)) },
                        inputAufschlag,
                        { wert -> inputAufschlag = wert; onProjektUpdate(projekt.copy(kalkulationAufschlag = wert)) },
                        materialien.sumOf { it.preisNetto * it.menge },
                        pdfSettings.kleinunternehmer,
                        listOf(pdfSettings.aufschlagPreset1, pdfSettings.aufschlagPreset2, pdfSettings.aufschlagPreset3)
                    )
                    "Nachweis" -> NachweisTabInhalt(
                        projekt = projekt,
                        materialien = materialien,
                        pdfSettings = pdfSettings,
                        beschreibung = arbeitsBeschreibung,
                        onBeschreibungChange = { arbeitsBeschreibung = it },
                        datum = leistungsDatum,
                        onDatumChange = { leistungsDatum = it },
                        kundenName = kundenName,
                        onKundenNameChange = { kundenName = it },
                        kundenEmail = kundenEmail,
                        onKundenEmailChange = { kundenEmail = it },
                        objektAdresse = objektAdresse,
                        onObjektAdresseChange = { objektAdresse = it },
                        unterschrift = unterschriftBitmap,
                        onClearUnterschrift = { unterschriftBitmap = null },
                        onUnterschriftChange = { unterschriftBitmap = it },
                        preiseAusblenden = preiseAusblenden,
                        onPreiseToggle = { preiseAusblenden = it },
                        stunden = inputStunden,
                        stundensatz = inputStundensatz,
                        abrechnungPerKm = abrechnungPerKm,
                        kilometer = inputKilometer,
                        kmSatz = inputKmSatz,
                        pauschale = inputPauschale,
                        aufschlag = inputAufschlag,
                        artIstFestpreis = artIstFestpreis,
                        onSaveKundeninfos = {
                            onProjektUpdate(projekt.copy(
                                beschreibung = arbeitsBeschreibung,
                                kundeName = kundenName,
                                kundeEmail = kundenEmail,
                                objektAdresse = objektAdresse
                            ))
                            Toast.makeText(context, "Nachweis-Infos gespeichert", Toast.LENGTH_SHORT).show()
                        },
                        onNachweisAbgeschlossen = {
                            if (!projekt.istErledigt) onProjektUpdate(projekt.copy(istErledigt = true))
                        }
                    )
                }
            }
        }
    }

    if (zeigeTagebuchDialog) {
        ProjektTagebuchDialog(tagebuchEintraege.find { it.id == editierId }, { zeigeTagebuchDialog = false }, { t, d, o, _, _ -> 
            if (editierId == null) tagebuchEintraege.add(TagebuchEintrag(System.currentTimeMillis().toString(), d, t, fotoOrdner = o))
            else { val idx = tagebuchEintraege.indexOfFirst { it.id == editierId }; if(idx != -1) tagebuchEintraege[idx] = tagebuchEintraege[idx].copy(text = t, datum = d, fotoOrdner = o) }
            zeigeTagebuchDialog = false
        }, { cameraTempUri = erstelleKameraBildUri(context); cameraTempUri?.let { kameraLauncher.launch(it) } })
    }

    if (zeigeTerminDialog) {
        ProjektTerminDialog(termine.find { it.id == editierId }, { zeigeTerminDialog = false }, { g, d, n ->
            if (editierId == null) {
                termine.add(TerminEintrag(System.currentTimeMillis().toString(), g, d, n))
            } else {
                val idx = termine.indexOfFirst { it.id == editierId }
                if (idx != -1) termine[idx] = termine[idx].copy(gewerk = g, datum = d, notizen = n)
            }
            onTermineChanged(termine.toList())
            onProjektUpdate(projekt.copy(naechsterTermin = d))
            zeigeTerminDialog = false
        })
    }

    if (zeigeMaterialDialog) {
        ProjektMaterialDialog(
            material = materialien.find { it.id == editierId },
            globalerKatalog = globalerKatalog,
            onDismiss = { zeigeMaterialDialog = false },
            onSave = { gespeichert ->
                val vorher = if (editierId == null) null else materialien.firstOrNull { it.id == editierId }

                fun globalIndexFuer(material: MaterialEintrag): Int {
                    val exakt = globalerKatalog.indexOfFirst {
                        it.name.equals(material.name, ignoreCase = true) &&
                                it.standardEinheit.equals(material.einheit, ignoreCase = true) &&
                                it.gruppe.equals(material.gruppe, ignoreCase = true)
                    }
                    return if (exakt != -1) exakt else globalerKatalog.indexOfFirst { it.name.equals(material.name, ignoreCase = true) }
                }

                fun globalBestandAnpassen(material: MaterialEintrag, delta: Int) {
                    if (delta == 0) return
                    val index = globalIndexFuer(material)
                    if (index != -1) {
                        val alt = globalerKatalog[index]
                        globalerKatalog[index] = alt.copy(bestand = (alt.bestand + delta).coerceAtLeast(0))
                    }
                }

                if (editierId == null) {
                    materialien.add(gespeichert)
                    globalBestandAnpassen(gespeichert, -gespeichert.menge)
                } else {
                    val idx = materialien.indexOfFirst { it.id == editierId }
                    if (idx != -1) materialien[idx] = gespeichert

                    if (vorher == null) {
                        globalBestandAnpassen(gespeichert, -gespeichert.menge)
                    } else {
                        val gleichesGlobalMaterial = vorher.name.equals(gespeichert.name, true) &&
                                vorher.einheit.equals(gespeichert.einheit, true) &&
                                vorher.gruppe.equals(gespeichert.gruppe, true)
                        if (gleichesGlobalMaterial) {
                            globalBestandAnpassen(gespeichert, -(gespeichert.menge - vorher.menge))
                        } else {
                            globalBestandAnpassen(vorher, vorher.menge)
                            globalBestandAnpassen(gespeichert, -gespeichert.menge)
                        }
                    }
                }
                val globalIndex = globalerKatalog.indexOfFirst {
                    it.name.equals(gespeichert.name, ignoreCase = true) &&
                            it.standardEinheit.equals(gespeichert.einheit, ignoreCase = true) &&
                            it.gruppe.equals(gespeichert.gruppe, ignoreCase = true)
                }
                val globalMaterial = GlobalMaterial(
                    name = gespeichert.name,
                    standardPreis = gespeichert.preisNetto,
                    fotoUri = gespeichert.fotoUri,
                    barcode = gespeichert.barcode,
                    gruppe = gespeichert.gruppe.ifBlank { "Sonstiges" },
                    standardEinheit = gespeichert.einheit.ifBlank { "Stk" },
                    bestand = 0,
                    warnGrenze = 10
                )
                if (globalIndex == -1) {
                    globalerKatalog.add(globalMaterial)
                } else {
                    val alt = globalerKatalog[globalIndex]
                    globalerKatalog[globalIndex] = alt.copy(
                        standardPreis = if (gespeichert.preisNetto > 0.0) gespeichert.preisNetto else alt.standardPreis,
                        fotoUri = gespeichert.fotoUri.ifBlank { alt.fotoUri },
                        barcode = gespeichert.barcode.ifBlank { alt.barcode },
                        gruppe = gespeichert.gruppe.ifBlank { alt.gruppe },
                        standardEinheit = gespeichert.einheit.ifBlank { alt.standardEinheit }
                    )
                }
                onMaterialienChanged(materialien.toList())
                zeigeMaterialDialog = false
            }
        )
    }
}

@Composable
fun ProjektDetailHeader(projekt: BauProjekt, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Text("←", color = Color.White, fontSize = 24.sp) }
        Column(Modifier.weight(1f)) {
            Text(projekt.name, color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(projekt.standort, color = Color.Gray, fontSize = 12.sp)
        }
    }
}
