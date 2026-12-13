package com.example.utils

import com.example.model.FestivalDetectionResult
import com.example.model.FestivalThemeConfig
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

object FestivalThemeEngine {

    val FESTIVAL_THEMES: Map<String, FestivalThemeConfig> = linkedMapOf(
        "diwali" to FestivalThemeConfig(
            id = "diwali",
            label = "Diwali",
            hindiTitle = "शुभ दीपावली",
            greeting = "Shubh Deepavali — Festival of Lights & Knowledge",
            subtext = "May the lamps of wisdom illuminate every home in our Vidya Mandir family.",
            badgeEmoji = "🪔",
            accentStartHex = 0xFFB45309,
            accentEndHex = 0xFFF59E0B,
        ),
        "saraswati-puja" to FestivalThemeConfig(
            id = "saraswati-puja",
            label = "Saraswati Puja / Basant Panchami",
            hindiTitle = "वसंत पंचमी · सरस्वती पूजन",
            greeting = "Happy Basant Panchami & Maa Saraswati Puja",
            subtext = "Celebrating Maa Saraswati, Vidya, Music, and the bloom of spring learning.",
            badgeEmoji = "🪷",
            accentStartHex = 0xFFCA8A04,
            accentEndHex = 0xFFFACC15,
        ),
        "holi" to FestivalThemeConfig(
            id = "holi",
            label = "Holi",
            hindiTitle = "होली मंगलमय हो",
            greeting = "Happy Holi — Festival of Colors & Brotherhood",
            subtext = "Wishing students, teachers, and parents joyful colors and harmony.",
            badgeEmoji = "🎨",
            accentStartHex = 0xFFBE185D,
            accentEndHex = 0xFFF59E0B,
        ),
        "independence-day" to FestivalThemeConfig(
            id = "independence-day",
            label = "Independence Day (15 Aug)",
            hindiTitle = "स्वतंत्रता दिवस · 15 अगस्त",
            greeting = "Happy Independence Day · Jai Hind · Vande Mataram",
            subtext = "Honoring freedom, unity, and character-building education across India.",
            badgeEmoji = "🇮🇳",
            accentStartHex = 0xFFEA580C,
            accentEndHex = 0xFF15803D,
        ),
        "republic-day" to FestivalThemeConfig(
            id = "republic-day",
            label = "Republic Day (26 Jan)",
            hindiTitle = "गणतंत्र दिवस · 26 जनवरी",
            greeting = "Happy Republic Day · Proudly Celebrating Our Constitution",
            subtext = "Saluting the Republic of India with discipline, knowledge, and service.",
            badgeEmoji = "🇮🇳",
            accentStartHex = 0xFFEA580C,
            accentEndHex = 0xFF1D4ED8,
        ),
        "makar-sankranti" to FestivalThemeConfig(
            id = "makar-sankranti",
            label = "Makar Sankranti",
            hindiTitle = "मकर संक्रांति · उत्तरायण",
            greeting = "Happy Makar Sankranti & Uttarayan",
            subtext = "Celebrating warmth, harvest gratitude, and soaring aspirations.",
            badgeEmoji = "🪁",
            accentStartHex = 0xFF0369A1,
            accentEndHex = 0xFFF59E0B,
        ),
        "teachers-day" to FestivalThemeConfig(
            id = "teachers-day",
            label = "Teachers' Day (5 Sep)",
            hindiTitle = "शिक्षक दिवस · गुरु वंदना",
            greeting = "Happy Teachers' Day — Saluting Our Mentors & Acharyas",
            subtext = "Honoring the dedication of every guru shaping disciplined minds.",
            badgeEmoji = "📚",
            accentStartHex = 0xFF3730A3,
            accentEndHex = 0xFFD97706,
        ),
        "navratri-dussehra" to FestivalThemeConfig(
            id = "navratri-dussehra",
            label = "Navratri & Dussehra",
            hindiTitle = "शुभ नवरात्रि एवं विजयादशमी",
            greeting = "Shubh Navratri & Vijayadashami",
            subtext = "Celebrating strength, virtue, and the triumph of truth and knowledge.",
            badgeEmoji = "🌼",
            accentStartHex = 0xFF991B1B,
            accentEndHex = 0xFFEA580C,
        ),
    )

