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


// Aufgeteilt aus BauPlannerCore.kt – Teil 3 von 3. Funktional unverändert.


fun exportiereBauPlannerDaten(context: Context, kunden: List<Kunde>, projekte: List<BauProjekt>, materialKatalog: List<GlobalMaterial>, serviceAuftraege: List<ServiceAuftrag>, tagebuchMappen: Map<String, List<TagebuchEintrag>>, termineMappen: Map<String, List<TerminEintrag>>, materialMappen: MutableMap<String, List<MaterialEintrag>>, pdfSettings: PdfSettings) {
    try {
        val fileName = "BauPlanner_Backup_${System.currentTimeMillis()}.json"
        val jsonBytes = bauPlannerDatenJsonString(kunden, projekte, materialKatalog, serviceAuftraege, tagebuchMappen, termineMappen, materialMappen, pdfSettings).toByteArray(Charsets.UTF_8)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, fileName); put(MediaStore.MediaColumns.MIME_TYPE, "application/json"); put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/BauPlanner") }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values) ?: throw IllegalStateException("Exportdatei konnte nicht erstellt werden")
            resolver.openOutputStream(uri)?.use { output -> output.write(jsonBytes) } ?: throw IllegalStateException("Exportdatei konnte nicht geöffnet werden")
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val bauPlannerDir = File(downloadsDir, "BauPlanner").apply { mkdirs() }
            val exportDatei = File(bauPlannerDir, fileName)
            exportDatei.outputStream().use { output -> output.write(jsonBytes) }
        }
        Toast.makeText(context, "Daten exportiert: Downloads/BauPlanner", Toast.LENGTH_LONG).show()
    } catch (_: Exception) { Toast.makeText(context, "Export fehlgeschlagen", Toast.LENGTH_SHORT).show() }
}


fun ladeBauPlannerDaten(context: Context): BauPlannerGespeicherteDaten {
    return try {
        val json = context.getSharedPreferences(BAUPLANNER_PREFS, Context.MODE_PRIVATE).getString(BAUPLANNER_DATA_KEY, null) ?: return BauPlannerGespeicherteDaten()
        val root = JSONObject(json)
        BauPlannerGespeicherteDaten(
            kunden = root.optJSONArray("kunden").toKundenList(),
            projekte = root.optJSONArray("projekte").toProjektList(),
            materialKatalog = root.optJSONArray("materialKatalog").toGlobalMaterialList(),
            serviceAuftraege = root.optJSONArray("serviceAuftraege").toServiceList(),
            tagebuchMappen = jsonToTagebuchMap(root.optJSONObject("tagebuchMappen")),
            termineMappen = jsonToTermineMap(root.optJSONObject("termineMappen")),
            materialMappen = jsonToMaterialMap(root.optJSONObject("materialMappen")),
            pdfSettings = root.optJSONObject("pdfSettings")?.toPdfSettings()
        )
    } catch (_: Exception) { BauPlannerGespeicherteDaten() }
}

