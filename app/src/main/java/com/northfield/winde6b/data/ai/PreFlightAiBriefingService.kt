package com.northfield.winde6b.data.ai

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import com.northfield.winde6b.domain.AviationMath
import com.northfield.winde6b.domain.DecodedMetarTaf
import com.northfield.winde6b.domain.FlightCategory
import com.northfield.winde6b.domain.MetarTafParser
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class OralQuestionItem(
    val question: String,
    val expectedBriefAnswer: String,
)

@Serializable
data class AiBriefingPayload(
    val overallRisk: String,
    val weatherSummary: String,
    val icingAssessment: String,
    val crosswindAssessment: String,
    val densityAltitudeCallout: String,
    val checkrideOralPrompts: List<OralQuestionItem>,
)

data class BriefingResult(
    val payload: AiBriefingPayload,
    val sourceLabel: String,
)

class PreFlightAiBriefingService(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun generateBriefing(
        rawMetarOrTaf: String,
        routeSummary: String,
        runwayNumber: Int,
        fieldElevationFt: Double,
    ): BriefingResult = withContext(Dispatchers.IO) {
        val decoded = MetarTafParser.parse(rawMetarOrTaf)
        val canUseFirebase = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

        if (canUseFirebase) {
            val remote = runCatching {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = "gemini-2.5-flash",
                    generationConfig = generationConfig {
                        responseMimeType = "application/json"
                        temperature = 0.25f
                    },
                )
                val prompt = buildPrompt(rawMetarOrTaf, routeSummary, runwayNumber, fieldElevationFt, decoded)
                val response = model.generateContent(prompt)
                val rawText = response.text?.trim().orEmpty()
                val cleanedJson = rawText
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                json.decodeFromString<AiBriefingPayload>(cleanedJson)
            }.getOrNull()

            if (remote != null) {
                return@withContext BriefingResult(
                    payload = remote,
                    sourceLabel = "Gemini 2.5 Flash Live",
                )
            }
        }

        BriefingResult(
            payload = buildDeterministicBriefing(decoded, routeSummary, runwayNumber, fieldElevationFt),
            sourceLabel = "Offline Aviation Rules Engine",
        )
    }

    fun buildDeterministicBriefing(
        decoded: DecodedMetarTaf,
        routeSummary: String,
        runwayNumber: Int,
        fieldElevationFt: Double,
    ): AiBriefingPayload {
        val altInHg = decoded.altimeterInHg ?: 29.92
        val oat = (decoded.temperatureC ?: 15).toDouble()
        val daResult = AviationMath.computeAltitudePerformance(
            fieldElevationFt = fieldElevationFt,
            altimeterInHg = altInHg,
            oatCelsius = oat,
            dewpointCelsius = decoded.dewpointC?.toDouble(),
        )

        val xwindResult = if (decoded.windDirectionDeg != null && decoded.windSpeedKt != null) {
            AviationMath.computeCrosswind(
                runwayNumber = runwayNumber,
                windDirDeg = decoded.windDirectionDeg.toDouble(),
                windSpeedKt = decoded.windSpeedKt.toDouble(),
                gustSpeedKt = decoded.windGustKt?.toDouble(),
            )
        } else {
            null
        }

        val rwyStr = runwayNumber.toString().padStart(2, '0')
        val freezingLevelRisk = buildIcingCallout(decoded, oat, routeSummary)
        val crosswindCallout = buildCrosswindCallout(xwindResult, runwayNumber, rwyStr)
        val spread = if (decoded.temperatureC != null && decoded.dewpointC != null) {
            decoded.temperatureC - decoded.dewpointC
        } else {
            null
        }

        val overallRisk = when {
            decoded.flightCategory in setOf(FlightCategory.IFR, FlightCategory.LIFR) ||
                freezingLevelRisk.startsWith("HIGH") -> "ELEVATED"
            decoded.flightCategory == FlightCategory.MVFR ||
                daResult.densityAltitudeFt > fieldElevationFt + 2000 -> "MODERATE"
            else -> "LOW"
        }

        val weatherSummary = buildString {
            append("${decoded.stationId} ${decoded.flightCategory.name}")
            decoded.ceilingAglFt?.let { append(" • Ceiling $it ft AGL") }
            append(" • Vis ${decoded.visibilityDisplay}")
            if (spread != null && spread <= 3) {
                append(" • Narrow T/Td spread (${spread}°C): fog/mist formation likely.")
            }
        }

        val takeoffFactorFmt = String.format(Locale.US, "%.2f", daResult.takeoffDistanceFactor)
        val isaSign = if (daResult.isaDeviationCelsius >= 0) "+" else ""
        val daCallout = "PA ${daResult.pressureAltitudeFt} ft • DA ${daResult.densityAltitudeFt} ft " +
            "(ISA $isaSign${daResult.isaDeviationCelsius.roundToInt()}°C) • " +
            "Est. takeoff roll ${takeoffFactorFmt}x sea-level."

        val oralQuestions = listOf(
            OralQuestionItem(
                question = "With ${decoded.stationId} DA at ${daResult.densityAltitudeFt} ft, " +
                    "how do you adjust climb & mixture?",
                expectedBriefAnswer = "Lean for max RPM/best power on high-DA runways per POH, " +
                    "expect longer ground roll (${takeoffFactorFmt}x), and lower TAS-corrected climb gradient.",
            ),
            OralQuestionItem(
                question = "What defines ${decoded.flightCategory.name} minimums and which alternate rules apply?",
                expectedBriefAnswer = "VFR: >3000 ft & >5 SM; MVFR: 1000-3000 ft or 3-5 SM; " +
                    "IFR: 500-<1000 ft or 1-<3 SM; LIFR: <500 ft or <1 SM (1-2-3 IFR alternate rule).",
            ),
            OralQuestionItem(
                question = "How do crosswind gusts on RWY $rwyStr change approach speed?",
                expectedBriefAnswer = "Add half the gust factor to Vref/final approach speed, " +
                    "hold crab or wing-low into the wind, and verify POH max demonstrated crosswind.",
            ),
        )

        return AiBriefingPayload(
            overallRisk = overallRisk,
            weatherSummary = weatherSummary,
            icingAssessment = freezingLevelRisk,
            crosswindAssessment = crosswindCallout,
            densityAltitudeCallout = daCallout,
            checkrideOralPrompts = oralQuestions,
        )
    }

    private fun buildIcingCallout(
        decoded: DecodedMetarTaf,
        oat: Double,
        routeSummary: String,
    ): String {
        val hasMoisture = decoded.weatherPhenomena.any {
            it.contains("RA") || it.contains("DZ") || it.contains("SN") ||
                it.contains("FZ") || it.contains("FG") || it.contains("BR")
        }
        val wxTokens = decoded.weatherPhenomena.joinToString(" ")
        val tempC = decoded.temperatureC
        return when {
            decoded.weatherPhenomena.any { it.contains("FZ") } ->
                "HIGH: Freezing precipitation reported ($wxTokens). Avoid flight in visible moisture."
            tempC != null && tempC <= 2 && (hasMoisture || decoded.ceilingAglFt != null) ->
                "MODERATE: Surface temp ${tempC}°C with clouds/moisture indicates " +
                    "low freezing level and structural icing risk."
            else ->
                "LOW: Surface temp ${tempC ?: "--"}°C; monitor freezing level " +
                    "(~${((oat / 2.0) * 1000).roundToInt()} ft AGL) along $routeSummary."
        }
    }

    private fun buildCrosswindCallout(
        xwindResult: com.northfield.winde6b.domain.CrosswindResult?,
        runwayNumber: Int,
        rwyStr: String,
    ): String {
        if (xwindResult == null) {
            return "Surface wind light/variable; verify windsock and AWOS before takeoff on RWY $rwyStr."
        }
        val side = if (xwindResult.crosswindFromRight) "right" else "left"
        val gustNote = xwindResult.gustCrosswindKt?.let { " (gusts ${abs(it).roundToInt()} kt)" } ?: ""
        val flow = if (xwindResult.isTailwind) {
            "TAILWIND ${abs(xwindResult.headwindKt).roundToInt()} kt"
        } else {
            "Headwind ${xwindResult.headwindKt.roundToInt()} kt"
        }
        return "RWY $rwyStr (${runwayNumber * 10}°): " +
            "${abs(xwindResult.crosswindKt).roundToInt()} kt from $side$gustNote, " +
            "$flow [${xwindResult.advisory.name}]."
    }

    private fun buildPrompt(
        rawMetarOrTaf: String,
        routeSummary: String,
        runwayNumber: Int,
        fieldElevationFt: Double,
        decoded: DecodedMetarTaf,
    ): String = """
        You are an FAA CFI / CFII checkride examiner and flight weather briefer.
        Analyze this aviation weather report and route inputs, returning ONLY valid JSON matching:
        {
          "overallRisk": "LOW|MODERATE|ELEVATED",
          "weatherSummary": "concise 1-2 sentence summary",
          "icingAssessment": "concise icing/freezing level callout",
          "crosswindAssessment": "concise RWY crosswind & gust assessment",
          "densityAltitudeCallout": "concise DA & takeoff distance impact",
          "checkrideOralPrompts": [
            {"question": "...", "expectedBriefAnswer": "..."},
            {"question": "...", "expectedBriefAnswer": "..."},
            {"question": "...", "expectedBriefAnswer": "..."}
          ]
        }
        Route: $routeSummary
        Planned Runway: $runwayNumber
        Field Elevation: ${fieldElevationFt.roundToInt()} ft MSL
        Offline Decoded Category: ${decoded.flightCategory.name}
        Raw Report: $rawMetarOrTaf
    """.trimIndent()
}
