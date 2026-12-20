package com.jigmnnaga.domain.repository

interface DeviceRepository {

    /**
     * FCM 기기 토큰을 서버에 등록한다.
     * 로그인 성공, 세션 복원, 토큰 갱신(onNewToken) 시 호출한다.
     * 실패해도 로그인 흐름에 영향을 주지 않는다.
     */
    suspend fun registerToken(fcmToken: String)

    /**
     * FCM 기기 토큰을 서버에서 삭제한다.
     * 로그아웃·회원탈퇴 직전(토큰 삭제 전)에 호출한다.
     * 실패해도 로그아웃 흐름에 영향을 주지 않는다.
     */
    suspend fun unregisterToken(fcmToken: String)
}