fun Kunde.toJson() = JSONObject().apply { put("id", id); put("name", name); put("email", email); put("telefon", telefon); put("adresse", adresse); put("plz", plz); put("notiz", notiz); put("istArchiviert", istArchiviert); put("istFavorit", istFavorit); put("zuletztGeoeffnet", zuletztGeoeffnet); put("baustellenStatus", baustellenStatus); put("ansprechpartnerVorOrt", ansprechpartnerVorOrt); put("ansprechpartnerTelefon", ansprechpartnerTelefon); put("ansprechpartnerEmail", ansprechpartnerEmail); put("objektAdresse", objektAdresse); put("objektPlz", objektPlz); put("rechnungsAdresse", rechnungsAdresse); put("rechnungsPlz", rechnungsPlz); put("zugangscode", zugangscode); put("schluesselInfo", schluesselInfo); put("parkInfo", parkInfo); put("bodenStandard", bodenStandard); put("wandStandard", wandStandard); put("silikonStandard", silikonStandard); put("herstellerStandard", herstellerStandard); put("kundenLogoUri", kundenLogoUri); put("logoScale", logoScale); put("logoOffsetX", logoOffsetX); put("logoOffsetY", logoOffsetY); put("eigeneFelder", JSONArray().also { arr -> eigeneFelder.forEach { arr.put(it.toJson()) } }) }
fun JSONObject.toKunde() = Kunde(id = optString("id"), name = optString("name"), email = optString("email"), telefon = optString("telefon"), adresse = optString("adresse"), plz = optString("plz"), notiz = optString("notiz"), istArchiviert = optBoolean("istArchiviert"), istFavorit = optBoolean("istFavorit"), zuletztGeoeffnet = optLong("zuletztGeoeffnet"), baustellenStatus = optString("baustellenStatus", "Aktiv"), ansprechpartnerVorOrt = optString("ansprechpartnerVorOrt"), ansprechpartnerTelefon = optString("ansprechpartnerTelefon"), ansprechpartnerEmail = optString("ansprechpartnerEmail"), objektAdresse = optString("objektAdresse"), objektPlz = optString("objektPlz"), rechnungsAdresse = optString("rechnungsAdresse"), rechnungsPlz = optString("rechnungsPlz"), zugangscode = optString("zugangscode"), schluesselInfo = optString("schluesselInfo"), parkInfo = optString("parkInfo"), bodenStandard = optString("bodenStandard"), wandStandard = optString("wandStandard"), silikonStandard = optString("silikonStandard"), herstellerStandard = optString("herstellerStandard"), kundenLogoUri = optString("kundenLogoUri"), logoScale = optDouble("logoScale", 1.0).toFloat(), logoOffsetX = optDouble("logoOffsetX", 0.0).toFloat(), logoOffsetY = optDouble("logoOffsetY", 0.0).toFloat(), eigeneFelder = optJSONArray("eigeneFelder").toEigenesFeldList())
fun BauProjekt.toJson() = JSONObject().apply { put("id", id); put("name", name); put("standort", standort); put("standortPlz", standortPlz); put("beschreibung", beschreibung); put("ansprechpartner", ansprechpartner); put("status", status); put("istArchiviert", istArchiviert); put("naechsterTermin", naechsterTermin); put("festpreis", festpreis); put("istErledigt", istErledigt); put("kundeName", kundeName); put("kundeEmail", kundeEmail); put("kundeTelefon", kundeTelefon); put("objektAdresse", objektAdresse); put("objektPlz", objektPlz); put("rechnungsAdresse", rechnungsAdresse); put("rechnungsPlz", rechnungsPlz); put("kundennummer", kundennummer); put("notizKunde", notizKunde); put("kalkulationIstFestpreis", kalkulationIstFestpreis); put("kalkulationAbrechnungPerKm", kalkulationAbrechnungPerKm); put("kalkulationMaterialKosten", kalkulationMaterialKosten); put("kalkulationStunden", kalkulationStunden); put("kalkulationStundensatz", kalkulationStundensatz); put("kalkulationAufschlag", kalkulationAufschlag); put("kalkulationAnfahrtPauschale", kalkulationAnfahrtPauschale); put("kalkulationKilometer", kalkulationKilometer); put("kalkulationKmSatz", kalkulationKmSatz); put("istServiceProjekt", istServiceProjekt); put("wiedervorlageAktiv", wiedervorlageAktiv); put("wiedervorlageDatum", wiedervorlageDatum); put("wiedervorlageUhrzeit", wiedervorlageUhrzeit); put("wiedervorlageNotiz", wiedervorlageNotiz); put("wiedervorlageFotoUri", wiedervorlageFotoUri); put("wiedervorlageTitel", wiedervorlageTitel); put("wiedervorlageIntervall", wiedervorlageIntervall); put("wiedervorlageMaterial", wiedervorlageMaterial); put("wiedervorlageProblem", wiedervorlageProblem); put("wiedervorlageSeriennummer", wiedervorlageSeriennummer); put("wiedervorlageStandort", wiedervorlageStandort); put("wiedervorlageGegebenheiten", wiedervorlageGegebenheiten); put("eigeneFelder", JSONArray().also { arr -> eigeneFelder.forEach { arr.put(it.toJson()) } }) }
fun JSONObject.toProjekt() = BauProjekt(id = optString("id"), name = optString("name"), standort = optString("standort"), standortPlz = optString("standortPlz"), beschreibung = optString("beschreibung"), ansprechpartner = optString("ansprechpartner"), status = optString("status", "In Arbeit"), istArchiviert = optBoolean("istArchiviert"), naechsterTermin = optString("naechsterTermin"), festpreis = optDouble("festpreis"), istErledigt = optBoolean("istErledigt"), kundeName = optString("kundeName"), kundeEmail = optString("kundeEmail"), kundeTelefon = optString("kundeTelefon"), objektAdresse = optString("objektAdresse"), objektPlz = optString("objektPlz"), rechnungsAdresse = optString("rechnungsAdresse"), rechnungsPlz = optString("rechnungsPlz"), kundennummer = optString("kundennummer"), notizKunde = optString("notizKunde"), kalkulationIstFestpreis = optBoolean("kalkulationIstFestpreis", true), kalkulationAbrechnungPerKm = optBoolean("kalkulationAbrechnungPerKm", true), kalkulationMaterialKosten = optString("kalkulationMaterialKosten"), kalkulationStunden = optString("kalkulationStunden", "0"), kalkulationStundensatz = optString("kalkulationStundensatz", "0.00"), kalkulationAufschlag = optString("kalkulationAufschlag", "15"), kalkulationAnfahrtPauschale = optString("kalkulationAnfahrtPauschale", "25.00"), kalkulationKilometer = optString("kalkulationKilometer", "30"), kalkulationKmSatz = optString("kalkulationKmSatz", "0.45"), eigeneFelder = optJSONArray("eigeneFelder").toEigenesFeldList(), istServiceProjekt = optBoolean("istServiceProjekt"), wiedervorlageAktiv = optBoolean("wiedervorlageAktiv"), wiedervorlageDatum = optString("wiedervorlageDatum"), wiedervorlageUhrzeit = optString("wiedervorlageUhrzeit"), wiedervorlageNotiz = optString("wiedervorlageNotiz"), wiedervorlageFotoUri = optString("wiedervorlageFotoUri"), wiedervorlageTitel = optString("wiedervorlageTitel"), wiedervorlageIntervall = optString("wiedervorlageIntervall"), wiedervorlageMaterial = optString("wiedervorlageMaterial"), wiedervorlageProblem = optString("wiedervorlageProblem"), wiedervorlageSeriennummer = optString("wiedervorlageSeriennummer"), wiedervorlageStandort = optString("wiedervorlageStandort"), wiedervorlageGegebenheiten = optString("wiedervorlageGegebenheiten"))
fun EigenesFeld.toJson() = JSONObject().apply { put("id", id); put("titel", titel); put("wert", wert); put("typ", typ); put("fotoUri", fotoUri) }
fun JSONObject.toEigenesFeld() = EigenesFeld(optString("id"), optString("titel"), optString("wert"), optString("typ", "Text"), optString("fotoUri"))
fun TagebuchEintrag.toJson() = JSONObject().apply { put("id", id); put("datum", datum); put("text", text); put("hatBild", hatBild); put("fotoUri", fotoUri); put("vorherFotoUri", vorherFotoUri); put("nachherFotoUri", nachherFotoUri); put("fotoOrdner", fotoOrdner) }
fun JSONObject.toTagebuchEintrag() = TagebuchEintrag(optString("id"), optString("datum"), optString("text"), optBoolean("hatBild"), optString("fotoUri"), optString("vorherFotoUri"), optString("nachherFotoUri"), optString("fotoOrdner", "Dokumentation"))
fun TerminEintrag.toJson() = JSONObject().apply { put("id", id); put("gewerk", gewerk); put("datum", datum); put("notizen", notizen); put("erledigt", erledigt) }
fun JSONObject.toTerminEintrag() = TerminEintrag(optString("id"), optString("gewerk"), optString("datum"), optString("notizen"), optBoolean("erledigt", false))
fun MaterialEintrag.toJson() = JSONObject().apply { put("id", id); put("name", name); put("menge", menge); put("preisNetto", preisNetto); put("hatBild", hatBild); put("fotoUri", fotoUri); put("barcode", barcode); put("gruppe", gruppe); put("einheit", einheit) }
fun JSONObject.toMaterialEintrag() = MaterialEintrag(optString("id"), optString("name"), optInt("menge"), optDouble("preisNetto"), optBoolean("hatBild"), optString("fotoUri"), optString("barcode"), optString("gruppe", "Sonstiges"), optString("einheit", "Stk"))
fun GlobalMaterial.toJson() = JSONObject().apply { put("name", name); put("standardPreis", standardPreis); put("fotoUri", fotoUri); put("barcode", barcode); put("gruppe", gruppe); put("standardEinheit", standardEinheit); put("bestand", bestand); put("warnGrenze", warnGrenze); put("warnungIgnorieren", warnungIgnorieren); put("fotoScale", fotoScale); put("fotoOffsetX", fotoOffsetX); put("fotoOffsetY", fotoOffsetY) }
fun JSONObject.toGlobalMaterial() = GlobalMaterial(optString("name"), optDouble("standardPreis"), optString("fotoUri"), optString("barcode"), optString("gruppe", "Sonstige"), optString("standardEinheit", "Stk"), optInt("bestand", 0), optInt("warnGrenze", 10), optBoolean("warnungIgnorieren", false), optDouble("fotoScale", 1.0).toFloat(), optDouble("fotoOffsetX", 0.0).toFloat(), optDouble("fotoOffsetY", 0.0).toFloat())
fun ServiceAuftrag.toJson() = JSONObject().apply { put("id", id); put("kundeName", kundeName); put("kundeTelefon", kundeTelefon); put("kundeEmail", kundeEmail); put("adresse", adresse); put("titel", titel); put("beschreibung", beschreibung); put("intervallMonate", intervallMonate); put("naechsterTermin", naechsterTermin); put("notiz", notiz); put("materialName", materialName); put("materialMenge", materialMenge); put("materialListe", materialListe); put("fotoUri", fotoUri) }
fun JSONObject.toServiceAuftrag() = ServiceAuftrag(id = optString("id"), kundeName = optString("kundeName"), kundeTelefon = optString("kundeTelefon"), kundeEmail = optString("kundeEmail"), adresse = optString("adresse"), titel = optString("titel"), beschreibung = optString("beschreibung"), intervallMonate = optInt("intervallMonate", 12), naechsterTermin = optString("naechsterTermin"), notiz = optString("notiz"), materialName = optString("materialName"), materialMenge = optInt("materialMenge", 1), materialListe = optString("materialListe"), fotoUri = optString("fotoUri"))
fun PdfSettings.toJson() = JSONObject().apply { put("logoUri", logoUri); put("firmenName", firmenName); put("firmenAdresse", firmenAdresse); put("firmenTelefon", firmenTelefon); put("firmenEmail", firmenEmail); put("bankName", bankName); put("iban", iban); put("bic", bic); put("fussText", fussText); put("kleinunternehmer", kleinunternehmer); put("kleinunternehmerText", kleinunternehmerText); put("speicherOrdnerUri", speicherOrdnerUri); put("backupOrdnerUri", backupOrdnerUri); put("standardAbsender", standardAbsender); put("weitereEmailKonten", weitereEmailKonten); put("standardProjektStatus", standardProjektStatus); put("standardStundensatz", standardStundensatz); put("standardAufschlag", standardAufschlag); put("aufschlagPreset1", aufschlagPreset1); put("aufschlagPreset2", aufschlagPreset2); put("aufschlagPreset3", aufschlagPreset3); put("standardAnfahrt", standardAnfahrt); put("standardKmSatz", standardKmSatz); put("standardMwst", standardMwst); put("pdfVorlage", pdfVorlage); put("benachrichtigungenAktiv", benachrichtigungenAktiv); put("appStartTerminHinweis", appStartTerminHinweis); put("terminErinnerungStunde", terminErinnerungStunde); put("terminErinnerungMinute", terminErinnerungMinute); put("terminVortagAktiv", terminVortagAktiv); put("fotoQualitaet", fotoQualitaet); put("fotosNachProjektSortieren", fotosNachProjektSortieren); put("standardFotoTyp", standardFotoTyp); put("standardWartungsIntervall", standardWartungsIntervall); put("wartungInKalenderAnzeigen", wartungInKalenderAnzeigen); put("pdfTitel", pdfTitel); put("pdfUntertitel", pdfUntertitel); put("pdfFeldProjekt", pdfFeldProjekt); put("pdfFeldKunde", pdfFeldKunde); put("pdfFeldBeschreibung", pdfFeldBeschreibung); put("pdfFeldAbrechnung", pdfFeldAbrechnung); put("pdfFeldMaterial", pdfFeldMaterial); put("pdfFeldUnterschrift", pdfFeldUnterschrift); put("pdfHinweisNachSpeichern", pdfHinweisNachSpeichern); put("pdfZeigeBankdaten", pdfZeigeBankdaten); put("pdfZeigeFirmenzeile", pdfZeigeFirmenzeile); put("nachweisPreiseStandardAusblenden", nachweisPreiseStandardAusblenden); put("biometrischeAppSperreAktiv", biometrischeAppSperreAktiv); put("darkMode", darkMode) }
fun JSONObject.toPdfSettings() = PdfSettings(logoUri = optString("logoUri"), firmenName = optString("firmenName", "Battermann Service"), firmenAdresse = optString("firmenAdresse"), firmenTelefon = optString("firmenTelefon"), firmenEmail = optString("firmenEmail"), firmenAnsprechpartner = optString("firmenAnsprechpartner"), bankName = optString("bankName"), kontoInhaber = optString("kontoInhaber"), iban = optString("iban"), bic = optString("bic"), fussText = optString("fussText", "Vielen Dank."), kleinunternehmer = optBoolean("kleinunternehmer"), kleinunternehmerText = optString("kleinunternehmerText", "Gemäß § 19 UStG wird keine Umsatzsteuer berechnet."), speicherOrdnerUri = optString("speicherOrdnerUri"), backupOrdnerUri = optString("backupOrdnerUri"), standardAbsender = optString("standardAbsender"), weitereEmailKonten = optString("weitereEmailKonten"), standardProjektStatus = optString("standardProjektStatus", "In Arbeit"), standardStundensatz = optString("standardStundensatz", "0.00"), standardAufschlag = optString("standardAufschlag", "15"), aufschlagPreset1 = optString("aufschlagPreset1", "0"), aufschlagPreset2 = optString("aufschlagPreset2", "15"), aufschlagPreset3 = optString("aufschlagPreset3", "25"), standardAnfahrt = optString("standardAnfahrt", "25.00"), standardKmSatz = optString("standardKmSatz", "0.45"), standardMwst = optString("standardMwst", "19"), pdfVorlage = optString("pdfVorlage", "Modern"), benachrichtigungenAktiv = optBoolean("benachrichtigungenAktiv", true), appStartTerminHinweis = optBoolean("appStartTerminHinweis", true), terminErinnerungStunde = optString("terminErinnerungStunde", "07"), terminErinnerungMinute = optString("terminErinnerungMinute", "00"), terminVortagAktiv = optBoolean("terminVortagAktiv", false), fotoQualitaet = optString("fotoQualitaet", "Normal"), fotosNachProjektSortieren = optBoolean("fotosNachProjektSortieren", true), standardFotoTyp = optString("standardFotoTyp", "Dokumentation"), standardWartungsIntervall = optString("standardWartungsIntervall", "12"), wartungInKalenderAnzeigen = optBoolean("wartungInKalenderAnzeigen", true), pdfTitel = optString("pdfTitel", "Leistungsnachweis"), pdfUntertitel = optString("pdfUntertitel", "Baustellen-Dokumentation und Abnahme"), pdfFeldProjekt = optString("pdfFeldProjekt", "Projekt"), pdfFeldKunde = optString("pdfFeldKunde", "Kundendaten"), pdfFeldBeschreibung = optString("pdfFeldBeschreibung", "Beschreibung der ausgeführten Arbeiten"), pdfFeldAbrechnung = optString("pdfFeldAbrechnung", "Abrechnung"), pdfFeldMaterial = optString("pdfFeldMaterial", "Material"), pdfFeldUnterschrift = optString("pdfFeldUnterschrift", "Abnahme / Unterschrift"), pdfHinweisNachSpeichern = optString("pdfHinweisNachSpeichern", "Nach dem PDF-Speichern verschwindet der Nachweis von der Startseite."), pdfZeigeBankdaten = optBoolean("pdfZeigeBankdaten", true), pdfZeigeFirmenzeile = optBoolean("pdfZeigeFirmenzeile", true), nachweisPreiseStandardAusblenden = optBoolean("nachweisPreiseStandardAusblenden", false), biometrischeAppSperreAktiv = optBoolean("biometrischeAppSperreAktiv", false), darkMode = optBoolean("darkMode", false))
fun JSONArray?.toKundenList() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it)?.toKunde() }
fun JSONArray?.toProjektList() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it)?.toProjekt() }
fun JSONArray?.toGlobalMaterialList() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it)?.toGlobalMaterial() }
fun JSONArray?.toServiceList() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it)?.toServiceAuftrag() }
fun JSONArray?.toEigenesFeldList() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it)?.toEigenesFeld() }
fun JSONArray?.toTagebuchList() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it)?.toTagebuchEintrag() }
fun JSONArray?.toTermineList() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it)?.toTerminEintrag() }
fun JSONArray?.toMaterialList() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it)?.toMaterialEintrag() }
fun mapTagebuchToJson(map: Map<String, List<TagebuchEintrag>>) = JSONObject().apply { map.forEach { (k, v) -> put(k, JSONArray().also { arr -> v.forEach { arr.put(it.toJson()) } }) } }
fun mapTermineToJson(map: Map<String, List<TerminEintrag>>) = JSONObject().apply { map.forEach { (k, v) -> put(k, JSONArray().also { arr -> v.forEach { arr.put(it.toJson()) } }) } }
fun mapMaterialToJson(map: Map<String, List<MaterialEintrag>>) = JSONObject().apply { map.forEach { (k, v) -> put(k, JSONArray().also { arr -> v.forEach { arr.put(it.toJson()) } }) } }
fun jsonToTagebuchMap(obj: JSONObject?): Map<String, List<TagebuchEintrag>> { if (obj == null) return emptyMap(); val result = mutableMapOf<String, List<TagebuchEintrag>>(); obj.keys().forEach { key -> result[key] = obj.optJSONArray(key).toTagebuchList() }; return result }
fun jsonToTermineMap(obj: JSONObject?): Map<String, List<TerminEintrag>> { if (obj == null) return emptyMap(); val result = mutableMapOf<String, List<TerminEintrag>>(); obj.keys().forEach { key -> result[key] = obj.optJSONArray(key).toTermineList() }; return result }
fun jsonToMaterialMap(obj: JSONObject?): Map<String, List<MaterialEintrag>> { if (obj == null) return emptyMap(); val result = mutableMapOf<String, List<MaterialEintrag>>(); obj.keys().forEach { key -> result[key] = obj.optJSONArray(key).toMaterialList() }; return result }


