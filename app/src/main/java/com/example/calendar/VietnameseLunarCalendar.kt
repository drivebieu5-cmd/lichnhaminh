package com.example.calendar

import com.example.data.model.LunarDateInfo
import java.util.Calendar
import kotlin.math.floor
import kotlin.math.sin

/**
 * Accurate Vietnamese Lunar Calendar converter based on the standard UTC+7
 * astronomical algorithm (Hồ Ngọc Đức). Zero network calls, zero external dependencies.
 */
object VietnameseLunarCalendar {
    private const val TZ_VIETNAM = 7.0
    private const val PI = Math.PI

    private val CAN = arrayOf(
        "Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý"
    )
    private val CHI = arrayOf(
        "Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"
    )
    private val CHI_HOURS = arrayOf(
        "Tý (23-1h)", "Sửu (1-3h)", "Dần (3-5h)", "Mão (5-7h)",
        "Thìn (7-9h)", "Tỵ (9-11h)", "Ngọ (11-13h)", "Mùi (13-15h)",
        "Thân (15-17h)", "Dậu (17-19h)", "Tuất (19-21h)", "Hợi (21-23h)"
    )

    // Standard Vietnamese auspicious hour indices per day's Địa Chi group
    private val AUSPICIOUS_BY_CHI_MOD6 = arrayOf(
        intArrayOf(0, 1, 3, 6, 8, 9),   // Tý, Ngọ
        intArrayOf(2, 3, 5, 8, 10, 11), // Sửu, Mùi
        intArrayOf(0, 1, 4, 5, 7, 10),  // Dần, Thân
        intArrayOf(0, 2, 3, 6, 7, 9),   // Mão, Dậu
        intArrayOf(2, 4, 5, 8, 9, 11),  // Thìn, Tuất
        intArrayOf(1, 4, 6, 7, 10, 11)  // Tỵ, Hợi
    )

    fun getInfo(calendar: Calendar): LunarDateInfo {
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val month = calendar.get(Calendar.MONTH) + 1
        val year = calendar.get(Calendar.YEAR)
        return getInfo(day, month, year)
    }

    fun getInfo(solarDay: Int, solarMonth: Int, solarYear: Int): LunarDateInfo {
        val jd = jdFromDate(solarDay, solarMonth, solarYear)
        val (lunarDay, lunarMonth, lunarYear, isLeap) = convertSolar2Lunar(
            solarDay, solarMonth, solarYear, TZ_VIETNAM
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, solarYear)
            set(Calendar.MONTH, solarMonth - 1)
            set(Calendar.DAY_OF_MONTH, solarDay)
        }
        val dayOfWeekLabel = dayOfWeekName(cal.get(Calendar.DAY_OF_WEEK))

        val canYearIdx = (lunarYear + 6) % 10
        val chiYearIdx = (lunarYear + 8) % 12
        val canChiYear = "${CAN[canYearIdx]} ${CHI[chiYearIdx]}"

        val canMonthIdx = ((lunarYear * 12 + lunarMonth + 3) % 10 + 10) % 10
        val chiMonthIdx = ((lunarMonth + 1) % 12 + 12) % 12
        val canChiMonth = "${CAN[canMonthIdx]} ${CHI[chiMonthIdx]}"

        val canDayIdx = (jd + 9) % 10
        val chiDayIdx = (jd + 1) % 12
        val canChiDay = "${CAN[canDayIdx]} ${CHI[chiDayIdx]}"

        val auspicious = AUSPICIOUS_BY_CHI_MOD6[chiDayIdx % 6].map { CHI_HOURS[it] }
        val festival = festivalNoteFor(solarDay, solarMonth, lunarDay, lunarMonth, isLeap)

