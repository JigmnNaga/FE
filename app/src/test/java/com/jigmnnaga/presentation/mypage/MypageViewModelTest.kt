package com.jigmnnaga.presentation.mypage

import com.jigmnnaga.domain.model.MyProfile
import com.jigmnnaga.domain.model.MyStats
import com.jigmnnaga.domain.model.ProfileImageUploadUrlResult
import com.jigmnnaga.domain.model.ProfileResult
import com.jigmnnaga.domain.model.ProfileUpdateResult
import com.jigmnnaga.domain.model.StatsResult
import com.jigmnnaga.domain.repository.MypageRepository
import com.jigmnnaga.presentation.common.error.ErrorType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MypageViewModelTest {

    private class FakeRepository(
        private val profileResult: ProfileResult = ProfileResult.Success(
            MyProfile(memberId = 1L, nickname = "김지금", email = "jigeum@kakao.com", profileImageUrl = null)
        ),
        private val statsResult: StatsResult = StatsResult.Success(
            MyStats(totalCount = 10, onTimeCount = 8, lateCount = 2, onTimeRate = 0.8)
        ),
    ) : MypageRepository {
        override suspend fun getMyProfile(): ProfileResult = profileResult
        override suspend fun getMyStats(): StatsResult = statsResult
        override suspend fun updateNickname(nickname: String): ProfileUpdateResult = ProfileUpdateResult.Failure(retryable = false)
        override suspend fun updateProfileFields(nickname: String?, profileColor: String?): ProfileUpdateResult = ProfileUpdateResult.Failure(retryable = false)
        override suspend fun getProfileImageUploadUrl(contentType: String, contentLength: Long): ProfileImageUploadUrlResult = ProfileImageUploadUrlResult.Failure(retryable = false)
        override suspend fun uploadToS3(uploadUrl: String, contentType: String, contentLength: Long, imageBytes: ByteArray): Boolean = false
        override suspend fun updateProfileImage(imageKey: String): ProfileUpdateResult = ProfileUpdateResult.Failure(retryable = false)
        override suspend fun deleteProfileImage(): ProfileUpdateResult = ProfileUpdateResult.Failure(retryable = false)
    }

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ─────────────────────────────────────────
    // 프로필 조회 성공
    // ─────────────────────────────────────────

    @Test
    fun `프로필을 받으면 닉네임과 이메일을 화면에 보여 준다`() = runTest(dispatcher) {
        val repository = FakeRepository()
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("김지금", state.nickname)
        assertEquals("jigeum@kakao.com", state.email)
    }

    @Test
    fun `profileImageUrl이 있으면 화면 상태에 반영된다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            profileResult = ProfileResult.Success(
                MyProfile(memberId = 1L, nickname = "김지금", email = "jigeum@kakao.com", profileImageUrl = "https://cdn.example.com/img.jpg")
            )
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        assertEquals("https://cdn.example.com/img.jpg", viewModel.uiState.value.profileImageUrl)
    }

    @Test
    fun `profileImageUrl이 null이면 화면 상태도 null이다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            profileResult = ProfileResult.Success(
                MyProfile(memberId = 1L, nickname = "김지금", email = "jigeum@kakao.com", profileImageUrl = null)
            )
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.profileImageUrl)
    }

    // ─────────────────────────────────────────
    // email null 처리
    // ─────────────────────────────────────────

    @Test
    fun `email이 null이면 화면에 빈 문자열을 보여 준다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            profileResult = ProfileResult.Success(
                MyProfile(memberId = 2L, nickname = "이지금", email = null, profileImageUrl = null)
            )
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.email)
    }

    @Test
    fun `email이 null이어도 닉네임은 정상 표시된다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            profileResult = ProfileResult.Success(
                MyProfile(memberId = 2L, nickname = "이지금", email = null, profileImageUrl = null)
            )
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        assertEquals("이지금", viewModel.uiState.value.nickname)
        assertNull(viewModel.uiState.value.profileError)
    }

    // ─────────────────────────────────────────
    // 서버 오류
    // ─────────────────────────────────────────

    @Test
    fun `프로필 조회 서비스 오류 시 profileError가 Service다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            profileResult = ProfileResult.Failure(retryable = true, isNetworkError = false)
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        assertEquals(ErrorType.Service, viewModel.uiState.value.profileError)
    }

    @Test
    fun `프로필 조회 네트워크 오류 시 profileError가 Network다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            profileResult = ProfileResult.Failure(retryable = true, isNetworkError = true)
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        assertEquals(ErrorType.Network, viewModel.uiState.value.profileError)
    }

    @Test
    fun `프로필 조회 실패 시 닉네임과 이메일은 기본값이다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            profileResult = ProfileResult.Failure(retryable = true)
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.nickname)
        assertEquals("", state.email)
        assertNull(state.profileImageUrl)
    }

    @Test
    fun `로그인이 만료됐으면 loginRequired가 true다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            profileResult = ProfileResult.LoginRequired
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.loginRequired)
    }

    // ─────────────────────────────────────────
    // 통계 조회
    // ─────────────────────────────────────────

    @Test
    fun `통계를 받으면 화면에 반영된다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            statsResult = StatsResult.Success(
                MyStats(totalCount = 15, onTimeCount = 12, lateCount = 3, onTimeRate = 0.8)
            )
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(15, state.totalAppointments)
        assertEquals(12, state.onTimeCount)
        assertEquals(3, state.lateCount)
    }

    @Test
    fun `통계 조회 서비스 오류 시 statsError가 Service다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            statsResult = StatsResult.Failure(retryable = true, isNetworkError = false)
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        assertEquals(ErrorType.Service, viewModel.uiState.value.statsError)
    }

    @Test
    fun `통계 조회 네트워크 오류 시 statsError가 Network다`() = runTest(dispatcher) {
        val repository = FakeRepository(
            statsResult = StatsResult.Failure(retryable = true, isNetworkError = true)
        )
        val viewModel = MypageViewModel(repository)
        advanceUntilIdle()

        assertEquals(ErrorType.Network, viewModel.uiState.value.statsError)
    }
}
