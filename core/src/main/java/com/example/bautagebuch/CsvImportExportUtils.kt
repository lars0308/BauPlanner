package com.example.bautagebuch

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import java.util.Locale

data class CsvTabelle(
    val headers: List<String>,
    val rows: List<List<String>>,
    val delimiter: Char
)

data class CsvImportFeld(
    val key: String,
    val label: String,
    val required: Boolean = false,
    val suchWoerter: List<String> = emptyList()
)

fun kundenCsvFelder(): List<CsvImportFeld> = listOf(
    CsvImportFeld("kundennummer", "Kundennummer", false, listOf("kundennummer", "kunden nummer", "kunden-nr", "kundennr", "debitor", "debitorennummer")),
    CsvImportFeld("name", "Kundenname / Firma", false, listOf("name", "kunde", "kundenname", "firma", "firmenname", "unternehmen")),
    CsvImportFeld("vorname", "Vorname", false, listOf("vorname", "first name", "firstname")),
    CsvImportFeld("nachname", "Nachname", false, listOf("nachname", "last name", "lastname", "familienname")),
    CsvImportFeld("telefon", "Telefon", false, listOf("telefon", "tel", "rufnummer", "geschäftlich rufnummer", "geschaeftlich rufnummer")),
    CsvImportFeld("mobil", "Mobil", false, listOf("mobil", "handy", "mobile")),
    CsvImportFeld("email", "E-Mail", false, listOf("email", "e-mail", "mail", "geschäftlich e-mail", "geschaeftlich e-mail")),
    CsvImportFeld("adresse", "Adresse/Straße", false, listOf("adresse", "strasse", "straße", "street")),
    CsvImportFeld("plz", "PLZ", false, listOf("plz", "postleitzahl", "zip")),
    CsvImportFeld("ort", "Ort", false, listOf("ort", "stadt", "city")),
    CsvImportFeld("notiz", "Notiz", false, listOf("notiz", "notizen", "bemerkung", "fehlerursache")),
    CsvImportFeld("ansprechpartnerVorOrt", "Ansprechpartner Name", false, listOf("ansprechpartner", "kontakt", "kontaktperson", "ansprechpartner name", "vor ort")),
    CsvImportFeld("ansprechpartnerTelefon", "Ansprechpartner Telefon", false, listOf("ansprechpartner telefon", "kontakt telefon", "kontakt rufnummer")),
    CsvImportFeld("ansprechpartnerEmail", "Ansprechpartner E-Mail", false, listOf("ansprechpartner email", "ansprechpartner e-mail", "kontakt email", "kontakt e-mail")),
    CsvImportFeld("objektAdresse", "Liefer-/Objektadresse Straße", false, listOf("lieferadresse", "liefer adresse", "objektadresse", "objekt adresse", "baustelle", "straße lieferadresse", "strasse lieferadresse")),
    CsvImportFeld("objektPlz", "Liefer-/Objekt PLZ", false, listOf("liefer plz", "plz lieferadresse", "objekt plz")),
    CsvImportFeld("objektOrt", "Liefer-/Objekt Ort", false, listOf("liefer ort", "ort lieferadresse", "objekt ort")),
    CsvImportFeld("rechnungsAdresse", "Rechnungsadresse Straße", false, listOf("rechnungsadresse", "rechnung adresse", "straße rechnungsadresse", "strasse rechnungsadresse")),
    CsvImportFeld("rechnungsPlz", "Rechnung PLZ", false, listOf("rechnung plz", "rechnungs plz", "plz rechnungsadresse")),
    CsvImportFeld("rechnungsOrt", "Rechnung Ort", false, listOf("rechnung ort", "rechnungs ort", "ort rechnungsadresse")),
    CsvImportFeld("status", "Status", false, listOf("status", "aktiv", "archiv"))
)

