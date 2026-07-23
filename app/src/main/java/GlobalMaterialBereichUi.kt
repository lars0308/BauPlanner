package com.example.bautagebuch

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Globaler Materialbereich ohne alten Material-Rechner.
 * Der Rechner wurde bewusst entfernt, damit das Projekt kleiner und schneller buildbar wird.
 * Die eigentliche Materialverwaltung bleibt unverändert erhalten.
 */
@Composable
fun MaterialBereichSeite(
    modifier: Modifier,
    materialUnterTab: String,
    onMaterialUnterTab: (String) -> Unit,
    materialien: MutableList<GlobalMaterial>,
    nurNiedrigeMaterialien: Boolean = false,
    onNurNiedrigeMaterialien: (Boolean) -> Unit = {},
    sucheAktiv: Boolean,
    suchText: String,
    bearbeitungsModus: Boolean,
    ausgewaehlteMaterialien: MutableList<String> = mutableListOf(),
    onMaterialLongClick: (GlobalMaterial) -> Unit = {},
    onSuchText: (String) -> Unit,
    onSucheSchliessen: () -> Unit,
    onEdit: (GlobalMaterial) -> Unit,
    onDelete: (GlobalMaterial) -> Unit,
    onDeleteAuswahl: () -> Unit = {},
    onFotoAktion: (GlobalMaterial) -> Unit = {}
) {
    // materialUnterTab/onMaterialUnterTab bleiben absichtlich in der Signatur,
    // damit vorhandene Aufrufe nicht angepasst werden müssen.
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        Spacer(Modifier.height(10.dp))
        MaterialVerwaltungSeite(
            modifier = Modifier.fillMaxSize(),
            materialien = materialien,
            nurNiedrigeMaterialien = nurNiedrigeMaterialien,
            onNurNiedrigeMaterialien = onNurNiedrigeMaterialien,
            sucheAktiv = sucheAktiv,
            suchText = suchText,
            bearbeitungsModus = bearbeitungsModus,
            ausgewaehlteMaterialien = ausgewaehlteMaterialien,
            onMaterialLongClick = onMaterialLongClick,
            onSuchText = onSuchText,
            onSucheSchliessen = onSucheSchliessen,
            onEdit = onEdit,
            onDelete = onDelete,
            onDeleteAuswahl = onDeleteAuswahl,
            onFotoAktion = onFotoAktion
        )
    }
}
