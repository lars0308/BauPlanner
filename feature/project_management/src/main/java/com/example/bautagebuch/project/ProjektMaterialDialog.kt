package com.example.bautagebuch.project

import com.example.bautagebuch.ui.common.*
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bautagebuch.*
import java.util.Calendar
import java.util.Locale

@Composable
fun ProjektMaterialDialog(
    material: MaterialEintrag?,
    globalerKatalog: List<GlobalMaterial>,
    onDismiss: () -> Unit,
    onSave: (MaterialEintrag) -> Unit
) {
    var name by remember(material) { mutableStateOf(material?.name ?: "") }
    var gruppe by remember(material) { mutableStateOf(material?.gruppe ?: "Sonstiges") }
    var mengeText by remember(material) { mutableStateOf((material?.menge ?: 1).toString()) }
    var einheit by remember(material) { mutableStateOf(material?.einheit ?: "Stk") }
    var preisText by remember(material) { mutableStateOf(String.format(Locale.GERMANY, "%.2f", material?.preisNetto ?: 0.0)) }
    var fotoUri by remember(material) { mutableStateOf(material?.fotoUri ?: "") }
    var webSucheOffen by remember { mutableStateOf(false) }

    val menge = mengeText.replace(",", ".").toDoubleOrNull()?.toInt() ?: 1
    val preis = preisText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val gesamt = menge * preis

    if (webSucheOffen) {
        MaterialWebBildSucheDialog(
            startSuchbegriff = name.ifBlank { "Material Produktbild" },
            onDismiss = { webSucheOffen = false },
            onBildAusgewaehlt = { url ->
                fotoUri = url
                webSucheOffen = false
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (material == null) "Material hinzufügen" else "Material bearbeiten", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MaterialAuswahlBox(
                    katalog = globalerKatalog,
                    aktuellerName = name,
                    onNameChange = { name = it },
                    onAuswahl = { auswahl ->
                        name = auswahl.name
                        gruppe = auswahl.gruppe
                        einheit = auswahl.standardEinheit
                        preisText = String.format(Locale.GERMANY, "%.2f", auswahl.standardPreis)
                        fotoUri = auswahl.fotoUri
                    }
                )

                DarkTextField(name, { name = it }, "Materialname", pflicht = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DarkTextField(gruppe, { gruppe = it }, "Gruppe", modifier = Modifier.weight(1f))
                    DarkTextField(einheit, { einheit = it }, "Einheit", modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DarkTextField(mengeText, { mengeText = it }, "Menge", numpad = true, modifier = Modifier.weight(1f))
                    DarkTextField(preisText, { preisText = it }, "Einzelpreis netto", numpad = true, modifier = Modifier.weight(1f))
                }

                Card(colors = CardDefaults.cardColors(containerColor = BauCard), border = BorderStroke(1.dp, CardBorder), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Bild", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(if (fotoUri.isBlank()) "Kein Bild ausgewählt" else "Bild ausgewählt", color = TextGray, fontSize = 12.sp)
                            }
                            if (fotoUri.isNotBlank()) {
                                TextButton(onClick = { fotoUri = "" }) { Text("Entfernen", color = Color.Red, fontSize = 12.sp) }
                            }
                        }
                        if (fotoUri.isNotBlank()) {
                            FotoVorschau(fotoUri, Modifier.fillMaxWidth().height(130.dp))
                        }
                        OutlinedButton(
                            onClick = { webSucheOffen = true },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, PrimaryOrange),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Im Web suchen")
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Gesamtwert", color = TextGray)
                    Text(String.format(Locale.GERMANY, "%.2f €", gesamt), color = PrimaryOrange, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    onSave(
                        MaterialEintrag(
                            id = material?.id ?: System.currentTimeMillis().toString(),
                            name = name.trim(),
                            menge = menge.coerceAtLeast(1),
                            preisNetto = preis,
                            hatBild = fotoUri.isNotBlank(),
                            fotoUri = fotoUri,
                            barcode = material?.barcode ?: "",
                            gruppe = gruppe.ifBlank { "Sonstiges" },
                            einheit = einheit.ifBlank { "Stk" }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)
            ) { Text("Speichern", color = TextWhite) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen", color = TextGray) } },
        containerColor = CardBackground,
        titleContentColor = TextWhite,
        textContentColor = TextGray
    )
}
