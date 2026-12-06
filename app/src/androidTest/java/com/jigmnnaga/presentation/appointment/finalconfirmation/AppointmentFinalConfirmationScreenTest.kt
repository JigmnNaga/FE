package com.jigmnnaga.presentation.appointment.finalconfirmation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppointmentFinalConfirmationScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsAppointmentMembersAndPendingResponse() {
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentFinalConfirmationScreen(state = sampleState(), actions = actions())
            }
        }

        composeRule.onNodeWithText("약속 최종 확인").assertIsDisplayed()
        composeRule.onNodeWithText("일정 확정").assertIsDisplayed()
        composeRule.onNodeWithText("가을 저녁 모임").assertIsDisplayed()
        composeRule.onNodeWithText("9월 4일 (월)").assertIsDisplayed()
        composeRule.onNodeWithText("오후 5:00").assertIsDisplayed()
        composeRule.onNodeWithText("서울역 근처 장소").assertIsDisplayed()
        composeRule.onNodeWithText("1번 출구 앞").assertIsDisplayed()
        composeRule.onNodeWithTag("final-confirmation-members").assertIsDisplayed()
        composeRule.onNodeWithText("태양").assertIsDisplayed()
        composeRule.onNodeWithText("참석할 수 있나요?").assertIsDisplayed()
        composeRule.onNodeWithTag("final-confirmation-my-response").assertIsDisplayed()
        composeRule.onNodeWithText("내 응답 대기").assertIsDisplayed()
        composeRule.onNodeWithText("참석 여부는 사전 응답이며 실제 도착·지각 기록과 별도로 관리돼요.").assertIsDisplayed()
    }

    @Test
    fun showsMyResponseBadgeFromCurrentChoice() {
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentFinalConfirmationScreen(
                    state = sampleState().copy(attendanceChoice = AppointmentAttendanceChoice.ATTENDING),
                    actions = actions()
                )
            }
        }
        composeRule.onNodeWithTag("final-confirmation-my-response").assertIsDisplayed()
        composeRule.onNodeWithText("참석").assertIsDisplayed()
    }

    @Test
    fun showsQuestionScreenUntilResponseIsSaved() {
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentFinalConfirmationScreen(
                    state = sampleState().copy(attendanceChoice = AppointmentAttendanceChoice.ATTENDING, isSubmitting = true),
                    actions = actions()
                )
            }
        }
        composeRule.onNodeWithTag("final-confirmation-completed").assertDoesNotExist()
        composeRule.onNodeWithTag("final-confirmation-attend").assertIsDisplayed()
    }

    @Test
    fun completedScreenShowsAttendingTitleCountsAndGoToRoom() {
        var wentToRoom = 0
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentFinalConfirmationScreen(
                    state = completedState(AppointmentAttendanceChoice.ATTENDING),
                    actions = actions(onGoToRoom = { wentToRoom++ })
                )
            }
        }
        composeRule.onNodeWithTag("final-confirmation-completed").assertIsDisplayed()
        composeRule.onNodeWithText("참석 응답이 완료됐어요!").assertIsDisplayed()
        composeRule.onNodeWithText("다른 참여자들의 응답도 확인해 보세요.").assertIsDisplayed()
        composeRule.onNodeWithText("나의 참석 상태").assertIsDisplayed()
        composeRule.onNodeWithText("방장 제외 총 3명").assertIsDisplayed()
        composeRule.onNodeWithText("참석 2명").assertIsDisplayed()
        composeRule.onNodeWithText("불참 0명").assertIsDisplayed()
        composeRule.onNodeWithText("미응답 1명").assertIsDisplayed()
        composeRule.onNodeWithText("나 (나)").assertIsDisplayed()
        composeRule.onNodeWithTag("final-confirmation-attend").assertDoesNotExist()
        composeRule.onNodeWithTag("final-confirmation-go-to-room").performClick()
        composeRule.runOnIdle { assertEquals(1, wentToRoom) }
    }

    @Test
    fun completedScreenShowsDeclinedTitle() {
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentFinalConfirmationScreen(
                    state = completedState(AppointmentAttendanceChoice.NOT_ATTENDING),
                    actions = actions()
                )
            }
        }
        composeRule.onNodeWithText("불참 응답이 완료됐어요!").assertIsDisplayed()
        composeRule.onNodeWithText("아쉽지만 다음 약속에서 함께해요!").assertIsDisplayed()
    }

    @Test
    fun changeSheetOnlyEnablesConfirmForADifferentChoiceAndReportsIt() {
        val choices = mutableListOf<AppointmentAttendanceChoice>()
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentFinalConfirmationScreen(
                    state = completedState(AppointmentAttendanceChoice.ATTENDING),
                    actions = actions(onRespond = { choices += it })
                )
            }
        }
        composeRule.onNodeWithTag("final-confirmation-change").performClick()
        composeRule.onNodeWithText("참석 응답 변경").assertIsDisplayed()
        composeRule.onNodeWithTag("final-confirmation-change-confirm").assertIsNotEnabled()

        composeRule.onNodeWithTag("final-confirmation-option-not-attending").performClick()
        composeRule.onNodeWithTag("final-confirmation-change-confirm").performClick()
        composeRule.runOnIdle { assertEquals(listOf(AppointmentAttendanceChoice.NOT_ATTENDING), choices) }
        composeRule.onNodeWithText("참석 응답 변경").assertDoesNotExist()
    }

    @Test
    fun changeSheetCloseButtonDismissesWithoutResponding() {
        var responses = 0
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentFinalConfirmationScreen(
                    state = completedState(AppointmentAttendanceChoice.NOT_ATTENDING),
                    actions = actions(onRespond = { responses++ })
                )
            }
        }
        composeRule.onNodeWithTag("final-confirmation-change").performClick()
        composeRule.onNodeWithTag("final-confirmation-change-close").performClick()
        composeRule.onNodeWithText("참석 응답 변경").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(0, responses) }
    }

    @Test
    fun attendAndDeclineButtonsReportTheirChoice() {
        val choices = mutableListOf<AppointmentAttendanceChoice>()
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentFinalConfirmationScreen(
                    state = sampleState(),
                    actions = actions(onRespond = { choices += it })
                )
            }
        }

        composeRule.onNodeWithTag("final-confirmation-attend").performClick()
        composeRule.onNodeWithTag("final-confirmation-decline").performClick()
        composeRule.runOnIdle {
            assertEquals(
                listOf(AppointmentAttendanceChoice.ATTENDING, AppointmentAttendanceChoice.NOT_ATTENDING),
                choices
            )
        }
    }

    @Test
    fun buttonsAreDisabledWhileSubmitting() {
        var responses = 0
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentFinalConfirmationScreen(
                    state = sampleState().copy(isSubmitting = true),
                    actions = actions(onRespond = { responses++ })
                )
            }
        }

        composeRule.onNodeWithTag("final-confirmation-attend").assertIsNotEnabled()
        composeRule.onNodeWithTag("final-confirmation-decline").performClick()
        composeRule.runOnIdle { assertEquals(0, responses) }
    }

    @Test
    fun primaryActionStaysVisibleAt320DpAndFontScales() {
        val fontScale = mutableFloatStateOf(1f)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale.floatValue)) {
                JigmnnagaTheme {
                    Box(Modifier.width(320.dp)) {
                        AppointmentFinalConfirmationScreen(
                            state = sampleState().copy(
                                appointmentTitle = "작은 화면에서 줄바꿈을 확인하는 긴 약속 이름",
                                placeName = "긴 장소 이름과 주소가 좁은 화면에서도 잘리지 않는지 확인합니다"
                            ),
                            actions = actions()
                        )
                    }
                }
            }
        }

        listOf(1f, 1.3f, 1.5f).forEach { scale ->
            composeRule.runOnIdle { fontScale.floatValue = scale }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("final-confirmation-attend").assertIsDisplayed()
            composeRule.onNodeWithTag("final-confirmation-decline").assertIsDisplayed()
        }
    }

    private fun sampleState() = AppointmentFinalConfirmationUiState(
        appointmentTitle = "가을 저녁 모임",
        dateLabel = "9월 4일 (월)",
        timeLabel = "오후 5:00",
        placeName = "서울역 근처 장소",
        detailLocation = "1번 출구 앞",
        members = listOf(
            AppointmentFinalConfirmationMemberUiState("태양", attendance = AppointmentAttendanceChoice.ATTENDING),
            AppointmentFinalConfirmationMemberUiState("하린"),
            AppointmentFinalConfirmationMemberUiState("나", isCurrentUser = true)
        )
    )

    private fun completedState(choice: AppointmentAttendanceChoice) = sampleState().copy(
        members = listOf(
            AppointmentFinalConfirmationMemberUiState(
                "태양",
                attendance = if (choice == AppointmentAttendanceChoice.ATTENDING) AppointmentAttendanceChoice.ATTENDING else null
            ),
            AppointmentFinalConfirmationMemberUiState("하린"),
            AppointmentFinalConfirmationMemberUiState("나", isCurrentUser = true, attendance = choice)
        ),
        attendanceChoice = choice,
        hasSavedResponse = true
    )

    private fun actions(
        onRespond: (AppointmentAttendanceChoice) -> Unit = {},
        onGoToRoom: () -> Unit = {}
    ) = AppointmentFinalConfirmationActions(onBack = {}, onRespond = onRespond, onGoToRoom = onGoToRoom)
}
