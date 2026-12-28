package com.northfield.winde6b.domain

import java.util.Locale
import kotlin.math.roundToInt

enum class FlightCategory {
    VFR,
    MVFR,
    IFR,
    LIFR,
    UNKNOWN,
}

data class CloudLayer(
    val coverage: String,
    val baseAglFt: Int?,
    val modifier: String? = null,
)

data class TafPeriod(
    val indicator: String,
    val rawSegment: String,
    val windSummary: String?,
    val visibilityText: String?,
    val weatherTokens: List<String>,
)

data class DecodedMetarTaf(
    val rawText: String,
    val reportType: String,
    val stationId: String,
    val observationTimeUtc: String,
    val isAutomated: Boolean,
    val windDirectionDeg: Int?,
    val isWindVariable: Boolean,
    val windSpeedKt: Int?,
    val windGustKt: Int?,
    val windVariableSector: String?,
    val visibilitySm: Double?,
    val visibilityDisplay: String,
    val weatherPhenomena: List<String>,
    val cloudLayers: List<CloudLayer>,
    val ceilingAglFt: Int?,
    val temperatureC: Int?,
    val dewpointC: Int?,
    val altimeterInHg: Double?,
    val altimeterHpa: Int?,
    val flightCategory: FlightCategory,
    val remarks: String?,
    val tafPeriods: List<TafPeriod>,
)

object MetarTafParser {

    private val STATION_REGEX = Regex("^[A-Z0-9]{4}$")
    private val TIME_REGEX = Regex("^(\\d{6}Z)$")
    private val WIND_REGEX = Regex("^(\\d{3}|VRB)(\\d{2,3})(?:G(\\d{2,3}))?(KT|MPS)$")
    private val VAR_WIND_REGEX = Regex("^(\\d{3}V\\d{3})$")
    private val ALTIMETER_INHG_REGEX = Regex("^A(\\d{4})$")
    private val ALTIMETER_HPA_REGEX = Regex("^Q(\\d{4})$")
    private val TEMP_DEW_REGEX = Regex("^(M?\\d{2})/(M?\\d{2})?$")
    private val CLOUD_REGEX = Regex("^(FEW|SCT|BKN|OVC|VV)(\\d{3}|///)(CB|TCU)?$")
    private val CLEAR_SKY_REGEX = Regex("^(SKC|CLR|NSC|NCD|CAVOK)$")
    private val VIS_FRACTION_REGEX = Regex("^(M)?(\\d+)/(\\d+)SM$")
    private val VIS_WHOLE_REGEX = Regex("^(P)?(\\d+)SM$")
    private val VIS_METRIC_REGEX = Regex("^(\\d{4})$")
    private val WX_REGEX = Regex(
        "^(?:\\+|-|VC)?(?:MI|PR|BC|DR|BL|SH|TS|FZ)?(?:DZ|RA|SN|SG|IC|PL|GR|GS|UP|" +
            "BR|FG|FU|VA|DU|SA|HZ|PY|PO|SQ|FC|SS|DS)+$",
    )
    private val TAF_SPLIT_REGEX = Regex("(?=\\b(?:FM\\d{6}|TEMPO|BECMG|PROB\\d{2})\\b)")

    private class ParseAccumulator {
        var reportType: String = "METAR"
        var stationId: String = "----"
        var obsTime: String = "--"
        var isAuto: Boolean = false
        var windDir: Int? = null
        var windVar: Boolean = false
        var windSpeedKt: Int? = null
        var windGustKt: Int? = null
        var windSector: String? = null
        var visSm: Double? = null
        var visDisplay: String = "--"
        val wxList: MutableList<String> = mutableListOf()
        val clouds: MutableList<CloudLayer> = mutableListOf()
        var tempC: Int? = null
        var dewC: Int? = null
        var altInHg: Double? = null
        var altHpa: Int? = null
    }

