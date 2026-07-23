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


// Aufgeteilt aus BauPlannerCore.kt – Teil 1 von 3. Funktional unverändert.

// Zentrale App-Farben: Hell/Dunkel wird über BauPlannerDarkMode überall umgeschaltet.
var BauPlannerDarkMode by mutableStateOf(false)

val DarkBackground: Color
    get() = if (BauPlannerDarkMode) Color(0xFF050505) else Color(0xFFF7F7F5)
val CardBackground: Color
    get() = if (BauPlannerDarkMode) Color(0xFF101010) else Color.White
val CardBorder: Color
    get() = if (BauPlannerDarkMode) Color(0xFF2A2A2A) else Color(0xFFE7E3DD)
var PrimaryOrange by mutableStateOf(Color(0xFFFF5A00))
var MutedOrange by mutableStateOf(Color(0xFFFFEFE6))
val TextWhite: Color
    get() = if (BauPlannerDarkMode) Color.White else Color(0xFF202124)
val TextGray: Color
    get() = if (BauPlannerDarkMode) Color(0xFFA8A8A8) else Color(0xFF6B6F76)
val BauTextDark: Color
    get() = if (BauPlannerDarkMode) Color.White else Color(0xFF202124)
val BauTextMuted: Color
    get() = if (BauPlannerDarkMode) Color(0xFFA8A8A8) else Color(0xFF6B6F76)
val BauBackground: Color
    get() = if (BauPlannerDarkMode) Color(0xFF050505) else Color(0xFFF8F8F6)
val BauCard: Color
    get() = if (BauPlannerDarkMode) Color(0xFF101010) else Color.White
val BpCard: Color get() = BauCard
val BauBorder: Color
    get() = if (BauPlannerDarkMode) Color(0xFF2A2A2A) else Color(0xFFE8E3DC)
val BpLine: Color get() = BauBorder
val BauSoftOrange: Color
    get() = if (BauPlannerDarkMode) Color(0xFF2A1608) else Color(0xFFFFEFE6)
val BpSoftOrange: Color get() = BauSoftOrange
val BpText: Color get() = BauTextDark
val BpMuted: Color get() = BauTextMuted
val BpBg: Color get() = BauBackground

val SuccessGreen = Color(0xFF00C853)
val PlannedBlue = Color(0xFF2563EB)
val SoftBlue = Color(0xFFEAF3FF)
val SoftGreen = Color(0xFFEFFFF4)
val SoftOrange = Color(0xFFFFF3E3)

data class ServiceAuftrag(
    val id: String = System.currentTimeMillis().toString(),
    val kundeName: String = "",
    val kundeTelefon: String = "",
    val kundeEmail: String = "",
    val adresse: String = "",
    val titel: String = "",
    val beschreibung: String = "",
    val intervallMonate: Int = 12,
    val naechsterTermin: String = "",
    val notiz: String = "",
    val materialName: String = "",
    val materialMenge: Int = 1,
    val materialListe: String = "",
    val fotoUri: String = ""
)

data class EigenesFeld(
    val id: String = System.currentTimeMillis().toString(),
    var titel: String = "",
    var wert: String = "",
    var typ: String = "Text",
    var fotoUri: String = ""
)

data class Kunde(
    val id: String,
    var name: String,
    var email: String = "",
    var telefon: String = "",
    var adresse: String = "",
    var plz: String = "",
    var notiz: String = "",
    var istArchiviert: Boolean = false,
    var istFavorit: Boolean = false,
    var zuletztGeoeffnet: Long = 0L,
    var baustellenStatus: String = "Aktiv",
    var ansprechpartnerVorOrt: String = "",
    var ansprechpartnerTelefon: String = "",
    var ansprechpartnerEmail: String = "",
    var objektAdresse: String = "",
    var objektPlz: String = "",
    var rechnungsAdresse: String = "",
    var rechnungsPlz: String = "",
    var zugangscode: String = "",
    var schluesselInfo: String = "",
    var parkInfo: String = "",
    var bodenStandard: String = "",
    var wandStandard: String = "",
    var silikonStandard: String = "",
    var herstellerStandard: String = "",
    var kundenLogoUri: String = "",
    var logoScale: Float = 1f,
    var logoOffsetX: Float = 0f,
    var logoOffsetY: Float = 0f,
    var eigeneFelder: List<EigenesFeld> = emptyList()
)

