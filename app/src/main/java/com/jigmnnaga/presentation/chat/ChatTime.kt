package com.jigmnnaga.presentation.chat

/**
 * 서버 시각 문자열(`yyyy-MM-dd'T'HH:mm:ss`, 뒤에 소수 초가 붙을 수 있다)을 `오후 1:22` 꼴로 바꾼다.
 * minSdk 24에서는 java.time을 쓸 수 없어 문자열에서 시·분만 읽는다. 읽을 수 없으면 null.
 */
fun formatChatTime(sentAt: String?): String? {
    val time = sentAt?.substringAfter('T', missingDelimiterValue = "")?.takeIf { it.length >= 5 } ?: return null
    val hour = time.substring(0, 2).toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    if (time[2] != ':') return null
    val minute = time.substring(3, 5).toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    val period = if (hour < 12) "오전" else "오후"
    val displayHour = when (val h = hour % 12) {
        0 -> 12
        else -> h
    }
    return "$period $displayHour:${minute.toString().padStart(2, '0')}"
}

private val WEEKDAYS = arrayOf("일요일", "월요일", "화요일", "수요일", "목요일", "금요일", "토요일")

/** 서버 시각 문자열의 날짜 부분을 `2026년 12월 2일 수요일` 꼴로 바꾼다. 읽을 수 없으면 null. */
fun formatChatDate(sentAt: String?): String? {
    val date = sentAt?.substringBefore('T')?.takeIf { it.length == 10 } ?: return null
    val parts = date.split('-')
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    val day = parts[2].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
    val calendar = java.util.Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day)
    }
    val weekday = WEEKDAYS[calendar.get(java.util.Calendar.DAY_OF_WEEK) - 1]
    return "${year}년 ${month}월 ${day}일 $weekday"
}

/** 같은 날인지 비교하는 키(`yyyy-MM-dd`). 읽을 수 없으면 null. */
internal fun chatDateKey(sentAt: String?): String? = sentAt?.takeIf { it.length >= 10 }?.substring(0, 10)

/** 같은 분인지 비교하는 키(`yyyy-MM-dd'T'HH:mm`). 읽을 수 없으면 null. */
internal fun chatMinuteKey(sentAt: String?): String? = sentAt?.takeIf { it.length >= 16 }?.substring(0, 16)
