package com.example.bautagebuch.ui.common

import com.example.bautagebuch.*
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

// Aufgeteilt aus DialogeUndKartenUiPart3.kt – Teil 1 von 3. Funktional unverändert.

@Composable
fun HelmetLogo(
    modifier: Modifier = Modifier,
    zeigeTagesSpruch: Boolean = false,
    onTagesSpruchFertig: () -> Unit = {}
) {
    val context = LocalContext.current
    var logoTipps by remember { mutableStateOf(0) }
    var zeigeBauEnte by remember { mutableStateOf(false) }
    var bauEntenSpruch by remember { mutableStateOf("") }

    val entenBildId = remember {
        context.resources.getIdentifier("bauente_easter_egg", "drawable", context.packageName)
    }

    val sprueche = remember {
        listOf(
            "Alles im grünen Bereich. Quakifiziert geprüft!",
            "Keine Panik, ich hab den Bauplan. Quak oder so ähnlich.",
            "Wer quakt, hat recht. Steht zumindest in meinem Regelwerk.",
            "Helm auf, Schnabel zu, los geht’s.",
            "Ich bin die Bau-Ente. Fast wie ein Bauleiter, nur niedlicher.",
            "Quak! Das bedeutet: Bitte nochmal nachmessen.",
            "Eine Ente misst zweimal. Die meisten jedenfalls.",
            "Sieht schief aus. Ich leg’s mal auf die Wasserwaage.",
            "Heute schon etwas gebaut, das nicht wackelt?",
            "Ich würde mit anpacken, aber meine Flügel sind versichert.",
            "Wenn’s passt, war’s Können. Wenn nicht, war’s der Praktikant.",
            "Quak mich nicht voll, zeig mir den Plan!",
            "Baustellenregel Nr. 7: Erst Kaffee, dann Katastrophe.",
            "Ich habe einen Schraubenschlüssel. Wie schwer kann’s werden?",
            "Das ist kein Pfusch. Das ist Enten-Engineering.",
            "Wackelt? Dann lebt’s noch.",
            "Mein Schnabelgefühl sagt: Das wird knapp.",
            "Bitte keine hektischen Bewegungen. Ich bin eine Fach-Ente.",
            "Ich bin hier für die Qualitätssicherung und die Brotkrumen.",
            "Quakitätskontrolle abgeschlossen.",
            "Ich bin kein Maurer, aber ich maule professionell.",
            "Wer den Plan liest, ist klar im Vorteil. Quak.",
            "Achtung! Diese Baustelle wird von einer Ente überwacht.",
            "Das Loch gehört da hin. Vertrau der Ente.",
            "Falls etwas schiefgeht: Ich war nie hier.",
            "Meine Arbeit? Quaken und kontrollieren.",
            "Bauabnahme erfolgreich. Jetzt hätte ich gern Brot.",
            "Zu meiner Verteidigung: Ich bin eine Ente.",
            "Ich hab’s überschlagen. Mit den Flügeln.",
            "Keine Sorge, das sieht nur teuer aus.",
            "Baustelle ohne Kaffee ist nur Arbeit.",
            "Wenn’s auf Anhieb passt, hat jemand heimlich gerechnet.",
            "Ich halte den Überblick. Du die Schrauben.",
            "Gerade ist relativ. Frag die Wasserwaage.",
            "Ein guter Plan spart drei Flüche.",
            "Pfusch entsteht nicht plötzlich. Er wird geplant.",
            "Die Theorie stimmt. Die Praxis lacht.",
            "Manchmal passt’s. Manchmal braucht’s Silikon.",
            "Pläne prüfen kostet weniger als Wände versetzen.",
            "Nichts hält länger als ein Provisorium."
        )
    }

    val tagesSpruch = remember {
        val kalender = Calendar.getInstance()
        val stunde = kalender.get(Calendar.HOUR_OF_DAY)
        val minute = kalender.get(Calendar.MINUTE)
        val zeit = "%02d:%02d".format(stunde, minute)
        val wochentag = kalender.get(Calendar.DAY_OF_WEEK)
        val monat = kalender.get(Calendar.MONTH)

        val optionen = mutableListOf<String>()

        when {
            stunde < 11 -> optionen += listOf(
                "Guten Morgen! Quak! Danke, dass du meine App benutzt.",
                "Moin! Quak! Es ist $zeit Uhr – erst planen, dann bauen.",
                "Guten Morgen! Quak! Baustelle ohne Kaffee ist nur Arbeit.",
                "Quak! Bevor die Wand steht, sollte der Plan stehen.",
                "Quak! Heute schon über Millimeter diskutiert?"
            )
            stunde < 14 -> optionen += listOf(
                "Guten Mittag! Quak! Alles im Plan?",
                "Quak! Es ist $zeit Uhr – kurzer Check für Termine und Material.",
                "Mittag schon? Quak! Digitale Pläne. Analoge Probleme.",
                "Quak! Ein Klick spart einen Abriss.",
                "Quak! Wer misst, misst Mist. Wer zweimal misst, spart Nerven."
            )
            stunde < 18 -> optionen += listOf(
                "Quak! Der Nachmittag läuft. Noch alles im Blick?",
                "Quak! Es ist $zeit Uhr – lieber jetzt korrigieren als später stemmen.",
                "Quak! Pläne prüfen kostet weniger als Wände versetzen.",
                "Quak! Wenn’s auf Anhieb passt, hat jemand heimlich gerechnet.",
                "Quak! Ich halte den Überblick. Du die Schrauben."
            )
            else -> optionen += listOf(
                "Guten Abend! Quak! Alles erledigt?",
                "Feierabend bald? Quak! Noch ein paar Schrauben bis zum Wochenende.",
                "Quak! Es ist $zeit Uhr – letzter Baustellencheck?",
                "Quak! Das sieht nach einem Problem für das zukünftige Ich aus.",
                "Quak! Noch schnell speichern, dann Ruhe."
            )
        }

        if (wochentag == Calendar.MONDAY) {
            optionen += "Montage sind wie Baustellen: Man muss einfach anfangen."
        }
        if (wochentag == Calendar.FRIDAY) {
            optionen += "Noch ein paar Schrauben bis zum Wochenende."
        }
        if (monat == Calendar.DECEMBER || monat == Calendar.JANUARY || monat == Calendar.FEBRUARY) {
            optionen += "Zu kalt zum Bauen? Nicht zu kalt zum Planen."
        }
        if (monat == Calendar.JUNE || monat == Calendar.JULY || monat == Calendar.AUGUST) {
            optionen += "Schatten ist heute ein Premium-Baustoff."
        }

        optionen += listOf(
            "Geheime Entenregel: Wenn keiner meckert, läuft’s gut.",
            "Fun Fact: 0 % aller Enten lesen Bauvorschriften.",
            "Heute fühle ich mich besonders quakifiziert.",
            "Diese Meldung wurde von einer zertifizierten Baustellen-Ente genehmigt.",
            "Brotkrumenbudget überschritten. Bau läuft weiter.",
            "Wenn du das liest, machst du gerade eine Pause. Gute Wahl.",
            "Ich habe den Plan geprüft. Er enthält Linien.",
            "Ich würde helfen, aber ich bin nur ein Logo."
        )

        optionen.random()
    }

    LaunchedEffect(zeigeTagesSpruch) {
        if (zeigeTagesSpruch) {
            kotlinx.coroutines.delay((2500L..4000L).random())
            onTagesSpruchFertig()
        }
    }

    LaunchedEffect(zeigeBauEnte) {
        if (zeigeBauEnte) {
            kotlinx.coroutines.delay(3600L)
            zeigeBauEnte = false
        }
    }

    Box(modifier = Modifier.wrapContentSize()) {
        Box(
            modifier = modifier
                .background(CardBackground, RoundedCornerShape(12.dp))
                .clickable {
                    logoTipps++
                    if (logoTipps >= 5) {
                        bauEntenSpruch = sprueche[kotlin.random.Random.nextInt(sprueche.size)]
                        zeigeBauEnte = true
                        logoTipps = 0
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (entenBildId != 0) {
                Image(
                    painter = painterResource(id = entenBildId),
                    contentDescription = "BauEnte Logo",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("🦆", fontSize = 26.sp)
            }
        }

        if (zeigeBauEnte) {
            androidx.compose.ui.window.Popup(
                alignment = Alignment.TopStart,
                offset = androidx.compose.ui.unit.IntOffset(54, 42)
            ) {
                BauEnteSprechblase(
                    text = bauEntenSpruch,
                    modifier = Modifier.widthIn(max = 340.dp)
                )
            }
        } else if (zeigeTagesSpruch) {
            androidx.compose.ui.window.Popup(
                alignment = Alignment.TopStart,
                offset = androidx.compose.ui.unit.IntOffset(54, 42)
            ) {
                BauEnteSprechblase(
                    text = tagesSpruch,
                    modifier = Modifier.widthIn(max = 340.dp)
                )
            }
        }
    }
}