        return LunarDateInfo(
            solarDay = solarDay,
            solarMonth = solarMonth,
            solarYear = solarYear,
            lunarDay = lunarDay,
            lunarMonth = lunarMonth,
            lunarYear = lunarYear,
            isLeapMonth = isLeap,
            canChiYear = canChiYear,
            canChiMonth = canChiMonth,
            canChiDay = canChiDay,
            dayOfWeekLabel = dayOfWeekLabel,
            auspiciousHours = auspicious,
            festivalNote = festival
        )
    }

    fun dayOfWeekName(calendarDayOfWeek: Int): String = when (calendarDayOfWeek) {
        Calendar.MONDAY -> "Thứ Hai"
        Calendar.TUESDAY -> "Thứ Ba"
        Calendar.WEDNESDAY -> "Thứ Tư"
        Calendar.THURSDAY -> "Thứ Năm"
        Calendar.FRIDAY -> "Thứ Sáu"
        Calendar.SATURDAY -> "Thứ Bảy"
        Calendar.SUNDAY -> "Chủ Nhật"
        else -> ""
    }

    /**
     * Converts Calendar.DAY_OF_WEEK (SUN=1..SAT=7) into ISO day (MON=1..SUN=7).
     */
    fun toIsoDayOfWeek(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    fun isoDayLabel(isoDay: Int, short: Boolean = false): String = if (short) {
        when (isoDay) {
            1 -> "T2"
            2 -> "T3"
            3 -> "T4"
            4 -> "T5"
            5 -> "T6"
            6 -> "T7"
            7 -> "CN"
            else -> ""
        }
    } else {
        when (isoDay) {
            1 -> "Thứ Hai"
            2 -> "Thứ Ba"
            3 -> "Thứ Tư"
            4 -> "Thứ Năm"
            5 -> "Thứ Sáu"
            6 -> "Thứ Bảy"
            7 -> "Chủ Nhật"
            else -> ""
        }
    }

    fun lunarDayMonthShort(info: LunarDateInfo): String {
        val leapSuffix = if (info.isLeapMonth) " nhuận" else ""
        return "${info.lunarDay}/${info.lunarMonth}$leapSuffix"
    }

    private fun festivalNoteFor(
        solarDay: Int,
        solarMonth: Int,
        lunarDay: Int,
        lunarMonth: Int,
        isLeap: Boolean
    ): String? {
        if (!isLeap) {
            when {
                lunarMonth == 1 && lunarDay == 1 -> return "Mùng 1 Tết Nguyên Đán"
                lunarMonth == 1 && lunarDay == 2 -> return "Mùng 2 Tết Nguyên Đán"
                lunarMonth == 1 && lunarDay == 3 -> return "Mùng 3 Tết Nguyên Đán"
                lunarMonth == 1 && lunarDay == 15 -> return "Rằm tháng Giêng (Tết Nguyên Tiêu)"
                lunarMonth == 3 && lunarDay == 10 -> return "Giỗ Tổ Hùng Vương"
                lunarMonth == 4 && lunarDay == 15 -> return "Lễ Phật Đản"
                lunarMonth == 5 && lunarDay == 5 -> return "Tết Đoan Ngọ"
                lunarMonth == 7 && lunarDay == 15 -> return "Lễ Vu Lan"
                lunarMonth == 8 && lunarDay == 15 -> return "Tết Trung Thu"
                lunarMonth == 12 && lunarDay == 23 -> return "Tiễn Ông Công Ông Táo"
                lunarDay == 1 -> return "Ngày Mùng 1 âm lịch"
                lunarDay == 15 -> return "Ngày Rằm âm lịch"
            }
        }
        return when {
            solarMonth == 1 && solarDay == 1 -> "Tết Dương lịch"
            solarMonth == 3 && solarDay == 8 -> "Ngày Quốc tế Phụ nữ"
            solarMonth == 4 && solarDay == 30 -> "Ngày Giải phóng miền Nam"
            solarMonth == 5 && solarDay == 1 -> "Ngày Quốc tế Lao động"
            solarMonth == 6 && solarDay == 1 -> "Ngày Quốc tế Thiếu nhi"
            solarMonth == 9 && solarDay == 2 -> "Ngày Quốc khánh"
            solarMonth == 10 && solarDay == 20 -> "Ngày Phụ nữ Việt Nam"
            solarMonth == 11 && solarDay == 20 -> "Ngày Nhà giáo Việt Nam"
            solarMonth == 12 && solarDay == 24 -> "Đêm Giáng sinh"
            else -> null
        }
    }

    private data class LunarTuple(val day: Int, val month: Int, val year: Int, val isLeap: Boolean)

    private fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        }
        return jd
    }

    private fun newMoon(k: Int): Double {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180.0
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 -= 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 += 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 -= 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 -= 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 += 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltat = if (t < -11) {
            0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        } else {
            -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        return jd1 + c1 - deltat
    }

    private fun getNewMoonDay(k: Int, timeZone: Double): Int =
        floor(newMoon(k) + 0.5 + timeZone / 24.0).toInt()

    private fun sunLongitude(jdn: Double): Double {
        val t = (jdn - 2451545.0) / 36525.0
        val t2 = t * t
        val dr = PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = l0 + dl
        l *= dr
        l -= PI * 2 * floor(l / (PI * 2))
        return l
    }

    private fun getSunLongitude(dayNumber: Int, timeZone: Double): Int =
        floor(sunLongitude(dayNumber - 0.5 - timeZone / 24.0) / PI * 6.0).toInt()

    private fun getLunarMonth11(yy: Int, timeZone: Double): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = getNewMoonDay(k, timeZone)
        val sunLong = getSunLongitude(nm, timeZone)
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    private fun getLeapMonthOffset(a11: Int, timeZone: Double): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var last = 0
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }

    private fun convertSolar2Lunar(dd: Int, mm: Int, yy: Int, timeZone: Double): LunarTuple {
        val dayNumber = jdFromDate(dd, mm, yy)
        val k = floor((dayNumber - 2415021.076998695) / 29.530588853).toInt()
        var monthStart = getNewMoonDay(k + 1, timeZone)
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, timeZone)
        }
        var a11 = getLunarMonth11(yy, timeZone)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = yy
            a11 = getLunarMonth11(yy - 1, timeZone)
        } else {
            lunarYear = yy + 1
            b11 = getLunarMonth11(yy + 1, timeZone)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = floor((monthStart - a11) / 29.0).toInt()
        var isLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, timeZone)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) {
                    isLeap = true
                }
            }
        }
        if (lunarMonth > 12) {
            lunarMonth -= 12
        }
        if (lunarMonth >= 11 && diff < 4) {
            lunarYear -= 1
        }
        return LunarTuple(lunarDay, lunarMonth, lunarYear, isLeap)
    }
}
