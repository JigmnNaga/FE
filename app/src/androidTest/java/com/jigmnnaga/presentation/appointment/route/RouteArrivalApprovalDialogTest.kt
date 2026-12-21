package com.jigmnnaga.presentation.appointment.route

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 도착 승인 팝업(#354, Figma ROU-001-03 04·09). */
@RunWith(AndroidJUnit4::class)
class RouteArrivalApprovalDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val minute = 60_000L
    private val now = 1_797_760_320_000L
    private val request = RouteIncomingArrivalRequest(
        approvalId = 101L,
        requesterId = "2",
        requesterName = "태양",
        requestedAtMillis = now - minute
    )

    private var approved = 0
    private var rejected = 0

    private fun setContent(initial: RouteIncomingArrivalRequest) {
        val state = mutableStateOf(RouteUiState().receiveArrivalRequest(initial))
        composeRule.setContent {
            JigmnnagaTheme {
                state.value.incomingArrivalRequest?.let { current ->
                    RouteArrivalApprovalContent(
                        request = current,
                        nowMillis = now,
                        onSelectTime = { state.value = state.value.selectIncomingArrivalTime(it, now) },
                        onApprove = { approved++ },
                        onReject = { rejected++ }
                    )
                }
            }
        }
    }

    @Test
    fun showsRequesterAndRequestedTime() {
        setContent(request)
        composeRule.onNodeWithText("태양님이 도착했다고 알렸어요").assertExists()
        composeRule.onNodeWithText("실제 도착 시각").assertExists()
        composeRule.onNodeWithText(RouteTime.formatClock(now - minute)).assertExists()
        composeRule.onNodeWithText("요청 10분 전부터 지금까지 고를 수 있어요").assertExists()
    }

    @Test
    fun gpsArrivedRequestShowsTimeCheckTitle() {
        setContent(request.copy(requesterArrived = true))
        composeRule.onNodeWithText("태양님은 이미 도착 처리됐어요").assertExists()
    }

    @Test
    fun choosingATimeFromTheListChangesTheField() {
        setContent(request)
        val earlier = RouteTime.formatClock(now - 5 * minute)
        composeRule.onNodeWithTag("route-arrival-approval-time").performClick()
        composeRule.onNodeWithTag("route-arrival-approval-time-option-$earlier").performClick()
        composeRule.onNodeWithText(earlier).assertExists()
    }

    @Test
    fun approveAndRejectAreReported() {
        setContent(request)
        composeRule.onNodeWithTag("route-arrival-approval-approve").performClick()
        composeRule.onNodeWithTag("route-arrival-approval-reject").performClick()
        composeRule.runOnIdle {
            assertEquals(1, approved)
            assertEquals(1, rejected)
        }
    }
}
