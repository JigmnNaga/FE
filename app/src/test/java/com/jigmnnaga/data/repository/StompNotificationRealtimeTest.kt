package com.jigmnnaga.data.repository

import com.jigmnnaga.core.websocket.StompClient
import com.jigmnnaga.core.websocket.StompFrame
import com.jigmnnaga.core.websocket.StompTransport
import com.jigmnnaga.core.websocket.StompTransportFactory
import com.jigmnnaga.core.websocket.StompTransportListener
import com.jigmnnaga.domain.model.AppNotification
import com.jigmnnaga.domain.model.NotificationType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StompNotificationRealtimeTest {

    private val json = Json { ignoreUnknownKeys = true }

    private class FakeTransport : StompTransport {
        val sent = mutableListOf<StompFrame>()
        override fun send(text: String): Boolean {
            StompFrame.parse(text)?.let { sent += it }
            return true
        }
        override fun close() = Unit
    }

    private class FakeFactory : StompTransportFactory {
        val transports = mutableListOf<FakeTransport>()
        val listeners = mutableListOf<StompTransportListener>()
        override fun open(url: String, listener: StompTransportListener): StompTransport {
            val transport = FakeTransport()
            transports += transport
            listeners += listener
            return transport
        }
    }

    private fun TestScope.realtime(factory: FakeFactory) = StompNotificationRealtime(
        stomp = StompClient(
            serverUrl = "wss://example.com/ws",
            accessToken = { "token" },
            transportFactory = factory,
            scope = backgroundScope,
            retryDelayMillis = { 1_000L }
        ),
        json = json
    )

    private fun FakeFactory.serverConnected() {
        listeners.last().onOpen(transports.last())
        listeners.last().onText(StompFrame(StompFrame.CONNECTED).encode())
    }

    private fun FakeFactory.deliver(destination: String, body: String) {
        val subscribe = transports.last().sent.last {
            it.command == StompFrame.SUBSCRIBE && it.headers["destination"] == destination
        }
        listeners.last().onText(
            StompFrame(StompFrame.MESSAGE, mapOf("subscription" to subscribe.headers.getValue("id")), body).encode()
        )
    }

    @Test
    fun incoming_decodesServerPayloadAndSkipsBrokenOnes() = runTest {
        val factory = FakeFactory()
        val realtime = realtime(factory)
        val received = mutableListOf<AppNotification>()
        backgroundScope.launch { realtime.incoming().collect { received += it } }
        realtime.connect()
        runCurrent()
        factory.serverConnected()

        factory.deliver(
            "/user/queue/notifications",
            """{"notificationId":11,"type":"INVITED","title":"태양님이 '모임' 약속에 초대했어요","body":"","appointmentId":5,"read":false,"createdAt":"2026-12-12T10:20:30","extra":1}"""
        )
        factory.deliver(
            "/user/queue/notifications",
            """{"notificationId":12,"type":"SOMETHING_NEW","title":"새 유형","body":"본문","read":false}"""
        )
        factory.deliver("/user/queue/notifications", "not json")
        runCurrent()

        assertEquals(2, received.size)
        assertEquals(11L, received[0].id)
        assertEquals(NotificationType.INVITED, received[0].type)
        assertEquals(5L, received[0].appointmentId)
        assertEquals(false, received[0].read)
        assertEquals(NotificationType.OTHER, received[1].type)
        assertNull(received[1].appointmentId)
    }

    @Test
    fun connect_isIdempotentAndSubscribesToMyQueue() = runTest {
        val factory = FakeFactory()
        val realtime = realtime(factory)
        backgroundScope.launch { realtime.incoming().collect { } }

        realtime.connect()
        realtime.connect()
        runCurrent()
        factory.serverConnected()
        runCurrent()

        assertEquals(1, factory.transports.size)
        assertEquals(
            listOf("/user/queue/notifications"),
            factory.transports.last().sent
                .filter { it.command == StompFrame.SUBSCRIBE }
                .map { it.headers["destination"] }
        )
    }
}
