package com.jigmnnaga.presentation.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatMessageItemTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(vararg messages: ChatMessageUiState) {
        composeRule.setContent {
            JigmnnagaTheme {
                Column {
                    messages.forEach { ChatMessageItem(it) }
                }
            }
        }
    }

    @Test
    fun hidesSenderNameWhenShowSenderIsFalse() {
        show(
            ChatMessageUiState("first", "첫 메시지", isMine = false, senderName = "태희"),
            ChatMessageUiState("second", "둘째 메시지", isMine = false, senderName = "태희", showSender = false)
        )

        composeRule.onNodeWithText("태희").assertIsDisplayed()
        composeRule.onNodeWithText("둘째 메시지").assertIsDisplayed()
    }

    @Test
    fun othersUnreadCountSitsRightOfBubble() {
        show(ChatMessageUiState("other", "상대 메시지", isMine = false, senderName = "태희", unreadCount = 2))

        val bubble = composeRule.onNodeWithText("상대 메시지").getUnclippedBoundsInRoot()
        val unread = composeRule.onNodeWithTag("chat-unread-other").getUnclippedBoundsInRoot()
        assertTrue(unread.left >= bubble.right)
        assertTrue(unread.bottom <= bubble.bottom + 1.dp)
    }

    @Test
    fun ownUnreadCountSitsLeftOfBubble() {
        show(ChatMessageUiState("mine", "내 메시지", isMine = true, unreadCount = 3))

        val bubble = composeRule.onNodeWithText("내 메시지").getUnclippedBoundsInRoot()
        val unread = composeRule.onNodeWithTag("chat-unread-mine").getUnclippedBoundsInRoot()
        assertTrue(unread.right <= bubble.left)
    }
}
