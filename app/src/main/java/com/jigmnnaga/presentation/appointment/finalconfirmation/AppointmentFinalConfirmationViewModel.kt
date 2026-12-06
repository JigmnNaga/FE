package com.jigmnnaga.presentation.appointment.finalconfirmation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.model.AttendanceAnswer
import com.jigmnnaga.domain.model.AttendanceRejectReason
import com.jigmnnaga.domain.model.AttendanceResult
import com.jigmnnaga.domain.repository.AttendanceRepository
import com.jigmnnaga.domain.repository.MyMemberIdProvider
import com.jigmnnaga.presentation.appointment.AppointmentRefreshSignal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 약속 확정 확인 화면에서 사용자에게 한 번 알려야 하는 결과. */
enum class AppointmentFinalConfirmationNotice {
    /** 참석 응답이 저장됨. 화면은 그대로 두고 응답 완료 화면으로 바뀐다. */
    SUBMITTED,

    /** 로그인이 필요함. 로그인 화면으로 보낸다. */
    LOGIN_REQUIRED,
    NOT_PARTICIPANT,
    APPOINTMENT_CANCELED,
    NOT_CONFIRMED,
    TIME_PASSED,
    INVALID_ANSWER,
    FAILURE_RETRYABLE,
    FAILURE
}

/**
 * 확정된 약속을 확인하는 화면의 참석 응답을 관리한다.
 * `참석할게요`나 `참석이 어려워요`를 누르면 곧바로 그 응답을 서버에 보내고 결과를 [notice]로 알린다.
 * 확정된 약속 정보는 호출하는 쪽이 [initialState]로 넘긴다.
 */
class AppointmentFinalConfirmationViewModel(
    private val appointmentId: Long,
    initialState: AppointmentFinalConfirmationUiState,
    private val attendanceRepository: AttendanceRepository,
    /** 참석 응답이 저장되면 호출한다. 열려 있는 약속방이 약속 상세를 다시 불러오게 한다. */
    private val onResponded: () -> Unit = AppointmentRefreshSignal::notifyChanged,
    /** 참여자는 약속 상세만으로 어느 멤버가 나인지 알 수 없어서, 토큰의 내 멤버 ID로 내 줄을 찾는다. */
    myMemberIdProvider: MyMemberIdProvider? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState.copy(isSubmitting = false))
    val uiState: StateFlow<AppointmentFinalConfirmationUiState> = _uiState.asStateFlow()

    private val _notice = MutableStateFlow<AppointmentFinalConfirmationNotice?>(null)
    val notice: StateFlow<AppointmentFinalConfirmationNotice?> = _notice.asStateFlow()

    /** 로그인이 필요해서 보내지 못한 응답. 로그인 뒤 [resumeAfterLogin]이 이어서 보낸다. */
    private var pendingChoice: AppointmentAttendanceChoice? = null

    init {
        if (myMemberIdProvider != null) {
            viewModelScope.launch {
                val myId = myMemberIdProvider.myMemberId() ?: return@launch
                _uiState.value = _uiState.value.let { state ->
                    state.copy(members = state.members.map { it.copy(isCurrentUser = it.isCurrentUser || it.memberId == myId) })
                }
            }
        }
    }

    /** 선택한 응답을 서버에 보낸다. 처리 중이면 무시한다. 실패하면 이전 응답으로 되돌린다. */
    fun onRespond(choice: AppointmentAttendanceChoice) {
        val current = _uiState.value
        if (current.isSubmitting) return
        val answer = when (choice) {
            AppointmentAttendanceChoice.ATTENDING -> AttendanceAnswer.ATTENDING
            AppointmentAttendanceChoice.NOT_ATTENDING -> AttendanceAnswer.NOT_ATTENDING
        }
        pendingChoice = null
        _uiState.value = current.withMyChoice(choice).copy(isSubmitting = true)
        viewModelScope.launch {
            val result = attendanceRepository.respond(appointmentId, answer)
            val succeeded = result is AttendanceResult.Success
            if (succeeded) onResponded()
            if (result is AttendanceResult.LoginRequired) pendingChoice = choice
            _uiState.value = if (succeeded) {
                _uiState.value.copy(hasSavedResponse = true, isSubmitting = false)
            } else {
                current.copy(isSubmitting = false)
            }
            _notice.value = result.toNotice()
        }
    }

    /** 로그인에 성공한 뒤 보내지 못했던 응답을 다시 보낸다. */
    fun resumeAfterLogin() {
        pendingChoice?.let(::onRespond)
    }

    fun clearNotice() {
        _notice.value = null
    }

    /** 내 응답과 응답 현황 목록의 내 줄을 같은 값으로 바꾼다. */
    private fun AppointmentFinalConfirmationUiState.withMyChoice(choice: AppointmentAttendanceChoice) = copy(
        attendanceChoice = choice,
        members = members.map { if (it.isCurrentUser) it.copy(attendance = choice) else it }
    )

    private fun AttendanceResult<Unit>.toNotice(): AppointmentFinalConfirmationNotice = when (this) {
        is AttendanceResult.Success -> AppointmentFinalConfirmationNotice.SUBMITTED
        AttendanceResult.LoginRequired -> AppointmentFinalConfirmationNotice.LOGIN_REQUIRED
        AttendanceResult.NotParticipant -> AppointmentFinalConfirmationNotice.NOT_PARTICIPANT
        is AttendanceResult.Rejected -> when (reason) {
            AttendanceRejectReason.APPOINTMENT_CANCELED -> AppointmentFinalConfirmationNotice.APPOINTMENT_CANCELED
            AttendanceRejectReason.NOT_CONFIRMED -> AppointmentFinalConfirmationNotice.NOT_CONFIRMED
            AttendanceRejectReason.TIME_PASSED -> AppointmentFinalConfirmationNotice.TIME_PASSED
            AttendanceRejectReason.INVALID_ANSWER -> AppointmentFinalConfirmationNotice.INVALID_ANSWER
        }
        is AttendanceResult.Failure ->
            if (retryable) AppointmentFinalConfirmationNotice.FAILURE_RETRYABLE
            else AppointmentFinalConfirmationNotice.FAILURE
    }
}
