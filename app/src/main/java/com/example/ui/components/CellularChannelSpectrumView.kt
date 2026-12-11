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
import androidx.compose.ui.geometry.Size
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
import com.example.data.model.CellTowerData
import com.example.data.model.CellularCarrierFrequency
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.PurpleAccent

private data class CellularSpectrumItem(
    val id: String,
    val bandNumber: String,
    val generation: String,
    val rat: String,
    val role: String,
    val isPrimary: Boolean,
    val isRegistered: Boolean,
    val channelNumber: Int,
    val channelType: String,
    val centerFreqMhz: Double,
    val startFreqMhz: Double,
    val endFreqMhz: Double,
    val bandwidthMhz: Double,
    val bandAllocStartMhz: Double,
    val bandAllocEndMhz: Double,
    val signalDbm: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CellularChannelSpectrumView(
    activeFrequencies: List<CellularCarrierFrequency>,
    cellTowers: List<CellTowerData>,
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf("All Bands") }

    val allSpectrumItems = remember(activeFrequencies, cellTowers) {
        val list = mutableListOf<CellularSpectrumItem>()
        activeFrequencies.forEachIndexed { index, cf ->
            val (bStart, bEnd) = cf.bandAllocationSpanMhz
            list.add(
                CellularSpectrumItem(
                    id = "ca_${cf.channelNumber}_$index",
                    bandNumber = cf.bandNumber,
                    generation = cf.generation,
                    rat = cf.rat,
                    role = cf.componentRole,
                    isPrimary = cf.componentRole.startsWith("PCC"),
                    isRegistered = true,
                    channelNumber = cf.channelNumber,
                    channelType = cf.channelType,
                    centerFreqMhz = cf.frequencyMhz,
                    startFreqMhz = cf.startFreqMhz,
                    endFreqMhz = cf.endFreqMhz,
                    bandwidthMhz = cf.effectiveBandwidthMhz,
                    bandAllocStartMhz = bStart,
                    bandAllocEndMhz = bEnd,
                    signalDbm = cf.signalDbm ?: -85
                )
            )
        }

        // Also include neighbor towers that aren't already represented by channelNumber
        val existingChannels = list.map { it.channelNumber }.toSet()
        cellTowers.forEachIndexed { idx, tower ->
            val ch = tower.earfcn
            val freq = tower.frequencyMhz
            val startF = tower.startFreqMhz
            val endF = tower.endFreqMhz
            if (ch != null && freq != null && startF != null && endF != null && ch !in existingChannels) {
                val shortBand = tower.bandLabel?.substringBefore(" (") ?: tower.rat
                val (bStart, bEnd) = com.example.data.model.CellularUtils.get3gppBandAllocationSpan(
                    shortBand,
                    freq,
                    tower.effectiveBandwidthMhz
                )
                list.add(
                    CellularSpectrumItem(
                        id = "tower_${ch}_$idx",
                        bandNumber = shortBand,
                        generation = tower.generation,
                        rat = tower.rat,
                        role = tower.componentRole,
                        isPrimary = false,
                        isRegistered = tower.isRegistered,
                        channelNumber = ch,
                        channelType = when (tower.generation) {
                            "5G" -> "NR-ARFCN"
                            "4G" -> "EARFCN"
                            "3G" -> "UARFCN"
                            else -> "ARFCN"
                        },
                        centerFreqMhz = freq,
                        startFreqMhz = startF,
                        endFreqMhz = endF,
                        bandwidthMhz = tower.effectiveBandwidthMhz,
                        bandAllocStartMhz = bStart,
                        bandAllocEndMhz = bEnd,
                        signalDbm = tower.signalDbm
                    )
                )
            }
        }
        list.sortedBy { it.centerFreqMhz }
    }

    val filteredItems = remember(allSpectrumItems, selectedRange) {
        when (selectedRange) {
            "Low (<1G)" -> allSpectrumItems.filter { it.centerFreqMhz < 1000.0 }
            "Mid (1.8-2.7G)" -> allSpectrumItems.filter { it.centerFreqMhz in 1000.0..3000.0 }
            "C-Band (3.3-4.2G)" -> allSpectrumItems.filter { it.centerFreqMhz > 3000.0 }
            else -> allSpectrumItems
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
            .padding(14.dp)
            .testTag("cellular_channel_spectrum_analyzer")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cellular Channel Spectrum Analyzer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "3GPP NR/LTE/UMTS/GSM trapezoidal channel spans & start/stop MHz",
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
            listOf("All Bands", "Low (<1G)", "Mid (1.8-2.7G)", "C-Band (3.3-4.2G)").forEach { rangeLabel ->
                val tagSuffix = rangeLabel.replace(" ", "_").replace("(", "").replace(")", "").replace("<", "").replace("-", "_")
                FilterChip(
                    selected = selectedRange == rangeLabel,
                    onClick = { selectedRange = rangeLabel },
                    label = { Text(rangeLabel, fontSize = 10.sp) },
                    modifier = Modifier.testTag("cell_spectrum_range_$tagSuffix"),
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

            val channelNumPaint = remember {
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
                    textSize = 19.5f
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

            val bandBgLabelPaint = remember {
                Paint().apply {
                    color = android.graphics.Color.parseColor("#475569")
                    textSize = 16f
                    isFakeBoldText = true
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
            }

            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                /**
                 * Maps 3GPP cellular downlink frequency (MHz) to X coordinate on the spectrum analyzer.
                 */
                fun freqToX(freqMhz: Double): Float {
                    return when (selectedRange) {
                        "Low (<1G)" -> {
                            // 700 MHz - 920 MHz active low-band window
                            val minF = 720.0
                            val maxF = 910.0
                            (((freqMhz - minF) / (maxF - minF)).coerceIn(0.0, 1.0) * w).toFloat()
                        }
                        "Mid (1.8-2.7G)" -> {
                            // 1800 MHz - 2220 MHz PCS/AWS/IMT window
                            val minF = 1890.0
                            val maxF = 2220.0
                            (((freqMhz - minF) / (maxF - minF)).coerceIn(0.0, 1.0) * w).toFloat()
                        }
                        "C-Band (3.3-4.2G)" -> {
                            // 3GPP n78 / B48 / n77 C-Band: 3300 - 4200 MHz
                            val minF = 3650.0
                            val maxF = 4050.0
                            (((freqMhz - minF) / (maxF - minF)).coerceIn(0.0, 1.0) * w).toFloat()
                        }
                        else -> {
                            // "All Bands" 3-Tier Piecewise Linear MHz Axis:
                            // Tier 1 (Low-Band 725..905 MHz): 0.00 .. 0.28 of width
                            // Tier 2 (Mid-Band 1910..2210 MHz): 0.32 .. 0.66 of width
                            // Tier 3 (High C-Band 3680..3920 MHz): 0.70 .. 1.00 of width
                            when {
                                freqMhz < 1000.0 -> {
                                    val t = ((freqMhz - 725.0) / (905.0 - 725.0)).coerceIn(0.0, 1.0)
                                    (t * (w * 0.28f)).toFloat()
                                }
                                freqMhz <= 3000.0 -> {
                                    val t = ((freqMhz - 1910.0) / (2210.0 - 1910.0)).coerceIn(0.0, 1.0)
                                    ((w * 0.32f) + t * (w * 0.34f)).toFloat()
                                }
                                else -> {
                                    val t = ((freqMhz - 3680.0) / (3920.0 - 3680.0)).coerceIn(0.0, 1.0)
                                    ((w * 0.70f) + t * (w * 0.30f)).toFloat()
                                }
                            }
                        }
                    }
                }

                // Draw dBm grid lines: -50, -75, -100, -120 dBm
                val gridYSteps = listOf(-50, -75, -100, -120)
                gridYSteps.forEach { dbm ->
                    val y = h * ((dbm - (-50f)) / (-120f - (-50f)))
                    drawLine(
                        color = Color(0xFF1E293B),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "$dbm",
                        -6f,
                        y + 6f,
                        yAxisPaint
                    )
                }

                // Draw tier break lines when viewing All Bands
                if (selectedRange == "All Bands") {
                    listOf(w * 0.30f, w * 0.68f).forEach { bx ->
                        drawLine(
                            color = Color(0xFF334155),
                            start = Offset(bx, 0f),
                            end = Offset(bx, h),
                            strokeWidth = 1.2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                        )
                    }
                }

                // Draw 3GPP Standard Band Allocation background spans (e.g., B13 746-756, B2 1930-1990, B66 2110-2200, n77 3700-4200)
                filteredItems
                    .distinctBy { it.bandNumber }
                    .forEach { item ->
                        val bStartX = freqToX(item.bandAllocStartMhz).coerceIn(0f, w)
                        val bEndX = freqToX(item.bandAllocEndMhz).coerceIn(0f, w)
                        val bwPx = (bEndX - bStartX).coerceAtLeast(8f)
                        drawRect(
                            color = Color(0xFF1E293B).copy(alpha = 0.28f),
                            topLeft = Offset(bStartX, 0f),
                            size = Size(bwPx, h)
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            "3GPP ${item.bandNumber}",
                            ((bStartX + bEndX) / 2f).coerceIn(26f, w - 26f),
                            13f,
                            bandBgLabelPaint
                        )
                    }

                // Draw each Cellular Channel Trapezoid and X-axis Channel + Vertical Center Frequency
                filteredItems.forEachIndexed { idx, item ->
                    val startX = freqToX(item.startFreqMhz).coerceIn(0f, w)
                    val endX = freqToX(item.endFreqMhz).coerceIn(0f, w)
                    val centerX = freqToX(item.centerFreqMhz).coerceIn(0f, w)

                    // Ensure narrowband channels (e.g. 2G GSM 0.2 MHz or 3G 5 MHz) still have a visible trapezoid width
                    val rawSpanPx = endX - startX
                    val minPx = when (item.generation) {
                        "2G" -> 12f
                        "3G" -> 18f
                        else -> 24f
                    }
                    val effectiveHalfSpan = (rawSpanPx.coerceAtLeast(minPx)) / 2f
                    val trapStartX = (centerX - effectiveHalfSpan).coerceIn(0f, w)
                    val trapEndX = (centerX + effectiveHalfSpan).coerceIn(0f, w)
                    val trapWidth = (trapEndX - trapStartX).coerceAtLeast(10f)

                    // 3GPP OFDM/WCDMA guard-band roll-off skirt (~10% of channel width on each edge)
                    val skirtPx = (trapWidth * 0.10f).coerceIn(3f, 18f)
                    val topStartX = (trapStartX + skirtPx).coerceAtMost(centerX)
                    val topEndX = (trapEndX - skirtPx).coerceAtLeast(centerX)

                    // Map signal dBm (-120 to -50 dBm) to trapezoid height
                    val normHeight = ((item.signalDbm - (-120f)) / 70f).coerceIn(0.14f, 0.92f)
                    val peakY = h * (1f - normHeight)

                    val trapezoidPath = Path().apply {
                        moveTo(trapStartX, h)
                        lineTo(topStartX, peakY)
                        lineTo(topEndX, peakY)
                        lineTo(trapEndX, h)
                        close()
                    }

                    val channelColor = when {
                        item.isPrimary -> EmeraldSignal
                        item.generation == "5G" -> CyanNeon
                        item.generation == "4G" && idx % 2 == 0 -> CyanNeon
                        item.generation == "4G" -> PurpleAccent
                        item.generation == "3G" -> AmberWarning
                        else -> Color(0xFFF43F5E)
                    }

                    // Fill trapezoid
                    drawPath(
                        path = trapezoidPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                channelColor.copy(alpha = if (item.isPrimary) 0.45f else 0.28f),
                                channelColor.copy(alpha = 0.06f)
                            ),
                            startY = peakY,
                            endY = h
                        )
                    )

                    // Stroke trapezoid outline
                    drawPath(
                        path = trapezoidPath,
                        color = channelColor,
                        style = Stroke(
                            width = if (item.isPrimary) 3.4f else 2.2f,
                            join = StrokeJoin.Round
                        )
                    )

                    // Center carrier pilot line
                    drawLine(
                        color = channelColor.copy(alpha = 0.6f),
                        start = Offset(centerX, peakY),
                        end = Offset(centerX, h),
                        strokeWidth = 1.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                    )

                    // Tick mark on X-axis
                    drawLine(
                        color = Color(0xFF475569),
                        start = Offset(centerX, h),
                        end = Offset(centerX, h + 5f),
                        strokeWidth = 1.8f
                    )

                    // X-axis label: Channel / Band (e.g. "n77", "B66", "B2", "B13")
                    drawContext.canvas.nativeCanvas.drawText(
                        item.bandNumber,
                        centerX,
                        h + 22f,
                        channelNumPaint
                    )

                    // Vertical Center Frequency in MHz right under each channel on the X-axis
                    val nativeCanvas = drawContext.canvas.nativeCanvas
                    nativeCanvas.save()
                    val freqTopY = h + 30f
                    nativeCanvas.translate(centerX, freqTopY)
                    nativeCanvas.rotate(-90f)
                    nativeCanvas.drawText(
                        "${item.centerFreqMhz} MHz",
                        0f,
                        verticalFreqPaint.textSize * 0.35f,
                        verticalFreqPaint
                    )
                    nativeCanvas.restore()

                    // Trapezoid top label: Band + Role + Start–Stop MHz
                    val labelX = centerX.coerceIn(48f, w - 48f)
                    val bwLabel = if (item.bandwidthMhz < 1.0) "200kHz" else "${item.bandwidthMhz.toInt()}M"
                    drawContext.canvas.nativeCanvas.drawText(
                        "${item.bandNumber} ${item.rat} ($bwLabel)",
                        labelX,
                        (peakY - 19f).coerceAtLeast(24f),
                        labelPaint
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "${item.startFreqMhz}–${item.endFreqMhz} MHz",
                        labelX,
                        (peakY - 4f).coerceAtLeast(38f),
                        spanSubLabelPaint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Detailed 3GPP Channel Start & Stop Frequency Table
        Text(
            text = "3GPP CHANNEL START & STOP SPANS (ACTIVE & DETECTED CARRIERS)",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            filteredItems.forEach { item ->
                val badgeColor = when {
                    item.isPrimary -> EmeraldSignal
                    item.generation == "5G" -> CyanNeon
                    item.generation == "4G" -> PurpleAccent
                    else -> AmberWarning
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
                                text = "${item.bandNumber} • ${item.generation} ${item.rat} (${item.channelType} ${item.channelNumber})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "3GPP Band DL Allocation: ${item.bandAllocStartMhz}–${item.bandAllocEndMhz} MHz",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${item.startFreqMhz}–${item.endFreqMhz} MHz",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = badgeColor
                        )
                        val bwStr = if (item.bandwidthMhz < 1.0) "0.2 MHz" else "${item.bandwidthMhz.toInt()} MHz"
                        Text(
                            text = "Center ${item.centerFreqMhz} MHz ($bwStr)",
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
