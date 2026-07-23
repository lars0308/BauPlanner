package com.example.bautagebuch

import android.app.DatePickerDialog
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.os.Build
import androidx.core.app.NotificationCompat
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.roundToInt
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject


// Aufgeteilt aus BauPlannerCore.kt – Teil 2 von 3. Funktional unverändert.

fun SchnellNotizPin.toJson() = JSONObject().apply {
    put("id", id)
    put("text", text)
    put("offsetX", offsetX.toDouble())
    put("offsetY", offsetY.toDouble())
    put("scale", scale.toDouble())
}

fun JSONObject.toSchnellNotizPin() = SchnellNotizPin(
    id = optString("id", System.currentTimeMillis().toString()),
    text = optString("text"),
    offsetX = optDouble("offsetX", 0.0).toFloat(),
    offsetY = optDouble("offsetY", 0.0).toFloat(),
    scale = optDouble("scale", 1.0).toFloat().coerceIn(0.75f, 1.6f)
)

fun JSONArray?.toSchnellNotizPinList() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it)?.toSchnellNotizPin() }

data class KalenderTermin(
    val id: String,
    val projektId: String,
    val kundenName: String,
    val projektName: String,
    val datum: String,
    val uhrzeit: String,
    val adresse: String,
    val notiz: String = "",
    val erledigt: Boolean = false
)

data class PdfSettings(
    var logoUri: String = "",
    var firmenName: String = "Battermann Service",
    var firmenAdresse: String = "",
    var firmenTelefon: String = "",
    var firmenEmail: String = "",
    var firmenAnsprechpartner: String = "",
    var bankName: String = "",
    var kontoInhaber: String = "",
    var iban: String = "",
    var bic: String = "",
    var fussText: String = "Vielen Dank.",
    var kleinunternehmer: Boolean = false,
    var kleinunternehmerText: String = "Gemäß § 19 UStG wird keine Umsatzsteuer berechnet.",
    var speicherOrdnerUri: String = "",
    var backupOrdnerUri: String = "",
    var standardAbsender: String = "",
    var weitereEmailKonten: String = "",
    var standardProjektStatus: String = "In Arbeit",
    var standardStundensatz: String = "0.00",
    var standardAufschlag: String = "15",
    var aufschlagPreset1: String = "0",
    var aufschlagPreset2: String = "15",
    var aufschlagPreset3: String = "25",
    var standardAnfahrt: String = "25.00",
    var standardKmSatz: String = "0.45",
    var standardMwst: String = "19",
    var pdfVorlage: String = "Modern",
    var benachrichtigungenAktiv: Boolean = true,
    var appStartTerminHinweis: Boolean = true,
    var terminErinnerungStunde: String = "07",
    var terminErinnerungMinute: String = "00",
    var terminVortagAktiv: Boolean = false,
    var fotoQualitaet: String = "Normal",
    var fotosNachProjektSortieren: Boolean = true,
    var standardFotoTyp: String = "Dokumentation",
    var standardWartungsIntervall: String = "12",
    var wartungInKalenderAnzeigen: Boolean = true,
    var pdfTitel: String = "Leistungsnachweis",
    var pdfUntertitel: String = "Baustellen-Dokumentation und Abnahme",
    var pdfFeldProjekt: String = "Projekt",
    var pdfFeldKunde: String = "Kundendaten",
    var pdfFeldBeschreibung: String = "Beschreibung der ausgeführten Arbeiten",
    var pdfFeldAbrechnung: String = "Abrechnung",
    var pdfFeldMaterial: String = "Material",
    var pdfFeldUnterschrift: String = "Abnahme / Unterschrift",
    var pdfHinweisNachSpeichern: String = "Nach dem PDF-Speichern verschwindet der Nachweis von der Startseite.",
    var pdfZeigeBankdaten: Boolean = true,
    var pdfZeigeFirmenzeile: Boolean = true,
    var nachweisPreiseStandardAusblenden: Boolean = false,
    var biometrischeAppSperreAktiv: Boolean = false,
    var darkMode: Boolean = false
)