    fun parse(rawInput: String): DecodedMetarTaf {
        val cleaned = rawInput
            .trim()
            .replace("\r", " ")
            .replace("\n", " ")
            .replace(Regex("\\s+"), " ")
            .uppercase(Locale.US)

        if (cleaned.isEmpty()) {
            return emptyReport(rawInput)
        }

        val rmkIndex = cleaned.indexOf(" RMK ")
        val mainBody = if (rmkIndex >= 0) cleaned.substring(0, rmkIndex) else cleaned
        val remarks = if (rmkIndex >= 0) cleaned.substring(rmkIndex + 5).trim() else null

        val tafChunks = if (mainBody.startsWith("TAF")) {
            mainBody.split(TAF_SPLIT_REGEX).map { it.trim() }.filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        val headerTokens = (tafChunks.firstOrNull() ?: mainBody).split(" ").filter { it.isNotEmpty() }

        val acc = ParseAccumulator()
        var idx = parseHeaderTokens(headerTokens, acc)
        while (idx < headerTokens.size) {
            idx += parseBodyToken(headerTokens, idx, acc)
        }

        val ceiling = acc.clouds
            .filter { it.coverage in setOf("BKN", "OVC", "VV") && it.baseAglFt != null }
            .mapNotNull { it.baseAglFt }
            .minOrNull()

        val category = classifyFlightCategory(ceiling, acc.visSm)
        val tafPeriods = if (tafChunks.size > 1) {
            tafChunks.drop(1).map { parseTafPeriod(it) }
        } else {
            emptyList()
        }

        return DecodedMetarTaf(
            rawText = cleaned,
            reportType = acc.reportType,
            stationId = acc.stationId,
            observationTimeUtc = acc.obsTime,
            isAutomated = acc.isAuto,
            windDirectionDeg = acc.windDir,
            isWindVariable = acc.windVar,
            windSpeedKt = acc.windSpeedKt,
            windGustKt = acc.windGustKt,
            windVariableSector = acc.windSector,
            visibilitySm = acc.visSm,
            visibilityDisplay = acc.visDisplay,
            weatherPhenomena = acc.wxList,
            cloudLayers = acc.clouds,
            ceilingAglFt = ceiling,
            temperatureC = acc.tempC,
            dewpointC = acc.dewC,
            altimeterInHg = acc.altInHg,
            altimeterHpa = acc.altHpa,
            flightCategory = category,
            remarks = remarks,
            tafPeriods = tafPeriods,
        )
    }

    private fun parseHeaderTokens(tokens: List<String>, acc: ParseAccumulator): Int {
        var idx = 0
        if (idx < tokens.size && tokens[idx] in setOf("METAR", "SPECI", "TAF")) {
            acc.reportType = tokens[idx]
            idx++
            if (acc.reportType == "TAF" && idx < tokens.size && tokens[idx] in setOf("AMD", "COR")) {
                idx++
            }
        }
        if (idx < tokens.size && STATION_REGEX.matches(tokens[idx])) {
            acc.stationId = tokens[idx]
            idx++
        }
        if (idx < tokens.size && TIME_REGEX.matches(tokens[idx])) {
            acc.obsTime = tokens[idx]
            idx++
        }
        return idx
    }

    private fun parseBodyToken(tokens: List<String>, idx: Int, acc: ParseAccumulator): Int {
        val tok = tokens[idx]
        if (tok == "AUTO") {
            acc.isAuto = true
            return 1
        }
        if (tok == "COR") return 1
        if (Regex("^\\d{4}/\\d{4}$").matches(tok)) {
            if (acc.obsTime == "--") acc.obsTime = tok
            return 1
        }
        if (WIND_REGEX.matches(tok)) {
            parseWindToken(tok, acc)
            return 1
        }
        if (VAR_WIND_REGEX.matches(tok)) {
            acc.windSector = tok
            return 1
        }
        if (tok == "CAVOK") {
            acc.visSm = 10.0
            acc.visDisplay = "CAVOK (>10 km)"
            acc.clouds.add(CloudLayer("CAVOK", null))
            return 1
        }
        val visConsumed = parseVisibilityToken(tokens, idx, acc)
        if (visConsumed > 0) return visConsumed
        parseSkyOrConditionToken(tok, acc)
        return 1
    }

    private fun parseWindToken(tok: String, acc: ParseAccumulator) {
        val m = WIND_REGEX.matchEntire(tok)!!.groupValues
        if (m[1] == "VRB") {
            acc.windVar = true
        } else {
            acc.windDir = m[1].toIntOrNull()
        }
        val factor = if (m[4] == "MPS") 1.94384 else 1.0
        acc.windSpeedKt = m[2].toIntOrNull()?.let { (it * factor).roundToInt() }
        acc.windGustKt = m[3].takeIf { it.isNotEmpty() }?.toIntOrNull()?.let { (it * factor).roundToInt() }
    }

    private fun parseVisibilityToken(tokens: List<String>, idx: Int, acc: ParseAccumulator): Int {
        val tok = tokens[idx]
        val isWholeDigits = tok.matches(Regex("^\\d+$"))
        val hasNextFraction = idx + 1 < tokens.size && VIS_FRACTION_REGEX.matches(tokens[idx + 1])
        if (isWholeDigits && hasNextFraction) {
            val whole = tok.toDoubleOrNull() ?: 0.0
            val nextTok = tokens[idx + 1]
            acc.visSm = whole + parseFractionSm(nextTok)
            acc.visDisplay = "$tok $nextTok"
            return 2
        }
        if (VIS_FRACTION_REGEX.matches(tok)) {
            acc.visSm = parseFractionSm(tok)
            acc.visDisplay = tok
            return 1
        }
        if (VIS_WHOLE_REGEX.matches(tok)) {
            val wm = VIS_WHOLE_REGEX.matchEntire(tok)!!.groupValues
            acc.visSm = wm[2].toDoubleOrNull()
            acc.visDisplay = tok
            return 1
        }
        if (VIS_METRIC_REGEX.matches(tok) && acc.visSm == null && !tok.startsWith("20")) {
            val meters = tok.toDoubleOrNull() ?: return 0
            acc.visSm = meters / 1609.34
            acc.visDisplay = if (meters >= 9999.0) "10+ km" else "${meters.roundToInt()} m"
            return 1
        }
        return 0
    }

    private fun parseFractionSm(tok: String): Double {
        val fm = VIS_FRACTION_REGEX.matchEntire(tok)!!.groupValues
        val num = fm[2].toDoubleOrNull() ?: 0.0
        val den = fm[3].toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
        return num / den
    }

    private fun parseSkyOrConditionToken(tok: String, acc: ParseAccumulator) {
        when {
            CLEAR_SKY_REGEX.matches(tok) -> acc.clouds.add(CloudLayer(tok, null))
            CLOUD_REGEX.matches(tok) -> {
                val cm = CLOUD_REGEX.matchEntire(tok)!!.groupValues
                val base = cm[2].toIntOrNull()?.times(100)
                val mod = cm[3].takeIf { it.isNotEmpty() }
                acc.clouds.add(CloudLayer(cm[1], base, mod))
            }
            TEMP_DEW_REGEX.matches(tok) -> {
                val tm = TEMP_DEW_REGEX.matchEntire(tok)!!.groupValues
                acc.tempC = parseSignedAviationTemp(tm[1])
                acc.dewC = tm[2].takeIf { it.isNotEmpty() }?.let { parseSignedAviationTemp(it) }
            }
            ALTIMETER_INHG_REGEX.matches(tok) -> {
                val raw = ALTIMETER_INHG_REGEX.matchEntire(tok)!!.groupValues[1].toIntOrNull() ?: return
                val inHg = raw / 100.0
                acc.altInHg = inHg
                acc.altHpa = AviationMath.inHgToHpa(inHg).roundToInt()
            }
            ALTIMETER_HPA_REGEX.matches(tok) -> {
                val raw = ALTIMETER_HPA_REGEX.matchEntire(tok)!!.groupValues[1].toIntOrNull() ?: return
                acc.altHpa = raw
                acc.altInHg = AviationMath.hpaToInHg(raw.toDouble())
            }
            WX_REGEX.matches(tok) -> acc.wxList.add(tok)
        }
    }

    fun classifyFlightCategory(ceilingFt: Int?, visibilitySm: Double?): FlightCategory {
        if (ceilingFt == null && visibilitySm == null) return FlightCategory.UNKNOWN
        val ceil = ceilingFt ?: Int.MAX_VALUE
        val vis = visibilitySm ?: Double.MAX_VALUE
        return when {
            ceil < 500 || vis < 1.0 -> FlightCategory.LIFR
            ceil < 1000 || vis < 3.0 -> FlightCategory.IFR
            ceil <= 3000 || vis <= 5.0 -> FlightCategory.MVFR
            else -> FlightCategory.VFR
        }
    }

    private fun parseSignedAviationTemp(token: String): Int? {
        return if (token.startsWith("M")) {
            token.drop(1).toIntOrNull()?.let { -it }
        } else {
            token.toIntOrNull()
        }
    }

    private fun parseTafPeriod(segment: String): TafPeriod {
        val tokens = segment.split(" ").filter { it.isNotEmpty() }
        val indicator = tokens.firstOrNull() ?: "TREND"
        val windTok = tokens.firstOrNull { WIND_REGEX.matches(it) }
        val visTok = tokens.firstOrNull {
            VIS_WHOLE_REGEX.matches(it) || VIS_FRACTION_REGEX.matches(it) || it == "CAVOK" || it == "P6SM"
        }
        val wx = tokens.filter { WX_REGEX.matches(it) }
        return TafPeriod(
            indicator = indicator,
            rawSegment = segment,
            windSummary = windTok,
            visibilityText = visTok,
            weatherTokens = wx,
        )
    }

    private fun emptyReport(raw: String): DecodedMetarTaf = DecodedMetarTaf(
        rawText = raw,
        reportType = "METAR",
        stationId = "----",
        observationTimeUtc = "--",
        isAutomated = false,
        windDirectionDeg = null,
        isWindVariable = false,
        windSpeedKt = null,
        windGustKt = null,
        windVariableSector = null,
        visibilitySm = null,
        visibilityDisplay = "--",
        weatherPhenomena = emptyList(),
        cloudLayers = emptyList(),
        ceilingAglFt = null,
        temperatureC = null,
        dewpointC = null,
        altimeterInHg = null,
        altimeterHpa = null,
        flightCategory = FlightCategory.UNKNOWN,
        remarks = null,
        tafPeriods = emptyList(),
    )
}
