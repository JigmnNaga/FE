package com.jigmnnaga.presentation.appointment.create

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppointmentCreateScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nameQuickChoiceEnablesNextAndDelegatesNavigation() {
        val state = mutableStateOf(AppointmentCreateUiState())
        var nextCount = 0
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state.value,
                    onStateChange = { state.value = it },
                    onBack = {},
                    onNext = { nextCount++ },
                    onCreate = {},
                    onShare = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-next").assertIsNotEnabled()
        composeRule.onNodeWithTag("appointment-quick-choice-dinner").performClick()
        composeRule.onNodeWithTag("appointment-next").assertIsEnabled().performClick()
        composeRule.runOnIdle {
            assertEquals("저녁 모임", state.value.appointmentName)
            assertEquals(1, nextCount)
        }
    }

    @Test
    fun narrowScreenWithLargeFontScaleKeepsMainControlsVisible() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, 1.5f)) {
                JigmnnagaTheme {
                    Box(Modifier.width(320.dp)) {
                        AppointmentCreateScreen(
                            state = AppointmentCreateUiState(),
                            onStateChange = {},
                            onBack = {},
                            onNext = {},
                            onCreate = {},
                            onShare = { _, _ -> }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("appointment-name-field").assertExists()
        composeRule.onNodeWithTag("appointment-next").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun selectedScheduleDateEnablesNext() {
        val displayedMonth = AppointmentDate.currentMonth()
        val state = mutableStateOf(
            AppointmentCreateUiState(
                step = AppointmentCreateStep.SCHEDULE,
                displayedMonth = displayedMonth
            )
        )
        var nextCount = 0
        var previousCount = 0
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state.value,
                    onStateChange = { state.value = it },
                    onBack = {},
                    onPrevious = { previousCount++ },
                    onNext = { nextCount++ },
                    onCreate = {},
                    onShare = { _, _ -> }
                )
            }
        }

        val today = java.util.Calendar.getInstance()
        composeRule.onNodeWithTag("appointment-schedule-single_day").performClick()
        composeRule.onNodeWithTag(
            "appointment-date-${displayedMonth.year}-${displayedMonth.month}-" +
                "${today.get(java.util.Calendar.DAY_OF_MONTH)}"
        ).performClick()
        composeRule.onNodeWithTag("appointment-next").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, nextCount) }
        composeRule.onNodeWithTag("appointment-previous").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, previousCount) }
    }

    @Test
    fun pastDatesAreDisabledAndCannotBeSelected() {
        val today = java.util.Calendar.getInstance()
        Assume.assumeTrue(today.get(java.util.Calendar.DAY_OF_MONTH) > 1)
        val displayedMonth = AppointmentDate.currentMonth()
        val state = mutableStateOf(
            AppointmentCreateUiState(
                step = AppointmentCreateStep.SCHEDULE,
                displayedMonth = displayedMonth
            )
        )
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state.value,
                    onStateChange = { state.value = it },
                    onBack = {},
                    onPrevious = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-schedule-single_day").performClick()
        val pastTag = "appointment-date-${displayedMonth.year}-${displayedMonth.month}-1"
        composeRule.onNodeWithTag(pastTag).assertIsNotEnabled().performClick()
        composeRule.runOnIdle { assertNull(state.value.selectedStartDate) }
        composeRule.onNodeWithTag("appointment-next").assertIsNotEnabled()
    }

    @Test
    fun previousMonthIsBlockedOnCurrentMonthAndNextMonthStillWorks() {
        val displayedMonth = AppointmentDate.currentMonth()
        val state = mutableStateOf(
            AppointmentCreateUiState(
                step = AppointmentCreateStep.SCHEDULE,
                displayedMonth = displayedMonth
            )
        )
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state.value,
                    onStateChange = { state.value = it },
                    onBack = {},
                    onPrevious = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-schedule-single_day").performClick()
        composeRule.onNodeWithContentDescription("이전 달").assertIsNotEnabled().performClick()
        composeRule.runOnIdle { assertEquals(displayedMonth, state.value.displayedMonth) }

        composeRule.onNodeWithContentDescription("다음 달").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(displayedMonth.shiftedByOneMonth(), state.value.displayedMonth) }
        composeRule.onNodeWithContentDescription("이전 달").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(displayedMonth, state.value.displayedMonth) }
    }

    private fun AppointmentDate.shiftedByOneMonth(): AppointmentDate =
        if (month == 12) AppointmentDate(year + 1, 1, 1) else AppointmentDate(year, month + 1, 1)

    @Test
    fun createCallbackReceivesCompleteUiDraftWithoutServerAssumptions() {
        val date = AppointmentDate.currentMonth()
        val state = AppointmentCreateUiState(
            step = AppointmentCreateStep.RESPONSE_DEADLINE,
            appointmentName = "저녁 모임",
            scheduleType = AppointmentScheduleType.SINGLE_DAY,
            selectedStartDate = date,
            selectedLocations = listOf(AppointmentLocation("강남역", "주소 미연동")),
            deadlineChoice = AppointmentDeadlineChoice.THREE_DAYS
        )
        var createdDraft: AppointmentCreateDraft? = null
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state,
                    onStateChange = {},
                    onBack = {},
                    onNext = {},
                    onCreate = { createdDraft = it },
                    onShare = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-next").assertIsEnabled().performClick()
        composeRule.runOnIdle {
            assertNotNull(createdDraft)
            assertEquals("저녁 모임", createdDraft?.name)
            assertEquals(listOf(AppointmentLocation("강남역", "주소 미연동")), createdDraft?.locations)
        }
    }

    @Test
    fun invalidDirectDateKeepsCreateButtonDisabledAndDoesNotCreateDraft() {
        val state = AppointmentCreateUiState(
            step = AppointmentCreateStep.RESPONSE_DEADLINE,
            appointmentName = "모임",
            scheduleType = AppointmentScheduleType.SINGLE_DAY,
            selectedStartDate = AppointmentDate(2026, 2, 30),
            selectedLocations = listOf(AppointmentLocation("강남역", "주소")),
            deadlineChoice = AppointmentDeadlineChoice.ONE_DAY
        )
        var createCallbackCount = 0
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state,
                    onStateChange = {},
                    onBack = {},
                    onNext = {},
                    onCreate = { createCallbackCount++ },
                    onShare = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-next").assertIsNotEnabled()
        composeRule.runOnIdle {
            assertNull(state.toDraftOrNull())
            assertEquals(0, createCallbackCount)
        }
    }

    @Test
    fun locationPickerAllowsAtMostFiveSelectedCandidates() {
        val candidates = (1..6).map { AppointmentLocation("장소 $it", "주소 $it") }
        val state = mutableStateOf(
            AppointmentCreateUiState(
                step = AppointmentCreateStep.LOCATIONS,
                appointmentName = "모임",
                locationCandidates = candidates
            )
        )
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state.value,
                    onStateChange = { state.value = it },
                    onBack = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { _, _ -> }
                )
            }
        }

        (1..5).forEach { index -> composeRule.onNodeWithText("장소 $index").performClick() }
        composeRule.onNodeWithText("장소 6").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(5, state.value.selectedLocations.size) }
    }

    @Test
    fun customDeadlineSelectionEnablesCreation() {
        val displayedMonth = AppointmentDate.currentMonth()
        val today = java.util.Calendar.getInstance()
        val firstCandidate = (today.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_MONTH, 10) }
        val state = mutableStateOf(
            AppointmentCreateUiState(
                step = AppointmentCreateStep.RESPONSE_DEADLINE,
                appointmentName = "모임",
                scheduleType = AppointmentScheduleType.SINGLE_DAY,
                selectedStartDate = AppointmentDate(
                    firstCandidate.get(java.util.Calendar.YEAR),
                    firstCandidate.get(java.util.Calendar.MONTH) + 1,
                    firstCandidate.get(java.util.Calendar.DAY_OF_MONTH)
                ),
                selectedLocations = listOf(AppointmentLocation("강남역", "주소")),
                displayedMonth = displayedMonth
            )
        )
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state.value,
                    onStateChange = { state.value = it },
                    onBack = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-next").assertIsNotEnabled()
        composeRule.onNodeWithTag("appointment-deadline-custom_date").performClick()
        composeRule.onNodeWithTag(
            "appointment-date-${today.get(java.util.Calendar.YEAR)}-" +
                "${today.get(java.util.Calendar.MONTH) + 1}-${today.get(java.util.Calendar.DAY_OF_MONTH)}"
        ).performClick()
        composeRule.onNodeWithTag("appointment-deadline-sheet-confirm").performClick()
        composeRule.onNodeWithTag("appointment-next").assertIsEnabled()
    }

    @Test
    fun customDeadlineCanBeTodayWhenFirstCandidateIsToday() {
        val today = java.util.Calendar.getInstance()
        val year = today.get(java.util.Calendar.YEAR)
        val month = today.get(java.util.Calendar.MONTH) + 1
        val day = today.get(java.util.Calendar.DAY_OF_MONTH)
        val state = mutableStateOf(
            AppointmentCreateUiState(
                step = AppointmentCreateStep.RESPONSE_DEADLINE,
                appointmentName = "모임",
                scheduleType = AppointmentScheduleType.SINGLE_DAY,
                selectedStartDate = AppointmentDate(year, month, day),
                selectedLocations = listOf(AppointmentLocation("강남역", "주소")),
                displayedMonth = AppointmentDate.currentMonth()
            )
        )
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state.value,
                    onStateChange = { state.value = it },
                    onBack = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-deadline-one_day").assertIsNotEnabled()
        composeRule.onNodeWithTag("appointment-next").assertIsNotEnabled()
        composeRule.onNodeWithTag("appointment-deadline-custom_date").performClick()
        composeRule.onNodeWithTag("appointment-date-$year-$month-$day").performClick()
        composeRule.onNodeWithTag("appointment-deadline-sheet-confirm").performClick()
        composeRule.onNodeWithTag("appointment-next").assertIsEnabled()
    }

    @Test
    fun inviteActionsDelegateOnlyTheProvidedInviteLink() {
        val inviteLink = "https://example.invalid/invite-preview"
        val state = AppointmentCreateUiState(
            step = AppointmentCreateStep.INVITATION,
            appointmentName = "저녁 모임",
            inviteLink = inviteLink
        )
        val actions = mutableListOf<Pair<AppointmentShareAction, String>>()
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state,
                    onStateChange = {},
                    onBack = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { action, link -> actions += action to link }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-link-share-button").performClick()
        composeRule.onNodeWithTag("appointment-share-sheet-copy").performClick()
        composeRule.onNodeWithTag("appointment-link-share-button").performClick()
        composeRule.onNodeWithTag("appointment-share-sheet-kakao").performClick()
        composeRule.runOnIdle {
            assertEquals(
                listOf(
                    AppointmentShareAction.COPY_LINK to inviteLink,
                    AppointmentShareAction.KAKAO_TALK to inviteLink
                ),
                actions
            )
        }
    }

    @Test
    fun invitationShowsInviteCodeAndCopyButtonDelegatesTheCode() {
        val state = AppointmentCreateUiState(
            step = AppointmentCreateStep.INVITATION,
            appointmentName = "저녁 모임",
            inviteLink = "https://example.invalid/invite",
            inviteCode = "A7K2Q9ZZ"
        )
        val actions = mutableListOf<Pair<AppointmentShareAction, String>>()
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state,
                    onStateChange = {},
                    onBack = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { action, text -> actions += action to text }
                )
            }
        }

        composeRule.onNodeWithText("약속방이 만들어졌어요!").assertIsDisplayed()
        composeRule.onNodeWithText("초대 코드").assertIsDisplayed()
        composeRule.onNodeWithText("A7K2Q9ZZ").assertIsDisplayed()
        composeRule.onNodeWithText("초대 링크 공유").assertIsDisplayed()
        composeRule.onNodeWithText("약속방에서도 초대 링크를 다시 공유할 수 있어요.").assertIsDisplayed()
        composeRule.onNodeWithTag("appointment-code-copy-button").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(AppointmentShareAction.COPY_CODE to "A7K2Q9ZZ"), actions)
        }
    }

    @Test
    fun codeCopyIsDisabledUntilTheServerSuppliesAnInviteCode() {
        val state = AppointmentCreateUiState(
            step = AppointmentCreateStep.INVITATION,
            inviteLink = "https://example.invalid/invite"
        )
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state,
                    onStateChange = {},
                    onBack = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-code-copy-button").assertIsNotEnabled()
        composeRule.onNodeWithText("초대 코드를 준비하고 있어요").assertIsDisplayed()
    }

    @Test
    fun existingInviteLinkCanBeSharedAgainForReinviting() {
        val inviteLink = "https://example.invalid/issued-link"
        val state = AppointmentCreateUiState(
            step = AppointmentCreateStep.INVITATION,
            inviteLink = inviteLink
        )
        val sharedLinks = mutableListOf<String>()
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state,
                    onStateChange = {},
                    onBack = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { _, link -> sharedLinks += link }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-link-share-button").performClick()
        composeRule.onNodeWithTag("appointment-share-sheet-kakao").performClick()
        composeRule.onNodeWithTag("appointment-link-share-button").performClick()
        composeRule.onNodeWithTag("appointment-share-sheet-kakao").performClick()
        composeRule.runOnIdle { assertEquals(listOf(inviteLink, inviteLink), sharedLinks) }
    }

    @Test
    fun enterRoomButtonOpensTheCreatedAppointment() {
        val state = AppointmentCreateUiState(
            step = AppointmentCreateStep.INVITATION,
            appointmentName = "저녁 모임",
            inviteLink = "https://example.invalid/invite",
            createdAppointmentId = 42L
        )
        val entered = mutableListOf<Long>()
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state,
                    onStateChange = {},
                    onBack = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { _, _ -> },
                    onEnterRoom = { entered += it }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-enter-room").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(listOf(42L), entered) }
    }

    @Test
    fun enterRoomButtonIsDisabledWithoutACreatedAppointmentId() {
        val state = AppointmentCreateUiState(
            step = AppointmentCreateStep.INVITATION,
            inviteLink = "https://example.invalid/invite"
        )
        val entered = mutableListOf<Long>()
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state,
                    onStateChange = {},
                    onBack = {},
                    onNext = {},
                    onCreate = {},
                    onShare = { _, _ -> },
                    onEnterRoom = { entered += it }
                )
            }
        }

        composeRule.onNodeWithTag("appointment-enter-room").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(emptyList<Long>(), entered) }
    }

    private fun setExitContent(
        initial: AppointmentCreateUiState,
        onBack: () -> Unit,
        onPrevious: () -> Unit = {}
    ) {
        val state = mutableStateOf(initial)
        composeRule.setContent {
            JigmnnagaTheme {
                AppointmentCreateScreen(
                    state = state.value,
                    onStateChange = { state.value = it },
                    onBack = onBack,
                    onPrevious = onPrevious,
                    onNext = {},
                    onCreate = {},
                    onShare = { _, _ -> }
                )
            }
        }
    }

    @Test
    fun backWithoutInputGoesHomeImmediately() {
        var backCount = 0
        setExitContent(AppointmentCreateUiState(), onBack = { backCount++ })

        composeRule.onNodeWithContentDescription("뒤로가기").performClick()
        composeRule.runOnIdle { assertEquals(1, backCount) }
        composeRule.onNodeWithTag("appointment-exit-dialog").assertDoesNotExist()
    }

    @Test
    fun backWithInputShowsDialogAndKeepWritingStaysOnScreen() {
        var backCount = 0
        setExitContent(
            AppointmentCreateUiState(step = AppointmentCreateStep.SCHEDULE, appointmentName = "저녁 모임"),
            onBack = { backCount++ }
        )

        composeRule.onNodeWithContentDescription("뒤로가기").performClick()
        composeRule.onNodeWithTag("appointment-exit-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("appointment-exit-dialog-cancel").performClick()
        composeRule.onNodeWithTag("appointment-exit-dialog").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(0, backCount) }
    }

    @Test
    fun exitConfirmGoesHomeAndPreviousButtonOnlyMovesStep() {
        var backCount = 0
        var previousCount = 0
        setExitContent(
            AppointmentCreateUiState(step = AppointmentCreateStep.SCHEDULE, appointmentName = "저녁 모임"),
            onBack = { backCount++ },
            onPrevious = { previousCount++ }
        )

        composeRule.onNodeWithTag("appointment-previous").performClick()
        composeRule.runOnIdle {
            assertEquals(1, previousCount)
            assertEquals(0, backCount)
        }
        composeRule.onNodeWithContentDescription("뒤로가기").performClick()
        composeRule.onNodeWithTag("appointment-exit-dialog-confirm").performClick()
        composeRule.runOnIdle { assertEquals(1, backCount) }
    }
}
