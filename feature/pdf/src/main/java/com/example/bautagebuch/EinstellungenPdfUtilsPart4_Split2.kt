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

private fun pdfMoney(v: Double) = String.format(java.util.Locale.GERMANY, "%.2f €", v)
private fun pdfOneLine(t: String, fallback: String = "-") = t.replace("\n", " ").trim().ifBlank { fallback }

private fun drawPdfFit(canvas: android.graphics.Canvas, text: String, x: Float, y: Float, paint: Paint, maxWidth: Float, fallback: String = "-") {
    val clean = pdfOneLine(text, fallback)
    val p = Paint(paint)
    while (p.measureText(clean) > maxWidth && p.textSize > 7f) p.textSize -= 0.5f
    if (p.measureText(clean) <= maxWidth) canvas.drawText(clean, x, y, p) else {
        var cut = clean
        while (cut.length > 3 && p.measureText("$cut…") > maxWidth) cut = cut.dropLast(1)
        canvas.drawText("$cut…", x, y, p)
    }
}

private fun drawPdfWrapped(canvas: android.graphics.Canvas, text: String, x: Float, startY: Float, maxWidth: Float, paint: Paint, lineHeight: Float = 15f, maxLines: Int = 7): Float {
    val words = pdfOneLine(text, "Keine Beschreibung eingetragen.").split(" ")
    var line = ""
    var y = startY
    var count = 0
    for (word in words) {
        val test = if (line.isBlank()) word else "$line $word"
        if (paint.measureText(test) > maxWidth && line.isNotBlank()) {
            canvas.drawText(line, x, y, paint)
            y += lineHeight
            count++
            line = word
            if (count >= maxLines - 1) break
        } else line = test
    }
    if (line.isNotBlank() && count < maxLines) canvas.drawText(line, x, y, paint)
    return y + lineHeight
}

private fun drawPdfSectionTitle(canvas: android.graphics.Canvas, title: String, y: Float, hPaint: Paint, linePaint: Paint) {
    canvas.drawText(title, 40f, y, hPaint)
    canvas.drawLine(40f, y + 8f, 555f, y + 8f, linePaint)
}

private fun drawPdfLabelValue(canvas: android.graphics.Canvas, label: String, value: String, x: Float, y: Float, width: Float, smallPaint: Paint, textPaint: Paint) {
    canvas.drawText(label, x, y, smallPaint)
    drawPdfFit(canvas, value, x, y + 15f, textPaint, width)
}

private fun drawPdfCard(canvas: android.graphics.Canvas, left: Float, top: Float, right: Float, bottom: Float, vorlage: String, fill: Paint, borderPaint: Paint) {
    val r = if (vorlage == "Klassisch") 4f else 12f
    canvas.drawRoundRect(left, top, right, bottom, r, r, fill)
    canvas.drawRoundRect(left, top, right, bottom, r, r, borderPaint)
}

