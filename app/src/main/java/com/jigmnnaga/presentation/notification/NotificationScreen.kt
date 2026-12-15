package com.jigmnnaga.presentation.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
 * 알림 화면(HOM-003) 순수 UI. 초대·활동 알림을 탭 없이 카드 한 목록으로 보여 준다.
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items = items, key = { it.id }) { item ->
            ActivityNotificationRow(item = item, onClick = { onClick(item.id) })
        }
    }
}

/** 알림 아이콘 원의 배경색. Figma 개편안(HOM-003-02)의 연두색. */
private val NotificationIconCircleColor = Color(0xFFDCE5CD)

@Composable
private fun ActivityNotificationRow(
    item: ActivityNotificationItem,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val unreadDescription = stringResource(R.string.notification_unread_item_description)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AppColors.Monotone.White)
            // Figma(HOM-003-02): 안 읽은 알림은 빨간 테두리, 읽은 알림은 옅은 회색 테두리.
            .border(
                width = if (item.unread) 1.5.dp else 1.dp,
                color = if (item.unread) AppColors.Danger.Red600 else AppColors.Monotone.Gray200,
                shape = shape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp)
            .semantics { if (item.unread) stateDescription = unreadDescription }
            .testTag("notification-activity-${item.id}"),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(NotificationIconCircleColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(item.type.iconRes()),
                contentDescription = null,
                tint = AppColors.MainGreen.Green700,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item.appointmentName?.let { appointmentName ->
                Text(
                    text = appointmentName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = AppColors.MainGreen.Green700
                )
            }
            Text(
                text = item.message,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = AppColors.Monotone.SoftBlack
            )
            if (item.time.isNotEmpty()) {
                Text(
                    text = item.time,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.sp),
                    color = AppColors.Monotone.Gray500
                )
            }
        }
    }
}

private fun ActivityNotificationType.iconRes(): Int = when (this) {
    ActivityNotificationType.INVITED -> R.drawable.email
    ActivityNotificationType.DEPARTED -> R.drawable.walking
    ActivityNotificationType.ARRIVED -> R.drawable.place
    ActivityNotificationType.JOINED -> R.drawable.participation_confirm
    ActivityNotificationType.MESSAGE -> R.drawable.chat
    ActivityNotificationType.REMINDER -> R.drawable.bell
}

private val previewActivities = listOf(
    ActivityNotificationItem(
        0, ActivityNotificationType.INVITED, "태양님이 약속에 초대했어요", "스터디", "방금", unread = true
    ),
    ActivityNotificationItem(
        1, ActivityNotificationType.ARRIVED, "지우가 도착했어요", "금요일 저녁 모임", "32분 전", unread = true
    ),
    ActivityNotificationItem(2, ActivityNotificationType.JOINED, "하은이 약속에 참여했어요", "금요일 저녁 모임", "1시간 전"),
    ActivityNotificationItem(3, ActivityNotificationType.REMINDER, "약속이 1시간 후에 시작해요", "스터디 모임", "어제"),
    ActivityNotificationItem(4, ActivityNotificationType.DEPARTED, "민준이 출발했어요", "스터디 모임", "어제"),
    ActivityNotificationItem(5, ActivityNotificationType.MESSAGE, "새 메시지가 도착했어요", "주말 영화 모임", "어제")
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
