package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.domain.model.TravelMode
import com.jigmnnaga.domain.model.TravelOption
import com.jigmnnaga.domain.model.TravelOptions
import com.jigmnnaga.domain.model.TravelStep
import com.jigmnnaga.domain.model.TravelStepType
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 이동수단 후보와 이동 중 문구에 쓰는 문구 틀. `%1\$s`, `%1\$d` 같은 자리는 [String.format]으로 채운다.
 * 화면 전체가 한국어 문구라서 기본값을 한국어로 둔다.
 */
data class RouteTravelLabels(
    val transportBus: String = "버스",
    val transportSubway: String = "지하철",
    val transportTaxi: String = "택시",
    val durationMinutes: String = "%1\$d분",
    val stepWalk: String = "도보 %1\$d분",
    val stepBus: String = "버스 %1\$d분",
    val stepSubway: String = "지하철 %1\$d분",
    /** 서버가 노선 이름(버스 번호·지하철 호선)을 알려 주면 쓰는 문구. %1은 노선 이름, %2는 분. */
    val stepBusNamed: String = "%1\$s 버스 %2\$d분",
    val stepSubwayNamed: String = "%1\$s %2\$d분",
    val stepBusDescriptionNamed: String = "%1\$s 버스 탑승",
    val stepSubwayDescriptionNamed: String = "%1\$s 탑승",
    val stepTaxi: String = "택시 %1\$d분",
    val stepOther: String = "이동 %1\$d분",
    val walkNone: String = "도보 없음",
    val stepStart: String = "출발",
    val stepArrival: String = "도착",
    val startDescription: String = "%1\$s에서 출발",
    val walkToStopDescription: String = "정류장까지 도보 이동",
    val walkToStationDescription: String = "지하철역까지 도보 이동",
    val walkToDestinationDescription: String = "도착지까지 도보 이동",
    val stepBusDescription: String = "버스 탑승",
    val stepSubwayDescription: String = "지하철 탑승",
    val stepTaxiDescription: String = "택시로 이동",
    val stepOtherDescription: String = "이동",
    val stepTimeRange: String = "%1\$s~%2\$s",
    val startTime: String = "%1\$s 출발",
    val arrivalTime: String = "%1\$s 도착",
    val walkBoardTimes: String = "%1\$s 출발 · %2\$s 승차",
    val walkArriveTimes: String = "%1\$s 출발 · %2\$s 도착",
    val rideTimes: String = "%1\$s 승차 · %2\$s 하차",
    val movingRideTimes: String = "%1\$s 승차 · %2\$s 하차 예정",
    val taxiTimes: String = "%1\$s 탑승 · %2\$s 하차",
    val movingTaxiTimes: String = "%1\$s 탑승 · %2\$s 하차 예정",
    val summaryArrow: String = " → ",
    val recommendedStartCaption: String = "권장 출발 시간",
    val recommendedStartNote: String = "(%1\$s에서 출발 시)",
    val arrivalCaption: String = "도착 예정",
    val minutesBeforeMeeting: String = "약속 %1\$d분 전",
    val minutesAfterMeeting: String = "약속 %1\$d분 후",
    val justInTime: String = "약속 시각에 도착",
    val estimateTitle: String = "도착 예정 %1\$s",
    val estimateNoteEarly: String = "약속 %1\$s · %2\$d분 여유",
    val estimateNoteLate: String = "약속 %1\$s · %2\$d분 늦음",
    val estimateNoteJustInTime: String = "약속 %1\$s · 여유 없음",
    val movingTitle: String = "나 · %1\$s 이동 중",
    val movingMapLabel: String = "%1\$s 이동 중",
    val movingSubtitle: String = "%1\$s 도착 · %2\$d분 남음",
    val routeTotal: String = "전체 %1\$d분",
    val movingFootnote: String = "전체 %1\$d분 중 %2\$d분이 지났어요. %3\$d분 후 도착 예정이에요.",
    val nowCaption: String = "현재 시각",
    val remainingNote: String = "%1\$d분 남음",
    val arrivedTitle: String = "나 · 도착 완료",
    val arrivedSubtitle: String = "%1\$s 도착 완료",
    val arrivedSubtitleEarly: String = "%1\$s · 약속 %2\$d분 전 도착",
    val arrivedSubtitleLate: String = "%1\$s · 약속 %2\$d분 후 도착",
    val arrivedSubtitleJustInTime: String = "%1\$s · 정시 도착",
    val arrivedTimeCaption: String = "도착 시각",
    val arrivedPlaceNote: String = "약속 장소 도착",
    val meetingCaption: String = "약속 시각",
    val arrivedNoteEarly: String = "%1\$d분 일찍 도착",
    val arrivedNoteLate: String = "%1\$d분 늦게 도착",
    val arrivedNoteJustInTime: String = "정시 도착",
    val arrivedEstimateTitle: String = "도착 완료 %1\$s",
    val arrivedEstimateNoteEarly: String = "약속 %1\$d분 전 도착",
    val arrivedEstimateNoteLate: String = "약속 %1\$d분 후 도착",
    val arrivedEstimateNoteJustInTime: String = "약속 시각에 도착",
    val friendMovingBus: String = "버스로 이동 중",
    val friendMovingSubway: String = "지하철로 이동 중",
    val friendMovingTaxi: String = "택시로 이동 중",
    val friendMoving: String = "이동 중",
    val friendArrived: String = "도착 완료",
    val friendRemainingSuffix: String = " · %1\$d분 남음",
    val mapRemaining: String = "%1\$d분 후 도착",
    val mapArrived: String = "도착",
    val staleMinutesAgo: String = "%1\$d분 전",
    val staleHoursAgo: String = "%1\$d시간 전",
    val staleCardText: String = "마지막 위치 · %1\$s",
    val restoreLoading: String = "이동 경로를 확인하고 있어요",
    val restoreFailed: String = "이동 경로를 불러오지 못했어요. 눌러서 다시 시도해 주세요.",
    val candidateFastest: String = "가장 빠름",
    val candidateMixed: String = "버스+지하철",
    val candidateTransfer: String = "환승 %1\$d회"
) {
    fun friendMovingText(transport: RouteTransport?): String = when (transport) {
        RouteTransport.BUS -> friendMovingBus
        RouteTransport.SUBWAY -> friendMovingSubway
        RouteTransport.TAXI -> friendMovingTaxi
        null -> friendMoving
    }

    /** 이동 중 문구. 남은 분을 알면 뒤에 "· N분 남음"을 붙인다. */
    fun friendMovingText(transport: RouteTransport?, remainingMinutes: Int?): String {
        val base = friendMovingText(transport)
        return if (remainingMinutes == null) base else base + friendRemainingSuffix.format(remainingMinutes)
    }

    /** 오래된 위치의 경과 시간 문구. 1시간 미만은 "N분 전", 그 이상은 "N시간 전". */
    fun staleAgo(minutes: Int): String =
        if (minutes < 60) staleMinutesAgo.format(minutes) else staleHoursAgo.format(minutes / 60)

    /** 이동 중 친구 카드의 오래된 위치 문구. 예: "마지막 위치 · 12분 전" */
    fun staleCardLine(minutes: Int): String = staleCardText.format(staleAgo(minutes))

    fun transportName(mode: TravelMode): String = when (mode) {
        TravelMode.BUS -> transportBus
        TravelMode.SUBWAY -> transportSubway
        TravelMode.TAXI -> transportTaxi
    }
}

