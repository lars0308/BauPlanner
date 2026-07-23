package com.example.bautagebuch.project

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.bautagebuch.BauProjekt
import com.example.bautagebuch.MaterialEintrag
import com.example.bautagebuch.PdfSettings
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private fun Double.euro(): String = String.format(Locale.GERMANY, "%.2f €", this)
private fun String.zahl(): Double = replace(",", ".").toDoubleOrNull() ?: 0.0

fun projektNachweisOrdner(): File {
    val ordner = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BauPlanner/Nachweise")
    if (!ordner.exists()) ordner.mkdirs()
    return ordner
}

private fun nachweisDateiname(projekt: BauProjekt, datum: String): String {
    val sauber = (projekt.name.ifBlank { "Projekt" })
        .replace(Regex("[^A-Za-z0-9äöüÄÖÜß_-]+"), "_")
        .trim('_')
        .ifBlank { "Projekt" }
    val zeit = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.GERMANY).format(Date())
    val d = datum.replace(".", "-").replace("/", "-").ifBlank { zeit }
    return "Nachweis_${sauber}_${d}_$zeit.pdf"
}

fun erstelleProjektNachweisPdf(
    context: Context,
    projekt: BauProjekt,
    materialien: List<MaterialEintrag>,
    settings: PdfSettings,
    beschreibung: String,
    datum: String,
    kundenName: String,
    kundenEmail: String,
    objektAdresse: String,
    stunden: String,
    stundensatz: String,
    abrechnungPerKm: Boolean,
    kilometer: String,
    kmSatz: String,
    pauschale: String,
    aufschlag: String,
    artIstFestpreis: Boolean,
    unterschrift: Bitmap?,
    preiseAusblenden: Boolean
): File? {
    return try {
        val ordner = projektNachweisOrdner()
        val datei = File(ordner, nachweisDateiname(projekt, datum))

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var y = 48f

        fun text(t: String, x: Float = 44f, size: Float = 11f, bold: Boolean = false) {
            paint.color = Color.rgb(25, 25, 25)
            paint.textSize = size
            paint.isFakeBoldText = bold
            canvas.drawText(t.take(105), x, y, paint)
            y += size + 7f
            paint.isFakeBoldText = false
        }
        fun title(t: String) {
            y += 10f
            paint.color = Color.rgb(255, 90, 0)
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText(t.take(80), 44f, y, paint)
            y += 20f
            paint.isFakeBoldText = false
        }
        fun multiline(t: String, x: Float = 44f, size: Float = 10.5f) {
            val words = t.replace("\n", " \n ").split(" ")
            var line = ""
            for (w in words) {
                if (w == "\n") {
                    text(line, x, size)
                    line = ""
                } else if ((line + " " + w).length > 86) {
                    text(line, x, size)
                    line = w
                } else {
                    line = if (line.isBlank()) w else "$line $w"
                }
            }
            if (line.isNotBlank()) text(line, x, size)
        }

        if (settings.pdfZeigeFirmenzeile) {
            text(settings.firmenName.ifBlank { "BauPlanner" }, 44f, 16f, true)
            listOf(settings.firmenAdresse, settings.firmenTelefon, settings.firmenEmail).filter { it.isNotBlank() }.joinToString(" · ").also { if (it.isNotBlank()) text(it, 44f, 9.5f) }
        }

        y += 10f
        text(settings.pdfTitel.ifBlank { "Leistungsnachweis" }, 44f, 22f, true)
        text(settings.pdfUntertitel.ifBlank { "Baustellen-Dokumentation und Abnahme" }, 44f, 10.5f)

        title(settings.pdfFeldProjekt.ifBlank { "Projekt" })
        text("Projekt: ${projekt.name.ifBlank { "-" }}")
        text("Leistungsdatum: ${datum.ifBlank { "-" }}")
        text("Objekt: ${objektAdresse.ifBlank { projekt.objektAdresse.ifBlank { projekt.standort.ifBlank { "-" } } }}")

        title(settings.pdfFeldKunde.ifBlank { "Kundendaten" })
        text("Kunde: ${kundenName.ifBlank { projekt.kundeName.ifBlank { projekt.ansprechpartner.ifBlank { "-" } } }}")
        if (kundenEmail.isNotBlank()) text("E-Mail: $kundenEmail")

        title(settings.pdfFeldBeschreibung.ifBlank { "Beschreibung der ausgeführten Arbeiten" })
        multiline(beschreibung.ifBlank { projekt.beschreibung.ifBlank { "Keine Beschreibung eingetragen." } })

        title(settings.pdfFeldMaterial.ifBlank { "Material" })
        if (materialien.isEmpty()) {
            text("Kein Material hinterlegt.")
        } else {
            materialien.forEach { m ->
                val basis = "${m.menge} ${m.einheit}  ${m.name}"
                val preis = if (!preiseAusblenden) "  ·  ${(m.preisNetto * m.menge).euro()}" else ""
                text((basis + preis).take(95), 44f, 10f)
            }
        }

        title(settings.pdfFeldAbrechnung.ifBlank { "Abrechnung" })
        val materialKosten = materialien.sumOf { it.preisNetto * it.menge }
        val lohnKosten = stunden.zahl() * stundensatz.zahl()
        val fahrtKosten = if (abrechnungPerKm) kilometer.zahl() * kmSatz.zahl() else pauschale.zahl()
        val zwischensumme = materialKosten + lohnKosten + fahrtKosten
        val gesamt = if (artIstFestpreis) zwischensumme + zwischensumme * (aufschlag.zahl() / 100.0) else zwischensumme
        if (preiseAusblenden) {
            text("Preise wurden in diesem Nachweis ausgeblendet.")
            if (stunden.isNotBlank()) text("Arbeitszeit: $stunden Std.")
        } else {
            text("Arbeitszeit: ${stunden.ifBlank { "0" }} Std. × ${stundensatz.ifBlank { "0" }} €/Std. = ${lohnKosten.euro()}")
            text("Material: ${materialKosten.euro()}")
            text(if (abrechnungPerKm) "Anfahrt: ${kilometer.ifBlank { "0" }} km × ${kmSatz.ifBlank { "0" }} €/km = ${fahrtKosten.euro()}" else "Anfahrtspauschale: ${fahrtKosten.euro()}")
            if (artIstFestpreis) text("Aufschlag: ${aufschlag.ifBlank { "0" }} %")
            text("Gesamt: ${gesamt.euro()}", 44f, 12f, true)
            if (settings.kleinunternehmer) text(settings.kleinunternehmerText, 44f, 9f)
        }

        title(settings.pdfFeldUnterschrift.ifBlank { "Abnahme / Unterschrift" })
        text("Kunde bestätigt die aufgeführten Leistungen.", 44f, 10f)
        if (unterschrift != null) {
            val maxW = 220
            val maxH = 80
            val scaled = Bitmap.createScaledBitmap(unterschrift, maxW, maxH, true)
            canvas.drawBitmap(scaled, 44f, y, paint)
            y += 90f
        } else {
            paint.color = Color.LTGRAY
            canvas.drawLine(44f, y + 35f, 280f, y + 35f, paint)
            y += 50f
        }
        text("Unterschrift Kunde", 44f, 9f)

        if (settings.fussText.isNotBlank()) {
            y = 810f
            text(settings.fussText, 44f, 8.5f)
        }

        pdf.finishPage(page)
        FileOutputStream(datei).use { pdf.writeTo(it) }
        pdf.close()
        datei
    } catch (e: Exception) {
        Toast.makeText(context, "PDF konnte nicht erstellt werden: ${e.message}", Toast.LENGTH_LONG).show()
        null
    }
}

