package com.jigmnnaga.presentation.appointment.invitecode

import com.jigmnnaga.domain.model.AppointmentInvite
import com.jigmnnaga.domain.model.InviteOperationResult
import com.jigmnnaga.domain.model.InviteParticipationStatus
import com.jigmnnaga.domain.model.InviteUnavailableReason
import com.jigmnnaga.domain.repository.AppointmentInviteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class InviteCodeInputViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRepository()

    private fun viewModel() = InviteCodeInputViewModel(repository, mainDispatcherRule.dispatcher)

    @Test
    fun `입력한 코드는 공백과 기호를 지우고 대문자로 바뀐다`() {
        val vm = viewModel()
        vm.onCodeChange(" a7k2-q9 zz ")
        assertEquals("A7K2Q9ZZ", vm.state.value.code)
    }

    @Test
    fun `코드는 최대 길이를 넘기지 않는다`() {
        val vm = viewModel()
        vm.onCodeChange("A".repeat(40))
        assertEquals(InviteCodeInputViewModel.MAX_CODE_LENGTH, vm.state.value.code.length)
    }

    @Test
    fun `비어 있으면 확인할 수 없고 입력하면 확인할 수 있다`() {
        val vm = viewModel()
        assertFalse(vm.state.value.canSubmit)
        vm.onCodeChange("A7K2Q9ZZ")
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `코드를 고치면 이전 오류가 사라진다`() = runTest(mainDispatcherRule.dispatcher) {
        repository.result = InviteOperationResult.Unavailable(InviteUnavailableReason.NOT_FOUND)
        val vm = viewModel()
        vm.onCodeChange("A7K2Q9ZZ")
        vm.submit()
        advanceUntilIdle()
        assertEquals(InviteCodeInputError.INVALID, vm.state.value.error)

        vm.onCodeChange("A7K2Q9Z")
        assertNull(vm.state.value.error)
    }

    @Test
    fun `유효한 코드면 같은 코드로 초대 화면을 연다`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        vm.onCodeChange("a7k2q9zz")
        vm.submit()
        advanceUntilIdle()

        assertEquals(listOf("A7K2Q9ZZ"), repository.requestedCodes)
        assertEquals(InviteCodeInputEvent.OpenInvite("A7K2Q9ZZ"), vm.event.value)
        assertFalse(vm.state.value.isSubmitting)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `없는 코드는 입력 화면에서 잘못된 코드로 알린다`() = runTest(mainDispatcherRule.dispatcher) {
        repository.result = InviteOperationResult.Unavailable(InviteUnavailableReason.NOT_FOUND)
        val vm = viewModel()
        vm.onCodeChange("A7K2Q9ZZ")
        vm.submit()
        advanceUntilIdle()

        assertEquals(InviteCodeInputError.INVALID, vm.state.value.error)
        assertNull(vm.event.value)
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test
    fun `만료된 코드는 입력 화면에서 만료로 알린다`() = runTest(mainDispatcherRule.dispatcher) {
        repository.result = InviteOperationResult.Expired
        val vm = viewModel()
        vm.onCodeChange("A7K2Q9ZZ")
        vm.submit()
        advanceUntilIdle()

        assertEquals(InviteCodeInputError.EXPIRED, vm.state.value.error)
        assertNull(vm.event.value)
    }

    @Test
    fun `취소된 약속 같은 사유는 초대 화면이 안내하도록 넘긴다`() = runTest(mainDispatcherRule.dispatcher) {
        repository.result = InviteOperationResult.Unavailable(InviteUnavailableReason.CANCELED)
        val vm = viewModel()
        vm.onCodeChange("A7K2Q9ZZ")
        vm.submit()
        advanceUntilIdle()

        assertEquals(InviteCodeInputEvent.OpenInvite("A7K2Q9ZZ"), vm.event.value)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `이미 응답한 초대도 초대 화면으로 넘긴다`() = runTest(mainDispatcherRule.dispatcher) {
        repository.result = InviteOperationResult.AlreadyResponded
        val vm = viewModel()
        vm.onCodeChange("A7K2Q9ZZ")
        vm.submit()
        advanceUntilIdle()

        assertEquals(InviteCodeInputEvent.OpenInvite("A7K2Q9ZZ"), vm.event.value)
    }

    @Test
    fun `네트워크 실패와 그 밖의 실패를 나눠 알린다`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        vm.onCodeChange("A7K2Q9ZZ")

        repository.result = InviteOperationResult.Failure(retryable = true, isNetworkError = true)
        vm.submit()
        advanceUntilIdle()
        assertEquals(InviteCodeInputError.NETWORK, vm.state.value.error)

        repository.result = InviteOperationResult.Failure(retryable = false)
        vm.submit()
        advanceUntilIdle()
        assertEquals(InviteCodeInputError.FAILED, vm.state.value.error)
        assertEquals(2, repository.requestedCodes.size)
    }

    @Test
    fun `조회 중 예외가 나도 실패로 알리고 다시 시도할 수 있다`() = runTest(mainDispatcherRule.dispatcher) {
        repository.throwable = IllegalStateException("boom")
        val vm = viewModel()
        vm.onCodeChange("A7K2Q9ZZ")
        vm.submit()
        advanceUntilIdle()

        assertEquals(InviteCodeInputError.FAILED, vm.state.value.error)
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `조회 중에는 다시 누르거나 고칠 수 없다`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        vm.onCodeChange("A7K2Q9ZZ")
        vm.submit()
        vm.submit()
        vm.onCodeChange("ZZZZZZZZ")
        assertTrue(vm.state.value.isSubmitting)
        assertEquals("A7K2Q9ZZ", vm.state.value.code)

        advanceUntilIdle()
        assertEquals(1, repository.requestedCodes.size)
    }

    @Test
    fun `비어 있으면 확인해도 조회하지 않는다`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        vm.submit()
        advanceUntilIdle()
        assertTrue(repository.requestedCodes.isEmpty())
    }

    @Test
    fun `로그인이 필요하면 알리고 로그인 뒤 같은 코드로 다시 조회한다`() = runTest(mainDispatcherRule.dispatcher) {
        repository.result = InviteOperationResult.LoginRequired
        val vm = viewModel()
        vm.onCodeChange("A7K2Q9ZZ")
        vm.submit()
        advanceUntilIdle()
        assertEquals(InviteCodeInputEvent.LoginRequired, vm.event.value)
        assertFalse(vm.state.value.isSubmitting)
        assertEquals("A7K2Q9ZZ", vm.state.value.code)

        vm.consumeEvent()
        assertNull(vm.event.value)

        repository.result = InviteOperationResult.Success(invite())
        vm.resumeAfterLogin()
        advanceUntilIdle()
        assertEquals(listOf("A7K2Q9ZZ", "A7K2Q9ZZ"), repository.requestedCodes)
        assertEquals(InviteCodeInputEvent.OpenInvite("A7K2Q9ZZ"), vm.event.value)
    }

    private fun invite() = AppointmentInvite(
        appointmentId = 7L,
        title = "저녁 모임",
        canceled = false,
        hostNickname = "태양",
        responseDeadline = null,
        expired = false,
        respondedCount = 1,
        joinedCount = 2,
        myStatus = InviteParticipationStatus.PENDING,
        myRole = null,
        participants = emptyList()
    )

    private inner class FakeRepository : AppointmentInviteRepository {
        var result: InviteOperationResult<AppointmentInvite> = InviteOperationResult.Success(invite())
        var throwable: Throwable? = null
        val requestedCodes = mutableListOf<String>()

        override suspend fun getInvite(inviteCode: String): InviteOperationResult<AppointmentInvite> {
            requestedCodes += inviteCode
            throwable?.let { throw it }
            return result
        }

        override suspend fun acceptInvite(inviteCode: String): InviteOperationResult<Long> =
            error("입력 화면에서는 수락하지 않는다")

        override suspend fun declineInvite(inviteCode: String): InviteOperationResult<Unit> =
            error("입력 화면에서는 거절하지 않는다")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