/**
 * minSdk 24에서는 java.time을 쓸 수 없어서 서버 시각 문자열(`yyyy-MM-dd'T'HH:mm:ss`)을
 * [SimpleDateFormat]으로 다룬다. 기기의 시간대를 서버와 같은 한국 시간으로 본다.
 */
internal object RouteTime {
    private const val SERVER_FORMAT = "yyyy-MM-dd'T'HH:mm:ss"
    private const val SERVER_TEXT_LENGTH = 19
    private const val CLOCK_FORMAT = "a h:mm"
    private const val MILLIS_PER_MINUTE = 60_000L

    fun parseServer(value: String?): Long? {
        val text = value?.takeIf { it.length >= SERVER_TEXT_LENGTH }?.take(SERVER_TEXT_LENGTH) ?: return null
        return try {
            SimpleDateFormat(SERVER_FORMAT, Locale.KOREA).parse(text)?.time
        } catch (e: ParseException) {
            null
        }
    }

    /** 오후 4:50 같은 시각 문구. */
    /** 서버에 보낼 시각 문자열(`yyyy-MM-dd'T'HH:mm:ss`). */
    fun formatServer(millis: Long): String = SimpleDateFormat(SERVER_FORMAT, Locale.KOREA).format(Date(millis))

    fun formatClock(millis: Long): String = SimpleDateFormat(CLOCK_FORMAT, Locale.KOREA).format(Date(millis))

