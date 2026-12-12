package com.jigmnnaga.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import com.jigmnnaga.core.designsystem.component.BottomNavigationBar
import com.jigmnnaga.core.designsystem.component.BottomNavigationTab
import com.jigmnnaga.core.designsystem.component.MainHeader
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens

/**
 * 홈·캘린더 공통 쉘 Composable.
 *
 * 상태바 여백, [MainHeader], 바디 영역, [BottomNavigationBar]를 고정 배치하고
 * [homeContent] / [scheduleContent] 슬롯으로 각 탭의 콘텐츠를 주입받는다.
 */
@Composable
fun MainTabsScreen(
    state: MainTabsUiState,
    hasUnreadNotification: Boolean,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    onHomeClick: () -> Unit,
    onAddClick: () -> Unit,
    onScheduleClick: () -> Unit,
    homeContent: @Composable () -> Unit,
    scheduleContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
    ) {
        Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))

        MainHeader(
            onNotificationClick = onNotificationClick,
            onProfileClick = onProfileClick,
            profileNickname = state.profileNickname,
            profileImageUrl = state.profileImageUrl,
            profileColorIndex = state.profileColorIndex,
            hasUnreadNotification = hasUnreadNotification,
            isProfileLoading = state.isProfileLoading,
            modifier = Modifier.padding(horizontal = AppDimens.HeaderHorizontalPadding)
        )

        val stateHolder = rememberSaveableStateHolder()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            stateHolder.SaveableStateProvider(key = state.selectedTab) {
                when (state.selectedTab) {
                    MainTab.HOME -> homeContent()
                    MainTab.SCHEDULE -> scheduleContent()
                }
            }
        }

        BottomNavigationBar(
            selectedTab = when (state.selectedTab) {
                MainTab.HOME -> BottomNavigationTab.HOME
                MainTab.SCHEDULE -> BottomNavigationTab.SCHEDULE
            },
            onHomeClick = onHomeClick,
            onAddClick = onAddClick,
            onScheduleClick = onScheduleClick,
            modifier = Modifier.navigationBarsPadding()
        )
    }
}
