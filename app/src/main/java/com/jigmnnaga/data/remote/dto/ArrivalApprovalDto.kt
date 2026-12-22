package com.jigmnnaga.data.remote.dto

import kotlinx.serialization.Serializable

/** 도착 승인 요청(`POST .../arrival-approvals`). ARRIVAL은 [type]만, CORRECTION은 대상과 바꿀 시각을 함께 보낸다. */
@Serializable
data class ArrivalApprovalRequestDto(
    val type: String,
    val targetMemberId: Long? = null,
    val proposedArrivedAt: String? = null
)

/** 도착 승인 요청 응답의 `data`. */
@Serializable
data class ArrivalApprovalCreatedDto(
    val approvalId: Long
)

/** 승인 요청 목록(`GET .../arrival-approvals`) 한 건. */
@Serializable
data class ArrivalApprovalDto(
    val id: Long,
    val requesterId: Long,
    val requesterNickname: String? = null,
    val targetMemberId: Long? = null,
    val targetMemberNickname: String? = null,
    val type: String? = null,
    val status: String? = null,
    val requestedAt: String? = null,
    val proposedArrivedAt: String? = null,
    val previousArrivedAt: String? = null,
    val requesterDepartureStatus: String? = null
)

/** 승인(`POST .../arrival-approvals/{approvalId}/approve`). CORRECTION은 [arrivedAt] 없이 `{}`로 보낸다. */
@Serializable
data class ArrivalApproveRequestDto(
    val arrivedAt: String? = null
)

/** `/sub/appointments/{id}/arrival-approval` */
@Serializable
data class ArrivalApprovalBroadcastDto(
    val approvalId: Long,
    val appointmentId: Long,
    val type: String? = null,
    val status: String? = null,
    /** 승인한 참여자. 승인 완료 소식에만 있고, 요청 생성·거절·취소 소식에서는 null이다. */
    val approverId: Long? = null,
    val approverNickname: String? = null
)

/** 재요청 가능 시각(`GET .../arrival-approvals/cooldown?type=`) 응답의 `data`. */
@Serializable
data class ArrivalApprovalCooldownDto(
    val lastRejectedAt: String? = null,
    val retryAvailableAt: String? = null,
    val serverNow: String? = null
)

@Serializable
data class ArrivalApprovalMemberDto(
    val memberId: Long,
    val nickname: String? = null
)

/** 개별 요청 상태(`GET .../arrival-approvals/{approvalId}`) 응답의 `data`. 처리 시각은 해당하지 않으면 빠진다. */
@Serializable
data class ArrivalApprovalDetailDto(
    val id: Long,
    val appointmentId: Long? = null,
    val type: String? = null,
    val status: String? = null,
    val requestedAt: String? = null,
    val approvedAt: String? = null,
    val rejectedAt: String? = null,
    val cancelledAt: String? = null,
    val proposedArrivedAt: String? = null,
    val previousArrivedAt: String? = null,
    val requester: ArrivalApprovalMemberDto? = null,
    val targetMember: ArrivalApprovalMemberDto? = null,
    val approver: ArrivalApprovalMemberDto? = null
)

/** 내 최근 요청(`GET .../arrival-approvals/my-latest`) 응답의 `data`. 요청한 적이 없으면 `data`가 null이다. */
@Serializable
data class MyLatestArrivalApprovalDto(
    val approvalId: Long,
    val type: String? = null,
    val status: String? = null,
    val requestedAt: String? = null,
    val lastRejectedAt: String? = null,
    val retryAvailableAt: String? = null,
    val serverNow: String? = null
)
