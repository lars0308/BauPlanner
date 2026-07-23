package com.example.bautagebuch

import com.example.bautagebuch.ui.common.*
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class CsvImportTyp { Kunden, Material }

@Composable
fun DatenImportExportKarte(
    offen: Boolean,
    onToggle: () -> Unit,
    kunden: List<Kunde>,
    materialKatalog: List<GlobalMaterial>,
    onKundenImportiert: (List<Kunde>) -> Unit,
    onMaterialImportiert: (List<GlobalMaterial>) -> Unit
) {
    val context = LocalContext.current
    var importTyp by remember { mutableStateOf<CsvImportTyp?>(null) }
    var importTabelle by remember { mutableStateOf<CsvTabelle?>(null) }
    var importMapping by remember { mutableStateOf<Map<String, String?>>(emptyMap()) }

    fun ladeCsv(uri: Uri, typ: CsvImportTyp) {
        try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val tabelle = parseCsvText(text)
            if (tabelle.headers.isEmpty()) {
                Toast.makeText(context, "CSV enthält keine Kopfzeile.", Toast.LENGTH_LONG).show()
                return
            }
            importTyp = typ
            importTabelle = tabelle
            importMapping = rateCsvZuordnung(
                headers = tabelle.headers,
                felder = if (typ == CsvImportTyp.Kunden) kundenCsvFelder() else materialCsvFelder()
            )
        } catch (e: Exception) {
            Toast.makeText(context, "CSV konnte nicht gelesen werden: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    val kundenImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) ladeCsv(uri, CsvImportTyp.Kunden)
    }
    val materialImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) ladeCsv(uri, CsvImportTyp.Material)
    }

    NachweisAufklappKarte(
        "Daten importieren / exportieren",
        "Kunden und Material als CSV",
        "⇄",
        offen,
        onToggle
    ) {
        Text(
            "CSV-Import fügt neue Einträge hinzu. Bestehende Kunden oder Materialien werden nicht überschrieben.",
            color = TextGray,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(12.dp))

        Text("Kunden", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    exportiereCsvNachDownloads(
                        context,
                        "kunden_export_${System.currentTimeMillis()}.csv",
                        kundenAlsCsv(kunden)
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.weight(1f)
            ) { Text("Export") }

            OutlinedButton(
                onClick = { kundenImportLauncher.launch(arrayOf("text/*", "text/comma-separated-values", "application/csv")) },
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.weight(1f)
            ) { Text("Import", color = PrimaryOrange) }
        }

        Spacer(Modifier.height(14.dp))
        Text("Material", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    exportiereCsvNachDownloads(
                        context,
                        "material_export_${System.currentTimeMillis()}.csv",
                        materialAlsCsv(materialKatalog)
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.weight(1f)
            ) { Text("Export") }

            OutlinedButton(
                onClick = { materialImportLauncher.launch(arrayOf("text/*", "text/comma-separated-values", "application/csv")) },
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.weight(1f)
            ) { Text("Import", color = PrimaryOrange) }
        }
    }

    val typ = importTyp
    val tabelle = importTabelle
    if (typ != null && tabelle != null) {
        CsvZuordnungDialog(
            typ = typ,
            tabelle = tabelle,
            mapping = importMapping,
            onMappingChange = { importMapping = it },
            onDismiss = {
                importTyp = null
                importTabelle = null
                importMapping = emptyMap()
            },
            onImport = {
                try {
                    when (typ) {
                        CsvImportTyp.Kunden -> {
                            val neueKunden = importiereKundenAusCsv(tabelle, importMapping)
                            onKundenImportiert(neueKunden)
                            Toast.makeText(context, "${neueKunden.size} Kunden importiert", Toast.LENGTH_LONG).show()
                        }
                        CsvImportTyp.Material -> {
                            val neuesMaterial = importiereMaterialAusCsv(tabelle, importMapping)
                            onMaterialImportiert(neuesMaterial)
                            Toast.makeText(context, "${neuesMaterial.size} Materialien importiert", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Import fehlgeschlagen: ${e.message}", Toast.LENGTH_LONG).show()
                }
                importTyp = null
                importTabelle = null
                importMapping = emptyMap()
            }
        )
    }
}

@Composable
private fun CsvZuordnungDialog(
    typ: CsvImportTyp,
    tabelle: CsvTabelle,
    mapping: Map<String, String?>,
    onMappingChange: (Map<String, String?>) -> Unit,
    onDismiss: () -> Unit,
    onImport: () -> Unit
) {
    val felder = if (typ == CsvImportTyp.Kunden) kundenCsvFelder() else materialCsvFelder()
    val kannImportieren = if (typ == CsvImportTyp.Kunden) {
        !mapping["name"].isNullOrBlank() || !mapping["vorname"].isNullOrBlank() || !mapping["nachname"].isNullOrBlank()
    } else {
        !mapping["name"].isNullOrBlank()
    }

    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f).heightIn(max = 720.dp),
        containerColor = CardBackground,
        title = {
            Text(
                if (typ == CsvImportTyp.Kunden) "Kunden importieren" else "Material importieren",
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
                Text(
                    "Wähle pro App-Feld die passende CSV-Spalte aus dem Dropdown aus.",
                    color = TextGray,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))

                felder.forEach { feld ->
                    CsvFeldZuordnungZeile(
                        feld = feld,
                        headers = tabelle.headers,
                        aktuellerHeader = mapping[feld.key],
                        onAendern = { neuerHeader ->
                            onMappingChange(mapping + (feld.key to neuerHeader))
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                }

                Spacer(Modifier.height(10.dp))
                Text("Vorschau", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                CsvVorschau(tabelle)
            }
        },
        confirmButton = {
            Button(
                onClick = onImport,
                enabled = kannImportieren,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryOrange,
                    disabledContainerColor = CardBorder,
                    disabledContentColor = TextGray
                ),
                shape = RoundedCornerShape(10.dp)
            ) { Text("Importieren") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen", color = TextGray)
            }
        }
    )
}

@Composable
private fun CsvFeldZuordnungZeile(
    feld: CsvImportFeld,
    headers: List<String>,
    aktuellerHeader: String?,
    onAendern: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(
                feld.label + if (feld.required) " *" else "",
                color = TextWhite,
                fontSize = 12.sp,
                fontWeight = if (feld.required) FontWeight.Bold else FontWeight.Normal
            )
        }
        
        Box(modifier = Modifier.weight(1.2f)) {
            Card(
                onClick = { expanded = true },
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                border = BorderStroke(1.dp, if (expanded) PrimaryOrange else CardBorder),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        aktuellerHeader ?: "Ignorieren",
                        color = if (aktuellerHeader != null) PrimaryOrange else TextGray,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(if (expanded) "▴" else "▾", color = PrimaryOrange, fontSize = 14.sp)
                }
            }
            
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(CardBackground).border(1.dp, CardBorder, RoundedCornerShape(4.dp))
            ) {
                DropdownMenuItem(
                    text = { Text("Ignorieren", color = TextGray) },
                    onClick = {
                        onAendern(null)
                        expanded = false
                    }
                )
                headers.forEach { header ->
                    DropdownMenuItem(
                        text = { Text(header, color = TextWhite) },
                        onClick = {
                            onAendern(header)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CsvVorschau(tabelle: CsvTabelle) {
    val scroll = rememberScrollState()
    Column(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
    ) {
        Text(
            tabelle.headers.joinToString(" | "),
            color = TextWhite,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1
        )
        tabelle.rows.take(3).forEach { row ->
            Text(
                row.joinToString(" | "),
                color = TextGray,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}
