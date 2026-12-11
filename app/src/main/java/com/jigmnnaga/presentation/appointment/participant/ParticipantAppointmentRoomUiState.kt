package com.jigmnnaga.presentation.appointment.participant

/** Only the two room states present in the participant Figma frames are modeled here. */
enum class ParticipantAppointmentStatus {
    AWAITING_CONFIRMATION,
    CONFIRMED
}

enum class ParticipantAppointmentRoomTab {
    CHAT,
    MAP_STATUS
}

data class ParticipantRoomMemberUiState(
    val id: String,
    val name: String,
    val statusLabel: String? = null,
    val isCurrentUser: Boolean = false,
    val hasResponded: Boolean = false,
    val profileColor: String? = null,
    val profileImageUrl: String? = null,
    /** 이 약속의 방장이면 true. 약속방 관리의 멤버 현황에서 이름 옆에 "방장" 표시를 붙인다. */
    val isHost: Boolean = false
)

data class ParticipantRoomMessageUiState(
    val id: String,
    val body: String,
    val senderName: String? = null,
    val timeLabel: String? = null,
    val isMine: Boolean = false,
    val unreadCount: Int = 0,
    val isSystem: Boolean = false,
    val senderProfileColor: String? = null,
    val senderProfileImageUrl: String? = null,
    val dateLabel: String? = null,
    val showSender: Boolean = true
)

data class ParticipantAppointmentRoomUiState(
    val title: String,
    val subtitle: String,
    val appointmentStatus: ParticipantAppointmentStatus,
    val scheduleStatusLabel: String? = null,
    val dateSummary: String? = null,
    val placeSummary: String? = null,
    val candidateDateSummary: String? = null,
    val candidatePlaceSummary: String? = null,
    /** 약속 전체가 확정되기 전이어도 이미 정해진 날짜·시간. 없으면 null. */
    val confirmedDateSummary: String? = null,
    /** 약속 전체가 확정되기 전이어도 이미 정해진 장소. 없으면 null. */
    val confirmedPlaceSummary: String? = null,
    val members: List<ParticipantRoomMemberUiState> = emptyList(),
    val messages: List<ParticipantRoomMessageUiState> = emptyList(),
    val draftMessage: String = "",
    val selectedTab: ParticipantAppointmentRoomTab = ParticipantAppointmentRoomTab.CHAT,
    val isSummaryExpanded: Boolean = false,
    val canReportDeparture: Boolean = false
)

data class ParticipantAppointmentManagementUiState(
    val appointmentName: String,
    val scheduleStatusLabel: String,
    val dateSummary: String? = null,
    val placeSummary: String? = null,
    val members: List<ParticipantRoomMemberUiState> = emptyList(),
    /** "3일 · 7시간 선택 완료"처럼 내가 낸 일정 요약. 아직 불러오지 못했으면 null. */
    val myAvailabilitySummary: String? = null,
    val isNotificationsEnabled: Boolean = true,
    /** 약속이 확정됐는지. 확정 전에는 멤버를 "참석 예정/미응답"으로 보여 준다. */
    val isConfirmed: Boolean = false,
    /** 내 참석 응답("참석"/"불참"). 아직 응답하지 않았으면 null이라 "참석 여부를 선택해 주세요"를 보여 준다. */
    val myConfirmationSummary: String? = null
)
