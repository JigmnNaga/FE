package com.jigmnnaga.domain.repository

import com.jigmnnaga.domain.model.MyProfile
import com.jigmnnaga.domain.model.ProfileImageUploadUrlResult
import com.jigmnnaga.domain.model.ProfileResult
import com.jigmnnaga.domain.model.ProfileUpdateResult
import com.jigmnnaga.domain.model.StatsResult
import kotlinx.coroutines.flow.Flow

interface MypageRepository {
    /**
     * 현재 로그인 회원의 캐시된 프로필 상태.
     *
     * - 로그인 회원과 memberId가 일치하는 캐시가 있으면 [MyProfile]을 방출한다.
     * - 미로그인·로그아웃·계정 불일치 시 null을 방출한다.
     * - [getMyProfile] 성공 및 프로필 수정/사진 변경·삭제 성공 시 자동으로 갱신된다.
     */
    val profileFlow: Flow<MyProfile?>

    suspend fun getMyProfile(): ProfileResult
    suspend fun getMyStats(): StatsResult
    suspend fun updateNickname(nickname: String): ProfileUpdateResult
    /** 닉네임과 프로필 색상을 한 번에 수정한다. 각각 null이면 해당 항목은 변경하지 않는다. */
    suspend fun updateProfileFields(nickname: String? = null, profileColor: String? = null): ProfileUpdateResult
    suspend fun getProfileImageUploadUrl(contentType: String, contentLength: Long): ProfileImageUploadUrlResult
    suspend fun uploadToS3(uploadUrl: String, contentType: String, contentLength: Long, imageBytes: ByteArray): Boolean
    suspend fun updateProfileImage(imageKey: String): ProfileUpdateResult
    suspend fun deleteProfileImage(): ProfileUpdateResult
}
