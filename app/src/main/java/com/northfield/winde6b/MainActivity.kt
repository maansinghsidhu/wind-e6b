package com.northfield.winde6b

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.winde6b.ui.components.CockpitHudScaffold
import com.northfield.winde6b.ui.screens.CrosswindDaScreen
import com.northfield.winde6b.ui.screens.MetarTafScreen
import com.northfield.winde6b.ui.screens.NavlogProfilesScreen
import com.northfield.winde6b.ui.screens.ProPaywallSheet
import com.northfield.winde6b.ui.screens.SettingsSheet
import com.northfield.winde6b.ui.screens.WindTriangleScreen
import com.northfield.winde6b.ui.theme.WindE6BTheme
import com.northfield.winde6b.ui.viewmodel.CockpitBay
import com.northfield.winde6b.ui.viewmodel.WindE6BViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: WindE6BViewModel by viewModels {
        WindE6BViewModel.Factory(application)
    }

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        handleShortcutIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            var showPaywall by rememberSaveable { mutableStateOf(false) }
            var showSettings by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(state.bannerMessage) {
                val msg = state.bannerMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg)
                viewModel.clearBanner()
            }

            WindE6BTheme(
                themePreference = state.preferences.theme,
                dynamicColor = state.preferences.dynamicColor,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true },
                ) {
                    CockpitHudScaffold(
                        activeBay = state.activeBay,
                        tier = state.entitlement.tier,
                        aircraftLabel = state.activeAircraft?.tailNumber ?: "N172SP",
                        aircraftTasKt = state.activeAircraft?.cruiseTasKt ?: state.e6bInput.trueAirspeedKt,
                        snackbarHostState = snackbarHostState,
                        onSelectBay = viewModel::selectBay,
                        onOpenPaywall = { showPaywall = true },
                        onOpenSettings = { showSettings = true },
                    ) { contentModifier ->
                        when (state.activeBay) {
                            CockpitBay.E6B_WIND -> WindTriangleScreen(
                                state = state,
                                viewModel = viewModel,
                                onRequirePro = { showPaywall = true },
                                modifier = contentModifier,
                            )
                            CockpitBay.CROSSWIND_DA -> CrosswindDaScreen(
                                state = state,
                                viewModel = viewModel,
                                modifier = contentModifier,
                            )
                            CockpitBay.METAR_TAF -> MetarTafScreen(
                                state = state,
                                viewModel = viewModel,
                                onRequirePro = { showPaywall = true },
                                modifier = contentModifier,
                            )
                            CockpitBay.NAVLOG -> NavlogProfilesScreen(
                                state = state,
                                viewModel = viewModel,
                                onRequirePro = { showPaywall = true },
                                modifier = contentModifier,
                            )
                        }
                    }

                    if (showPaywall) {
                        ProPaywallSheet(
                            entitlement = state.entitlement,
                            onPurchase = viewModel::purchasePro,
                            onRestore = viewModel::restorePurchases,
                            onToggleQaPreview = viewModel::setQaProPreview,
                            onDismiss = { showPaywall = false },
                        )
                    }

                    if (showSettings) {
                        SettingsSheet(
                            state = state,
                            viewModel = viewModel,
                            onDismiss = { showSettings = false },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcutIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPurchasesOnResume()
    }

    private fun handleShortcutIntent(intent: Intent?) {
        val bayName = intent?.getStringExtra(EXTRA_BAY) ?: return
        runCatching { CockpitBay.valueOf(bayName) }.getOrNull()?.let { bay ->
            viewModel.selectBay(bay)
        }
    }

    companion object {
        const val EXTRA_BAY = "extra_bay"
    }
}
