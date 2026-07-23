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
fun MaterialAuswahlBox(
    katalog: List<GlobalMaterial>,
    aktuellerName: String,
    onNameChange: (String) -> Unit,
    onAuswahl: (GlobalMaterial) -> Unit
) {
    var filter by remember { mutableStateOf(aktuellerName) }
    var offen by remember { mutableStateOf(false) }
    val gefiltert = katalog.filter { filter.isBlank() || it.name.contains(filter, true) || it.gruppe.contains(filter, true) }.take(40)

    NachweisAufklappKarte(
        titel = "Material suchen",
        kurzText = if (filter.isBlank()) "Aus Lager übernehmen" else "${gefiltert.size} Treffer",
        icon = "🔎",
        offen = offen,
        onToggle = { offen = !offen }
    ) {
        DarkTextField(filter, { filter = it; onNameChange(it) }, "Material suchen...")
        if (gefiltert.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Card(colors = CardDefaults.cardColors(containerColor = BauCard), border = BorderStroke(1.dp, CardBorder), shape = RoundedCornerShape(12.dp)) {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 230.dp)) {
                    items(gefiltert) { mat ->
                        Row(Modifier.fillMaxWidth().clickable { onAuswahl(mat); filter = mat.name; offen = false }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(mat.name, color = TextWhite, fontWeight = FontWeight.Bold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Text(mat.gruppe.ifBlank { "Sonstige" }, color = TextGray, fontSize = 11.sp)
                            }
                            Text("${String.format(Locale.GERMANY, "%.2f", mat.standardPreis)} €", color = PrimaryOrange, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Text("Kein Material im Lager gefunden.", color = TextGray, fontSize = 12.sp)
        }
    }
}
