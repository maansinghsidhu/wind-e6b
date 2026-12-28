package com.northfield.winde6b.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class WindTriangleInput(
    val trueCourseDeg: Double = 90.0,
    val trueAirspeedKt: Double = 115.0,
    val windDirDeg: Double = 30.0,
    val windSpeedKt: Double = 22.0,
    val magneticVariationDeg: Double = -12.0,
    val compassDeviationDeg: Double = 1.0,
    val distanceNm: Double = 85.0,
    val fuelBurnGph: Double = 9.2,
)

data class WindTriangleResult(
    val trueCourseDeg: Int,
    val windDirDeg: Int,
    val windSpeedKt: Int,
    val trueAirspeedKt: Double,
    val windCorrectionAngleDeg: Double,
    val trueHeadingDeg: Int,
    val magneticHeadingDeg: Int,
    val compassHeadingDeg: Int,
    val groundspeedKt: Double,
    val eteMinutes: Double,
    val fuelRequiredGal: Double,
    val isWindExceedingTas: Boolean,
)

enum class CrosswindAdvisory {
    SAFE,
    CAUTION,
    LIMIT,
}

data class CrosswindResult(
    val runwayNumber: Int,
    val reciprocalRunwayNumber: Int,
    val runwayHeadingDeg: Int,
    val windAngleOffsetDeg: Int,
    val headwindKt: Double,
    val crosswindKt: Double,
    val gustHeadwindKt: Double?,
    val gustCrosswindKt: Double?,
    val isTailwind: Boolean,
    val crosswindFromRight: Boolean,
    val advisory: CrosswindAdvisory,
)

data class AltitudePerformanceResult(
    val fieldElevationFt: Double,
    val altimeterInHg: Double,
    val altimeterHpa: Double,
    val oatCelsius: Double,
    val dewpointCelsius: Double?,
    val pressureAltitudeFt: Int,
    val isaTempCelsius: Double,
    val isaDeviationCelsius: Double,
    val densityAltitudeFt: Int,
    val cloudBaseAglFt: Int?,
    val takeoffDistanceFactor: Double,
)

object AviationMath {

    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI
    private const val HPA_PER_INHG = 33.86389
    private const val STD_ALTIMETER_INHG = 29.92
    private const val PA_FEET_PER_INHG = 1000.0
    private const val ISA_SEA_LEVEL_C = 15.0
    private const val ISA_LAPSE_C_PER_1000FT = 1.98
    private const val DA_FT_PER_DEG_C = 120.0
    private const val CONVECTIVE_BASE_FT_PER_C = 400.0

    fun normalizeHeading(deg: Double): Int {
        val mod = ((deg % 360.0) + 360.0) % 360.0
        val rounded = mod.roundToInt() % 360
        return if (rounded == 0) 360 else rounded
    }

