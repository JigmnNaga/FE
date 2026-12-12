package com.jigmnnaga.presentation.main

enum class MainTab { HOME, SCHEDULE }

data class MainTabsUiState(
    val selectedTab: MainTab = MainTab.HOME,
    val profileImageUrl: String? = null,
    val profileNickname: String? = null,
    val profileColorIndex: Int = 0
)
