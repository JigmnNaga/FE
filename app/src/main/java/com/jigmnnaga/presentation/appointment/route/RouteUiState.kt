package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.domain.model.MemberDepartureStatus

/** 이동수단. 경로 옵션 한 줄과 지도 위 배지가 같은 값을 쓴다. */
enum class RouteTransport { BUS, SUBWAY, TAXI }

/** 이동 경로 상세의 한 단계가 보여 줄 아이콘 종류. */
enum class RouteStepKind { START, WALK, BUS, SUBWAY, TAXI, ARRIVAL }

/** 이동 경로 상세의 한 단계. 시간은 화면이 계산하지 않고 만들어 둔 문구를 그대로 보여 준다. */
data class RouteStepUiState(
    val kind: RouteStepKind,
    val title: String,
    val description: String,
    val timeLabel: String
)

/** 출발·도착 요약 카드. 왼쪽은 출발(또는 현재), 오른쪽은 도착(또는 약속) 쪽 값이다. */
data class RouteTimeSummaryUiState(
    val startCaption: String,
    val startTime: String,
    val startNote: String,
    val endCaption: String,
    val endTime: String,
    val endNote: String
)

/** 경로 선택 단계의 이동수단 한 줄(ROU-001-02). */
data class RouteOptionUiState(
    val transport: RouteTransport,
    val title: String,
    val durationLabel: String,
    val summary: String,
    val steps: List<RouteStepUiState> = emptyList(),
    /** 이 옵션을 골랐을 때 아래에 보여 줄 권장 출발·도착 요약. */
    val timeSummary: RouteTimeSummaryUiState? = null,
    /** 서버가 알려 준 예상 소요 시간(분). 서버에서 받은 이동수단이면 0보다 크다. */
    val durationMinutes: Int = 0,
    /** 이 옵션을 골랐을 때 도착지 카드 오른쪽에 보여 줄 두 줄. 없으면 카드를 그대로 둔다. */
    val estimateTitle: String? = null,
    val estimateNote: String? = null,
    /** 약속 이동 단계의 구간 목록을 출발 시각 기준으로 다시 만들 때 쓰는 서버 구간과 이름. */
    val travelSteps: List<com.jigmnnaga.domain.model.TravelStep> = emptyList(),
    val startName: String? = null,
    val destinationName: String? = null,
    /** 서버가 알려 준 대표 경로의 좌표. 지도에 경로선으로 그린다. 없으면 선을 그리지 않는다. */
    val path: List<com.jigmnnaga.domain.model.TravelCoordinate> = emptyList(),
    /**
     * 같은 이동수단의 경로 후보(소요 시간 짧은 순). 후보가 둘 이상일 때만 채워지고, 이 줄의 나머지 값은 [candidateIndex]번 후보의 값이다.
     * 후보 안의 [candidates]는 비어 있다.
     */
    val candidates: List<RouteOptionUiState> = emptyList(),
    /** 지금 고른 후보의 순서(0부터). */
    val candidateIndex: Int = 0,
    /** 후보 목록에서 이 후보 옆에 붙이는 설명("가장 빠름", "버스+지하철", "환승 1회"). */
    val candidateTag: String? = null,
    /** [summary]를 구간별로 나눈 것. 후보 목록에서는 이 중 버스·지하철([RouteSummarySegment.transit])만 노선 이름으로 이어서 굵게 보인다. 비어 있으면 [summary]를 그대로 쓴다. */
    val summarySegments: List<RouteSummarySegment> = emptyList()
)

/** 승인 완료 안내. [approverName]이 승인했고, [correction]이면 도착 시각 수정 승인이다. */
data class RouteApprovalNotice(val approverName: String, val correction: Boolean)

data class RouteSummarySegment(val name: String, val duration: String, val transit: Boolean)

enum class RouteMemberStatus { NOT_STARTED, MOVING, ARRIVED }

/** 멤버 한 명의 현황 카드. [isMe]인 카드가 내 이동 경로 설정과 상세 펼침의 진입점이다. */
data class RouteMemberUiState(
    val id: String,
    val name: String,
    val isMe: Boolean = false,
    val status: RouteMemberStatus = RouteMemberStatus.NOT_STARTED,
    /** "미출발"처럼 이름 옆 칩에 보여 줄 문구. 없으면 칩을 그리지 않는다. */
    val statusLabel: String? = null,
    val description: String,
    val transport: RouteTransport? = null,
    /** 약속 상세가 알려 준 이 멤버의 이동수단. 이동을 시작했다는 소식을 받으면 [transport]로 보여 준다. */
    val plannedTransport: RouteTransport? = null,
    /** 실시간 위치 공유로 받은 마지막 위치. 받은 적이 없으면 null이다. */
    val latitude: Double? = null,
    val longitude: Double? = null,
    val profileColor: String? = null,
    val profileImageUrl: String? = null,
    /** 서버가 알려 준 도착까지 남은 분. 아직 받지 못했거나 도착했으면 null이다. 내 카드는 [RouteMovingUiState.remainingMinutes]를 쓴다. */
    val remainingMinutes: Int? = null,
    /** 도착한 시각. 도착하지 않았거나 시각을 받지 못했으면 null이다. 도착 시각 수정에서 지금 기록으로 보여 준다. */
    val arrivedAtMillis: Long? = null,
    /** 이 멤버의 마지막 위치를 서버가 받은 시각. 위치를 받은 적이 없거나 시각을 모르면 null이다. */
    val locationUpdatedAtMillis: Long? = null,
    /** 마지막 위치가 이만큼(분) 오래됐다. [StaleLocationMinutes]분 미만이거나 시각을 모르면 null이다. 일정 간격으로 다시 계산한다. */
    val staleMinutes: Int? = null
) {
    /** 이동 중인데 마지막 위치가 오래됐다. 지도 마커와 카드를 "N분 전 위치"로 보여 준다. */
    val hasStaleLocation: Boolean get() = status == RouteMemberStatus.MOVING && staleMinutes != null

    /** 마지막 위치가 너무 오래돼 서버도 더는 보관하지 않는 시간이 지났다. 지도에서 마커를 뺀다. */
    val isLocationExpired: Boolean get() = (staleMinutes ?: 0) >= LocationKeepMinutes
}

