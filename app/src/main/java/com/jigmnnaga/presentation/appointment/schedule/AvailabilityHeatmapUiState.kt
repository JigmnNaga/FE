package com.jigmnnaga.presentation.appointment.schedule

/** 가능 인원 수에 따른 시간표 칸 색상 단계. */
enum class AvailabilityLevel(val legendCount: Int) {
    NONE(0),
    LOW(1),
    MEDIUM(2),
    HIGH(3);

    companion object {
        fun fromCount(count: Int): AvailabilityLevel = when {
            count <= 0 -> NONE
            count == 1 -> LOW
            count == 2 -> MEDIUM
            else -> HIGH
        }

        /**
         * 시간표 전체의 최대 가능 인원([maxCount])에 맞춘 색 단계.
         * 최대가 2명 이하면 1명(연한 색)과 최대 인원(진한 색)만 쓰고, 3명 이상이면 기존 3단계를 쓴다.
         */
        fun fromCount(count: Int, maxCount: Int): AvailabilityLevel = when {
            count <= 0 -> NONE
            maxCount <= 2 -> if (count >= maxCount) HIGH else LOW
            else -> fromCount(count)
        }

        /** 최대 가능 인원[maxCount]일 때 범례에 보여 줄 색 단계. */
        fun legendLevels(maxCount: Int): List<AvailabilityLevel> = when {
            maxCount <= 0 -> listOf(NONE)
            maxCount == 1 -> listOf(NONE, HIGH)
            maxCount == 2 -> listOf(NONE, LOW, HIGH)
            else -> AvailabilityLevel.entries
        }
    }

    /** 범례에서 이 색이 나타내는 인원. 가장 진한 색은 최대 인원(3명 이상은 3명)이다. */
    fun legendCountFor(maxCount: Int): Int =
        if (this == HIGH) minOf(maxCount, legendCount) else legendCount
}

data class AvailabilityDateColumnUiState(
    val id: String,
    val label: String
)

data class AvailabilityTimeRowUiState(
    val label: String,
    val availableCounts: List<Int>
)

/** UI-only state. 가능 인원 집계는 화면을 소유한 쪽에서 계산해 전달한다. */
data class AvailabilityHeatmapUiState(
    val monthLabel: String,
    val dates: List<AvailabilityDateColumnUiState>,
    val rows: List<AvailabilityTimeRowUiState>
) {
    init {
        require(rows.all { it.availableCounts.size == dates.size })
    }

    /** 시간표 전체에서 가장 많은 가능 인원. */
    val maxCount: Int = rows.maxOfOrNull { row -> row.availableCounts.maxOrNull() ?: 0 } ?: 0

    fun levelAt(rowIndex: Int, columnIndex: Int): AvailabilityLevel =
        AvailabilityLevel.fromCount(rows[rowIndex].availableCounts[columnIndex], maxCount)
}