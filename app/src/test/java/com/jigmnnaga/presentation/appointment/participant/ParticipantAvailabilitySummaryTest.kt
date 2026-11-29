package com.jigmnnaga.presentation.appointment.participant

import com.jigmnnaga.domain.model.MySchedule
import com.jigmnnaga.domain.model.ScheduleAvailability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParticipantAvailabilitySummaryTest {

    private fun schedule(submitted: Boolean = true, vararg items: ScheduleAvailability) =
        MySchedule(submitted = submitted, availabilities = items.toList(), preferredLocationId = null)

    @Test
    fun `날짜 수와 전체 시간을 센다`() {
        val totals = schedule(
            true,
            ScheduleAvailability("2026-12-01", "09:00", "12:00"),
            ScheduleAvailability("2026-12-02", "13:00", "15:00"),
            ScheduleAvailability("2026-12-03", "18:00", "20:00")
        ).availabilityTotals()

        assertEquals(ParticipantAvailabilityTotals(days = 3, totalMinutes = 420), totals)
        assertEquals(7, totals?.hours)
        assertEquals(0, totals?.minutes)
    }

    @Test
    fun `같은 날짜는 한 번만 세고 시간은 더한다`() {
        val totals = schedule(
            true,
            ScheduleAvailability("2026-12-01", "09:00", "10:30"),
            ScheduleAvailability("2026-12-01", "14:00", "15:00")
        ).availabilityTotals()

        assertEquals(ParticipantAvailabilityTotals(days = 1, totalMinutes = 150), totals)
        assertEquals(2, totals?.hours)
        assertEquals(30, totals?.minutes)
    }

    @Test
    fun `24시 끝은 하루의 끝으로 계산한다`() {
        val totals = schedule(true, ScheduleAvailability("2026-12-01", "22:00", "24:00")).availabilityTotals()

        assertEquals(ParticipantAvailabilityTotals(days = 1, totalMinutes = 120), totals)
    }

    @Test
    fun `읽을 수 없거나 끝이 시작보다 빠른 항목은 건너뛴다`() {
        val totals = schedule(
            true,
            ScheduleAvailability("2026-12-01", "abc", "12:00"),
            ScheduleAvailability("2026-12-02", "15:00", "14:00"),
            ScheduleAvailability("2026-12-03", "10:00", "11:00")
        ).availabilityTotals()

        assertEquals(ParticipantAvailabilityTotals(days = 1, totalMinutes = 60), totals)
    }

    @Test
    fun `제출하지 않았거나 유효한 항목이 없으면 null이다`() {
        assertNull(schedule(false).availabilityTotals())
        assertNull(schedule(true).availabilityTotals())
        assertNull(schedule(true, ScheduleAvailability("2026-12-01", "x", "y")).availabilityTotals())
    }
}