    /** 같은 문구 안에서 오전·오후를 한 번만 쓰고 싶을 때 쓰는 4:20 같은 시각. */
    fun formatClockShort(millis: Long): String = SimpleDateFormat("h:mm", Locale.KOREA).format(Date(millis))

    /** `HH:mm` 문자열을 오후 5:00 같은 문구로 바꾼다. 읽을 수 없으면 빈 문자열. */
    fun formatClockText(hhmm: String?): String {
        if (hhmm.isNullOrBlank()) return ""
        return try {
            val parsed = SimpleDateFormat("HH:mm", Locale.KOREA).parse(hhmm.take(5)) ?: return ""
            SimpleDateFormat(CLOCK_FORMAT, Locale.KOREA).format(parsed)
        } catch (e: ParseException) {
            ""
        }
    }

    /** [millis]가 속한 날짜를 `yyyy-MM-dd`로. 약속 날짜와 같은지 비교할 때 쓴다. */
    fun dayOf(millis: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).format(Date(millis))

    /** `yyyy-MM-dd` 날짜가 시작하는 시각(그날 0시). 읽지 못하면 null이다. */
    fun startOfDay(day: String?): Long? {
        val text = day?.takeIf { it.isNotBlank() } ?: return null
        return try {
            SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).parse(text)?.time
        } catch (e: ParseException) {
            null
        }
    }

    fun minutesToMillis(minutes: Int): Long = minutes * MILLIS_PER_MINUTE

    /** [from]에서 [to]까지 분 단위. [to]가 더 나중이면 양수. 초는 버린다. */
    fun minutesBetween(from: Long, to: Long): Long = Math.floorDiv(to - from, MILLIS_PER_MINUTE)
}

/** 서버의 이동수단 후보를 경로 선택 화면(ROU-001-02)의 이동수단 줄로 바꾼다. */
internal fun TravelOptions.toRouteOptions(
    startName: String?,
    labels: RouteTravelLabels
): List<RouteOptionUiState> {
    val appointmentMillis = RouteTime.parseServer(appointmentDateTime)
    val destination = destinationName?.takeIf { it.isNotBlank() }
    // 서버가 같은 이동수단을 여러 번 보내면 한 줄로 묶고, 소요 시간이 짧은 순으로 후보를 만든다. 첫 후보가 기본으로 선택된다.
    return options.groupBy { it.mode }.map { (_, group) ->
        val sorted = group.sortedBy { it.durationMinutes }
        val candidates = sorted.mapIndexed { index, option ->
            option.toRouteOption(appointmentMillis, startName, destination, labels)
                .copy(candidateTag = if (sorted.size > 1) option.candidateTag(index, labels) else null)
        }
        candidates.first().copy(
            candidates = if (candidates.size > 1) candidates else emptyList(),
            candidateIndex = 0
        )
    }
}

/** 후보 옆에 붙이는 짧은 설명. 첫 후보는 "가장 빠름", 나머지는 버스·지하철 혼합이나 환승 횟수를 알려 준다. */
private fun TravelOption.candidateTag(index: Int, labels: RouteTravelLabels): String? {
    if (index == 0) return labels.candidateFastest
    val transit = steps.filter { it.type == TravelStepType.BUS || it.type == TravelStepType.SUBWAY }
    val mixed = transit.any { it.type == TravelStepType.BUS } && transit.any { it.type == TravelStepType.SUBWAY }
    return when {
        mixed -> labels.candidateMixed
        transit.size > 1 -> labels.candidateTransfer.format(transit.size - 1)
        else -> null
    }
}

