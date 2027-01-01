package com.jigmnnaga.data.remote.api

import com.jigmnnaga.data.remote.dto.ApiResponse
import com.jigmnnaga.data.remote.dto.DepartureLocationRequestDto
import com.jigmnnaga.data.remote.dto.DepartureRequestDto
import com.jigmnnaga.data.remote.dto.LocationSnapshotDto
import com.jigmnnaga.data.remote.dto.TravelModeRequestDto
import com.jigmnnaga.data.remote.dto.TravelOptionsDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface TravelApi {

    @PUT("api/v1/appointments/{appointmentId}/travel/departure-location")
    suspend fun registerDepartureLocation(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Body request: DepartureLocationRequestDto
    ): Response<Unit>

    /** 지금 지도에 그릴 수 있는 참여자(출발했고, 위치 공유 중이며, 최근 10분 안에 위치를 보낸 사람. 나 포함)의 위치와 도착 예정. */
    @GET("api/v1/appointments/{appointmentId}/locations")
    suspend fun getLocations(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long
    ): Response<ApiResponse<LocationSnapshotDto>>

    @GET("api/v1/appointments/{appointmentId}/travel/options")
    suspend fun getTravelOptions(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        /** true이면 버스·지하철을 각각 최대 3개 후보로 받는다. 생략하면 이동수단마다 대표 경로 하나만 온다. */
        @Query("includeAlternatives") includeAlternatives: Boolean
    ): Response<ApiResponse<TravelOptionsDto>>

    /** 미리 등록한 내 출발 위치에서 약속 장소까지 이동수단별 경로를 조회한다. 출발한 뒤에도 쓸 수 있다. */
    @GET("api/v1/appointments/{appointmentId}/travel/estimated-time")
    suspend fun getEstimatedTime(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long
    ): Response<ApiResponse<TravelOptionsDto>>

    @PUT("api/v1/appointments/{appointmentId}/travel/mode")
    suspend fun selectTravelMode(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Body request: TravelModeRequestDto
    ): Response<Unit>

    /** 현재 위치 없이 출발을 알린다. 응답의 `data`는 null이라 본문은 읽지 않는다. */
    @POST("api/v1/appointments/{appointmentId}/travel/departure")
    suspend fun depart(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long
    ): Response<ResponseBody>

    /** 현재 위치와 함께 출발을 알린다. 서버가 그 위치 기준으로 계산한 예상 소요 시간과 도착 예정 시각을 돌려준다. */
    @POST("api/v1/appointments/{appointmentId}/travel/departure")
    suspend fun departFromLocation(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Body request: DepartureRequestDto
    ): Response<ResponseBody>
}
