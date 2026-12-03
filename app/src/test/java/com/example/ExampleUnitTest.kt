package com.example

import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun overnightSchedule_matchesEveningAndNextMorning() {
    val schedule =
      com.example.data.local.ScheduleEntity(
        name = "Sleep",
        startHour = 22,
        startMinute = 0,
        endHour = 7,
        endMinute = 0,
        daysMask = com.example.data.local.ScheduleEntity.ALL_DAYS_MASK,
        isEnabled = true,
      )
    assertTrue(schedule.isActiveAt(java.time.DayOfWeek.MONDAY, java.time.LocalTime.of(23, 30)))
    assertTrue(schedule.isActiveAt(java.time.DayOfWeek.TUESDAY, java.time.LocalTime.of(6, 15)))
    assertFalse(schedule.isActiveAt(java.time.DayOfWeek.TUESDAY, java.time.LocalTime.of(12, 0)))
  }

  @Test
  fun weekdaySchedule_skipsWeekend() {
    val schedule =
      com.example.data.local.ScheduleEntity(
        name = "Study",
        startHour = 18,
        startMinute = 0,
        endHour = 21,
        endMinute = 0,
        daysMask = com.example.data.local.ScheduleEntity.WEEKDAYS_MASK,
        isEnabled = true,
      )
    assertTrue(schedule.isActiveAt(java.time.DayOfWeek.WEDNESDAY, java.time.LocalTime.of(19, 0)))
    assertFalse(schedule.isActiveAt(java.time.DayOfWeek.SATURDAY, java.time.LocalTime.of(19, 0)))
  }
}
