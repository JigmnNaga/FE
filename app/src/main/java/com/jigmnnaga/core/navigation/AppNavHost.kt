package com.jigmnnaga.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController

/**
 * Hosts destinations registered by feature navigation modules.
 *
 * The start destination and route types are supplied by the app/feature layer so this foundation
 * does not choose an authentication flow or product route policy. Destinations should pass
 * [AppNavigator] callbacks to screen composables instead of exposing a [NavHostController] there.
 *
 * 이동 정책
 * - 시스템 UI: MainActivity가 edge-to-edge를 켠다. 이 호스트는 Scaffold나 inset을 입히지 않으며,
 *   상태바·내비게이션 바·키보드(IME) inset은 각 화면(부모 Screen)이 처리한다. BottomNavigationBar 같은
 *   공통 컴포넌트는 자기 영역만 담당한다.
 * - 약속방: 목적지는 약속 ID만 인자로 받는다. 방장/참여자 화면은 약속 상세 조회의 내 역할(myRole)로
 *   화면 안에서 결정하고, 역할을 Route 인자로 넘기지 않는다(역할이 바뀌어도 오래된 값이 남지 않도록).
 * - 초대 링크: 링크에서 꺼낸 초대 코드를 초대 수락 목적지의 인자로 전달한다. 링크 형식과 앱 진입
 *   설정은 초대 수락 기능(#49)에서 확정한다.
 * - 로그인이 필요한 목적지: 로그인 후 원래 가려던 목적지로 돌아온다. 복귀 연결은 #49와 카카오 로그인
 *   기능(#24)에서 구현한다.
 */
@Composable
fun AppNavHost(
    startDestination: Any,
    modifier: Modifier = Modifier,
    navigatorEffects: @Composable (AppNavigator) -> Unit = {},
    destinations: NavGraphBuilder.(AppNavigator) -> Unit
) {
    val navController = rememberNavController()
    val navigator = remember(navController) { AppNavigator(navController) }
    // 앱 밖에서 들어온 링크처럼 화면 밖의 이벤트로 이동해야 할 때 쓴다.
    navigatorEffects(navigator)

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = { forwardEnter },
        exitTransition = { forwardExit },
        popEnterTransition = { backEnter },
        popExitTransition = { backExit }
    ) {
        destinations(navigator)
    }
}

// 화면 이동 효과. 앱 전체가 같은 효과를 쓴다. 새 화면은 오른쪽에서 조금만 밀려 들어오며 나타나고,
// 이전 화면은 왼쪽으로 조금 밀리며 사라진다. 뒤로 가면 반대로 움직인다. 저사양 기기에서도 가볍도록
// 화면 너비의 일부만 움직이고 시간을 짧게 둔다.
private const val TransitionMillis = 300
private const val FadeMillis = 220
private val transitionEasing = FastOutSlowInEasing

private val forwardEnter: EnterTransition =
    slideInHorizontally(tween(TransitionMillis, easing = transitionEasing)) { it / 4 } +
        fadeIn(tween(TransitionMillis, easing = transitionEasing))

private val forwardExit: ExitTransition =
    slideOutHorizontally(tween(TransitionMillis, easing = transitionEasing)) { -it / 8 } +
        fadeOut(tween(FadeMillis, easing = transitionEasing))

private val backEnter: EnterTransition =
    slideInHorizontally(tween(TransitionMillis, easing = transitionEasing)) { -it / 8 } +
        fadeIn(tween(TransitionMillis, easing = transitionEasing))

private val backExit: ExitTransition =
    slideOutHorizontally(tween(TransitionMillis, easing = transitionEasing)) { it / 4 } +
        fadeOut(tween(FadeMillis, easing = transitionEasing))

/**
 * A feature-owned destination graph. Feature modules keep their serializable route types and
 * destinations local, then register them with the shared host without receiving a NavController.
 */
fun interface AppNavigationGraph {
    fun register(builder: NavGraphBuilder, navigator: AppNavigator)
}

/** Hosts independently owned feature graphs under one app-level start destination. */
@Composable
fun AppNavHost(
    startDestination: Any,
    graphs: List<AppNavigationGraph>,
    modifier: Modifier = Modifier
) {
    AppNavHost(startDestination = startDestination, modifier = modifier) { navigator ->
        graphs.forEach { graph -> graph.register(this, navigator) }
    }
}

/** Options for common back-stack behavior; route values remain owned by their feature. */
data class AppNavigationOptions(
    val popUpTo: Any? = null,
    val inclusive: Boolean = false,
    val saveState: Boolean = false,
    val launchSingleTop: Boolean = false,
    val restoreState: Boolean = false
)

/** Navigation actions that feature screens can receive as callbacks. */
class AppNavigator internal constructor(
    private val navController: NavHostController
) {
    /**
     * Navigate to a string route or a type-safe serializable route supported by Navigation Compose.
     */
    fun navigate(destination: Any) {
        navController.navigate(destination)
    }

    /**
     * Navigates with explicit back-stack options. A feature passes its own serializable route
     * object; this shared layer does not define product identifiers or argument types.
     */
    fun navigate(destination: Any, options: AppNavigationOptions) {
        navController.navigate(destination) {
            options.popUpTo?.let { target ->
                popUpTo(target) {
                    inclusive = options.inclusive
                    saveState = options.saveState
                }
            }
            launchSingleTop = options.launchSingleTop
            restoreState = options.restoreState
        }
    }

    /** Avoids adding another copy of the same destination on top of the back stack. */
    fun navigateSingleTop(destination: Any, restoreState: Boolean = false) {
        navigate(
            destination = destination,
            options = AppNavigationOptions(
                launchSingleTop = true,
                restoreState = restoreState
            )
        )
    }

    /** Returns whether a previous destination was available and popped. */
    fun navigateBack(): Boolean = navController.popBackStack()

    /** Pops destinations until [destination], optionally removing it and saving its state. */
    fun navigateBackTo(
        destination: Any,
        inclusive: Boolean = false,
        saveState: Boolean = false
    ): Boolean = navController.popBackStack(destination, inclusive, saveState)
}