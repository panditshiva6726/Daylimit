package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("LimitIt", appName)
  }

  @Test
  fun `overnight schedule matches evening and next morning`() {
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
    org.junit.Assert.assertTrue(
      schedule.isActiveAt(java.time.DayOfWeek.MONDAY, java.time.LocalTime.of(23, 30))
    )
    org.junit.Assert.assertTrue(
      schedule.isActiveAt(java.time.DayOfWeek.TUESDAY, java.time.LocalTime.of(6, 15))
    )
    org.junit.Assert.assertFalse(
      schedule.isActiveAt(java.time.DayOfWeek.TUESDAY, java.time.LocalTime.of(12, 0))
    )
  }
}
