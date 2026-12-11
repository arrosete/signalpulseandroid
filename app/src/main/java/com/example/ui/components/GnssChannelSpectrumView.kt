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
import com.example.data.model.GnssSatelliteItem
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.PurpleAccent
import kotlin.math.roundToInt

private data class GnssSpectrumChannelSpec(
    val channelId: String,
    val shortName: String,
    val fullName: String,
    val subBandGroup: String, // "Lower L", "Upper L", "S-Band"
    val centerFreqMhz: Double,
    val startFreqMhz: Double,
    val endFreqMhz: Double,
    val bandwidthMhz: Double,
    val svCount: Int,
    val usedInFixCount: Int,
    val maxCn0DbHz: Float,
    val avgCn0DbHz: Float,
    val constellations: List<String>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GnssChannelSpectrumView(
    satellites: List<GnssSatelliteItem>,
    modifier: Modifier = Modifier
) {
    var selectedSubBand by remember { mutableStateOf("All Bands") }

    val channelSpecs = remember(satellites) {
        // Standard GNSS ICD Channels with exact center, bandwidth, start, and stop frequencies
        data class StandardGnssDef(
            val id: String,
            val shortName: String,
            val fullName: String,
            val group: String,
            val centerMhz: Double,
            val bwMhz: Double,
            val matchPredicate: (String, Double) -> Boolean
        )

        val defs = listOf(
            StandardGnssDef(
                id = "L5_E5A",
                shortName = "L5/E5a",
                fullName = "L5 / E5a / B2a",
                group = "Lower L (L5/E5/L2)",
                centerMhz = 1176.45,
                bwMhz = 24.0,
                matchPredicate = { lbl, f -> lbl.contains("L5") || lbl.contains("E5a") || lbl.contains("B2a") || f in 1164.0..1189.0 }
            ),
            StandardGnssDef(
                id = "E5B_B2B",
                shortName = "E5b",
                fullName = "Galileo E5b / B2b",
                group = "Lower L (L5/E5/L2)",
                centerMhz = 1207.14,
                bwMhz = 24.0,
                matchPredicate = { lbl, f -> lbl.contains("E5b") || lbl.contains("B2b") || f in 1195.0..1219.5 }
            ),
            StandardGnssDef(
                id = "L2",
                shortName = "L2",
                fullName = "GPS / QZSS L2C",
                group = "Lower L (L5/E5/L2)",
                centerMhz = 1227.60,
                bwMhz = 20.46,
                matchPredicate = { lbl, f -> (lbl == "L2" || f in 1217.0..1238.0) && !lbl.contains("G2") }
            ),
            StandardGnssDef(
                id = "G2",
                shortName = "G2",
                fullName = "GLONASS G2 (L2)",
                group = "Lower L (L5/E5/L2)",
                centerMhz = 1246.00,
                bwMhz = 14.0,
                matchPredicate = { lbl, f -> lbl.contains("G2") || f in 1239.0..1254.0 }
            ),
            StandardGnssDef(
                id = "B1I",
                shortName = "B1I",
                fullName = "BeiDou B1I",
                group = "Upper L (B1/L1/G1)",
                centerMhz = 1561.10,
                bwMhz = 4.10,
                matchPredicate = { lbl, f -> lbl.contains("B1I") || f in 1558.0..1564.0 }
            ),
            StandardGnssDef(
                id = "L1_E1",
                shortName = "L1/E1",
                fullName = "L1 / E1 / B1C",
                group = "Upper L (B1/L1/G1)",
                centerMhz = 1575.42,
                bwMhz = 24.0,
                matchPredicate = { lbl, f ->
                    lbl == "L1" || lbl.contains("E1") || lbl.contains("B1C") || f in 1565.0..1588.0
                }
            ),
            StandardGnssDef(
                id = "G1",
                shortName = "G1",
                fullName = "GLONASS G1 (L1)",
                group = "Upper L (B1/L1/G1)",
                centerMhz = 1602.00,
                bwMhz = 16.0,
                matchPredicate = { lbl, f -> lbl.contains("G1") || f in 1593.0..1611.0 }
            ),
            StandardGnssDef(
                id = "S_BAND",
                shortName = "S-Band",
                fullName = "NavIC / IRNSS S-Band",
                group = "S-Band (NavIC)",
                centerMhz = 2492.03,
                bwMhz = 16.50,
                matchPredicate = { lbl, f -> lbl.contains("S-Band", ignoreCase = true) || f >= 2480.0 }
            )
        )

        defs.mapNotNull { def ->
            val matchingSatsAndSignals = mutableListOf<Pair<GnssSatelliteItem, Float>>()
            satellites.forEach { sat ->
                sat.resolvedBands.forEach { sig ->
                    if (def.matchPredicate(sig.bandLabel, sig.frequencyMhz)) {
                        matchingSatsAndSignals.add(sat to (sig.cn0DbHz ?: sat.cn0DbHz))
                    }
                }
            }

            if (matchingSatsAndSignals.isEmpty()) {
                null
            } else {
                val startF = ((def.centerMhz - def.bwMhz / 2.0) * 100.0).roundToInt() / 100.0
                val endF = ((def.centerMhz + def.bwMhz / 2.0) * 100.0).roundToInt() / 100.0
                val maxCn0 = matchingSatsAndSignals.maxOf { it.second }
                val avgCn0 = matchingSatsAndSignals.map { it.second }.average().toFloat()
                val fixCount = matchingSatsAndSignals.count { it.first.usedInFix }
                val consts = matchingSatsAndSignals.map { it.first.constellation.shortCode }.distinct()

                GnssSpectrumChannelSpec(
                    channelId = def.id,
                    shortName = def.shortName,
                    fullName = def.fullName,
                    subBandGroup = def.group,
                    centerFreqMhz = def.centerMhz,
                    startFreqMhz = startF,
                    endFreqMhz = endF,
                    bandwidthMhz = def.bwMhz,
                    svCount = matchingSatsAndSignals.size,
                    usedInFixCount = fixCount,
                    maxCn0DbHz = maxCn0,
                    avgCn0DbHz = avgCn0,
                    constellations = consts
                )
            }
        }
    }

    val displayedChannels = remember(channelSpecs, selectedSubBand) {
        if (selectedSubBand == "All Bands") {
            channelSpecs
        } else {
            channelSpecs.filter { it.subBandGroup == selectedSubBand }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
            .padding(14.dp)
            .testTag("gnss_channel_spectrum_analyzer")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GNSS Channel Spectrum Analyzer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Trapezoidal L-Band & S-Band carrier spans with exact ICD start/stop MHz",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "All Bands",
                "Lower L (L5/E5/L2)",
                "Upper L (B1/L1/G1)",
                "S-Band (NavIC)"
            ).forEach { tab ->
                val tagSuffix = tab.replace(" ", "_").replace("(", "").replace(")", "").replace("/", "_")
                FilterChip(
                    selected = selectedSubBand == tab,
                    onClick = { selectedSubBand = tab },
                    label = { Text(tab, fontSize = 10.sp) },
                    modifier = Modifier.testTag("gnss_spectrum_band_$tagSuffix"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanNeon.copy(alpha = 0.22f),
                        selectedLabelColor = CyanNeon
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(252.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF090D16))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                .padding(bottom = 86.dp, start = 34.dp, end = 12.dp, top = 16.dp)
        ) {
            val yAxisPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.parseColor("#64748B")
                    textSize = 19f
                    isAntiAlias = true
                    textAlign = Paint.Align.RIGHT
                }
            }

            val channelNamePaint = remember {
                Paint().apply {
                    color = android.graphics.Color.parseColor("#E2E8F0")
                    textSize = 19f
                    isFakeBoldText = true
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
            }

            val verticalFreqPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.parseColor("#38BDF8")
                    textSize = 18f
                    isAntiAlias = true
                    textAlign = Paint.Align.RIGHT
                }
            }

            val labelPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 19f
                    isFakeBoldText = true
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
            }

            val spanSubLabelPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.parseColor("#94A3B8")
                    textSize = 16.5f
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
            }

            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                /**
                 * Maps GNSS frequency (MHz) to proportional X coordinate so each GNSS channel trapezoid
                 * reflects its true ICD startFreqMhz and endFreqMhz span.
                 */
                fun freqToX(freqMhz: Double): Float {
                    return when (selectedSubBand) {
                        "Lower L (L5/E5/L2)" -> {
                            // Continuous linear MHz scale across Lower L-Band: 1160 MHz .. 1258 MHz (98 MHz span)
                            val minF = 1160.0
                            val maxF = 1258.0
                            (((freqMhz - minF) / (maxF - minF)).coerceIn(0.0, 1.0) * w).toFloat()
                        }
                        "Upper L (B1/L1/G1)" -> {
                            // Continuous linear MHz scale across Upper L-Band: 1554 MHz .. 1614 MHz (60 MHz span)
                            val minF = 1554.0
                            val maxF = 1614.0
                            (((freqMhz - minF) / (maxF - minF)).coerceIn(0.0, 1.0) * w).toFloat()
                        }
                        "S-Band (NavIC)" -> {
                            // Continuous linear MHz scale across S-Band: 2475 MHz .. 2509 MHz (34 MHz span)
                            val minF = 2475.0
                            val maxF = 2509.0
                            (((freqMhz - minF) / (maxF - minF)).coerceIn(0.0, 1.0) * w).toFloat()
                        }
                        else -> {
                            // "All Bands" 3-Segment Piecewise Linear MHz Scale:
                            // Segment 1 (Lower L-Band 1160..1258 MHz, 98 MHz): 0.00 .. 0.46 of width
                            // Segment 2 (Upper L-Band 1554..1614 MHz, 60 MHz): 0.50 .. 0.82 of width
                            // Segment 3 (S-Band 2478..2506 MHz, 28 MHz): 0.86 .. 1.00 of width
                            when {
                                freqMhz < 1400.0 -> {
                                    val t = ((freqMhz - 1160.0) / (1258.0 - 1160.0)).coerceIn(0.0, 1.0)
                                    (t * (w * 0.46f)).toFloat()
                                }
                                freqMhz < 2000.0 -> {
                                    val t = ((freqMhz - 1554.0) / (1614.0 - 1554.0)).coerceIn(0.0, 1.0)
                                    ((w * 0.50f) + t * (w * 0.32f)).toFloat()
                                }
                                else -> {
                                    val t = ((freqMhz - 2478.0) / (2506.0 - 2478.0)).coerceIn(0.0, 1.0)
                                    ((w * 0.86f) + t * (w * 0.14f)).toFloat()
                                }
                            }
                        }
                    }
                }

                // Draw C/N0 (dB-Hz) horizontal grid lines: 50, 35, 20, 5 dB-Hz
                val gridSteps = listOf(50, 35, 20, 5)
                gridSteps.forEach { cn0 ->
                    val y = h * ((50f - cn0) / 45f)
                    drawLine(
                        color = Color(0xFF1E293B),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "$cn0",
                        -6f,
                        y + 6f,
                        yAxisPaint
                    )
                }

                // Draw frequency segment breaks when viewing All Bands
                if (selectedSubBand == "All Bands") {
                    listOf(w * 0.48f, w * 0.84f).forEach { bx ->
                        drawLine(
                            color = Color(0xFF334155),
                            start = Offset(bx, 0f),
                            end = Offset(bx, h),
                            strokeWidth = 1.2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                        )
                    }
                }

                // Draw GNSS Carrier Channel Trapezoids
                displayedChannels.forEach { ch ->
                    val startX = freqToX(ch.startFreqMhz).coerceIn(0f, w)
                    val endX = freqToX(ch.endFreqMhz).coerceIn(0f, w)
                    val centerX = freqToX(ch.centerFreqMhz).coerceIn(0f, w)

                    val rawWidth = endX - startX
                    val effectiveHalf = (rawWidth.coerceAtLeast(16f)) / 2f
                    val trapStartX = (centerX - effectiveHalf).coerceIn(0f, w)
                    val trapEndX = (centerX + effectiveHalf).coerceIn(0f, w)
                    val trapSpan = (trapEndX - trapStartX).coerceAtLeast(12f)

                    // GNSSBOC/BPSK main-lobe roll-off skirt (~12% on each side)
                    val skirtPx = (trapSpan * 0.12f).coerceIn(3f, 16f)
                    val topStartX = (trapStartX + skirtPx).coerceAtMost(centerX)
                    val topEndX = (trapEndX - skirtPx).coerceAtLeast(centerX)

                    // Map Peak C/N0 (5 dB-Hz to 50 dB-Hz) to trapezoid height
                    val normLevel = ((ch.maxCn0DbHz - 5f) / 45f).coerceIn(0.15f, 0.94f)
                    val peakY = h * (1f - normLevel)

                    val trapezoidPath = Path().apply {
                        moveTo(trapStartX, h)
                        lineTo(topStartX, peakY)
                        lineTo(topEndX, peakY)
                        lineTo(trapEndX, h)
                        close()
                    }

                    val chColor = when (ch.subBandGroup) {
                        "Lower L (L5/E5/L2)" -> if (ch.shortName.contains("L5") || ch.shortName.contains("E5")) AmberWarning else PurpleAccent
                        "Upper L (B1/L1/G1)" -> if (ch.shortName.contains("L1")) EmeraldSignal else CyanNeon
                        else -> Color(0xFF10B981)
                    }

                    // Fill GNSS channel trapezoid
                    drawPath(
                        path = trapezoidPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                chColor.copy(alpha = 0.42f),
                                chColor.copy(alpha = 0.08f)
                            ),
                            startY = peakY,
                            endY = h
                        )
                    )

                    // Stroke GNSS channel trapezoid
                    drawPath(
                        path = trapezoidPath,
                        color = chColor,
                        style = Stroke(width = 2.8f, join = StrokeJoin.Round)
                    )

                    // Center frequency pilot line
                    drawLine(
                        color = chColor.copy(alpha = 0.6f),
                        start = Offset(centerX, peakY),
                        end = Offset(centerX, h),
                        strokeWidth = 1.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                    )

                    // X-axis tick mark
                    drawLine(
                        color = Color(0xFF475569),
                        start = Offset(centerX, h),
                        end = Offset(centerX, h + 5f),
                        strokeWidth = 1.8f
                    )

                    // Horizontal Channel Name on X-axis
                    drawContext.canvas.nativeCanvas.drawText(
                        ch.shortName,
                        centerX,
                        h + 22f,
                        channelNamePaint
                    )

                    // Vertical Center Frequency in MHz right under each channel
                    val nativeCanvas = drawContext.canvas.nativeCanvas
                    nativeCanvas.save()
                    val freqTopY = h + 30f
                    nativeCanvas.translate(centerX, freqTopY)
                    nativeCanvas.rotate(-90f)
                    nativeCanvas.drawText(
                        "${ch.centerFreqMhz} MHz",
                        0f,
                        verticalFreqPaint.textSize * 0.35f,
                        verticalFreqPaint
                    )
                    nativeCanvas.restore()

                    // Label above trapezoid apex: Channel + SV count + Start-Stop MHz
                    val labelX = centerX.coerceIn(44f, w - 44f)
                    drawContext.canvas.nativeCanvas.drawText(
                        "${ch.shortName} (${ch.svCount} SV)",
                        labelX,
                        (peakY - 18f).coerceAtLeast(18f),
                        labelPaint
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "${ch.startFreqMhz.toInt()}–${ch.endFreqMhz.toInt()}M",
                        labelX,
                        (peakY - 4f).coerceAtLeast(32f),
                        spanSubLabelPaint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "GNSS CARRIER CHANNELS • ICD START & STOP FREQUENCY SPANS",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            displayedChannels.forEach { ch ->
                val badgeColor = when (ch.subBandGroup) {
                    "Lower L (L5/E5/L2)" -> if (ch.shortName.contains("L5") || ch.shortName.contains("E5")) AmberWarning else PurpleAccent
                    "Upper L (B1/L1/G1)" -> if (ch.shortName.contains("L1")) EmeraldSignal else CyanNeon
                    else -> EmeraldSignal
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF090D16))
                        .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "${ch.fullName} (${ch.constellations.joinToString("/")})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${ch.svCount} SVs (${ch.usedInFixCount} in fix) • Peak ${ch.maxCn0DbHz.toInt()} dB-Hz",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${ch.startFreqMhz}–${ch.endFreqMhz} MHz",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = badgeColor
                        )
                        Text(
                            text = "Center ${ch.centerFreqMhz} MHz (${ch.bandwidthMhz} MHz BW)",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        }
    }
}
