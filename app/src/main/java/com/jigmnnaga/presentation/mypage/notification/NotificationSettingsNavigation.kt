package com.jigmnnaga.presentation.mypage.notification

import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.jigmnnaga.core.navigation.AppNavigationGraph
import com.jigmnnaga.core.navigation.AppNavigationOptions
import com.jigmnnaga.core.navigation.AppNavigator
import com.jigmnnaga.di.NotificationSettingsEntryPoint
import com.jigmnnaga.presentation.common.login.LoginRoute
import com.jigmnnaga.presentation.main.MainTabsRoute
import dagger.hilt.android.EntryPointAccessors

/**
 * 알림 설정 화면의 네비게이션 그래프.
 * MainActivity의 AppNavHost에 등록하고, 마이페이지의 "알림 설정" 항목이 이 목적지로 이동한다.
 */
object NotificationSettingsNavigationGraph : AppNavigationGraph {
    override fun register(builder: NavGraphBuilder, navigator: AppNavigator) {
        builder.composable<NotificationSettingsRoute> {
            val applicationContext = LocalContext.current.applicationContext
            val viewModel: NotificationSettingsViewModel = viewModel(
                factory = remember(applicationContext) {
                    viewModelFactory {
                        initializer {
                            NotificationSettingsViewModel(
                                repository = EntryPointAccessors
                                    .fromApplication(applicationContext, NotificationSettingsEntryPoint::class.java)
                                    .notificationSettingsRepository(),
                            )
                        }
                    }
                },
            )
            NotificationSettingsRoute(
                viewModel = viewModel,
                onBackClick = { navigator.navigateBack() },
                onLoginRequired = {
                    navigator.navigate(
                        destination = LoginRoute,
                        options = AppNavigationOptions(
                            popUpTo = MainTabsRoute,
                            inclusive = true,
                            launchSingleTop = true,
                        ),
                    )
                },
            )
        }
    }
}
