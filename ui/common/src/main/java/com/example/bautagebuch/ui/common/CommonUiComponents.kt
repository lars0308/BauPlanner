package com.example.bautagebuch.ui.common

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.bautagebuch.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

// Aufgeteilt aus CommonUiComponents.kt – Teil 1 von 3. Funktional unverändert.

@Composable
fun BpAufklappChevron(offen: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(34.dp).clip(CircleShape).background(if (offen) PrimaryOrange.copy(alpha = 0.14f) else BauSoftOrange).border(1.dp, PrimaryOrange.copy(alpha = if (offen) 0.40f else 0.22f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(15.dp)) {
            val stroke = 2.4.dp.toPx()
            val w = size.width; val h = size.height
            if (offen) {
                drawLine(color = PrimaryOrange, start = Offset(w * 0.18f, h * 0.62f), end = Offset(w * 0.50f, h * 0.34f), strokeWidth = stroke)
                drawLine(color = PrimaryOrange, start = Offset(w * 0.50f, h * 0.34f), end = Offset(w * 0.82f, h * 0.62f), strokeWidth = stroke)
            } else {
                drawLine(color = PrimaryOrange, start = Offset(w * 0.18f, h * 0.38f), end = Offset(w * 0.50f, h * 0.66f), strokeWidth = stroke)
                drawLine(color = PrimaryOrange, start = Offset(w * 0.50f, h * 0.66f), end = Offset(w * 0.82f, h * 0.38f), strokeWidth = stroke)
            }
        }
    }
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CardBackground), border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(CardBorder)), shape = RoundedCornerShape(12.dp)) { Column(modifier = Modifier.padding(16.dp), content = content) }
}

