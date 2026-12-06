package com.jigmnnaga.presentation.appointment.create

import java.util.Calendar

/** The five visible states in the APT-001 creation flow. */
enum class AppointmentCreateStep {
    APPOINTMENT_NAME,
    SCHEDULE,
    LOCATIONS,
    RESPONSE_DEADLINE,
    INVITATION
}

enum class AppointmentScheduleType {
    SINGLE_DAY,
    DATE_RANGE,
    SPECIFIC_DATES
}

enum class AppointmentDeadlineChoice {
    ONE_DAY,
    THREE_DAYS,
    ONE_WEEK,
    CUSTOM_DATE
}

enum class AppointmentShareAction {
    KAKAO_TALK,
    COPY_LINK,
    COPY_CODE
}

/**
 * Submission boundary. API_UNAVAILABLE is only used when no create repository is connected;
 * SUCCEEDED is only entered after the server answers a create request.
 */
enum class AppointmentCreateSubmissionStatus {
    READY,
    API_UNAVAILABLE,
    SUCCEEDED
}

/** A calendar date value that remains compatible with the app's minSdk 24. */
data class AppointmentDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<AppointmentDate> {
    init {
        require(month in 1..12)
        require(day in 1..31)
    }

    override fun compareTo(other: AppointmentDate): Int =
        compareValuesBy(this, other, AppointmentDate::year, AppointmentDate::month, AppointmentDate::day)

    fun toCalendar(): Calendar = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day)
    }

    fun monthStart(): AppointmentDate = copy(day = 1)

    companion object {
        fun currentMonth(): AppointmentDate {
            val calendar = Calendar.getInstance()
            return AppointmentDate(
                year = calendar.get(Calendar.YEAR),
                month = calendar.get(Calendar.MONTH) + 1,
                day = 1
            )
        }
    }
}

/**
 * 약속 후보 장소. [name]과 [address]는 화면에 보이는 문구이고, 나머지는 서버로 보낼 때 쓴다.
 * 위치([latitude], [longitude])가 없는 장소는 서버가 받지 않는다.
 */
data class AppointmentLocation(
    val name: String,
    val address: String,
    val lineNames: String? = null,
    val roadAddress: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

/** UI-only draft. It intentionally has no server ID or invite URI contract. */
data class AppointmentCreateDraft(
    val name: String,
    val scheduleType: AppointmentScheduleType,
    val startDate: AppointmentDate?,
    val endDate: AppointmentDate?,
    val specificDates: List<AppointmentDate>,
    val locations: List<AppointmentLocation>,
    val deadlineChoice: AppointmentDeadlineChoice,
    val customDeadline: AppointmentDate?
)

data class AppointmentCreateUiState(
    val step: AppointmentCreateStep = AppointmentCreateStep.APPOINTMENT_NAME,
    val appointmentName: String = "",
    val scheduleType: AppointmentScheduleType? = null,
    val displayedMonth: AppointmentDate = AppointmentDate.currentMonth(),
    val selectedStartDate: AppointmentDate? = null,
    val selectedEndDate: AppointmentDate? = null,
    val selectedDates: List<AppointmentDate> = emptyList(),
    val locationQuery: String = "",
    val locationCandidates: List<AppointmentLocation> = emptyList(),
    /** true면 [locationCandidates]가 서버 검색 결과라서 화면에서 한 번 더 거르지 않는다. */
    val locationCandidatesFromServer: Boolean = false,
    val selectedLocations: List<AppointmentLocation> = emptyList(),
    val deadlineChoice: AppointmentDeadlineChoice? = null,
    val customDeadline: AppointmentDate? = null,
    val isCreating: Boolean = false,
    val submissionStatus: AppointmentCreateSubmissionStatus = AppointmentCreateSubmissionStatus.READY,
    val inviteLink: String? = null,
    /** 약속 생성 응답의 초대 코드. 생성 완료 화면의 "초대 코드" 카드에 보여 주고 복사한다. */
    val inviteCode: String? = null,
    /** 약속 생성 응답의 약속 ID. 초대 링크 화면의 "약속방으로 이동"이 이 ID로 약속방에 들어간다. */
    val createdAppointmentId: Long? = null
) {
    /** Shared validation used by both the screen's enabled state and the ViewModel's guard. */
    fun isCurrentStepValid(): Boolean = when (step) {
        AppointmentCreateStep.APPOINTMENT_NAME -> appointmentName.isNotBlank()
        AppointmentCreateStep.SCHEDULE -> isScheduleValid()
        AppointmentCreateStep.LOCATIONS -> selectedLocations.distinct().size in 1..MAX_SELECTED_LOCATIONS
        AppointmentCreateStep.RESPONSE_DEADLINE -> isFormValid()
        AppointmentCreateStep.INVITATION -> false
    }

    /** Rechecks every required input before creating a draft, even if state was injected directly. */
    fun isFormValid(): Boolean = appointmentName.isNotBlank() &&
        isScheduleValid() &&
        selectedLocations.distinct().size in 1..MAX_SELECTED_LOCATIONS &&
        when (deadlineChoice) {
            AppointmentDeadlineChoice.CUSTOM_DATE -> customDeadline.isValid()
            null -> false
            else -> true
        }

    /** 나가기 확인 팝업을 띄울지 정한다. 입력이 하나라도 있으면 true, 초대 화면에서는 항상 false. */
    fun hasInput(): Boolean = step != AppointmentCreateStep.INVITATION && (
        appointmentName.isNotBlank() ||
            scheduleType != null ||
            selectedStartDate != null ||
            selectedEndDate != null ||
            selectedDates.isNotEmpty() ||
            locationQuery.isNotBlank() ||
            selectedLocations.isNotEmpty() ||
            deadlineChoice != null ||
            customDeadline != null
        )

    fun canContinue(): Boolean = isCurrentStepValid() &&
        !isCreating && submissionStatus == AppointmentCreateSubmissionStatus.READY

    fun toDraftOrNull(): AppointmentCreateDraft? {
        if (step != AppointmentCreateStep.RESPONSE_DEADLINE || !isFormValid()) return null
        return AppointmentCreateDraft(
            name = appointmentName.trim(),
            scheduleType = requireNotNull(scheduleType),
            startDate = selectedStartDate,
            endDate = selectedEndDate,
            specificDates = selectedDates.distinct().sorted(),
            locations = selectedLocations.distinct().take(MAX_SELECTED_LOCATIONS),
            deadlineChoice = requireNotNull(deadlineChoice),
            customDeadline = customDeadline
        )
    }

    private fun isScheduleValid(): Boolean = when (scheduleType) {
        AppointmentScheduleType.SINGLE_DAY -> selectedStartDate.isValid()
        AppointmentScheduleType.DATE_RANGE -> selectedStartDate.isValid() &&
            selectedEndDate.isValid() && selectedEndDate!! > selectedStartDate!!
        AppointmentScheduleType.SPECIFIC_DATES -> selectedDates.distinct().isNotEmpty() &&
            selectedDates.all { it.isValid() }
        null -> false
    }
}

internal const val MAX_SELECTED_LOCATIONS = 5

private fun AppointmentDate?.isValid(): Boolean {
    if (this == null) return false
    val maximumDay = when (month) {
        4, 6, 9, 11 -> 30
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        else -> 31
    }
    return day <= maximumDay
}
