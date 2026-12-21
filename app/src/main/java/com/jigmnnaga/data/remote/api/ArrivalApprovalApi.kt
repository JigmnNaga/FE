package com.jigmnnaga.data.remote.api

import com.jigmnnaga.data.remote.dto.ApiResponse
import com.jigmnnaga.data.remote.dto.ArrivalApprovalCooldownDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalCreatedDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalDetailDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalRequestDto
import com.jigmnnaga.data.remote.dto.ArrivalApproveRequestDto
import com.jigmnnaga.data.remote.dto.MyLatestArrivalApprovalDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** 수동 도착 승인. 기존 `POST .../travel/arrival`은 서버에서 비활성화(`MANUAL_ARRIVAL_DISABLED`)되어 이 API로 바뀌었다. */
interface ArrivalApprovalApi {

    @POST("api/v1/appointments/{appointmentId}/arrival-approvals")
    suspend fun request(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Body request: ArrivalApprovalRequestDto
    ): Response<ApiResponse<ArrivalApprovalCreatedDto>>

    /** 승인을 기다리는(PENDING) 요청만 준다. */
    @GET("api/v1/appointments/{appointmentId}/arrival-approvals")
    suspend fun getPending(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long
    ): Response<ApiResponse<List<ArrivalApprovalDto>>>

    @POST("api/v1/appointments/{appointmentId}/arrival-approvals/{approvalId}/approve")
    suspend fun approve(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Path("approvalId") approvalId: Long,
        @Body request: ArrivalApproveRequestDto
    ): Response<Unit>

    @POST("api/v1/appointments/{appointmentId}/arrival-approvals/{approvalId}/reject")
    suspend fun reject(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Path("approvalId") approvalId: Long
    ): Response<Unit>

    /** [type](ARRIVAL·CORRECTION) 요청이 거절된 뒤 다시 요청할 수 있는 시각. */
    @GET("api/v1/appointments/{appointmentId}/arrival-approvals/cooldown")
    suspend fun getCooldown(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Query("type") type: String
    ): Response<ApiResponse<ArrivalApprovalCooldownDto>>

    /** 내 가장 최근 요청. 요청한 적이 없으면 `data`가 null이다. */
    @GET("api/v1/appointments/{appointmentId}/arrival-approvals/my-latest")
    suspend fun getMyLatest(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long
    ): Response<ApiResponse<MyLatestArrivalApprovalDto>>

    @GET("api/v1/appointments/{appointmentId}/arrival-approvals/{approvalId}")
    suspend fun getApproval(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Path("approvalId") approvalId: Long
    ): Response<ApiResponse<ArrivalApprovalDetailDto>>

    @DELETE("api/v1/appointments/{appointmentId}/arrival-approvals/{approvalId}")
    suspend fun cancel(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Path("approvalId") approvalId: Long
    ): Response<Unit>
}
