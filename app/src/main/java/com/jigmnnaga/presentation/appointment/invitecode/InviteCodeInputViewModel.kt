package com.jigmnnaga.presentation.appointment.invitecode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.model.InviteOperationResult
import com.jigmnnaga.domain.model.InviteUnavailableReason
import com.jigmnnaga.domain.repository.AppointmentInviteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 직접 입력한 초대 코드가 유효한지 먼저 조회한다.
 * 유효하면(또는 입력 화면보다 초대 화면이 더 자세히 안내할 수 있는 상태면) 기존 초대 수락/거절 화면으로 넘기고,
 * 없는 코드·만료된 코드는 입력 화면에서 바로 알려 준다.
 */
class InviteCodeInputViewModel(
    private val repository: AppointmentInviteRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val _state = MutableStateFlow(InviteCodeInputUiState())
    val state: StateFlow<InviteCodeInputUiState> = _state.asStateFlow()

    private val _event = MutableStateFlow<InviteCodeInputEvent?>(null)
    val event: StateFlow<InviteCodeInputEvent?> = _event.asStateFlow()

    private var submitJob: Job? = null

    fun onCodeChange(raw: String) {
        if (_state.value.isSubmitting) return
        _state.value = _state.value.copy(code = sanitize(raw), error = null)
    }

    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return

        _state.value = current.copy(isSubmitting = true, error = null)
        submitJob?.cancel()
        submitJob = viewModelScope.launch(dispatcher) {
            val code = current.code
            when (val result = lookUp(code)) {
                is InviteOperationResult.Success,
                InviteOperationResult.AlreadyResponded -> open(code)
                InviteOperationResult.LoginRequired -> {
                    _state.value = _state.value.copy(isSubmitting = false)
                    _event.value = InviteCodeInputEvent.LoginRequired
                }
                InviteOperationResult.Expired -> fail(InviteCodeInputError.EXPIRED)
                is InviteOperationResult.Unavailable ->
                    if (result.reason == InviteUnavailableReason.NOT_FOUND) {
                        fail(InviteCodeInputError.INVALID)
                    } else {
                        // 취소·강퇴 등은 초대 화면이 사유별로 안내한다.
                        open(code)
                    }
                is InviteOperationResult.Failure -> fail(
                    if (result.isNetworkError) InviteCodeInputError.NETWORK else InviteCodeInputError.FAILED
                )
            }
        }
    }

    /** 로그인에 성공해 돌아온 뒤 입력해 둔 코드로 다시 조회한다. */
    fun resumeAfterLogin() = submit()

    fun consumeEvent() {
        _event.value = null
    }

    private fun open(code: String) {
        _state.value = _state.value.copy(isSubmitting = false)
        _event.value = InviteCodeInputEvent.OpenInvite(code)
    }

    private fun fail(error: InviteCodeInputError) {
        _state.value = _state.value.copy(isSubmitting = false, error = error)
    }

    private suspend fun lookUp(code: String): InviteOperationResult<*> =
        try {
            repository.getInvite(code)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            InviteOperationResult.Failure(retryable = true)
        }

    /** 서버가 공백을 지우고 대문자로 맞춰 조회하므로, 입력 단계에서도 같은 모양으로 맞춘다. */
    private fun sanitize(raw: String): String =
        raw.filter { it.isLetterOrDigit() }.uppercase().take(MAX_CODE_LENGTH)

    companion object {
        const val MAX_CODE_LENGTH = 16
    }
}