    val DESIGNER_FESTIVAL_OPTIONS: List<Triple<String, String, String>> = listOf(
        Triple("auto", "Auto Calendar (2026–2075)", "🗓️"),
        Triple("off", "Off (Standard Clean)", "⚪"),
        Triple("diwali", "Diwali (Lights & Diyas)", "🪔"),
        Triple("saraswati-puja", "Saraswati Puja / Basant", "🪷"),
        Triple("holi", "Holi (Colors & Gulal)", "🎨"),
        Triple("independence-day", "Independence Day (15 Aug)", "🇮🇳"),
        Triple("makar-sankranti", "Makar Sankranti (Kites)", "🪁"),
        Triple("republic-day", "Republic Day (26 Jan)", "🏛️"),
        Triple("navratri-dussehra", "Navratri / Dussehra", "🌼"),
        Triple("teachers-day", "Teachers' Day (5 Sep)", "📚"),
    )

    val CMS_EDITABLE_TEXT_FIELDS: List<Triple<String, String, String>> = listOf(
        Triple("site.portal_name", "Portal Brand Name", "SARASWATI"),
        Triple("site.school_name", "School Name", "Saraswati Shishu Vidya Mandir"),
        Triple("site.motto", "Sanskrit / School Motto", "सा विद्या या विमुक्तये | Nurturing Values, Excellence & Modern Learning"),
        Triple("hero.headline", "Public Hero Headline", "Where timeless Indian sanskar meets smart modern academics."),
        Triple("hero.subtext", "Hero Description", "Welcome to Saraswati Shishu Vidya Mandir, Musafirkhana, Amethi — an institution rooted in character, discipline, and cultural heritage."),
        Triple("about.headline", "Principal Message Headline", "Building disciplined minds and compassionate citizens for tomorrow."),
    )

    private const val IST_OFFSET_MS = (5.5 * 3600 * 1000).toLong()
    private const val DAY_MS = 86400_000L

    private fun toJulian(dateMs: Long): Double = dateMs / DAY_MS.toDouble() + 2440587.5

    private fun sunLongitudeDeg(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
        val m = ((357.52911 + 35999.05029 * t - 0.0001537 * t * t) * PI) / 180.0
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(m) +
            (0.019993 - 0.000101 * t) * sin(2 * m) +
            0.000289 * sin(3 * m)
        return (((l0 + c) % 360.0) + 360.0) % 360.0
    }

    private fun moonLongitudeDeg(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val lp = 218.3164477 + 481267.88123421 * t
        val d = ((297.8501921 + 445267.1114034 * t) * PI) / 180.0
        val m = ((357.5291092 + 35999.0502909 * t) * PI) / 180.0
        val mp = ((134.9633964 + 477198.8675055 * t) * PI) / 180.0
        val f = ((93.272095 + 483202.0175233 * t) * PI) / 180.0
        val lon = lp + 6.288774 * sin(mp) + 1.274027 * sin(2 * d - mp) + 0.658314 * sin(2 * d) +
            0.213618 * sin(2 * mp) - 0.185116 * sin(m) - 0.114332 * sin(2 * f)
        return ((lon % 360.0) + 360.0) % 360.0
    }

    private fun elongationDeg(jd: Double): Double =
        (((moonLongitudeDeg(jd) - sunLongitudeDeg(jd)) % 360.0) + 360.0) % 360.0

    private fun formatUtcDateKey(ms: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return sdf.format(Date(ms))
    }

    private fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val parts = dateKey.split("-").mapNotNull { it.toIntOrNull() }
        if (parts.size != 3) return dateKey
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(parts[0], parts[1] - 1, parts[2], 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return formatUtcDateKey(cal.timeInMillis)
    }

    data class LunarYearDates(val basantPanchami: String, val holi: String, val dussehra: String, val diwali: String)

    fun computeLunarFestivalsForYear(year: Int): LunarYearDates {
        val calStart = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year - 1, Calendar.DECEMBER, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val calEnd = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year + 1, Calendar.FEBRUARY, 15, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMs = calStart.timeInMillis
        val endMs = calEnd.timeInMillis
        val stepMs = 6L * 3600L * 1000L
        val newMoons = mutableListOf<Pair<Long, Int>>()
        var prevDiff = elongationDeg(toJulian(startMs))
        var ms = startMs + stepMs
        while (ms <= endMs) {
            val curDiff = elongationDeg(toJulian(ms))
            if (prevDiff > 300.0 && curDiff < 60.0) {
                var lo = ms - stepMs
                var hi = ms
                repeat(24) {
                    val mid = (lo + hi) / 2L
                    if (elongationDeg(toJulian(mid)) > 180.0) lo = mid else hi = mid
                }
                val exactMs = (lo + hi) / 2L
                val calNm = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = exactMs }
                val nmYear = calNm.get(Calendar.YEAR)
                val ayanamsha = 24.23 + (nmYear - 2026) * 0.01396
                val sidSun = (((sunLongitudeDeg(toJulian(exactMs)) - ayanamsha) % 360.0) + 360.0) % 360.0
                newMoons.add(exactMs to floor(sidSun / 30.0).toInt())
            }
            prevDiff = curDiff
            ms += stepMs
        }

