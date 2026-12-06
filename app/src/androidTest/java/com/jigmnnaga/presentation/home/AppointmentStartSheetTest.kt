package com.jigmnnaga.presentation.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppointmentStartSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(
        onDismiss: () -> Unit = {},
        onCreateAppointment: () -> Unit = {},
        onJoinWithInviteCode: () -> Unit = {}
    ) {
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentStartSheet(
                    onDismiss = onDismiss,
                    onCreateAppointment = onCreateAppointment,
                    onJoinWithInviteCode = onJoinWithInviteCode
                )
            }
        }
    }

    @Test
    fun sheetShowsTitleAndBothOptions() {
        show()

        composeRule.onNodeWithText("약속").assertIsDisplayed()
        composeRule.onNodeWithText("새 약속 만들기").assertIsDisplayed()
        composeRule.onNodeWithText("새로운 약속을 만들어요").assertIsDisplayed()
        composeRule.onNodeWithText("초대 코드로 참여").assertIsDisplayed()
        composeRule.onNodeWithText("초대받은 약속에 참여해요").assertIsDisplayed()
    }

    @Test
    fun createOptionForwardsClick() {
        var created = 0
        var joined = 0
        show(onCreateAppointment = { created++ }, onJoinWithInviteCode = { joined++ })

        composeRule.onNodeWithTag(START_SHEET_CREATE_TAG).performClick()

        assertEquals(1, created)
        assertEquals(0, joined)
    }

    @Test
    fun joinOptionForwardsClick() {
        var created = 0
        var joined = 0
        show(onCreateAppointment = { created++ }, onJoinWithInviteCode = { joined++ })

        composeRule.onNodeWithTag(START_SHEET_JOIN_TAG).performClick()

        assertEquals(0, created)
        assertEquals(1, joined)
    }
}