private fun TravelOption.toRouteOption(
    appointmentMillis: Long?,
    startName: String?,
    destinationName: String?,
    labels: RouteTravelLabels
): RouteOptionUiState {
    val arrivalMillis = RouteTime.parseServer(estimatedArrivalTime)
    val startMillis = arrivalMillis?.let { it - RouteTime.minutesToMillis(durationMinutes) }
    val summary = when {
        mode == TravelMode.TAXI ->
            "${labels.walkNone}${labels.summaryArrow}${labels.stepTaxi.format(durationMinutes)}"
        steps.isEmpty() -> labels.durationMinutes.format(durationMinutes)
        else -> steps.joinToString(labels.summaryArrow) { it.label(labels) }
    }
    val summarySegments = if (mode == TravelMode.TAXI) {
        emptyList()
    } else {
        steps.map { step ->
            val duration = labels.durationMinutes.format(step.minutes)
            RouteSummarySegment(
                step.label(labels).removeSuffix(duration).trimEnd(),
                duration,
                step.type == TravelStepType.BUS || step.type == TravelStepType.SUBWAY
            )
        }
    }
    val recommendedStart = appointmentMillis?.minus(RouteTime.minutesToMillis(durationMinutes))
    val gap = if (appointmentMillis != null && arrivalMillis != null) {
        RouteTime.minutesBetween(arrivalMillis, appointmentMillis)
    } else {
        null
    }
    return RouteOptionUiState(
        transport = mode.toRouteTransport(),
        title = labels.transportName(mode),
        durationLabel = labels.durationMinutes.format(durationMinutes),
        summary = summary,
        summarySegments = summarySegments,
        steps = buildRouteSteps(
            steps, mode, durationMinutes, startMillis, startName, destinationName, labels, moving = false
        ),
        timeSummary = if (recommendedStart != null && arrivalMillis != null && gap != null) {
            RouteTimeSummaryUiState(
                startCaption = labels.recommendedStartCaption,
                startTime = RouteTime.formatClock(recommendedStart),
                startNote = startName?.let { labels.recommendedStartNote.format(it) }.orEmpty(),
                endCaption = labels.arrivalCaption,
                endTime = RouteTime.formatClock(arrivalMillis),
                endNote = gap.meetingGapNote(labels)
            )
        } else {
            null
        },
        durationMinutes = durationMinutes,
        estimateTitle = arrivalMillis?.let { labels.estimateTitle.format(RouteTime.formatClock(it)) },
        estimateNote = estimateNote(appointmentMillis, gap, labels),
        travelSteps = steps,
        startName = startName,
        destinationName = destinationName,
        path = path
    )
}

/**
 * 이동 경로 상세의 구간 목록(Figma ROU-001-02 / 03). 시작 시각([startMillis])부터 구간 시간을 이어 붙여
 * 구간마다 시간 문구를 만든다. 택시는 출발 → 택시 → 도착으로 보여 주고, 대중교통은 서버가 준 구간 그대로 보여 준다.
 * 이동 중([moving])이면 하차 시각 뒤에 "예정"을 붙이고 도보는 시각 범위로 보여 준다.
 */
internal fun buildRouteSteps(
    steps: List<TravelStep>,
    mode: TravelMode,
    durationMinutes: Int,
    startMillis: Long?,
    startName: String?,
    destinationName: String?,
    labels: RouteTravelLabels,
    moving: Boolean
): List<RouteStepUiState> {
    fun times(template: String, from: Long?, to: Long?): String =
        if (from != null && to != null) {
            template.format(RouteTime.formatClock(from), RouteTime.formatClockShort(to))
        } else {
            ""
        }

    if (mode == TravelMode.TAXI) {
        if (steps.isEmpty()) return emptyList()
        val end = startMillis?.plus(RouteTime.minutesToMillis(durationMinutes))
        return listOf(
            RouteStepUiState(
                kind = RouteStepKind.START,
                title = labels.stepStart,
                description = startName?.let { labels.startDescription.format(it) }.orEmpty(),
                timeLabel = startMillis?.let { labels.startTime.format(RouteTime.formatClock(it)) }.orEmpty()
            ),
            RouteStepUiState(
                kind = RouteStepKind.TAXI,
                title = labels.stepTaxi.format(durationMinutes),
                description = labels.stepTaxiDescription,
                timeLabel = times(if (moving) labels.movingTaxiTimes else labels.taxiTimes, startMillis, end)
            ),
            RouteStepUiState(
                kind = RouteStepKind.ARRIVAL,
                title = labels.stepArrival,
                description = destinationName.orEmpty(),
                timeLabel = end?.let { labels.arrivalTime.format(RouteTime.formatClock(it)) }.orEmpty()
            )
        )
    }

    var cursor = startMillis
    return steps.mapIndexed { index, step ->
        val from = cursor
        val to = from?.plus(RouteTime.minutesToMillis(step.minutes))
        cursor = to
        val next = steps.getOrNull(index + 1)
        val boardsNext = next?.type == TravelStepType.BUS || next?.type == TravelStepType.SUBWAY
        val description: String
        val timeLabel: String
        when (step.type) {
            TravelStepType.WALK -> {
                description = when {
                    boardsNext && next?.type == TravelStepType.SUBWAY -> labels.walkToStationDescription
                    boardsNext -> labels.walkToStopDescription
                    else -> labels.walkToDestinationDescription
                }
                timeLabel = when {
                    moving -> times(labels.stepTimeRange, from, to)
                    boardsNext -> times(labels.walkBoardTimes, from, to)
                    else -> times(labels.walkArriveTimes, from, to)
                }
            }
            TravelStepType.BUS, TravelStepType.SUBWAY -> {
                val line = step.name
                description = when {
                    step.type == TravelStepType.BUS && line != null -> labels.stepBusDescriptionNamed.format(line)
                    step.type == TravelStepType.BUS -> labels.stepBusDescription
                    line != null -> labels.stepSubwayDescriptionNamed.format(line)
                    else -> labels.stepSubwayDescription
                }
                timeLabel = times(if (moving) labels.movingRideTimes else labels.rideTimes, from, to)
            }
            TravelStepType.TAXI -> {
                description = labels.stepTaxiDescription
                timeLabel = times(if (moving) labels.movingTaxiTimes else labels.taxiTimes, from, to)
            }
            TravelStepType.OTHER -> {
                description = labels.stepOtherDescription
                timeLabel = times(labels.stepTimeRange, from, to)
            }
        }
        RouteStepUiState(
            kind = step.toRouteStepKind(),
            title = step.label(labels),
            description = description,
            timeLabel = timeLabel
        )
    }
}