    fun normalizeAngleSigned(deg: Double): Double {
        var wrapped = ((deg + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        if (wrapped == -180.0) wrapped = 180.0
        return wrapped
    }

    fun inHgToHpa(inHg: Double): Double = inHg * HPA_PER_INHG

    fun hpaToInHg(hpa: Double): Double = hpa / HPA_PER_INHG

    fun celsiusToFahrenheit(c: Double): Double = (c * 9.0 / 5.0) + 32.0

    fun fahrenheitToCelsius(f: Double): Double = (f - 32.0) * 5.0 / 9.0

    fun gallonsToLiters(gal: Double): Double = gal * 3.78541

    fun solveWindTriangle(input: WindTriangleInput): WindTriangleResult {
        val tas = input.trueAirspeedKt.coerceAtLeast(1.0)
        val windSpd = input.windSpeedKt.coerceAtLeast(0.0)
        val tc = normalizeHeading(input.trueCourseDeg)
        val windDir = normalizeHeading(input.windDirDeg)

        val tcRad = tc * DEG_TO_RAD
        val windFromRad = windDir * DEG_TO_RAD
        val angleDiffRad = windFromRad - tcRad

        val rawSinWca = (windSpd / tas) * sin(angleDiffRad)
        val exceedsTas = abs(rawSinWca) >= 1.0
        val clampedSinWca = rawSinWca.coerceIn(-0.9999, 0.9999)
        val wcaRad = asin(clampedSinWca)
        val wcaDeg = wcaRad * RAD_TO_DEG

        val thRaw = tc + wcaDeg
        val th = normalizeHeading(thRaw)
        // Aviation convention: West variation (+), East variation (-): MH = TH + Var
        val mh = normalizeHeading(thRaw + input.magneticVariationDeg)
        val ch = normalizeHeading(thRaw + input.magneticVariationDeg + input.compassDeviationDeg)

        val thRad = thRaw * DEG_TO_RAD
        val gsRaw = tas * cos(wcaRad) - windSpd * cos(windFromRad - tcRad)
        val gsFallback = sqrt(
            max(
                0.0,
                tas * tas + windSpd * windSpd - 2.0 * tas * windSpd * cos(windFromRad - thRad),
            ),
        )
        val gs = max(0.0, if (exceedsTas) gsFallback else gsRaw)

        val distance = input.distanceNm.coerceAtLeast(0.0)
        val burn = input.fuelBurnGph.coerceAtLeast(0.0)
        val eteMin = if (gs > 1.0) (distance / gs) * 60.0 else 0.0
        val fuelGal = (eteMin / 60.0) * burn

        return WindTriangleResult(
            trueCourseDeg = tc,
            windDirDeg = windDir,
            windSpeedKt = windSpd.roundToInt(),
            trueAirspeedKt = tas,
            windCorrectionAngleDeg = wcaDeg,
            trueHeadingDeg = th,
            magneticHeadingDeg = mh,
            compassHeadingDeg = ch,
            groundspeedKt = gs,
            eteMinutes = eteMin,
            fuelRequiredGal = fuelGal,
            isWindExceedingTas = exceedsTas,
        )
    }

    fun computeCrosswind(
        runwayNumber: Int,
        windDirDeg: Double,
        windSpeedKt: Double,
        gustSpeedKt: Double? = null,
    ): CrosswindResult {
        val clampedRwy = ((runwayNumber - 1).mod(36)) + 1
        val reciprocal = ((clampedRwy + 18 - 1) % 36) + 1
        val rwyHdg = clampedRwy * 10
        val windDir = normalizeHeading(windDirDeg)
        val windSpd = windSpeedKt.coerceAtLeast(0.0)

        val diffDeg = normalizeAngleSigned((windDir - rwyHdg).toDouble())
        val diffRad = diffDeg * DEG_TO_RAD

        val headwind = windSpd * cos(diffRad)
        val crosswind = windSpd * sin(diffRad)

        val validGust = gustSpeedKt?.takeIf { it > windSpd }
        val gustHead = validGust?.let { it * cos(diffRad) }
        val gustCross = validGust?.let { it * sin(diffRad) }

        val peakCross = max(abs(crosswind), abs(gustCross ?: 0.0))
        val advisory = when {
            headwind < -10.0 || peakCross > 18.0 -> CrosswindAdvisory.LIMIT
            headwind < -3.0 || peakCross > 12.0 -> CrosswindAdvisory.CAUTION
            else -> CrosswindAdvisory.SAFE
        }

        return CrosswindResult(
            runwayNumber = clampedRwy,
            reciprocalRunwayNumber = reciprocal,
            runwayHeadingDeg = rwyHdg,
            windAngleOffsetDeg = diffDeg.roundToInt(),
            headwindKt = headwind,
            crosswindKt = crosswind,
            gustHeadwindKt = gustHead,
            gustCrosswindKt = gustCross,
            isTailwind = headwind < 0.0,
            crosswindFromRight = crosswind >= 0.0,
            advisory = advisory,
        )
    }

    fun computeAltitudePerformance(
        fieldElevationFt: Double,
        altimeterInHg: Double,
        oatCelsius: Double,
        dewpointCelsius: Double? = null,
    ): AltitudePerformanceResult {
        val clampedAlt = altimeterInHg.coerceIn(26.0, 32.0)
        val pa = fieldElevationFt + (STD_ALTIMETER_INHG - clampedAlt) * PA_FEET_PER_INHG
        val isaTemp = ISA_SEA_LEVEL_C - (ISA_LAPSE_C_PER_1000FT * (pa / 1000.0))
        val isaDev = oatCelsius - isaTemp
        val da = pa + (DA_FT_PER_DEG_C * isaDev)

        val cloudBase = dewpointCelsius?.let { dp ->
            val spread = (oatCelsius - dp).coerceAtLeast(0.0)
            (spread * CONVECTIVE_BASE_FT_PER_C).roundToInt()
        }

        // Standard Koch-style approximation: ~12% takeoff distance penalty per 1,000 ft DA above sea level
        val daThousands = max(0.0, da / 1000.0)
        val takeoffFactor = 1.0 + (daThousands * 0.12)

        return AltitudePerformanceResult(
            fieldElevationFt = fieldElevationFt,
            altimeterInHg = clampedAlt,
            altimeterHpa = inHgToHpa(clampedAlt),
            oatCelsius = oatCelsius,
            dewpointCelsius = dewpointCelsius,
            pressureAltitudeFt = pa.roundToInt(),
            isaTempCelsius = isaTemp,
            isaDeviationCelsius = isaDev,
            densityAltitudeFt = da.roundToInt(),
            cloudBaseAglFt = cloudBase,
            takeoffDistanceFactor = takeoffFactor,
        )
    }

    fun computeTasFromIas(indicatedAirspeedKt: Double, pressureAltFt: Double, oatCelsius: Double): Double {
        val ias = indicatedAirspeedKt.coerceAtLeast(0.0)
        // Standard pressure ratio delta and temperature ratio theta
        val paClamped = pressureAltFt.coerceIn(-2000.0, 45000.0)
        val pressureRatio = (1.0 - 6.8755856e-6 * paClamped).pow(5.2558797)
        val tempKelvin = (oatCelsius + 273.15).coerceAtLeast(180.0)
        val stdTempKelvin = 288.15
        val densityRatio = (pressureRatio * stdTempKelvin) / tempKelvin
        return if (densityRatio > 0.05) ias / sqrt(densityRatio) else ias
    }
}
