package com.jigmnnaga.presentation.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.AppButton
import com.jigmnnaga.core.designsystem.component.BackHeader
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

/**
 * 알림 화면(HOM-003) 순수 UI. 초대·활동 알림을 탭 없이 한 목록으로 보여 준다.
 * 상태와 이벤트는 파라미터로만 주고받는다.
 * 알림을 눌렀을 때 어디로 갈지는 호출하는 쪽이 정한다.
 */
@Composable
fun NotificationScreen(
    state: NotificationUiState,
    onBackClick: () -> Unit,
    onItemClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onLoadMore: () -> Unit = {},
    onRetryClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
            .testTag("notification-screen")
    ) {
        BackHeader(
            title = stringResource(R.string.notification_screen_title),
            onBackClick = onBackClick
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            when {
                state.loadStatus == NotificationLoadStatus.LOADING && state.isEmpty -> {
                    CircularProgressIndicator(
                        color = AppColors.MainGreen.Green900,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("notification-loading")
                    )
                }
                state.loadStatus == NotificationLoadStatus.ERROR && state.isEmpty -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = AppDimens.Spacing40)
                            .testTag("notification-error"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing16)
                    ) {
                        Text(
                            text = stringResource(R.string.notification_screen_error),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.5.sp),
                            color = AppColors.Monotone.Gray400,
                            textAlign = TextAlign.Center
                        )
                        AppButton(
                            text = stringResource(R.string.notification_screen_retry),
                            onClick = onRetryClick,
                            modifier = Modifier.testTag("notification-retry")
                        )
                    }
                }
                state.isEmpty -> {
                    Text(
                        text = stringResource(R.string.notification_screen_empty),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.5.sp),
                        color = AppColors.Monotone.Gray400,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("notification-empty")
                    )
                }
                else -> NotificationList(
                    items = state.items,
                    onClick = onItemClick,
                    onLoadMore = onLoadMore
                )
            }
        }
    }
}

/** 마지막에서 세 번째 항목이 보이면 다음 페이지를 요청한다. */
@Composable
private fun LoadMoreEffect(listState: LazyListState, onLoadMore: () -> Unit) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { currentOnLoadMore() }
    }
}

@Composable
private fun NotificationList(
    items: List<ActivityNotificationItem>,
    onClick: (Long) -> Unit,
    onLoadMore: () -> Unit
) {
    val listState = rememberLazyListState()
    LoadMoreEffect(listState = listState, onLoadMore = onLoadMore)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = AppDimens.Spacing20, vertical = AppDimens.Spacing8),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        itemsIndexed(items = items, key = { _, item -> item.id }) { index, item ->
            Column {
                ActivityNotificationRow(item = item, onClick = { onClick(item.id) })
                // Figma(HOM-003-02): 알림 사이에만 구분선을 두고 마지막 알림 아래에는 두지 않는다.
                if (index != items.lastIndex) {
                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = AppColors.Monotone.Gray100,
                        modifier = Modifier.testTag("notification-activity-divider-${item.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityNotificationRow(
    item: ActivityNotificationItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("notification-activity-${item.id}"),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = item.type.emoji(),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 28.sp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.message,
                style = MaterialTheme.typography.bodyMedium,
                // Figma(HOM-003-03): 안 읽은 알림은 제목을 굵게 하고 오른쪽 끝에 점을 둔다. 읽은 알림은 그대로.
                fontWeight = if (item.unread) FontWeight.Bold else null,
                color = AppColors.Monotone.SoftBlack
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.5.sp),
                color = AppColors.Monotone.Gray400,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (item.unread) {
            val unreadDescription = stringResource(R.string.notification_unread_item_description)
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .background(AppColors.Danger.Red600, CircleShape)
                    .semantics { contentDescription = unreadDescription }
                    .testTag("notification-activity-unread-${item.id}")
            )
        }
    }
}

private fun ActivityNotificationType.emoji(): String = when (this) {
    ActivityNotificationType.INVITED -> "📩"
    ActivityNotificationType.DEPARTED -> "🚶"
    ActivityNotificationType.ARRIVED -> "📍"
    ActivityNotificationType.JOINED -> "✅"
    ActivityNotificationType.MESSAGE -> "💬"
    ActivityNotificationType.REMINDER -> "🔔"
}

private val previewActivities = listOf(
    ActivityNotificationItem(
        0, ActivityNotificationType.INVITED, "태양님이 '스터디' 약속에 초대했어요", "스터디 · 방금", unread = true
    ),
    ActivityNotificationItem(1, ActivityNotificationType.DEPARTED, "민준이 스터디 출발했어요", "스터디 모임 · 14분 전"),
    ActivityNotificationItem(2, ActivityNotificationType.ARRIVED, "지우가 도착했어요", "금요일 저녁 모임 · 32분 전"),
    ActivityNotificationItem(3, ActivityNotificationType.JOINED, "하은이 약속에 참여했어요", "금요일 저녁 모임 · 1시간 전"),
    ActivityNotificationItem(4, ActivityNotificationType.MESSAGE, "새 메시지가 도착했어요", "주말 영화 모임 · 3시간 전"),
    ActivityNotificationItem(5, ActivityNotificationType.REMINDER, "약속이 1시간 후에 시작해요", "스터디 모임 · 어제")
)

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun NotificationListPreview() {
    JigmnnagaTheme {
        NotificationScreen(
            state = NotificationUiState(items = previewActivities),
            onBackClick = {}, onItemClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun NotificationEmptyPreview() {
    JigmnnagaTheme {
        NotificationScreen(
            state = NotificationUiState(),
            onBackClick = {}, onItemClick = {}
        )
    }
}
