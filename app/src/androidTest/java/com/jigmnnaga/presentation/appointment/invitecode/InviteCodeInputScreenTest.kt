package com.jigmnnaga.presentation.appointment.invitecode

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InviteCodeInputScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(
        state: InviteCodeInputUiState,
        onBack: () -> Unit = {},
        onCodeChange: (String) -> Unit = {},
        onSubmit: () -> Unit = {}
    ) {
        composeRule.setContent {
            JigmnnagaTheme {
                InviteCodeInputScreen(state, InviteCodeInputActions(onBack, onCodeChange, onSubmit))
            }
        }
    }

    @Test
    fun initialStateShowsGuideAndDisabledSubmit() {
        show(InviteCodeInputUiState())

        composeRule.onNodeWithText("초대 코드 입력").assertIsDisplayed()
        composeRule.onNodeWithText("초대 코드를 입력해 주세요").assertIsDisplayed()
        composeRule.onNodeWithTag("invite-code-field").assertIsDisplayed()
        composeRule.onNodeWithTag("invite-code-submit").assertIsNotEnabled()
    }

    @Test
    fun filledStateEnablesSubmitAndForwardsTap() {
        var submitted = 0
        show(InviteCodeInputUiState(code = "A7K2Q9ZZ"), onSubmit = { submitted++ })

        composeRule.onNodeWithTag("invite-code-submit").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, submitted) }
    }

    @Test
    fun typingForwardsTextToViewModel() {
        val inputs = mutableListOf<String>()
        show(InviteCodeInputUiState(), onCodeChange = { inputs += it })

        composeRule.onNodeWithTag("invite-code-field").performTextInput("a7k2")
        composeRule.runOnIdle { assertEquals(listOf("a7k2"), inputs) }
    }

    @Test
    fun invalidCodeShowsInlineError() {
        show(InviteCodeInputUiState(code = "A7K2Q9ZZ", error = InviteCodeInputError.INVALID))

        composeRule.onNodeWithTag("invite-code-error").assertIsDisplayed()
        composeRule.onNodeWithText("유효하지 않은 초대 코드예요. 코드를 다시 확인해 주세요.").assertIsDisplayed()
    }

    @Test
    fun expiredNetworkAndFailedErrorsShowTheirOwnMessage() {
        val error = androidx.compose.runtime.mutableStateOf<InviteCodeInputError?>(InviteCodeInputError.EXPIRED)
        composeRule.setContent {
            JigmnnagaTheme {
                InviteCodeInputScreen(
                    InviteCodeInputUiState(code = "A7K2Q9ZZ", error = error.value),
                    InviteCodeInputActions({}, {}, {})
                )
            }
        }
        composeRule.onNodeWithText("만료된 초대 코드예요. 초대한 친구에게 새 코드를 요청해 주세요.").assertIsDisplayed()

        composeRule.runOnIdle { error.value = InviteCodeInputError.NETWORK }
        composeRule.onNodeWithText("네트워크 연결을 확인해 주세요.").assertIsDisplayed()

        composeRule.runOnIdle { error.value = InviteCodeInputError.FAILED }
        composeRule.onNodeWithText("초대 코드를 확인하지 못했어요. 잠시 후 다시 시도해 주세요.").assertIsDisplayed()
    }

    @Test
    fun submittingDisablesSubmit() {
        show(InviteCodeInputUiState(code = "A7K2Q9ZZ", isSubmitting = true))
        composeRule.onNodeWithTag("invite-code-submit").assertIsNotEnabled()
    }

    @Test
    fun submitStaysVisibleAt320DpAndLargeFont() {
        val fontScale = mutableFloatStateOf(1f)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale.floatValue)) {
                JigmnnagaTheme {
                    Box(Modifier.width(320.dp)) {
                        InviteCodeInputScreen(
                            InviteCodeInputUiState(code = "A7K2Q9ZZ", error = InviteCodeInputError.EXPIRED),
                            InviteCodeInputActions({}, {}, {})
                        )
                    }
                }
            }
        }

        listOf(1f, 1.3f, 1.5f).forEach { scale ->
            composeRule.runOnIdle { fontScale.floatValue = scale }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("invite-code-submit").assertIsDisplayed()
            composeRule.onNodeWithTag("invite-code-error").assertIsDisplayed()
        }
    }
}
