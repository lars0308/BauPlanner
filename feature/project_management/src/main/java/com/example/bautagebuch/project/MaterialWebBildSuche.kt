package com.example.bautagebuch.project

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bautagebuch.ui.common.*
import com.example.feature.project_management.BuildConfig
import com.example.bautagebuch.TextWhite
import com.example.bautagebuch.TextGray
import com.example.bautagebuch.PrimaryOrange
import com.example.bautagebuch.DarkBackground
import com.example.bautagebuch.CardBorder
import com.example.bautagebuch.CardBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WebBildTreffer(
    val titel: String,
    val thumbnailUrl: String,
    val imageUrl: String
)

suspend fun sucheSerpApiBilder(suchbegriff: String): List<WebBildTreffer> = withContext(Dispatchers.IO) {
    val apiKey = BuildConfig.SERPAPI_KEY.trim()
    if (apiKey.isBlank()) error("SerpApi-Key fehlt. Bitte SERPAPI_KEY in local.properties eintragen.")
    val query = URLEncoder.encode(suchbegriff.trim().ifBlank { "Material Produktbild" }, "UTF-8")
    val url = URL("https://serpapi.com/search.json?engine=google_images&q=$query&ijn=0&api_key=$apiKey")
    val connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12000
        readTimeout = 12000
    }
    try {
        val code = connection.responseCode
        val body = if (code in 200..299) {
            connection.inputStream.bufferedReader().use { it.readText() }
        } else {
            connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        }
        if (code !in 200..299) error("Bildsuche fehlgeschlagen ($code).")
        val root = JSONObject(body)
        val arr = root.optJSONArray("images_results") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val thumb = obj.optString("thumbnail")
                val original = obj.optString("original").ifBlank { obj.optString("link") }.ifBlank { thumb }
                if (thumb.isNotBlank() || original.isNotBlank()) {
                    add(
                        WebBildTreffer(
                            titel = obj.optString("title", "Bild ${i + 1}"),
                            thumbnailUrl = thumb.ifBlank { original },
                            imageUrl = original.ifBlank { thumb }
                        )
                    )
                }
                if (size >= 12) break
            }
        }
    } finally {
        connection.disconnect()
    }
}

@Composable
fun MaterialWebBildSucheDialog(
    startSuchbegriff: String,
    onDismiss: () -> Unit,
    onBildAusgewaehlt: (String) -> Unit
) {
    var suchbegriff by remember(startSuchbegriff) { mutableStateOf(startSuchbegriff.ifBlank { "Material Produktbild" }) }
    var treffer by remember { mutableStateOf<List<WebBildTreffer>>(emptyList()) }
    var laedt by remember { mutableStateOf(false) }
    var fehler by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun starten() {
        laedt = true
        fehler = ""
        scope.launch {
            try {
                treffer = sucheSerpApiBilder(suchbegriff)
                if (treffer.isEmpty()) fehler = "Keine Bilder gefunden. Suchbegriff genauer eingeben."
            } catch (e: Exception) {
                fehler = e.message ?: "Bildsuche fehlgeschlagen."
            } finally {
                laedt = false
            }
        }
    }

    LaunchedEffect(Unit) { starten() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bild im Web suchen", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Suchbegriff z. B. 6x30 Schrauben", color = TextGray, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    DarkTextField(suchbegriff, { suchbegriff = it }, "Suchbegriff", modifier = Modifier.weight(1f))
                    Button(onClick = { starten() }, enabled = !laedt, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange), modifier = Modifier.height(52.dp)) {
                        Text("Suchen", color = TextWhite, fontSize = 12.sp)
                    }
                }

                if (laedt) {
                    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimaryOrange)
                    }
                }

                if (fehler.isNotBlank()) {
                    Text(fehler, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(treffer.chunked(2)) { zeile ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            zeile.forEach { bild ->
                                Card(
                                    modifier = Modifier.weight(1f).height(132.dp).clickable { onBildAusgewaehlt(bild.imageUrl) },
                                    colors = CardDefaults.cardColors(containerColor = DarkBackground),
                                    border = BorderStroke(1.dp, CardBorder),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        FotoVorschau(bild.thumbnailUrl, Modifier.fillMaxWidth().height(88.dp))
                                        Text(bild.titel, color = TextGray, fontSize = 10.sp, maxLines = 1)
                                    }
                                }
                            }
                            if (zeile.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen", color = TextGray) } },
        containerColor = CardBackground,
        titleContentColor = TextWhite,
        textContentColor = TextGray
    )
}