/** 마지막 위치가 이 분 수 이상 지나면 "N분 전 위치"로 보여 준다. */
internal const val StaleLocationMinutes = 3

/** 서버가 위치를 보관하는 시간(분). 이 시간이 지나면 지도에서 마커를 보여 주지 않는다. */
internal const val LocationKeepMinutes = 120

/** [updatedAtMillis] 이후 [nowMillis]까지 지난 분. [StaleLocationMinutes]분 미만이거나 시각을 모르면 null이다. */
internal fun staleMinutesOf(updatedAtMillis: Long?, nowMillis: Long): Int? {
    val updated = updatedAtMillis ?: return null
    val minutes = RouteTime.minutesBetween(updated, nowMillis)
    return if (minutes >= StaleLocationMinutes) minutes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else null
}

/** 약속 이동 단계(ROU-001-03)에서만 쓰는 값. */
data class RouteMovingUiState(
    val myTransport: RouteTransport,
    val myTitle: String,
    /** 지도 위 내 배지에 보일 문구. 예: "버스 이동 중" */
    val myMapLabel: String,
    val mySubtitle: String,
    val routeTotalLabel: String,
    val steps: List<RouteStepUiState>,
    val footnote: String,
    val timeSummary: RouteTimeSummaryUiState,
    /** 도착 직전이라 "도착" 버튼을 누를 수 있다. */
    val canArrive: Boolean = false,
    val hasArrived: Boolean = false,
    /** 도착까지 남은 분. 지도 위 내 배지에 보인다. */
    val remainingMinutes: Int = 0
)

/** 출발 위치를 어디서 골랐는지. */
enum class RouteStartKind { BASIC, CURRENT, SEARCH }

/**
 * 출발 위치 후보 한 곳. 경로를 조회하려면 좌표가 있어야 해서, 좌표가 없는 후보는 고를 수 없다.
 * [detail]은 후보 이름 아래에 보이는 주소 또는 노선 문구다.
 */
data class RouteStartLocation(
    val id: String,
    val kind: RouteStartKind,
    val name: String,
    val detail: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    val hasCoordinates: Boolean get() = latitude != null && longitude != null
}

/** 현재 위치를 가져오는 중이거나 실패한 이유. FAILED는 시간 초과 등, LOCATION_OFF는 기기 위치 서비스 꺼짐. */
enum class RouteCurrentLocationStatus { IDLE, LOADING, FAILED, LOCATION_OFF, PERMISSION_DENIED }

/** 장소 검색 진행 상태. */
enum class RouteSearchStatus { IDLE, LOADING, EMPTY, FAILED }

/** 출발 위치 선택 화면 상태. 내 기본 위치, 현재 위치, 검색 결과 중 하나를 골라 "여기에서 출발하기"를 누른다. */
data class RouteStartPickerUiState(
    val isOpen: Boolean = false,
    val basicLocations: List<RouteStartLocation> = emptyList(),
    val basicLocationsFailed: Boolean = false,
    val current: RouteStartLocation? = null,
    val currentStatus: RouteCurrentLocationStatus = RouteCurrentLocationStatus.IDLE,
    val query: String = "",
    val searchResults: List<RouteStartLocation> = emptyList(),
    val searchStatus: RouteSearchStatus = RouteSearchStatus.IDLE,
    val selected: RouteStartLocation? = null
) {
    fun isSelected(id: String): Boolean = selected?.id == id

    /** "여기에서 출발하기"를 누를 수 있는지. 좌표가 있는 위치를 골라야 한다. */
    val canConfirm: Boolean get() = selected?.hasCoordinates == true
}

/** 서버 요청이 진행 중인지 실패했는지. */
enum class RouteRequestStatus { IDLE, LOADING, FAILED }

/** 내 수동 도착 승인 요청 상태. 요청하지 않았거나 취소·승인으로 끝났으면 NONE이다. */
enum class RouteArrivalRequestStatus { NONE, PENDING, REJECTED }

/**
 * 내 수동 도착 승인 요청. "도착했어요"를 누르면 바로 도착이 되지 않고, 다른 참여자가 승인할 때까지 기다린다.
 * 거절되면 [retryRemainingSeconds]초 동안 다시 요청할 수 없다.
 */
