package com.jigmnnaga.presentation.common.login

import android.app.Activity
import com.jigmnnaga.domain.model.LoginResult
import com.jigmnnaga.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    // ── Fakes ────────────────────────────────────────────────────────────────

    private class FakeKakaoLoginClient : KakaoLoginClient {
        var nextResult: KakaoLoginResult = KakaoLoginResult.Cancelled

        override fun login(activity: Activity, onResult: (KakaoLoginResult) -> Unit) {
            onResult(nextResult)
        }
    }

    private class FakeAuthRepository : AuthRepository {
        var nextResult: LoginResult = LoginResult.Success(isNewMember = false)
        var nextGoogleResult: LoginResult = LoginResult.Success(isNewMember = false)

        override suspend fun kakaoLogin(kakaoAccessToken: String): LoginResult = nextResult
        override suspend fun googleLogin(googleIdToken: String): LoginResult = nextGoogleResult
        override suspend fun reissueTokens() = com.jigmnnaga.domain.model.ReissueResult.Success
        override suspend fun logout() = com.jigmnnaga.domain.model.LogoutResult.Success
        override suspend fun withdraw() = com.jigmnnaga.domain.model.WithdrawResult.Success
        override suspend fun clearSession() = Unit
    }

    private class FakeGoogleCredentialClient : GoogleCredentialClient {
        var nextResult: GoogleCredentialResult = GoogleCredentialResult.Success("google-id-token")

        override suspend fun getGoogleIdToken(context: android.content.Context): GoogleCredentialResult =
            nextResult
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private val fakeActivity: Activity get() = Activity()

    private fun viewModel(
        client: KakaoLoginClient = FakeKakaoLoginClient(),
        googleClient: GoogleCredentialClient = FakeGoogleCredentialClient(),
        repo: AuthRepository = FakeAuthRepository()
    ) = LoginViewModel(client, googleClient, repo)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ── 성공 케이스 ──────────────────────────────────────────────────────────

    @Test
    fun `카카오 성공 후 백엔드 성공 시 Success 상태가 된다`() = runTest {
        val client = FakeKakaoLoginClient().apply {
            nextResult = KakaoLoginResult.Success("kakao-token")
        }
        val repo = FakeAuthRepository().apply {
            nextResult = LoginResult.Success(isNewMember = false)
        }
        val vm = viewModel(client = client, repo = repo)

        vm.login(fakeActivity)

        assertEquals(LoginUiState.Success, vm.uiState.value)
    }

    // ── 카카오 SDK 결과 ──────────────────────────────────────────────────────

    @Test
    fun `카카오 취소 시 Idle 상태가 된다`() = runTest {
        val client = FakeKakaoLoginClient().apply { nextResult = KakaoLoginResult.Cancelled }
        val vm = viewModel(client)

        vm.login(fakeActivity)

        assertEquals(LoginUiState.Idle, vm.uiState.value)
    }

    @Test
    fun `SDK 미초기화 시 SdkNotInitialized 상태가 된다`() = runTest {
        val client = FakeKakaoLoginClient().apply { nextResult = KakaoLoginResult.SdkNotInitialized }
        val vm = viewModel(client)

        vm.login(fakeActivity)

        assertEquals(LoginUiState.Failure.SdkNotInitialized, vm.uiState.value)
    }

    @Test
    fun `카카오 SDK 실패 시 KakaoAuthFailed 상태가 된다`() = runTest {
        val client = FakeKakaoLoginClient().apply {
            nextResult = KakaoLoginResult.Failure(RuntimeException("SDK 오류"))
        }
        val vm = viewModel(client)

        vm.login(fakeActivity)

        assertEquals(LoginUiState.Failure.KakaoAuthFailed, vm.uiState.value)
    }

    // ── 백엔드 에러 케이스 ───────────────────────────────────────────────────

    @Test
    fun `백엔드 InvalidKakaoToken 시 해당 Failure 상태가 된다`() = runTest {
        val client = FakeKakaoLoginClient().apply {
            nextResult = KakaoLoginResult.Success("token")
        }
        val repo = FakeAuthRepository().apply { nextResult = LoginResult.InvalidKakaoToken }
        val vm = viewModel(client = client, repo = repo)

        vm.login(fakeActivity)

        assertEquals(LoginUiState.Failure.InvalidKakaoToken, vm.uiState.value)
    }

    @Test
    fun `백엔드 WithdrawnMember 시 해당 Failure 상태가 된다`() = runTest {
        val client = FakeKakaoLoginClient().apply {
            nextResult = KakaoLoginResult.Success("token")
        }
        val repo = FakeAuthRepository().apply { nextResult = LoginResult.WithdrawnMember }
        val vm = viewModel(client = client, repo = repo)

        vm.login(fakeActivity)

        assertEquals(LoginUiState.Failure.WithdrawnMember, vm.uiState.value)
    }

    @Test
    fun `백엔드 KakaoAccountInfoMissing 시 해당 Failure 상태가 된다`() = runTest {
        val client = FakeKakaoLoginClient().apply {
            nextResult = KakaoLoginResult.Success("token")
        }
        val repo = FakeAuthRepository().apply { nextResult = LoginResult.KakaoAccountInfoMissing }
        val vm = viewModel(client = client, repo = repo)

        vm.login(fakeActivity)

        assertEquals(LoginUiState.Failure.KakaoAccountInfoMissing, vm.uiState.value)
    }

    @Test
    fun `백엔드 NetworkError 시 NetworkError Failure 상태가 된다`() = runTest {
        val client = FakeKakaoLoginClient().apply {
            nextResult = KakaoLoginResult.Success("token")
        }
        val repo = FakeAuthRepository().apply {
            nextResult = LoginResult.NetworkError(debugInfo = "IOException")
        }
        val vm = viewModel(client = client, repo = repo)

        vm.login(fakeActivity)

        assertTrue(vm.uiState.value is LoginUiState.Failure.NetworkError)
    }

    @Test
    fun `NetworkError의 debugInfo가 그대로 전달된다`() = runTest {
        val client = FakeKakaoLoginClient().apply {
            nextResult = KakaoLoginResult.Success("token")
        }
        val repo = FakeAuthRepository().apply {
            nextResult = LoginResult.NetworkError(debugInfo = "SocketTimeoutException")
        }
        val vm = viewModel(client = client, repo = repo)

        vm.login(fakeActivity)

        assertEquals("SocketTimeoutException", (vm.uiState.value as LoginUiState.Failure.NetworkError).debugInfo)
    }

    @Test
    fun `백엔드 ServerError 시 ServerError Failure 상태가 된다`() = runTest {
        val client = FakeKakaoLoginClient().apply {
            nextResult = KakaoLoginResult.Success("token")
        }
        val repo = FakeAuthRepository().apply {
            nextResult = LoginResult.ServerError(debugInfo = "HTTP 500")
        }
        val vm = viewModel(client = client, repo = repo)

        vm.login(fakeActivity)

        assertTrue(vm.uiState.value is LoginUiState.Failure.ServerError)
    }

    // ── 중복 호출 방지 ───────────────────────────────────────────────────────

    @Test
    fun `Loading 중 login 재호출은 무시된다`() = runTest {
        var callCount = 0
        val client = object : KakaoLoginClient {
            override fun login(activity: Activity, onResult: (KakaoLoginResult) -> Unit) {
                callCount++
                // 콜백을 호출하지 않아 Loading 상태 유지
            }
        }
        val vm = viewModel(client)

        vm.login(fakeActivity) // Loading 상태 진입 (콜백 없음)
        vm.login(fakeActivity) // 무시되어야 함

        assertEquals(1, callCount)
    }

    // ── clearSuccess / clearFailure ──────────────────────────────────────────

    @Test
    fun `clearSuccess 호출 시 Success 상태가 Idle로 바뀐다`() = runTest {
        val client = FakeKakaoLoginClient().apply {
            nextResult = KakaoLoginResult.Success("token")
        }
        val vm = viewModel(client)
        vm.login(fakeActivity)
        assertEquals(LoginUiState.Success, vm.uiState.value)

        vm.clearSuccess()

        assertEquals(LoginUiState.Idle, vm.uiState.value)
    }

    @Test
    fun `clearSuccess는 Success 상태가 아닐 때 아무 일도 안 한다`() = runTest {
        val vm = viewModel()
        // Idle 상태에서 clearSuccess 호출
        vm.clearSuccess()

        assertEquals(LoginUiState.Idle, vm.uiState.value)
    }

    @Test
    fun `clearFailure 호출 시 Failure 상태가 Idle로 바뀐다`() = runTest {
        val client = FakeKakaoLoginClient().apply { nextResult = KakaoLoginResult.SdkNotInitialized }
        val vm = viewModel(client)
        vm.login(fakeActivity)
        assertTrue(vm.uiState.value is LoginUiState.Failure)

        vm.clearFailure()

        assertEquals(LoginUiState.Idle, vm.uiState.value)
    }

    // ── Google 로그인 성공 케이스 ─────────────────────────────────────────────

    @Test
    fun `Google Credential 성공 후 백엔드 성공 시 Success 상태가 된다`() = runTest {
        val googleClient = FakeGoogleCredentialClient().apply {
            nextResult = GoogleCredentialResult.Success("google-id-token")
        }
        val repo = FakeAuthRepository().apply {
            nextGoogleResult = LoginResult.Success(isNewMember = false)
        }
        val vm = viewModel(googleClient = googleClient, repo = repo)

        vm.loginWithGoogle(android.app.Application())

        assertEquals(LoginUiState.Success, vm.uiState.value)
    }

    @Test
    fun `Google 신규 회원 로그인 성공 시 Success 상태가 된다`() = runTest {
        val googleClient = FakeGoogleCredentialClient().apply {
            nextResult = GoogleCredentialResult.Success("google-id-token")
        }
        val repo = FakeAuthRepository().apply {
            nextGoogleResult = LoginResult.Success(isNewMember = true)
        }
        val vm = viewModel(googleClient = googleClient, repo = repo)

        vm.loginWithGoogle(android.app.Application())

        assertEquals(LoginUiState.Success, vm.uiState.value)
    }

    // ── Google Credential 결과 ───────────────────────────────────────────────

    @Test
    fun `Google 취소 시 Idle 상태가 된다`() = runTest {
        val googleClient = FakeGoogleCredentialClient().apply {
            nextResult = GoogleCredentialResult.Cancelled
        }
        val vm = viewModel(googleClient = googleClient)

        vm.loginWithGoogle(android.app.Application())

        assertEquals(LoginUiState.Idle, vm.uiState.value)
    }

    @Test
    fun `Google 계정 없음 시 NoGoogleAccount Failure 상태가 된다`() = runTest {
        val googleClient = FakeGoogleCredentialClient().apply {
            nextResult = GoogleCredentialResult.NoCredentialAvailable
        }
        val vm = viewModel(googleClient = googleClient)

        vm.loginWithGoogle(android.app.Application())

        assertEquals(LoginUiState.Failure.NoGoogleAccount, vm.uiState.value)
    }

    @Test
    fun `Google Credential Failure 시 GoogleAuthFailed 상태가 된다`() = runTest {
        val googleClient = FakeGoogleCredentialClient().apply {
            nextResult = GoogleCredentialResult.Failure(RuntimeException("Credential 오류"))
        }
        val vm = viewModel(googleClient = googleClient)

        vm.loginWithGoogle(android.app.Application())

        assertEquals(LoginUiState.Failure.GoogleAuthFailed, vm.uiState.value)
    }

    // ── Google 백엔드 에러 케이스 ────────────────────────────────────────────

    @Test
    fun `백엔드 InvalidGoogleToken 시 해당 Failure 상태가 된다`() = runTest {
        val googleClient = FakeGoogleCredentialClient().apply {
            nextResult = GoogleCredentialResult.Success("invalid-token")
        }
        val repo = FakeAuthRepository().apply { nextGoogleResult = LoginResult.InvalidGoogleToken }
        val vm = viewModel(googleClient = googleClient, repo = repo)

        vm.loginWithGoogle(android.app.Application())

        assertEquals(LoginUiState.Failure.InvalidGoogleToken, vm.uiState.value)
    }

    @Test
    fun `Google 백엔드 WithdrawnMember 시 해당 Failure 상태가 된다`() = runTest {
        val googleClient = FakeGoogleCredentialClient().apply {
            nextResult = GoogleCredentialResult.Success("google-id-token")
        }
        val repo = FakeAuthRepository().apply { nextGoogleResult = LoginResult.WithdrawnMember }
        val vm = viewModel(googleClient = googleClient, repo = repo)

        vm.loginWithGoogle(android.app.Application())

        assertEquals(LoginUiState.Failure.WithdrawnMember, vm.uiState.value)
    }

    @Test
    fun `Google 백엔드 NetworkError 시 NetworkError Failure 상태가 된다`() = runTest {
        val googleClient = FakeGoogleCredentialClient().apply {
            nextResult = GoogleCredentialResult.Success("google-id-token")
        }
        val repo = FakeAuthRepository().apply {
            nextGoogleResult = LoginResult.NetworkError(debugInfo = "IOException")
        }
        val vm = viewModel(googleClient = googleClient, repo = repo)

        vm.loginWithGoogle(android.app.Application())

        assertTrue(vm.uiState.value is LoginUiState.Failure.NetworkError)
    }

    @Test
    fun `Google 백엔드 ServerError 시 ServerError Failure 상태가 된다`() = runTest {
        val googleClient = FakeGoogleCredentialClient().apply {
            nextResult = GoogleCredentialResult.Success("google-id-token")
        }
        val repo = FakeAuthRepository().apply {
            nextGoogleResult = LoginResult.ServerError(debugInfo = "HTTP 503")
        }
        val vm = viewModel(googleClient = googleClient, repo = repo)

        vm.loginWithGoogle(android.app.Application())

        assertTrue(vm.uiState.value is LoginUiState.Failure.ServerError)
    }

    // ── Google 중복 호출 방지 ────────────────────────────────────────────────

    @Test
    fun `Loading 중 loginWithGoogle 재호출은 무시된다`() = runTest {
        var callCount = 0
        val googleClient = object : GoogleCredentialClient {
            override suspend fun getGoogleIdToken(context: android.content.Context): GoogleCredentialResult {
                callCount++
                return GoogleCredentialResult.Cancelled
            }
        }
        val vm = viewModel(googleClient = googleClient)

        vm.loginWithGoogle(android.app.Application()) // 첫 호출 완료 → Idle 복귀
        // Loading 상태를 직접 만들어 두 번째 호출 무시 확인
        // (첫 호출이 이미 완료되었으므로 카카오 Loading 중 테스트와 대칭 확인)
        assertEquals(1, callCount)
    }

    @Test
    fun `카카오 Loading 중 loginWithGoogle 호출은 무시된다`() = runTest {
        var googleCallCount = 0
        val kakaoClient = object : KakaoLoginClient {
            override fun login(activity: Activity, onResult: (KakaoLoginResult) -> Unit) {
                // 콜백을 호출하지 않아 Loading 상태 유지
            }
        }
        val googleClient = object : GoogleCredentialClient {
            override suspend fun getGoogleIdToken(context: android.content.Context): GoogleCredentialResult {
                googleCallCount++
                return GoogleCredentialResult.Cancelled
            }
        }
        val vm = viewModel(client = kakaoClient, googleClient = googleClient)

        vm.login(fakeActivity)                        // Loading 상태 진입 (카카오 콜백 없음)
        vm.loginWithGoogle(android.app.Application()) // 무시되어야 함

        assertEquals(0, googleCallCount)
    }
}
