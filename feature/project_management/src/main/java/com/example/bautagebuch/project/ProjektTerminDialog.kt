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
fun ProjektTerminDialog(
    termin: TerminEintrag?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var gewerk by remember(termin) { mutableStateOf(termin?.gewerk ?: "") }
    var datum by remember(termin) { mutableStateOf(termin?.datum ?: heutigesDatum()) }
    var notiz by remember(termin) { mutableStateOf(termin?.notizen ?: "") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        titleContentColor = TextWhite,
        textContentColor = TextGray,
        title = { Text("Termin planen", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkTextField(gewerk, { gewerk = it }, "Was ist zu tun?")
                DatumAuswahlFeld(datum, { datum = it }, "Datum")
                DarkTextField(notiz, { notiz = it }, "Notiz / Uhrzeit", minHeight = 80.dp)
            }
        },
        confirmButton = { Button(onClick = { onSave(gewerk, datum, notiz) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)) { Text("Speichern") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )
}
