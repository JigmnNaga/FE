package com.jigmnnaga.presentation.appointment.hostconfirmation

/** 방장 약속 확정 화면의 단계. 확인(요약 카드) 화면에서 항목별 선택 화면으로 들어갔다 나온다. */
enum class HostConfirmationStep {
    REVIEW,
    DATE_TIME,
    PLACE,
    DETAIL_LOCATION
}

/** 화면을 소유한 쪽이 넘기는 선택지. 선택 규칙은 이 UI가 정하지 않는다. */
data class HostConfirmationChoice(
    val id: String,
    val title: String,
    val supportingText: String? = null,
    val selected: Boolean = false,
    /** 장소 후보의 선택 인원. 아직 모르면 null. */
    val voteCount: Int? = null,
    val totalCount: Int? = null
)

/** 시간표의 날짜 열. [id]는 `yyyy-MM-dd`. */
data class HostConfirmationHeatmapColumn(val id: String, val label: String)

/** 시간표의 한 행. [counts]는 날짜 열 순서대로 그 시간에 가능한 인원이다. */
data class HostConfirmationHeatmapRow(
    val startTime: String,
    val endTime: String,
    val counts: List<Int>
)

/** 날짜·시간 확정 화면의 시간표. 칸별 가능 인원만 담고, 고르는 규칙은 ViewModel이 정한다. */
data class HostConfirmationHeatmap(
    val monthLabel: String,
    val columns: List<HostConfirmationHeatmapColumn>,
    val rows: List<HostConfirmationHeatmapRow>
) {
    /** 시간표 전체에서 가장 많은 가능 인원. 색 단계를 나누는 기준이다. */
    val maxCount: Int = rows.maxOfOrNull { row -> row.counts.maxOrNull() ?: 0 } ?: 0
}

/** 시간표에서 고른 칸 하나(만날 시작 시각). [columnIndex]는 날짜 열, [row]는 시간 행 번호다. */
data class HostConfirmationTimeSelection(
    val columnIndex: Int,
    val row: Int
) {
    fun contains(column: Int, row: Int): Boolean = column == columnIndex && row == this.row
}

/** 선택 현황에 보여 줄 멤버. [submitted]는 날짜·시간 응답을 마쳤는지다. */
data class HostConfirmationMember(val name: String, val submitted: Boolean)

/**
 * 요약 화면 카드 하나. [value]가 있으면 확정된 항목이다.
 * [candidateCount], [votedCount], [totalCount]는 "후보 8개 · 3명 중 2명 투표" 문구를 만들 때 쓰고, 모르면 null이다.
 */
data class HostConfirmationCard(
    val value: String? = null,
    val candidateCount: Int? = null,
    val votedCount: Int? = null,
    val totalCount: Int? = null
) {
    val confirmed: Boolean get() = !value.isNullOrBlank()
}

/** UI에 필요한 값만 담는다. 저장 가능 여부와 도메인 규칙은 외부(ViewModel)가 정한다. */
data class HostConfirmationUiState(
    val step: HostConfirmationStep = HostConfirmationStep.REVIEW,
    val appointmentTitle: String,
    val dateTime: HostConfirmationCard = HostConfirmationCard(),
    val place: HostConfirmationCard = HostConfirmationCard(),
    val detailLocation: HostConfirmationCard = HostConfirmationCard(),
    /** 날짜·시간 선택 화면의 시간표. 불러오기 전이거나 응답이 없으면 null. */
    val heatmap: HostConfirmationHeatmap? = null,
    val timeSelection: HostConfirmationTimeSelection? = null,
    /** 선택 창에서 고른 확정 시각("HH:mm", 5분 단위). null이면 고른 칸의 시작 시각을 쓴다. */
    val confirmedTime: String? = null,
    val members: List<HostConfirmationMember> = emptyList(),
    val placeChoices: List<HostConfirmationChoice> = emptyList(),
    val detailLocationChoices: List<HostConfirmationChoice> = emptyList(),
    /** 세부 위치(상호명) 검색어. */
    val detailSearchQuery: String = "",
    /** 현재 선택 단계의 [저장] 버튼을 누를 수 있는지. */
    val canSave: Boolean = false,
    val isBusy: Boolean = false,
    /**
     * 선택 화면에서 값을 바꿀 수 있는지. 이미 확정된 항목은 확정된 값을 선택된 채 보여 주고,
     * [HostConfirmationActions.onStartEditing]으로 "변경"을 눌러야 선택을 비우고 고칠 수 있다.
     */
    val isEditing: Boolean = true,
    /** 최종 확정을 마쳐 완료 화면을 보여 줄 때 true. */
    val isCompleted: Boolean = false
) {
    /** 날짜·시간, 장소, 세부 장소가 모두 확정돼야 하단 "약속 확정하기"를 누를 수 있다. */
    val canFinalConfirm: Boolean get() = dateTime.confirmed && place.confirmed && detailLocation.confirmed
}

/** 사용자 동작을 전달만 한다. 이 계층은 확정이나 저장을 직접 하지 않는다. */
data class HostConfirmationActions(
    val onBack: () -> Unit,
    val onEditDateTime: () -> Unit,
    val onEditPlace: () -> Unit,
    /** 시간표 칸을 눌렀을 때. (날짜 열 번호, 행 번호) */
    val onSelectTimeCell: (Int, Int) -> Unit,
    /** 확정 시각 선택 창에서 "적용"을 눌렀을 때. "HH:mm" */
    val onChangeConfirmedTime: (String) -> Unit,
    val onSelectPlace: (String) -> Unit,
    val onOpenDetailLocation: () -> Unit,
    val onSelectDetailLocation: (String) -> Unit,
    val onChooseDetailLater: () -> Unit,
    val onSave: () -> Unit,
    /** 확정된 항목의 "변경" 버튼. 선택을 비우고 고칠 수 있게 한다. */
    val onStartEditing: () -> Unit = {},
    val onDetailSearchQueryChange: (String) -> Unit = {},
    /** 요약 화면 하단의 "약속 확정하기". 세 항목이 모두 확정됐을 때만 눌린다. */
    val onFinalConfirm: () -> Unit = {},
    /** 완료 화면의 "약속방으로 이동". */
    val onGoToRoom: () -> Unit = {}
)
