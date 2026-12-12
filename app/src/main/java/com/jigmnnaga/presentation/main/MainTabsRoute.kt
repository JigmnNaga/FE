package com.jigmnnaga.presentation.main

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jigmnnaga.di.HomeEntryPoint
import com.jigmnnaga.di.MainTabsEntryPoint
import com.jigmnnaga.presentation.calendar.CalendarContent
import com.jigmnnaga.presentation.home.AppointmentStartSheet
import com.jigmnnaga.presentation.home.HomeScreen
import com.jigmnnaga.presentation.home.HomeViewModel
import com.jigmnnaga.presentation.notification.rememberHasUnreadNotification
import dagger.hilt.android.EntryPointAccessors
import kotlinx.serialization.Serializable

/** 홈·캘린더 공통 쉘 네비게이션 목적지 타입. */
@Serializable
data object MainTabsRoute

/**
 * 홈·캘린더 공통 쉘 Route Composable.
 *
 * - [MainTabsViewModel]: 프로필 조회, 탭 전환 상태 관리
 * - [HomeViewModel]: 홈 데이터 조회 — 쉘 수준에서 생성해 탭 전환 시에도 상태를 유지한다.
 * - [CalendarContent]: 첫 캘린더 탭 진입 시 CalendarViewModel을 지연 생성한다.
 *
 * ON_RESUME 새로고침 흐름:
 * - 앱/화면 복귀 시 [LifecycleEventEffect] ON_RESUME → homeViewModel.refresh()
 * - SCHEDULE → HOME 탭 전환 시 [LaunchedEffect] → homeViewModel.refresh()
 * - 초기 로딩이 완료되기 전에는 두 경우 모두 refresh()를 건너뛴다.
 */
@Composable
fun MainTabsRoute(
    onCreateAppointment: () -> Unit,
    onJoinWithInviteCode: () -> Unit,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    onAppointmentClick: (String) -> Unit,
    onInvitationClick: () -> Unit,
    onLoginRequired: () -> Unit,
    modifier: Modifier = Modifier
) {
    val applicationContext = LocalContext.current.applicationContext

    val tabsViewModel: MainTabsViewModel = viewModel(
        factory = remember(applicationContext) {
            viewModelFactory {
                initializer {
                    val entryPoint = EntryPointAccessors.fromApplication(
                        applicationContext,
                        MainTabsEntryPoint::class.java
                    )
                    MainTabsViewModel(entryPoint.mypageRepository())
                }
            }
        }
    )

    val homeViewModel: HomeViewModel = viewModel(
        factory = remember(applicationContext) {
            viewModelFactory {
                initializer {
                    val entryPoint = EntryPointAccessors.fromApplication(
                        applicationContext,
                        HomeEntryPoint::class.java
                    )
                    HomeViewModel(entryPoint.homeRepository())
                }
            }
        }
    )

    val tabsState by tabsViewModel.uiState.collectAsStateWithLifecycle()
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

    // ON_RESUME 자동 새로고침 — 최초 진입(ON_RESUME #1)은 건너뛰고 이후 화면 복귀 시에만 갱신한다.
    // 최초 진입: ViewModel.init에서 프로필 로드, HomeViewModel에서 초기 데이터 로드가 이미 수행됨.
    var homeInitDone by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (homeInitDone) {
            homeViewModel.refresh()
            tabsViewModel.refreshProfile()
        } else {
            homeInitDone = true
        }
    }

    // SCHEDULE → HOME 탭 복귀 시 새로고침
    LaunchedEffect(tabsState.selectedTab) {
        if (tabsState.selectedTab == MainTab.HOME && homeInitDone) {
            homeViewModel.refresh()
        }
    }

    // 인증 오류 감지 — MainTabsRoute 를 Back Stack 에서 제거하고 로그인 화면으로 이동한다.
    LaunchedEffect(homeState.loginRequired) {
        if (homeState.loginRequired) onLoginRequired()
    }

    // 뒤로 가기: 캘린더 탭이면 홈 탭으로 전환한다.
    BackHandler(enabled = tabsState.selectedTab == MainTab.SCHEDULE) {
        tabsViewModel.selectTab(MainTab.HOME)
    }

    // + 버튼을 누르면 "새 약속 만들기 / 초대 코드로 참여" 선택 시트를 연다.
    var startSheetVisible by rememberSaveable { mutableStateOf(false) }
    if (startSheetVisible) {
        AppointmentStartSheet(
            onDismiss = { startSheetVisible = false },
            onCreateAppointment = {
                startSheetVisible = false
                onCreateAppointment()
            },
            onJoinWithInviteCode = {
                startSheetVisible = false
                onJoinWithInviteCode()
            }
        )
    }

    val hasUnreadNotification = rememberHasUnreadNotification()

    MainTabsScreen(
        state = tabsState,
        hasUnreadNotification = hasUnreadNotification,
        onNotificationClick = onNotificationClick,
        onProfileClick = onProfileClick,
        onHomeClick = { tabsViewModel.selectTab(MainTab.HOME) },
        onAddClick = { startSheetVisible = true },
        onScheduleClick = { tabsViewModel.selectTab(MainTab.SCHEDULE) },
        homeContent = {
            HomeScreen(
                state = homeState,
                onTabSelect = homeViewModel::selectTab,
                onAddClick = { startSheetVisible = true },
                onAppointmentClick = onAppointmentClick,
                onInvitationClick = onInvitationClick,
                onRetry = homeViewModel::refresh,
                isRefreshing = homeState.isRefreshing,
                onRefresh = homeViewModel::refresh
            )
        },
        scheduleContent = {
            CalendarContent(
                onAppointmentClick = onAppointmentClick,
                onLoginRequired = onLoginRequired
            )
        },
        modifier = modifier
    )
}