/** 도착지 카드 오른쪽 두 번째 줄. [gap]은 도착 예정에서 약속 시각까지 분(양수면 여유). 모르면 null. */
internal fun estimateNote(appointmentMillis: Long?, gap: Long?, labels: RouteTravelLabels): String? {
    if (appointmentMillis == null || gap == null) return null
    val meeting = RouteTime.formatClock(appointmentMillis)
    return when {
        gap > 0 -> labels.estimateNoteEarly.format(meeting, gap.toInt())
        gap < 0 -> labels.estimateNoteLate.format(meeting, (-gap).toInt())
        else -> labels.estimateNoteJustInTime.format(meeting)
    }
}

private fun Long.meetingGapNote(labels: RouteTravelLabels): String = when {
    this > 0 -> labels.minutesBeforeMeeting.format(toInt())
    this < 0 -> labels.minutesAfterMeeting.format((-this).toInt())
    else -> labels.justInTime
}

private fun TravelMode.toRouteTransport(): RouteTransport = when (this) {
    TravelMode.BUS -> RouteTransport.BUS
    TravelMode.SUBWAY -> RouteTransport.SUBWAY
    TravelMode.TAXI -> RouteTransport.TAXI
}

internal fun RouteTransport.toTravelMode(): TravelMode = when (this) {
    RouteTransport.BUS -> TravelMode.BUS
    RouteTransport.SUBWAY -> TravelMode.SUBWAY
    RouteTransport.TAXI -> TravelMode.TAXI
}

private fun TravelStep.label(labels: RouteTravelLabels): String = when {
    type == TravelStepType.BUS && name != null -> labels.stepBusNamed.format(name, minutes)
    type == TravelStepType.SUBWAY && name != null -> labels.stepSubwayNamed.format(name, minutes)
    else -> when (type) {
        TravelStepType.WALK -> labels.stepWalk
        TravelStepType.BUS -> labels.stepBus
        TravelStepType.SUBWAY -> labels.stepSubway
        TravelStepType.TAXI -> labels.stepTaxi
        TravelStepType.OTHER -> labels.stepOther
    }.format(minutes)
}

private fun TravelStep.toRouteStepKind(): RouteStepKind = when (type) {
    TravelStepType.BUS -> RouteStepKind.BUS
    TravelStepType.SUBWAY -> RouteStepKind.SUBWAY
    TravelStepType.TAXI -> RouteStepKind.TAXI
    else -> RouteStepKind.WALK
}

