package com.northfield.winde6b.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.northfield.winde6b.data.local.AircraftProfileEntity
import com.northfield.winde6b.data.local.NavlogLegEntity
import com.northfield.winde6b.domain.AviationMath
import com.northfield.winde6b.domain.CsvExportSanitizer
import com.northfield.winde6b.domain.WindTriangleInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
data class WindE6BBackupBundle(
    val version: Int = 1,
    val aircraftProfiles: List<AircraftProfileEntity> = emptyList(),
    val navlogLegs: List<NavlogLegEntity> = emptyList(),
)

object BriefingExportManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun buildPlainTextSummary(
        aircraft: AircraftProfileEntity?,
        legs: List<NavlogLegEntity>,
    ): String {
        if (legs.isEmpty()) return "WindE6B Navlog — No legs added yet."
        val sb = StringBuilder()
        sb.appendLine("WINDE6B CROSS-COUNTRY NAVLOG")
        aircraft?.let {
            sb.appendLine(
                "Aircraft: ${it.name} (${it.tailNumber}) • " +
                    "${it.cruiseTasKt.roundToInt()} KTAS • ${it.fuelBurnGph} GPH",
            )
        }
        sb.appendLine("----------------------------------------")
        var totalNm = 0.0
        var totalMin = 0.0
        var totalGal = 0.0
        legs.forEachIndexed { index, leg ->
            val solved = AviationMath.solveWindTriangle(
                WindTriangleInput(
                    trueCourseDeg = leg.trueCourseDeg,
                    trueAirspeedKt = leg.tasKt,
                    windDirDeg = leg.windDirDeg,
                    windSpeedKt = leg.windSpeedKt,
                    magneticVariationDeg = leg.magVarDeg,
                    distanceNm = leg.distanceNm,
                    fuelBurnGph = leg.fuelBurnGph,
                ),
            )
            totalNm += leg.distanceNm
            totalMin += solved.eteMinutes
            totalGal += solved.fuelRequiredGal
            sb.appendLine(
                "${index + 1}. ${leg.fromIdent}->${leg.toIdent} | TC ${solved.trueCourseDeg}° | " +
                    "MH ${solved.magneticHeadingDeg}° | GS ${solved.groundspeedKt.roundToInt()}kt | " +
                    "${leg.distanceNm.roundToInt()} NM | ${solved.eteMinutes.roundToInt()}m | " +
                    "${String.format(Locale.US, "%.1f", solved.fuelRequiredGal)} gal",
            )
        }
        sb.appendLine("----------------------------------------")
        sb.appendLine(
            "TOTAL: ${totalNm.roundToInt()} NM | ${totalMin.roundToInt()} min | " +
                "${String.format(Locale.US, "%.1f", totalGal)} gal",
        )
        return sb.toString()
    }

    fun buildSanitizedCsv(legs: List<NavlogLegEntity>): String {
        val header = CsvExportSanitizer.formatCsvRow(
            listOf(
                "Leg", "From", "To", "TC_deg", "TAS_kt", "Wind",
                "WCA_deg", "MH_deg", "GS_kt", "Dist_NM", "ETE_min", "Fuel_gal",
            ),
        )
        val rows = legs.mapIndexed { idx, leg ->
            val solved = AviationMath.solveWindTriangle(
                WindTriangleInput(
                    trueCourseDeg = leg.trueCourseDeg,
                    trueAirspeedKt = leg.tasKt,
                    windDirDeg = leg.windDirDeg,
                    windSpeedKt = leg.windSpeedKt,
                    magneticVariationDeg = leg.magVarDeg,
                    distanceNm = leg.distanceNm,
                    fuelBurnGph = leg.fuelBurnGph,
                ),
            )
            CsvExportSanitizer.formatCsvRow(
                listOf(
                    (idx + 1).toString(),
                    leg.fromIdent,
                    leg.toIdent,
                    solved.trueCourseDeg.toString(),
                    leg.tasKt.roundToInt().toString(),
                    "${solved.windDirDeg}/${solved.windSpeedKt}",
                    String.format(Locale.US, "%+.1f", solved.windCorrectionAngleDeg),
                    solved.magneticHeadingDeg.toString(),
                    solved.groundspeedKt.roundToInt().toString(),
                    String.format(Locale.US, "%.1f", leg.distanceNm),
                    String.format(Locale.US, "%.1f", solved.eteMinutes),
                    String.format(Locale.US, "%.2f", solved.fuelRequiredGal),
                ),
            )
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    suspend fun exportJsonBundle(
        profiles: List<AircraftProfileEntity>,
        legs: List<NavlogLegEntity>,
    ): String = withContext(Dispatchers.Default) {
        json.encodeToString(WindE6BBackupBundle(aircraftProfiles = profiles, navlogLegs = legs))
    }

    suspend fun parseImportJson(
        context: Context,
        uri: Uri,
    ): Result<WindE6BBackupBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                readBoundedBytes(stream, CsvExportSanitizer.MAX_IMPORT_BYTES)
            } ?: error("Unable to read selected file.")
            val text = CsvExportSanitizer.validateImportBytes(bytes).getOrThrow()
            val bundle = json.decodeFromString<WindE6BBackupBundle>(text)
            check(bundle.navlogLegs.size <= CsvExportSanitizer.MAX_IMPORT_LEGS) {
                "Backup exceeds maximum ${CsvExportSanitizer.MAX_IMPORT_LEGS} legs limit."
            }
            check(bundle.aircraftProfiles.size <= 100) {
                "Backup exceeds maximum 100 aircraft profiles limit."
            }
            bundle
        }
    }

    private fun readBoundedBytes(stream: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = stream.read(buf)
            if (read <= 0) break
            total += read
            check(total <= maxBytes) { "Import file exceeds 2 MB safety limit" }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    suspend fun generatePdfBriefing(
        context: Context,
        aircraft: AircraftProfileEntity?,
        legs: List<NavlogLegEntity>,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(exportDir, "WindE6B_Navlog_Briefing.pdf")
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.rgb(8, 12, 18)
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 612f, 82f, headerPaint)

            val titlePaint = Paint().apply {
                color = Color.rgb(255, 143, 0)
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint().apply {
                color = Color.WHITE
                textSize = 11f
            }
            canvas.drawText("WINDE6B FLIGHT COMPUTER — CROSS-COUNTRY BRIEFING", 28f, 36f, titlePaint)
            val acLine = aircraft?.let {
                "Aircraft: ${it.name} (${it.tailNumber}) | ${it.cruiseTasKt.roundToInt()} KTAS | " +
                    "${it.fuelBurnGph} GPH | Max XW: ${it.maxCrosswindKt} kt"
            } ?: "Aircraft: Default Profile"
            canvas.drawText(acLine, 28f, 60f, subPaint)

            val bodyPaint = Paint().apply {
                color = Color.rgb(20, 26, 36)
                textSize = 10f
                typeface = Typeface.MONOSPACE
            }
            val boldBodyPaint = Paint().apply {
                color = Color.rgb(0, 118, 133)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }

            var y = 112f
            canvas.drawText("LEG  ROUTE       TC   WCA   MH   GS   DIST   ETE   FUEL", 28f, y, boldBodyPaint)
            y += 18f

            var totalNm = 0.0
            var totalMin = 0.0
            var totalGal = 0.0

            legs.take(24).forEachIndexed { idx, leg ->
                val solved = AviationMath.solveWindTriangle(
                    WindTriangleInput(
                        trueCourseDeg = leg.trueCourseDeg,
                        trueAirspeedKt = leg.tasKt,
                        windDirDeg = leg.windDirDeg,
                        windSpeedKt = leg.windSpeedKt,
                        magneticVariationDeg = leg.magVarDeg,
                        distanceNm = leg.distanceNm,
                        fuelBurnGph = leg.fuelBurnGph,
                    ),
                )
                totalNm += leg.distanceNm
                totalMin += solved.eteMinutes
                totalGal += solved.fuelRequiredGal
                val line = String.format(
                    Locale.US,
                    "%-3d  %-4s->%-4s %03d  %+4.0f  %03d  %3.0f  %5.1f  %4.0fm  %4.1fg",
                    idx + 1,
                    leg.fromIdent.take(4),
                    leg.toIdent.take(4),
                    solved.trueCourseDeg,
                    solved.windCorrectionAngleDeg,
                    solved.magneticHeadingDeg,
                    solved.groundspeedKt,
                    leg.distanceNm,
                    solved.eteMinutes,
                    solved.fuelRequiredGal,
                )
                canvas.drawText(line, 28f, y, bodyPaint)
                y += 16f
            }

            y += 14f
            canvas.drawText(
                String.format(
                    Locale.US,
                    "TOTALS: %.1f NM | %.0f min ETE | %.1f gal (+VFR 30m/45m reserve per FAR 91.151)",
                    totalNm,
                    totalMin,
                    totalGal,
                ),
                28f,
                y,
                boldBodyPaint,
            )

            val footerPaint = Paint().apply {
                color = Color.GRAY
                textSize = 8.5f
            }
            canvas.drawText(
                "Supplemental planning reference only. Verify against official POH and weather briefings.",
                28f,
                762f,
                footerPaint,
            )

            document.finishPage(page)
            FileOutputStream(pdfFile).use { out ->
                document.writeTo(out)
            }
            document.close()

            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        }
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareFileUri(context: Context, title: String, uri: Uri, mimeType: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
