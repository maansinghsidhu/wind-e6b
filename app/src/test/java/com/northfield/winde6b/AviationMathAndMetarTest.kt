package com.northfield.winde6b

import com.northfield.winde6b.domain.AviationMath
import com.northfield.winde6b.domain.CrosswindAdvisory
import com.northfield.winde6b.domain.CsvExportSanitizer
import com.northfield.winde6b.domain.FlightCategory
import com.northfield.winde6b.domain.MetarTafParser
import com.northfield.winde6b.domain.WindTriangleInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AviationMathAndMetarTest {

    @Test
    fun windTriangle_directHeadwind_zeroWcaAndReducedGs() {
        val result = AviationMath.solveWindTriangle(
            WindTriangleInput(
                trueCourseDeg = 360.0,
                trueAirspeedKt = 120.0,
                windDirDeg = 360.0,
                windSpeedKt = 20.0,
                magneticVariationDeg = 0.0,
                compassDeviationDeg = 0.0,
                distanceNm = 100.0,
                fuelBurnGph = 10.0,
            ),
        )
        assertEquals(0.0, result.windCorrectionAngleDeg, 0.1)
        assertEquals(360, result.trueHeadingDeg)
        assertEquals(100.0, result.groundspeedKt, 0.5)
        assertEquals(60.0, result.eteMinutes, 0.5)
        assertEquals(10.0, result.fuelRequiredGal, 0.1)
        assertFalse(result.isWindExceedingTas)
    }

    @Test
    fun windTriangle_directRightCrosswind_correctRightWca() {
        val result = AviationMath.solveWindTriangle(
            WindTriangleInput(
                trueCourseDeg = 360.0,
                trueAirspeedKt = 120.0,
                windDirDeg = 90.0,
                windSpeedKt = 30.0,
                magneticVariationDeg = -10.0,
                compassDeviationDeg = 2.0,
            ),
        )
        assertTrue(result.windCorrectionAngleDeg > 13.0)
        assertTrue(result.trueHeadingDeg in 14..16)
        assertEquals(AviationMath.normalizeHeading(result.trueHeadingDeg - 10.0), result.magneticHeadingDeg)
        assertTrue(result.groundspeedKt < 120.0)
    }

    @Test
    fun windTriangle_windExceedsTas_flagsSafelyWithoutNaN() {
        val result = AviationMath.solveWindTriangle(
            WindTriangleInput(
                trueCourseDeg = 90.0,
                trueAirspeedKt = 50.0,
                windDirDeg = 180.0,
                windSpeedKt = 75.0,
            ),
        )
        assertTrue(result.isWindExceedingTas)
        assertFalse(result.groundspeedKt.isNaN())
        assertFalse(result.windCorrectionAngleDeg.isNaN())
    }

    @Test
    fun crosswind_90DegreeRightWind_allCrosswindAndCautionOrLimit() {
        val result = AviationMath.computeCrosswind(
            runwayNumber = 27,
            windDirDeg = 360.0,
            windSpeedKt = 20.0,
            gustSpeedKt = 28.0,
        )
        assertEquals(9, result.reciprocalRunwayNumber)
        assertEquals(0.0, result.headwindKt, 0.2)
        assertEquals(20.0, result.crosswindKt, 0.2)
        assertTrue(result.crosswindFromRight)
        assertEquals(CrosswindAdvisory.LIMIT, result.advisory)
        assertEquals(28.0, result.gustCrosswindKt ?: 0.0, 0.2)
    }

    @Test
    fun densityAltitude_hotHighDay_exceedsFieldElevation() {
        val res = AviationMath.computeAltitudePerformance(
            fieldElevationFt = 5434.0,
            altimeterInHg = 29.82,
            oatCelsius = 32.0,
            dewpointCelsius = -2.0,
        )
        assertTrue(res.pressureAltitudeFt > 5434)
        assertTrue(res.densityAltitudeFt > 8000)
        assertTrue(res.takeoffDistanceFactor > 1.9)
        assertNotNull(res.cloudBaseAglFt)
    }

    @Test
    fun metarParser_ifrWithNegativeTempsAndFractionalVis_decodesAccurately() {
        val raw = "METAR KJFK 181751Z 06018G26KT 1 1/2SM -RA BR BKN007 OVC014 M04/M06 A2964 RMK AO2"
        val parsed = MetarTafParser.parse(raw)
        assertEquals("KJFK", parsed.stationId)
        assertEquals(FlightCategory.IFR, parsed.flightCategory)
        assertEquals(60, parsed.windDirectionDeg)
        assertEquals(18, parsed.windSpeedKt)
        assertEquals(26, parsed.windGustKt)
        assertEquals(1.5, parsed.visibilitySm ?: 0.0, 0.01)
        assertEquals(700, parsed.ceilingAglFt)
        assertEquals(-4, parsed.temperatureC)
        assertEquals(-6, parsed.dewpointC)
        assertEquals(29.64, parsed.altimeterInHg ?: 0.0, 0.01)
        assertTrue(parsed.weatherPhenomena.contains("-RA"))
    }

    @Test
    fun metarParser_tafWithTempo_extractsPeriods() {
        val raw = "TAF EGLL 181700Z 1818/1924 24015KT 9999 SCT035 TEMPO 1820/1902 25022G34KT 4000 SHRA BKN012"
        val parsed = MetarTafParser.parse(raw)
        assertEquals("TAF", parsed.reportType)
        assertEquals("EGLL", parsed.stationId)
        assertEquals(FlightCategory.VFR, parsed.flightCategory)
        assertEquals(1, parsed.tafPeriods.size)
        assertEquals("TEMPO", parsed.tafPeriods.first().indicator)
    }

    @Test
    fun csvSanitizer_neutralizesFormulaInjectionPrefixes() {
        assertEquals("'=SUM(A1:A2)", CsvExportSanitizer.escapeCsvCell("=SUM(A1:A2)"))
        assertEquals("'+123", CsvExportSanitizer.escapeCsvCell("+123"))
        assertEquals("'-15", CsvExportSanitizer.escapeCsvCell("-15"))
        assertEquals("'@cmd", CsvExportSanitizer.escapeCsvCell("@cmd"))
        assertEquals("\"KOSH, WI\"", CsvExportSanitizer.escapeCsvCell("KOSH, WI"))
    }
}
