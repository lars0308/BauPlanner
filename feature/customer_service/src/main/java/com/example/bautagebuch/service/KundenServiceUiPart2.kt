package com.example.bautagebuch

import com.example.bautagebuch.ui.common.*
import android.Manifest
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


@Composable
fun KundenInfoInhalt(kunde: Kunde, kompakt: Boolean = false) {
    val context = LocalContext.current
    var offenerBereich by remember(kunde.id) { mutableStateOf("") }

    val kontaktKurz = listOf(kunde.telefon, kunde.email, kunde.adresse)
        .filter { it.isNotBlank() }
        .take(if (kompakt) 2 else 3)
        .joinToString(" · ")
        .ifBlank { "Telefon, E-Mail, Adresse" }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NachweisAufklappKarte(
            titel = "Kontaktdaten",
            kurzText = kontaktKurz,
            icon = "👤",
            offen = offenerBereich == "Kontakt",
            onToggle = { offenerBereich = if (offenerBereich == "Kontakt") "" else "Kontakt" }
        ) {
            KontaktZeile("☎", kunde.telefon.ifBlank { "Keine Telefonnummer" }) {
                starteAnruf(context, kunde.telefon)
            }

            if (kunde.email.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                KontaktZeile("✉", kunde.email) {
                    starteEmail(context, kunde.email)
                }
            }

            if (kunde.adresse.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                KontaktZeile("📍", kunde.adresse) {
                    starteNavigation(context, kunde.adresse)
                }
            }
        }

        NachweisAufklappKarte(
            titel = "Ansprechpartner vor Ort",
            kurzText = kunde.ansprechpartnerVorOrt.ifBlank { "Nicht eingetragen" },
            icon = "🧑‍🔧",
            offen = offenerBereich == "Ansprechpartner",
            onToggle = { offenerBereich = if (offenerBereich == "Ansprechpartner") "" else "Ansprechpartner" }
        ) {
            InfoText("Name", kunde.ansprechpartnerVorOrt.ifBlank { "Nicht eingetragen" })

            if (kunde.ansprechpartnerTelefon.isNotBlank()) {
                KontaktZeile("☎", kunde.ansprechpartnerTelefon) {
                    starteAnruf(context, kunde.ansprechpartnerTelefon)
                }
            }

            if (kunde.ansprechpartnerEmail.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                KontaktZeile("✉", kunde.ansprechpartnerEmail) {
                    starteEmail(context, kunde.ansprechpartnerEmail)
                }
            }
        }

        NachweisAufklappKarte(
            titel = "Baustelleninfos",
            kurzText = listOf(
                kunde.objektAdresse.ifBlank { kunde.adresse },
                kunde.zugangscode,
                kunde.parkInfo
            ).filter { it.isNotBlank() }.take(2).joinToString(" · ").ifBlank { "Objekt, Zugang, Parken" },
            icon = "🏗",
            offen = offenerBereich == "Baustelle",
            onToggle = { offenerBereich = if (offenerBereich == "Baustelle") "" else "Baustelle" }
        ) {
            InfoText("Objektadresse", kunde.objektAdresse.ifBlank { kunde.adresse })
            InfoText("Rechnungsadresse", kunde.rechnungsAdresse.ifBlank { kunde.adresse })
            InfoText("Zugang", kunde.zugangscode)
            InfoText("Schlüssel / Alarm / Hund", kunde.schluesselInfo)
            InfoText("Parken", kunde.parkInfo)
        }

        if (!kompakt) {
            NachweisAufklappKarte(
                titel = "Ausstattung",
                kurzText = listOf(kunde.bodenStandard, kunde.wandStandard, kunde.silikonStandard)
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString(" · ")
                    .ifBlank { "Boden, Farbe, Silikon, Hersteller" },
                icon = "📌",
                offen = offenerBereich == "Ausstattung",
                onToggle = { offenerBereich = if (offenerBereich == "Ausstattung") "" else "Ausstattung" }
            ) {
                InfoText("Boden", kunde.bodenStandard)
                InfoText("Wand / Farbe", kunde.wandStandard)
                InfoText("Silikon", kunde.silikonStandard)
                InfoText("Hersteller / Serien", kunde.herstellerStandard)
            }
        }

        if (kunde.notiz.isNotBlank()) {
            NachweisAufklappKarte(
                titel = "Notiz",
                kurzText = kunde.notiz,
                icon = "📝",
                offen = offenerBereich == "Notiz",
                onToggle = { offenerBereich = if (offenerBereich == "Notiz") "" else "Notiz" }
            ) {
                Text(kunde.notiz, color = TextGray, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun InfoText(label: String, value: String) {
    if (value.isNotBlank()) {
        Text(label, color = PrimaryOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(value, color = TextGray, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
    }
}

data class KundenFoto(val projektId: String, val quelle: String, val eintragId: String, val projektName: String, val uri: String, val typ: String, val ordner: String = typ)

fun sammleKundenFotos(
    projekte: List<BauProjekt>,
    tagebuchMappen: Map<String, List<TagebuchEintrag>>,
    materialMappen: Map<String, List<MaterialEintrag>>
): List<KundenFoto> {
    val fotos = mutableListOf<KundenFoto>()
    projekte.forEach { projekt ->
        tagebuchMappen[projekt.id].orEmpty().forEach { t ->
            val ordner = t.fotoOrdner.ifBlank { "Dokumentation" }
            if (t.fotoUri.isNotBlank()) fotos.add(KundenFoto(projekt.id, "tagebuch", t.id, projekt.name, t.fotoUri, "Dokumentation", ordner))
            if (t.vorherFotoUri.isNotBlank()) fotos.add(KundenFoto(projekt.id, "vorher", t.id, projekt.name, t.vorherFotoUri, "Vorher", ordner.ifBlank { "Vorher/Nachher" }))
            if (t.nachherFotoUri.isNotBlank()) fotos.add(KundenFoto(projekt.id, "nachher", t.id, projekt.name, t.nachherFotoUri, "Nachher", ordner.ifBlank { "Vorher/Nachher" }))
        }
        materialMappen[projekt.id].orEmpty().forEach { m ->
            if (m.fotoUri.isNotBlank()) fotos.add(KundenFoto(projekt.id, "material", m.id, projekt.name, m.fotoUri, "Material", "Material"))
        }
    }
    return fotos
}

@Composable
fun BpFolderTile(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(112.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(PrimaryOrange.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Text("🗂", fontSize = 20.sp)
            }
            Column {
                Text(title, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = TextGray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
