package com.jigmnnaga.presentation.appointment.route

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 도착 시각 수정 바텀시트·승인 대기·승인 팝업(#355, Figma ROU-001-03 10·11·12). */
@RunWith(AndroidJUnit4::class)
class RouteCorrectionSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val minute = 60_000L
    private val dayStart = 1_797_692_400_000L
    private val now = dayStart + 17 * 60 * minute
    private val friendArrival = now - 2 * minute

    private val arrived: RouteUiState = RouteSampleData.arrived.let { state ->
        state.copy(
            members = state.members.map { member ->
                when (member.id) {
                    "1" -> member.copy(arrivedAtMillis = now - 10 * minute)
                    "2" -> member.copy(status = RouteMemberStatus.ARRIVED, arrivedAtMillis = friendArrival)
                    else -> member
                }
            }
        )
    }

    @Test
    fun choosingTargetAndTimeEnablesSubmit() {
        val state = mutableStateOf(arrived.openCorrectionSheet(dayStart, now))
        var submitted = 0
        composeRule.setContent {
            JigmnnagaTheme {
                RouteCorrectionSheetContent(
                    state = state.value,
                    onSelectTarget = { state.value = state.value.selectCorrectionTarget(it) },
                    onSelectTime = { state.value = state.value.selectCorrectionTime(it) },
                    onCancel = {},
                    onSubmit = { submitted++ }
                )
            }
        }
        composeRule.onNodeWithText("도착 시각 수정 요청").assertExists()
        composeRule.onNodeWithTag("route-correction-submit").assertIsNotEnabled()
        composeRule.onNodeWithTag("route-correction-target-3").assertIsNotEnabled()

        composeRule.onNodeWithTag("route-correction-target-2").performClick()
        composeRule.onNodeWithText(RouteTime.formatClock(friendArrival)).assertExists()

        val earlier = RouteTime.formatClock(now - 6 * minute)
        composeRule.onNodeWithTag("route-correction-time").performClick()
        composeRule.onNodeWithTag("route-correction-time-options")
            .performScrollToNode(hasTestTag("route-correction-time-option-$earlier"))
        composeRule.onNodeWithTag("route-correction-time-option-$earlier").performClick()
        composeRule.runOnIdle { assertEquals(now - 6 * minute, state.value.correctionSheet.arrivedAtMillis) }

        composeRule.onNodeWithTag("route-correction-submit").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, submitted) }
    }

    @Test
    fun pendingCorrectionShowsCardAndCancelButton() {
        val requested = arrived.openCorrectionSheet(dayStart, now)
            .selectCorrectionTarget("2")
            .selectCorrectionTime(now - 6 * minute)
            .submitCorrection()
        val state = mutableStateOf(requested)
        composeRule.setContent {
            JigmnnagaTheme {
                RouteScreen(
                    state = state.value,
                    onBackClick = {},
                    onCalendarClick = {},
                    onPlaceClick = {},
                    onMoreClick = {},
                    onChatTabClick = {},
                    onMyCardClick = {},
                    onSelectTransport = {},
                    onToggleOption = {},
                    onStartMoving = {},
                    onToggleMyRoute = {},
                    onArrive = {},
                    onMyLocationClick = {},
                    onCancelCorrectionRequest = { state.value = state.value.clearCorrectionRequest() }
                )
            }
        }
        composeRule.onNodeWithText("나 · 도착 시각 수정 승인 대기").assertExists()
        composeRule.onNodeWithText("수정 승인 대기 중").assertExists()
        composeRule.onNodeWithTag("route-correction-cancel-button").performClick()
        composeRule.onNodeWithTag("route-correction-entry").assertExists()
    }

    @Test
    fun correctionApprovalShowsTimeChangeWithoutPicker() {
        val request = RouteIncomingArrivalRequest(
            approvalId = 201L,
            requesterId = "3",
            requesterName = "하은",
            requestedAtMillis = now,
            selectedArrivedAtMillis = now - 6 * minute,
            correction = RouteIncomingCorrection(
                targetId = "2",
                targetName = "태양",
                previousArrivedAtMillis = friendArrival,
                proposedArrivedAtMillis = now - 6 * minute
            )
        )
        composeRule.setContent {
            JigmnnagaTheme {
                RouteArrivalApprovalContent(
                    request = request,
                    nowMillis = now,
                    onSelectTime = {},
                    onApprove = {},
                    onReject = {}
                )
            }
        }
        composeRule.onNodeWithText("도착 시각 수정 요청이 왔어요").assertExists()
        composeRule.onNodeWithText("하은님이 태양님의 도착 시각을 바꾸자고 했어요. 승인하면 아래 시각으로 바로 바뀌어요.").assertExists()
        composeRule.onNodeWithTag("route-correction-approval-time").assertExists()
        composeRule.onNodeWithTag("route-arrival-approval-time").assertDoesNotExist()
    }
}
