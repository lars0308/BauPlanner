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
fun FotoAktionDialog(
    titel: String,
    onDismiss: () -> Unit,
    onErsetzen: () -> Unit,
    onLoeschen: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titel, color = TextWhite) },
        text = { Text("Möchtest du das Foto ersetzen oder löschen?", color = TextGray) },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onErsetzen, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange), modifier = Modifier.fillMaxWidth()) { Text("Neu aufnehmen / Ersetzen") }
                OutlinedButton(onClick = onLoeschen, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red), border = BorderStroke(1.dp, Color.Red), modifier = Modifier.fillMaxWidth()) { Text("Foto löschen") }
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Abbrechen", color = TextGray) }
            }
        },
        dismissButton = {}
    )
}
