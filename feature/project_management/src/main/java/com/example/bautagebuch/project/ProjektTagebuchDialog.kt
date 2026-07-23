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
fun ProjektTagebuchDialog(
    eintrag: TagebuchEintrag?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
    onKameraStart: (String) -> Unit
) {
    var text by remember(eintrag) { mutableStateOf(eintrag?.text ?: "") }
    var datum by remember(eintrag) { mutableStateOf(eintrag?.datum ?: heutigesDatum()) }
    var ordner by remember(eintrag) { mutableStateOf(eintrag?.fotoOrdner ?: "Dokumentation") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        titleContentColor = TextWhite,
        textContentColor = TextGray,
        title = { Text(if (eintrag == null) "Neuer Eintrag" else "Eintrag bearbeiten", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkTextField(text, { text = it }, "Beschreibung", minHeight = 120.dp)
                DatumAuswahlFeld(datum, { datum = it }, "Datum")
                DarkTextField(ordner, { ordner = it }, "Ordner (z.B. Keller, Bad...)")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { onKameraStart("foto") }, Modifier.weight(1f)) { Text("📷 Foto") }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(text, datum, ordner, "", "") }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)) { Text("Speichern") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )
}
