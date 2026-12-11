package com.jigmnnaga.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.component.profileBackgroundOf
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme


/** 종 아이콘에 안 읽은 알림이 있을 때 보이는 점. UI 테스트에서 찾는 데 쓴다. */
const val NOTIFICATION_BADGE_TEST_TAG = "header-notification-badge"

// Figma HOM-001-02: 점 지름 9dp + 바깥 테두리 1.5dp(헤더 배경색). 종 버튼 원의 위에서 8dp, 오른쪽에서 7dp.
// 테두리를 안쪽으로 그리므로 전체 크기는 9 + 1.5 × 2 = 12dp이고, 위·오른쪽 간격은 테두리만큼 줄인다.
private val UNREAD_BADGE_SIZE = 12.dp
private val UNREAD_BADGE_BORDER = 1.5.dp
private val UNREAD_BADGE_TOP = 6.5.dp
private val UNREAD_BADGE_END = 5.5.dp

// 좌우 20dp inset은 부모 담당. 헤더는 68dp 콘텐츠 영역만 담당. 프로필 라벨은 원 안에 첫 글자만 표시한다.
// [hasUnreadNotification]이 true이면 종 아이콘 오른쪽 위에 안 읽은 알림 점을 표시한다.
@Composable
fun MainHeader(
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    profileLabel: String? = null,
    profileImageUrl: String? = null,
    profileColorIndex: Int = 0,
    hasUnreadNotification: Boolean = false
) {
    val profileBackground = profileBackgroundOf(profileColorIndex, isMe = true)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(AppDimens.MainHeaderHeight)
            .background(AppColors.MainGreen.Green200)
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.logo_mark),
            contentDescription = stringResource(R.string.app_logo_mark_description),
            modifier = Modifier.size(38.dp)
        )
        Spacer(Modifier.width(AppDimens.Spacing8))
        Image(
            painter = painterResource(R.drawable.logo_text),
            contentDescription = stringResource(R.string.app_logo_text_description),
            modifier = Modifier.size(width = 69.dp, height = 24.dp)
        )
        Spacer(Modifier.weight(1f))

        Box {
            CircleButton(
                contentDescription = stringResource(
                    if (hasUnreadNotification) R.string.notification_unread_description
                    else R.string.notification_description
                ),
                onClick = onNotificationClick,
                width = AppDimens.HeaderActionSize,
                height = AppDimens.HeaderActionSize,
                icon = painterResource(R.drawable.bell),
                iconSize = AppDimens.HeaderIconSize,
                backgroundColor = AppColors.Monotone.Gray100,
                contentColor = AppColors.MainGreen.Green700
            )
            // 안 읽은 알림이 있으면 종 아이콘 오른쪽 위에 점을 보여 준다. 클릭은 아래 버튼이 받는다.
            if (hasUnreadNotification) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = UNREAD_BADGE_TOP, end = UNREAD_BADGE_END)
                        .size(UNREAD_BADGE_SIZE)
                        .border(UNREAD_BADGE_BORDER, AppColors.MainGreen.Green200, CircleShape)
                        .background(AppColors.Danger.Red600, CircleShape)
                        .testTag(NOTIFICATION_BADGE_TEST_TAG)
                )
            }
        }
        Spacer(Modifier.width(AppDimens.Spacing8))
        if (profileImageUrl != null) {
            Box(
                modifier = Modifier
                    .size(AppDimens.HeaderActionSize)
                    .clip(CircleShape)
                    .background(profileBackground, CircleShape)
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = profileImageUrl,
                    contentDescription = stringResource(R.string.profile_description),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            CircleButton(
                contentDescription = stringResource(R.string.profile_description),
                onClick = onProfileClick,
                width = AppDimens.HeaderActionSize,
                height = AppDimens.HeaderActionSize,
                icon = painterResource(R.drawable.profile),
                iconSize = AppDimens.HeaderActionSize,
                text = null,
                textSize = MaterialTheme.typography.titleSmall.fontSize,
                backgroundColor = profileBackground,
                contentColor = AppColors.MainGreen.Green200
            )
        }
    }
}