// BUILD-FIX: Zentrale Helfer, damit ui/common und Feature-Module keine alten lokalen Duplikate brauchen.
fun formatiereWartungsIntervall(raw: String): String {
    if (raw.isBlank()) return "nicht gesetzt"
    val t = raw.trim()
    return if (t.any { it.isLetter() }) "alle $t" else "alle $t Monate"
}

fun materialKategorie(name: String): String {
    val n = name.lowercase()
    return when {
        listOf("silikon", "acryl", "fuge", "fugen", "mörtel", "moertel", "kleber", "dichtung", "sanitär", "sanitaer").any { it in n } -> "Sanitär"
        listOf("farbe", "lack", "lasur", "grundierung", "spachtel", "vlies", "tapete", "pinsel", "rolle").any { it in n } -> "Maler"
        listOf("rasen", "erde", "mulch", "dünger", "duenger", "hecke", "saat", "pflanze", "garten").any { it in n } -> "Garten"
        listOf("schraube", "dübel", "duebel", "winkel", "holz", "platte", "profil", "gips", "trockenbau").any { it in n } -> "Trockenbau"
        listOf("kabel", "stecker", "schalter", "dose", "lampe", "leuchte", "elektro").any { it in n } -> "Elektro"
        else -> "Sonstiges"
    }
}
