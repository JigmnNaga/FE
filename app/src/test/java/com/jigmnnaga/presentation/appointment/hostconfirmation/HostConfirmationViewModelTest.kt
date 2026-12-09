package com.jigmnnaga.presentation.appointment.hostconfirmation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HostConfirmationViewModelTest {

    private fun state(
        placeValue: String? = null,
        detailValue: String? = null
    ) = HostConfirmationUiState(
        appointmentTitle = "저녁 약속",
        place = HostConfirmationCard(value = placeValue),
        detailLocation = HostConfirmationCard(value = detailValue),
        heatmap = HostConfirmationHeatmap(
            monthLabel = "2026년 11월",
            columns = listOf(
                HostConfirmationHeatmapColumn("2026-11-20", "20일 (금)"),
                HostConfirmationHeatmapColumn("2026-11-21", "21일 (토)")
            ),
            rows = listOf(
                HostConfirmationHeatmapRow("19:00", "20:00", listOf(1, 2)),
                HostConfirmationHeatmapRow("20:00", "21:00", listOf(3, 0)),
                HostConfirmationHeatmapRow("21:00", "22:00", listOf(0, 1))
            )
        ),
        placeChoices = listOf(
            HostConfirmationChoice(id = "p1", title = "강남역", supportingText = "2번 출구"),
            HostConfirmationChoice(id = "p2", title = "홍대입구")
        ),
        detailLocationChoices = listOf(
            HostConfirmationChoice(id = "d1", title = "1층 입구")
        )
    )

    @Test
    fun `세 항목이 모두 확정돼야 최종 확정을 누를 수 있다`() {
        val partial = HostConfirmationViewModel(state(placeValue = "강남역")).uiState.value
        assertFalse(partial.canFinalConfirm)

        val all = HostConfirmationViewModel(
            state(placeValue = "강남역", detailValue = "스터디카페").copy(
                dateTime = HostConfirmationCard(value = "9월 5일 · 오후 12:00")
            )
        ).uiState.value
        assertTrue(all.canFinalConfirm)
    }

    @Test
    fun `최종 확정 API 연결 전에는 세 항목이 확정돼도 완료 화면으로 가지 않고 안내만 띄운다`() {
        val vm = HostConfirmationViewModel(
            state(placeValue = "강남역", detailValue = "스터디카페").copy(
                dateTime = HostConfirmationCard(value = "9월 5일 · 오후 12:00")
            )
        )

        vm.onFinalConfirm()

        assertFalse(vm.uiState.value.isCompleted)
        assertEquals(HostConfirmationNotice.CONFIRM_API_NOT_CONNECTED, vm.notice.value)
    }

    @Test
    fun `항목이 하나라도 미확정이면 최종 확정을 눌러도 아무 일도 없다`() {
        val vm = HostConfirmationViewModel(state(placeValue = "강남역"))

        vm.onFinalConfirm()

        assertFalse(vm.uiState.value.isCompleted)
        assertNull(vm.notice.value)
    }

    @Test
    fun `초기 상태는 요약 단계이고 저장할 수 없다`() {
        val ui = HostConfirmationViewModel(state()).uiState.value

        assertEquals(HostConfirmationStep.REVIEW, ui.step)
        assertFalse(ui.canSave)
    }

    @Test
    fun `날짜 시간 변경을 누르면 선택 단계로 가고 후보를 골라도 저장 전에는 요약으로 돌아가지 않는다`() {
        val vm = HostConfirmationViewModel(state())

        vm.onEditDateTime()
        assertEquals(HostConfirmationStep.DATE_TIME, vm.uiState.value.step)
        assertFalse(vm.uiState.value.canSave)

        vm.onSelectTimeCell(1, 0)
        val ui = vm.uiState.value
        assertEquals(HostConfirmationStep.DATE_TIME, ui.step)
        assertEquals(HostConfirmationTimeSelection(1, 0), ui.timeSelection)
        assertTrue(ui.canSave)
    }

    private fun selectionAfter(vararg taps: Pair<Int, Int>): HostConfirmationTimeSelection? {
        val vm = HostConfirmationViewModel(state())
        vm.onEditDateTime()
        taps.forEach { (column, row) -> vm.onSelectTimeCell(column, row) }
        return vm.uiState.value.timeSelection
    }

    @Test
    fun `다른 칸을 누르면 그 칸 하나로 바뀌고 같은 칸을 다시 누르면 해제된다`() {
        assertEquals(HostConfirmationTimeSelection(0, 1), selectionAfter(0 to 0, 0 to 1))
        assertEquals(HostConfirmationTimeSelection(1, 1), selectionAfter(0 to 0, 0 to 1, 1 to 1))
        assertEquals(HostConfirmationTimeSelection(0, 2), selectionAfter(0 to 0, 0 to 2))
        assertEquals(null, selectionAfter(0 to 0, 0 to 0))
    }

    @Test
    fun `선택을 해제하면 저장할 수 없다`() {
        val vm = HostConfirmationViewModel(state())
        vm.onEditDateTime()
        vm.onSelectTimeCell(0, 0)
        vm.onSelectTimeCell(0, 0)
        assertFalse(vm.uiState.value.canSave)
    }

    @Test
    fun `장소를 고르면 저장 버튼이 활성화된다`() {
        val vm = HostConfirmationViewModel(state())

        vm.onEditPlace()
        assertFalse(vm.uiState.value.canSave)
        vm.onSelectPlace("p1")

        val ui = vm.uiState.value
        assertEquals(HostConfirmationStep.PLACE, ui.step)
        assertTrue(ui.canSave)
    }

    @Test
    fun `없는 후보를 고르면 상태가 바뀌지 않는다`() {
        val vm = HostConfirmationViewModel(state())
        val before = vm.uiState.value

        vm.onSelectTimeCell(9, 9)
        vm.onSelectPlace("none")
        vm.onSelectDetailLocation("none")

        assertEquals(before, vm.uiState.value)
    }

    @Test
    fun `장소가 확정되지 않았으면 세부 장소 화면으로 가지 않고 안내를 띄운다`() {
        val vm = HostConfirmationViewModel(state())

        vm.onOpenDetailLocation()

        assertEquals(HostConfirmationStep.REVIEW, vm.uiState.value.step)
        assertEquals(HostConfirmationNotice.PLACE_REQUIRED, vm.notice.value)

        vm.clearNotice()
        assertNull(vm.notice.value)
    }

    @Test
    fun `장소가 확정돼 있으면 세부 장소 화면으로 가고 나중에 선택하면 요약으로 돌아온다`() {
        val vm = HostConfirmationViewModel(
            state(placeValue = "강남역"),
            presetLocationId = 1L,
            candidateLocations = listOf(
                com.jigmnnaga.domain.model.AppointmentLocation(
                    locationId = 1L,
                    placeName = "강남역",
                    address = null,
                    lineNames = null,
                    latitude = null,
                    longitude = null
                )
            )
        )

        vm.onOpenDetailLocation()
        assertEquals(HostConfirmationStep.DETAIL_LOCATION, vm.uiState.value.step)
        assertNull(vm.notice.value)

        vm.onChooseDetailLater()
        val ui = vm.uiState.value
        assertEquals(HostConfirmationStep.REVIEW, ui.step)
        assertTrue(ui.detailLocationChoices.none { it.selected })
    }

    @Test
    fun `뒤로 가기는 선택 단계에서만 요약 단계로 돌아가고 요약 단계에서는 false를 준다`() {
        val vm = HostConfirmationViewModel(state())

        vm.onEditPlace()
        assertTrue(vm.onBack())
        assertEquals(HostConfirmationStep.REVIEW, vm.uiState.value.step)

        assertFalse(vm.onBack())
    }

    @Test
    fun `서버 저장소가 없으면 저장을 눌러도 서버로 보내지 않고 안내만 띄우며 선택은 유지된다`() {
        val vm = HostConfirmationViewModel(state())
        vm.onEditDateTime()
        vm.onSelectTimeCell(0, 0)

        vm.onSave()

        assertEquals(HostConfirmationNotice.CONFIRM_API_NOT_CONNECTED, vm.notice.value)
        val ui = vm.uiState.value
        assertEquals(HostConfirmationStep.DATE_TIME, ui.step)
        assertEquals(HostConfirmationTimeSelection(0, 0), ui.timeSelection)
    }

    @Test
    fun `고른 값이 없으면 저장해도 안내가 뜨지 않는다`() {
        val vm = HostConfirmationViewModel(state())
        vm.onEditPlace()

        vm.onSave()

        assertNull(vm.notice.value)
    }

    @Test
    fun `방장이 아니면 선택해도 저장할 수 없다`() {
        val vm = HostConfirmationViewModel(state(), isHost = false)
        vm.onEditPlace()
        vm.onSelectPlace("p1")

        assertFalse(vm.uiState.value.canSave)
        vm.onSave()
        assertNull(vm.notice.value)
    }
}
