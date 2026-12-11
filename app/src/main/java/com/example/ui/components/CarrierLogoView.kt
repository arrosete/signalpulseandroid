package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal

internal enum class CarrierBrand {
    // North America
    VERIZON,
    TMOBILE,
    ATT,
    ROGERS,
    BELL,
    TELUS,

    // Latin America & Mexico
    CLARO,
    TELCEL,
    MOVISTAR,
    ALTAN_REDES,
    BAIT,
    IZZI_MOVIL,
    CFE_INTERNET,
    UNEFON,
    VIRGIN_MOBILE,
    PILLOFON,
    WEEX,
    MEGA_MOVIL,
    VIVO,
    TIM,
    ENTEL,
    TIGO,
    PERSONAL,
    WOM,

    // China
    CHINA_MOBILE,
    CHINA_UNICOM,
    CHINA_TELECOM,
    CHINA_BROADNET,

    // Taiwan
    CHUNGHWA,
    TAIWAN_MOBILE,
    FAREASTONE,
    TAIWAN_STAR,

    // Europe
    VODAFONE,
    ORANGE,
    O2,
    SFR,
    BOUYGUES,
    FREE_MOBILE,
    SWISSCOM,
    KPN,
    TELIA,
    TELENOR,
    THREE,
    EE,
    A1_TELEKOM,
    PROXIMUS,
    ILIAD,

    // Fallback
    GENERIC
}

