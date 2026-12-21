package com.jigmnnaga.data.repository

import com.jigmnnaga.core.datastore.TokenManager
import com.jigmnnaga.data.mapper.toDomain
import com.jigmnnaga.data.remote.api.ArrivalApprovalApi
import com.jigmnnaga.data.remote.dto.ApiErrorBody
import com.jigmnnaga.data.remote.dto.ArrivalApprovalRequestDto
import com.jigmnnaga.data.remote.dto.ArrivalApproveRequestDto
import com.jigmnnaga.domain.model.ArrivalApproval
import com.jigmnnaga.domain.model.ArrivalApprovalCooldown
import com.jigmnnaga.domain.model.ArrivalApprovalDetail
import com.jigmnnaga.domain.model.ArrivalApprovalType
import com.jigmnnaga.domain.model.MyLatestArrivalApproval
import com.jigmnnaga.domain.model.TravelRejectReason
import com.jigmnnaga.domain.model.TravelResult
import com.jigmnnaga.domain.repository.ArrivalApprovalRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class ArrivalApprovalRepositoryImpl @Inject constructor(
    private val api: ArrivalApprovalApi,
    private val tokenManager: TokenManager,
    private val json: Json
) : ArrivalApprovalRepository {

    override suspend fun requestArrival(appointmentId: Long): TravelResult<Long> = request(
        call = { auth -> api.request(auth, appointmentId, ArrivalApprovalRequestDto(type = TYPE_ARRIVAL)) },
        onSuccess = { response -> createdId(response.body()?.data?.approvalId) }
    )

    override suspend fun requestCorrection(
        appointmentId: Long,
        targetMemberId: Long,
        proposedArrivedAt: String
    ): TravelResult<Long> = request(
        call = { auth ->
            api.request(
                auth,
                appointmentId,
                ArrivalApprovalRequestDto(
                    type = TYPE_CORRECTION,
                    targetMemberId = targetMemberId,
                    proposedArrivedAt = proposedArrivedAt
                )
            )
        },
        onSuccess = { response -> createdId(response.body()?.data?.approvalId) }
    )

    override suspend fun getPendingApprovals(appointmentId: Long): TravelResult<List<ArrivalApproval>> = request(
        call = { auth -> api.getPending(auth, appointmentId) },
        onSuccess = { response ->
            TravelResult.Success(response.body()?.data.orEmpty().map { it.toDomain() })
        }
    )

    override suspend fun approve(appointmentId: Long, approvalId: Long, arrivedAt: String?): TravelResult<Unit> =
        request(
            call = { auth -> api.approve(auth, appointmentId, approvalId, ArrivalApproveRequestDto(arrivedAt)) },
            onSuccess = { TravelResult.Success(Unit) }
        )

    override suspend fun reject(appointmentId: Long, approvalId: Long): TravelResult<Unit> = request(
        call = { auth -> api.reject(auth, appointmentId, approvalId) },
        onSuccess = { TravelResult.Success(Unit) }
    )

    override suspend fun cancel(appointmentId: Long, approvalId: Long): TravelResult<Unit> = request(
        call = { auth -> api.cancel(auth, appointmentId, approvalId) },
        onSuccess = { TravelResult.Success(Unit) }
    )

    override suspend fun getCooldown(
        appointmentId: Long,
        type: ArrivalApprovalType
    ): TravelResult<ArrivalApprovalCooldown> = request(
        call = { auth ->
            api.getCooldown(auth, appointmentId, if (type == ArrivalApprovalType.CORRECTION) TYPE_CORRECTION else TYPE_ARRIVAL)
        },
        onSuccess = { response -> TravelResult.Success(response.body()?.data?.toDomain() ?: ArrivalApprovalCooldown()) }
    )

    override suspend fun getApproval(appointmentId: Long, approvalId: Long): TravelResult<ArrivalApprovalDetail> =
        request(
            call = { auth -> api.getApproval(auth, appointmentId, approvalId) },
            onSuccess = { response ->
                response.body()?.data?.toDomain()
                    ?.let { TravelResult.Success(it) }
                    ?: TravelResult.Failure(retryable = false)
            }
        )

    override suspend fun getMyLatest(appointmentId: Long): TravelResult<MyLatestArrivalApproval?> = request(
        call = { auth -> api.getMyLatest(auth, appointmentId) },
        onSuccess = { response -> TravelResult.Success(response.body()?.data?.toDomain()) }
    )

    private fun createdId(id: Long?): TravelResult<Long> =
        id?.let { TravelResult.Success(it) } ?: TravelResult.Failure(retryable = false)

    private suspend fun <R, T> request(
        call: suspend (authorization: String) -> Response<R>,
        onSuccess: (Response<R>) -> TravelResult<T>
    ): TravelResult<T> {
        val token = tokenManager.accessToken.first()
        if (token.isNullOrBlank()) return TravelResult.LoginRequired

        return try {
            val response = call("Bearer $token")
            if (response.isSuccessful) {
                onSuccess(response)
            } else {
                val code = response.errorBody()?.string()?.let(::parseErrorCode)
                mapArrivalApprovalError(response.code(), code)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            TravelResult.Failure(retryable = true)
        } catch (e: Exception) {
            TravelResult.Failure(retryable = false)
        }
    }

    private fun parseErrorCode(body: String): String? = try {
        json.decodeFromString(ApiErrorBody.serializer(), body).code
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val TYPE_ARRIVAL = "ARRIVAL"
        const val TYPE_CORRECTION = "CORRECTION"
    }
}

/**
 * 도착 승인 API 오류(BE `ErrorCode`). 이미 처리된 요청(409 `ARRIVAL_APPROVAL_NOT_PENDING`)과
 * 없거나 다른 약속 소속인 요청(404 `ARRIVAL_APPROVAL_NOT_FOUND`)은 [TravelRejectReason.APPROVAL_NOT_PENDING]으로 본다.
 * 나머지는 이동 API와 같은 규칙을 따른다(403 `NOT_APPOINTMENT_PARTICIPANT`는 참여자가 아님).
 */
internal fun mapArrivalApprovalError(httpStatus: Int, errorCode: String?): TravelResult<Nothing> = when (errorCode) {
    "ARRIVAL_APPROVAL_NOT_PENDING", "ARRIVAL_APPROVAL_NOT_FOUND" ->
        TravelResult.Rejected(TravelRejectReason.APPROVAL_NOT_PENDING)
    "ARRIVAL_APPROVAL_ALREADY_PENDING" -> TravelResult.Rejected(TravelRejectReason.APPROVAL_ALREADY_PENDING)
    "ARRIVAL_APPROVAL_COOLDOWN" -> TravelResult.Rejected(TravelRejectReason.APPROVAL_COOLDOWN)
    "ARRIVAL_APPROVAL_NO_APPROVER" -> TravelResult.Rejected(TravelRejectReason.APPROVAL_NO_APPROVER)
    else -> mapTravelError(httpStatus, errorCode)
}