@Composable
fun NachweisAufklappKarte(titel: String, kurzText: String, icon: String, offen: Boolean, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    InfoCard(modifier = Modifier.fillMaxWidth().clickable { onToggle() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = PrimaryOrange, fontSize = 20.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(titel, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                if (kurzText.isNotBlank()) Text(kurzText, color = TextGray, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            BpAufklappChevron(offen)
        }
        if (offen) { Spacer(Modifier.height(14.dp)); HorizontalDivider(color = CardBorder); Spacer(Modifier.height(14.dp)); content() }
    }
}

@Composable
fun DarkTextField(value: String, onValueChange: (String) -> Unit, label: String, numpad: Boolean = false, minHeight: Dp = 52.dp, modifier: Modifier = Modifier, pflicht: Boolean = false) {
    val pflichtFehlt = pflicht && value.isBlank()
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        label = { Row(verticalAlignment = Alignment.CenterVertically) { Text(label, color = TextGray); if (pflicht) { Spacer(Modifier.width(3.dp)); Text("*", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 11.sp) } } },
        singleLine = minHeight <= 52.dp, maxLines = if (minHeight <= 52.dp) 1 else 4,
        keyboardOptions = KeyboardOptions(keyboardType = if (numpad) KeyboardType.Number else KeyboardType.Text),
        isError = pflichtFehlt,
        supportingText = { if (pflichtFehlt) Text("Pflichtfeld ausfüllen", color = PrimaryOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
        modifier = modifier.fillMaxWidth().heightIn(min = minHeight),
        colors = TextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, cursorColor = PrimaryOrange, focusedIndicatorColor = if (pflichtFehlt) PrimaryOrange else CardBorder, unfocusedIndicatorColor = if (pflichtFehlt) PrimaryOrange else CardBorder, errorIndicatorColor = PrimaryOrange, errorLabelColor = PrimaryOrange, errorCursorColor = PrimaryOrange),
        shape = RoundedCornerShape(9.dp)
    )
}

@Composable
fun AuswahlButton(text: String, aktiv: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = if (aktiv) PrimaryOrange else CardBackground, contentColor = TextWhite), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)) { Text(text = text, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
fun KompaktTabButton(text: String, aktiv: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.widthIn(min = 92.dp).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = if (aktiv) PrimaryOrange else CardBackground, contentColor = TextWhite), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) { Text(text, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
fun PflichtText(text: String, color: Color = PrimaryOrange, fontWeight: FontWeight = FontWeight.Bold, fontSize: androidx.compose.ui.unit.TextUnit = 12.sp) {
    Row(verticalAlignment = Alignment.CenterVertically) { Text(text, color = color, fontWeight = fontWeight, fontSize = fontSize); Spacer(Modifier.width(3.dp)); Text("*", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
}

fun erstelleKameraBildUri(context: Context): Uri? {
    return try {
        val bilderOrdner = File(context.filesDir, "bauplanner_fotos").apply { mkdirs() }
        val bildDatei = File(bilderOrdner, "foto_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", bildDatei)
    } catch (_: Exception) { null }
}

@Composable
fun ZuschneidbaresBildAusUri(uriString: String, modifier: Modifier = Modifier, rund: Boolean = true, scale: Float = 1f, offsetX: Float = 0f, offsetY: Float = 0f, platzhalter: String = "Logo") {
    val context = LocalContext.current
    val bitmap = remember(uriString) { try { if (uriString.isNotBlank()) context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input -> BitmapFactory.decodeStream(input) } else null } catch (_: Exception) { null } }
    val form = if (rund) CircleShape else RoundedCornerShape(12.dp)
    Box(modifier = modifier.clip(form).background(PrimaryOrange.copy(alpha = 0.12f), form), contentAlignment = Alignment.Center) {
        if (bitmap != null) { Image(bitmap = bitmap.asImageBitmap(), contentDescription = platzhalter, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = offsetX; translationY = offsetY }, contentScale = ContentScale.Crop) } else { Text(platzhalter, color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
    }
}

@Composable
fun BildAusrichtungRegler(scale: Float, offsetX: Float, offsetY: Float, onScale: (Float) -> Unit, onOffsetX: (Float) -> Unit, onOffsetY: (Float) -> Unit) {
    Text("Bild ausrichten", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    Spacer(Modifier.height(6.dp))
    Text("Zoom", color = TextGray, fontSize = 12.sp)
    Slider(value = scale.coerceIn(0.70f, 2.4f), onValueChange = onScale, valueRange = 0.70f..2.4f)
    Text("Links / Rechts", color = TextGray, fontSize = 12.sp)
    Slider(value = offsetX.coerceIn(-80f, 80f), onValueChange = onOffsetX, valueRange = -80f..80f)
    Text("Hoch / Runter", color = TextGray, fontSize = 12.sp)
    Slider(value = offsetY.coerceIn(-80f, 80f), onValueChange = onOffsetY, valueRange = -80f..80f)
}

@Composable
fun ProjektLogoEditor(logoUri: String, onLogoUri: (String) -> Unit, logoScale: Float, onLogoScale: (Float) -> Unit, logoOffsetX: Float, onLogoOffsetX: (Float) -> Unit, logoOffsetY: Float, onLogoOffsetY: (Float) -> Unit) {
    val context = LocalContext.current
    var kameraUri by remember { mutableStateOf<Uri?>(null) }
    val galerieLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? -> if (uri != null) { try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
        onLogoUri(uri.toString()); onLogoScale(1f); onLogoOffsetX(0f); onLogoOffsetY(0f) } }
    val kameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { erfolgreich -> if (erfolgreich && kameraUri != null) { onLogoUri(kameraUri.toString()); onLogoScale(1f); onLogoOffsetX(0f); onLogoOffsetY(0f) }; kameraUri = null }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Projektlogo / Bild", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        if (logoUri.isNotBlank()) {
            ZuschneidbaresBildAusUri(logoUri, Modifier.size(120.dp), rund = false, scale = logoScale, offsetX = logoOffsetX, offsetY = logoOffsetY, platzhalter = "Logo")
            BildAusrichtungRegler(logoScale, logoOffsetX, logoOffsetY, onLogoScale, onLogoOffsetX, onLogoOffsetY)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { val uri = erstelleKameraBildUri(context); if (uri != null) { kameraUri = uri; kameraLauncher.launch(uri) } }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange), shape = RoundedCornerShape(10.dp)) { Text("Kamera", fontSize = 12.sp) }
            OutlinedButton(onClick = { galerieLauncher.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f), border = BorderStroke(1.dp, PrimaryOrange), colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange), shape = RoundedCornerShape(10.dp)) { Text("Galerie", fontSize = 12.sp) }
        }
        if (logoUri.isNotBlank()) { TextButton(onClick = { onLogoUri("") }, modifier = Modifier.fillMaxWidth()) { Text("Logo entfernen", color = Color.Red, fontSize = 12.sp) } }
    }
}