fun sendeProjektNachweisPerEmail(context: Context, datei: File, empfaenger: String, projektName: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", datei)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_EMAIL, if (empfaenger.isNotBlank()) arrayOf(empfaenger) else emptyArray<String>())
            putExtra(Intent.EXTRA_SUBJECT, "Leistungsnachweis $projektName")
            putExtra(Intent.EXTRA_TEXT, "Anbei der Leistungsnachweis zum Projekt $projektName.")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Nachweis per E-Mail senden"))
    } catch (e: Exception) {
        Toast.makeText(context, "E-Mail konnte nicht geöffnet werden: ${e.message}", Toast.LENGTH_LONG).show()
    }
}


fun listeProjektNachweisPdfs(projekt: BauProjekt): List<File> {
    val nameTeil = (projekt.name.ifBlank { "Projekt" })
        .replace(Regex("[^A-Za-z0-9äöüÄÖÜß_-]+"), "_")
        .trim('_')
        .ifBlank { "Projekt" }
    return projektNachweisOrdner().listFiles { file ->
        file.isFile && file.extension.equals("pdf", true) && file.name.contains(nameTeil, ignoreCase = true)
    }?.sortedByDescending { it.lastModified() }.orEmpty()
}

fun oeffneProjektNachweisPdf(context: Context, datei: File) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", datei)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "PDF öffnen"))
    } catch (e: Exception) {
        Toast.makeText(context, "PDF konnte nicht geöffnet werden: ${e.message}", Toast.LENGTH_LONG).show()
    }
}
