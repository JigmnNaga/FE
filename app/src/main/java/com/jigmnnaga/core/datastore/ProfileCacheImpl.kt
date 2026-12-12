package com.jigmnnaga.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private val Context.profileDataStore by preferencesDataStore(name = "profile_cache")

class ProfileCacheImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : ProfileCache {

    companion object {
        private val KEY_MEMBER_ID   = longPreferencesKey("profile_member_id")
        private val KEY_NICKNAME    = stringPreferencesKey("profile_nickname")
        private val KEY_IMAGE_URL   = stringPreferencesKey("profile_image_url")
        private val KEY_COLOR       = stringPreferencesKey("profile_color")
    }

    /**
     * DataStore에서 읽은 캐시 상태를 연속적으로 방출한다.
     * memberId 또는 nickname이 없으면 null을 방출한다.
     * DataStore 읽기 오류 시 emptyPreferences를 사용해 null을 방출하고 계속 진행한다.
     */
    override val flow: Flow<CachedProfile?> =
        context.profileDataStore.data
            .catch { emit(emptyPreferences()) }
            .map { prefs ->
                val memberId  = prefs[KEY_MEMBER_ID]  ?: return@map null
                val nickname  = prefs[KEY_NICKNAME]   ?: return@map null
                CachedProfile(
                    memberId       = memberId,
                    nickname       = nickname,
                    profileImageUrl = prefs[KEY_IMAGE_URL],
                    profileColor   = prefs[KEY_COLOR]
                )
            }

    /**
     * 프로필을 DataStore에 저장한다.
     * 저장 실패(I/O 오류 등)는 무시한다. CancellationException은 반드시 재throw한다.
     */
    override suspend fun save(profile: CachedProfile) {
        try {
            context.profileDataStore.edit { prefs ->
                prefs[KEY_MEMBER_ID] = profile.memberId
                prefs[KEY_NICKNAME]  = profile.nickname
                if (profile.profileImageUrl != null) {
                    prefs[KEY_IMAGE_URL] = profile.profileImageUrl
                } else {
                    prefs.remove(KEY_IMAGE_URL)
                }
                if (profile.profileColor != null) {
                    prefs[KEY_COLOR] = profile.profileColor
                } else {
                    prefs.remove(KEY_COLOR)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 캐시 저장 실패는 무시 — API 성공 결과에 영향을 주지 않는다
        }
    }

    /**
     * 캐시를 초기화한다. 로그아웃·회원탈퇴 시 호출한다.
     * 초기화 실패(I/O 오류)는 무시한다. CancellationException은 반드시 재throw한다.
     */
    override suspend fun clear() {
        try {
            context.profileDataStore.edit { prefs ->
                prefs.remove(KEY_MEMBER_ID)
                prefs.remove(KEY_NICKNAME)
                prefs.remove(KEY_IMAGE_URL)
                prefs.remove(KEY_COLOR)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 초기화 실패는 무시
        }
    }
}
