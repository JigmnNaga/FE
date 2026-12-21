package com.jigmnnaga

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation.compose.composable
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import com.jigmnnaga.core.navigation.AppNavHost
import com.jigmnnaga.core.navigation.AppNavigationOptions
import com.jigmnnaga.core.navigation.AppNavigator
import com.jigmnnaga.core.navigation.LoginReturnRegistry
import com.jigmnnaga.notification.PushNotificationHelper
import com.jigmnnaga.presentation.appointment.AppointmentInviteDestination
import com.jigmnnaga.presentation.appointment.AppointmentNavigationGraph
import com.jigmnnaga.presentation.appointment.AppointmentRoomDestination
import com.jigmnnaga.presentation.appointment.invite.AppointmentInviteLinkParser
import com.jigmnnaga.presentation.main.MainTabsNavigationGraph
import com.jigmnnaga.presentation.main.MainTabsRoute
import com.jigmnnaga.presentation.mypage.MypageNavigationGraph
import com.jigmnnaga.presentation.mypage.account.LogoutCompleteNavigationGraph
import com.jigmnnaga.presentation.mypage.account.WithdrawalCompleteNavigationGraph
import com.jigmnnaga.presentation.mypage.account.WithdrawalGuideNavigationGraph
import com.jigmnnaga.presentation.mypage.help.HelpSupportNavigationGraph
import com.jigmnnaga.presentation.mypage.location.DefaultLocationNavigationGraph
import com.jigmnnaga.presentation.mypage.notification.NotificationSettingsNavigationGraph
import com.jigmnnaga.presentation.mypage.sharing.LocationSharingSettingsNavigationGraph
import com.jigmnnaga.presentation.notification.NotificationNavigationGraph
import com.jigmnnaga.presentation.common.login.LoginRoute
import com.jigmnnaga.presentation.common.login.terms.PrivacyPolicyRoute
import com.jigmnnaga.presentation.common.login.terms.PrivacyPolicyScreen
import com.jigmnnaga.presentation.common.login.terms.TermsOfServiceRoute
import com.jigmnnaga.presentation.common.login.terms.TermsOfServiceScreen
import com.jigmnnaga.presentation.common.splash.SplashRoute
import com.jigmnnaga.presentation.appointment.AppointmentRoomInitialTab
import com.jigmnnaga.presentation.notification.pushRoomTab

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* 결과 무시 */ }

    /** 초대 링크로 앱이 열렸을 때 꺼낸 초대 코드. 화면 이동을 마치면 비운다. */
    private var pendingInviteCode by mutableStateOf<String?>(null)

    /** 채팅 푸시 알림 클릭으로 앱이 열렸을 때 꺼낸 약속 ID. 화면 이동을 마치면 비운다. */
    private var pendingChatAppointmentId by mutableStateOf<Long?>(null)

    /** 푸시 알림 클릭으로 앱이 열렸을 때 들어갈 약속방 탭. 도착 승인 알림이면 지도·현황 탭이다. */
    private var pendingPushRoomTab = AppointmentRoomInitialTab.CHAT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingInviteCode = extractInviteCode(intent)
        pendingChatAppointmentId = extractChatAppointmentId(intent)
        pendingPushRoomTab = pushRoomTab(intent?.getStringExtra(PushNotificationHelper.EXTRA_TYPE))
        requestNotificationPermissionIfNeeded()
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            JigmnnagaTheme {
                AppNavHost(
                    startDestination = SplashRoute,
                    navigatorEffects = { navigator ->
                        val inviteCode = pendingInviteCode
                        LaunchedEffect(inviteCode) {
                            if (inviteCode != null) {
                                navigator.navigate(AppointmentInviteDestination(inviteCode))
                                pendingInviteCode = null
                            }
                        }
                        val chatAppointmentId = pendingChatAppointmentId
                        LaunchedEffect(chatAppointmentId) {
                            if (chatAppointmentId != null) {
                                navigator.navigate(AppointmentRoomDestination(chatAppointmentId, pendingPushRoomTab))
                                pendingChatAppointmentId = null
                            }
                        }
                    }
                ) { navigator: AppNavigator ->
                    composable<SplashRoute> {
                        SplashRoute(
                            onAuthenticated = {
                                navigator.navigate(
                                    destination = MainTabsRoute,
                                    options = AppNavigationOptions(
                                        popUpTo = SplashRoute,
                                        inclusive = true,
                                        launchSingleTop = true
                                    )
                                )
                            },
                            onUnauthenticated = {
                                navigator.navigate(
                                    destination = LoginRoute,
                                    options = AppNavigationOptions(
                                        popUpTo = SplashRoute,
                                        inclusive = true,
                                        launchSingleTop = true
                                    )
                                )
                            }
                        )
                    }
                    composable<LoginRoute> {
                        LoginRoute(
                            onLoginSuccess = {
                                // 초대 화면처럼 로그인 후 돌아갈 곳이 있으면 그곳으로 복귀한다.
                                val returnAfterLogin = LoginReturnRegistry.consume()
                                if (returnAfterLogin != null) {
                                    navigator.navigateBack()
                                    returnAfterLogin()
                                } else {
                                    navigator.navigate(
                                        destination = MainTabsRoute,
                                        options = AppNavigationOptions(
                                            popUpTo = SplashRoute,
                                            inclusive = true,
                                            launchSingleTop = true
                                        )
                                    )
                                }
                            },
                            onTermsClick = { navigator.navigate(TermsOfServiceRoute) },
                            onPrivacyClick = { navigator.navigate(PrivacyPolicyRoute) }
                        )
                    }
                    composable<TermsOfServiceRoute> {
                        TermsOfServiceScreen(onBackClick = { navigator.navigateBack() })
                    }
                    composable<PrivacyPolicyRoute> {
                        PrivacyPolicyScreen(onBackClick = { navigator.navigateBack() })
                    }
                    AppointmentNavigationGraph.register(this, navigator)
                    MainTabsNavigationGraph.register(this, navigator)
                    NotificationNavigationGraph.register(this, navigator)
                    MypageNavigationGraph.register(this, navigator)
                    WithdrawalGuideNavigationGraph.register(this, navigator)
                    LogoutCompleteNavigationGraph.register(this, navigator)
                    WithdrawalCompleteNavigationGraph.register(this, navigator)
                    HelpSupportNavigationGraph.register(this, navigator)
                    NotificationSettingsNavigationGraph.register(this, navigator)
                    DefaultLocationNavigationGraph.register(this, navigator)
                    LocationSharingSettingsNavigationGraph.register(this, navigator)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractInviteCode(intent)?.let { pendingInviteCode = it }
        extractChatAppointmentId(intent)?.let {
            pendingPushRoomTab = pushRoomTab(intent.getStringExtra(PushNotificationHelper.EXTRA_TYPE))
            pendingChatAppointmentId = it
        }
    }

    private fun extractInviteCode(intent: Intent?): String? =
        intent?.data?.toString()?.let(AppointmentInviteLinkParser::extractInviteCode)

    private fun extractChatAppointmentId(intent: Intent?): Long? =
        intent?.getStringExtra(PushNotificationHelper.EXTRA_APPOINTMENT_ID)?.toLongOrNull()

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
