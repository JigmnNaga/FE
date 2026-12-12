package com.jigmnnaga.presentation.appointment.schedule

import org.junit.Assert.assertEquals
import org.junit.Test

class AvailabilityHeatmapUiStateTest {
    @Test
    fun `count maps to availability level`() {
        assertEquals(AvailabilityLevel.NONE, AvailabilityLevel.fromCount(0))
        assertEquals(AvailabilityLevel.NONE, AvailabilityLevel.fromCount(-1))
        assertEquals(AvailabilityLevel.LOW, AvailabilityLevel.fromCount(1))
        assertEquals(AvailabilityLevel.MEDIUM, AvailabilityLevel.fromCount(2))
        assertEquals(AvailabilityLevel.HIGH, AvailabilityLevel.fromCount(3))
        assertEquals(AvailabilityLevel.HIGH, AvailabilityLevel.fromCount(7))
    }

    @Test
    fun `level is read from row and column`() {
        val state = heatmapState(listOf(listOf(0, 1), listOf(2, 3)))

        assertEquals(AvailabilityLevel.NONE, state.levelAt(0, 0))
        assertEquals(AvailabilityLevel.LOW, state.levelAt(0, 1))
        assertEquals(AvailabilityLevel.MEDIUM, state.levelAt(1, 0))
        assertEquals(AvailabilityLevel.HIGH, state.levelAt(1, 1))
    }

    @Test
    fun `max count of two uses only two colors for available counts`() {
        assertEquals(AvailabilityLevel.NONE, AvailabilityLevel.fromCount(0, 2))
        assertEquals(AvailabilityLevel.LOW, AvailabilityLevel.fromCount(1, 2))
        assertEquals(AvailabilityLevel.HIGH, AvailabilityLevel.fromCount(2, 2))
        assertEquals(
            listOf(AvailabilityLevel.NONE, AvailabilityLevel.LOW, AvailabilityLevel.HIGH),
            AvailabilityLevel.legendLevels(2)
        )
        assertEquals(1, AvailabilityLevel.LOW.legendCountFor(2))
        assertEquals(2, AvailabilityLevel.HIGH.legendCountFor(2))
    }

    @Test
    fun `max count of one uses a single available color`() {
        assertEquals(AvailabilityLevel.HIGH, AvailabilityLevel.fromCount(1, 1))
        assertEquals(
            listOf(AvailabilityLevel.NONE, AvailabilityLevel.HIGH),
            AvailabilityLevel.legendLevels(1)
        )
        assertEquals(1, AvailabilityLevel.HIGH.legendCountFor(1))
    }

    @Test
    fun `max count of three or more keeps all levels`() {
        assertEquals(AvailabilityLevel.LOW, AvailabilityLevel.fromCount(1, 5))
        assertEquals(AvailabilityLevel.MEDIUM, AvailabilityLevel.fromCount(2, 5))
        assertEquals(AvailabilityLevel.HIGH, AvailabilityLevel.fromCount(3, 5))
        assertEquals(AvailabilityLevel.entries, AvailabilityLevel.legendLevels(3))
        assertEquals(3, AvailabilityLevel.HIGH.legendCountFor(5))
    }

    @Test
    fun `level at follows the max count of the whole heatmap`() {
        val state = heatmapState(listOf(listOf(0, 1), listOf(2, 2)))

        assertEquals(2, state.maxCount)
        assertEquals(AvailabilityLevel.NONE, state.levelAt(0, 0))
        assertEquals(AvailabilityLevel.LOW, state.levelAt(0, 1))
        assertEquals(AvailabilityLevel.HIGH, state.levelAt(1, 0))
        assertEquals(AvailabilityLevel.HIGH, state.levelAt(1, 1))
    }

    @Test
    fun `max count is zero when nobody is available`() {
        assertEquals(0, heatmapState(listOf(listOf(0, 0))).maxCount)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `row size must match date count`() {
        heatmapState(listOf(listOf(1)))
    }

    private fun heatmapState(counts: List<List<Int>>) = AvailabilityHeatmapUiState(
        monthLabel = "2026년 9월",
        dates = listOf(
            AvailabilityDateColumnUiState("date-4", "4일 (금)"),
            AvailabilityDateColumnUiState("date-5", "5일 (토)")
        ),
        rows = counts.mapIndexed { index, row ->
            AvailabilityTimeRowUiState("1$index:00", row)
        }
    )
}