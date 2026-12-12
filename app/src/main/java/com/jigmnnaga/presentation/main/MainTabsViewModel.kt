package com.jigmnnaga.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.repository.MypageRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val mainTabsProfileColorNameToIndex = mapOf(
    "OLIVE" to 0, "SAGE" to 1, "LIME" to 2, "YELLOW" to 3,
    "PEACH" to 4, "MAUVE" to 5, "LAVENDER" to 6
)

/**
 * 홈/캘린더 공통 쉘 ViewModel.
 *
 * - 탭 전환 상태([selectedTab])를 관리한다.
 * - [MypageRepository.profileFlow]를 구독하여 캐시 프로필을 헤더에 즉시 표시한다.
 * - [fetchProfileFromServer]로 서버 최신 정보를 조회하고 캐시를 갱신한다.
 *   갱신 결과는 profileFlow → uiState 업데이트로 자동 반영된다.
 */
class MainTabsViewModel(
    private val mypageRepository: MypageRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainTabsUiState())
    val uiState: StateFlow<MainTabsUiState> = _uiState.asStateFlow()

    /** 진행 중인 서버 프로필 조회 Job. 중복 요청 방지용. */
    private var profileFetchJob: Job? = null

    init {
        // 캐시 상태를 지속 구독 — 캐시 갱신 시 헤더에 즉시 반영된다
        viewModelScope.launch(dispatcher) {
            mypageRepository.profileFlow.collect { profile ->
                if (profile != null) {
                    // 캐시 히트 → 즉시 프로필 표시 + 로딩 종료
                    _uiState.update { state ->
                        state.copy(
                            profileImageUrl   = profile.profileImageUrl,
                            profileNickname   = profile.nickname,
                            profileColorIndex = mainTabsProfileColorNameToIndex[profile.profileColor] ?: 0,
                            isProfileLoading  = false
                        )
                    }
                }
            }
        }
        // 서버 최신 정보 조회 — 완료 시 로딩 종료 (캐시 없는 경우 fallback)
        fetchProfileFromServer()
    }

    /** 탭을 전환한다. */
    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    /**
     * 서버에서 최신 프로필을 조회한다.
     *
     * - ON_RESUME 복귀 또는 마이페이지에서 복귀 시 호출된다.
     * - 진행 중인 조회가 있으면 취소하고 새 요청을 시작한다.
     * - 조회 성공 시 Repository가 캐시를 갱신하고 [profileFlow]가 새 값을 방출한다.
     * - [LoginRequired] 및 네트워크 오류는 기존 캐시를 유지한 채 무시한다.
     */
    fun refreshProfile() {
        fetchProfileFromServer()
    }

    private fun fetchProfileFromServer() {
        profileFetchJob?.cancel()
        profileFetchJob = viewModelScope.launch(dispatcher) {
            mypageRepository.getMyProfile()
            // 캐시 갱신은 Repository가 담당하며 profileFlow → uiState 자동 업데이트된다.
            // 캐시 미스(null 방출)로 isProfileLoading이 내려가지 않은 경우를 대비해 여기서 보장한다.
            _uiState.update { it.copy(isProfileLoading = false) }
        }
    }
}
