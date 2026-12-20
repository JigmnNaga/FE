package com.jigmnnaga.domain.model

/** 위치 공유 중인 멤버의 출발 상태. 모르는 값은 [UNKNOWN]으로 받는다. */
enum class MemberDepartureStatus { BEFORE_DEPARTURE, DEPARTED, ARRIVED, UNKNOWN }

/** 멤버 한 명의 최신 위치. 시각은 서버 문자열(`yyyy-MM-dd'T'HH:mm:ss`) 그대로 둔다. */
data class MemberLocationUpdate(
    val memberId: Long,
    val latitude: Double,
    val longitude: Double,
    val departureStatus: MemberDepartureStatus,
    val updatedAt: String? = null
)

/** 멤버 한 명의 도착 예정 정보. 서버가 30초 간격으로, 도착하기 전에만 보낸다. */
data class MemberEtaUpdate(
    val memberId: Long,
    val estimatedArrivalTime: String? = null,
    val remainingMinutes: Int? = null,
    val calculatedAt: String? = null,
    val expectedLatenessMinutes: Int? = null,
    val isExpectedLate: Boolean? = null
)

/** 멤버가 출발했다. 서버가 출발을 받아들이는 즉시 보낸다. */
data class MemberDeparture(
    val memberId: Long,
    val departedAt: String? = null
)

/** 멤버가 약속 장소에 도착했다. */
data class MemberArrival(
    val memberId: Long,
    val arrivedAt: String? = null
)

/**
 * [SETTING_DISABLED]는 마이페이지에서 위치 공유를 끄거나 공유 범위를 "공유 안 함"으로 바꿔 끝났다는 뜻이다.
 * [APPOINTMENT_ENDED]는 약속 시각 + 1시간이 지나서, [APPOINTMENT_CANCELED]는 약속이 취소되어 끝났다는 뜻이다.
 */
enum class LocationShareEndReason {
    ARRIVED,
    USER_REQUEST,
    SETTING_DISABLED,
    APPOINTMENT_ENDED,
    APPOINTMENT_CANCELED,
    UNKNOWN
}

/** 멤버의 위치 공유가 끝났다. */
data class LocationShareEnd(
    val memberId: Long,
    val reason: LocationShareEndReason,
    val endedAt: String? = null
)

/** 내 위치를 보냈을 때 서버가 거절한 이유. */
enum class LocationShareError {
    /** 출발하기 전이다. */
    NOT_DEPARTED,

    /** 이 약속의 위치 공유가 꺼져 있다. */
    SHARING_STOPPED,

    /** 마이페이지에서 위치 공유를 끄거나 공유 범위를 "공유 안 함"으로 두어 서버가 거절했다. */
    SETTING_DISABLED,

    /** 약속이 끝나서(약속 시각 + 1시간) 위치 공유가 종료됐다. 더 보내도 계속 거절된다. */
    SHARING_ENDED,

    /** 1초 안에 다시 보냈다. 다음 갱신에서 자연히 해소된다. */
    TOO_FREQUENT,

    /** 그 밖의 이유(참여자가 아니거나 약속이 취소됨, 좌표 오류 등). */
    OTHER
}

/**
 * 약속방에 들어올 때 서버에서 한 번 받는 참여자의 최신 위치와 도착 예정.
 * 서버는 출발했고 위치 공유 중인 참여자만 보내므로 [location]의 출발 상태는 항상 [MemberDepartureStatus.DEPARTED]다.
 * 도착 예정이 아직 계산되지 않았으면 [eta]는 null이다.
 */
data class MemberLocationSnapshot(
    val location: MemberLocationUpdate,
    val eta: MemberEtaUpdate? = null
)