data class RouteArrivalRequestUiState(
    val status: RouteArrivalRequestStatus = RouteArrivalRequestStatus.NONE,
    /** 거절된 뒤 다시 요청할 수 있을 때까지 남은 초. [RouteArrivalRequestStatus.REJECTED]일 때만 쓴다. */
    val retryRemainingSeconds: Int = 0,
    /** 서버가 준 요청 ID. 취소하거나 승인·거절 소식을 맞춰 볼 때 쓴다. 서버 없이 바뀐 상태면 null이다. */
    val approvalId: Long? = null
) {
    val isPending: Boolean get() = status == RouteArrivalRequestStatus.PENDING

    /** 거절된 뒤 아직 다시 요청할 수 없는 동안인지. */
    val isCoolingDown: Boolean
        get() = status == RouteArrivalRequestStatus.REJECTED && retryRemainingSeconds > 0
}

/**
 * 다른 참여자가 보낸 도착 확인 요청 한 건. 내가 실제 도착 시각을 골라 승인하거나 거절한다(Figma ROU-001-03 04·09).
 * 고를 수 있는 시각은 요청 10분 전([earliestArrivedAtMillis])부터 승인하는 지금까지다.
 */
data class RouteIncomingArrivalRequest(
    val approvalId: Long,
    val requesterId: String,
    val requesterName: String,
    val requestedAtMillis: Long,
    /** 요청한 참여자가 이미 GPS로 도착 처리됐는지. 이때는 실제 도착 시각만 확인한다. */
    val requesterArrived: Boolean = false,
    /** 내가 고른 실제 도착 시각. 처음에는 요청 시각이다. 도착 시각 수정 요청이면 요청한 시각 그대로다. */
    val selectedArrivedAtMillis: Long = requestedAtMillis,
    /** 도착 시각 수정(CORRECTION) 요청이면 수정 대상과 시각. 이때는 시각을 고르지 않고 그대로 승인하거나 거절한다. */
    val correction: RouteIncomingCorrection? = null
) {
    val earliestArrivedAtMillis: Long
        get() = requestedAtMillis - ARRIVAL_SELECT_BEFORE_MILLIS

    companion object {
        /** 요청 시각보다 얼마나 이른 시각까지 고를 수 있는지(서버 규칙 10분). */
        const val ARRIVAL_SELECT_BEFORE_MILLIS = 10 * 60_000L
    }
}

/** 다른 참여자가 보낸 도착 시각 수정 요청의 대상과 시각(Figma ROU-001-03 12). */
data class RouteIncomingCorrection(
    val targetId: String,
    val targetName: String,
    /** 수정 대상이 나인지. */
    val targetIsMe: Boolean = false,
    /** 지금 기록된 도착 시각. 모르면 null이다. */
    val previousArrivedAtMillis: Long? = null,
    val proposedArrivedAtMillis: Long
)

/** 도착 시각 수정 요청을 보내지 못한 이유. 바텀시트에 안내 문구로 보인다. */
enum class RouteCorrectionSubmitError { GENERIC, COOLDOWN, ALREADY_PENDING }

/**
 * 도착 시각 수정(CORRECTION) 요청 바텀시트(Figma ROU-001-03 10). 도착한 참여자 한 명과 바꿀 시각을 고른다.
 * 고를 수 있는 시각은 약속 당일 0시([earliestMillis])부터 지금([latestMillis], 약속 당일을 넘지 않음)까지다.
 */
data class RouteCorrectionSheetUiState(
    val isOpen: Boolean = false,
    val targetId: String? = null,
    val arrivedAtMillis: Long? = null,
    val earliestMillis: Long = 0L,
    val latestMillis: Long = 0L,
    /** "수정 요청"을 서버에 보내는 상태. */
    val submitStatus: RouteRequestStatus = RouteRequestStatus.IDLE,
    /** 보내지 못한 이유. [submitStatus]가 FAILED일 때만 쓴다. */
    val submitError: RouteCorrectionSubmitError = RouteCorrectionSubmitError.GENERIC
) {
    val canSubmit: Boolean
        get() = targetId != null && arrivedAtMillis != null
}

/** 내가 보낸 도착 시각 수정 요청. 다른 참여자 1명이 승인할 때까지 기다린다(Figma ROU-001-03 11). */
data class RouteCorrectionRequestUiState(
    val targetId: String,
    val targetName: String,
    val targetIsMe: Boolean,
    val previousArrivedAtMillis: Long?,
    val proposedArrivedAtMillis: Long,
    /** 서버가 준 요청 ID. 서버 없이 바뀐 상태면 null이다. */
    val approvalId: Long? = null
)

/**
 * 도착 시각 선택 목록. [latestMillis](지금)부터 [earliestMillis](요청 10분 전)까지 1분 간격으로, 최근 시각부터 담는다.
 * 지금이 요청 10분 전보다도 이르면 지금 한 개만 담는다.
 */
internal fun arrivalTimeOptions(earliestMillis: Long, latestMillis: Long): List<Long> {
    val minute = 60_000L
    val options = mutableListOf<Long>()
    var time = latestMillis - Math.floorMod(latestMillis, minute)
    while (time >= earliestMillis) {
        options += time
        time -= minute
    }
    return options.ifEmpty { listOf(latestMillis) }
}

/** 화면이 보여 주는 단계. 초기화면 → 내 이동 경로 설정 → 약속 이동 순으로 넘어간다. */
enum class RouteStage { OVERVIEW, SELECT, MOVING }