fun erstelleLeistungsnachweisPdf(
    context: Context,
    projekt: BauProjekt,
    kunde: String,
    email: String,
    telefon: String,
    objektAdresse: String,
    rechnungsAdresse: String,
    beschreibung: String,
    datum: String,
    stunden: String,
    gesamt: Double,
    preiseAusblenden: Boolean,
    unterschriftBitmap: Bitmap?,
    settings: PdfSettings,
    materialien: List<MaterialEintrag> = emptyList(),
    istFestpreis: Boolean = true,
    materialImPdfAnzeigen: Boolean = true,
    nurInterneDatei: Boolean = false
): Uri {
    val pdfDocument = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = pdfDocument.startPage(pageInfo)
    val canvas = page.canvas

    val vorlage = settings.pdfVorlage.ifBlank { "Modern" }.trim()
    val orange = android.graphics.Color.rgb(255, 106, 0)
    val black = android.graphics.Color.rgb(26, 26, 26)
    val gray = android.graphics.Color.rgb(92, 96, 105)
    val lightGray = android.graphics.Color.rgb(226, 226, 226)
    val softOrange = android.graphics.Color.rgb(255, 244, 235)
    val pageBg = android.graphics.Color.WHITE

    canvas.drawColor(pageBg)

    val titlePaint = Paint().apply { color = black; textSize = if (vorlage == "Kompakt") 20f else 24f; isFakeBoldText = true; isAntiAlias = true }
    val hPaint = Paint().apply { color = black; textSize = 14f; isFakeBoldText = true; isAntiAlias = true }
    val textPaint = Paint().apply { color = black; textSize = 11f; isAntiAlias = true }
    val smallPaint = Paint().apply { color = gray; textSize = 9.4f; isAntiAlias = true }
    val orangePaint = Paint().apply { color = orange; textSize = 11.5f; isFakeBoldText = true; isAntiAlias = true }
    val sumPaint = Paint().apply { color = orange; textSize = 20f; isFakeBoldText = true; isAntiAlias = true }
    val linePaint = Paint().apply { color = lightGray; strokeWidth = 1.1f; isAntiAlias = true }
    val cardPaint = Paint().apply { color = android.graphics.Color.rgb(250, 250, 250); style = Paint.Style.FILL; isAntiAlias = true }
    val softPaint = Paint().apply { color = softOrange; style = Paint.Style.FILL; isAntiAlias = true }
    val borderPaint = Paint().apply { color = lightGray; style = Paint.Style.STROKE; strokeWidth = 1.1f; isAntiAlias = true }

    // Header
    if (vorlage == "Modern") canvas.drawRoundRect(32f, 20f, 563f, 92f, 16f, 16f, softPaint)
    if (settings.logoUri.isNotBlank()) {
        try {
            context.contentResolver.openInputStream(Uri.parse(settings.logoUri))?.use {
                val logoBitmap = BitmapFactory.decodeStream(it)
                if (logoBitmap != null) canvas.drawBitmap(logoBitmap, null, android.graphics.RectF(44f, 30f, 84f, 70f), null)
            }
        } catch (_: Exception) {}
    }
    val titleX = if (settings.logoUri.isBlank()) 42f else 96f
    val pdfTitel = settings.pdfTitel.ifBlank { "Leistungsnachweis" }
    val pdfUntertitel = settings.pdfUntertitel.ifBlank { "Baustellen-Dokumentation und Abnahme" }
    canvas.drawText(pdfTitel, titleX, 50f, titlePaint)
    drawPdfFit(canvas, pdfUntertitel, titleX, 68f, smallPaint, 285f, "")
    drawPdfFit(canvas, settings.firmenName.ifBlank { "BauPlanner" }, 385f, 50f, orangePaint, 160f, "")
    if (settings.firmenAdresse.isNotBlank()) drawPdfFit(canvas, settings.firmenAdresse, 385f, 66f, smallPaint, 160f, "")

    var y = 118f

    // Projekt und Kunde nebeneinander
    drawPdfCard(canvas, 40f, y, 555f, y + 105f, vorlage, cardPaint, borderPaint)
    canvas.drawText(settings.pdfFeldProjekt.ifBlank { "Projekt" }, 56f, y + 24f, hPaint)
    canvas.drawText(settings.pdfFeldKunde.ifBlank { "Kundendaten" }, 315f, y + 24f, hPaint)
    drawPdfLabelValue(canvas, "Projektname", projekt.name, 56f, y + 45f, 215f, smallPaint, textPaint)
    drawPdfLabelValue(canvas, "Objektadresse", objektAdresse.ifBlank { projekt.standort }, 56f, y + 75f, 215f, smallPaint, textPaint)
    drawPdfLabelValue(canvas, "Kunde", kunde, 315f, y + 45f, 190f, smallPaint, textPaint)
    drawPdfLabelValue(canvas, "Telefon", telefon, 315f, y + 75f, 95f, smallPaint, textPaint)
    drawPdfLabelValue(canvas, "Datum", datum.ifBlank { "Nicht angegeben" }, 440f, y + 75f, 90f, smallPaint, textPaint)
    y += 135f

    // Beschreibung
    drawPdfSectionTitle(canvas, settings.pdfFeldBeschreibung.ifBlank { "Beschreibung der ausgeführten Arbeiten" }, y, hPaint, linePaint)
    y += 24f
    drawPdfCard(canvas, 40f, y, 555f, y + 92f, vorlage, cardPaint, borderPaint)
    val afterDesc = drawPdfWrapped(canvas, beschreibung, 56f, y + 26f, 480f, textPaint, 15f, 5)
    y = maxOf(y + 112f, afterDesc + 16f)

    // Abrechnung sauber ohne doppelten Betrag
    drawPdfSectionTitle(canvas, settings.pdfFeldAbrechnung.ifBlank { "Abrechnung" }, y, hPaint, linePaint)
    y += 24f
    drawPdfCard(canvas, 40f, y, 555f, y + 78f, vorlage, if (preiseAusblenden) cardPaint else softPaint, borderPaint)
    val std = stunden.replace(",", ".").toDoubleOrNull() ?: 0.0
    val preisLabel = if (settings.kleinunternehmer) "Betrag netto" else "Betrag"
    drawPdfLabelValue(canvas, "Abrechnungsart", if (istFestpreis) "Festpreis" else "Nach Aufwand", 56f, y + 24f, 130f, smallPaint, textPaint)
    drawPdfLabelValue(canvas, "Arbeitszeit", if (std <= 0.0) "nicht angegeben" else "$stunden Stunden", 200f, y + 24f, 120f, smallPaint, textPaint)
    if (!preiseAusblenden) {
        canvas.drawText(preisLabel, 380f, y + 24f, smallPaint)
        canvas.drawText(pdfMoney(gesamt), 380f, y + 50f, sumPaint)
    } else {
        drawPdfLabelValue(canvas, "Betrag", "ausgeblendet", 380f, y + 24f, 120f, smallPaint, textPaint)
    }
    if (settings.kleinunternehmer && !preiseAusblenden) drawPdfFit(canvas, settings.kleinunternehmerText, 56f, y + 67f, smallPaint, 475f, "")
    y += 102f

    // Material optional
    if (materialImPdfAnzeigen && materialien.isNotEmpty()) {
        drawPdfSectionTitle(canvas, settings.pdfFeldMaterial.ifBlank { "Material" }, y, hPaint, linePaint)
        y += 24f
        val boxH = (42 + minOf(materialien.size, 6) * 18).toFloat().coerceAtMost(145f)
        drawPdfCard(canvas, 40f, y, 555f, y + boxH, vorlage, cardPaint, borderPaint)
        canvas.drawText("Material", 56f, y + 22f, smallPaint)
        canvas.drawText("Menge", 395f, y + 22f, smallPaint)
        var my = y + 44f
        materialien.take(6).forEach { m ->
            drawPdfFit(canvas, m.name, 56f, my, textPaint, 300f)
            drawPdfFit(canvas, "${m.menge} ${m.einheit.ifBlank { "Stk" }}", 395f, my, textPaint, 100f)
            my += 18f
        }
        if (materialien.size > 6) canvas.drawText("+ ${materialien.size - 6} weitere Positionen", 56f, my, smallPaint)
        y += boxH + 24f
    }

    // Unterschrift möglichst unten, aber nicht abgeschnitten
    y = minOf(y, 610f)
    drawPdfSectionTitle(canvas, settings.pdfFeldUnterschrift.ifBlank { "Abnahme / Unterschrift" }, y, hPaint, linePaint)
    y += 24f
    drawPdfCard(canvas, 40f, y, 555f, y + 110f, vorlage, cardPaint, borderPaint)
    canvas.drawText("Unterschrift Kunde / Mieter", 56f, y + 23f, smallPaint)
    val sigLinePaint = Paint().apply { color = android.graphics.Color.rgb(120, 120, 120); strokeWidth = 1.4f; isAntiAlias = true }
    if (unterschriftBitmap != null) {
        val target = android.graphics.RectF(65f, y + 34f, 355f, y + 84f)
        canvas.drawBitmap(unterschriftBitmap, null, target, null)
    }
    canvas.drawLine(70f, y + 84f, 360f, y + 84f, sigLinePaint)
    canvas.drawText("Unterschrift", 70f, y + 101f, smallPaint)
    canvas.drawText("Datum: ${datum.ifBlank { "____________" }}", 390f, y + 101f, smallPaint)

    // Footer
    canvas.drawLine(40f, 762f, 555f, 762f, linePaint)
    var fy = 780f
    drawPdfFit(canvas, settings.fussText.ifBlank { "Vielen Dank." }, 40f, fy, smallPaint, 515f, "")
    fy += 14f
    if (settings.kleinunternehmer) {
        drawPdfFit(canvas, settings.kleinunternehmerText, 40f, fy, smallPaint, 515f, "")
        fy += 14f
    }
    if (settings.pdfZeigeBankdaten) {
        val bankZeile = listOf(settings.bankName, if (settings.iban.isNotBlank()) "IBAN: ${settings.iban}" else "", if (settings.bic.isNotBlank()) "BIC: ${settings.bic}" else "").filter { it.isNotBlank() }.joinToString("   ")
        if (bankZeile.isNotBlank()) { drawPdfFit(canvas, bankZeile, 40f, fy, smallPaint, 515f, ""); fy += 14f }
    }
    if (settings.pdfZeigeFirmenzeile) {
        val firmaZeile = listOf(settings.firmenAdresse, settings.firmenTelefon, settings.firmenEmail).filter { it.isNotBlank() }.joinToString("   ")
        if (firmaZeile.isNotBlank()) drawPdfFit(canvas, firmaZeile, 40f, fy, smallPaint, 515f, "")
    }
    pdfDocument.finishPage(page)

    val fileName = "Leistungsnachweis_${projekt.name.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/BauPlaner")
        }
    }

    val resolver = context.contentResolver
    return try {
        if (nurInterneDatei) {
            val pdfOrdner = File(context.cacheDir, "bauplanner_pdfs").apply { mkdirs() }
            val pdfDatei = File(pdfOrdner, fileName)
            pdfDatei.outputStream().use { output -> pdfDocument.writeTo(output) }
            pdfDocument.close()
            return Uri.fromFile(pdfDatei)
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && settings.speicherOrdnerUri.isBlank()) {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val bauPlannerDir = File(downloadsDir, "BauPlaner").apply { mkdirs() }
            val pdfDatei = File(bauPlannerDir, fileName)
            pdfDatei.outputStream().use { output -> pdfDocument.writeTo(output) }
            pdfDocument.close()
            return Uri.fromFile(pdfDatei)
        }

        val uri: Uri = if (settings.speicherOrdnerUri.isNotBlank()) {
            try {
                DocumentsContract.createDocument(
                    resolver,
                    Uri.parse(settings.speicherOrdnerUri),
                    "application/pdf",
                    fileName
                ) ?: throw IllegalStateException("PDF konnte im ausgewählten Ordner nicht erstellt werden")
            } catch (_: Throwable) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    resolver.insert(MediaStore.Files.getContentUri("external"), values)
                        ?: throw IllegalStateException("PDF konnte nicht erstellt werden")
                } else {
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    val bauPlannerDir = File(downloadsDir, "BauPlaner").apply { mkdirs() }
                    val pdfDatei = File(bauPlannerDir, fileName)
                    pdfDatei.outputStream().use { output -> pdfDocument.writeTo(output) }
                    pdfDocument.close()
                    return Uri.fromFile(pdfDatei)
                }
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                resolver.insert(MediaStore.Files.getContentUri("external"), values)
                    ?: throw IllegalStateException("PDF konnte nicht erstellt werden")
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val bauPlannerDir = File(downloadsDir, "BauPlaner").apply { mkdirs() }
                val pdfDatei = File(bauPlannerDir, fileName)
                pdfDatei.outputStream().use { output -> pdfDocument.writeTo(output) }
                pdfDocument.close()
                return Uri.fromFile(pdfDatei)
            }
        }

        resolver.openOutputStream(uri)?.use { output -> pdfDocument.writeTo(output) }
            ?: throw IllegalStateException("PDF-Ausgabe konnte nicht geöffnet werden")
        pdfDocument.close()
        uri
    } catch (e: Throwable) {
        try { pdfDocument.close() } catch (_: Exception) {}
        throw e
    }
}


fun renderPdfErsteSeite(context: Context, uri: Uri): Bitmap? {
    var pfd: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null
    var page: PdfRenderer.Page? = null

    return try {
        pfd = if (uri.scheme == "file") {
            val pfad = uri.path ?: return null
            ParcelFileDescriptor.open(File(pfad), ParcelFileDescriptor.MODE_READ_ONLY)
        } else {
            context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        }
        renderer = PdfRenderer(pfd)
        if (renderer.pageCount <= 0) return null

        page = renderer.openPage(0)
        val maxBreite = 900
        val faktor = (maxBreite.toFloat() / page.width.toFloat()).coerceAtMost(1.5f).coerceAtLeast(0.5f)
        val zielBreite = (page.width * faktor).toInt().coerceAtLeast(1)
        val zielHoehe = (page.height * faktor).toInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(zielBreite, zielHoehe, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bitmap
    } catch (_: Throwable) {
        null
    } finally {
        try { page?.close() } catch (_: Exception) {}
        try { renderer?.close() } catch (_: Exception) {}
        try { pfd?.close() } catch (_: Exception) {}
    }
}
