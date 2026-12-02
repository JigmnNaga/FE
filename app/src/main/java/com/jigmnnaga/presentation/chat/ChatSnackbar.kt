package com.jigmnnaga.presentation.chat

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 채팅 전송 실패 안내를 보여 주는 시간. 스낵바 기본 길이는 입력창을 오래 가려서 짧게 줄인다. */
const val CHAT_BRIEF_NOTICE_MILLIS = 1_000L

/** [message]를 [durationMillis]만 보여 주고 닫는다. */
suspend fun SnackbarHostState.showBrief(message: String, durationMillis: Long = CHAT_BRIEF_NOTICE_MILLIS) {
    coroutineScope {
        val shown = launch { showSnackbar(message, duration = SnackbarDuration.Indefinite) }
        delay(durationMillis)
        shown.cancel()
    }
}
