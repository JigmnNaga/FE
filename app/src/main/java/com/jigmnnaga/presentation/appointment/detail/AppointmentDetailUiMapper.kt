package com.jigmnnaga.presentation.appointment.detail

import com.jigmnnaga.domain.model.AppointmentAttendanceStatus
import com.jigmnnaga.domain.model.AppointmentDateSelectionType
import com.jigmnnaga.domain.model.AppointmentDetail
import com.jigmnnaga.domain.model.AppointmentMember
import com.jigmnnaga.domain.model.AppointmentMemberRole
import com.jigmnnaga.presentation.appointment.existingadd.ExistingAppointmentAddPage
import com.jigmnnaga.presentation.appointment.existingadd.ExistingAppointmentAddUiState
import com.jigmnnaga.presentation.appointment.existingadd.ExistingAppointmentMemberUiState
import com.jigmnnaga.presentation.appointment.finalconfirmation.AppointmentAttendanceChoice
import com.jigmnnaga.presentation.appointment.finalconfirmation.AppointmentFinalConfirmationMemberUiState
import com.jigmnnaga.presentation.appointment.finalconfirmation.AppointmentFinalConfirmationUiState
import com.jigmnnaga.presentation.appointment.host.HostAppointmentRoomUiState
import com.jigmnnaga.presentation.appointment.host.HostRoomParticipantUiState
import com.jigmnnaga.presentation.appointment.participant.ParticipantAppointmentManagementUiState
import com.jigmnnaga.presentation.appointment.participant.ParticipantAppointmentRoomUiState
import com.jigmnnaga.presentation.appointment.participant.ParticipantAppointmentStatus
import com.jigmnnaga.presentation.appointment.participant.ParticipantRoomMemberUiState
import com.jigmnnaga.presentation.appointment.schedule.MemberResponseStatus
import com.jigmnnaga.presentation.appointment.schedule.MemberResponseUiState
import java.text.SimpleDateFormat
import java.util.Locale

/** 약속 상세를 화면에 보여 줄 문구로 바꿀 때 쓰는 문구 모음. 테스트에서는 간단한 값으로 만들어 쓴다. */
data class AppointmentDetailLabels(
    val scheduleBeforeConfirm: String,
    val scheduleConfirmed: String,
    val scheduleCanceled: String,
    val scheduleSubmitted: String,
    val schedulePending: String,
    val attending: String,
    val notAttending: String,
    val attendancePending: String,
    val rescheduleRequested: String,
    val placeholder: String,
    val roomSubtitle: (memberCount: Int) -> String,
    val memberSummary: (memberCount: Int) -> String
)

/**
 * `yyyy-MM-dd`를 "11월 20일 금요일"로 바꾼다. 읽을 수 없는 값이면 null.
 * minSdk 24에서는 java.time을 쓸 수 없어서 SimpleDateFormat을 쓴다.
 */
internal fun formatDateLabel(isoDate: String?): String? {
    if (isoDate.isNullOrBlank()) return null
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .apply { isLenient = false }
            .parse(isoDate) ?: return null
        SimpleDateFormat("M월 d일 EEEE", Locale.KOREA).format(date)
    } catch (e: Exception) {
        null
    }
}

/** `HH:mm`을 "오후 3:00"으로 바꾼다. 읽을 수 없는 값이면 null. */
internal fun formatTimeLabel(time: String?): String? {
    if (time.isNullOrBlank()) return null
    return try {
        val parsed = SimpleDateFormat("HH:mm", Locale.US)
            .apply { isLenient = false }
            .parse(time) ?: return null
        SimpleDateFormat("a h:mm", Locale.KOREA).format(parsed)
    } catch (e: Exception) {
        null
    }
}

/** 확정된 약속의 날짜와 시간을 "11월 20일 금요일 오후 3:00"로 합친다. 확정 전이거나 날짜를 읽을 수 없으면 null. */
internal fun AppointmentDetail.dateSummary(): String? {
    if (!confirmed) return null
    val date = formatDateLabel(confirmedDate) ?: return null
    val time = formatTimeLabel(confirmedTime)
    return if (time != null) "$date $time" else date
}

/**
 * 확정된 날짜·시간을 "11월 20일 금요일 오후 7:00"로 만든다. [dateSummary]와 달리 약속 전체가 확정되지 않아도
 * (세부 장소를 아직 안 정했어도) 날짜가 정해져 있으면 보여 준다. 날짜가 없거나 읽을 수 없으면 null.
 */
internal fun AppointmentDetail.confirmedDateTimeSummary(): String? {
    val date = formatDateLabel(confirmedDate) ?: return null
    val time = formatTimeLabel(confirmedTime)
    return if (time != null) "$date $time" else date
}

