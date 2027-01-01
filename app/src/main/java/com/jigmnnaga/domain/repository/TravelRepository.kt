package com.jigmnnaga.domain.repository

import com.jigmnnaga.domain.model.DepartureEstimate
import com.jigmnnaga.domain.model.MemberLocationSnapshot
import com.jigmnnaga.domain.model.TravelMode
import com.jigmnnaga.domain.model.TravelOptions
import com.jigmnnaga.domain.model.TravelResult

interface TravelRepository {
    /** 내 출발 위치로 쓸 이름과 좌표를 약속에 등록한다. */
    suspend fun registerDepartureLocation(
        appointmentId: Long,
        name: String,
        latitude: Double,
        longitude: Double
    ): TravelResult<Unit>

    /** 주어진 위치에서 약속 장소까지 가는 이동수단별 대표 경로를 조회한다. */
    suspend fun getTravelOptions(
        appointmentId: Long,
        latitude: Double,
        longitude: Double
    ): TravelResult<TravelOptions>

    /** 미리 등록한 내 출발 위치에서 약속 장소까지 가는 이동수단별 경로를 조회한다. 출발한 뒤 다시 들어왔을 때 이동 경로를 복원하는 데 쓴다. */
    suspend fun getEstimatedTime(appointmentId: Long): TravelResult<TravelOptions>

    /** 약속방에 들어올 때 지도에 바로 그릴 수 있는 참여자(나 포함)의 최신 위치와 도착 예정을 조회한다. */
    suspend fun getLocations(appointmentId: Long): TravelResult<List<MemberLocationSnapshot>>

    /** 가려는 이동수단과 그 예상 소요 시간(분)을 저장한다. */
    suspend fun selectTravelMode(
        appointmentId: Long,
        mode: TravelMode,
        durationMinutes: Int
    ): TravelResult<Unit>

    /**
     * 출발 상태로 바꾼다. 현재 위치([latitude], [longitude])를 함께 보내면 서버가 그 위치 기준으로 계산한
     * 예상 소요 시간과 도착 예정 시각을 돌려준다. 위치를 보내지 않으면 기존처럼 출발만 알린다.
     */
    suspend fun depart(
        appointmentId: Long,
        latitude: Double? = null,
        longitude: Double? = null
    ): TravelResult<DepartureEstimate>
}
