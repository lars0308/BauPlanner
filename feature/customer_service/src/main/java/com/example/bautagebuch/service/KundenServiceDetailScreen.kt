package com.example.bautagebuch.service

import com.example.bautagebuch.*
import com.example.bautagebuch.ui.common.*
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
fun KundenDetailSeite(

    modifier: Modifier,
    kunde: Kunde,
    projekte: List<BauProjekt>,
    tagebuchMappen: MutableMap<String, List<TagebuchEintrag>>,
    materialMappen: MutableMap<String, List<MaterialEintrag>>,
    aktuellerTab: String,
    statusFilter: String?,
    sucheAktiv: Boolean,
    suchText: String,
    auswahlModusAktiv: Boolean,
    ausgewaehlteProjekte: MutableList<String>,
    onTab: (String) -> Unit,
    onSuchText: (String) -> Unit,
    onSucheSchliessen: () -> Unit,
    onStatusFilter: (String?) -> Unit,
    onProjektClick: (BauProjekt) -> Unit,
    onProjektLongClick: (BauProjekt) -> Unit = {},
    onWartungEdit: (BauProjekt) -> Unit = {},
    onWartungDelete: (BauProjekt) -> Unit = {},
    onProjektEdit: (BauProjekt) -> Unit,
    onProjektArchiv: (BauProjekt) -> Unit,
    onProjektDelete: (BauProjekt) -> Unit,
    onErledigt: (BauProjekt) -> Unit,
    onAddProjekt: () -> Unit = {},
    onAddWartung: () -> Unit = {},
    onAddFoto: () -> Unit = {},
    onKundeUpdate: (Kunde) -> Unit,
    onKundeEdit: (Kunde) -> Unit = {},
    onProjektNachweisClick: (BauProjekt) -> Unit = {}
) {
    val context = LocalContext.current
    val fotoListe = sammleKundenFotos(projekte, tagebuchMappen, materialMappen)
    var fotoProjektId by remember { mutableStateOf<String?>(null) }
    var kundenKameraUri by remember { mutableStateOf<Uri?>(null) }

    fun kundenFotoSpeichern(projektId: String?, uri: Uri?) {
        if (uri != null && projektId != null) {
            val alterStand = tagebuchMappen[projektId].orEmpty()
            tagebuchMappen[projektId] = alterStand + TagebuchEintrag(
                id = System.currentTimeMillis().toString(),
                datum = heutigesDatum(),
                text = "Foto hinzugefügt",
                hatBild = true,
                fotoUri = uri.toString(),
                fotoOrdner = "Dokumentation"
            )
            Toast.makeText(context, "Foto hinzugefügt", Toast.LENGTH_SHORT).show()
        }
        fotoProjektId = null
        kundenKameraUri = null
    }

    val kundenFotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        kundenFotoSpeichern(fotoProjektId, uri)
    }

    val kundenKameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { erfolgreich ->
        kundenFotoSpeichern(fotoProjektId, if (erfolgreich) kundenKameraUri else null)
    }

    fun kundenKameraStarten(projekt: BauProjekt) {
        val uri = erstelleKameraBildUri(context)
        if (uri != null) {
            fotoProjektId = projekt.id
            kundenKameraUri = uri
            kundenKameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Kamera konnte nicht vorbereitet werden", Toast.LENGTH_SHORT).show()
        }
    }
    var visitenkarteOffen by remember(kunde.id) { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        Spacer(Modifier.height(10.dp))

        KundenDetailKopfkarteModern(
            kunde = kunde,
            projektAnzahl = projekte.size,
            visitenkarteOffen = visitenkarteOffen,
            onToggleOffen = { visitenkarteOffen = !visitenkarteOffen },
            onKundeUpdate = onKundeUpdate,
            onKundeEdit = onKundeEdit
        )

        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            KompaktTabButton("Projekte", aktuellerTab == "Projekte") { onTab("Projekte") }
            KompaktTabButton("Wartung", aktuellerTab == "Wartung") { onTab("Wartung") }
            KompaktTabButton("Fotos", aktuellerTab == "Fotos") { onTab("Fotos") }
            KompaktTabButton("Historie", aktuellerTab == "Historie") { onTab("Historie") }
        }

        // FIX74: Plus-Button im Kundendetail nicht mehr oben rechts, sondern nur noch unten rechts als FAB.

        Spacer(Modifier.height(10.dp))

        when (aktuellerTab) {
            "Fotos" -> KundenFotosInhalt(
                projekte = projekte,
                fotos = fotoListe,
                onFotoDelete = { foto ->
                    when (foto.quelle) {
                        "tagebuch" -> {
                            val alteListe = tagebuchMappen[foto.projektId].orEmpty()
                            tagebuchMappen[foto.projektId] = alteListe.map {
                                if (it.id == foto.eintragId) it.copy(hatBild = false, fotoUri = "") else it
                            }
                        }
                        "vorher" -> {
                            val alteListe = tagebuchMappen[foto.projektId].orEmpty()
                            tagebuchMappen[foto.projektId] = alteListe.map {
                                if (it.id == foto.eintragId) it.copy(vorherFotoUri = "") else it
                            }
                        }
                        "nachher" -> {
                            val alteListe = tagebuchMappen[foto.projektId].orEmpty()
                            tagebuchMappen[foto.projektId] = alteListe.map {
                                if (it.id == foto.eintragId) it.copy(nachherFotoUri = "") else it
                            }
                        }
                        "material" -> {
                            val alteListe = materialMappen[foto.projektId].orEmpty()
                            materialMappen[foto.projektId] = alteListe.map {
                                if (it.id == foto.eintragId) it.copy(hatBild = false, fotoUri = "") else it
                            }
                        }
                    }
                    Toast.makeText(context, "Foto entfernt", Toast.LENGTH_SHORT).show()
                }
            )
            "Historie" -> KundenHistorieInhalt(projekte, tagebuchMappen, materialMappen)
            "Wartung" -> KundenWartungNacharbeitInhalt(
                projekte = projekte.filter { it.wiedervorlageAktiv || it.istServiceProjekt || it.status == "Nacharbeit" || it.status == "Wartung" },
                auswahlModusAktiv = auswahlModusAktiv,
                ausgewaehlteProjekte = ausgewaehlteProjekte,
                onProjektClick = onProjektClick,
                onProjektLongClick = onProjektLongClick,
                onWartungEdit = onWartungEdit,
                onWartungDelete = onWartungDelete
            )
            else -> {
                val sichtbareProjekte = projekte
                    .filter { statusFilter == null || (statusFilter == "Archiviert" && it.istArchiviert) || (statusFilter == "Abgeschlossen" && (it.status == "Abgeschlossen" || it.istArchiviert || it.istErledigt)) || it.status == statusFilter }
                    .filter {
                        suchText.isBlank() ||
                                it.name.contains(suchText, true) ||
                                it.standort.contains(suchText, true) ||
                                it.beschreibung.contains(suchText, true)
                    }

                ProjektListeSeite(
                    modifier = Modifier.fillMaxSize(),
                    titel = "Projekte",
                    projekte = sichtbareProjekte,
                    alleProjekte = projekte,
                    statusFilter = statusFilter,
                    sucheAktiv = sucheAktiv,
                    suchText = suchText,
                    auswahlModusAktiv = auswahlModusAktiv,
                    ausgewaehlteProjekte = ausgewaehlteProjekte,
                    onSuchText = onSuchText,
                    onSucheSchliessen = onSucheSchliessen,
                    onStatusFilter = onStatusFilter,
                    onAuswahlStart = { projekt ->
                        onProjektEdit(projekt)
                    },
                    zeigeStatusFilter = true,
                    onProjektClick = onProjektClick,
                    onProjektEdit = onProjektEdit,
                    onProjektArchiv = onProjektArchiv,
                    onProjektDelete = onProjektDelete,
                    onVerknuepfungEdit = onWartungEdit,
                    onVerknuepfungDelete = onWartungDelete,
                    onErledigt = onErledigt,
                    onProjektNachweisClick = onProjektNachweisClick
                )
            }
        }
    }
}


