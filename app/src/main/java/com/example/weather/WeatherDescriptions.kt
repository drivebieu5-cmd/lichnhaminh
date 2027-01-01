package com.example.weather

import com.example.data.model.DailyWeather

object WeatherDescriptions {
    fun describe(code: Int): String = when (code) {
        0 -> "Trời quang, nắng đẹp"
        1 -> "Ít mây, có nắng"
        2 -> "Mây rải rác, nắng nhẹ"
        3 -> "Nhiều mây, trời âm u"
        45, 48 -> "Có sương mù"
        51 -> "Mưa phùn nhẹ"
        53 -> "Mưa phùn vừa"
        55 -> "Mưa phùn dày"
        56, 57 -> "Mưa phùn lạnh"
        61 -> "Mưa nhỏ"
        63 -> "Mưa vừa"
        65 -> "Mưa to"
        66, 67 -> "Mưa lạnh"
        71, 73, 75, 77 -> "Có tuyết rơi"
        80 -> "Mưa rào nhẹ"
        81 -> "Mưa rào vừa"
        82 -> "Mưa rào rất to"
        95 -> "Có dông sét"
        96, 99 -> "Mưa dông kèm gió mạnh"
        else -> "Thời tiết ổn định"
    }

    fun isRainy(code: Int): Boolean = code in setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)

    fun isThunderstorm(code: Int): Boolean = code in setOf(95, 96, 99)

    fun isSunny(code: Int): Boolean = code in setOf(0, 1)

    fun isCloudy(code: Int): Boolean = code in setOf(2, 3, 45, 48)

    fun adviceForToday(day: DailyWeather): String = when {
        isThunderstorm(day.weatherCode) || day.rainProbabilityPercent >= 70 ->
            "Khả năng mưa cao, nhớ mang áo mưa hoặc dù cho cả nhà."
        day.rainProbabilityPercent >= 40 || isRainy(day.weatherCode) ->
            "Có thể có mưa, nên chuẩn bị áo mưa gọn nhẹ khi đi học và đi làm."
        day.tempMaxC >= 35.0 ->
            "Trời nắng nóng, nhắc các con mang bình nước và mũ nón."
        day.tempMinC <= 19.0 ->
            "Sáng sớm trời se lạnh, nên khoác thêm áo mỏng cho các con."
        else ->
            "Thời tiết thuận lợi cho các con đi học."
    }

    fun shortDateLabel(dateIso: String, index: Int): String {
        val parts = dateIso.split("-")
        val ddmm = if (parts.size == 3) "${parts[2]}/${parts[1]}" else dateIso
        return when (index) {
            0 -> "Hôm nay ($ddmm)"
            1 -> "Ngày mai ($ddmm)"
            else -> ddmm
        }
    }
}
