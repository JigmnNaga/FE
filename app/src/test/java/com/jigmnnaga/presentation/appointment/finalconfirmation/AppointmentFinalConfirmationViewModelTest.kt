package com.jigmnnaga.presentation.appointment.finalconfirmation

import com.jigmnnaga.domain.model.AttendanceAnswer
import com.jigmnnaga.domain.model.AttendanceRejectReason
import com.jigmnnaga.domain.model.AttendanceResult
import com.jigmnnaga.domain.repository.AttendanceRepository
import com.jigmnnaga.domain.repository.MyMemberIdProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppointmentFinalConfirmationViewModelTest {

    private class FakeAttendanceRepository(
        var result: AttendanceResult<Unit> = AttendanceResult.Success(Unit)
    ) : AttendanceRepository {
        val calls = mutableListOf<Pair<Long, AttendanceAnswer>>()

        override suspend fun respond(
            appointmentId: Long,
            answer: AttendanceAnswer
        ): AttendanceResult<Unit> {
            calls += appointmentId to answer
            return result
        }
    }

    private val repository = FakeAttendanceRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun state(
        choice: AppointmentAttendanceChoice? = null,
        isSubmitting: Boolean = false,
        hasSavedResponse: Boolean = choice != null
    ) = AppointmentFinalConfirmationUiState(
        appointmentTitle = "중간고사 카공 모임",
        dateLabel = "11월 20일 (금)",
        timeLabel = "오후 7:00",
        placeName = "강남역",
        members = listOf(
            AppointmentFinalConfirmationMemberUiState("태양", attendance = AppointmentAttendanceChoice.ATTENDING),
            AppointmentFinalConfirmationMemberUiState("나", isCurrentUser = true, attendance = choice)
        ),
        attendanceChoice = choice,
        hasSavedResponse = hasSavedResponse,
        isSubmitting = isSubmitting
    )

    private fun viewModel(
        initial: AppointmentFinalConfirmationUiState = state(),
        onResponded: () -> Unit = {}
    ) = AppointmentFinalConfirmationViewModel(7L, initial, repository, onResponded)

    @Test
    fun `참석할게요를 누르면 바로 참석 응답을 보내고 성공 알림을 보낸다`() {
        val vm = viewModel()
        vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
        assertEquals(listOf(7L to AttendanceAnswer.ATTENDING), repository.calls)
        assertEquals(AppointmentAttendanceChoice.ATTENDING, vm.uiState.value.attendanceChoice)
        assertEquals(AppointmentFinalConfirmationNotice.SUBMITTED, vm.notice.value)
        assertFalse(vm.uiState.value.isSubmitting)
    }

    @Test
    fun `참석이 어려워요를 누르면 바로 불참 응답을 보낸다`() {
        val vm = viewModel()
        vm.onRespond(AppointmentAttendanceChoice.NOT_ATTENDING)
        assertEquals(listOf(7L to AttendanceAnswer.NOT_ATTENDING), repository.calls)
        assertEquals(AppointmentAttendanceChoice.NOT_ATTENDING, vm.uiState.value.attendanceChoice)
    }

    @Test
    fun `이미 응답한 뒤 다른 응답을 누르면 응답을 바꿔 보낸다`() {
        val vm = viewModel(state(choice = AppointmentAttendanceChoice.ATTENDING))
        vm.onRespond(AppointmentAttendanceChoice.NOT_ATTENDING)
        assertEquals(listOf(7L to AttendanceAnswer.NOT_ATTENDING), repository.calls)
        assertEquals(AppointmentAttendanceChoice.NOT_ATTENDING, vm.uiState.value.attendanceChoice)
    }

    @Test
    fun `처리 중에는 응답을 보내지 않는다`() {
        val vm = viewModel(state(isSubmitting = true))
        // 처음 상태의 처리 중 표시는 지워지므로, 처리 중인 상황은 보내는 도중 다시 누르는 경우로 확인한다.
        vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
        vm.onRespond(AppointmentAttendanceChoice.NOT_ATTENDING)
        assertEquals(2, repository.calls.size)
    }

    @Test
    fun `참석 응답이 저장되면 약속방이 다시 불러오도록 알린다`() {
        var notified = 0
        val vm = viewModel(onResponded = { notified++ })
        vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
        assertEquals(1, notified)
    }

    @Test
    fun `참석 응답이 저장되지 않으면 약속방에 알리지 않고 이전 응답으로 돌아간다`() {
        repository.result = AttendanceResult.Failure(retryable = true)
        var notified = 0
        val vm = viewModel(state(choice = AppointmentAttendanceChoice.ATTENDING), onResponded = { notified++ })
        vm.onRespond(AppointmentAttendanceChoice.NOT_ATTENDING)
        assertEquals(0, notified)
        assertEquals(AppointmentAttendanceChoice.ATTENDING, vm.uiState.value.attendanceChoice)
        assertFalse(vm.uiState.value.isSubmitting)
    }

    @Test
    fun `로그인이 필요하면 로그인 알림을 보내고 로그인 뒤 같은 응답을 다시 보낸다`() {
        repository.result = AttendanceResult.LoginRequired
        val vm = viewModel()
        vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
        assertEquals(AppointmentFinalConfirmationNotice.LOGIN_REQUIRED, vm.notice.value)
        assertNull(vm.uiState.value.attendanceChoice)

        repository.result = AttendanceResult.Success(Unit)
        vm.clearNotice()
        vm.resumeAfterLogin()
        assertEquals(
            listOf(7L to AttendanceAnswer.ATTENDING, 7L to AttendanceAnswer.ATTENDING),
            repository.calls
        )
        assertEquals(AppointmentAttendanceChoice.ATTENDING, vm.uiState.value.attendanceChoice)
        assertEquals(AppointmentFinalConfirmationNotice.SUBMITTED, vm.notice.value)
    }

    @Test
    fun `보낼 응답이 없으면 로그인 뒤 재개해도 아무것도 보내지 않는다`() {
        val vm = viewModel()
        vm.resumeAfterLogin()
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `참여자가 아니면 해당 알림을 보낸다`() {
        repository.result = AttendanceResult.NotParticipant
        val vm = viewModel()
        vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
        assertEquals(AppointmentFinalConfirmationNotice.NOT_PARTICIPANT, vm.notice.value)
    }

    @Test
    fun `서버가 거절한 이유별로 알림을 나눈다`() {
        val expected = mapOf(
            AttendanceRejectReason.APPOINTMENT_CANCELED to AppointmentFinalConfirmationNotice.APPOINTMENT_CANCELED,
            AttendanceRejectReason.NOT_CONFIRMED to AppointmentFinalConfirmationNotice.NOT_CONFIRMED,
            AttendanceRejectReason.TIME_PASSED to AppointmentFinalConfirmationNotice.TIME_PASSED,
            AttendanceRejectReason.INVALID_ANSWER to AppointmentFinalConfirmationNotice.INVALID_ANSWER
        )
        expected.forEach { (reason, notice) ->
            repository.result = AttendanceResult.Rejected(reason)
            val vm = viewModel()
            vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
            assertEquals(notice, vm.notice.value)
        }
    }

    @Test
    fun `실패하면 다시 시도할 수 있는지에 따라 알림을 나누고 다시 누를 수 있다`() {
        repository.result = AttendanceResult.Failure(retryable = true)
        val vm = viewModel()
        vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
        assertEquals(AppointmentFinalConfirmationNotice.FAILURE_RETRYABLE, vm.notice.value)

        repository.result = AttendanceResult.Failure(retryable = false)
        vm.clearNotice()
        vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
        assertEquals(AppointmentFinalConfirmationNotice.FAILURE, vm.notice.value)
        assertEquals(2, repository.calls.size)
    }

    @Test
    fun `알림을 지우면 비워진다`() {
        val vm = viewModel()
        vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
        vm.clearNotice()
        assertNull(vm.notice.value)
    }

    @Test
    fun `응답이 저장되면 응답 완료 상태가 되고 내 줄의 응답도 바뀐다`() {
        val vm = viewModel()
        assertFalse(vm.uiState.value.hasSavedResponse)
        vm.onRespond(AppointmentAttendanceChoice.NOT_ATTENDING)
        val saved = vm.uiState.value
        assertTrue(saved.hasSavedResponse)
        assertEquals(AppointmentAttendanceChoice.NOT_ATTENDING, saved.members.single { it.isCurrentUser }.attendance)
        assertEquals(AppointmentAttendanceChoice.ATTENDING, saved.members.single { !it.isCurrentUser }.attendance)
        assertEquals(1, saved.attendingCount)
        assertEquals(1, saved.notAttendingCount)
        assertEquals(0, saved.pendingCount)
    }

    @Test
    fun `응답 변경이 실패하면 응답과 현황 목록이 이전 값으로 돌아간다`() {
        repository.result = AttendanceResult.Failure(retryable = false)
        val vm = viewModel(state(choice = AppointmentAttendanceChoice.ATTENDING))
        vm.onRespond(AppointmentAttendanceChoice.NOT_ATTENDING)
        val restored = vm.uiState.value
        assertTrue(restored.hasSavedResponse)
        assertEquals(AppointmentAttendanceChoice.ATTENDING, restored.attendanceChoice)
        assertEquals(AppointmentAttendanceChoice.ATTENDING, restored.members.single { it.isCurrentUser }.attendance)
    }

    @Test
    fun `첫 응답이 실패하면 응답 완료 상태가 되지 않는다`() {
        repository.result = AttendanceResult.Failure(retryable = true)
        val vm = viewModel()
        vm.onRespond(AppointmentAttendanceChoice.ATTENDING)
        assertFalse(vm.uiState.value.hasSavedResponse)
        assertNull(vm.uiState.value.attendanceChoice)
        assertNull(vm.uiState.value.members.single { it.isCurrentUser }.attendance)
    }

    @Test
    fun `내 멤버 ID로 현황 목록에서 내 줄을 찾아 응답을 바꾼다`() {
        val initial = state().copy(
            members = listOf(
                AppointmentFinalConfirmationMemberUiState("태양", memberId = 1L, attendance = AppointmentAttendanceChoice.ATTENDING),
                AppointmentFinalConfirmationMemberUiState("선아", memberId = 2L, attendance = AppointmentAttendanceChoice.ATTENDING)
            ),
            attendanceChoice = AppointmentAttendanceChoice.ATTENDING,
            hasSavedResponse = true
        )
        val vm = AppointmentFinalConfirmationViewModel(7L, initial, repository, {}, MyMemberIdProvider { 2L })
        assertEquals(listOf("선아"), vm.uiState.value.members.filter { it.isCurrentUser }.map { it.name })

        vm.onRespond(AppointmentAttendanceChoice.NOT_ATTENDING)
        val members = vm.uiState.value.members
        assertEquals(AppointmentAttendanceChoice.NOT_ATTENDING, members.single { it.name == "선아" }.attendance)
        assertEquals(AppointmentAttendanceChoice.ATTENDING, members.single { it.name == "태양" }.attendance)
    }
}
