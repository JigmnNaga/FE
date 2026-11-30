package com.jigmnnaga.presentation.appointment.create

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AppointmentDeadlineRulesTest {

    private val today = AppointmentDate(2026, 11, 30)

    @Test
    fun todayIsSelectableWhenFirstCandidateIsToday() {
        assertTrue(isDeadlineDateSelectable(today, today, today))
    }

    @Test
    fun dayAfterFirstCandidateIsNotSelectable() {
        assertFalse(isDeadlineDateSelectable(AppointmentDate(2026, 12, 1), today, today))
    }

    @Test
    fun firstCandidateDayItselfIsSelectable() {
        val first = AppointmentDate(2026, 12, 5)
        assertTrue(isDeadlineDateSelectable(first, today, first))
        assertTrue(isDeadlineDateSelectable(AppointmentDate(2026, 12, 4), today, first))
    }

    @Test
    fun pastDatesAreNeverSelectable() {
        assertFalse(isDeadlineDateSelectable(AppointmentDate(2026, 11, 29), today, AppointmentDate(2026, 12, 5)))
    }

    @Test
    fun anyFutureDateIsSelectableBeforeFirstCandidateIsPicked() {
        assertTrue(isDeadlineDateSelectable(AppointmentDate(2027, 1, 20), today, null))
        assertFalse(isDeadlineDateSelectable(AppointmentDate(2026, 11, 29), today, null))
    }

    @Test
    fun customDeadlineOnTheFirstCandidateDayIsSentAsEndOfThatDay() {
        val now = Calendar.getInstance(TimeZone.getTimeZone("Asia/Seoul")).apply {
            clear()
            set(2026, 10, 30, 14, 0, 0)
        }.timeInMillis

        assertEquals(
            "2026-11-30T23:59:59",
            responseDeadlineRequest(AppointmentDeadlineChoice.CUSTOM_DATE, today, now)
        )
    }
}