data class BauPlannerGespeicherteDaten(
    val kunden: List<Kunde> = emptyList(),
    val projekte: List<BauProjekt> = emptyList(),
    val materialKatalog: List<GlobalMaterial> = emptyList(),
    val serviceAuftraege: List<ServiceAuftrag> = emptyList(),
    val tagebuchMappen: Map<String, List<TagebuchEintrag>> = emptyMap(),
    val termineMappen: Map<String, List<TerminEintrag>> = emptyMap(),
    val materialMappen: Map<String, List<MaterialEintrag>> = emptyMap(),
    val pdfSettings: PdfSettings? = null
)

fun heutigesDatum(): String {
    val c = Calendar.getInstance()
    return "%02d.%02d.%04d".format(
        c.get(Calendar.DAY_OF_MONTH),
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.YEAR)
    )
}

fun bpIntervallZahl(raw: String): String {
    val zahl = Regex("\\d+").find(raw)?.value
    return zahl ?: "12"
}

fun bpIntervallEinheit(raw: String): String {
    val t = raw.lowercase()
    return when {
        "woche" in t -> "Wochen"
        "jahr" in t -> "Jahre"
        "monat" in t -> "Monate"
        else -> "Monate"
    }
}

fun bpIntervallText(zahl: String, einheit: String): String {
    val z = zahl.filter { it.isDigit() }.ifBlank { "1" }
    return "$z $einheit"
}

