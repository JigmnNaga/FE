package com.jigmnnaga.presentation.appointment.hostconfirmation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HostAppointmentConfirmationScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun reviewShowsThreeCardsWithStatusAndActionLabels() {
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = HostConfirmationUiState(
                        appointmentTitle = "주말 약속",
                        dateTime = HostConfirmationCard(
                            value = "9월 5일 토요일 · 오후 12:00",
                            candidateCount = 8,
                            votedCount = 2,
                            totalCount = 3
                        ),
                        place = HostConfirmationCard(candidateCount = 2, votedCount = 2, totalCount = 3)
                    ),
                    actions = testActions()
                )
            }
        }
        composeRule.onNodeWithText("주말 약속").assertIsDisplayed()
        composeRule.onNodeWithText("9월 5일 토요일 · 오후 12:00").assertIsDisplayed()
        composeRule.onNodeWithText("후보 8개 · 3명 중 2명 투표").assertIsDisplayed()
        composeRule.onNodeWithText("날짜·시간 변경하기").assertIsDisplayed()
        composeRule.onNodeWithText("후보 2곳 · 3명 중 2명 투표").assertIsDisplayed()
        composeRule.onNodeWithText("장소 확정하기").assertIsDisplayed()
        composeRule.onNodeWithText("세부 장소 확정하기").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun confirmedCardsShowChangeLabelsForPlaceAndDetailLocation() {
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = HostConfirmationUiState(
                        appointmentTitle = "주말 약속",
                        dateTime = HostConfirmationCard(value = "9월 5일 토요일 · 오후 12:00"),
                        place = HostConfirmationCard(value = "강남역"),
                        detailLocation = HostConfirmationCard(value = "강남역 · 스터디카페")
                    ),
                    actions = testActions()
                )
            }
        }
        composeRule.onNodeWithText("장소 변경하기").assertIsDisplayed()
        composeRule.onNodeWithText("강남역 · 스터디카페").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("세부 장소 변경하기").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cardButtonsForwardTheirOwnCallbacks() {
        val clicked = mutableListOf<String>()
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = HostConfirmationUiState(appointmentTitle = "약속"),
                    actions = testActions(
                        onEditDateTime = { clicked += "date" },
                        onEditPlace = { clicked += "place" },
                        onOpenDetailLocation = { clicked += "detail" }
                    )
                )
            }
        }
        composeRule.onNodeWithTag("edit-date-time").performClick()
        composeRule.onNodeWithTag("edit-place").performClick()
        composeRule.onNodeWithTag("open-detail-location").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(listOf("date", "place", "detail"), clicked) }
    }

    @Test
    fun reviewHasNoSaveButton() {
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = HostConfirmationUiState(appointmentTitle = "약속"),
                    actions = testActions()
                )
            }
        }
        composeRule.onNodeWithTag("host-save").assertDoesNotExist()
    }

    private fun allConfirmedState() = HostConfirmationUiState(
        appointmentTitle = "약속",
        dateTime = HostConfirmationCard(value = "9월 5일 토요일 · 오후 12:00"),
        place = HostConfirmationCard(value = "강남역"),
        detailLocation = HostConfirmationCard(value = "강남역 · 스터디카페")
    )

    @Test
    fun finalConfirmButtonIsDisabledUntilAllThreeItemsAreConfirmed() {
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = allConfirmedState().copy(detailLocation = HostConfirmationCard()),
                    actions = testActions()
                )
            }
        }
        composeRule.onNodeWithTag("host-final-confirm").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun finalConfirmButtonIsEnabledAndForwardsClickWhenAllConfirmed() {
        var confirmed = 0
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = allConfirmedState(),
                    actions = testActions(onFinalConfirm = { confirmed++ })
                )
            }
        }
        composeRule.onNodeWithTag("host-final-confirm").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, confirmed) }
    }

    @Test
    fun finalConfirmButtonIsNotShownOnSelectionSteps() {
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = allConfirmedState().copy(step = HostConfirmationStep.PLACE),
                    actions = testActions()
                )
            }
        }
        composeRule.onNodeWithTag("host-final-confirm").assertDoesNotExist()
    }

    @Test
    fun completedScreenShowsMessageAndMovesToRoom() {
        var movedToRoom = 0
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = allConfirmedState().copy(isCompleted = true),
                    actions = testActions(onGoToRoom = { movedToRoom++ })
                )
            }
        }
        composeRule.onNodeWithTag("host-confirmation-completed").assertIsDisplayed()
        composeRule.onNodeWithText("약속이 확정됐어요").assertIsDisplayed()
        composeRule.onNodeWithText("멤버들에게 알림이 전송됐어요").assertIsDisplayed()
        composeRule.onNodeWithTag("host-final-confirm").assertDoesNotExist()
        composeRule.onNodeWithTag("host-confirmation-go-to-room").performClick()
        composeRule.runOnIdle { assertEquals(1, movedToRoom) }
    }

    @Test
    fun timeCellForwardsPositionAndSaveFollowsState() {
        var tapped: Pair<Int, Int>? = null
        var saved = false
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = HostConfirmationUiState(
                        step = HostConfirmationStep.DATE_TIME,
                        appointmentTitle = "약속",
                        heatmap = HostConfirmationHeatmap(
                            monthLabel = "2026년 6월",
                            columns = listOf(HostConfirmationHeatmapColumn("2026-06-15", "15일 (월)")),
                            rows = listOf(
                                HostConfirmationHeatmapRow("13:00", "14:00", listOf(1)),
                                HostConfirmationHeatmapRow("14:00", "15:00", listOf(2))
                            )
                        ),
                        members = listOf(
                            HostConfirmationMember("하나", true),
                            HostConfirmationMember("두리", false)
                        ),
                        timeSelection = HostConfirmationTimeSelection(0, 1),
                        canSave = true
                    ),
                    actions = testActions(onSelectTimeCell = { c, r -> tapped = c to r }, onSave = { saved = true })
                )
            }
        }
        composeRule.onNodeWithTag("schedule-status-card").assertIsDisplayed()
        composeRule.onNodeWithText("선택 완료 · 1명").assertIsDisplayed()
        composeRule.onNodeWithTag("time-cell-0-1").performScrollTo().performClick()
        composeRule.onNodeWithTag("host-save").assertIsEnabled().performClick()
        composeRule.runOnIdle {
            assertEquals(0 to 1, tapped)
            assertEquals(true, saved)
        }
    }

    @Test
    fun confirmedItemShowsChangeButtonInsteadOfSave() {
        var started = false
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = HostConfirmationUiState(
                        step = HostConfirmationStep.PLACE,
                        appointmentTitle = "약속",
                        place = HostConfirmationCard(value = "강남역"),
                        placeChoices = listOf(HostConfirmationChoice("p1", "강남역", selected = true)),
                        isEditing = false
                    ),
                    actions = testActions(onStartEditing = { started = true })
                )
            }
        }
        composeRule.onNodeWithTag("host-save").assertDoesNotExist()
        composeRule.onNodeWithText("변경").assertIsDisplayed()
        composeRule.onNodeWithTag("host-start-editing").performClick()
        composeRule.runOnIdle { assertEquals(true, started) }
    }

    @Test
    fun saveIsDisabledWhenNothingIsSelected() {
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = HostConfirmationUiState(
                        step = HostConfirmationStep.PLACE,
                        appointmentTitle = "약속",
                        placeChoices = listOf(HostConfirmationChoice("p1", "강남역")),
                        canSave = false
                    ),
                    actions = testActions()
                )
            }
        }
        composeRule.onNodeWithTag("host-save").assertIsNotEnabled()
    }

    @Test
    fun placeChoiceShowsVoteBadgeAndForwardsId() {
        var selectedId: String? = null
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = HostConfirmationUiState(
                        step = HostConfirmationStep.PLACE,
                        appointmentTitle = "약속",
                        placeChoices = listOf(
                            HostConfirmationChoice("p1", "강남역", "2호선", voteCount = 2, totalCount = 3),
                            HostConfirmationChoice("p2", "잠실역", "2호선", voteCount = 0, totalCount = 3)
                        )
                    ),
                    actions = testActions(onSelectPlace = { selectedId = it })
                )
            }
        }
        composeRule.onNodeWithText("2/3명").assertIsDisplayed()
        composeRule.onNodeWithText("0/3명").assertIsDisplayed()
        composeRule.onNodeWithTag("place-choice-p2").performClick()
        composeRule.runOnIdle { assertEquals("p2", selectedId) }
    }

    @Test
    fun detailLocationShowsPlaceQuestionAndCanBeDeferredByCaller() {
        var deferred = false
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = HostConfirmationUiState(
                        step = HostConfirmationStep.DETAIL_LOCATION,
                        appointmentTitle = "약속",
                        place = HostConfirmationCard(value = "강남역")
                    ),
                    actions = testActions(onChooseDetailLater = { deferred = true })
                )
            }
        }
        composeRule.onNodeWithText("강남역 · 어디서 만날까요?").assertIsDisplayed()
        composeRule.onNodeWithTag("choose-detail-later").performClick()
        composeRule.runOnIdle { assertEquals(true, deferred) }
    }

    @Test
    fun reviewContentRemainsAvailableAt320DpAndIncreasedFontScales() {
        val fontScale = mutableFloatStateOf(1f)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale.floatValue)) {
                Box(Modifier.width(320.dp).height(850.dp)) {
                    HostAppointmentConfirmationScreen(
                        state = HostConfirmationUiState(
                            appointmentTitle = "매우 긴 약속 이름이 작은 화면에서 줄바꿈되는지 확인하는 예시",
                            dateTime = HostConfirmationCard(
                                value = "2026년 12월 31일 오후 11시 30분부터 다음 날 오전 1시까지",
                                candidateCount = 8,
                                votedCount = 2,
                                totalCount = 3
                            ),
                            place = HostConfirmationCard(
                                value = "매우 긴 장소 이름이 작은 화면에서 잘리지 않고 표시되는지 확인하는 예시 장소"
                            )
                        ),
                        actions = testActions()
                    )
                }
            }
        }
        for (scale in listOf(1f, 1.3f, 1.5f)) {
            composeRule.runOnIdle { fontScale.floatValue = scale }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("edit-date-time").assertIsDisplayed()
            composeRule.onNodeWithTag("edit-place").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("open-detail-location").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun confirmedTimeDefaultsToSelectedCellAndPickerForwardsFiveMinuteValue() {
        var applied: String? = null
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = confirmedTimeState(),
                    actions = testActions(onChangeConfirmedTime = { applied = it })
                )
            }
        }
        composeRule.onNodeWithTag("confirmed-time-value").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("14:00").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmed-time-value").performClick()
        composeRule.onNodeWithTag("confirmed-time-picker").assertIsDisplayed()
        // 휠은 가운데 값 둘레의 다섯 줄만 보이므로, 먼저 10을 눌러 가운데로 옮긴 뒤 15를 누른다.
        composeRule.onNodeWithTag("confirmed-time-minute-10").performClick()
        composeRule.onNodeWithTag("confirmed-time-minute-15").performClick()
        composeRule.onNodeWithTag("confirmed-time-apply").performClick()
        composeRule.onNodeWithTag("confirmed-time-picker").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals("14:15", applied) }
    }

    @Test
    fun confirmedTimeShowsValueFromState() {
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = confirmedTimeState().copy(confirmedTime = "14:15"),
                    actions = testActions()
                )
            }
        }
        composeRule.onNodeWithText("14:15").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("confirmed-time-hint").assertIsDisplayed()
    }

    @Test
    fun confirmedTimePickerCancelKeepsPreviousValue() {
        var applied: String? = null
        composeRule.setContent {
            JigmnnagaTheme {
                HostAppointmentConfirmationScreen(
                    state = confirmedTimeState(),
                    actions = testActions(onChangeConfirmedTime = { applied = it })
                )
            }
        }
        composeRule.onNodeWithTag("confirmed-time-value").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirmed-time-minute-10").performClick()
        composeRule.onNodeWithTag("confirmed-time-cancel").performClick()
        composeRule.onNodeWithTag("confirmed-time-picker").assertDoesNotExist()
        composeRule.onNodeWithText("14:00").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(null, applied) }
    }

    private fun confirmedTimeState() = HostConfirmationUiState(
        step = HostConfirmationStep.DATE_TIME,
        appointmentTitle = "약속",
        heatmap = HostConfirmationHeatmap(
            monthLabel = "2026년 6월",
            columns = listOf(HostConfirmationHeatmapColumn("2026-06-15", "15일 (월)")),
            rows = listOf(
                HostConfirmationHeatmapRow("13:00", "14:00", listOf(1)),
                HostConfirmationHeatmapRow("14:00", "15:00", listOf(2))
            )
        ),
        timeSelection = HostConfirmationTimeSelection(0, 1),
        canSave = true
    )

    private fun testActions(
        onEditDateTime: () -> Unit = {},
        onEditPlace: () -> Unit = {},
        onSelectTimeCell: (Int, Int) -> Unit = { _, _ -> },
        onChangeConfirmedTime: (String) -> Unit = {},
        onStartEditing: () -> Unit = {},
        onSelectPlace: (String) -> Unit = {},
        onOpenDetailLocation: () -> Unit = {},
        onChooseDetailLater: () -> Unit = {},
        onSave: () -> Unit = {},
        onFinalConfirm: () -> Unit = {},
        onGoToRoom: () -> Unit = {}
    ) = HostConfirmationActions(
        onBack = {},
        onEditDateTime = onEditDateTime,
        onEditPlace = onEditPlace,
        onSelectTimeCell = onSelectTimeCell,
        onChangeConfirmedTime = onChangeConfirmedTime,
        onStartEditing = onStartEditing,
        onSelectPlace = onSelectPlace,
        onOpenDetailLocation = onOpenDetailLocation,
        onSelectDetailLocation = {},
        onChooseDetailLater = onChooseDetailLater,
        onSave = onSave,
        onFinalConfirm = onFinalConfirm,
        onGoToRoom = onGoToRoom
    )
}
