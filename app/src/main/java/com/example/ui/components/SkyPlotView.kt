package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.example.data.model.GnssConstellation
import com.example.data.model.GnssSatelliteItem
import com.example.ui.theme.ConstellationBeidou
import com.example.ui.theme.ConstellationGalileo
import com.example.ui.theme.ConstellationGlonass
import com.example.ui.theme.ConstellationGps
import com.example.ui.theme.ConstellationNavic
import com.example.ui.theme.ConstellationQzss
import com.example.ui.theme.ConstellationSbas
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SkyPlotView(
    satellites: List<GnssSatelliteItem>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(Color(0xFF080D1A))
            .border(1.5.dp, Color(0xFF1E293B), CircleShape)
            .padding(16.dp)
    ) {
        val gridColor = Color(0xFF1E3A8A).copy(alpha = 0.5f)
        val spokeColor = Color(0xFF1E293B)
        val textPaint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 28f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        val cardinalPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#38BDF8")
            textSize = 32f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }

        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.width / 2f - 24f

            // Concentric elevation rings: 0° (horizon), 30°, 60°
            drawCircle(color = gridColor, radius = radius, center = center, style = Stroke(width = 2f))
            drawCircle(color = gridColor, radius = radius * (2f / 3f), center = center, style = Stroke(width = 1.5f))
            drawCircle(color = gridColor, radius = radius * (1f / 3f), center = center, style = Stroke(width = 1.5f))
            drawCircle(color = gridColor.copy(alpha = 0.8f), radius = 6f, center = center) // Zenith dot

            // Crosshairs & Spokes
            drawLine(color = spokeColor, start = Offset(center.x - radius, center.y), end = Offset(center.x + radius, center.y), strokeWidth = 1.5f)
            drawLine(color = spokeColor, start = Offset(center.x, center.y - radius), end = Offset(center.x, center.y + radius), strokeWidth = 1.5f)

            // Cardinal labels
            drawContext.canvas.nativeCanvas.apply {
                drawText("N", center.x, center.y - radius + 22f, cardinalPaint)
                drawText("S", center.x, center.y + radius - 8f, cardinalPaint)
                drawText("E", center.x + radius - 16f, center.y + 10f, cardinalPaint)
                drawText("W", center.x - radius + 16f, center.y + 10f, cardinalPaint)
            }

            // Plot each satellite
            satellites.forEach { sat ->
                val elev = sat.elevationDegrees.coerceIn(0f, 90f)
                val az = sat.azimuthDegrees
                // Polar to Cartesian conversion:
                // r = radius * (90 - elev) / 90
                val r = radius * ((90f - elev) / 90f)
                // Angle from North (0° is up, 90° is East)
                val angleRad = Math.toRadians((az - 90.0)).toFloat()
                val x = center.x + r * cos(angleRad)
                val y = center.y + r * sin(angleRad)

                val satColor = when (sat.constellation) {
                    GnssConstellation.GPS -> ConstellationGps
                    GnssConstellation.GLONASS -> ConstellationGlonass
                    GnssConstellation.GALILEO -> ConstellationGalileo
                    GnssConstellation.BEIDOU -> ConstellationBeidou
                    GnssConstellation.QZSS -> ConstellationQzss
                    GnssConstellation.IRNSS -> ConstellationNavic
                    GnssConstellation.SBAS -> ConstellationSbas
                    GnssConstellation.UNKNOWN -> Color.Gray
                }

                val satRadius = if (sat.usedInFix) 14f else 11f

                if (sat.usedInFix) {
                    // Filled circle with glow
                    drawCircle(color = satColor.copy(alpha = 0.35f), radius = satRadius + 6f, center = Offset(x, y))
                    drawCircle(color = satColor, radius = satRadius, center = Offset(x, y))
                    drawCircle(color = Color.White, radius = 4f, center = Offset(x, y))
                } else {
                    // Outlined circle
                    drawCircle(color = satColor, radius = satRadius, center = Offset(x, y), style = Stroke(width = 3f))
                }

                // SVID text
                drawContext.canvas.nativeCanvas.drawText(
                    "${sat.svid}",
                    x,
                    y + satRadius + 24f,
                    textPaint
                )
            }
        }
    }
}