        var basant = "$year-01-23"
        var holi = "$year-03-04"
        var dussehra = "$year-10-20"
        var diwali = "$year-11-08"

        val calTmp = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        for (i in 0 until newMoons.size - 1) {
            val (ms0, r0) = newMoons[i]
            val (ms1, r1) = newMoons[i + 1]
            if (r0 == r1) continue
            calTmp.timeInMillis = ms0 + 5L * DAY_MS + IST_OFFSET_MS
            val shuklaYear = calTmp.get(Calendar.YEAR)
            calTmp.timeInMillis = ms1 + IST_OFFSET_MS
            val amavasyaYear = calTmp.get(Calendar.YEAR)

            if (r0 == 9 && shuklaYear == year) basant = formatUtcDateKey(ms0 + (4.9 * DAY_MS).toLong() + IST_OFFSET_MS)
            if (r0 == 10 && shuklaYear == year) holi = formatUtcDateKey(ms0 + (15.2 * DAY_MS).toLong() + IST_OFFSET_MS)
            if (r0 == 5 && shuklaYear == year) dussehra = formatUtcDateKey(ms0 + (9.6 * DAY_MS).toLong() + IST_OFFSET_MS)
            if (r0 == 5 && r1 == 6 && amavasyaYear == year) {
                val istHour = calTmp.get(Calendar.HOUR_OF_DAY)
                diwali = if (istHour >= 16) formatUtcDateKey(ms1 + IST_OFFSET_MS) else formatUtcDateKey(ms1 - 12L * 3600L * 1000L + IST_OFFSET_MS)
            }
        }
        return LunarYearDates(basant, holi, dussehra, diwali)
    }

    private fun isWithinWindow(target: String, anchor: String, before: Int, after: Int): Boolean {
        return target >= shiftDateKey(anchor, -before) && target <= shiftDateKey(anchor, after)
    }

    fun detectIndianFestivalByDate(date: Date = Date()): FestivalDetectionResult? {
        val cal = Calendar.getInstance().apply { time = date }
        val year = cal.get(Calendar.YEAR)
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
        val mmdd = dateKey.substring(5)
        when (mmdd) {
            "01-25", "01-26" -> return FESTIVAL_THEMES["republic-day"]?.let { FestivalDetectionResult(it, dateKey, "auto-calendar") }
            "08-14", "08-15" -> return FESTIVAL_THEMES["independence-day"]?.let { FestivalDetectionResult(it, dateKey, "auto-calendar") }
            "09-05" -> return FESTIVAL_THEMES["teachers-day"]?.let { FestivalDetectionResult(it, dateKey, "auto-calendar") }
            "01-14" -> return FESTIVAL_THEMES["makar-sankranti"]?.let { FestivalDetectionResult(it, dateKey, "auto-calendar") }
        }
        val lunar = computeLunarFestivalsForYear(year)
        if (isWithinWindow(dateKey, lunar.diwali, 2, 1)) return FESTIVAL_THEMES["diwali"]?.let { FestivalDetectionResult(it, dateKey, "auto-calendar") }
        if (isWithinWindow(dateKey, lunar.holi, 1, 1)) return FESTIVAL_THEMES["holi"]?.let { FestivalDetectionResult(it, dateKey, "auto-calendar") }
        if (isWithinWindow(dateKey, lunar.basantPanchami, 1, 0)) return FESTIVAL_THEMES["saraswati-puja"]?.let { FestivalDetectionResult(it, dateKey, "auto-calendar") }
        if (isWithinWindow(dateKey, lunar.dussehra, 8, 0)) return FESTIVAL_THEMES["navratri-dussehra"]?.let { FestivalDetectionResult(it, dateKey, "auto-calendar") }
        return null
    }

    fun resolveActiveFestival(rawMode: String?, date: Date = Date()): FestivalDetectionResult? {
        val mode = rawMode.orEmpty().trim().lowercase(Locale.US).ifBlank { "auto" }
        if (mode == "off") return null
        if (mode == "auto") return detectIndianFestivalByDate(date)
        val theme = FESTIVAL_THEMES[mode] ?: return detectIndianFestivalByDate(date)
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
        return FestivalDetectionResult(theme, dateKey, "designer-override")
    }
}
