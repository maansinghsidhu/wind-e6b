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
        "^(?:\\+|-|VC)?(?:MI|PR|BC|DR|BL|SH|TS|FZ)?(?:DZ|RA|SN|SG|IC|PL|GR|GS|UP|BR|FG|FU|VA|DU|SA|HZ|PY|PO|SQ|FC|SS|DS)+$",
    )
    private val TAF_SPLIT_REGEX = Regex("(?=\\b(?:FM\\d{6}|TEMPO|BECMG|PROB\\d{2})\\b)")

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

        var idx = 0
        var reportType = "METAR"
        if (idx < headerTokens.size && headerTokens[idx] in setOf("METAR", "SPECI", "TAF")) {
            reportType = headerTokens[idx]
            idx++
            if (reportType == "TAF" && idx < headerTokens.size && headerTokens[idx] in setOf("AMD", "COR")) {
                idx++
            }
        }

        var stationId = "----"
        if (idx < headerTokens.size && STATION_REGEX.matches(headerTokens[idx])) {
            stationId = headerTokens[idx]
            idx++
        }

        var obsTime = "--"
        if (idx < headerTokens.size && TIME_REGEX.matches(headerTokens[idx])) {
            obsTime = headerTokens[idx]
            idx++
        }

        var isAuto = false
        var windDir: Int? = null
        var windVar = false
        var windSpeedKt: Int? = null
        var windGustKt: Int? = null
        var windSector: String? = null
        var visSm: Double? = null
        var visDisplay = "--"
        val wxList = mutableListOf<String>()
        val clouds = mutableListOf<CloudLayer>()
        var tempC: Int? = null
        var dewC: Int? = null
        var altInHg: Double? = null
        var altHpa: Int? = null

        while (idx < headerTokens.size) {
            val tok = headerTokens[idx]
            when {
                tok == "AUTO" -> isAuto = true
                tok == "COR" -> Unit
                Regex("^\\d{4}/\\d{4}$").matches(tok) -> {
                    if (obsTime == "--") obsTime = tok
                }
                WIND_REGEX.matches(tok) -> {
                    val m = WIND_REGEX.matchEntire(tok)!!.groupValues
                    if (m[1] == "VRB") {
                        windVar = true
                    } else {
                        windDir = m[1].toIntOrNull()
                    }
                    val factor = if (m[4] == "MPS") 1.94384 else 1.0
                    windSpeedKt = m[2].toIntOrNull()?.let { (it * factor).roundToInt() }
                    windGustKt = m[3].takeIf { it.isNotEmpty() }?.toIntOrNull()?.let { (it * factor).roundToInt() }
                }
                VAR_WIND_REGEX.matches(tok) -> windSector = tok
                tok == "CAVOK" -> {
                    visSm = 10.0
                    visDisplay = "CAVOK (>10 km)"
                    clouds.add(CloudLayer("CAVOK", null))
                }
                tok.matches(Regex("^\\d+$")) && idx + 1 < headerTokens.size &&
                    VIS_FRACTION_REGEX.matches(headerTokens[idx + 1]) -> {
                    val whole = tok.toDoubleOrNull() ?: 0.0
                    val nextTok = headerTokens[idx + 1]
                    val fm = VIS_FRACTION_REGEX.matchEntire(nextTok)!!.groupValues
                    val num = fm[2].toDoubleOrNull() ?: 0.0
                    val den = fm[3].toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
                    visSm = whole + (num / den)
                    visDisplay = "$tok $nextTok"
                    idx++
                }
                VIS_FRACTION_REGEX.matches(tok) -> {
                    val fm = VIS_FRACTION_REGEX.matchEntire(tok)!!.groupValues
                    val num = fm[2].toDoubleOrNull() ?: 0.0
                    val den = fm[3].toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
                    visSm = num / den
                    visDisplay = tok
                }
                VIS_WHOLE_REGEX.matches(tok) -> {
                    val wm = VIS_WHOLE_REGEX.matchEntire(tok)!!.groupValues
                    visSm = wm[2].toDoubleOrNull()
                    visDisplay = tok
                }
                VIS_METRIC_REGEX.matches(tok) && visSm == null && !tok.startsWith("20") -> {
                    val meters = tok.toDoubleOrNull()
                    if (meters != null) {
                        visSm = meters / 1609.34
                        visDisplay = if (meters >= 9999.0) "10+ km" else "${meters.roundToInt()} m"
                    }
                }
                CLEAR_SKY_REGEX.matches(tok) -> clouds.add(CloudLayer(tok, null))
                CLOUD_REGEX.matches(tok) -> {
                    val cm = CLOUD_REGEX.matchEntire(tok)!!.groupValues
                    val base = cm[2].toIntOrNull()?.times(100)
                    val mod = cm[3].takeIf { it.isNotEmpty() }
                    clouds.add(CloudLayer(cm[1], base, mod))
                }
                TEMP_DEW_REGEX.matches(tok) -> {
                    val tm = TEMP_DEW_REGEX.matchEntire(tok)!!.groupValues
                    tempC = parseSignedAviationTemp(tm[1])
                    dewC = tm[2].takeIf { it.isNotEmpty() }?.let { parseSignedAviationTemp(it) }
                }
                ALTIMETER_INHG_REGEX.matches(tok) -> {
                    val raw = ALTIMETER_INHG_REGEX.matchEntire(tok)!!.groupValues[1].toIntOrNull()
                    if (raw != null) {
                        altInHg = raw / 100.0
                        altHpa = AviationMath.inHgToHpa(altInHg).roundToInt()
                    }
                }
                ALTIMETER_HPA_REGEX.matches(tok) -> {
                    val raw = ALTIMETER_HPA_REGEX.matchEntire(tok)!!.groupValues[1].toIntOrNull()
                    if (raw != null) {
                        altHpa = raw
                        altInHg = AviationMath.hpaToInHg(raw.toDouble())
                    }
                }
                WX_REGEX.matches(tok) -> wxList.add(tok)
            }
            idx++
        }

        val ceiling = clouds
            .filter { it.coverage in setOf("BKN", "OVC", "VV") && it.baseAglFt != null }
            .mapNotNull { it.baseAglFt }
            .minOrNull()

        val category = classifyFlightCategory(ceiling, visSm)
        val tafPeriods = if (tafChunks.size > 1) {
            tafChunks.drop(1).map { parseTafPeriod(it) }
        } else {
            emptyList()
        }

        return DecodedMetarTaf(
            rawText = cleaned,
            reportType = reportType,
            stationId = stationId,
            observationTimeUtc = obsTime,
            isAutomated = isAuto,
            windDirectionDeg = windDir,
            isWindVariable = windVar,
            windSpeedKt = windSpeedKt,
            windGustKt = windGustKt,
            windVariableSector = windSector,
            visibilitySm = visSm,
            visibilityDisplay = visDisplay,
            weatherPhenomena = wxList,
            cloudLayers = clouds,
            ceilingAglFt = ceiling,
            temperatureC = tempC,
            dewpointC = dewC,
            altimeterInHg = altInHg,
            altimeterHpa = altHpa,
            flightCategory = category,
            remarks = remarks,
            tafPeriods = tafPeriods,
        )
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