internal fun detectCarrierBrand(carrierName: String, plmn: String?): CarrierBrand {
    val name = carrierName.lowercase().trim()
    val code = plmn?.replace("-", "")?.trim() ?: ""

    return when {
        // --- Mexican MVNOs (Checked before host PLMN codes so MVNO names resolve to their own brand logo) ---
        name.contains("bait") || name.contains("bodega aurrera") || name.contains("walmart") -> CarrierBrand.BAIT

        name.contains("izzi") || code == "334180" -> CarrierBrand.IZZI_MOVIL

        name.contains("cfe") || name.contains("teit") || name.contains("telecomunicaciones e internet") -> CarrierBrand.CFE_INTERNET

        name.contains("unefon") || code == "334040" -> CarrierBrand.UNEFON

        name.contains("virgin") || code == "334160" -> CarrierBrand.VIRGIN_MOBILE

        name.contains("pillofon") || name.contains("pillo") -> CarrierBrand.PILLOFON

        name.contains("weex") -> CarrierBrand.WEEX

        name.contains("mega movil") || name.contains("megamovil") || name.contains("mega móvil") ||
            name.contains("megacable") || name.contains("freedompop") || name.contains("oui") -> CarrierBrand.MEGA_MOVIL

        name.contains("altan") || name.contains("altán") || name.contains("red compartida") ||
            code in listOf("334140", "33414") -> CarrierBrand.ALTAN_REDES

        // --- China ---
        name.contains("china mobile") || name.contains("cmcc") || name.contains("中国移动") || name.contains("中國移動") ||
            code in listOf("46000", "46002", "46004", "46007", "46008", "45412") -> CarrierBrand.CHINA_MOBILE

        name.contains("china unicom") || name.contains("unicom") || name.contains("cucc") || name.contains("中国联通") || name.contains("中國聯通") ||
            code in listOf("46001", "46006", "46009") -> CarrierBrand.CHINA_UNICOM

        name.contains("china telecom") || name.contains("ctcc") || name.contains("中国电信") || name.contains("中國電信") ||
            code in listOf("46003", "46005", "46011") -> CarrierBrand.CHINA_TELECOM

        name.contains("china broadnet") || name.contains("cbn") || name.contains("中国广电") || name.contains("中國廣電") ||
            code == "46015" -> CarrierBrand.CHINA_BROADNET

        // --- Taiwan ---
        name.contains("chunghwa") || name.contains("cht") || name.contains("中華電信") || name.contains("中华电信") ||
            code in listOf("46692", "46611") -> CarrierBrand.CHUNGHWA

        name.contains("taiwan mobile") || name.contains("twm") || name.contains("台灣大哥大") || name.contains("台湾大哥大") ||
            code in listOf("46697", "46693", "46699") -> CarrierBrand.TAIWAN_MOBILE

        name.contains("fareastone") || name.contains("far eas") || name.contains("fet") || name.contains("遠傳") || name.contains("远传") ||
            code in listOf("46601", "46688", "46602") -> CarrierBrand.FAREASTONE

        name.contains("taiwan star") || name.contains("t-star") || name.contains("tstar") || name.contains("aptg") ||
            name.contains("台灣之星") || name.contains("亞太電信") || code in listOf("46689", "46605") -> CarrierBrand.TAIWAN_STAR

        // --- Latin America & Mexico MNOs ---
        name.contains("claro") || code in listOf(
            "72405", "732101", "722310", "73003", "71610", "330110", "70401", "74810", "74001", "71203", "37002"
        ) -> CarrierBrand.CLARO

        name.contains("telcel") || name.contains("radiomovil dipsa") ||
            code in listOf("334020", "33402") -> CarrierBrand.TELCEL

        name.contains("movistar") || name.contains("telefonica") || name.contains("telefónica") ||
            name.contains("pegaso") || code in listOf(
                "21407", "334030", "33403", "732123", "72207", "73002", "71606", "74000", "74807", "73404"
            ) -> CarrierBrand.MOVISTAR

        name.contains("vivo") || code in listOf("72406", "72410", "72411", "72423") -> CarrierBrand.VIVO

        name == "tim" || name.startsWith("tim ") || name.endsWith(" tim") || name.contains("tim brasil") || name.contains("telecom italia") ||
            code in listOf("72402", "72403", "72404", "22201") -> CarrierBrand.TIM

        name.contains("entel") || code in listOf("73001", "73010", "71617", "73602") -> CarrierBrand.ENTEL

        name.contains("tigo") || code in listOf("732103", "70402", "73603", "74404", "70802", "70603", "71402", "73008") -> CarrierBrand.TIGO

        name.contains("personal") || code in listOf("72234", "722341", "74405") -> CarrierBrand.PERSONAL

        name == "wom" || name.startsWith("wom ") || code in listOf("73009", "732360") -> CarrierBrand.WOM

        // --- North America (including AT&T México 334-050 / 334-090 / 334-010 / 334-070 / 334-080) ---
        name.contains("verizon") || name.contains("vzw") || code in listOf("311480", "310004", "310010", "310012") -> CarrierBrand.VERIZON

        name.contains("at&t") || name.contains("att") || name.contains("iusacell") || name.contains("nextel") ||
            code in listOf("310410", "310280", "310150", "334050", "334090", "334010", "334070", "334080", "33405", "33409", "33401") -> CarrierBrand.ATT

        name.contains("rogers") || code == "302720" -> CarrierBrand.ROGERS

        name == "bell" || name.startsWith("bell ") || code == "302610" -> CarrierBrand.BELL

        name.contains("telus") || code == "302220" -> CarrierBrand.TELUS

        // --- Europe & Global ---
        name == "ee" || name.startsWith("ee ") || code in listOf("23430", "23433") -> CarrierBrand.EE

        name.contains("t-mobile") || name.contains("tmobile") || name.contains("telekom") ||
            name.contains("cosmote") || name.contains("magenta") ||
            code in listOf("310260", "310160", "26201", "20416", "26002", "23203", "23001", "21630", "20201", "21901") -> CarrierBrand.TMOBILE

        name.contains("vodafone") || code in listOf(
            "23415", "26202", "22210", "21401", "20404", "27201", "26801", "20205", "22601", "23003", "21670"
        ) -> CarrierBrand.VODAFONE

        name.contains("orange") || code in listOf("20801", "21403", "26003", "20610", "22610", "23101") -> CarrierBrand.ORANGE

        name.contains("o2") || code in listOf("23410", "26203", "26207", "23002", "23106") -> CarrierBrand.O2

        name == "sfr" || name.startsWith("sfr ") || code == "20810" -> CarrierBrand.SFR

        name.contains("bouygues") || code == "20820" -> CarrierBrand.BOUYGUES

        name == "free" || name.contains("free mobile") || code == "20815" -> CarrierBrand.FREE_MOBILE

        name.contains("swisscom") || code == "22801" -> CarrierBrand.SWISSCOM

        name.contains("kpn") || code == "20408" -> CarrierBrand.KPN

        name.contains("telia") || code in listOf("24001", "24491", "24202", "23820", "24801", "24601") -> CarrierBrand.TELIA

        name.contains("telenor") || code in listOf("24201", "24008", "23802", "28405") -> CarrierBrand.TELENOR

        name.contains("three") || name.contains("windtre") || name in listOf("3", "3 uk", "3 ireland", "3 at", "3 se", "3 dk", "tre") ||
            code in listOf("23420", "27205", "23205", "24002", "23806", "22288") -> CarrierBrand.THREE

        name == "a1" || name.startsWith("a1 ") || code in listOf("23201", "28401", "21910", "29340") -> CarrierBrand.A1_TELEKOM

        name.contains("proximus") || code == "20601" -> CarrierBrand.PROXIMUS

        name.contains("iliad") || name == "play" || name.startsWith("play ") || code in listOf("22250", "26006") -> CarrierBrand.ILIAD

        else -> CarrierBrand.GENERIC
    }
}

