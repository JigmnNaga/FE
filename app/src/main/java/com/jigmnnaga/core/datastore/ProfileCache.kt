package com.jigmnnaga.core.datastore

import kotlinx.coroutines.flow.Flow

/**
 * 프로필 로컬 캐시 항목.
 *
 * - [memberId]: 캐시 소유자 식별. 로그인 회원과 일치할 때만 화면에 표시한다.
 * - [profileColor]: BE 반환 문자열 그대로 저장 ("OLIVE" 등). 없으면 null.
 * - [profileImageUrl]: Presigned URL. 없으면 null.
 */
data class CachedProfile(
    val memberId: Long,
    val nickname: String,
    val profileImageUrl: String?,
    val profileColor: String?
)

/**
 * 프로필 DataStore 캐시 인터페이스.
 *
 * - [flow]: DataStore에서 읽은 캐시 상태를 연속적으로 방출한다. 읽기 오류 시 null 방출.
 * - [save]: DataStore에 프로필을 저장한다. 저장 실패는 무시하며 호출부의 성공 결과에 영향을 주지 않는다.
 * - [clear]: DataStore 캐시를 초기화한다. 로그아웃·회원탈퇴 시 호출한다.
 */
interface ProfileCache {
    val flow: Flow<CachedProfile?>
    suspend fun save(profile: CachedProfile)
    suspend fun clear()
}
