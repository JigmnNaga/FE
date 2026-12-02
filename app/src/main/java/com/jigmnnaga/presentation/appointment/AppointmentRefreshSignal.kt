package com.jigmnnaga.presentation.appointment

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 약속 관리 화면에서 약속 정보를 바꿨다는 신호. 이미 열려 있는 약속방 화면이
 * 약속 상세를 다시 불러오게 한다. 앱 프로세스 안에서만 쓰며 저장하지 않는다.
 */
object AppointmentRefreshSignal {
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    fun notifyChanged() {
        _version.value += 1
    }

    private val _quietVersion = MutableStateFlow(0)

    /** 화면을 로딩으로 바꾸지 않고 조용히 약속 상세만 다시 받아 오라는 신호. 다른 사람이 정보를 바꿨을 수 있을 때 쓴다. */
    val quietVersion: StateFlow<Int> = _quietVersion.asStateFlow()

    fun notifyChangedQuietly() {
        _quietVersion.value += 1
    }
}
