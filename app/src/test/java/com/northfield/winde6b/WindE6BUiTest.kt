package com.northfield.winde6b

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.northfield.winde6b.data.ai.PreFlightAiBriefingService
import com.northfield.winde6b.data.billing.AppTier
import com.northfield.winde6b.domain.MetarTafParser
import com.northfield.winde6b.ui.screens.CrosswindDaScreen
import com.northfield.winde6b.ui.screens.MetarTafScreen
import com.northfield.winde6b.ui.screens.WindTriangleScreen
import com.northfield.winde6b.ui.theme.WindE6BTheme
import com.northfield.winde6b.ui.viewmodel.WindE6BUiState
import com.northfield.winde6b.ui.viewmodel.WindE6BViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WindE6BUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun windTriangleScreen_displaysBezelAndUpdatesCourse() {
        val app = ApplicationProvider.getApplicationContext<WindE6BApplication>()
        val vm = WindE6BViewModel(app)

        composeRule.setContent {
            WindE6BTheme {
                WindTriangleScreen(
                    state = WindE6BUiState(),
                    viewModel = vm,
                    onRequirePro = {},
                )
            }
        }

        composeRule.onNodeWithTag("canvas_e6b_bezel").assertIsDisplayed()
        composeRule.onNodeWithTag("txt_e6b_true_heading").assertIsDisplayed()
        composeRule.onNodeWithTag("txt_e6b_groundspeed").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_tc_plus_10").performScrollTo().performClick()
    }

    @Test
    fun crosswindScreen_rendersCompassAndDensityAltitude() {
        val app = ApplicationProvider.getApplicationContext<WindE6BApplication>()
        val vm = WindE6BViewModel(app)

        composeRule.setContent {
            WindE6BTheme {
                CrosswindDaScreen(
                    state = WindE6BUiState(),
                    viewModel = vm,
                )
            }
        }

        composeRule.onNodeWithTag("canvas_runway_compass").assertIsDisplayed()
        composeRule.onNodeWithTag("txt_xwind_component").assertIsDisplayed()
        composeRule.onNodeWithTag("txt_density_altitude").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun metarScreen_decodesSampleAndShowsFlightCategory() {
        val app = ApplicationProvider.getApplicationContext<WindE6BApplication>()
        val vm = WindE6BViewModel(app)

        composeRule.setContent {
            WindE6BTheme {
                MetarTafScreen(
                    state = WindE6BUiState(),
                    viewModel = vm,
                    onRequirePro = {},
                )
            }
        }

        composeRule.onNodeWithTag("txt_flight_category").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_sample_ifr").performClick()
        composeRule.onNodeWithTag("btn_decode_metar").performClick()
    }

    @Test
    fun offlineAiBriefingFallback_producesStructuredCheckrideQuestions() {
        val app = ApplicationProvider.getApplicationContext<WindE6BApplication>()
        val service = PreFlightAiBriefingService(app)
        val decoded = MetarTafParser.parse(WindE6BUiState.SAMPLE_METAR_IFR)
        val payload = service.buildDeterministicBriefing(
            decoded = decoded,
            routeSummary = "KOSH -> KJFK",
            runwayNumber = 4,
            fieldElevationFt = 13.0,
        )
        assertEquals("ELEVATED", payload.overallRisk)
        assertTrue(payload.checkrideOralPrompts.size >= 3)
        assertEquals(AppTier.FREE, WindE6BUiState().entitlement.tier)
    }
}
