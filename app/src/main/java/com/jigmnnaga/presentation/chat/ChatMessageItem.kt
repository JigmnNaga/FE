package com.jigmnnaga.presentation.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jigmnnaga.core.designsystem.component.ProfileAvatar
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens

/**
 * 방장·참여자 약속방과 공용 채팅 화면이 함께 쓰는 메시지 한 줄.
 * 위쪽에 날짜 구분([ChatMessageUiState.dateLabel]), 아래쪽에 시간([ChatMessageUiState.timeLabel])이 붙는다.
 */
@Composable
fun ChatMessageItem(message: ChatMessageUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
    ) {
        message.dateLabel?.takeIf(String::isNotBlank)?.let { ChatDateHeader(it) }
        if (message.isSystem) {
            ChatSystemMessage(message.body)
        } else {
            ChatBubbleRow(message)
        }
    }
}

@Composable
private fun ChatDateHeader(label: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text = label,
            modifier = Modifier
                .clip(CircleShape)
                .background(AppColors.Monotone.Gray100)
                .padding(horizontal = AppDimens.Spacing12, vertical = AppDimens.Spacing4)
                .testTag("chat-date-header"),
            color = AppColors.Monotone.Gray600,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun ChatSystemMessage(body: String) {
    Text(
        text = body,
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(AppColors.Monotone.Gray100)
            .padding(horizontal = AppDimens.Spacing12, vertical = AppDimens.Spacing8),
        color = AppColors.Monotone.Gray600,
        style = MaterialTheme.typography.labelSmall,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun ChatBubbleRow(message: ChatMessageUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
    ) {
        if (!message.isMine) {
            if (message.showSender) {
                ProfileAvatar(
                    name = message.senderName,
                    profileColor = message.senderProfileColor,
                    profileImageUrl = message.senderProfileImageUrl,
                    size = ChatAvatarSize,
                    modifier = Modifier.padding(top = AppDimens.Spacing20)
                )
            } else {
                // 프로필을 생략해도 말풍선이 같은 줄에 맞게 자리를 비워 둔다.
                Spacer(modifier = Modifier.width(ChatAvatarSize))
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .testTag("chat-message-${message.id}"),
            horizontalAlignment = if (message.isMine) Alignment.End else Alignment.Start
        ) {
            if (!message.isMine && message.showSender && !message.senderName.isNullOrBlank()) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.Monotone.Gray600,
                    modifier = Modifier.padding(start = AppDimens.Spacing8, bottom = AppDimens.Spacing4)
                )
            }
            // 안 읽음 숫자는 말풍선 아래가 아니라 말풍선 옆 바깥쪽 끝에 둔다(내 메시지는 왼쪽, 상대 메시지는 오른쪽).
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)
            ) {
                if (message.isMine) ChatUnreadCount(message)
                Text(
                    text = message.body,
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .semantics(mergeDescendants = true) {}
                        .clip(RoundedCornerShape(AppDimens.Spacing16))
                        .background(if (message.isMine) AppColors.MainGreen.Green700 else AppColors.Monotone.White)
                        .padding(horizontal = AppDimens.Spacing12, vertical = AppDimens.Spacing8),
                    color = if (message.isMine) AppColors.MainGreen.Green200 else AppColors.Monotone.SoftBlack,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!message.isMine) ChatUnreadCount(message)
            }
            message.timeLabel?.takeIf(String::isNotBlank)?.let { time ->
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.Monotone.Gray500,
                    modifier = Modifier.padding(horizontal = AppDimens.Spacing8, vertical = AppDimens.Spacing4)
                )
            }
        }
    }
}

@Composable
private fun ChatUnreadCount(message: ChatMessageUiState) {
    if (message.unreadCount <= 0) return
    Text(
        text = message.unreadCount.toString(),
        style = MaterialTheme.typography.labelSmall,
        color = AppColors.MainGreen.Green700,
        modifier = Modifier.testTag("chat-unread-${message.id}")
    )
}

private val ChatAvatarSize = 28.dp
