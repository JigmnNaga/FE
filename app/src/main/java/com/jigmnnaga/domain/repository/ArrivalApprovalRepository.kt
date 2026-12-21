package com.jigmnnaga.domain.repository

import com.jigmnnaga.domain.model.ArrivalApproval
import com.jigmnnaga.domain.model.ArrivalApprovalCooldown
import com.jigmnnaga.domain.model.ArrivalApprovalDetail
import com.jigmnnaga.domain.model.ArrivalApprovalType
import com.jigmnnaga.domain.model.MyLatestArrivalApproval
import com.jigmnnaga.domain.model.TravelResult

/** 수동 도착 승인(`/api/v1/appointments/{appointmentId}/arrival-approvals`). 시각은 서버 문자열(`yyyy-MM-dd'T'HH:mm:ss`)로 주고받는다. */
interface ArrivalApprovalRepository {
    /** 내 도착 확인을 요청한다. 바로 도착이 아니라 다른 참여자의 승인을 기다린다. 성공하면 요청 ID를 준다. */
    suspend fun requestArrival(appointmentId: Long): TravelResult<Long>

    /** 이미 도착한 [targetMemberId]의 도착 시각을 [proposedArrivedAt]으로 고쳐 달라고 요청한다. 성공하면 요청 ID를 준다. */
    suspend fun requestCorrection(
        appointmentId: Long,
        targetMemberId: Long,
        proposedArrivedAt: String
    ): TravelResult<Long>

    /** 승인을 기다리는(PENDING) 요청 목록. 승인·거절·취소된 요청은 목록에서 빠진다. */
    suspend fun getPendingApprovals(appointmentId: Long): TravelResult<List<ArrivalApproval>>

    /** 다른 참여자의 요청을 승인한다. ARRIVAL은 실제 도착 시각([arrivedAt])을 함께 보내고, CORRECTION은 null(빈 본문)로 보낸다. */
    suspend fun approve(appointmentId: Long, approvalId: Long, arrivedAt: String?): TravelResult<Unit>

    /** 다른 참여자의 요청을 거절한다. ARRIVAL을 거절하면 요청한 참여자는 1분 뒤에 다시 요청할 수 있다. */
    suspend fun reject(appointmentId: Long, approvalId: Long): TravelResult<Unit>

    /** 내 요청을 취소한다. 직접 취소하면 바로 다시 요청할 수 있다. */
    suspend fun cancel(appointmentId: Long, approvalId: Long): TravelResult<Unit>

    /** [type] 요청이 거절된 뒤 다시 요청할 수 있는 시각. */
    suspend fun getCooldown(appointmentId: Long, type: ArrivalApprovalType): TravelResult<ArrivalApprovalCooldown>

    /** 요청 한 건의 현재 상태와 처리 결과. 없는 요청이면 [com.jigmnnaga.domain.model.TravelRejectReason.APPROVAL_NOT_PENDING]이다. */
    suspend fun getApproval(appointmentId: Long, approvalId: Long): TravelResult<ArrivalApprovalDetail>

    /** 내 가장 최근 요청. 요청한 적이 없으면 null이다. 앱을 다시 열었을 때 상태를 되돌리는 데 쓴다. */
    suspend fun getMyLatest(appointmentId: Long): TravelResult<MyLatestArrivalApproval?>
}
