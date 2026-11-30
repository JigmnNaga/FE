package com.jigmnnaga.domain.repository

import com.jigmnnaga.domain.model.ProfileImageUploadUrlResult
import com.jigmnnaga.domain.model.ProfileResult
import com.jigmnnaga.domain.model.ProfileUpdateResult
import com.jigmnnaga.domain.model.StatsResult

interface MypageRepository {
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
