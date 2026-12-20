package com.jigmnnaga.data.mapper

import com.jigmnnaga.data.remote.dto.ArrivalApprovalBroadcastDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalDto
import com.jigmnnaga.domain.model.ArrivalApproval
import com.jigmnnaga.domain.model.ArrivalApprovalEvent
import com.jigmnnaga.domain.model.ArrivalApprovalStatus
import com.jigmnnaga.domain.model.ArrivalApprovalType
import com.jigmnnaga.domain.model.MemberDepartureStatus

internal fun ArrivalApprovalDto.toDomain() = ArrivalApproval(
    id = id,
    requesterId = requesterId,
    requesterNickname = requesterNickname.orEmpty(),
    targetMemberId = targetMemberId,
    targetMemberNickname = targetMemberNickname,
    type = arrivalApprovalTypeOf(type),
    status = arrivalApprovalStatusOf(status),
    requestedAt = requestedAt,
    proposedArrivedAt = proposedArrivedAt,
    previousArrivedAt = previousArrivedAt,
    requesterDepartureStatus = when (requesterDepartureStatus) {
        "BEFORE_DEPARTURE" -> MemberDepartureStatus.BEFORE_DEPARTURE
        "DEPARTED" -> MemberDepartureStatus.DEPARTED
        "ARRIVED" -> MemberDepartureStatus.ARRIVED
        else -> MemberDepartureStatus.UNKNOWN
    }
)

internal fun ArrivalApprovalBroadcastDto.toDomain() = ArrivalApprovalEvent(
    approvalId = approvalId,
    appointmentId = appointmentId,
    type = arrivalApprovalTypeOf(type),
    status = arrivalApprovalStatusOf(status)
)

internal fun arrivalApprovalTypeOf(value: String?): ArrivalApprovalType = when (value) {
    "ARRIVAL" -> ArrivalApprovalType.ARRIVAL
    "CORRECTION" -> ArrivalApprovalType.CORRECTION
    else -> ArrivalApprovalType.UNKNOWN
}

internal fun arrivalApprovalStatusOf(value: String?): ArrivalApprovalStatus = when (value) {
    "PENDING" -> ArrivalApprovalStatus.PENDING
    "APPROVED" -> ArrivalApprovalStatus.APPROVED
    "REJECTED" -> ArrivalApprovalStatus.REJECTED
    "CANCELLED" -> ArrivalApprovalStatus.CANCELLED
    else -> ArrivalApprovalStatus.UNKNOWN
}
