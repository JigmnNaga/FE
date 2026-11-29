package com.jigmnnaga.presentation.appointment.participant

import android.content.Context
import com.jigmnnaga.R
import com.jigmnnaga.domain.model.MySchedule

/** 내가 제출한 일정을 "N일 · M시간"으로 보여 주기 위한 합계. */
data class ParticipantAvailabilityTotals(val days: Int, val totalMinutes: Int) {
    val hours: Int get() = totalMinutes / 60
    val minutes: Int get() = totalMinutes % 60
}

/**
 * 제출한 일정에서 선택한 날짜 수와 전체 시간을 센다.
 * 같은 날짜가 여러 번 있으면 날짜는 한 번만 세고, 시간은 모두 더한다.
 * 읽을 수 없거나 끝이 시작보다 빠른 항목은 건너뛴다. 제출한 일정이 없으면 null.
 */
fun MySchedule.availabilityTotals(): ParticipantAvailabilityTotals? {
    if (!submitted) return null
    val dates = mutableSetOf<String>()
    var minutes = 0
    availabilities.forEach {
        val start = parseMinutes(it.startTime) ?: return@forEach
        val end = parseMinutes(it.endTime) ?: return@forEach
        if (end <= start) return@forEach
        dates += it.date
        minutes += end - start
    }
    if (dates.isEmpty()) return null
    return ParticipantAvailabilityTotals(days = dates.size, totalMinutes = minutes)
}

/** `HH:mm`을 분으로 바꾼다. 하루의 끝을 뜻하는 `24:00`도 받는다. */
private fun parseMinutes(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size < 2) return null
    val hour = parts[0].toIntOrNull()?.takeIf { it in 0..24 } ?: return null
    val minute = parts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    val total = hour * 60 + minute
    return total.takeIf { it <= 24 * 60 }
}

/** 약속방 관리 화면에 보여 줄 "3일 · 7시간 선택 완료" 문구. 제출한 일정이 없으면 안내 문구. */
fun MySchedule.toAvailabilitySummaryText(context: Context): String {
    val totals = availabilityTotals() ?: return context.getString(R.string.participant_management_availability_none)
    return when {
        totals.hours == 0 ->
            context.getString(R.string.participant_management_availability_minutes, totals.days, totals.minutes)
        totals.minutes == 0 ->
            context.getString(R.string.participant_management_availability_hours, totals.days, totals.hours)
        else -> context.getString(
            R.string.participant_management_availability_hours_minutes,
            totals.days, totals.hours, totals.minutes
        )
    }
}
