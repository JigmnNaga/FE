package com.jigmnnaga.data.mapper

import com.jigmnnaga.data.remote.dto.ArrivalBroadcastDto
import com.jigmnnaga.data.remote.dto.DepartureBroadcastDto
import com.jigmnnaga.data.remote.dto.EtaBroadcastDto
import com.jigmnnaga.data.remote.dto.LocationBroadcastDto
import com.jigmnnaga.data.remote.dto.LocationSharingEndedDto
import com.jigmnnaga.domain.model.LocationShareEnd
import com.jigmnnaga.domain.model.LocationShareEndReason
import com.jigmnnaga.domain.model.LocationShareError
import com.jigmnnaga.domain.model.MemberArrival
import com.jigmnnaga.domain.model.MemberDeparture
import com.jigmnnaga.domain.model.MemberDepartureStatus
import com.jigmnnaga.domain.model.MemberEtaUpdate
import com.jigmnnaga.domain.model.MemberLocationUpdate

internal fun LocationBroadcastDto.toDomain() = MemberLocationUpdate(
    memberId = memberId,
    latitude = latitude,
    longitude = longitude,
    departureStatus = when (departureStatus) {
        "BEFORE_DEPARTURE" -> MemberDepartureStatus.BEFORE_DEPARTURE
        "DEPARTED" -> MemberDepartureStatus.DEPARTED
        "ARRIVED" -> MemberDepartureStatus.ARRIVED
        else -> MemberDepartureStatus.UNKNOWN
    },
    updatedAt = updatedAt
)

internal fun EtaBroadcastDto.toDomain() = MemberEtaUpdate(
    memberId = memberId,
    estimatedArrivalTime = estimatedArrivalTime,
    remainingMinutes = remainingMinutes,
    calculatedAt = calculatedAt,
    expectedLatenessMinutes = expectedLatenessMinutes,
    isExpectedLate = isExpectedLate
)

internal fun DepartureBroadcastDto.toDomain() = MemberDeparture(memberId = memberId, departedAt = departedAt)

internal fun ArrivalBroadcastDto.toDomain() = MemberArrival(memberId = memberId, arrivedAt = arrivedAt)

internal fun LocationSharingEndedDto.toDomain() = LocationShareEnd(
    memberId = memberId,
    reason = when (reason) {
        "ARRIVED" -> LocationShareEndReason.ARRIVED
        "USER_REQUEST" -> LocationShareEndReason.USER_REQUEST
        "SETTING_DISABLED" -> LocationShareEndReason.SETTING_DISABLED
        "APPOINTMENT_ENDED" -> LocationShareEndReason.APPOINTMENT_ENDED
        "APPOINTMENT_CANCELED" -> LocationShareEndReason.APPOINTMENT_CANCELED
        else -> LocationShareEndReason.UNKNOWN
    },
    endedAt = endedAt
)

/** `/user/queue/errors`의 오류 코드를 위치 공유 오류로 바꾼다. 위치와 상관없는 코드(채팅 등)는 null. */
internal fun locationShareErrorOf(code: String?): LocationShareError? = when (code) {
    "NOT_DEPARTED" -> LocationShareError.NOT_DEPARTED
    "LOCATION_SHARING_STOPPED" -> LocationShareError.SHARING_STOPPED
    "LOCATION_SHARING_ENDED" -> LocationShareError.SHARING_ENDED
    "LOCATION_SHARING_DISABLED_BY_SETTING" -> LocationShareError.SETTING_DISABLED
    "LOCATION_UPDATE_TOO_FREQUENT" -> LocationShareError.TOO_FREQUENT
    "NOT_APPOINTMENT_PARTICIPANT", "APPOINTMENT_CANCELED", "TRAVEL_DESTINATION_NOT_CONFIRMED" -> LocationShareError.OTHER
    else -> null
}