@Composable
fun StatusBadge(status: String) {
    val color = when (status) { "In Arbeit", "Nacharbeit" -> PrimaryOrange; "Geplant" -> PlannedBlue; else -> SuccessGreen }
    Row(modifier = Modifier.background(color.copy(alpha = 0.10f), shape = RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(6.dp).background(color, CircleShape)); Spacer(Modifier.width(4.dp)); Text(text = status, color = color, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

fun starteNavigation(context: Context, adresse: String) { if (adresse.isBlank()) return; try { val uri = Uri.parse("geo:0,0?q=${Uri.encode(adresse)}"); val intent = Intent(Intent.ACTION_VIEW, uri); context.startActivity(intent) } catch (_: Exception) { Toast.makeText(context, "Navigation konnte nicht geöffnet werden", Toast.LENGTH_SHORT).show() } }
fun starteAnruf(context: Context, telefon: String) { if (telefon.isBlank()) return; try { val intent = Intent(Intent.ACTION_DIAL).apply { data = Uri.parse("tel:${telefon.trim()}") }; context.startActivity(intent) } catch (_: Exception) { Toast.makeText(context, "Telefon-App konnte nicht geöffnet werden", Toast.LENGTH_SHORT).show() } }
fun starteEmail(context: Context, email: String) { if (email.isBlank()) return; try { val intent = Intent(Intent.ACTION_SENDTO).apply { data = Uri.parse("mailto:${email.trim()}") }; context.startActivity(intent) } catch (_: Exception) { Toast.makeText(context, "E-Mail-App konnte nicht geöffnet werden", Toast.LENGTH_SHORT).show() } }

@Composable
fun FotoVorschau(uriString: String, modifier: Modifier = Modifier, onFotoAktion: (() -> Unit)? = null) {
    val context = LocalContext.current
    var vollbild by remember(uriString) { mutableStateOf(false) }
    var webBitmap by remember(uriString) { mutableStateOf<android.graphics.Bitmap?>(null) }
    val istWebBild = uriString.startsWith("http://") || uriString.startsWith("https://")
    val lokalesBitmap = remember(uriString) {
        if (istWebBild) null else try {
            context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input -> BitmapFactory.decodeStream(input) }
        } catch (_: Exception) { null }
    }

    LaunchedEffect(uriString) {
        webBitmap = null
        if (istWebBild && uriString.isNotBlank()) {
            webBitmap = withContext(Dispatchers.IO) {
                try { URL(uriString).openStream().use { BitmapFactory.decodeStream(it) } } catch (_: Exception) { null }
            }
        }
    }

    val bitmap = if (istWebBild) webBitmap else lokalesBitmap
    if (vollbild && bitmap != null) { AlertDialog(onDismissRequest = { vollbild = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false), modifier = Modifier.fillMaxSize(), containerColor = Color.Black.copy(alpha = 0.9f), text = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Vollbild", modifier = Modifier.fillMaxSize().clickable { vollbild = false }, contentScale = ContentScale.Fit) } }, confirmButton = {}) }
    val klickModifier = modifier.background(Color.DarkGray, RoundedCornerShape(8.dp)).combinedClickable(onClick = { if (bitmap != null) vollbild = true }, onLongClick = { onFotoAktion?.invoke() })
    if (bitmap != null) { Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Foto", modifier = klickModifier, contentScale = ContentScale.Crop) } else { Box(klickModifier, contentAlignment = Alignment.Center) { Text(if (istWebBild) "Lädt..." else "Bildfehler", color = Color.White, fontSize = 10.sp) } }
}

@Composable
fun KundenLogoAnzeige(kunde: Kunde, modifier: Modifier = Modifier.size(42.dp), rund: Boolean = true) {
    if (kunde.kundenLogoUri.isNotBlank()) { ZuschneidbaresBildAusUri(uriString = kunde.kundenLogoUri, modifier = modifier, rund = rund, scale = kunde.logoScale, offsetX = kunde.logoOffsetX, offsetY = kunde.logoOffsetY, platzhalter = "Logo") } else {
        val form = if (rund) CircleShape else RoundedCornerShape(12.dp)
        Box(modifier = modifier.clip(form).background(PrimaryOrange.copy(alpha = 0.18f), form), contentAlignment = Alignment.Center) { Text(kunde.name.take(1).uppercase(), color = PrimaryOrange, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun InfoText(label: String, value: String) { if (value.isNotBlank()) { Text(label, color = PrimaryOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold); Text(value, color = TextGray, fontSize = 13.sp); Spacer(Modifier.height(6.dp)) } }

@Composable
fun KontaktZeile(icon: String, label: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().background(PrimaryOrange.copy(alpha = 0.08f), RoundedCornerShape(10.dp)).border(1.dp, PrimaryOrange.copy(alpha = 0.45f), RoundedCornerShape(10.dp)).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 14.sp); Spacer(Modifier.width(10.dp)); Text(label, color = PrimaryOrange, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text("Öffnen", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun InfoZusammenfassung(label: String, wert: String, orange: Boolean = false, big: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextWhite, fontSize = if (big) 16.sp else 14.sp, fontWeight = if (big) FontWeight.Bold else FontWeight.Normal)
        Text(wert, color = if (orange) PrimaryOrange else TextWhite, fontSize = if (big) 22.sp else 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DashboardBox(zahl: Int, label: String, background: Color, textColor: Color, aktiv: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Card(modifier = modifier.fillMaxWidth().height(60.dp).clickable { onClick() }, colors = CardDefaults.cardColors(containerColor = if (aktiv) PrimaryOrange.copy(alpha = 0.35f) else background), shape = RoundedCornerShape(10.dp)) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text("$zahl", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp); Spacer(Modifier.height(2.dp)); Text(label, color = textColor, fontSize = 12.sp) }
    }
}

@Composable
fun EigenesFeldAnzeige(feld: EigenesFeld) {
    val context = LocalContext.current
    val icon = when (feld.typ) { "Telefon" -> "☎"; "E-Mail" -> "✉"; "Adresse" -> "📍"; else -> "•" }
    Text(feld.titel, color = PrimaryOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    if (feld.typ == "Telefon") { KontaktZeile(icon, feld.wert) { starteAnruf(context, feld.wert) } }
    else if (feld.typ == "E-Mail") { KontaktZeile(icon, feld.wert) { starteEmail(context, feld.wert) } }
    else if (feld.typ == "Adresse") { KontaktZeile(icon, feld.wert) { starteNavigation(context, feld.wert) } }
    else { Text(feld.wert.ifBlank { "Kein Wert" }, color = TextGray, fontSize = 13.sp) }
    Spacer(Modifier.height(8.dp))
}

@Composable
fun NacharbeitWartungDetailKarte(projekt: BauProjekt, onDismiss: () -> Unit, onBearbeiten: () -> Unit, onLoeschen: () -> Unit) {
    val typ = if (projekt.istServiceProjekt) "Wartung" else "Nacharbeit"
    var offenerDetailBereich by remember(projekt.id) { mutableStateOf("Details") }
    AlertDialog(
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false), onDismissRequest = onDismiss, modifier = Modifier.fillMaxWidth(0.96f), containerColor = CardBackground,
        title = { Column { Text(typ, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 20.sp); Text(projekt.wiedervorlageTitel.ifBlank { projekt.name }, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 20.sp) } },
        text = { LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Projekt: ${projekt.name}", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
            item { Text("${if (projekt.istServiceProjekt) "Nächster Einsatz" else "Termin"}: ${projekt.wiedervorlageDatum.ifBlank { "nicht gesetzt" }}${if (projekt.wiedervorlageUhrzeit.isNotBlank()) " · ${projekt.wiedervorlageUhrzeit} Uhr" else ""}", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            item {
                NachweisAufklappKarte(titel = if (projekt.istServiceProjekt) "Wartungsdetails" else "Nacharbeitsdetails", kurzText = if (projekt.istServiceProjekt) { listOf(if (projekt.wiedervorlageIntervall.isNotBlank()) formatiereWartungsIntervall(projekt.wiedervorlageIntervall) else "", projekt.wiedervorlageProblem).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Keine Details" } } else { projekt.wiedervorlageProblem.ifBlank { "Keine Details" } }, icon = if (projekt.istServiceProjekt) "🔧" else "↳", offen = offenerDetailBereich == "Details", onToggle = { offenerDetailBereich = if (offenerDetailBereich == "Details") "" else "Details" }) {
                    if (projekt.istServiceProjekt) InfoText("Intervall", formatiereWartungsIntervall(projekt.wiedervorlageIntervall))
                    InfoText(if (projekt.istServiceProjekt) "Was wird gewartet / Problem" else "Was ist nachzuarbeiten", projekt.wiedervorlageProblem)
                    InfoText("Seriennummer / Gerätedaten", projekt.wiedervorlageSeriennummer)
                    InfoText("Gegebenheiten", projekt.wiedervorlageStandort.ifBlank { projekt.wiedervorlageGegebenheiten })
                }
            }
            item { NachweisAufklappKarte(titel = "Material", kurzText = projekt.wiedervorlageMaterial.ifBlank { "Kein Material hinterlegt" }, icon = "📦", offen = offenerDetailBereich == "Material", onToggle = { offenerDetailBereich = if (offenerDetailBereich == "Material") "" else "Material" }) { Text(projekt.wiedervorlageMaterial.ifBlank { "Kein Material hinterlegt" }, color = TextGray, fontSize = 13.sp) } }
            item { NachweisAufklappKarte(titel = "Notiz", kurzText = projekt.wiedervorlageNotiz.ifBlank { "Keine Notiz" }, icon = "📝", offen = offenerDetailBereich == "Notiz", onToggle = { offenerDetailBereich = if (offenerDetailBereich == "Notiz") "" else "Notiz" }) { Text(projekt.wiedervorlageNotiz.ifBlank { "Keine Notiz" }, color = TextGray, fontSize = 13.sp); if (projekt.wiedervorlageFotoUri.isNotBlank()) { Spacer(Modifier.height(10.dp)); FotoVorschau(projekt.wiedervorlageFotoUri, Modifier.size(120.dp)) } } }
        } },
        confirmButton = { Button(onClick = onBearbeiten, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)) { Text("Bearbeiten") } },
        dismissButton = { Row { TextButton(onClick = onLoeschen) { Text("Löschen", color = Color.Red) }; TextButton(onClick = onDismiss) { Text("Schließen", color = TextGray) } } }
    )
}