// 네비게이션 바·IME inset은 부모 Scaffold 담당.
@Composable
fun MeetingHeader(
    onBackClick: () -> Unit,
    onCalendarClick: () -> Unit,
    onPlaceClick: () -> Unit,
    onMoreClick: () -> Unit,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    /** 방장 약속방에서만 넘긴다. null이면 확정 버튼을 그리지 않는다. */
    onConfirmClick: (() -> Unit)? = null
) {
    // 상태바 inset은 헤더가 직접 처리한다. 부모가 이미 inset을 소비했다면 추가 여백은 0이다.
    Row(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .fillMaxWidth()
            .height(AppDimens.MeetingHeaderHeight)
            .padding(horizontal = AppDimens.HeaderHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleButton(
            contentDescription = stringResource(R.string.back_description),
            onClick = onBackClick,
            width = AppDimens.HeaderActionSize,
            height = AppDimens.HeaderActionSize,
            icon = painterResource(R.drawable.chevron_left),
            iconSize = AppDimens.HeaderIconSize,
            backgroundColor = AppColors.MainGreen.Green200,
            contentColor = AppColors.Monotone.Gray700
        )
        Spacer(Modifier.width(AppDimens.HeaderActionGap))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.Monotone.SoftBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.Monotone.Gray500,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(AppDimens.HeaderActionGap))
        HeaderPillButton(
            contentDescription = stringResource(R.string.schedule_description),
            onClick = onCalendarClick,
            icon = painterResource(R.drawable.calendar),
            tintIcon = false
        )
        Spacer(Modifier.width(AppDimens.HeaderActionGap))
        HeaderPillButton(
            contentDescription = stringResource(R.string.place_description),
            onClick = onPlaceClick,
            icon = painterResource(R.drawable.place),
            tintIcon = false
        )
        if (onConfirmClick != null) {
            Spacer(Modifier.width(AppDimens.HeaderActionGap))
            HeaderPillButton(
                contentDescription = stringResource(R.string.confirm_description),
                onClick = onConfirmClick,
                icon = painterResource(R.drawable.check),
                tintIcon = true
            )
        }
        Spacer(Modifier.width(AppDimens.HeaderActionGap))
        // Figma: 더보기 버튼은 28x28. 공용 IconButton은 48dp라 쓰지 않는다.
        Box(
            modifier = Modifier
                .size(AppDimens.HeaderMoreButtonSize)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onMoreClick),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.more_vertical),
                contentDescription = stringResource(R.string.more_description),
                modifier = Modifier.size(width = 4.dp, height = 18.dp)
            )
        }
    }
}

/**
 * 방장·약속방 헤더의 알약 버튼(38x28). 공용 [CircleButton]은 터치 영역 보정으로 세로가 늘어날 수 있어
 * Figma 크기(38x28)를 그대로 지키도록 헤더 전용으로 직접 그린다.
 */
@Composable
private fun HeaderPillButton(
    contentDescription: String,
    onClick: () -> Unit,
    icon: Painter,
    tintIcon: Boolean
) {
    Box(
        modifier = Modifier
            .size(width = AppDimens.HeaderActionSize, height = AppDimens.CompactHeaderActionHeight)
            .clip(RoundedCornerShape(AppDimens.CompactHeaderActionRadius))
            .background(AppColors.MainGreen.Green600)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = icon,
            contentDescription = null,
            modifier = Modifier.size(AppDimens.HeaderIconSize),
            colorFilter = if (tintIcon) ColorFilter.tint(AppColors.MainGreen.Green200) else null
        )
    }
}

@Composable
fun BackHeader(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.MainGreen.Green200)
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(AppDimens.BackHeaderHeight)
            .padding(horizontal = AppDimens.HeaderHorizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        CircleButton(
            contentDescription = stringResource(R.string.back_description),
            onClick = onBackClick,
            width = AppDimens.HeaderActionSize,
            height = AppDimens.HeaderActionSize,
            icon = painterResource(R.drawable.chevron_left),
            iconSize = AppDimens.HeaderIconSize,
            backgroundColor = AppColors.MainGreen.Green200,
            contentColor = AppColors.Monotone.Gray700,
            modifier = Modifier.align(Alignment.CenterStart)
        )
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.Monotone.SoftBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun MainHeaderPreview() {
    JigmnnagaTheme {
        Column {
            MainHeader(onNotificationClick = {}, onProfileClick = {})
            MainHeader(onNotificationClick = {}, onProfileClick = {}, profileLabel = "나")
            MainHeader(onNotificationClick = {}, onProfileClick = {}, profileLabel = "나", hasUnreadNotification = true)
        }
    }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun MeetingHeaderPreview() {
    JigmnnagaTheme {
        MeetingHeader(
            onBackClick = {}, onCalendarClick = {}, onPlaceClick = {}, onMoreClick = {},
            title = "주말 산행과 맛집 방문을 함께하는 스터디 모임",
            subtitle = "4명 · 텍스트 채팅"
        )
    }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun BackHeaderPreview() {
    JigmnnagaTheme {
        BackHeader(title = "약속 만들기", onBackClick = {})
    }
}
