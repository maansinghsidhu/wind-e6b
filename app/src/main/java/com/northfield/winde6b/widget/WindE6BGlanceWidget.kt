package com.northfield.winde6b.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.northfield.winde6b.MainActivity
import com.northfield.winde6b.R
import com.northfield.winde6b.data.local.UserPreferencesRepository

class WindE6BGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching {
            UserPreferencesRepository(context).getSnapshot().widgetSnapshot
        }.getOrNull()

        val station = snapshot?.stationId ?: "KOSH"
        val category = snapshot?.flightCategory ?: "VFR"
        val wind = snapshot?.windSummary ?: "270@12KT"
        val alt = snapshot?.altimeterDisplay ?: "29.92 inHg"
        val da = snapshot?.densityAltitudeFt ?: 1420

        val titleLabel = context.getString(R.string.widget_title)
        val windLabel = context.getString(R.string.widget_wind_label, wind)
        val altLabel = context.getString(R.string.widget_alt_label, alt)
        val daLabel = context.getString(R.string.widget_da_label, da)

        val badgeColor = when (category) {
            "VFR" -> Color(0xFF16A34A)
            "MVFR" -> Color(0xFF2563EB)
            "IFR" -> Color(0xFFDC2626)
            "LIFR" -> Color(0xFFC026D3)
            else -> Color(0xFFFF8F00)
        }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFF080C12))
                    .padding(14.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$titleLabel • $station",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFFF8F00)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Text(
                        text = " $category ",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = GlanceModifier
                            .background(badgeColor)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
                Text(
                    text = "$windLabel  •  $altLabel",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFEEF2F7)),
                        fontSize = 13.sp,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = daLabel,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF00ACC1)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

class WindE6BWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WindE6BGlanceWidget()
}
