package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WifiAccessPoint
import com.example.data.model.WifiUtils
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.PurpleAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WifiChannelSpectrumView(
    accessPoints: List<WifiAccessPoint>,
    connectedBssid: String = "",
    modifier: Modifier = Modifier
) {
    var selectedBand by remember { mutableStateOf("2.4 GHz") }

    val apsInBand = remember(accessPoints, selectedBand) {
        accessPoints.filter { it.band == selectedBand }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
            .testTag("wifi_channel_spectrum_analyzer")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Channel Spectrum Analyzer (OFDM Trapezoid)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "True IEEE 802.11 start/stop MHz spans & vertical channel centers",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("2.4 GHz", "5 GHz", "6 GHz").forEach { band ->
                    val tagSuffix = band.replace(" ", "_").replace(".", "")
                    FilterChip(
                        selected = selectedBand == band,
                        onClick = { selectedBand = band },
                        label = { Text(band, fontSize = 11.sp) },
                        modifier = Modifier.testTag("spectrum_band_$tagSuffix"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanNeon.copy(alpha = 0.2f),
                            selectedLabelColor = CyanNeon
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(248.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF090D16))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                .padding(bottom = 82.dp, start = 30.dp, end = 12.dp, top = 16.dp)
        ) {
            val channelsForBand = remember(apsInBand, selectedBand) {
                when (selectedBand) {
                    "2.4 GHz" -> (1..13).toList()
                    "5 GHz" -> listOf(36, 40, 44, 48, 52, 56, 60, 64, 149, 153, 157, 161, 165)
                    "6 GHz" -> listOf(1, 13, 29, 37, 53, 69, 85, 101, 117)
                    else -> (1..13).toList()
                }
            }

            val yAxisPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.parseColor("#64748B")
                    textSize = 20f
                    isAntiAlias = true
                    textAlign = Paint.Align.RIGHT
                }
            }

            val channelNumPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.parseColor("#E2E8F0")
                    textSize = 21f
                    isFakeBoldText = true
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
            }

            val verticalFreqPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.parseColor("#38BDF8")
                    textSize = 18.5f
                    isAntiAlias = true
                    textAlign = Paint.Align.RIGHT
                }
            }

            val labelPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 20f
                    isFakeBoldText = true
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
            }

            val spanSubLabelPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.parseColor("#94A3B8")
                    textSize = 17f
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
            }

            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                /**
                 * Maps any exact frequency in MHz to its proportional horizontal X coordinate
                 * so that channel start/stop spans match IEEE 802.11 channel widths accurately.
                 */
                fun freqToX(freqMhz: Float): Float {
                    return when (selectedBand) {
                        "2.4 GHz" -> {
                            // 2.4 GHz ISM band: 2400 MHz to 2484 MHz (84 MHz total span)
                            val minF = 2400f
                            val maxF = 2484f
                            ((freqMhz - minF) / (maxF - minF)).coerceIn(0f, 1f) * w
                        }
                        "5 GHz" -> {
                            // Piecewise-uniform MHz scale:
                            // Segment 1 (UNII-1 & UNII-2A): 5165..5335 MHz (170 MHz) -> 0.00 .. 0.60 of width
                            // Axis break gap: 0.60 .. 0.64 of width
                            // Segment 2 (UNII-3): 5730..5840 MHz (110 MHz) -> 0.64 .. 1.00 of width
                            when {
                                freqMhz <= 5335f -> {
                                    val t = ((freqMhz - 5165f) / (5335f - 5165f)).coerceIn(0f, 1f)
                                    t * (w * 0.60f)
                                }
                                freqMhz >= 5730f -> {
                                    val t = ((freqMhz - 5730f) / (5840f - 5730f)).coerceIn(0f, 1f)
                                    (w * 0.64f) + t * (w * 0.36f)
                                }
                                else -> {
                                    val t = ((freqMhz - 5335f) / (5730f - 5335f)).coerceIn(0f, 1f)
                                    (w * 0.60f) + t * (w * 0.04f)
                                }
                            }
                        }
                        "6 GHz" -> {
                            // 6 GHz UNII-5 / UNII-6 active span: 5940 MHz to 6590 MHz (650 MHz total span)
                            val minF = 5940f
                            val maxF = 6590f
                            ((freqMhz - minF) / (maxF - minF)).coerceIn(0f, 1f) * w
                        }
                        else -> w / 2f
                    }
                }

                // Draw dBm grid lines: -40, -60, -80, -100
                val gridYSteps = listOf(-40, -60, -80, -100)
                gridYSteps.forEach { dbm ->
                    val y = h * ((dbm - (-40f)) / (-100f - (-40f)))
                    drawLine(
                        color = Color(0xFF1E293B),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "$dbm",
                        -6f,
                        y + 7f,
                        yAxisPaint
                    )
                }

                // Draw 5 GHz UNII-2C / DFS axis break indicator if 5 GHz is selected
                if (selectedBand == "5 GHz") {
                    val breakX = w * 0.62f
                    drawLine(
                        color = Color(0xFF334155),
                        start = Offset(breakX, 0f),
                        end = Offset(breakX, h),
                        strokeWidth = 1.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                // Draw X-axis channel numbers AND vertically oriented center frequencies in MHz right under each channel
                channelsForBand.forEach { ch ->
                    val centerFreqMhz = WifiUtils.channelToFrequencyMhz(ch, selectedBand)
                    val x = freqToX(centerFreqMhz.toFloat())

                    // Vertical subtle channel center guide
                    drawLine(
                        color = Color(0xFF1E293B).copy(alpha = 0.55f),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f
                    )

                    // Tick mark on X-axis
                    drawLine(
                        color = Color(0xFF475569),
                        start = Offset(x, h),
                        end = Offset(x, h + 5f),
                        strokeWidth = 1.8f
                    )

                    // Horizontal Channel Number directly on X-axis
                    drawContext.canvas.nativeCanvas.drawText(
                        "$ch",
                        x,
                        h + 23f,
                        channelNumPaint
                    )

                    // Vertical Center Frequency in MHz right under the channel number
                    val nativeCanvas = drawContext.canvas.nativeCanvas
                    nativeCanvas.save()
                    val freqTopY = h + 31f
                    nativeCanvas.translate(x, freqTopY)
                    nativeCanvas.rotate(-90f)
                    nativeCanvas.drawText(
                        "$centerFreqMhz MHz",
                        0f,
                        verticalFreqPaint.textSize * 0.35f,
                        verticalFreqPaint
                    )
                    nativeCanvas.restore()
                }

                // Draw AP OFDM Trapezoidal Spectral Masks using exact startFreqMhz and endFreqMhz
                apsInBand.forEachIndexed { idx, ap ->
                    val startFreq = ap.startFreqMhz.toFloat()
                    val endFreq = ap.endFreqMhz.toFloat()
                    val centerFreq = ap.effectiveCenterFreqMhz.toFloat()

                    val startX = freqToX(startFreq).coerceIn(0f, w)
                    val endX = freqToX(endFreq).coerceIn(0f, w)
                    val centerX = freqToX(centerFreq).coerceIn(0f, w)

                    val spanPx = (endX - startX).coerceAtLeast(14f)
                    // IEEE 802.11 OFDM spectral mask roll-off shoulder (~9% guard band skirt on each edge)
                    val skirtPx = (spanPx * 0.09f).coerceIn(4f, 22f)
                    val topStartX = (startX + skirtPx).coerceAtMost(centerX)
                    val topEndX = (endX - skirtPx).coerceAtLeast(centerX)

                    // Map RSSI (-100 dBm to -35 dBm) to trapezoid flat-top height
                    val normLevel = ((ap.rssi - (-100f)) / 65f).coerceIn(0.10f, 0.96f)
                    val peakY = h * (1f - normLevel)

                    val trapezoidPath = Path().apply {
                        moveTo(startX, h)
                        lineTo(topStartX, peakY)
                        lineTo(topEndX, peakY)
                        lineTo(endX, h)
                        close()
                    }

                    val isConnected = ap.bssid.equals(connectedBssid, ignoreCase = true)
                    val apColor = when {
                        isConnected -> EmeraldSignal
                        idx % 3 == 0 -> CyanNeon
                        idx % 3 == 1 -> PurpleAccent
                        else -> Color(0xFFF59E0B)
                    }

                    // Gradient fill under OFDM trapezoid
                    drawPath(
                        path = trapezoidPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                apColor.copy(alpha = if (isConnected) 0.42f else 0.25f),
                                apColor.copy(alpha = if (isConnected) 0.12f else 0.05f)
                            ),
                            startY = peakY,
                            endY = h
                        )
                    )

                    // Crisp trapezoid spectral mask outline
                    drawPath(
                        path = trapezoidPath,
                        color = apColor,
                        style = Stroke(
                            width = if (isConnected) 3.4f else 2.2f,
                            join = StrokeJoin.Round
                        )
                    )

                    // Center carrier pilot line inside trapezoid
                    drawLine(
                        color = apColor.copy(alpha = 0.55f),
                        start = Offset(centerX, peakY),
                        end = Offset(centerX, h),
                        strokeWidth = 1.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                    )

                    // AP SSID & exact start-stop frequency span label above flat top
                    val labelX = ((topStartX + topEndX) / 2f).coerceIn(44f, w - 44f)
                    val titleText = "${ap.ssid.take(10)} (${ap.channelWidthMhz}M)"
                    val spanText = "${ap.startFreqMhz}–${ap.endFreqMhz} MHz"

                    drawContext.canvas.nativeCanvas.drawText(
                        titleText,
                        labelX,
                        (peakY - 18f).coerceAtLeast(14f),
                        labelPaint
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        spanText,
                        labelX,
                        (peakY - 4f).coerceAtLeast(28f),
                        spanSubLabelPaint
                    )
                }
            }
        }

        // Active Channel Start/Stop Spans Summary Strip
        if (apsInBand.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                apsInBand.take(6).forEachIndexed { idx, ap ->
                    val isConnected = ap.bssid.equals(connectedBssid, ignoreCase = true)
                    val chipColor = when {
                        isConnected -> EmeraldSignal
                        idx % 3 == 0 -> CyanNeon
                        idx % 3 == 1 -> PurpleAccent
                        else -> Color(0xFFF59E0B)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF090D16))
                            .border(1.dp, chipColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(chipColor)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Ch ${ap.channel} (${ap.channelWidth}): ${ap.startFreqMhz}–${ap.endFreqMhz} MHz",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