fun materialCsvFelder(): List<CsvImportFeld> = listOf(
    CsvImportFeld("name", "Materialname", true, listOf("material", "artikel", "artikelname", "name", "bezeichnung")),
    CsvImportFeld("gruppe", "Gruppe/Kategorie", false, listOf("gruppe", "kategorie", "warengruppe")),
    CsvImportFeld("standardEinheit", "Einheit", false, listOf("einheit", "unit", "stk", "stück")),
    CsvImportFeld("standardPreis", "Preis", false, listOf("preis", "standardpreis", "ek", "einkaufspreis", "netto")),
    CsvImportFeld("bestand", "Bestand", false, listOf("bestand", "lager", "menge")),
    CsvImportFeld("warnGrenze", "Warnbestand", false, listOf("warnbestand", "warngrenze", "mindestbestand")),
    CsvImportFeld("barcode", "Barcode", false, listOf("barcode", "ean", "gtin")),
    CsvImportFeld("fotoUri", "Bild-URL/Pfad", false, listOf("bild", "foto", "bild-url", "foto-url", "image"))
)

fun kundenAlsCsv(kunden: List<Kunde>): String {
    fun Kunde.feld(titel: String): String = eigeneFelder.firstOrNull { it.titel.equals(titel, true) }?.wert.orEmpty()
    fun ortAusPlz(value: String): String = value.split(" ", limit = 2).getOrNull(1).orEmpty()
    fun plzNur(value: String): String = value.split(" ").firstOrNull().orEmpty()
    val header = listOf(
        "id", "kundennummer", "name", "telefon", "mobil", "email", "adresse", "plz", "ort", "notiz",
        "ansprechpartnerName", "ansprechpartnerTelefon", "ansprechpartnerEmail",
        "lieferAdresse", "lieferPlz", "lieferOrt",
        "rechnungsAdresse", "rechnungsPlz", "rechnungsOrt", "status"
    )
    val rows = kunden.map {
        listOf(
            it.id, it.feld("Kundennummer"), it.name, it.telefon, it.feld("Mobil"), it.email, it.adresse, plzNur(it.plz), ortAusPlz(it.plz), it.notiz,
            it.ansprechpartnerVorOrt, it.ansprechpartnerTelefon, it.ansprechpartnerEmail,
            it.objektAdresse, plzNur(it.objektPlz), ortAusPlz(it.objektPlz),
            it.rechnungsAdresse, plzNur(it.rechnungsPlz), ortAusPlz(it.rechnungsPlz), it.baustellenStatus
        )
    }
    return schreibeCsv(header, rows)
}

fun materialAlsCsv(material: List<GlobalMaterial>): String {
    val header = listOf(
        "name", "gruppe", "standardEinheit", "standardPreis", "bestand",
        "warnGrenze", "barcode", "fotoUri", "warnungIgnorieren"
    )
    val rows = material.map {
        listOf(
            it.name, it.gruppe, it.standardEinheit, it.standardPreis.toString(),
            it.bestand.toString(), it.warnGrenze.toString(), it.barcode,
            it.fotoUri, it.warnungIgnorieren.toString()
        )
    }
    return schreibeCsv(header, rows)
}

fun parseCsvText(text: String): CsvTabelle {
    val normalized = text.replace("\r\n", "\n").replace("\r", "\n").trim('\uFEFF', '\n', '\r', ' ')
    if (normalized.isBlank()) return CsvTabelle(emptyList(), emptyList(), ';')
    val delimiter = ermittleDelimiter(normalized)
    val rows = parseCsvRows(normalized, delimiter).filter { row -> row.any { it.isNotBlank() } }
    val headers = rows.firstOrNull()?.map { it.trim() } ?: emptyList()
    return CsvTabelle(headers, rows.drop(1), delimiter)
}

fun rateCsvZuordnung(headers: List<String>, felder: List<CsvImportFeld>): Map<String, String?> {
    return felder.associate { feld ->
        val match = headers.firstOrNull { header ->
            val normHeader = normCsvName(header)
            feld.suchWoerter.any { wort -> normHeader.contains(normCsvName(wort)) }
        }
        feld.key to match
    }
}