/**
 * 출발한 시각([departedAt])과 지금([now])으로 약속 이동 단계(ROU-001-03)의 값을 만든다.
 * 도착까지 1분 이하로 남으면 "도착" 버튼을 켜고, 한 번 켜진 버튼은 도착하기 전까지 끄지 않는다.
 * 서버가 실시간 위치로 다시 계산한 도착 예정 시각([serverArrivalMillis])을 받았으면 그 시각을 기준으로 한다.
 */
internal fun RouteOptionUiState.toMoving(
    departedAt: Long,
    now: Long,
    labels: RouteTravelLabels,
    canArriveAlready: Boolean = false,
    serverArrivalMillis: Long? = null
): RouteMovingUiState {
    val arrival = serverArrivalMillis ?: (departedAt + RouteTime.minutesToMillis(durationMinutes))
    val remaining = ((arrival - now + 59_999L) / 60_000L).coerceAtLeast(0L).toInt()
    val elapsed = (durationMinutes - remaining).coerceIn(0, durationMinutes)
    val arrivalClock = RouteTime.formatClock(arrival)
    val movingSteps = if (travelSteps.isNotEmpty()) {
        buildRouteSteps(
            travelSteps, transport.toTravelMode(), durationMinutes, departedAt,
            startName, destinationName, labels, moving = true
        )
    } else {
        steps
    }
    return RouteMovingUiState(
        myTransport = transport,
        myTitle = labels.movingTitle.format(title),
        myMapLabel = labels.movingMapLabel.format(title),
        mySubtitle = labels.movingSubtitle.format(arrivalClock, remaining),
        routeTotalLabel = labels.routeTotal.format(durationMinutes),
        steps = movingSteps,
        footnote = labels.movingFootnote.format(durationMinutes, elapsed, remaining),
        timeSummary = RouteTimeSummaryUiState(
            startCaption = labels.nowCaption,
            startTime = RouteTime.formatClock(now),
            startNote = labels.movingMapLabel.format(title),
            endCaption = labels.arrivalCaption,
            endTime = arrivalClock,
            endNote = labels.remainingNote.format(remaining)
        ),
        canArrive = canArriveAlready || remaining <= 1,
        remainingMinutes = remaining
    )
}

/**
 * 도착을 마친 뒤의 약속 이동 값. 약속 시각([appointmentMillis])을 알면 얼마나 일찍·늦게 도착했는지도 보여 준다.
 */
internal fun RouteMovingUiState.toArrived(
    now: Long,
    appointmentMillis: Long?,
    labels: RouteTravelLabels
): RouteMovingUiState {
    val clock = RouteTime.formatClock(now)
    val gap = appointmentMillis?.let { RouteTime.minutesBetween(now, it) }
    return copy(
        myTitle = labels.arrivedTitle,
        mySubtitle = when {
            gap == null -> labels.arrivedSubtitle.format(clock)
            gap > 0 -> labels.arrivedSubtitleEarly.format(clock, gap.toInt())
            gap < 0 -> labels.arrivedSubtitleLate.format(clock, (-gap).toInt())
            else -> labels.arrivedSubtitleJustInTime.format(clock)
        },
        canArrive = false,
        hasArrived = true,
        timeSummary = RouteTimeSummaryUiState(
            startCaption = labels.arrivedTimeCaption,
            startTime = clock,
            startNote = labels.arrivedPlaceNote,
            endCaption = if (appointmentMillis != null) labels.meetingCaption else timeSummary.endCaption,
            endTime = appointmentMillis?.let { RouteTime.formatClock(it) } ?: timeSummary.endTime,
            endNote = when {
                gap == null -> ""
                gap > 0 -> labels.arrivedNoteEarly.format(gap.toInt())
                gap < 0 -> labels.arrivedNoteLate.format((-gap).toInt())
                else -> labels.arrivedNoteJustInTime
            }
        )
    )
}

/** 도착을 마친 뒤 도착지 카드 오른쪽 두 번째 줄. 약속 시각을 모르면 빈 문자열. */
internal fun arrivedEstimateNote(now: Long, appointmentMillis: Long?, labels: RouteTravelLabels): String {
    val gap = appointmentMillis?.let { RouteTime.minutesBetween(now, it) } ?: return ""
    return when {
        gap > 0 -> labels.arrivedEstimateNoteEarly.format(gap.toInt())
        gap < 0 -> labels.arrivedEstimateNoteLate.format((-gap).toInt())
        else -> labels.arrivedEstimateNoteJustInTime
    }
}
