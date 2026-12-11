package com.jigmnnaga.data.remote.api

import com.jigmnnaga.data.remote.dto.ApiResponse
import com.jigmnnaga.data.remote.dto.DepartureLocationRequestDto
import com.jigmnnaga.data.remote.dto.LocationSnapshotDto
import com.jigmnnaga.data.remote.dto.TravelModeRequestDto
import com.jigmnnaga.data.remote.dto.TravelOptionsDto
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
        @Query("longitude") longitude: Double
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

    @POST("api/v1/appointments/{appointmentId}/travel/departure")
    suspend fun depart(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long
    ): Response<Unit>

    @POST("api/v1/appointments/{appointmentId}/travel/arrival")
    suspend fun arrive(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long
    ): Response<Unit>
}
