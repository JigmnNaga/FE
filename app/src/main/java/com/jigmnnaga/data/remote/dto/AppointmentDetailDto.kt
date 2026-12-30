package com.jigmnnaga.data.remote.dto

import kotlinx.serialization.Serializable

/** 약속 상세 조회(`GET api/v1/appointments/{appointmentId}`) 응답. 날짜·시간은 서버가 보낸 문자열 그대로 받는다. */
@Serializable
data class AppointmentDetailDto(
    val appointmentId: Long,
    val title: String,
    val canceled: Boolean = false,
    val dateSelectionType: String? = null,
    val candidateDates: List<String> = emptyList(),
    val candidateLocations: List<AppointmentLocationDto> = emptyList(),
    val responseDeadline: String? = null,
    val inviteUrl: String? = null,
    val confirmed: Boolean = false,
    val confirmedDate: String? = null,
    val confirmedTime: String? = null,
    val confirmedLocation: AppointmentLocationDto? = null,
    val detailPlace: AppointmentDetailPlaceDto? = null,
    val myRole: String? = null,
    val myAttendanceStatus: String? = null,
    val myNotificationEnabled: Boolean = false,
    val myTravelMode: String? = null,
    val myDepartureStatus: String? = null,
    val joinedCount: Int = 0,
    val scheduleSubmittedCount: Int = 0,
    val members: List<AppointmentMemberDto> = emptyList(),
    /** 위치 공유가 끝날 예정인 시각(`yyyy-MM-dd'T'HH:mm:ss`). 약속이 확정되기 전에는 null이다. */
    val locationSharingEndsAt: String? = null,
    /** 약속이 끝나거나 취소되어 위치 공유가 이미 종료됐는지. */
    val locationSharingEnded: Boolean = false
)

@Serializable
data class AppointmentLocationDto(
    val locationId: Long? = null,
    val placeName: String? = null,
    val address: String? = null,
    val lineNames: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Serializable
data class AppointmentDetailPlaceDto(
    val placeName: String? = null,
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Serializable
data class AppointmentMemberDto(
    val memberId: Long,
    val nickname: String,
    val profileImageUrl: String? = null,
    val profileColor: String? = null,
    val role: String? = null,
    val scheduleSubmitted: Boolean = false,
    val attendanceStatus: String? = null,
    val travelMode: String? = null,
    val departureStatus: String? = null,
    val departedAt: String? = null,
    val arrivedAt: String? = null
)
