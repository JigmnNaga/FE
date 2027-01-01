package com.jigmnnaga.core.websocket

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

enum class StompConnectionState {
    /** 연결하지 않았거나 끊어졌다. [StompClient.connect] 뒤에 끊어지면 곧 다시 연결을 시도한다. */
    DISCONNECTED,
    CONNECTING,
    CONNECTED,

    /**
     * 로그인 토큰이 없거나 갱신할 수 없어 연결하지 못했다. 로그인해서 새 토큰이 저장되면 자동으로 다시 연결하고,
     * [StompClient.connect]를 다시 불러도 된다.
     */
    LOGIN_REQUIRED
}

/** 만료된 액세스 토큰을 새로 받으려던 결과. */
enum class StompTokenRefresh {
    /** 새 토큰이 저장됐다. */
    REFRESHED,

    /** 리프레시 토큰까지 만료됐거나 유효하지 않아 다시 로그인해야 한다. */
    LOGIN_REQUIRED,

    /** 네트워크·서버 문제로 새로 받지 못했다. 잠시 뒤 다시 시도한다. */
    FAILED
}

/** 구독한 목적지로 온 메시지. [body]는 서버가 보낸 JSON 문자열 그대로다. */
data class StompMessage(
    val destination: String,
    val body: String,
    val headers: Map<String, String> = emptyMap()
)

/**
 * 서버 STOMP 엔드포인트에 연결하는 공통 클라이언트. 채팅과 실시간 위치 공유가 함께 쓴다.
 *
 * - [connect]로 연결하고 [disconnect]로 끊는다. [connect]는 여러 번 불러도 연결은 하나다.
 * - [subscribe]는 모으는 동안만 구독한다. 연결 전에 구독해도 연결되면 구독하고, 끊겼다 다시 연결되면 다시 구독한다.
 * - 연결이 끊기면 [retryDelayMillis] 간격으로 다시 연결한다. 다시 연결할 때마다 토큰을 새로 읽는다.
 * - 연결하기 전에 액세스 토큰이 만료됐으면([isAccessTokenExpired]) [refreshAccessToken]으로 먼저 새로 받는다.
 *   서버가 ERROR 프레임으로 `EXPIRED_ACCESS_TOKEN`을 보내도 새로 받아 바로 다시 연결하되, 연속으로 [maxAuthRetries]번까지만 한다.
 *   `EXPIRED_REFRESH_TOKEN`이거나 새로 받을 수 없으면 [StompConnectionState.LOGIN_REQUIRED]로 멈춘다.
 * - [accessTokens]가 비면(로그아웃) 연결을 끊고, [StompConnectionState.LOGIN_REQUIRED]에서 새 토큰이 저장되면 다시 연결한다.
 *
 * 연결 구현 스레드에서 호출이 들어오므로 상태 변경은 모두 [lock] 안에서 한다.
 */
