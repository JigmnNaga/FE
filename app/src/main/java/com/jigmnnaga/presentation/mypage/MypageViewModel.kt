package com.jigmnnaga.presentation.mypage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.model.ProfileResult
import com.jigmnnaga.domain.model.StatsResult
import com.jigmnnaga.domain.repository.MypageRepository
import com.jigmnnaga.presentation.common.error.ErrorType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val mypageProfileColorNameToIndex = mapOf(
    "OLIVE" to 0,
    "SAGE" to 1,
    "LIME" to 2,
    "YELLOW" to 3,
    "PEACH" to 4,
    "MAUVE" to 5,
    "LAVENDER" to 6
)

class MypageViewModel(
    private val repository: MypageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MypageUiState())
    val uiState: StateFlow<MypageUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        loadProfile()
        loadStats()
    }

    private fun loadProfile() {
        _uiState.update { it.copy(isProfileLoading = true, profileError = null) }
        viewModelScope.launch {
            when (val result = repository.getMyProfile()) {
                is ProfileResult.Success -> {
                    val profile = result.profile
                    val colorIndex = mypageProfileColorNameToIndex[profile.profileColor] ?: 0
                    _uiState.update {
                        it.copy(
                            isProfileLoading = false,
                            nickname = profile.nickname,
                            email = profile.email ?: "",
                            profileImageUrl = profile.profileImageUrl,
                            profileInitial = profile.nickname.firstOrNull()?.toString(),
                            profileColorIndex = colorIndex,
                            profileError = null,
                            loginRequired = false
                        )
                    }
                }
                ProfileResult.LoginRequired -> {
                    _uiState.update {
                        it.copy(isProfileLoading = false, loginRequired = true)
                    }
                }
                is ProfileResult.Failure -> {
                    val errorType = if (result.isNetworkError) ErrorType.Network else ErrorType.Service
                    _uiState.update {
                        it.copy(isProfileLoading = false, profileError = errorType)
                    }
                }
            }
        }
    }

    fun retryStats() {
        if (_uiState.value.isStatsLoading) return
        loadStats()
    }

    private fun loadStats() {
        _uiState.update { it.copy(isStatsLoading = true, statsError = null) }
        viewModelScope.launch {
            when (val result = repository.getMyStats()) {
                is StatsResult.Success -> {
                    val stats = result.stats
                    _uiState.update {
                        it.copy(
                            isStatsLoading = false,
                            totalAppointments = stats.totalCount,
                            onTimeCount = stats.onTimeCount,
                            lateCount = stats.lateCount,
                            noShowCount = stats.noShowCount,
                            onTimeRate = stats.onTimeRate,
                            statsError = null
                        )
                    }
                }
                StatsResult.LoginRequired -> {
                    _uiState.update {
                        it.copy(isStatsLoading = false, loginRequired = true)
                    }
                }
                is StatsResult.Failure -> {
                    val errorType = if (result.isNetworkError) ErrorType.Network else ErrorType.Service
                    _uiState.update {
                        it.copy(isStatsLoading = false, statsError = errorType)
                    }
                }
            }
        }
    }
}
