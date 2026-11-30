package com.jigmnnaga.data.mapper

import com.jigmnnaga.data.remote.dto.MemberProfileDto
import com.jigmnnaga.data.remote.dto.MyAppointmentResponseDto
import com.jigmnnaga.domain.model.AppointmentParticipant
import com.jigmnnaga.domain.model.HomeAppointment

internal fun MyAppointmentResponseDto.toDomain(): HomeAppointment = HomeAppointment(
    appointmentId = appointmentId,
    title = title,
    canceled = canceled,
    confirmed = confirmed,
    confirmedDate = confirmedDate,
    confirmedTime = confirmedTime,
    confirmedLocationName = confirmedLocationName,
    detailPlaceName = detailPlaceName,
    candidateStartDate = candidateStartDate,
    candidateEndDate = candidateEndDate,
    memberCount = memberCount,
    participants = participants.map { it.toDomain() },
    unreadMessageCount = unreadMessageCount
)

internal fun MemberProfileDto.toDomain(): AppointmentParticipant = AppointmentParticipant(
    memberId = memberId,
    nickname = nickname ?: "",
    profileImageUrl = profileImageUrl,
    profileColor = profileColor
)
