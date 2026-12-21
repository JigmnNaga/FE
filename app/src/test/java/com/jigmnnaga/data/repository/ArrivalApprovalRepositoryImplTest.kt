package com.jigmnnaga.data.repository

import com.jigmnnaga.data.mapper.toDomain
import com.jigmnnaga.data.remote.dto.ArrivalApprovalBroadcastDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalCooldownDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalDetailDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalRequestDto
import com.jigmnnaga.data.remote.dto.ArrivalApproveRequestDto
import com.jigmnnaga.data.remote.dto.MyLatestArrivalApprovalDto
import com.jigmnnaga.domain.model.ArrivalApprovalStatus
import com.jigmnnaga.domain.model.ArrivalApprovalType
import com.jigmnnaga.domain.model.MemberDepartureStatus
import com.jigmnnaga.domain.model.TravelRejectReason
import com.jigmnnaga.domain.model.TravelResult
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArrivalApprovalRepositoryImplTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun `승인 요청 목록 응답을 바꾼다`() {
        val body = """
            {"id":101,"requesterId":10,"requesterNickname":"홍길동","targetMemberId":null,
             "targetMemberNickname":null,"type":"ARRIVAL","status":"PENDING",
             "requestedAt":"2026-12-20T09:57:00","proposedArrivedAt":null,"previousArrivedAt":null,
             "requesterDepartureStatus":"DEPARTED"}
        """.trimIndent()

        val approval = json.decodeFromString(ArrivalApprovalDto.serializer(), body).toDomain()

        assertEquals(101L, approval.id)
        assertEquals(10L, approval.requesterId)
        assertEquals("홍길동", approval.requesterNickname)
        assertNull(approval.targetMemberId)
        assertEquals(ArrivalApprovalType.ARRIVAL, approval.type)
        assertEquals(ArrivalApprovalStatus.PENDING, approval.status)
        assertEquals("2026-12-20T09:57:00", approval.requestedAt)
        assertEquals(MemberDepartureStatus.DEPARTED, approval.requesterDepartureStatus)
    }

    @Test
    fun `도착 시각 수정 요청은 대상과 시각을 함께 받는다`() {
        val approval = ArrivalApprovalDto(
            id = 201,
            requesterId = 11,
            requesterNickname = "하은",
            targetMemberId = 42,
            targetMemberNickname = "태양",
            type = "CORRECTION",
            status = "PENDING",
            proposedArrivedAt = "2026-12-20T09:55:00",
            previousArrivedAt = "2026-12-20T09:58:00",
            requesterDepartureStatus = "ARRIVED"
        ).toDomain()

        assertEquals(ArrivalApprovalType.CORRECTION, approval.type)
        assertEquals(42L, approval.targetMemberId)
        assertEquals("태양", approval.targetMemberNickname)
        assertEquals("2026-12-20T09:55:00", approval.proposedArrivedAt)
        assertEquals("2026-12-20T09:58:00", approval.previousArrivedAt)
    }

    @Test
    fun `모르는 종류와 상태는 UNKNOWN으로 받는다`() {
        val approval = ArrivalApprovalDto(id = 1, requesterId = 2, type = "OTHER", status = "DONE").toDomain()
        assertEquals(ArrivalApprovalType.UNKNOWN, approval.type)
        assertEquals(ArrivalApprovalStatus.UNKNOWN, approval.status)
        assertEquals("", approval.requesterNickname)
        assertEquals(MemberDepartureStatus.UNKNOWN, approval.requesterDepartureStatus)
    }

    @Test
    fun `실시간 승인 요청 소식을 바꾼다`() {
        val body = """{"approvalId":101,"appointmentId":123,"type":"ARRIVAL","status":"APPROVED"}"""
        val event = json.decodeFromString(ArrivalApprovalBroadcastDto.serializer(), body).toDomain()
        assertEquals(101L, event.approvalId)
        assertEquals(123L, event.appointmentId)
        assertEquals(ArrivalApprovalType.ARRIVAL, event.type)
        assertEquals(ArrivalApprovalStatus.APPROVED, event.status)
    }

    @Test
    fun `도착 확인 요청은 type만 보낸다`() {
        assertEquals(
            """{"type":"ARRIVAL"}""",
            json.encodeToString(ArrivalApprovalRequestDto.serializer(), ArrivalApprovalRequestDto(type = "ARRIVAL"))
        )
    }

    @Test
    fun `도착 시각 수정 요청은 대상과 바꿀 시각을 함께 보낸다`() {
        assertEquals(
            """{"type":"CORRECTION","targetMemberId":42,"proposedArrivedAt":"2026-12-20T09:55:00"}""",
            json.encodeToString(
                ArrivalApprovalRequestDto.serializer(),
                ArrivalApprovalRequestDto("CORRECTION", 42, "2026-12-20T09:55:00")
            )
        )
    }

    @Test
    fun `도착 확인 승인은 도착 시각을 보내고 수정 승인은 빈 본문을 보낸다`() {
        assertEquals(
            """{"arrivedAt":"2026-12-20T09:55:00"}""",
            json.encodeToString(ArrivalApproveRequestDto.serializer(), ArrivalApproveRequestDto("2026-12-20T09:55:00"))
        )
        assertEquals("{}", json.encodeToString(ArrivalApproveRequestDto.serializer(), ArrivalApproveRequestDto()))
    }

    @Test
    fun `BE 오류 코드에 따라 거절 이유를 나눈다`() {
        assertEquals(
            TravelResult.Rejected(TravelRejectReason.APPROVAL_NOT_PENDING),
            mapArrivalApprovalError(409, "ARRIVAL_APPROVAL_NOT_PENDING")
        )
        assertEquals(
            TravelResult.Rejected(TravelRejectReason.APPROVAL_ALREADY_PENDING),
            mapArrivalApprovalError(409, "ARRIVAL_APPROVAL_ALREADY_PENDING")
        )
        assertEquals(
            TravelResult.Rejected(TravelRejectReason.APPROVAL_COOLDOWN),
            mapArrivalApprovalError(429, "ARRIVAL_APPROVAL_COOLDOWN")
        )
        assertEquals(
            TravelResult.Rejected(TravelRejectReason.APPROVAL_NO_APPROVER),
            mapArrivalApprovalError(400, "ARRIVAL_APPROVAL_NO_APPROVER")
        )
        assertEquals(TravelResult.LoginRequired, mapArrivalApprovalError(401, null))
        assertEquals(TravelResult.Failure(retryable = true), mapArrivalApprovalError(500, null))
    }

    @Test
    fun `재요청 가능 시각 응답을 바꾼다`() {
        val body = """{"lastRejectedAt":"2026-12-21T02:29:00","retryAvailableAt":"2026-12-21T02:30:00","serverNow":"2026-12-21T02:29:30"}"""
        val cooldown = json.decodeFromString(ArrivalApprovalCooldownDto.serializer(), body).toDomain()
        assertEquals("2026-12-21T02:30:00", cooldown.retryAvailableAt)
        assertEquals("2026-12-21T02:29:30", cooldown.serverNow)
    }

    @Test
    fun `개별 요청 상태 응답을 바꾸고 빠진 처리 시각은 null로 둔다`() {
        val body = """
            {"id":42,"appointmentId":10,"type":"ARRIVAL","status":"APPROVED",
             "requestedAt":"2026-12-21T02:28:00","approvedAt":"2026-12-21T02:28:30",
             "proposedArrivedAt":"2026-12-21T02:25:00","previousArrivedAt":null,
             "requester":{"memberId":1,"nickname":"태양"},"targetMember":null,
             "approver":{"memberId":2,"nickname":"태희"}}
        """.trimIndent()
        val detail = json.decodeFromString(ArrivalApprovalDetailDto.serializer(), body).toDomain()
        assertEquals(42L, detail.id)
        assertEquals(ArrivalApprovalStatus.APPROVED, detail.status)
        assertEquals("2026-12-21T02:25:00", detail.proposedArrivedAt)
        assertEquals("2026-12-21T02:28:30", detail.approvedAt)
        assertNull(detail.rejectedAt)
        assertNull(detail.cancelledAt)
        assertEquals(1L, detail.requesterId)
        assertNull(detail.targetMemberId)
        assertEquals(2L, detail.approverId)
    }

    @Test
    fun `내 최근 요청 응답을 바꾼다`() {
        val body = """
            {"approvalId":42,"type":"ARRIVAL","status":"REJECTED","requestedAt":"2026-12-21T02:28:00",
             "lastRejectedAt":"2026-12-21T02:29:00","retryAvailableAt":"2026-12-21T02:30:00",
             "serverNow":"2026-12-21T02:29:30"}
        """.trimIndent()
        val latest = json.decodeFromString(MyLatestArrivalApprovalDto.serializer(), body).toDomain()
        assertEquals(42L, latest.approvalId)
        assertEquals(ArrivalApprovalStatus.REJECTED, latest.status)
        assertEquals("2026-12-21T02:30:00", latest.cooldown.retryAvailableAt)
    }

    @Test
    fun `없는 요청(404)은 대기 중이 아닌 요청으로, 비참여자(403)는 참여자가 아님으로 본다`() {
        assertEquals(
            TravelResult.Rejected(TravelRejectReason.APPROVAL_NOT_PENDING),
            mapArrivalApprovalError(404, "ARRIVAL_APPROVAL_NOT_FOUND")
        )
        assertEquals(
            TravelResult.Rejected(TravelRejectReason.NOT_PARTICIPANT),
            mapArrivalApprovalError(403, "NOT_APPOINTMENT_PARTICIPANT")
        )
    }
}
