package com.jigmnnaga.presentation.appointment.create

/**
 * 응답 기한으로 고를 수 있는 날짜인지 판단한다.
 *
 * 서버는 응답 기한을 "지금 이후이면서 첫 후보일 당일 23:59:59까지"로 받는다. 그래서 오늘부터
 * [firstCandidateDate] 당일까지 고를 수 있고, 후보일이 오늘이어도 오늘 안의 기한을 정할 수 있다.
 * 첫 후보일이 아직 없으면 오늘 이후는 모두 고를 수 있다.
 */
internal fun isDeadlineDateSelectable(
    date: AppointmentDate,
    today: AppointmentDate,
    firstCandidateDate: AppointmentDate?
): Boolean = date >= today && (firstCandidateDate == null || date <= firstCandidateDate)
