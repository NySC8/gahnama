package ir.gahnama

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * جدول رسمی آغاز ماه‌های قمری در ایران (به‌جای محاسبهٔ ام‌القری).
 * منبع: گزارش‌های ستاد استهلال دفتر رهبری (ربیع‌الاول، ربیع‌الثانی و رجب ۱۴۴۸)، تقویم رسمی ۱۴۰۵ و ۱۴۰۶
 * (تاریخ تعطیلات مذهبی). ماه‌هایی که ثبت نشده‌اند (مثل جمادی‌الاول ۱۴۴۸) با محاسبه نمایش داده می‌شوند.
 * برای ماه‌های بعدی، هر ماه که گزارش استهلالش آمد یک خط به همین فهرست اضافه کنید.
 */
object HijriTable {
    private class S(val y: Int, val m: Int, val d: LocalDate) { val idx get() = y * 12 + m - 1 }
    private fun s(y: Int, m: Int, iso: String) = S(y, m, LocalDate.parse(iso))

    private val starts = listOf(
        s(1447, 12, "2026-05-18"),
        s(1448, 1, "2026-06-16"), s(1448, 2, "2026-07-16"), s(1448, 3, "2026-08-14"), s(1448, 4, "2026-09-13"),
        s(1448, 6, "2026-11-11"), s(1448, 7, "2026-12-11"), s(1448, 8, "2027-01-10"), s(1448, 9, "2027-02-08"),
        s(1448, 10, "2027-03-10"), s(1448, 12, "2027-05-08"),
        s(1449, 1, "2027-06-06"), s(1449, 2, "2027-07-06"), s(1449, 3, "2027-08-04"),
        s(1449, 6, "2027-10-31"), s(1449, 7, "2027-11-30"), s(1449, 8, "2027-12-30"), s(1449, 9, "2028-01-28"), s(1449, 10, "2028-02-27"),
    ).sortedBy { it.d }

    /** تاریخ قمری رسمی، یا null اگر برای آن روز دادهٔ رسمی نداریم */
    fun at(date: LocalDate): YMD? {
        val k = starts.indexOfLast { !it.d.isAfter(date) }
        if (k < 0) return null
        val cur = starts[k]
        val day = ChronoUnit.DAYS.between(cur.d, date).toInt() + 1
        val next = starts.getOrNull(k + 1)
        // اگر آغاز ماه بعد ثبت نشده، فقط تا روز ۲۹ مطمئنیم (طول ماه ۲۹ یا ۳۰ است)
        val ok = (next != null && next.idx == cur.idx + 1) || day <= 29
        return if (ok) YMD(cur.y, cur.m, day) else null
    }
}
