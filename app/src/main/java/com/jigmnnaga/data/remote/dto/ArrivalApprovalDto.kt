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
    val status: String? = null
)
