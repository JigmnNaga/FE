package com.jigmnnaga.presentation.chat

import com.jigmnnaga.data.mapper.toDomain
import com.jigmnnaga.data.remote.dto.ChatMessageDto
import com.jigmnnaga.domain.model.ChatMessage
import com.jigmnnaga.domain.model.ChatMessageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatSenderProfileTest {

    private fun message(
        senderId: Long? = 2L,
        type: ChatMessageType = ChatMessageType.TEXT
    ) = ChatMessage(
        id = 1L,
        type = type,
        senderId = senderId,
        senderNickname = "태희",
        content = "안녕",
        sentAt = "2026-12-02T13:24:00",
        unreadCount = 1,
        senderProfileImageUrl = "https://img/a.png",
        senderProfileColor = "SAGE"
    )

    @Test
    fun `응답의 발신자 프로필 색상과 사진이 도메인으로 옮겨진다`() {
        val dto = ChatMessageDto(
            messageId = 7L,
            type = "TEXT",
            senderId = 2L,
            senderNickname = "태희",
            senderProfileImageUrl = "https://img/a.png",
            senderProfileColor = "PEACH",
            content = "안녕"
        )

        val domain = dto.toDomain()

        assertEquals("PEACH", domain.senderProfileColor)
        assertEquals("https://img/a.png", domain.senderProfileImageUrl)
    }

    @Test
    fun `프로필 정보가 없는 응답도 null로 받는다`() {
        val domain = ChatMessageDto(messageId = 8L, content = "x").toDomain()

        assertNull(domain.senderProfileColor)
        assertNull(domain.senderProfileImageUrl)
    }

    @Test
    fun `다른 사람 메시지는 발신자 프로필 색상과 사진을 화면 상태에 담는다`() {
        val row = message().toUiState(myMemberId = 1L)

        assertEquals("SAGE", row.senderProfileColor)
        assertEquals("https://img/a.png", row.senderProfileImageUrl)
        assertEquals("태희", row.senderName)
    }

    @Test
    fun `내 메시지와 시스템 메시지에는 발신자 프로필을 담지 않는다`() {
        val mine = message(senderId = 1L).toUiState(myMemberId = 1L)
        val system = message(senderId = null, type = ChatMessageType.SYSTEM).toUiState(myMemberId = 1L)

        assertNull(mine.senderProfileColor)
        assertNull(mine.senderProfileImageUrl)
        assertNull(system.senderProfileColor)
        assertNull(system.senderProfileImageUrl)
    }

    @Test
    fun `방장 약속방과 참여자 약속방 화면 상태로 바꿔도 프로필이 유지된다`() {
        val row = message().toUiState(myMemberId = 1L)

        assertEquals("SAGE", row.toHostRoomMessage().senderProfileColor)
        assertEquals("https://img/a.png", row.toHostRoomMessage().senderProfileImageUrl)
        assertEquals("SAGE", row.toParticipantRoomMessage().senderProfileColor)
        assertEquals("https://img/a.png", row.toParticipantRoomMessage().senderProfileImageUrl)
    }
}
