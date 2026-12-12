package com.jigmnnaga.data.repository

import com.jigmnnaga.core.datastore.CachedProfile
import com.jigmnnaga.core.datastore.ProfileCache
import com.jigmnnaga.core.datastore.TokenManager
import com.jigmnnaga.data.mapper.toDomain
import com.jigmnnaga.data.remote.api.MemberApi
import com.jigmnnaga.data.remote.dto.ApiErrorBody
import com.jigmnnaga.data.remote.dto.ProfileImageUploadUrlRequestDto
import com.jigmnnaga.data.remote.dto.ProfileUpdateRequestDto
import com.jigmnnaga.domain.model.MyProfile
import com.jigmnnaga.domain.model.ProfileImageUploadUrlResult
import com.jigmnnaga.domain.model.ProfileResult
import com.jigmnnaga.domain.model.ProfileUpdateResult
import com.jigmnnaga.domain.model.StatsResult
import com.jigmnnaga.domain.repository.MypageRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

class MypageRepositoryImpl @Inject constructor(
    private val api: MemberApi,
    private val tokenManager: TokenManager,
    private val profileCache: ProfileCache,
    private val json: Json,
    private val okHttpClient: OkHttpClient
) : MypageRepository {

    /**
     * 마지막 명시적 캐시 쓰기 시점 (nanoTime).
     * 프로필 수정/사진 변경·삭제 성공 시 갱신된다.
     * [getMyProfile] 조회 결과는 이 시점보다 나중에 시작된 경우에만 캐시에 쓴다.
     */
    private val lastExplicitWriteNano = AtomicLong(Long.MIN_VALUE)

    /**
     * 인메모리 프로필 상태.
     * [saveToCache] 호출 시 DataStore 저장과 동시에 갱신되어, DataStore 저장 실패 시에도
     * 화면이 최신 프로필을 즉시 반영할 수 있도록 한다.
     * memberId 비교가 있으므로 별도 초기화 없이 null 유지해도 보안상 안전하다.
     */
    private val _inMemoryProfile = MutableStateFlow<CachedProfile?>(null)

    /**
     * 현재 로그인 회원의 프로필 캐시 상태를 연속으로 방출한다.
     *
     * - [TokenManager.memberId]와 인메모리 상태·[ProfileCache.flow]를 결합한다.
     * - 인메모리 상태가 우선하며, 없으면 DataStore 캐시를 사용한다.
     * - memberId가 null이거나 캐시의 memberId와 다르면 null을 방출한다.
     *   (로그아웃·계정 전환 시 이전 회원의 프로필이 표시되지 않는다)
     * - [getMyProfile] 또는 프로필 수정 성공 시 인메모리 상태가 즉시 갱신된다.
     */
    override val profileFlow: Flow<MyProfile?> = combine(
        tokenManager.memberId,
        profileCache.flow,
        _inMemoryProfile
    ) { memberId, dataStoreCache, inMemory ->
        // 인메모리 상태 우선, 없으면 DataStore 캐시 사용
        val effective = inMemory ?: dataStoreCache
        if (memberId != null && effective?.memberId == memberId) effective.toMyProfile() else null
    }

    override suspend fun getMyProfile(): ProfileResult {
        val token = tokenManager.accessToken.first()
        if (token.isNullOrBlank()) return ProfileResult.LoginRequired

        // 조회 시작 시점 기록 — 명시적 캐시 쓰기가 이 이후에 발생했으면 덮어쓰지 않는다.
        val fetchStartNano = System.nanoTime()

        return try {
            val response = api.getMyInfo("Bearer $token")
            if (response.isSuccessful) {
                val profile = response.body()?.data?.toDomain()
                    ?: return ProfileResult.Failure(retryable = false)
                // 기존 사용자 호환: memberId가 DataStore에 없으면 응답에서 받아 저장한다
                if (tokenManager.memberId.first() == null) {
                    tokenManager.saveMemberId(profile.memberId)
                }
                // 조회 시작 이후 명시적 쓰기(프로필 수정 등)가 없었을 때만 캐시 갱신
                if (lastExplicitWriteNano.get() <= fetchStartNano) {
                    saveToCache(profile)
                }
                ProfileResult.Success(profile)
            } else {
                val code = response.errorBody()?.string()?.let { parseErrorCode(it) }
                mapProfileError(response.code(), code)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ProfileResult.Failure(retryable = true, isNetworkError = true)
        } catch (e: Exception) {
            ProfileResult.Failure(retryable = false)
        }
    }

    override suspend fun getMyStats(): StatsResult {
        val token = tokenManager.accessToken.first()
        if (token.isNullOrBlank()) return StatsResult.LoginRequired

        return try {
            val response = api.getMyStats("Bearer $token")
            if (response.isSuccessful) {
                val stats = response.body()?.data?.toDomain()
                    ?: return StatsResult.Failure(retryable = false)
                StatsResult.Success(stats)
            } else {
                val code = response.errorBody()?.string()?.let { parseErrorCode(it) }
                mapStatsError(response.code(), code)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            StatsResult.Failure(retryable = true, isNetworkError = true)
        } catch (e: Exception) {
            StatsResult.Failure(retryable = false)
        }
    }

    override suspend fun updateNickname(nickname: String): ProfileUpdateResult {
        return updateProfile(ProfileUpdateRequestDto(nickname = nickname))
    }

    override suspend fun updateProfileFields(nickname: String?, profileColor: String?): ProfileUpdateResult {
        return updateProfile(ProfileUpdateRequestDto(nickname = nickname, profileColor = profileColor))
    }

    override suspend fun getProfileImageUploadUrl(
        contentType: String,
        contentLength: Long
    ): ProfileImageUploadUrlResult {
        val token = tokenManager.accessToken.first()
        if (token.isNullOrBlank()) return ProfileImageUploadUrlResult.LoginRequired

        return try {
            val response = api.getProfileImageUploadUrl(
                "Bearer $token",
                ProfileImageUploadUrlRequestDto(contentType, contentLength)
            )
            if (response.isSuccessful) {
                val data = response.body()?.data
                    ?: return ProfileImageUploadUrlResult.Failure(retryable = false)
                ProfileImageUploadUrlResult.Success(
                    uploadUrl = data.uploadUrl,
                    profileImageKey = data.profileImageKey
                )
            } else {
                val code = response.errorBody()?.string()?.let { parseErrorCode(it) }
                mapImageUploadUrlError(response.code(), code)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ProfileImageUploadUrlResult.Failure(retryable = true)
        } catch (e: Exception) {
            ProfileImageUploadUrlResult.Failure(retryable = false)
        }
    }

    override suspend fun uploadToS3(
        uploadUrl: String,
        contentType: String,
        contentLength: Long,
        imageBytes: ByteArray
    ): Boolean {
        return try {
            val requestBody = imageBytes.toRequestBody(contentType.toMediaType())
            val request = Request.Builder()
                .url(uploadUrl)
                .put(requestBody)
                .header("Content-Type", contentType)
                .header("Content-Length", contentLength.toString())
                .build()
            val response = okHttpClient.newCall(request).execute()
            response.isSuccessful
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun updateProfileImage(imageKey: String): ProfileUpdateResult {
        return updateProfile(ProfileUpdateRequestDto(profileImageKey = imageKey))
    }

    override suspend fun deleteProfileImage(): ProfileUpdateResult {
        val token = tokenManager.accessToken.first()
        if (token.isNullOrBlank()) return ProfileUpdateResult.LoginRequired

        return try {
            val response = api.deleteProfileImage("Bearer $token")
            if (response.isSuccessful) {
                // 삭제 후 최신 프로필을 다시 조회해서 반환한다
                return when (val result = getMyProfile()) {
                    is ProfileResult.Success -> {
                        // getMyProfile 내부에서 캐시가 이미 갱신됐으나,
                        // 이미지 삭제 후 조회이므로 명시적 쓰기로도 기록한다
                        lastExplicitWriteNano.set(System.nanoTime())
                        saveToCache(result.profile)
                        ProfileUpdateResult.Success(result.profile)
                    }
                    ProfileResult.LoginRequired -> ProfileUpdateResult.LoginRequired
                    is ProfileResult.Failure -> ProfileUpdateResult.Failure(result.retryable)
                }
            } else {
                val code = response.errorBody()?.string()?.let { parseErrorCode(it) }
                mapProfileUpdateError(response.code(), code)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ProfileUpdateResult.Failure(retryable = true)
        } catch (e: Exception) {
            ProfileUpdateResult.Failure(retryable = false)
        }
    }

    private suspend fun updateProfile(request: ProfileUpdateRequestDto): ProfileUpdateResult {
        val token = tokenManager.accessToken.first()
        if (token.isNullOrBlank()) return ProfileUpdateResult.LoginRequired

        return try {
            val response = api.updateProfile("Bearer $token", request)
            if (response.isSuccessful) {
                val profile = response.body()?.data?.toDomain()
                    ?: return ProfileUpdateResult.Failure(retryable = false)
                // 명시적 프로필 수정 — 이후 진행 중인 getMyProfile 조회가 덮어쓰지 않도록 타임스탬프 갱신
                lastExplicitWriteNano.set(System.nanoTime())
                saveToCache(profile)
                ProfileUpdateResult.Success(profile)
            } else {
                val code = response.errorBody()?.string()?.let { parseErrorCode(it) }
                mapProfileUpdateError(response.code(), code)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ProfileUpdateResult.Failure(retryable = true)
        } catch (e: Exception) {
            ProfileUpdateResult.Failure(retryable = false)
        }
    }

    // ── 캐시 헬퍼 ─────────────────────────────────────────────────────────────

    /**
     * 현재 로그인 회원의 memberId와 일치하는 경우에만 프로필을 캐시에 저장한다.
     * - 로그아웃 직후 지연된 API 응답이 캐시를 복구하는 것을 방지한다.
     * - 인메모리 상태를 먼저 갱신하여 DataStore 저장 실패 시에도 화면이 즉시 반영된다.
     * - [ProfileCache.save] 실패는 무시하며 호출부에 영향을 주지 않는다.
     */
    private suspend fun saveToCache(profile: MyProfile) {
        val currentMemberId = tokenManager.memberId.first()
        if (currentMemberId != null && currentMemberId == profile.memberId) {
            val cached = CachedProfile(
                memberId        = profile.memberId,
                nickname        = profile.nickname,
                profileImageUrl = profile.profileImageUrl,
                profileColor    = profile.profileColor
            )
            _inMemoryProfile.value = cached   // DataStore 저장 전 인메모리 즉시 반영
            profileCache.save(cached)
        }
    }

    /** [CachedProfile]을 화면 표시용 [MyProfile]로 변환한다. email·joinedAt은 캐시하지 않으므로 null. */
    private fun CachedProfile.toMyProfile(): MyProfile = MyProfile(
        memberId        = memberId,
        nickname        = nickname,
        email           = null,
        profileImageUrl = profileImageUrl,
        profileColor    = profileColor,
        joinedAt        = null
    )

    private fun parseErrorCode(body: String): String? = try {
        json.decodeFromString(ApiErrorBody.serializer(), body).code
    } catch (e: Exception) {
        null
    }
}

internal fun mapProfileError(httpStatus: Int, errorCode: String? = null): ProfileResult = when {
    errorCode in PROFILE_LOGIN_REQUIRED_CODES -> ProfileResult.LoginRequired
    httpStatus == 401 -> ProfileResult.LoginRequired
    httpStatus >= 500 -> ProfileResult.Failure(retryable = true)
    else -> ProfileResult.Failure(retryable = false)
}

internal fun mapProfileUpdateError(httpStatus: Int, errorCode: String? = null): ProfileUpdateResult = when {
    errorCode in PROFILE_LOGIN_REQUIRED_CODES -> ProfileUpdateResult.LoginRequired
    httpStatus == 401 -> ProfileUpdateResult.LoginRequired
    httpStatus >= 500 -> ProfileUpdateResult.Failure(retryable = true)
    else -> ProfileUpdateResult.Failure(retryable = false)
}

internal fun mapImageUploadUrlError(httpStatus: Int, errorCode: String? = null): ProfileImageUploadUrlResult = when {
    errorCode in PROFILE_LOGIN_REQUIRED_CODES -> ProfileImageUploadUrlResult.LoginRequired
    httpStatus == 401 -> ProfileImageUploadUrlResult.LoginRequired
    httpStatus >= 500 -> ProfileImageUploadUrlResult.Failure(retryable = true)
    else -> ProfileImageUploadUrlResult.Failure(retryable = false)
}

internal fun mapStatsError(httpStatus: Int, errorCode: String? = null): StatsResult = when {
    errorCode in PROFILE_LOGIN_REQUIRED_CODES -> StatsResult.LoginRequired
    httpStatus == 401 -> StatsResult.LoginRequired
    httpStatus >= 500 -> StatsResult.Failure(retryable = true)
    else -> StatsResult.Failure(retryable = false)
}

private val PROFILE_LOGIN_REQUIRED_CODES = setOf(
    "UNAUTHORIZED", "EXPIRED_ACCESS_TOKEN", "INVALID_ACCESS_TOKEN", "WITHDRAWN_MEMBER"
)
