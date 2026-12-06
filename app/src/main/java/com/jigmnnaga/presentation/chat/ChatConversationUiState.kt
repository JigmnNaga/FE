package com.jigmnnaga.presentation.chat

/** UI data supplied by the caller; this model does not send or persist messages. */
data class ChatConversationUiState(
    val messages: List<ChatMessageUiState> = emptyList(),
    val systemNotice: String? = null,
    val draftMessage: String = ""
)

data class ChatMessageUiState(
    val id: String,
    val body: String,
    val isMine: Boolean,
    val senderName: String? = null,
    val timeLabel: String? = null,
    val unreadCount: Int = 0,
    val isSystem: Boolean = false,
    val senderProfileColor: String? = null,
    val senderProfileImageUrl: String? = null,
    /** 그날 첫 메시지에만 붙는 날짜 구분 문구. */
    val dateLabel: String? = null,
    /** 같은 사람이 같은 분에 이어 보낸 메시지는 첫 메시지에만 프로필과 이름을 보여 준다. */
    val showSender: Boolean = true
)
