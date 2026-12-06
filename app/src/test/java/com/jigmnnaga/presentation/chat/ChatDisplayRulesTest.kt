package com.jigmnnaga.presentation.chat

import com.jigmnnaga.domain.model.ChatMessage
import com.jigmnnaga.domain.model.ChatMessageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatDisplayRulesTest {

    private fun text(id: Long, sender: Long, sentAt: String) = ChatMessage(
        id = id,
        type = ChatMessageType.TEXT,
        senderId = sender,
        senderNickname = "사람$sender",
        content = "메시지$id",
        sentAt = sentAt,
        unreadCount = 0
    )

    private fun system(id: Long, sentAt: String) = ChatMessage(
        id = id,
        type = ChatMessageType.SYSTEM,
        senderId = null,
        senderNickname = null,
        content = "안내",
        sentAt = sentAt,
        unreadCount = null
    )

    @Test
    fun formatsChatDateWithWeekday() {
        assertEquals("2026년 12월 2일 수요일", formatChatDate("2026-12-02T09:30:00"))
        assertEquals("2026년 11월 14일 토요일", formatChatDate("2026-11-14T13:22:05"))
    }

    @Test
    fun returnsNullForUnreadableDate() {
        assertNull(formatChatDate(null))
        assertNull(formatChatDate(""))
        assertNull(formatChatDate("2026-13-02T09:30:00"))
        assertNull(formatChatDate("abcd-ef-ghTxx"))
    }

    @Test
    fun dateLabelAppearsOnlyOnFirstMessageOfEachDay() {
        val states = listOf(
            text(1, 1, "2026-12-01T23:58:00"),
            text(2, 2, "2026-12-01T23:59:00"),
            text(3, 1, "2026-12-02T00:01:00")
        ).toUiStates(myMemberId = 1)

        assertEquals("2026년 12월 1일 화요일", states[0].dateLabel)
        assertNull(states[1].dateLabel)
        assertEquals("2026년 12월 2일 수요일", states[2].dateLabel)
    }

    @Test
    fun sameSenderSameMinuteKeepsTimeOnlyOnLastMessage() {
        val states = listOf(
            text(1, 1, "2026-12-02T09:30:05"),
            text(2, 1, "2026-12-02T09:30:20"),
            text(3, 1, "2026-12-02T09:30:50")
        ).toUiStates(myMemberId = 2)

        assertNull(states[0].timeLabel)
        assertNull(states[1].timeLabel)
        assertEquals("오전 9:30", states[2].timeLabel)
    }

    @Test
    fun timeStaysWhenSenderOrMinuteChanges() {
        val states = listOf(
            text(1, 1, "2026-12-02T09:30:05"),
            text(2, 2, "2026-12-02T09:30:20"),
            text(3, 2, "2026-12-02T09:31:00")
        ).toUiStates(myMemberId = 9)

        assertEquals("오전 9:30", states[0].timeLabel)
        assertEquals("오전 9:30", states[1].timeLabel)
        assertEquals("오전 9:31", states[2].timeLabel)
    }

    @Test
    fun systemMessageDoesNotHideNeighbourTime() {
        val states = listOf(
            text(1, 1, "2026-12-02T09:30:05"),
            system(2, "2026-12-02T09:30:10")
        ).toUiStates(myMemberId = 9)

        assertEquals("오전 9:30", states[0].timeLabel)
    }

    @Test
    fun sameSenderSameMinuteShowsSenderOnlyOnFirstMessage() {
        val states = listOf(
            text(1, 1, "2026-12-02T09:30:05"),
            text(2, 1, "2026-12-02T09:30:20"),
            text(3, 1, "2026-12-02T09:30:50")
        ).toUiStates(myMemberId = 2)

        assertTrue(states[0].showSender)
        assertFalse(states[1].showSender)
        assertFalse(states[2].showSender)
    }

    @Test
    fun senderShowsAgainWhenSenderMinuteOrDayChanges() {
        val states = listOf(
            text(1, 1, "2026-12-02T09:30:05"),
            text(2, 2, "2026-12-02T09:30:20"),
            text(3, 2, "2026-12-02T09:31:00"),
            text(4, 2, "2026-12-03T09:31:10")
        ).toUiStates(myMemberId = 9)

        assertTrue(states[0].showSender)
        assertTrue(states[1].showSender)
        assertTrue(states[2].showSender)
        assertTrue(states[3].showSender)
    }

    @Test
    fun senderShowsAgainAfterSystemMessage() {
        val states = listOf(
            text(1, 1, "2026-12-02T09:30:05"),
            system(2, "2026-12-02T09:30:10"),
            text(3, 1, "2026-12-02T09:30:20")
        ).toUiStates(myMemberId = 9)

        assertTrue(states[2].showSender)
    }

    @Test
    fun roomMessageModelsKeepShowSender() {
        val hidden = ChatMessageUiState("m", "메시지", isMine = false, senderName = "태희", showSender = false)

        assertFalse(hidden.toHostRoomMessage().toChatMessage().showSender)
        assertFalse(hidden.toParticipantRoomMessage().toChatMessage().showSender)
        assertTrue(hidden.copy(showSender = true).toHostRoomMessage().toChatMessage().showSender)
    }
}
