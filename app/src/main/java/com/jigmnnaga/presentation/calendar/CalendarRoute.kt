package com.jigmnnaga.presentation.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jigmnnaga.di.CalendarEntryPoint
import dagger.hilt.android.EntryPointAccessors

/**
 * 캘린더 콘텐츠 Composable.
 *
 * MainTabsScreen 의 scheduleContent 슬롯에 주입된다.
 * [CalendarViewModel]을 지연 생성하여 첫 캘린더 탭 진입 시에만 API를 호출한다.
 *
 * - 월 이동: [CalendarViewModel.goToPrevMonth] / [CalendarViewModel.goToNextMonth]
 * - 날짜 선택: [CalendarViewModel.selectDate] (같은 날짜 재선택 시 해제)
 * - 약속 카드 클릭: [onAppointmentClick] → Navigation으로 약속방 이동
 * - 재시도: [CalendarViewModel.retry]
 * - 인증 오류: [CalendarUiState.loginRequired]가 true 가 되면 [onLoginRequired]를 호출한다.
 */
@Composable
fun CalendarContent(
    onAppointmentClick: (String) -> Unit,
    onLoginRequired: () -> Unit,
    modifier: Modifier = Modifier
) {
    val applicationContext = LocalContext.current.applicationContext
    val viewModel: CalendarViewModel = viewModel(
        factory = remember(applicationContext) {
            viewModelFactory {
                initializer {
                    val entryPoint = EntryPointAccessors.fromApplication(
                        applicationContext,
                        CalendarEntryPoint::class.java
                    )
                    CalendarViewModel(repository = entryPoint.calendarRepository())
                }
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // 인증 오류 감지 — loginRequired 가 true 가 되면 로그인 화면으로 이동한다.
    LaunchedEffect(uiState.loginRequired) {
        if (uiState.loginRequired) {
            onLoginRequired()
        }
    }

    CalendarScreen(
        state = uiState,
        onPrevMonth = viewModel::goToPrevMonth,
        onNextMonth = viewModel::goToNextMonth,
        onDateSelect = viewModel::selectDate,
        onAppointmentClick = onAppointmentClick,
        onRetry = viewModel::retry,
        modifier = modifier
    )
}
