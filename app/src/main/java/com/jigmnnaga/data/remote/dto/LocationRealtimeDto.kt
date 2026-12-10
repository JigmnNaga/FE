package com.jigmnnaga.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class LocationSendRequestDto(val latitude: Double, val longitude: Double)

/** `/sub/appointments/{id}/location` */
@Serializable
data class LocationBroadcastDto(
    val memberId: Long,
    val latitude: Double,
    val longitude: Double,
    val departureStatus: String? = null,
    val updatedAt: String? = null
)

/** `/sub/appointments/{id}/eta` */
@Serializable
data class EtaBroadcastDto(
    val memberId: Long,
    val estimatedArrivalTime: String? = null,
    val remainingMinutes: Int? = null,
    val calculatedAt: String? = null,
    val expectedLatenessMinutes: Int? = null,
    val isExpectedLate: Boolean? = null
)

/** `/sub/appointments/{id}/arrival` */
@Serializable
data class ArrivalBroadcastDto(
    val memberId: Long,
    val arrivedAt: String? = null
)

/** `/sub/appointments/{id}/departure` */
@Serializable
data class DepartureBroadcastDto(
    val memberId: Long,
    val departedAt: String? = null
)

/** `/sub/appointments/{id}/location-end` */
@Serializable
data class LocationSharingEndedDto(
    val memberId: Long,
    val reason: String? = null,
    val endedAt: String? = null
)

/** `GET /api/v1/appointments/{id}/locations` — 지금 지도에 그릴 수 있는 참여자(나 포함)만 온다. */
@Serializable
data class LocationSnapshotDto(
    val members: List<LocationSnapshotMemberDto>? = null
)

@Serializable
data class LocationSnapshotMemberDto(
    val memberId: Long,
    val latitude: Double,
    val longitude: Double,
    val updatedAt: String? = null,
    val estimatedArrivalTime: String? = null,
    val remainingMinutes: Int? = null,
    val calculatedAt: String? = null,
    val expectedLatenessMinutes: Int? = null,
    val isExpectedLate: Boolean? = null
)