fun importiereKundenAusCsv(tabelle: CsvTabelle, mapping: Map<String, String?>): List<Kunde> {
    val indexByHeader = tabelle.headers.withIndex().associate { it.value to it.index }
    fun List<String>.wert(key: String): String {
        val header = mapping[key] ?: return ""
        val index = indexByHeader[header] ?: return ""
        return getOrNull(index)?.trim().orEmpty()
    }
    fun kombinierePlzOrt(plz: String, ort: String): String = listOf(plz, ort).filter { it.isNotBlank() }.joinToString(" ")
    return tabelle.rows.mapNotNull { row ->
        val vorname = row.wert("vorname")
        val nachname = row.wert("nachname")
        val name = row.wert("name").ifBlank { listOf(vorname, nachname).filter { it.isNotBlank() }.joinToString(" ") }.ifBlank { return@mapNotNull null }
        val mobil = row.wert("mobil")
        val kundennummer = row.wert("kundennummer")
        val rechnungsOrt = row.wert("rechnungsOrt")
        val objektOrt = row.wert("objektOrt")
        val ort = row.wert("ort")
        val extra = mutableListOf<EigenesFeld>()
        if (kundennummer.isNotBlank()) extra.add(EigenesFeld(titel = "Kundennummer", wert = kundennummer, typ = "Text"))
        if (mobil.isNotBlank()) extra.add(EigenesFeld(titel = "Mobil", wert = mobil, typ = "Telefon"))
        if (rechnungsOrt.isNotBlank()) extra.add(EigenesFeld(titel = "Rechnungsort", wert = rechnungsOrt, typ = "Text"))
        if (objektOrt.isNotBlank()) extra.add(EigenesFeld(titel = "Liefer-/Objektort", wert = objektOrt, typ = "Text"))
        val status = row.wert("status").ifBlank { "Aktiv" }
        Kunde(
            id = System.currentTimeMillis().toString() + "_" + kotlin.random.Random.nextInt(100000, 999999),
            name = name,
            telefon = row.wert("telefon").ifBlank { mobil },
            email = row.wert("email"),
            adresse = row.wert("adresse"),
            plz = kombinierePlzOrt(row.wert("plz"), ort),
            notiz = row.wert("notiz"),
            baustellenStatus = status.ifBlank { "Aktiv" },
            istArchiviert = status.contains("archiv", ignoreCase = true),
            ansprechpartnerVorOrt = row.wert("ansprechpartnerVorOrt"),
            ansprechpartnerTelefon = row.wert("ansprechpartnerTelefon"),
            ansprechpartnerEmail = row.wert("ansprechpartnerEmail"),
            objektAdresse = row.wert("objektAdresse"),
            objektPlz = kombinierePlzOrt(row.wert("objektPlz"), objektOrt),
            rechnungsAdresse = row.wert("rechnungsAdresse"),
            rechnungsPlz = kombinierePlzOrt(row.wert("rechnungsPlz"), rechnungsOrt),
            eigeneFelder = extra
        )
    }
}

fun importiereMaterialAusCsv(tabelle: CsvTabelle, mapping: Map<String, String?>): List<GlobalMaterial> {
    val indexByHeader = tabelle.headers.withIndex().associate { it.value to it.index }
    fun List<String>.wert(key: String): String {
        val header = mapping[key] ?: return ""
        val index = indexByHeader[header] ?: return ""
        return getOrNull(index)?.trim().orEmpty()
    }
    return tabelle.rows.mapNotNull { row ->
        val name = row.wert("name").ifBlank { return@mapNotNull null }
        GlobalMaterial(
            name = name,
            standardPreis = row.wert("standardPreis").zuDoubleOderNull() ?: 0.0,
            fotoUri = row.wert("fotoUri"),
            barcode = row.wert("barcode"),
            gruppe = row.wert("gruppe").ifBlank { "Sonstige" },
            standardEinheit = row.wert("standardEinheit").ifBlank { "Stk" },
            bestand = row.wert("bestand").zuIntOderNull() ?: 0,
            warnGrenze = row.wert("warnGrenze").zuIntOderNull() ?: 10
        )
    }
}