class StompClient(
    private val serverUrl: String,
    private val accessToken: suspend () -> String?,
    private val transportFactory: StompTransportFactory,
    private val scope: CoroutineScope,
    private val retryDelayMillis: (attempt: Int) -> Long = ::defaultRetryDelayMillis,
    accessTokens: Flow<String?>? = null,
    private val isAccessTokenExpired: (String) -> Boolean = { false },
    private val refreshAccessToken: (suspend () -> StompTokenRefresh)? = null,
    private val maxAuthRetries: Int = DEFAULT_MAX_AUTH_RETRIES,
    private val onErrorFrame: (code: String?, message: String?) -> Unit = { _, _ -> }
) {
    private class Subscription(val destination: String, val onMessage: (StompMessage) -> Unit)

    private val lock = Any()
    private val _connectionState = MutableStateFlow(StompConnectionState.DISCONNECTED)
    val connectionState: StateFlow<StompConnectionState> = _connectionState.asStateFlow()

    /** 연결 상태가 실제로 바뀔 때만 로그를 남긴다. 위치 전송이 안 될 때 연결이 끊겼는지 확인하는 용도다. */
    private fun setConnectionState(next: StompConnectionState) {
        val previous = _connectionState.value
        if (previous == next) return
        _connectionState.value = next
        Log.i(TAG, "실시간 연결 상태 변경: $previous -> $next")
    }

    private var wanted = false
    private var generation = 0
    private var attempt = 0
    private var authFailures = 0
    private var refreshRequired = false
    private val refreshMutex = Mutex()
    private var transport: StompTransport? = null
    private var pendingConnect: Job? = null
    private var nextSubscriptionId = 0
    private val subscriptions = LinkedHashMap<String, Subscription>()

    private companion object {
        const val TAG = "StompClient"
    }

    init {
        accessTokens?.let { tokens ->
            scope.launch {
                tokens.distinctUntilChanged().collect { token ->
                    if (token.isNullOrBlank()) {
                        disconnect()
                    } else if (_connectionState.value == StompConnectionState.LOGIN_REQUIRED) {
                        connect()
                    }
                }
            }
        }
    }

    fun connect() {
        synchronized(lock) {
            if (wanted) return
            wanted = true
            attempt = 0
            authFailures = 0
            refreshRequired = false
            // 지난번 LOGIN_REQUIRED가 남아 있으면 화면이 새 연결 시도를 보기 전에 로그인 화면으로 보내 버린다.
            if (_connectionState.value == StompConnectionState.LOGIN_REQUIRED) {
                setConnectionState(StompConnectionState.DISCONNECTED)
            }
        }
        scheduleConnect(delayMillis = 0)
    }

    fun disconnect() {
        synchronized(lock) {
            wanted = false
            generation++
            pendingConnect?.cancel()
            pendingConnect = null
            transport?.let {
                it.send(StompFrame(StompFrame.DISCONNECT).encode())
                it.close()
            }
            transport = null
            setConnectionState(StompConnectionState.DISCONNECTED)
        }
    }

    /** [destination]을 구독한다. 이 Flow를 모으는 동안만 구독이 유지된다. */
    fun subscribe(destination: String): Flow<StompMessage> = callbackFlow {
        val id = addSubscription(destination) { trySend(it) }
        awaitClose { removeSubscription(id) }
    }

    /** [destination]으로 [body]를 보낸다. 연결되어 있지 않거나 보내지 못하면 false. */
    fun send(destination: String, body: String): Boolean = synchronized(lock) {
        if (_connectionState.value != StompConnectionState.CONNECTED) return false
        val frame = StompFrame(
            command = StompFrame.SEND,
            headers = mapOf("destination" to destination, "content-type" to "application/json"),
            body = body
        )
        transport?.send(frame.encode()) ?: false
    }

    private fun addSubscription(destination: String, onMessage: (StompMessage) -> Unit): String =
        synchronized(lock) {
            val id = "sub-${nextSubscriptionId++}"
            subscriptions[id] = Subscription(destination, onMessage)
            if (_connectionState.value == StompConnectionState.CONNECTED) sendSubscribe(id, destination)
            id
        }

    private fun removeSubscription(id: String) {
        synchronized(lock) {
            if (subscriptions.remove(id) == null) return
            if (_connectionState.value == StompConnectionState.CONNECTED) {
                transport?.send(StompFrame(StompFrame.UNSUBSCRIBE, mapOf("id" to id)).encode())
            }
        }
    }

    private fun sendSubscribe(id: String, destination: String) {
        val frame = StompFrame(
            StompFrame.SUBSCRIBE,
            mapOf("id" to id, "destination" to destination, "ack" to "auto")
        )
        transport?.send(frame.encode())
    }

    private fun scheduleConnect(delayMillis: Long) {
        val job = scope.launch {
            if (delayMillis > 0) delay(delayMillis)
            open()
        }
        synchronized(lock) { pendingConnect = job }
    }

    private suspend fun open() {
        var token = accessToken()
        if (!token.isNullOrBlank() && needsRefresh(token)) {
            when (refresh(token)) {
                StompTokenRefresh.REFRESHED -> token = accessToken()
                StompTokenRefresh.LOGIN_REQUIRED -> {
                    requireLogin()
                    return
                }
                StompTokenRefresh.FAILED -> {
                    retryLater()
                    return
                }
            }
        }
        val openedGeneration: Int
        synchronized(lock) {
            if (!wanted) return
            if (token.isNullOrBlank()) {
                wanted = false
                setConnectionState(StompConnectionState.LOGIN_REQUIRED)
                return
            }
            openedGeneration = ++generation
            refreshRequired = false
            setConnectionState(StompConnectionState.CONNECTING)
        }

        val validToken = token ?: return
        val opened = transportFactory.open(serverUrl, ConnectionListener(openedGeneration, validToken))
        synchronized(lock) {
            if (generation == openedGeneration) transport = opened else opened.close()
        }
    }

    private fun needsRefresh(token: String): Boolean {
        if (refreshAccessToken == null) return false
        return synchronized(lock) { refreshRequired } || isAccessTokenExpired(token)
    }

    /**
     * 액세스 토큰을 새로 받는다. 동시에 한 번만 받고, 기다리는 사이 다른 곳에서 이미 새로 받아 두었으면 다시 받지 않는다.
     * 리프레시 토큰은 한 번 쓰면 바뀌므로 같은 토큰으로 두 번 요청하면 두 번째가 실패한다.
     */
    private suspend fun refresh(staleToken: String): StompTokenRefresh {
        val refresher = refreshAccessToken ?: return StompTokenRefresh.REFRESHED
        return refreshMutex.withLock {
            val current = accessToken()
            if (!current.isNullOrBlank() && current != staleToken && !isAccessTokenExpired(current)) {
                StompTokenRefresh.REFRESHED
            } else {
                refresher()
            }
        }
    }

    /** 로그인해야 한다. 새 토큰이 저장되면 [accessTokens] 수집이 다시 연결한다. */
    private fun requireLogin() {
        synchronized(lock) {
            if (!wanted) return
            wanted = false
            generation++
            pendingConnect = null
            transport?.close()
            transport = null
            setConnectionState(StompConnectionState.LOGIN_REQUIRED)
        }
    }

    /** 토큰을 새로 받지 못해 연결을 시작하지 못했다. 잠시 뒤 다시 시도한다. */
    private fun retryLater() {
        val retryAfter: Long
        synchronized(lock) {
            if (!wanted) return
            setConnectionState(StompConnectionState.DISCONNECTED)
            retryAfter = retryDelayMillis(attempt)
            attempt++
        }
        scheduleConnect(retryAfter)
    }

    /** 서버가 ERROR 프레임을 보냈다. 토큰 오류면 토큰을 새로 받아 바로 다시 연결하고, 그 밖의 오류는 일반 재연결과 같다. */
    private fun onServerError(errorGeneration: Int, frame: StompFrame) {
        val code = parseStompErrorCode(frame.body)
        onErrorFrame(code, frame.headers["message"])
        when (code) {
            "EXPIRED_ACCESS_TOKEN", "INVALID_ACCESS_TOKEN" -> {
                val giveUp: Boolean
                synchronized(lock) {
                    if (errorGeneration != generation) return
                    authFailures++
                    refreshRequired = true
                    giveUp = refreshAccessToken == null || authFailures > maxAuthRetries
                }
                if (giveUp) {
                    requireLogin()
                } else {
                    onConnectionLost(errorGeneration, closeTransport = true, immediately = true)
                }
            }
            "EXPIRED_REFRESH_TOKEN", "INVALID_REFRESH_TOKEN" -> {
                synchronized(lock) {
                    if (errorGeneration != generation) return
                }
                requireLogin()
            }
            else -> onConnectionLost(errorGeneration, closeTransport = true)
        }
    }

    /**
     * 연결이 끊기거나 서버가 오류를 보냈을 때. 아직 연결을 원하면 잠시 뒤 다시 연결한다.
     * [immediately]가 true면 기다리지 않고 바로 연결하고 재시도 횟수도 늘리지 않는다(토큰을 새로 받은 직후).
     */
    private fun onConnectionLost(lostGeneration: Int, closeTransport: Boolean, immediately: Boolean = false) {
        val retryAfter: Long
        synchronized(lock) {
            if (lostGeneration != generation) return
            generation++
            if (closeTransport) transport?.close()
            transport = null
            setConnectionState(StompConnectionState.DISCONNECTED)
            if (!wanted) return
            if (immediately) {
                retryAfter = 0
            } else {
                retryAfter = retryDelayMillis(attempt)
                attempt++
            }
        }
        scheduleConnect(retryAfter)
    }

    private inner class ConnectionListener(
        private val connectionGeneration: Int,
        private val token: String
    ) : StompTransportListener {

        override fun onOpen(transport: StompTransport) {
            synchronized(lock) {
                if (connectionGeneration != generation) {
                    transport.close()
                    return
                }
                this@StompClient.transport = transport
                val frame = StompFrame(
                    command = StompFrame.CONNECT,
                    headers = mapOf(
                        "accept-version" to "1.2",
                        "heart-beat" to "0,0",
                        "Authorization" to "Bearer $token"
                    )
                )
                transport.send(frame.encode())
            }
        }

        override fun onText(text: String) {
            val frame = StompFrame.parse(text) ?: return
            when (frame.command) {
                StompFrame.CONNECTED -> handleConnected()
                StompFrame.MESSAGE -> handleMessage(frame)
                StompFrame.ERROR -> onServerError(connectionGeneration, frame)
            }
        }

        override fun onClosed() = onConnectionLost(connectionGeneration, closeTransport = false)

        override fun onFailure(error: Throwable) = onConnectionLost(connectionGeneration, closeTransport = false)

        private fun handleConnected() {
            synchronized(lock) {
                if (connectionGeneration != generation) return
                attempt = 0
                authFailures = 0
                setConnectionState(StompConnectionState.CONNECTED)
                subscriptions.forEach { (id, subscription) -> sendSubscribe(id, subscription.destination) }
            }
        }

        private fun handleMessage(frame: StompFrame) {
            val subscription = synchronized(lock) {
                if (connectionGeneration != generation) return
                subscriptions[frame.headers["subscription"]]
            } ?: return
            subscription.onMessage(
                StompMessage(
                    destination = frame.headers["destination"] ?: subscription.destination,
                    body = frame.body,
                    headers = frame.headers
                )
            )
        }
    }
}

