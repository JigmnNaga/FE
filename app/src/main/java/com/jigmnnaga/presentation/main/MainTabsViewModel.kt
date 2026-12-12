package com.jigmnnaga.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.model.ProfileResult
import com.jigmnnaga.domain.repository.MypageRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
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
 * - 프로필 정보를 한 번만 조회하여 헤더에 공급한다.
 */
class MainTabsViewModel(
    private val mypageRepository: MypageRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainTabsUiState())
    val uiState: StateFlow<MainTabsUiState> = _uiState.asStateFlow()

    init { loadProfile() }

    /** 탭을 전환한다. */
    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    /** 마이페이지 복귀 후 프로필 정보를 갱신할 때 사용한다. */
    fun refreshProfile() { loadProfile() }

    private fun loadProfile() {
        viewModelScope.launch(dispatcher) {
            val result = mypageRepository.getMyProfile()
            if (result is ProfileResult.Success) {
                _uiState.update { state ->
                    state.copy(
                        profileImageUrl = result.profile.profileImageUrl,
                        profileNickname = result.profile.nickname,
                        profileColorIndex = mainTabsProfileColorNameToIndex[result.profile.profileColor] ?: 0
                    )
                }
            }
        }
    }
}
