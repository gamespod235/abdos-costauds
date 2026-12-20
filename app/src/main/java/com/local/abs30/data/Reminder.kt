package com.local.abs30.data

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

/** Daily reminder chosen in the settings: the days of the week it shows up on, and its time. */
data class ReminderSettings(
    val enabled: Boolean = false,
    /** Bit 0 = Monday … bit 6 = Sunday. */
    val days: Int = 0b0011111,
    /** Minutes after midnight. */
    val minuteOfDay: Int = 18 * 60,
) {
    val time: LocalTime get() = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)

    fun isOn(day: DayOfWeek): Boolean = days and (1 shl (day.value - 1)) != 0

    fun toggle(day: DayOfWeek): ReminderSettings = copy(days = days xor (1 shl (day.value - 1)))

    /**
     * Next time the reminder must show up, strictly after [now], in [now]'s time zone; null when it is off or no
     * day is chosen. On a daylight-saving day, a time that does not exist moves forward to the first valid one.
     */
    fun next(now: ZonedDateTime): ZonedDateTime? {
        if (!enabled || days and 0b1111111 == 0) return null
        for (i in 0..7) {
            val date = now.toLocalDate().plusDays(i.toLong())
            if (!isOn(date.dayOfWeek)) continue
            val at = ZonedDateTime.of(date, time, now.zone)
            if (at.isAfter(now)) return at
        }
        return null
    }
}
