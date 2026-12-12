package com.jigmnnaga.presentation.main

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.jigmnnaga.core.navigation.AppNavigationGraph
import com.jigmnnaga.core.navigation.AppNavigationOptions
import com.jigmnnaga.core.navigation.AppNavigator
import com.jigmnnaga.presentation.appointment.AppointmentCreateDestination
import com.jigmnnaga.presentation.appointment.InviteCodeInputDestination
import com.jigmnnaga.presentation.appointment.toAppointmentRoomDestination
import com.jigmnnaga.presentation.common.login.LoginRoute
import com.jigmnnaga.presentation.mypage.MypageRoute
import com.jigmnnaga.presentation.notification.NotificationDestination

/**
 * 홈·캘린더 공통 쉘 네비게이션 그래프.
 * 기존 [HomeNavigationGraph], [CalendarNavigationGraph] 를 대체한다.
 */
object MainTabsNavigationGraph : AppNavigationGraph {
    override fun register(builder: NavGraphBuilder, navigator: AppNavigator) {
        builder.composable<MainTabsRoute> {
            MainTabsRoute(
                onCreateAppointment = { navigator.navigate(AppointmentCreateDestination) },
                onJoinWithInviteCode = { navigator.navigate(InviteCodeInputDestination) },
                onNotificationClick = { navigator.navigate(NotificationDestination) },
                onProfileClick = { navigator.navigate(MypageRoute) },
                onAppointmentClick = { id ->
                    id.toAppointmentRoomDestination()?.let { navigator.navigate(it) }
                },
                onInvitationClick = { /* TODO: 초대 목록 화면 연결 */ },
                onLoginRequired = {
                    navigator.navigate(
                        destination = LoginRoute,
                        options = AppNavigationOptions(
                            popUpTo = MainTabsRoute,
                            inclusive = true,
                            launchSingleTop = true
                        )
                    )
                }
            )
        }
    }
}