data class BauProjekt(
    val id: String,
    var name: String,
    var standort: String,
    var beschreibung: String,
    var ansprechpartner: String,
    var standortPlz: String = "",
    var status: String = "In Arbeit",
    var istArchiviert: Boolean = false,
    var naechsterTermin: String = "",
    var festpreis: Double = 0.0,
    var istErledigt: Boolean = false,
    var kundeName: String = "",
    var kundeEmail: String = "",
    var kundeTelefon: String = "",
    var objektAdresse: String = "",
    var objektPlz: String = "",
    var rechnungsAdresse: String = "",
    var rechnungsPlz: String = "",
    var kundennummer: String = "",
    var notizKunde: String = "",
    var projektLogoUri: String = "",
    var projektLogoScale: Float = 1f,
    var projektLogoOffsetX: Float = 0f,
    var projektLogoOffsetY: Float = 0f,
    var kalkulationIstFestpreis: Boolean = true,
    var kalkulationAbrechnungPerKm: Boolean = true,
    var kalkulationMaterialKosten: String = "",
    var kalkulationStunden: String = "0",
    var kalkulationStundensatz: String = "0.00",
    var kalkulationAufschlag: String = "15",
    var kalkulationAnfahrtPauschale: String = "25.00",
    var kalkulationKilometer: String = "30",
    var kalkulationKmSatz: String = "0.45",
    var eigeneFelder: List<EigenesFeld> = emptyList(),
    var istServiceProjekt: Boolean = false,
    var wiedervorlageAktiv: Boolean = false,
    var wiedervorlageDatum: String = "",
    var wiedervorlageUhrzeit: String = "",
    var wiedervorlageNotiz: String = "",
    var wiedervorlageFotoUri: String = "",
    var wiedervorlageTitel: String = "",
    var wiedervorlageIntervall: String = "",
    var wiedervorlageMaterial: String = "",
    var wiedervorlageProblem: String = "",
    var wiedervorlageSeriennummer: String = "",
    var wiedervorlageStandort: String = "",
    var wiedervorlageGegebenheiten: String = ""
)


fun BauProjekt.ohneWartungsOderNacharbeitsVerknuepfung(): BauProjekt = copy(
    status = if (status == "Wartung" || status == "Nacharbeit") "In Arbeit" else status,
    istServiceProjekt = false,
    wiedervorlageAktiv = false,
    wiedervorlageDatum = "",
    wiedervorlageUhrzeit = "",
    wiedervorlageNotiz = "",
    wiedervorlageFotoUri = "",
    wiedervorlageTitel = "",
    wiedervorlageIntervall = "",
    wiedervorlageMaterial = "",
    wiedervorlageProblem = "",
    wiedervorlageSeriennummer = "",
    wiedervorlageStandort = "",
    wiedervorlageGegebenheiten = ""
)

data class TagebuchEintrag(
    val id: String,
    val datum: String,
    val text: String,
    val hatBild: Boolean = false,
    val fotoUri: String = "",
    val vorherFotoUri: String = "",
    val nachherFotoUri: String = "",
    val fotoOrdner: String = "Dokumentation"
)

data class TerminEintrag(
    val id: String,
    val gewerk: String,
    val datum: String,
    val notizen: String = "",
    val erledigt: Boolean = false
)

data class MaterialEintrag(
    val id: String,
    val name: String,
    val menge: Int,
    val preisNetto: Double,
    val hatBild: Boolean = false,
    val fotoUri: String = "",
    val barcode: String = "",
    val gruppe: String = "Sonstiges",
    val einheit: String = "Stk"
)

data class GlobalMaterial(
    val name: String,
    val standardPreis: Double,
    val fotoUri: String = "",
    val barcode: String = "",
    val gruppe: String = "Sonstige",
    val standardEinheit: String = "Stk",
    val bestand: Int = 0,
    val warnGrenze: Int = 10,
    val warnungIgnorieren: Boolean = false,
    val fotoScale: Float = 1f,
    val fotoOffsetX: Float = 0f,
    val fotoOffsetY: Float = 0f
)

data class SchnellNotizPin(
    val id: String = System.currentTimeMillis().toString(),
    val text: String = "",
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f
)

