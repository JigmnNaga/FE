package com.jigmnnaga.data.remote.api

import com.jigmnnaga.data.remote.dto.ApiResponse
import com.jigmnnaga.data.remote.dto.ArrivalApprovalCreatedDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalDto
import com.jigmnnaga.data.remote.dto.ArrivalApprovalRequestDto
import com.jigmnnaga.data.remote.dto.ArrivalApproveRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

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

    @DELETE("api/v1/appointments/{appointmentId}/arrival-approvals/{approvalId}")
    suspend fun cancel(
        @Header("Authorization") authorization: String?,
        @Path("appointmentId") appointmentId: Long,
        @Path("approvalId") approvalId: Long
    ): Response<Unit>
}
