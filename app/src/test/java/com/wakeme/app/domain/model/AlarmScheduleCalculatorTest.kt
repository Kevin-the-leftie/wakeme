package com.wakeme.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmScheduleCalculatorTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun oneTimeAlarmLaterTodaySchedulesSameDay() {
        val now = ZonedDateTime.of(2026, 5, 10, 6, 30, 0, 0, utc)
        val expected = ZonedDateTime.of(2026, 5, 10, 7, 15, 0, 0, utc)

        val actual = AlarmScheduleCalculator.nextTriggerMillis(
            hour = 7,
            minute = 15,
            repeatDaysMask = 0,
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = utc
        )

        assertEquals(expected.toInstant().toEpochMilli(), actual)
    }

    @Test
    fun oneTimeAlarmEarlierTodayRollsToTomorrow() {
        val now = ZonedDateTime.of(2026, 5, 10, 9, 0, 0, 0, utc)
        val expected = ZonedDateTime.of(2026, 5, 11, 7, 15, 0, 0, utc)

        val actual = AlarmScheduleCalculator.nextTriggerMillis(
            hour = 7,
            minute = 15,
            repeatDaysMask = 0,
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = utc
        )

        assertEquals(expected.toInstant().toEpochMilli(), actual)
    }

    @Test
    fun weekdayAlarmOnSaturdaySkipsToMonday() {
        // 2026-05-09 is Saturday
        val saturday = ZonedDateTime.of(2026, 5, 9, 8, 0, 0, 0, utc)
        val monday = ZonedDateTime.of(2026, 5, 11, 7, 0, 0, 0, utc)

        val actual = AlarmScheduleCalculator.nextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDaysMask = DayOfWeekMask.WEEKDAYS,
            nowMillis = saturday.toInstant().toEpochMilli(),
            zoneId = utc
        )

        assertEquals(monday.toInstant().toEpochMilli(), actual)
    }

    @Test
    fun distanceCalculatorParsesAndMeasuresSanely() {
        val parsed = DistanceCalculator.parseCoordinates("37.7749, -122.4194")
        assertEquals(37.7749 to -122.4194, parsed)
        assertNull(DistanceCalculator.parseCoordinates("95.0, 10.0"))

        val meters = DistanceCalculator.haversineMeters(37.7749, -122.4194, 37.7794, -122.4194)
        assertTrue(meters in 480.0..520.0)
    }
}
