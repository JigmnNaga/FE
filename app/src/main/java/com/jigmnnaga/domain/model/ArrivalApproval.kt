package com.jigmnnaga.domain.model

/** 수동 도착 승인 요청 종류. ARRIVAL은 내 도착 확인, CORRECTION은 이미 도착한 참여자의 도착 시각 수정이다. */
enum class ArrivalApprovalType { ARRIVAL, CORRECTION, UNKNOWN }

/** 수동 도착 승인 요청 상태. */
enum class ArrivalApprovalStatus { PENDING, APPROVED, REJECTED, CANCELLED, UNKNOWN }

/**
 * 승인을 기다리는 수동 도착 요청 한 건(`GET .../arrival-approvals`). 시각은 서버 문자열(`yyyy-MM-dd'T'HH:mm:ss`) 그대로 둔다.
 * CORRECTION이면 [targetMemberId]가 수정 대상이고 [proposedArrivedAt]이 바꿀 시각, [previousArrivedAt]이 지금 기록이다.
 */
data class ArrivalApproval(
    val id: Long,
    val requesterId: Long,
    val requesterNickname: String,
    val targetMemberId: Long? = null,
    val targetMemberNickname: String? = null,
    val type: ArrivalApprovalType,
    val status: ArrivalApprovalStatus,
    val requestedAt: String? = null,
    val proposedArrivedAt: String? = null,
    val previousArrivedAt: String? = null,
    /** 요청한 참여자의 출발 상태. ARRIVAL인데 ARRIVED면 GPS로 먼저 도착 처리된 요청이다. */
    val requesterDepartureStatus: MemberDepartureStatus = MemberDepartureStatus.UNKNOWN
)

/** 실시간 승인 요청 소식(`/sub/appointments/{id}/arrival-approval`). 받으면 목록을 다시 조회한다. */
data class ArrivalApprovalEvent(
    val approvalId: Long,
    val appointmentId: Long,
    val type: ArrivalApprovalType,
    val status: ArrivalApprovalStatus,
    /** 승인한 참여자. 승인 완료 소식에만 있고 그 밖의 소식에서는 null이다. */
    val approverId: Long? = null,
    val approverNickname: String? = null
)

/**
 * 거절 후 재요청 가능 시각(`GET .../arrival-approvals/cooldown`). [retryAvailableAt]이 null이면 바로 다시 요청할 수 있다.
 * 남은 시간은 기기 시계가 아니라 [serverNow] 기준으로 계산한다.
 */
data class ArrivalApprovalCooldown(
    val lastRejectedAt: String? = null,
    val retryAvailableAt: String? = null,
    val serverNow: String? = null
)

/** 요청 한 건의 현재 상태(`GET .../arrival-approvals/{approvalId}`). 해당하지 않는 처리 시각은 null이다. */
data class ArrivalApprovalDetail(
    val id: Long,
    val type: ArrivalApprovalType,
    val status: ArrivalApprovalStatus,
    val requestedAt: String? = null,
    /** 도착 확인은 승인한 참여자가 고른 실제 도착 시각, 도착 시각 수정은 바꿀 시각이다. */
    val proposedArrivedAt: String? = null,
    val previousArrivedAt: String? = null,
    val approvedAt: String? = null,
    val rejectedAt: String? = null,
    val cancelledAt: String? = null,
    val requesterId: Long? = null,
    val targetMemberId: Long? = null,
    val approverId: Long? = null
)

/** 내 가장 최근 요청 한 건(`GET .../arrival-approvals/my-latest`). 도착 확인과 도착 시각 수정을 모두 포함한다. */
data class MyLatestArrivalApproval(
    val approvalId: Long,
    val type: ArrivalApprovalType,
    val status: ArrivalApprovalStatus,
    val requestedAt: String? = null,
    val cooldown: ArrivalApprovalCooldown = ArrivalApprovalCooldown()
)
