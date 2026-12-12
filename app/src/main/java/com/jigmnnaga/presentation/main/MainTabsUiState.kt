package com.jigmnnaga.presentation.main

enum class MainTab { HOME, SCHEDULE }

data class MainTabsUiState(
    val selectedTab: MainTab = MainTab.HOME,
    val profileImageUrl: String? = null,
    val profileNickname: String? = null,
    val profileColorIndex: Int = 0,
    /** 첫 번째 프로필 데이터(캐시 또는 서버)가 도착하기 전까지 true. */
    val isProfileLoading: Boolean = true
)
