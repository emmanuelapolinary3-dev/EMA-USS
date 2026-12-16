package com.example.domain.model

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/**
 * API-24-safe immutable calendar date for NECTA exam scheduling.
 * Avoids java.time API 26 requirements while keeping deterministic date arithmetic.
 */
data class ExamDate(
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int // 1..31
) : Comparable<ExamDate> {

    override fun compareTo(other: ExamDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return dayOfMonth.compareTo(other.dayOfMonth)
    }

    fun toCalendar(utc: Boolean = false): Calendar {
        val cal = if (utc) {
            GregorianCalendar(TimeZone.getTimeZone("UTC"))
        } else {
            GregorianCalendar()
        }
        cal.clear()
        cal.set(year, month - 1, dayOfMonth, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun toUtcMidnightMillis(): Long {
        val cal = GregorianCalendar(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, month - 1, dayOfMonth, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun dayOfWeek(): Int = toCalendar().get(Calendar.DAY_OF_WEEK)

    fun isWeekend(): Boolean {
        val dow = dayOfWeek()
        return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
    }

    fun plusDays(days: Int): ExamDate {
        val cal = toCalendar()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return ExamDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun minusDays(days: Int): ExamDate = plusDays(-days)

    fun isoString(): String = "%04d-%02d-%02d".format(year, month, dayOfMonth)

    fun dayNameSwahili(): String = when (dayOfWeek()) {
        Calendar.MONDAY -> "Jumatatu"
        Calendar.TUESDAY -> "Jumanne"
        Calendar.WEDNESDAY -> "Jumatano"
        Calendar.THURSDAY -> "Alhamisi"
        Calendar.FRIDAY -> "Ijumaa"
        Calendar.SATURDAY -> "Jumamosi"
        Calendar.SUNDAY -> "Jumapili"
        else -> ""
    }

    fun dayNameEnglish(): String = when (dayOfWeek()) {
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        Calendar.FRIDAY -> "Friday"
        Calendar.SATURDAY -> "Saturday"
        Calendar.SUNDAY -> "Sunday"
        else -> ""
    }

    fun monthShortSwahili(): String = when (month) {
        1 -> "Jan"
        2 -> "Feb"
        3 -> "Mac"
        4 -> "Apr"
        5 -> "Mei"
        6 -> "Jun"
        7 -> "Jul"
        8 -> "Ago"
        9 -> "Sep"
        10 -> "Okt"
        11 -> "Nov"
        12 -> "Des"
        else -> ""
    }

    fun monthFullSwahili(): String = when (month) {
        1 -> "Januari"
        2 -> "Februari"
        3 -> "Machi"
        4 -> "Aprili"
        5 -> "Mei"
        6 -> "Juni"
        7 -> "Julai"
        8 -> "Agosti"
        9 -> "Septemba"
        10 -> "Oktoba"
        11 -> "Novemba"
        12 -> "Desemba"
        else -> ""
    }

    fun formatSwahiliFull(): String = "${dayNameSwahili()}, $dayOfMonth ${monthFullSwahili()} $year"

    fun formatShort(): String = "$dayOfMonth ${monthShortSwahili()}"

    fun formatShortWithYear(): String = "$dayOfMonth ${monthShortSwahili()} $year"

    companion object {
        fun fromUtcMillis(millis: Long): ExamDate {
            val cal = GregorianCalendar(TimeZone.getTimeZone("UTC"))
            cal.timeInMillis = millis
            return ExamDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun parseIso(iso: String): ExamDate? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return ExamDate(y, m, d)
        }

        fun today(): ExamDate {
            val cal = GregorianCalendar()
            return ExamDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

data class PublicHoliday(
    val month: Int,
    val dayOfMonth: Int,
    val nameSw: String,
    val nameEn: String
)

data class SkippedDay(
    val date: ExamDate,
    val reasonSw: String,
    val reasonEn: String,
    val isHoliday: Boolean
)

object TanzaniaHolidays {
    val fixedHolidays: List<PublicHoliday> = listOf(
        PublicHoliday(1, 1, "Mwaka Mpya", "New Year's Day"),
        PublicHoliday(1, 12, "Siku ya Mapinduzi", "Zanzibar Revolution Day"),
        PublicHoliday(4, 7, "Siku ya Karume", "Karume Day"),
        PublicHoliday(4, 26, "Siku ya Muungano", "Union Day"),
        PublicHoliday(5, 1, "Siku ya Wafanyakazi", "Workers' Day"),
        PublicHoliday(7, 7, "Siku ya Saba Saba", "Saba Saba Day"),
        PublicHoliday(8, 8, "Siku ya Nane Nane", "Nane Nane Day"),
        PublicHoliday(10, 14, "Siku ya Nyerere", "Nyerere Day"),
        PublicHoliday(12, 9, "Siku ya Uhuru", "Independence Day"),
        PublicHoliday(12, 25, "Krismasi", "Christmas Day"),
        PublicHoliday(12, 26, "Siku ya Zawadi", "Boxing Day")
    )

    fun findHoliday(date: ExamDate, customHolidays: Set<ExamDate>): PublicHoliday? {
        fixedHolidays.firstOrNull { it.month == date.month && it.dayOfMonth == date.dayOfMonth }
            ?.let { return it }
        if (date in customHolidays) {
            return PublicHoliday(
                month = date.month,
                dayOfMonth = date.dayOfMonth,
                nameSw = "Sikukuu Maalum / Mapumziko",
                nameEn = "Custom Holiday"
            )
        }
        return null
    }
}