fun bpBerechneDauerAusUhrzeiten(von: String, bis: String): String {
    fun minuten(raw: String): Int? {
        val teile = raw.trim().split(":")
        if (teile.size != 2) return null
        val h = teile[0].toIntOrNull() ?: return null
        val m = teile[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }
    val start = minuten(von) ?: return ""
    var ende = minuten(bis) ?: return ""
    if (ende < start) ende += 24 * 60
    val diff = ende - start
    if (diff <= 0) return ""
    val std = diff / 60
    val min = diff % 60
    return when {
        std > 0 && min > 0 -> "${std} Std. ${min} Min."
        std > 0 -> "${std} Std."
        else -> "${min} Min."
    }
}

fun materialLabels(typ: String): List<String> = when (typ) {
    "Rasen mähen", "Beetpflege", "Laub entfernen", "Terrassenreinigung", "Pflasterreinigung" -> listOf("Fläche in m²", "Preis pro m² (€)", "Zuschlag/Reserve %", "Mindestpreis €")
    "Hecke schneiden" -> listOf("Länge in m", "Preis pro m (€)", "Zuschlag/Reserve %", "Mindestpreis €")
    "Farbe", "Lack", "Grundierung", "Lasur" -> listOf("Fläche in m²", "Ergiebigkeit m²/L", "Anzahl Anstriche", "Reserve %")
    "Silikon", "Acryl", "Fugenmasse", "Kleber", "Bauschaum" -> listOf("Meter/Fläche gesamt", "Reichweite je Einheit", "Reserve %", "Einheiten pro Packung")
    "Fliesen", "Laminat", "Vinyl", "Parkett", "Teppich", "Tapete", "Vlies", "Dämmung", "Folie" -> listOf("Fläche in m²", "m² pro Paket/Rolle", "Verschnitt %", "Mindestpakete")
    "Sockelleisten" -> listOf("Raumlänge in m", "Länge pro Leiste m", "Verschnitt %", "Mindestleisten")
    "Putz", "Spachtel", "Mörtel", "Zement" -> listOf("Fläche in m²", "Verbrauch kg/m²", "Reserve %", "kg pro Sack")
    "Estrich" -> listOf("Fläche in m²", "Dicke in cm", "Verbrauch kg/m²/cm", "kg pro Sack")
    "Beton" -> listOf("Länge in m", "Breite in m", "Tiefe/Höhe in m", "Reserve %")
    "Kies", "Sand", "Schotter" -> listOf("Volumen in m³", "Tonnen pro m³", "Reserve %", "Mindestmenge t")
    "Pflaster" -> listOf("Fläche in m²", "Steine pro m²", "Verschnitt %", "Mindeststücke")
    "Randsteine" -> listOf("Länge in m", "Länge pro Stein m", "Verschnitt %", "Mindeststücke")
    "Trockenbau", "Gipskarton" -> listOf("Wandfläche in m²", "m² pro Platte", "Profile pro m²", "Schrauben pro m²")
    "Profile" -> listOf("Wandlänge in m", "Profilabstand cm", "Reserve %", "Länge pro Profil m")
    "Kabel", "Leerrohr" -> listOf("Strecke in m", "Reserve %", "Preis pro m (€)", "Mindestlänge m")
    "Steckdosen" -> listOf("Anzahl Dosen", "Preis pro Stück (€)", "Reserve Stück", "Mindestanzahl")
    "Dach" -> listOf("Dachfläche in m²", "Ziegel pro m²", "Verschnitt %", "Mindeststücke")
    "Dachlatten" -> listOf("Dachfläche in m²", "Meter Latten pro m²", "Reserve %", "Länge pro Latte m")
    "Schrauben" -> listOf("Anzahl benötigt", "Stück pro Packung", "Reserve %", "Mindestpackungen")
    "Gerüst" -> listOf("Fassadenlänge in m", "Arbeitshöhe in m", "Tage Einsatz", "Preis pro m²/Tag")
    "Sonstiges" -> listOf("Menge", "Einheitspreis €", "Reserve/Zuschlag %", "Mindestpreis €")
    else -> listOf("Menge", "Einheit/Preis", "Reserve/Zuschlag %", "Mindestwert")
}

const val BAUPLANNER_PREFS = "bauplanner_local_storage"
const val BAUPLANNER_DATA_KEY = "bauplanner_data_json"

fun speichereBauPlannerDaten(context: Context, kunden: List<Kunde>, projekte: List<BauProjekt>, materialKatalog: List<GlobalMaterial>, serviceAuftraege: List<ServiceAuftrag>, tagebuchMappen: Map<String, List<TagebuchEintrag>>, termineMappen: Map<String, List<TerminEintrag>>, materialMappen: MutableMap<String, List<MaterialEintrag>>, pdfSettings: PdfSettings) {
    try {
        val root = JSONObject()
        root.put("kunden", JSONArray().also { arr -> kunden.forEach { arr.put(it.toJson()) } })
        root.put("projekte", JSONArray().also { arr -> projekte.forEach { arr.put(it.toJson()) } })
        root.put("materialKatalog", JSONArray().also { arr -> materialKatalog.forEach { arr.put(it.toJson()) } })
        root.put("serviceAuftraege", JSONArray().also { arr -> serviceAuftraege.forEach { arr.put(it.toJson()) } })
        root.put("tagebuchMappen", mapTagebuchToJson(tagebuchMappen))
        root.put("termineMappen", mapTermineToJson(termineMappen))
        root.put("materialMappen", mapMaterialToJson(materialMappen))
        root.put("pdfSettings", pdfSettings.toJson())
        context.getSharedPreferences(BAUPLANNER_PREFS, Context.MODE_PRIVATE).edit().putString(BAUPLANNER_DATA_KEY, root.toString()).apply()
    } catch (_: Exception) { Toast.makeText(context, "Speichern fehlgeschlagen", Toast.LENGTH_SHORT).show() }
}
fun bauPlannerDatenJsonString(kunden: List<Kunde>, projekte: List<BauProjekt>, materialKatalog: List<GlobalMaterial>, serviceAuftraege: List<ServiceAuftrag>, tagebuchMappen: Map<String, List<TagebuchEintrag>>, termineMappen: Map<String, List<TerminEintrag>>, materialMappen: MutableMap<String, List<MaterialEintrag>>, pdfSettings: PdfSettings): String {
    val root = JSONObject()
    root.put("kunden", JSONArray().also { arr -> kunden.forEach { arr.put(it.toJson()) } })
    root.put("projekte", JSONArray().also { arr -> projekte.forEach { arr.put(it.toJson()) } })
    root.put("materialKatalog", JSONArray().also { arr -> materialKatalog.forEach { arr.put(it.toJson()) } })
    root.put("serviceAuftraege", JSONArray().also { arr -> serviceAuftraege.forEach { arr.put(it.toJson()) } })
    root.put("tagebuchMappen", mapTagebuchToJson(tagebuchMappen))
    root.put("termineMappen", mapTermineToJson(termineMappen))
    root.put("materialMappen", mapMaterialToJson(materialMappen))
    root.put("pdfSettings", pdfSettings.toJson())
    return root.toString(2)
}