@Composable
fun CarrierLogoView(
    carrierName: String,
    plmn: String?,
    modifier: Modifier = Modifier
) {
    val brand = detectCarrierBrand(carrierName, plmn)

    when (brand) {
        // ============================================================
        // NORTH AMERICA
        // ============================================================
        CarrierBrand.VERIZON -> {
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF0A0E17),
                borderColor = Color(0xFFEF4444).copy(alpha = 0.65f),
                title = "verizon✓",
                titleColor = Color.White,
                plmn = plmn ?: "311-480"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF18181B)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        val path = Path().apply {
                            moveTo(w * 0.15f, h * 0.55f)
                            lineTo(w * 0.42f, h * 0.85f)
                            lineTo(w * 0.88f, h * 0.12f)
                        }
                        drawPath(
                            path = path,
                            color = Color(0xFFEE0000),
                            style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }

        CarrierBrand.TMOBILE -> {
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFE20074).copy(alpha = 0.16f),
                borderColor = Color(0xFFE20074),
                title = "·T·Mobile·",
                titleColor = Color(0xFFFF4DA6),
                plmn = plmn ?: "310-260"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE20074)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "T",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        fontFamily = FontFamily.Serif
                    )
                }
            }
        }

        CarrierBrand.ATT -> {
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF00A8E0).copy(alpha = 0.16f),
                borderColor = Color(0xFF00A8E0),
                title = "AT&T",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "310-410"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF00A8E0)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val w = size.width
                        val h = size.height
                        listOf(0.25f, 0.42f, 0.58f, 0.75f).forEach { yf ->
                            drawLine(
                                color = Color.White,
                                start = Offset(w * 0.15f, h * yf),
                                end = Offset(w * 0.85f, h * yf),
                                strokeWidth = 2.2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }

        CarrierBrand.ROGERS -> {
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFDA291C).copy(alpha = 0.16f),
                borderColor = Color(0xFFDA291C),
                title = "ROGERS",
                titleColor = Color(0xFFFF5252),
                plmn = plmn ?: "302-720"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFDA291C)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        drawCircle(
                            color = Color.White,
                            radius = size.minDimension * 0.36f,
                            style = Stroke(width = 3f)
                        )
                    }
                }
            }
        }

        CarrierBrand.BELL -> {
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF00549A).copy(alpha = 0.18f),
                borderColor = Color(0xFF0072CE),
                title = "Bell",
                titleColor = Color(0xFF60A5FA),
                plmn = plmn ?: "302-610"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF00549A)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Bell", color = Color.White, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
            }
        }

        CarrierBrand.TELUS -> {
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF4B286D).copy(alpha = 0.22f),
                borderColor = Color(0xFF66CC00),
                title = "TELUS",
                titleColor = Color(0xFF86EFAC),
                plmn = plmn ?: "302-220"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF4B286D)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("T", color = Color(0xFF66CC00), fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
            }
        }

        // ============================================================
        // LATIN AMERICA
        // ============================================================
        CarrierBrand.CLARO -> {
            // Iconic Claro Red circle with white wordmark & sunburst signal rays
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFDA291C).copy(alpha = 0.18f),
                borderColor = Color(0xFFDA291C),
                title = "Claro",
                titleColor = Color(0xFFFF5252),
                plmn = plmn ?: "724-05"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFDA291C)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val w = size.width
                        val h = size.height
                        // Sunburst rays top-right + C curve
                        drawArc(
                            color = Color.White,
                            startAngle = 45f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = Offset(w * 0.18f, h * 0.22f),
                            size = Size(w * 0.52f, h * 0.56f),
                            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                        )
                        drawLine(Color.White, Offset(w * 0.68f, h * 0.28f), Offset(w * 0.86f, h * 0.14f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.75f, h * 0.46f), Offset(w * 0.92f, h * 0.46f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                    }
                }
            }
        }

        CarrierBrand.TELCEL -> {
            // Iconic Telcel Royal Blue badge with cyan signal arc
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF0033A0).copy(alpha = 0.22f),
                borderColor = Color(0xFF00A3E0),
                title = "telcel",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "334-020"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0033A0)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val w = size.width
                        val h = size.height
                        drawArc(
                            color = Color(0xFF00CFFF),
                            startAngle = 200f,
                            sweepAngle = 220f,
                            useCenter = false,
                            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                        )
                        drawCircle(color = Color.White, radius = w * 0.16f, center = Offset(w * 0.52f, h * 0.52f))
                    }
                }
            }
        }

        CarrierBrand.MOVISTAR -> {
            // Iconic Movistar / Telefónica México, LATAM & Spain wavy 'M'
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF019DF4).copy(alpha = 0.16f),
                borderColor = Color(0xFF019DF4),
                title = "Movistar",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "334-030"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF019DF4)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        val mPath = Path().apply {
                            moveTo(w * 0.12f, h * 0.78f)
                            cubicTo(w * 0.18f, h * 0.20f, w * 0.36f, h * 0.20f, w * 0.50f, h * 0.62f)
                            cubicTo(w * 0.64f, h * 0.20f, w * 0.82f, h * 0.20f, w * 0.88f, h * 0.78f)
                        }
                        drawPath(
                            path = mPath,
                            color = Color.White,
                            style = Stroke(width = 3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }

        CarrierBrand.ALTAN_REDES -> {
            // Altán Redes (Red Compartida México 334-140) Crimson/Burgundy & White network crest
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFB91C1C).copy(alpha = 0.20f),
                borderColor = Color(0xFFEF4444),
                title = "ALTÁN Redes",
                titleColor = Color(0xFFFCA5A5),
                plmn = plmn ?: "334-140"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFB91C1C)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        val aPath = Path().apply {
                            moveTo(w * 0.18f, h * 0.82f)
                            lineTo(w * 0.50f, h * 0.16f)
                            lineTo(w * 0.82f, h * 0.82f)
                        }
                        drawPath(aPath, Color.White, style = Stroke(width = 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawArc(
                            color = Color(0xFFFDE047),
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(w * 0.22f, h * 0.44f),
                            size = Size(w * 0.56f, h * 0.40f),
                            style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        CarrierBrand.BAIT -> {
            // Bait (Bodega Aurrera / Walmart México MVNO on Red Compartida 334-140) Bright Yellow & Black
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFFACC15).copy(alpha = 0.18f),
                borderColor = Color(0xFFFACC15),
                title = "Bait",
                titleColor = Color(0xFFFDE047),
                plmn = plmn ?: "334-140"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFACC15)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "B!",
                        color = Color(0xFF111827),
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            }
        }

        CarrierBrand.IZZI_MOVIL -> {
            // izzi móvil (TelevisaUnivision México MVNO 334-140 / 334-180) Magenta, Cyan & Yellow
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFD946EF).copy(alpha = 0.18f),
                borderColor = Color(0xFFEC4899),
                title = "izzi móvil",
                titleColor = Color(0xFFF472B6),
                plmn = plmn ?: "334-140"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF18181B))
                        .border(1.dp, Color(0xFFEC4899), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("iz", color = Color(0xFFEC4899), fontWeight = FontWeight.Black, fontSize = 10.sp)
                        Text("zi", color = Color(0xFF00E5FF), fontWeight = FontWeight.Black, fontSize = 10.sp)
                    }
                }
            }
        }

        CarrierBrand.CFE_INTERNET -> {
            // CFE Telecomunicaciones e Internet para Todos (TEIT México 334-140) Guinda/Emerald & Gold
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF006341).copy(alpha = 0.22f),
                borderColor = Color(0xFF10B981),
                title = "CFE Internet",
                titleColor = Color(0xFF6EE7B7),
                plmn = plmn ?: "334-140"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF006341)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CFE",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    )
                }
            }
        }

        CarrierBrand.UNEFON -> {
            // Unefon (AT&T México network 334-050 / 334-090 / 334-040) Gold/Yellow & Deep Navy
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFF59E0B).copy(alpha = 0.18f),
                borderColor = Color(0xFFFBBF24),
                title = "UNEFON",
                titleColor = Color(0xFFFDE047),
                plmn = plmn ?: "334-050"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFBBF24)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "U",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                }
            }
        }

        CarrierBrand.VIRGIN_MOBILE -> {
            // Virgin Mobile México (334-030 / 334-160) Signature Virgin Crimson Red with script 'V'
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFE10A0A).copy(alpha = 0.18f),
                borderColor = Color(0xFFE10A0A),
                title = "Virgin",
                titleColor = Color(0xFFFF5252),
                plmn = plmn ?: "334-030"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE10A0A)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "V",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Serif
                    )
                }
            }
        }

        CarrierBrand.PILLOFON -> {
            // Pillofon (México MVNO on Altán 334-140) Electric Orange & Cyan badge
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFFF5722).copy(alpha = 0.18f),
                borderColor = Color(0xFFFF7043),
                title = "Pillofon",
                titleColor = Color(0xFFFFAB91),
                plmn = plmn ?: "334-140"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFF5722)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "P!",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            }
        }

        CarrierBrand.WEEX -> {
            // Weex (México MVNO on Movistar 334-030) Electric Purple & Neon Green
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF7C3AED).copy(alpha = 0.20f),
                borderColor = Color(0xFFA78BFA),
                title = "weex",
                titleColor = Color(0xFFC4B5FD),
                plmn = plmn ?: "334-030"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF7C3AED)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "W",
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                }
            }
        }

        CarrierBrand.MEGA_MOVIL -> {
            // Mega Móvil (Megacable México MVNO) Royal Blue & Orange
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF0284C7).copy(alpha = 0.18f),
                borderColor = Color(0xFF38BDF8),
                title = "Mega móvil",
                titleColor = Color(0xFF7DD3FC),
                plmn = plmn ?: "334-140"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0284C7)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "M",
                        color = Color(0xFFF97316),
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                }
            }
        }

        CarrierBrand.VIVO -> {
            // Iconic Vivo Brazil Purple badge with person/star emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF660099).copy(alpha = 0.24f),
                borderColor = Color(0xFFA855F7),
                title = "vivo",
                titleColor = Color(0xFFD8B4FE),
                plmn = plmn ?: "724-06"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF660099)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        drawCircle(color = Color.White, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.22f))
                        drawLine(Color.White, Offset(w * 0.18f, h * 0.45f), Offset(w * 0.82f, h * 0.45f), strokeWidth = 3f, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.30f, h * 0.85f), strokeWidth = 3f, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.70f, h * 0.85f), strokeWidth = 3f, cap = StrokeCap.Round)
                    }
                }
            }
        }

        CarrierBrand.TIM -> {
            // Iconic TIM (Brazil & Italy) Navy & Red 3-wave emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF003399).copy(alpha = 0.24f),
                borderColor = Color(0xFFEB0028),
                title = "TIM",
                titleColor = Color.White,
                plmn = plmn ?: "724-02"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF003399)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        listOf(0.28f, 0.50f, 0.72f).forEach { yf ->
                            drawLine(
                                color = Color(0xFFEB0028),
                                start = Offset(w * 0.15f, h * yf),
                                end = Offset(w * 0.85f, h * (yf - 0.08f)),
                                strokeWidth = 2.6f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }

        CarrierBrand.ENTEL -> {
            // Iconic Entel (Chile / Peru) Royal Blue with white 'e' and orange ')'
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF002EFF).copy(alpha = 0.18f),
                borderColor = Color(0xFF002EFF),
                title = "entel",
                titleColor = Color(0xFF60A5FA),
                plmn = plmn ?: "730-01"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF002EFF)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("e", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text(")", color = Color(0xFFFF5500), fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }
                }
            }
        }

        CarrierBrand.TIGO -> {
            // Iconic Tigo LATAM Navy & Cyan smile arc emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF00377B).copy(alpha = 0.24f),
                borderColor = Color(0xFF00C8FF),
                title = "tigo",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "732-103"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF00377B)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("tigo", color = Color(0xFF00C8FF), fontWeight = FontWeight.ExtraBold, fontSize = 9.sp)
                }
            }
        }

        CarrierBrand.PERSONAL -> {
            // Telecom Personal (Argentina / Paraguay) Cyan emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF00B2E3).copy(alpha = 0.16f),
                borderColor = Color(0xFF00B2E3),
                title = "personal",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "722-34"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF00B2E3)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("p", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                }
            }
        }

        CarrierBrand.WOM -> {
            // WOM (Chile / Colombia) Purple & Magenta emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF7B2CBF).copy(alpha = 0.22f),
                borderColor = Color(0xFFE01E5A),
                title = "WOM",
                titleColor = Color(0xFFF472B6),
                plmn = plmn ?: "730-09"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF7B2CBF)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("W", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }
        }

        // ============================================================
        // CHINA
        // ============================================================
        CarrierBrand.CHINA_MOBILE -> {
            // China Mobile (中国移动 / CMCC) Sky Blue & Green wave globe
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF0085D0).copy(alpha = 0.18f),
                borderColor = Color(0xFF0085D0),
                title = "中国移动 CMCC",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "460-00"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF0085D0)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val w = size.width
                        val h = size.height
                        drawLine(Color.White, Offset(w * 0.15f, h * 0.36f), Offset(w * 0.85f, h * 0.28f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                        drawLine(Color(0xFF8DC63F), Offset(w * 0.12f, h * 0.54f), Offset(w * 0.88f, h * 0.46f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.18f, h * 0.72f), Offset(w * 0.82f, h * 0.64f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                    }
                }
            }
        }

        CarrierBrand.CHINA_UNICOM -> {
            // China Unicom (中国联通 / CUCC) Crimson Chinese knot emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFE60027).copy(alpha = 0.16f),
                borderColor = Color(0xFFE60027),
                title = "中国联通 Unicom",
                titleColor = Color(0xFFFF5252),
                plmn = plmn ?: "460-01"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE60027)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        // Stylized infinity/Chinese knot loops
                        drawCircle(Color.White, radius = w * 0.22f, center = Offset(w * 0.34f, h * 0.50f), style = Stroke(width = 2.5f))
                        drawCircle(Color.White, radius = w * 0.22f, center = Offset(w * 0.66f, h * 0.50f), style = Stroke(width = 2.5f))
                        drawCircle(Color.White, radius = w * 0.18f, center = Offset(w * 0.50f, h * 0.32f), style = Stroke(width = 2.2f))
                        drawCircle(Color.White, radius = w * 0.18f, center = Offset(w * 0.50f, h * 0.68f), style = Stroke(width = 2.2f))
                    }
                }
            }
        }

        CarrierBrand.CHINA_TELECOM -> {
            // China Telecom (中国电信 / CTCC) Deep Blue double-C orbit emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF005BAC).copy(alpha = 0.20f),
                borderColor = Color(0xFF005BAC),
                title = "中国电信 Telecom",
                titleColor = Color(0xFF60A5FA),
                plmn = plmn ?: "460-03"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF005BAC)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        drawArc(
                            color = Color.White,
                            startAngle = 35f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = Offset(w * 0.12f, h * 0.18f),
                            size = Size(w * 0.62f, h * 0.64f),
                            style = Stroke(width = 2.8f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color(0xFF38BDF8),
                            startAngle = 215f,
                            sweepAngle = 240f,
                            useCenter = false,
                            topLeft = Offset(w * 0.28f, h * 0.18f),
                            size = Size(w * 0.60f, h * 0.64f),
                            style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        CarrierBrand.CHINA_BROADNET -> {
            // China Broadnet (中国广电 / CBN)
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF0066CC).copy(alpha = 0.18f),
                borderColor = Color(0xFFF59E0B),
                title = "中国广电 CBN",
                titleColor = Color(0xFFFBBF24),
                plmn = plmn ?: "460-15"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0066CC)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("5G", color = Color(0xFFFBBF24), fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
            }
        }

        // ============================================================
        // TAIWAN
        // ============================================================
        CarrierBrand.CHUNGHWA -> {
            // Chunghwa Telecom (中華電信 / CHT) Blue & Green C-ring emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF005BAC).copy(alpha = 0.20f),
                borderColor = Color(0xFF009944),
                title = "中華電信 CHT",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "466-92"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF005BAC)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        drawArc(
                            color = Color.White,
                            startAngle = 140f,
                            sweepAngle = 200f,
                            useCenter = false,
                            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color(0xFF4ADE80),
                            startAngle = 320f,
                            sweepAngle = 160f,
                            useCenter = false,
                            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        CarrierBrand.TAIWAN_MOBILE -> {
            // Taiwan Mobile (台灣大哥大 / TWM) Orange & Magenta star prism emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFFF6A00).copy(alpha = 0.18f),
                borderColor = Color(0xFFE4007F),
                title = "台灣大哥大 TWM",
                titleColor = Color(0xFFFB923C),
                plmn = plmn ?: "466-97"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF1E1B2E)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        drawLine(Color(0xFFFF6A00), Offset(w * 0.2f, h * 0.8f), Offset(w * 0.8f, h * 0.2f), strokeWidth = 3.2f, cap = StrokeCap.Round)
                        drawLine(Color(0xFFE4007F), Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.8f), strokeWidth = 3.2f, cap = StrokeCap.Round)
                        drawLine(Color(0xFFFACC15), Offset(w * 0.5f, h * 0.12f), Offset(w * 0.5f, h * 0.88f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                    }
                }
            }
        }

        CarrierBrand.FAREASTONE -> {
            // FarEasTone (遠傳電信 / FET) Crimson Red ribbon emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFE60012).copy(alpha = 0.18f),
                borderColor = Color(0xFFE60012),
                title = "遠傳電信 FET",
                titleColor = Color(0xFFFF5252),
                plmn = plmn ?: "466-01"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE60012)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("FET", color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.sp)
                }
            }
        }

        CarrierBrand.TAIWAN_STAR -> {
            // Taiwan Star / APTG Gt (台灣之星 / 亞太電信)
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF6B21A8).copy(alpha = 0.22f),
                borderColor = Color(0xFFA855F7),
                title = "台灣之星 T-Star",
                titleColor = Color(0xFFD8B4FE),
                plmn = plmn ?: "466-89"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF6B21A8)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("★", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }
        }

        // ============================================================
        // EUROPE
        // ============================================================
        CarrierBrand.VODAFONE -> {
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFE60000).copy(alpha = 0.16f),
                borderColor = Color(0xFFE60000),
                title = "vodafone",
                titleColor = Color.White,
                plmn = plmn ?: "234-15"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFE60000)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "‘", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
                }
            }
        }

        CarrierBrand.ORANGE -> {
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFFF7900).copy(alpha = 0.16f),
                borderColor = Color(0xFFFF7900),
                title = "Orange",
                titleColor = Color(0xFFFF7900),
                plmn = plmn ?: "208-01"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFFF7900)),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = "orange",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 6.sp,
                        modifier = Modifier.padding(2.dp)
                    )
                }
            }
        }

        CarrierBrand.O2 -> {
            // Iconic O2 Telefónica Europe Deep Indigo badge with O₂ subscript
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF0019A5).copy(alpha = 0.24f),
                borderColor = Color(0xFF0090D0),
                title = "O₂ Telefónica",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "234-10"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0019A5)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("O₂", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }
        }

        CarrierBrand.SFR -> {
            // SFR France Red square emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFD9000D).copy(alpha = 0.18f),
                borderColor = Color(0xFFD9000D),
                title = "SFR",
                titleColor = Color(0xFFFF5252),
                plmn = plmn ?: "208-10"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFFD9000D)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("SFR", color = Color.White, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
            }
        }

        CarrierBrand.BOUYGUES -> {
            // Bouygues Telecom France Blue & Orange emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF009DDC).copy(alpha = 0.18f),
                borderColor = Color(0xFFFF6600),
                title = "Bouygues",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "208-20"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0055A4)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("b", color = Color(0xFFFF6600), fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
            }
        }

        CarrierBrand.FREE_MOBILE -> {
            // Free Mobile France Red script emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFCC0000).copy(alpha = 0.16f),
                borderColor = Color(0xFFCC0000),
                title = "free",
                titleColor = Color(0xFFFF5252),
                plmn = plmn ?: "208-15"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF18181B)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "free",
                        color = Color(0xFFEF4444),
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Serif
                    )
                }
            }
        }

        CarrierBrand.SWISSCOM -> {
            // Swisscom Navy, Red & Blue rotor emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF001155).copy(alpha = 0.25f),
                borderColor = Color(0xFFE60000),
                title = "swisscom",
                titleColor = Color.White,
                plmn = plmn ?: "228-01"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF001155)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        drawCircle(Color(0xFFE60000), radius = w * 0.28f, center = Offset(w * 0.42f, h * 0.42f))
                        drawCircle(Color(0xFF00A3E0), radius = w * 0.26f, center = Offset(w * 0.62f, h * 0.58f))
                    }
                }
            }
        }

        CarrierBrand.KPN -> {
            // KPN Netherlands Green crown emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF009900).copy(alpha = 0.18f),
                borderColor = Color(0xFF009900),
                title = "kpn",
                titleColor = Color(0xFF4ADE80),
                plmn = plmn ?: "204-08"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF009900)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("kpn", color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.sp)
                }
            }
        }

        CarrierBrand.TELIA -> {
            // Telia Nordics & Baltics Purple pebble emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF990AE3).copy(alpha = 0.18f),
                borderColor = Color(0xFF990AE3),
                title = "Telia",
                titleColor = Color(0xFFD8B4FE),
                plmn = plmn ?: "240-01"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF990AE3)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        drawCircle(Color.White, radius = w * 0.34f, style = Stroke(width = 2.6f))
                        drawCircle(Color.White, radius = w * 0.16f, center = Offset(w * 0.58f, h * 0.44f), style = Stroke(width = 2.0f))
                    }
                }
            }
        }

        CarrierBrand.TELENOR -> {
            // Telenor Nordics Blue pinwheel emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF0077C8).copy(alpha = 0.18f),
                borderColor = Color(0xFF0077C8),
                title = "telenor",
                titleColor = Color(0xFF38BDF8),
                plmn = plmn ?: "242-01"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF0077C8)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        drawLine(Color.White, Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.8f), strokeWidth = 2.8f, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.8f, h * 0.2f), Offset(w * 0.2f, h * 0.8f), strokeWidth = 2.8f, cap = StrokeCap.Round)
                    }
                }
            }
        }

        CarrierBrand.THREE -> {
            // Three (3 UK / Ireland / Austria / Scandinavia / WindTre)
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF18181B),
                borderColor = Color(0xFFFF7900),
                title = "Three (3)",
                titleColor = Color.White,
                plmn = plmn ?: "234-20"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF27272A)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("3", color = Color(0xFFFF7900), fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
            }
        }

        CarrierBrand.EE -> {
            // EE UK Aqua Teal & Yellow emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF007B85).copy(alpha = 0.22f),
                borderColor = Color(0xFFFFE600),
                title = "EE",
                titleColor = Color(0xFFFFE600),
                plmn = plmn ?: "234-30"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF007B85)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("EE", color = Color(0xFFFFE600), fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }
        }

        CarrierBrand.A1_TELEKOM -> {
            // A1 Telekom Austria & CEE Red/White emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFDA291C).copy(alpha = 0.18f),
                borderColor = Color(0xFFDA291C),
                title = "A1 Telekom",
                titleColor = Color.White,
                plmn = plmn ?: "232-01"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFDA291C)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("A1", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }
        }

        CarrierBrand.PROXIMUS -> {
            // Proximus Belgium Purple emblem
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFF5C2D91).copy(alpha = 0.22f),
                borderColor = Color(0xFFA855F7),
                title = "proximus",
                titleColor = Color(0xFFD8B4FE),
                plmn = plmn ?: "206-01"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF5C2D91)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("P", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                }
            }
        }

        CarrierBrand.ILIAD -> {
            // Iliad Italy / Play Poland
            CarrierBadgeContainer(
                modifier = modifier,
                bgColor = Color(0xFFD9000D).copy(alpha = 0.18f),
                borderColor = Color(0xFFD9000D),
                title = if (carrierName.lowercase().contains("play")) "PLAY" else "iliad",
                titleColor = Color(0xFFFF5252),
                plmn = plmn ?: "222-50"
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFD9000D)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (carrierName.lowercase().contains("play")) "P" else "il",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // ============================================================
        // DYNAMIC FALLBACK FOR ANY OTHER GLOBAL CARRIER
        // ============================================================
        CarrierBrand.GENERIC -> {
            val initials = carrierName
                .split(" ", "-", "_")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.take(1).uppercase() }
                .ifBlank { "OP" }

            Row(
                modifier = modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF090D16))
                    .border(1.dp, EmeraldSignal.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("carrier_operator_logo"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(EmeraldSignal.copy(alpha = 0.2f))
                        .border(1.dp, CyanNeon.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = CyanNeon,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column {
                    Text(
                        text = carrierName.take(16),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                    Text(
                        text = "PLMN ${plmn ?: "Auto"}",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = EmeraldSignal
                    )
                }
            }
        }
    }
}

@Composable
private fun CarrierBadgeContainer(
    modifier: Modifier = Modifier,
    bgColor: Color,
    borderColor: Color,
    title: String,
    titleColor: Color,
    plmn: String,
    iconContent: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("carrier_operator_logo"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        iconContent()
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = titleColor
            )
            Text(
                text = "PLMN $plmn",
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF94A3B8)
            )
        }
    }
}