fun exportiereCsvNachDownloads(context: Context, dateiname: String, csv: String): Boolean {
    return try {
        val finalName = if (dateiname.endsWith(".csv", ignoreCase = true)) dateiname else "$dateiname.csv"
        val bytes = ("\uFEFF" + csv).toByteArray(Charsets.UTF_8)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/BauPlanner")
            }
            val uri = context.contentResolver.insert(MediaStore.Files.getContentUri("external"), values)
                ?: throw IllegalStateException("CSV-Datei konnte nicht erstellt werden")
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: throw IllegalStateException("CSV-Datei konnte nicht geschrieben werden")
        } else {
            val dir = java.io.File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BauPlanner")
            dir.mkdirs()
            java.io.File(dir, finalName).writeBytes(bytes)
        }
        Toast.makeText(context, "CSV exportiert: Downloads/BauPlanner/$finalName", Toast.LENGTH_LONG).show()
        true
    } catch (e: Exception) {
        Toast.makeText(context, "CSV-Export fehlgeschlagen: ${e.message}", Toast.LENGTH_LONG).show()
        false
    }
}

private fun schreibeCsv(header: List<String>, rows: List<List<String>>): String {
    return buildString {
        append(header.joinToString(";") { csvEscape(it) }).append('\n')
        rows.forEach { row ->
            append(row.joinToString(";") { csvEscape(it) }).append('\n')
        }
    }
}

private fun csvEscape(value: String): String {
    val needsQuotes = value.contains(';') || value.contains('"') || value.contains('\n') || value.contains('\r')
    val escaped = value.replace("\"", "\"\"")
    return if (needsQuotes) "\"$escaped\"" else escaped
}

private fun ermittleDelimiter(text: String): Char {
    val ersteZeile = text.lineSequence().firstOrNull().orEmpty()
    val semikolon = ersteZeile.count { it == ';' }
    val komma = ersteZeile.count { it == ',' }
    return if (komma > semikolon) ',' else ';'
}

private fun parseCsvRows(text: String, delimiter: Char): List<List<String>> {
    val rows = mutableListOf<MutableList<String>>()
    var row = mutableListOf<String>()
    val cell = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < text.length) {
        val c = text[i]
        when {
            c == '"' -> {
                if (inQuotes && i + 1 < text.length && text[i + 1] == '"') {
                    cell.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            }
            c == delimiter && !inQuotes -> {
                row.add(cell.toString())
                cell.clear()
            }
            c == '\n' && !inQuotes -> {
                row.add(cell.toString())
                rows.add(row)
                row = mutableListOf()
                cell.clear()
            }
            else -> cell.append(c)
        }
        i++
    }
    row.add(cell.toString())
    rows.add(row)
    return rows
}

private fun normCsvName(value: String): String {
    return value.lowercase(Locale.GERMANY)
        .replace("ä", "ae")
        .replace("ö", "oe")
        .replace("ü", "ue")
        .replace("ß", "ss")
        .replace("_", " ")
        .replace("-", " ")
        .trim()
}

private fun String.zuDoubleOderNull(): Double? {
    val cleaned = trim().replace("€", "").replace(" ", "")
    val normalized = if (cleaned.count { it == ',' } == 1 && cleaned.count { it == '.' } <= 1) {
        cleaned.replace(".", "").replace(",", ".")
    } else cleaned.replace(",", ".")
    return normalized.toDoubleOrNull()
}

private fun String.zuIntOderNull(): Int? = trim().replace(".", "").replace(",", ".").toDoubleOrNull()?.toInt()