/**
 * 확정 전에 보여 줄 날짜 후보. 기간이면 "9월 4일~9월 11일", 그 밖에는 "9월 4일, 9월 6일 외 1일"처럼 만든다.
 * 후보가 없으면 null.
 */
internal fun AppointmentDetail.candidateDateSummary(): String? {
    val dates = candidateDates.filter { it.isNotBlank() }.sorted()
    if (dates.isEmpty()) return null
    fun short(iso: String): String = formatDateLabel(iso)?.substringBeforeLast(' ') ?: iso
    return when {
        dateSelectionType == AppointmentDateSelectionType.RANGE && dates.size >= 2 ->
            "${short(dates.first())}~${short(dates.last())}"
        dates.size <= 3 -> dates.joinToString(", ") { short(it) }
        else -> dates.take(2).joinToString(", ") { short(it) } + " 외 ${dates.size - 2}일"
    }
}

/** 확정 전에 보여 줄 장소 후보 이름들. 후보가 없으면 null. */
internal fun AppointmentDetail.candidatePlaceSummary(): String? =
    candidateLocations.mapNotNull { it.placeName.takeIf { name -> name.isNotBlank() } }
        .joinToString(", ")
        .takeIf { it.isNotEmpty() }

/** 확정된 장소와 세부 장소를 "강남역 · 카공카페"처럼 합친다. 둘 다 없으면 null. */
internal fun AppointmentDetail.placeSummary(): String? =
    listOfNotNull(
        confirmedLocation?.placeName?.takeIf { it.isNotBlank() },
        detailPlace?.placeName?.takeIf { it.isNotBlank() }
    ).joinToString(" · ").takeIf { it.isNotEmpty() }

private fun AppointmentDetail.scheduleStatusLabel(labels: AppointmentDetailLabels): String = when {
    canceled -> labels.scheduleCanceled
    confirmed -> labels.scheduleConfirmed
    else -> labels.scheduleBeforeConfirm
}

/**
 * 서버 응답에는 내 멤버 ID가 없어서, 내가 방장일 때만 방장 멤버를 "나"로 본다.
 * 참여자일 때는 어느 멤버가 나인지 알 수 없어 false를 돌려준다.
 */
private fun AppointmentDetail.isCurrentUser(member: AppointmentMember): Boolean =
    myRole == AppointmentMemberRole.HOST && member.role == AppointmentMemberRole.HOST

private fun attendanceLabel(status: AppointmentAttendanceStatus, labels: AppointmentDetailLabels): String =
    when (status) {
        AppointmentAttendanceStatus.ATTENDING -> labels.attending
        AppointmentAttendanceStatus.NOT_ATTENDING -> labels.notAttending
        AppointmentAttendanceStatus.RESCHEDULE_REQUESTED -> labels.rescheduleRequested
        AppointmentAttendanceStatus.PENDING,
        AppointmentAttendanceStatus.OTHER -> labels.attendancePending
    }

/** 확정 전에는 일정 제출 여부, 확정 뒤에는 참석 응답을 멤버 상태로 보여 준다. */
private fun AppointmentDetail.memberStatusLabel(
    member: AppointmentMember,
    labels: AppointmentDetailLabels
): String = if (confirmed) {
    attendanceLabel(member.attendanceStatus, labels)
} else if (member.scheduleSubmitted) {
    labels.scheduleSubmitted
} else {
    labels.schedulePending
}

internal fun AppointmentDetail.toHostRoomUiState(labels: AppointmentDetailLabels) = HostAppointmentRoomUiState(
    title = title,
    subtitle = labels.roomSubtitle(joinedCount),
    scheduleStatusLabel = scheduleStatusLabel(labels),
    dateSummary = dateSummary(),
    placeSummary = placeSummary(),
    isConfirmed = confirmed,
    candidateDateSummary = candidateDateSummary(),
    candidatePlaceSummary = candidatePlaceSummary(),
    confirmedDateSummary = confirmedDateTimeSummary(),
    confirmedPlaceSummary = confirmedLocation?.let { placeSummary() },
    isSummaryExpanded = !confirmed,
    responseCount = scheduleSubmittedCount,
    participantCount = joinedCount,
    participants = members.map {
        HostRoomParticipantUiState(
            id = it.memberId.toString(),
            name = it.nickname,
            statusLabel = memberStatusLabel(it, labels),
            isHost = it.role == AppointmentMemberRole.HOST,
            hasResponded = it.scheduleSubmitted,
            profileColor = it.profileColor,
            profileImageUrl = it.profileImageUrl
        )
    }
)

