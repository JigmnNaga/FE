package com.jigmnnaga.data.mapper

import com.jigmnnaga.data.remote.dto.ArrivalApprovalBroadcastDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalCooldownDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalDetailDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalDto
import com.jigmnnaga.data.remote.dto.MyLatestArrivalApprovalDto
import com.jigmnnaga.domain.model.ArrivalApproval
import com.jigmnnaga.domain.model.ArrivalApprovalCooldown
import com.jigmnnaga.domain.model.ArrivalApprovalDetail
import com.jigmnnaga.domain.model.ArrivalApprovalEvent
import com.jigmnnaga.domain.model.ArrivalApprovalStatus
import com.jigmnnaga.domain.model.ArrivalApprovalType
import com.jigmnnaga.domain.model.MemberDepartureStatus
import com.jigmnnaga.domain.model.MyLatestArrivalApproval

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
    status = arrivalApprovalStatusOf(status),
    approverId = approverId,
    approverNickname = approverNickname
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

internal fun ArrivalApprovalCooldownDto.toDomain() = ArrivalApprovalCooldown(
    lastRejectedAt = lastRejectedAt,
    retryAvailableAt = retryAvailableAt,
    serverNow = serverNow
)

internal fun ArrivalApprovalDetailDto.toDomain() = ArrivalApprovalDetail(
    id = id,
    type = arrivalApprovalTypeOf(type),
    status = arrivalApprovalStatusOf(status),
    requestedAt = requestedAt,
    proposedArrivedAt = proposedArrivedAt,
    previousArrivedAt = previousArrivedAt,
    approvedAt = approvedAt,
    rejectedAt = rejectedAt,
    cancelledAt = cancelledAt,
    requesterId = requester?.memberId,
    targetMemberId = targetMember?.memberId,
    approverId = approver?.memberId
)

internal fun MyLatestArrivalApprovalDto.toDomain() = MyLatestArrivalApproval(
    approvalId = approvalId,
    type = arrivalApprovalTypeOf(type),
    status = arrivalApprovalStatusOf(status),
    requestedAt = requestedAt,
    cooldown = ArrivalApprovalCooldown(
        lastRejectedAt = lastRejectedAt,
        retryAvailableAt = retryAvailableAt,
        serverNow = serverNow
    )
)
