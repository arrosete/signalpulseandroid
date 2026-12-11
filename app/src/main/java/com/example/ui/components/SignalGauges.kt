package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GnssConstellation
import com.example.data.model.SignalQuality
import com.example.data.model.SignalType
import com.example.ui.theme.ConstellationBeidou
import com.example.ui.theme.ConstellationGalileo
import com.example.ui.theme.ConstellationGlonass
import com.example.ui.theme.ConstellationGps
import com.example.ui.theme.ConstellationNavic
import com.example.ui.theme.ConstellationQzss
import com.example.ui.theme.ConstellationSbas
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.SignalExcellent
import com.example.ui.theme.SignalFair
import com.example.ui.theme.SignalGood
import com.example.ui.theme.SignalPoor

@Composable
fun SignalQualityBadge(dbm: Int, modifier: Modifier = Modifier) {
    val quality = SignalQuality.fromDbm(dbm)
    val color = when (quality) {
        SignalQuality.EXCELLENT -> SignalExcellent
        SignalQuality.GOOD -> SignalGood
        SignalQuality.FAIR -> SignalFair
        SignalQuality.POOR, SignalQuality.NONE -> SignalPoor
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = quality.label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SignalBarMeter(
    dbm: Int,
    minDbm: Int = -100,
    maxDbm: Int = -40,
    modifier: Modifier = Modifier
) {
    val fraction = ((dbm - minDbm).toFloat() / (maxDbm - minDbm).toFloat()).coerceIn(0f, 1f)
    val color = when {
        fraction >= 0.75f -> SignalExcellent
        fraction >= 0.5f -> SignalGood
        fraction >= 0.25f -> SignalFair
        else -> SignalPoor
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$dbm dBm",
                color = color,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = "${(fraction * 100).toInt()}%",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun SnrMeter(
    snrDb: Int,
    modifier: Modifier = Modifier
) {
    val fraction = (snrDb.toFloat() / 50f).coerceIn(0f, 1f)
    val color = when {
        snrDb >= 35 -> SignalExcellent
        snrDb >= 25 -> SignalGood
        snrDb >= 15 -> SignalFair
        else -> SignalPoor
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Signal-to-Noise Ratio (SNR)",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$snrDb dB",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0F172A))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0 dB (Noisy)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("25 dB (Clean)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("50+ dB (Pristine)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun BatteryLevelIndicator(
    batteryLevel: Int?,
    modifier: Modifier = Modifier
) {
    if (batteryLevel == null) {
        Text(
            text = "Batt: N/A",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val color = when {
        batteryLevel >= 50 -> SignalExcellent
        batteryLevel >= 20 -> SignalFair
        else -> SignalPoor
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.BatteryFull,
            contentDescription = "Battery Level",
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "$batteryLevel%",
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun ConstellationBadge(
    constellation: GnssConstellation,
    modifier: Modifier = Modifier
) {
    val color = when (constellation) {
        GnssConstellation.GPS -> ConstellationGps
        GnssConstellation.GLONASS -> ConstellationGlonass
        GnssConstellation.GALILEO -> ConstellationGalileo
        GnssConstellation.BEIDOU -> ConstellationBeidou
        GnssConstellation.QZSS -> ConstellationQzss
        GnssConstellation.IRNSS -> ConstellationNavic
        GnssConstellation.SBAS -> ConstellationSbas
        GnssConstellation.UNKNOWN -> Color.Gray
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = constellation.flag, fontSize = 10.sp)
        Text(
            text = constellation.shortCode,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun SignalTypeIcon(
    signalType: SignalType,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val icon = when (signalType) {
        SignalType.WIFI -> Icons.Default.Wifi
        SignalType.CELLULAR -> Icons.Default.CellTower
        SignalType.GNSS -> Icons.Default.Public
        SignalType.BLUETOOTH -> Icons.Default.Bluetooth
    }
    Icon(
        imageVector = icon,
        contentDescription = signalType.label,
        modifier = modifier,
        tint = tint
    )
}