internal fun AppointmentDetail.toParticipantRoomUiState(labels: AppointmentDetailLabels) =
    ParticipantAppointmentRoomUiState(
        title = title,
        subtitle = labels.roomSubtitle(joinedCount),
        appointmentStatus = if (confirmed) {
            ParticipantAppointmentStatus.CONFIRMED
        } else {
            ParticipantAppointmentStatus.AWAITING_CONFIRMATION
        },
        scheduleStatusLabel = scheduleStatusLabel(labels),
        dateSummary = dateSummary(),
        placeSummary = placeSummary(),
        candidateDateSummary = candidateDateSummary(),
        candidatePlaceSummary = candidatePlaceSummary(),
        confirmedDateSummary = confirmedDateTimeSummary(),
        confirmedPlaceSummary = confirmedLocation?.let { placeSummary() },
        isSummaryExpanded = !confirmed,
        members = members.map {
            ParticipantRoomMemberUiState(
                id = it.memberId.toString(),
                name = it.nickname,
                statusLabel = memberStatusLabel(it, labels),
                isCurrentUser = isCurrentUser(it),
                hasResponded = it.scheduleSubmitted,
                profileColor = it.profileColor,
                profileImageUrl = it.profileImageUrl,
                isHost = it.role == AppointmentMemberRole.HOST
            )
        }
    )

internal fun AppointmentDetail.toParticipantManagementUiState(labels: AppointmentDetailLabels) =
    ParticipantAppointmentManagementUiState(
        appointmentName = title,
        scheduleStatusLabel = scheduleStatusLabel(labels),
        dateSummary = dateSummary(),
        placeSummary = placeSummary(),
        members = toParticipantRoomUiState(labels).members,
        isNotificationsEnabled = myNotificationEnabled,
        isConfirmed = confirmed,
        myConfirmationSummary = when (myAttendanceStatus) {
            AppointmentAttendanceStatus.ATTENDING -> labels.attending
            AppointmentAttendanceStatus.NOT_ATTENDING -> labels.notAttending
            else -> null
        }
    )

internal fun AppointmentDetail.toFinalConfirmationUiState(labels: AppointmentDetailLabels) =
    AppointmentFinalConfirmationUiState(
        appointmentTitle = title,
        dateLabel = formatDateLabel(confirmedDate) ?: labels.placeholder,
        timeLabel = formatTimeLabel(confirmedTime) ?: labels.placeholder,
        placeName = confirmedLocation?.placeName?.takeIf { it.isNotBlank() } ?: labels.placeholder,
        detailLocation = detailPlace?.placeName?.takeIf { it.isNotBlank() },
        // 참석 응답은 방장이 아닌 참여자만 한다(서버도 방장에게는 참석 응답 요청 알림을 보내지 않는다).
        members = members.filter { it.role != AppointmentMemberRole.HOST }.map {
            AppointmentFinalConfirmationMemberUiState(
                name = it.nickname,
                isCurrentUser = isCurrentUser(it),
                memberId = it.memberId,
                attendance = it.attendanceStatus.toAttendanceChoice(),
                profileColor = it.profileColor,
                profileImageUrl = it.profileImageUrl
            )
        },
        attendanceChoice = myAttendanceStatus.toAttendanceChoice(),
        hasSavedResponse = myAttendanceStatus.toAttendanceChoice() != null
    )

private fun AppointmentAttendanceStatus?.toAttendanceChoice(): AppointmentAttendanceChoice? = when (this) {
    AppointmentAttendanceStatus.ATTENDING -> AppointmentAttendanceChoice.ATTENDING
    AppointmentAttendanceStatus.NOT_ATTENDING -> AppointmentAttendanceChoice.NOT_ATTENDING
    else -> null
}

internal fun AppointmentDetail.toExistingAddUiState(labels: AppointmentDetailLabels) =
    ExistingAppointmentAddUiState(
        page = ExistingAppointmentAddPage.RESCHEDULE,
        appointmentTitle = title,
        memberSummary = labels.memberSummary(joinedCount),
        scheduledTime = dateSummary() ?: labels.placeholder,
        scheduledPlace = placeSummary() ?: labels.placeholder,
        members = members.map {
            val isMe = isCurrentUser(it)
            ExistingAppointmentMemberUiState(
                id = it.memberId.toString(),
                name = it.nickname,
                statusLabel = attendanceLabel(it.attendanceStatus, labels),
                isMe = isMe,
                isSelectable = !isMe,
                profileColor = it.profileColor,
                profileImageUrl = it.profileImageUrl
            )
        }
    )

/** 일정을 낸 멤버는 완료, 아직 안 낸 멤버는 대기로 보여 준다. */
internal fun AppointmentDetail.toMemberResponses(): List<MemberResponseUiState> = members.map {
    MemberResponseUiState(
        id = it.memberId.toString(),
        name = it.nickname,
        status = if (it.scheduleSubmitted) MemberResponseStatus.COMPLETED else MemberResponseStatus.PENDING,
        isMe = isCurrentUser(it),
        profileColor = it.profileColor,
        profileImageUrl = it.profileImageUrl
    )
}