/**
 * 이동 경로 화면(ROU-001) 상태. 화면에 보일 문구와 시간은 모두 바깥에서 만들어 넘기고
 * 이 클래스는 단계 전환 규칙만 가진다. 서버 요청은 [RouteViewModel]이 맡는다.
 */
data class RouteUiState(
    val appointmentTitle: String = "",
    val memberSummary: String = "",
    val destinationName: String = "",
    /** 약속 장소 좌표. 세부 장소가 있으면 그 좌표, 없으면 확정된 장소 좌표다. 서버가 주지 않으면 null이다. */
    val destinationLatitude: Double? = null,
    val destinationLongitude: Double? = null,
    val stage: RouteStage = RouteStage.OVERVIEW,
    val meetingTimeLabel: String = "",
    val meetingTimeNote: String = "",
    /** 도착지 카드 오른쪽 두 줄. 예: "도착 예정 오후 4:50" / "약속 오후 5:00 · 10분 여유" */
    val destinationEstimateTitle: String = "",
    val destinationEstimateNote: String = "",
    val members: List<RouteMemberUiState> = emptyList(),
    val options: List<RouteOptionUiState> = emptyList(),
    val selectedTransport: RouteTransport? = null,
    val expandedTransport: RouteTransport? = null,
    val moving: RouteMovingUiState? = null,
    val isMyRouteExpanded: Boolean = false,
    /** 내가 고른 출발 위치. 아직 고르지 않았으면 null이다. */
    val startLocation: RouteStartLocation? = null,
    val startPicker: RouteStartPickerUiState = RouteStartPickerUiState(),
    /** 고른 출발 위치에서 이동수단 후보를 불러오는 상태. */
    val optionsStatus: RouteRequestStatus = RouteRequestStatus.IDLE,
    /** "지금 출발하기"와 "도착" 요청 상태. */
    val actionStatus: RouteRequestStatus = RouteRequestStatus.IDLE,
    /** 위치 접근 권한을 허용했는지. 화면이 앞에 올 때마다 새로 확인한다. */
    val locationPermissionGranted: Boolean = true,
    /** 약속이 확정된 날짜(`yyyy-MM-dd`). 알 수 없으면 null이다. */
    val meetingDate: String? = null,
    /** 오늘이 약속 당일이라 "지금 출발하기"를 누를 수 있는지. 약속 날짜를 모르면 막지 않는다. */
    val departureOpen: Boolean = true,
    /** 약속 상세가 알려 준 내 출발 상태. 이미 출발했거나 도착했으면 화면을 열 때 그 상태로 되돌린다. */
    val myDepartureStatus: MemberDepartureStatus = MemberDepartureStatus.UNKNOWN,
    /** 약속 상세가 알려 준 내가 고른 이동수단. 출발 상태를 되돌릴 때 이 수단의 경로를 쓴다. */
    val myPlannedTransport: RouteTransport? = null,
    /** 내가 출발한 시각(서버 문자열). 이동 상태를 되돌릴 때 남은 시간의 기준으로 쓴다. 모르면 null이다. */
    val myDepartedAt: String? = null,
    /** 내가 도착한 시각(서버 문자열). 도착 상태를 되돌릴 때 쓴다. */
    val myArrivedAt: String? = null,
    /** 출발 후 다시 들어왔을 때 내 이동 경로를 되돌리는 요청 상태. */
    val restoreStatus: RouteRequestStatus = RouteRequestStatus.IDLE,
    /** 마이페이지에서 위치 공유를 꺼 두어 내 위치를 보내지 못한다는 안내를 한 번 보여 줘야 하는지. */
    val locationSharingDisabledNotice: Boolean = false,
    /** 출발하려는데 현재 위치가 출발지에서 멀 때 "그래도 출발할까요?" 팝업을 보여 준다. */
    val farFromStartConfirm: Boolean = false,
    /** 약속이 끝나거나 취소되어 위치 공유가 종료됐는지. 종료되면 위치를 보내지도 받지도 않는다. */
    val locationSharingEnded: Boolean = false,
    /** 위치·도착 예정·승인 상태를 서버에서 다시 받아 오는 중인지. 켜져 있는 동안 새로고침 표시(3점)를 보여 준다. */
    val isRefreshing: Boolean = false,
    /** 위치 공유가 종료됐다는 안내를 한 번 보여 줘야 하는지. */
    val locationSharingEndedNotice: Boolean = false,
    /** 내 수동 도착 승인 요청 상태. */
    val arrivalRequest: RouteArrivalRequestUiState = RouteArrivalRequestUiState(),
    /** 내가 승인하거나 거절해야 하는 다른 참여자의 도착 요청. 받은 순서대로 쌓고 맨 앞 요청을 팝업으로 보여 준다. */
    val incomingArrivalRequests: List<RouteIncomingArrivalRequest> = emptyList(),
    /** 다른 참여자가 먼저 처리한 요청이라 팝업을 닫았다는 안내를 한 번 보여 줘야 하는지. */
    val arrivalRequestHandledNotice: Boolean = false,
    /** 누가 승인했는지 한 번 보여 줘야 하는 안내. 없으면 null이다. */
    val approvalNotice: RouteApprovalNotice? = null,
    /** 도착 시각 수정 요청 바텀시트. */
    val correctionSheet: RouteCorrectionSheetUiState = RouteCorrectionSheetUiState(),
    /** 승인을 기다리는 내 도착 시각 수정 요청. 없으면 null이다. */
    val correctionRequest: RouteCorrectionRequestUiState? = null,
    /** 팝업의 승인·거절을 서버에 보내는 상태. */
    val incomingArrivalStatus: RouteRequestStatus = RouteRequestStatus.IDLE
) {
    /** 지금 팝업으로 보여 줄 도착 요청. 없으면 null이다. */
    val incomingArrivalRequest: RouteIncomingArrivalRequest?
        get() = incomingArrivalRequests.firstOrNull()

    /** 이미 출발했거나 도착해서 내 이동 상태를 되돌려야 하는지. */
    val needsRestore: Boolean
        get() = stage == RouteStage.OVERVIEW &&
            (myDepartureStatus == MemberDepartureStatus.DEPARTED || myDepartureStatus == MemberDepartureStatus.ARRIVED)

    /**
     * 위치 권한 없음 화면(COM-003-03)을 보여 줄지. 실시간 위치 공유가 이어지는 이동 중에만 해당하며,
     * 도착한 뒤나 위치 공유가 종료된 뒤에는 위치를 더 보내지 않으므로 권한이 없어도 보여 주지 않는다.
     */
    val needsLocationPermission: Boolean
        get() = stage == RouteStage.MOVING && moving?.hasArrived != true && !locationSharingEnded &&
            !locationPermissionGranted

    val selectedOption: RouteOptionUiState?
        get() = options.firstOrNull { it.transport == selectedTransport }

    /** 지도에 경로선을 그릴 옵션. 이동 중에는 고른 이동수단, 선택 단계에서는 펼친 옵션, 고른 옵션, 첫 옵션 순서로 쓴다. */
    val mapRouteOption: RouteOptionUiState?
        get() = if (stage == RouteStage.MOVING) {
            selectedOption
        } else {
            options.firstOrNull { it.transport == expandedTransport } ?: selectedOption ?: options.firstOrNull()
        }

    /**
     * 경로 선택 단계에서 "지금 출발하기"를 누를 수 있는지. 이동수단을 골라야 하고 이동 정보가 있어야 한다.
     * 서버에서 받은 이동수단(소요 시간이 있는 옵션)은 출발한 뒤에 이동 정보를 만들고,
     * 이 후보는 출발 위치를 고른 뒤에만 불러오므로 출발 위치 없이는 고를 수 없다.
     * 요청이 진행 중일 때는 누를 수 없고, 약속 당일이 아니면([departureOpen]) 경로를 골라도 누를 수 없다.
     */
    fun canStart(): Boolean {
        val option = selectedOption ?: return false
        val hasMovingInfo = moving != null || (option.durationMinutes > 0 && startLocation != null)
        return stage == RouteStage.SELECT && hasMovingInfo && departureOpen &&
            actionStatus != RouteRequestStatus.LOADING
    }

    /** 내 도착을 확인해 줄 다른 참여자가 있는지. 없으면 수동 도착을 요청할 수 없다. */
    val hasArrivalApprover: Boolean
        get() = members.any { !it.isMe }

    /**
     * 약속 이동 단계의 "도착했어요"(수동 도착 요청)를 누를 수 있는지.
     * 출발한 뒤 아직 도착하지 않았고 위치 공유가 끝나지 않았으며, 확인해 줄 다른 참여자가 있고,
     * 승인 대기 중인 내 요청이 없고 거절된 뒤 1분이 지났어야 한다. GPS 거리나 도착까지 남은 시간은 보지 않는다.
     * 서버는 한 사람당 대기 중인 요청을 하나만 받으므로, 도착 시각 수정 요청이 대기 중이어도 누를 수 없다.
     */
    fun canArrive(): Boolean {
        val moving = moving ?: return false
        return stage == RouteStage.MOVING && !moving.hasArrived && !locationSharingEnded && hasArrivalApprover &&
            !arrivalRequest.isPending && !arrivalRequest.isCoolingDown && correctionRequest == null &&
            actionStatus != RouteRequestStatus.LOADING
    }

    /**
     * GPS로 먼저 도착 처리됐지만 내 수동 도착 요청이 아직 승인 대기 중인지.
     * 이때는 다른 참여자가 실제 도착 시각을 확인하는 중이라 내 카드와 하단 버튼을 "시각 확인 대기"로 보여 준다.
     */
    val showsArrivalTimeCheck: Boolean
        get() = stage == RouteStage.MOVING && moving?.hasArrived == true && arrivalRequest.isPending

    /**
     * 이동 중에 약속이 끝나거나 취소되어 위치 공유가 종료됐고 아직 도착하지 못했는지.
     * 이때는 도착 시각을 알 수 없어 내 이동 요약과 하단 버튼을 "위치 공유 종료"로 보여 준다.
     */
    val showsSharingEnded: Boolean
        get() = stage == RouteStage.MOVING && locationSharingEnded && moving?.hasArrived != true

    /** 초기화면에서 내 카드를 눌러 경로 선택으로 들어간다. 이미 다른 단계면 그대로 둔다. */
    fun openRouteSelection(): RouteUiState =
        if (stage == RouteStage.OVERVIEW) copy(stage = RouteStage.SELECT) else this

    /** 경로 선택에서 초기화면으로 돌아간다. 펼친 상세는 접고, 고른 이동수단은 남겨 둔다. */
    fun closeRouteSelection(): RouteUiState =
        if (stage == RouteStage.SELECT) {
            copy(stage = RouteStage.OVERVIEW, expandedTransport = null)
        } else {
            this
        }

    /** 경로 선택에서 도착지 카드를 눌러 출발 위치 선택 화면을 연다. 이미 고른 위치가 있으면 선택된 채로 보인다. */
    fun openStartPicker(): RouteUiState =
        if (stage == RouteStage.SELECT) {
            copy(startPicker = startPicker.copy(isOpen = true, selected = startLocation))
        } else {
            this
        }

    /** 위치를 고르지 않고 출발 위치 선택 화면을 닫는다. */
    fun closeStartPicker(): RouteUiState =
        if (startPicker.isOpen) copy(startPicker = startPicker.copy(isOpen = false)) else this

    /** 후보를 고른다. 열려 있고 좌표가 있는 후보만 고를 수 있다. */
    fun selectStartCandidate(candidate: RouteStartLocation): RouteUiState =
        if (startPicker.isOpen && candidate.hasCoordinates) {
            copy(startPicker = startPicker.copy(selected = candidate))
        } else {
            this
        }

    /** "여기에서 출발하기". 고른 위치를 출발 위치로 확정하고 화면을 닫는다. */
    fun confirmStartLocation(): RouteUiState =
        if (startPicker.isOpen && startPicker.canConfirm) {
            copy(startLocation = startPicker.selected, startPicker = startPicker.copy(isOpen = false))
        } else {
            this
        }

    /** 줄 전체를 누르면 이동수단을 고른다. 목록에 없는 이동수단은 무시한다. */
    fun selectTransport(transport: RouteTransport): RouteUiState {
        val option = options.firstOrNull { it.transport == transport }
        return if (stage == RouteStage.SELECT && option != null) {
            copy(
                selectedTransport = transport,
                destinationEstimateTitle = option.estimateTitle ?: destinationEstimateTitle,
                destinationEstimateNote = option.estimateNote ?: destinationEstimateNote
            )
        } else {
            this
        }
    }

    /**
     * 같은 이동수단의 후보 중 [index]번을 고른다. 그 이동수단도 함께 고르며, 줄의 소요 시간·구간·지도 경로선은 고른 후보의 것으로 바뀐다.
     * 후보가 없거나 순서가 범위 밖이면 무시한다.
     */
    fun selectCandidate(transport: RouteTransport, index: Int): RouteUiState {
        val option = options.firstOrNull { it.transport == transport }
        val candidate = option?.candidates?.getOrNull(index)
        if (stage != RouteStage.SELECT || option == null || candidate == null) return this
        val chosen = candidate.copy(candidates = option.candidates, candidateIndex = index)
        return copy(
            options = options.map { if (it.transport == transport) chosen else it },
            selectedTransport = transport,
            destinationEstimateTitle = chosen.estimateTitle ?: destinationEstimateTitle,
            destinationEstimateNote = chosen.estimateNote ?: destinationEstimateNote
        )
    }

    /** 줄 오른쪽 화살표를 누르면 상세를 펼치거나 접는다. 한 번에 하나만 펼친다. */
    fun toggleOptionExpanded(transport: RouteTransport): RouteUiState =
        if (stage == RouteStage.SELECT && options.any { it.transport == transport }) {
            copy(expandedTransport = if (expandedTransport == transport) null else transport)
        } else {
            this
        }

    /** 경로 선택을 마치고 약속 이동으로 넘어간다. [canStart]가 아니면 그대로 둔다. */
    fun startMoving(): RouteUiState =
        if (canStart()) copy(stage = RouteStage.MOVING, expandedTransport = null) else this

    /**
     * 서버에 출발을 알린 뒤 약속 이동 단계로 넘어간다. 이동 정보는 서버에서 받은 이동수단으로 만든 값이다.
     * 내 멤버 카드는 이동 중으로 바꾸고, 선택 단계에서 열어 둔 상세는 접는다.
     */
    fun departed(moving: RouteMovingUiState): RouteUiState =
        if (stage == RouteStage.SELECT) restored(moving) else this

    /**
     * 출발한 뒤 다시 들어온 경우를 포함해, 어느 단계에서든 약속 이동 단계로 넘어간다.
     * 내 멤버 카드는 이동 중으로 바꾸고, 선택 단계에서 열어 둔 상세는 접는다.
     */
    fun restored(moving: RouteMovingUiState): RouteUiState =
        if (stage != RouteStage.MOVING) {
            copy(
                stage = RouteStage.MOVING,
                restoreStatus = RouteRequestStatus.IDLE,
                expandedTransport = null,
                moving = moving,
                actionStatus = RouteRequestStatus.IDLE,
                members = members.map { member ->
                    if (member.isMe) {
                        member.copy(
                            status = RouteMemberStatus.MOVING,
                            statusLabel = null,
                            description = moving.mySubtitle,
                            transport = moving.myTransport
                        )
                    } else {
                        member
                    }
                }
            )
        } else {
            this
        }

    /** 이동 중에 남은 시간이 바뀌었을 때. 내 카드의 한 줄도 같이 바꾼다. */
    fun withMoving(moving: RouteMovingUiState): RouteUiState =
        if (stage == RouteStage.MOVING) {
            copy(
                moving = moving,
                members = members.map { member ->
                    if (member.isMe) member.copy(description = moving.mySubtitle) else member
                }
            )
        } else {
            this
        }

    /** [id] 멤버 한 명(나 제외)의 카드를 [transform]으로 바꾼다. 없는 멤버면 그대로 둔다. */
    fun updateFriend(id: String, transform: (RouteMemberUiState) -> RouteMemberUiState): RouteUiState =
        if (members.any { it.id == id && !it.isMe }) {
            copy(members = members.map { if (it.id == id && !it.isMe) transform(it) else it })
        } else {
            this
        }

    fun toggleMyRouteExpanded(): RouteUiState =
        if (stage == RouteStage.MOVING) copy(isMyRouteExpanded = !isMyRouteExpanded) else this

    /** 서버가 위치로 도착을 알아챘을 때. 버튼이 아직 꺼져 있어도 이동 중이면 도착 완료로 바꾼다. */
    fun forceArrive(): RouteUiState {
        val current = moving
        return if (stage == RouteStage.MOVING && current != null && !current.hasArrived) {
            copy(
                moving = current.copy(canArrive = false, hasArrived = true),
                members = members.map { member ->
                    if (member.isMe) member.copy(status = RouteMemberStatus.ARRIVED) else member
                }
            )
        } else {
            this
        }
    }

    /** "도착했어요". 바로 도착으로 바꾸지 않고 다른 참여자의 승인을 기다린다. [canArrive]가 아니면 그대로 둔다. */
    fun requestArrival(approvalId: Long? = null): RouteUiState =
        if (canArrive()) {
            copy(
                arrivalRequest = RouteArrivalRequestUiState(
                    status = RouteArrivalRequestStatus.PENDING,
                    approvalId = approvalId
                )
            )
        } else {
            this
        }

    /** 승인 대기 중인 내 요청을 취소한다. 직접 취소하면 1분을 기다리지 않고 바로 다시 요청할 수 있다. */
    fun cancelArrivalRequest(): RouteUiState =
        if (arrivalRequest.isPending) copy(arrivalRequest = RouteArrivalRequestUiState()) else this

    /** 다른 참여자가 내 요청을 거절했다. [retrySeconds]초 뒤에 다시 요청할 수 있다. */
    fun arrivalRequestRejected(retrySeconds: Int): RouteUiState =
        if (arrivalRequest.isPending) {
            copy(
                arrivalRequest = RouteArrivalRequestUiState(
                    status = RouteArrivalRequestStatus.REJECTED,
                    retryRemainingSeconds = retrySeconds.coerceAtLeast(0)
                )
            ).withArrivalRetryRemaining(retrySeconds)
        } else {
            this
        }

    /**
     * 서버가 알려 준 재요청 대기 시간([seconds]초)으로 거절 상태를 맞춘다. 앱을 다시 열었을 때나 서버 시각으로 다시 맞출 때 쓴다.
     * 승인 대기 중인 새 요청이 있으면 그대로 둔다.
     */
    fun withArrivalCooldown(seconds: Int): RouteUiState = when {
        arrivalRequest.isPending -> this
        seconds > 0 -> copy(
            arrivalRequest = RouteArrivalRequestUiState(
                status = RouteArrivalRequestStatus.REJECTED,
                retryRemainingSeconds = seconds
            )
        )
        arrivalRequest.status == RouteArrivalRequestStatus.REJECTED -> copy(arrivalRequest = RouteArrivalRequestUiState())
        else -> this
    }

    /** 거절된 뒤 다시 요청할 수 있을 때까지 남은 초를 바꾼다. 0이 되면 다시 요청할 수 있다. */
    fun withArrivalRetryRemaining(seconds: Int): RouteUiState = when {
        arrivalRequest.status != RouteArrivalRequestStatus.REJECTED -> this
        seconds <= 0 -> copy(arrivalRequest = RouteArrivalRequestUiState())
        else -> copy(arrivalRequest = arrivalRequest.copy(retryRemainingSeconds = seconds))
    }

    /** 다른 참여자가 승인해 내 요청이 끝났다. 도착 완료 처리는 [RouteViewModel]이 맡는다. */
    fun arrivalRequestApproved(): RouteUiState =
        if (arrivalRequest.isPending) copy(arrivalRequest = RouteArrivalRequestUiState()) else this

    /** 다른 참여자의 도착 요청을 받는다. 이미 받은 요청이면 그대로 둔다. */
    fun receiveArrivalRequest(request: RouteIncomingArrivalRequest): RouteUiState =
        if (incomingArrivalRequests.any { it.approvalId == request.approvalId }) {
            this
        } else {
            copy(incomingArrivalRequests = incomingArrivalRequests + request)
        }

    /**
     * 팝업에 보이는 요청의 실제 도착 시각을 고른다. 요청 10분 전부터 지금([nowMillis])까지로 맞춘다.
     * 도착 시각 수정 요청은 요청한 시각 그대로 승인하므로 바꾸지 않는다.
     */
    fun selectIncomingArrivalTime(arrivedAtMillis: Long, nowMillis: Long): RouteUiState {
        val current = incomingArrivalRequest?.takeIf { it.correction == null } ?: return this
        val latest = maxOf(nowMillis, current.earliestArrivedAtMillis)
        val chosen = arrivedAtMillis.coerceIn(current.earliestArrivedAtMillis, latest)
        return copy(
            incomingArrivalRequests = listOf(current.copy(selectedArrivedAtMillis = chosen)) +
                incomingArrivalRequests.drop(1)
        )
    }

    /** 팝업에 보이는 요청을 승인하거나 거절해 끝낸다. 다음 요청이 있으면 이어서 보여 준다. */
    fun finishIncomingArrivalRequest(): RouteUiState =
        if (incomingArrivalRequests.isEmpty()) this else copy(incomingArrivalRequests = incomingArrivalRequests.drop(1))

    /**
     * [approvalId] 요청을 목록에서 뺀다. 요청한 참여자가 취소했으면 조용히 닫고,
     * 다른 참여자가 먼저 승인·거절했으면([handledByOther]) 그렇다는 안내를 한 번 보여 준다.
     */
    fun removeIncomingArrivalRequest(approvalId: Long, handledByOther: Boolean): RouteUiState =
        if (incomingArrivalRequests.none { it.approvalId == approvalId }) {
            this
        } else {
            copy(
                incomingArrivalRequests = incomingArrivalRequests.filterNot { it.approvalId == approvalId },
                arrivalRequestHandledNotice = arrivalRequestHandledNotice || handledByOther
            )
        }

    /** 도착 시각을 고칠 수 있는 참여자(이미 도착한 참여자). 나도 포함한다. */
    val arrivedMembers: List<RouteMemberUiState>
        get() = members.filter { it.status == RouteMemberStatus.ARRIVED }

    /**
     * "도착 시각 수정"을 누를 수 있는지. 도착한 참여자가 있고 승인해 줄 다른 참여자가 있어야 하며,
     * 승인을 기다리는 내 요청(수정·도착 확인)이 없어야 한다. 약속이 끝난 뒤에도 고칠 수 있다.
     */
    val canRequestCorrection: Boolean
        get() = arrivedMembers.isNotEmpty() && hasArrivalApprover && correctionRequest == null &&
            !arrivalRequest.isPending

    /** 도착 시각 수정 바텀시트를 연다. 고를 수 있는 시각은 [earliestMillis]부터 [latestMillis]까지다. */
    fun openCorrectionSheet(earliestMillis: Long, latestMillis: Long): RouteUiState =
        if (canRequestCorrection && !correctionSheet.isOpen) {
            copy(
                correctionSheet = RouteCorrectionSheetUiState(
                    isOpen = true,
                    earliestMillis = earliestMillis,
                    latestMillis = maxOf(earliestMillis, latestMillis)
                )
            )
        } else {
            this
        }

    fun closeCorrectionSheet(): RouteUiState =
        if (correctionSheet.isOpen) copy(correctionSheet = RouteCorrectionSheetUiState()) else this

    /** 수정할 참여자를 고른다. 도착한 참여자만 고를 수 있고, 바꿀 시각은 그 참여자의 지금 기록(없으면 지금)에서 시작한다. */
    fun selectCorrectionTarget(memberId: String): RouteUiState {
        val sheet = correctionSheet.takeIf { it.isOpen } ?: return this
        val member = arrivedMembers.firstOrNull { it.id == memberId } ?: return this
        val start = (member.arrivedAtMillis ?: sheet.latestMillis).coerceIn(sheet.earliestMillis, sheet.latestMillis)
        return copy(correctionSheet = sheet.copy(targetId = memberId, arrivedAtMillis = start))
    }

    /** 바꿀 도착 시각을 고른다. 약속 당일 범위와 지금보다 이른 시각으로 맞춘다. 참여자를 먼저 골라야 한다. */
    fun selectCorrectionTime(arrivedAtMillis: Long): RouteUiState {
        val sheet = correctionSheet.takeIf { it.isOpen && it.targetId != null } ?: return this
        return copy(
            correctionSheet = sheet.copy(
                arrivedAtMillis = arrivedAtMillis.coerceIn(sheet.earliestMillis, sheet.latestMillis)
            )
        )
    }

    /** "수정 요청". 바텀시트를 닫고 다른 참여자의 승인을 기다린다. [approvalId]는 서버가 준 요청 ID다. */
    fun submitCorrection(approvalId: Long? = null): RouteUiState {
        val sheet = correctionSheet.takeIf { it.isOpen && it.canSubmit } ?: return this
        val target = arrivedMembers.firstOrNull { it.id == sheet.targetId } ?: return this
        return copy(
            correctionSheet = RouteCorrectionSheetUiState(),
            correctionRequest = RouteCorrectionRequestUiState(
                targetId = target.id,
                targetName = target.name,
                targetIsMe = target.isMe,
                previousArrivedAtMillis = target.arrivedAtMillis,
                proposedArrivedAtMillis = sheet.arrivedAtMillis ?: return this,
                approvalId = approvalId
            )
        )
    }

    /** 승인을 기다리는 내 수정 요청을 취소하거나, 승인·거절돼 끝났을 때 지운다. */
    fun clearCorrectionRequest(): RouteUiState =
        if (correctionRequest != null) copy(correctionRequest = null) else this
}