/** 토큰 오류로 연결이 거절된 뒤 토큰을 새로 받아 다시 연결하는 횟수. 넘으면 로그인 화면으로 보낸다. */
const val DEFAULT_MAX_AUTH_RETRIES = 2

private val errorBodyJson = Json { ignoreUnknownKeys = true }

/** 서버 ERROR 프레임 본문(`{"success":false,"code":"..."}`)에서 오류 코드를 읽는다. 읽지 못하면 null. */
internal fun parseStompErrorCode(body: String): String? = try {
    (errorBodyJson.parseToJsonElement(body) as? JsonObject)?.get("code")?.jsonPrimitive?.contentOrNull
} catch (e: Exception) {
    null
}

/** 다시 연결하는 간격. 1초부터 두 배씩 늘려 30초를 넘기지 않는다. */
fun defaultRetryDelayMillis(attempt: Int): Long =
    (1_000L shl attempt.coerceIn(0, 5)).coerceAtMost(30_000L)

/** HTTP 서버 주소에서 STOMP WebSocket 주소를 만든다. 예: `https://host/` → `wss://host/ws`. */
fun stompServerUrl(baseUrl: String): String {
    val trimmed = baseUrl.trim().trimEnd('/')
    val base = when {
        trimmed.startsWith("https://") -> "wss://" + trimmed.removePrefix("https://")
        trimmed.startsWith("http://") -> "ws://" + trimmed.removePrefix("http://")
        else -> trimmed
    }
    return "$base/ws"
}
