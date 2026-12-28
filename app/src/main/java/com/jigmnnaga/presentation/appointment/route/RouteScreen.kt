package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.core.designsystem.component.ProfileAvatar
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.AppButton
import com.jigmnnaga.core.designsystem.component.AppButtonPair
import com.jigmnnaga.core.designsystem.component.ButtonVariant
import com.jigmnnaga.core.designsystem.component.MeetingHeader
import com.jigmnnaga.core.designsystem.component.ThreeDotsRefreshIndicator
import com.jigmnnaga.core.designsystem.component.pullRefreshContentOffset
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme

private val CardShape = RoundedCornerShape(16.dp)

/** 오래된 위치의 친구 카드에서 프로필과 이동수단 아이콘을 흐리게 보이는 정도. 지도 마커와 같은 값이다. */
private const val StaleDimAlpha = 0.55f

private fun TextStyle.sized(size: Int, line: Int, weight: FontWeight? = null): TextStyle =
    copy(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight ?: fontWeight)

/**
 * 이동 경로 화면(ROU-001) 표시 전용. 단계 전환과 모든 문구는 호출한 쪽이 [state]로 넘기고,
 * 이 화면은 누른 사실만 콜백으로 알린다. 상태바·내비게이션 바·IME inset은 부모 화면이 맡는다.
 */
@Composable
fun RouteScreen(
    state: RouteUiState,
    onBackClick: () -> Unit,
    onCalendarClick: () -> Unit,
    onPlaceClick: () -> Unit,
    onMoreClick: () -> Unit,
    onChatTabClick: () -> Unit,
    onMyCardClick: () -> Unit,
    onSelectTransport: (RouteTransport) -> Unit,
    onToggleOption: (RouteTransport) -> Unit,
    onSelectCandidate: (RouteTransport, Int) -> Unit = { _, _ -> },
    onStartMoving: () -> Unit,
    onToggleMyRoute: () -> Unit,
    onArrive: () -> Unit,
    onMyLocationClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenStartPicker: () -> Unit = {},
    onRetryOptions: () -> Unit = {},
    onCancelArrivalRequest: () -> Unit = {},
    onCorrectionClick: () -> Unit = {},
    onCancelCorrectionRequest: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
    ) {
        MeetingHeader(
            onBackClick = onBackClick,
            onCalendarClick = onCalendarClick,
            onPlaceClick = onPlaceClick,
            onMoreClick = onMoreClick,
            title = state.appointmentTitle,
            subtitle = state.memberSummary
        )
        RouteTabs(onChatClick = onChatTabClick)
        RouteBody(
            state = state,
            onMyCardClick = onMyCardClick,
            onSelectTransport = onSelectTransport,
            onToggleOption = onToggleOption,
            onSelectCandidate = onSelectCandidate,
            onStartMoving = onStartMoving,
            onToggleMyRoute = onToggleMyRoute,
            onArrive = onArrive,
            onMyLocationClick = onMyLocationClick,
            modifier = Modifier.weight(1f),
            onOpenStartPicker = onOpenStartPicker,
            onRetryOptions = onRetryOptions,
            onCancelArrivalRequest = onCancelArrivalRequest,
            onCorrectionClick = onCorrectionClick,
            onCancelCorrectionRequest = onCancelCorrectionRequest
        )
    }
}

/**
 * 헤더와 탭을 뺀 이동 경로 본문(스크롤 영역 + 하단 버튼). 약속방의 "지도·현황" 탭 안에 그대로 끼워 넣는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteBody(
    state: RouteUiState,
    onMyCardClick: () -> Unit,
    onSelectTransport: (RouteTransport) -> Unit,
    onToggleOption: (RouteTransport) -> Unit,
    onSelectCandidate: (RouteTransport, Int) -> Unit = { _, _ -> },
    onStartMoving: () -> Unit,
    onToggleMyRoute: () -> Unit,
    onArrive: () -> Unit,
    onMyLocationClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenStartPicker: () -> Unit = {},
    onRetryOptions: () -> Unit = {},
    onCancelArrivalRequest: () -> Unit = {},
    onCorrectionClick: () -> Unit = {},
    onCancelCorrectionRequest: () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val pullState = rememberPullToRefreshState()
    Column(modifier = modifier.fillMaxWidth()) {
        // 당겨서 새로고침은 스크롤 영역에서만 동작한다. 지도를 만지면 지도가 이동하므로 지도는 건드리지 않는다.
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            state = pullState,
            indicator = {
                ThreeDotsRefreshIndicator(
                    state = pullState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pullRefreshContentOffset(pullState)
                    .verticalScroll(rememberScrollState())
            ) {
                when (state.stage) {
                    RouteStage.OVERVIEW -> OverviewBody(state, onMyCardClick)
                    RouteStage.SELECT -> SelectBody(
                        state = state,
                        onSelectTransport = onSelectTransport,
                        onToggleOption = onToggleOption,
                        onSelectCandidate = onSelectCandidate,
                        onMyLocationClick = onMyLocationClick,
                        onOpenStartPicker = onOpenStartPicker,
                        onRetryOptions = onRetryOptions
                    )
                    RouteStage.MOVING -> MovingBody(
                        state = state,
                        onToggleMyRoute = onToggleMyRoute,
                        onMyLocationClick = onMyLocationClick,
                        onCorrectionClick = onCorrectionClick
                    )
                }
            }
        }

        ActionBar(
            state = state,
            onStartMoving = onStartMoving,
            onArrive = onArrive,
            onCancelArrivalRequest = onCancelArrivalRequest,
            onCancelCorrectionRequest = onCancelCorrectionRequest
        )
    }
}

@Composable
private fun RouteTabs(onChatClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.Spacing20)
            .padding(top = 24.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally)
    ) {
        RouteTab(
            label = stringResource(R.string.route_tab_chat),
            iconRes = R.drawable.chat,
            iconSize = 22,
            selected = false,
            onClick = onChatClick
        )
        RouteTab(
            label = stringResource(R.string.route_tab_map_status),
            iconRes = R.drawable.place,
            iconSize = 20,
            selected = true,
            onClick = {}
        )
    }
}

@Composable
private fun RouteTab(
    label: String,
    @DrawableRes iconRes: Int,
    iconSize: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = if (selected) AppColors.MainGreen.Green900 else AppColors.Monotone.Gray500
    Column(
        modifier = Modifier
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .testTag(if (selected) "route-tab-map" else "route-tab-chat")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(iconSize.dp),
                tint = color
            )
            Text(text = label, style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(if (selected) AppColors.MainGreen.Green700 else Color.Transparent)
        )
    }
}

// ---------------------------------------------------------------- 초기화면 (ROU-001-01)

@Composable
private fun OverviewBody(state: RouteUiState, onMyCardClick: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = AppDimens.Spacing20),
        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
    ) {
        RouteOverviewMap(state)
        MeetingTimeCard(state)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.route_member_status_title),
                style = MaterialTheme.typography.titleSmall,
                color = AppColors.Monotone.SoftBlack
            )
            LiveChip()
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.members.forEach { member ->
                OverviewMemberCard(member = member, onClick = if (member.isMe) onMyCardClick else null)
            }
        }
        Spacer(Modifier.height(AppDimens.Spacing8))
    }
}

@Composable
private fun MeetingTimeCard(state: RouteUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.MainGreen.Green600, CardShape)
            .padding(horizontal = AppDimens.Spacing16, vertical = AppDimens.Spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.route_expected_meeting_time),
                style = MaterialTheme.typography.labelMedium,
                color = AppColors.MainGreen.Green400
            )
            Row(
                modifier = Modifier.padding(top = 2.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = state.meetingTimeLabel,
                    style = MaterialTheme.typography.titleMedium.sized(18, 28),
                    color = AppColors.MainGreen.Green200
                )
                Text(
                    text = state.meetingTimeNote,
                    modifier = Modifier.padding(bottom = 4.dp),
                    style = MaterialTheme.typography.labelSmall.sized(10, 15),
                    color = AppColors.MainGreen.Green400
                )
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.route_friend_location_hint),
                style = MaterialTheme.typography.labelSmall.sized(9, 15),
                color = AppColors.MainGreen.Green300,
                textAlign = TextAlign.End
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.place),
                    contentDescription = null,
                    modifier = Modifier.size(10.dp),
                    tint = AppColors.MainGreen.Green200
                )
                Text(
                    text = state.destinationName,
                    style = MaterialTheme.typography.labelSmall.sized(11, 15, FontWeight.SemiBold),
                    color = AppColors.MainGreen.Green200,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LiveChip() {
    Row(
        modifier = Modifier
            .background(AppColors.Monotone.Gray100, CircleShape)
            .padding(horizontal = AppDimens.Spacing8, vertical = AppDimens.Spacing4),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.route_live_label),
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.Monotone.Gray600
        )
        Spacer(Modifier.width(AppDimens.Spacing4))
        Box(
            Modifier
                .size(6.dp)
                .background(AppColors.SubYellow.Yellow600, CircleShape)
        )
    }
}

@Composable
private fun OverviewMemberCard(member: RouteMemberUiState, onClick: (() -> Unit)?) {
    val clickModifier = if (onClick != null) {
        Modifier
            .clip(CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("route-my-card")
    } else {
        Modifier.testTag("route-member-${member.id}")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .then(clickModifier)
            .background(AppColors.Monotone.Gray300.copy(alpha = 0.12f), CardShape)
            .border(1.2.dp, AppColors.Monotone.Gray300.copy(alpha = 0.4f), CardShape)
            .padding(horizontal = AppDimens.Spacing16, vertical = AppDimens.Spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ProfileAvatar(
            name = member.name,
            size = 40.dp,
            profileColor = member.profileColor,
            profileImageUrl = member.profileImageUrl,
            isMe = member.isMe,
            modifier = Modifier.border(2.4.dp, AppColors.MainGreen.Green200, CircleShape)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.Monotone.SoftBlack
                )
                member.statusLabel?.let { StatusChip(it) }
            }
            Text(
                text = member.description,
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.Monotone.Gray500,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onClick != null) {
            Icon(
                painter = painterResource(R.drawable.chevron_left),
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = 180f },
                tint = AppColors.Monotone.Gray700
            )
        }
    }
}

@Composable
private fun StatusChip(label: String) {
    Row(
        modifier = Modifier
            .background(AppColors.Monotone.Gray300.copy(alpha = 0.2f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            Modifier
                .size(5.dp)
                .background(AppColors.Monotone.Gray300, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = AppColors.MainGreen.Green700
        )
    }
}

@Composable
private fun Avatar(
    letter: String,
    size: Int,
    background: Color,
    textColor: Color,
    ring: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(background, CircleShape)
            .then(
                if (ring) Modifier.border(2.4.dp, AppColors.MainGreen.Green200, CircleShape) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelSmall.sized(
                if (ring) 13 else 14,
                if (ring) 20 else 14,
                FontWeight.Bold
            ),
            color = textColor
        )
    }
}

// ---------------------------------------------------------------- 내 이동 경로 설정 (ROU-001-02)

@Composable
private fun SelectBody(
    state: RouteUiState,
    onSelectTransport: (RouteTransport) -> Unit,
    onToggleOption: (RouteTransport) -> Unit,
    onSelectCandidate: (RouteTransport, Int) -> Unit = { _, _ -> },
    onMyLocationClick: () -> Unit,
    onOpenStartPicker: () -> Unit,
    onRetryOptions: () -> Unit
) {
    RouteMap(state = state, onMyLocationClick = onMyLocationClick)
    Column(
        modifier = Modifier.padding(horizontal = AppDimens.Spacing20, vertical = AppDimens.Spacing12),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DestinationCard(state, onOpenStartPicker)
        when (state.optionsStatus) {
            RouteRequestStatus.LOADING -> OptionsSkeleton()
            RouteRequestStatus.FAILED -> OptionsFailedCard(onRetry = onRetryOptions)
            RouteRequestStatus.IDLE -> Unit
        }
        state.options.forEach { option ->
            OptionCard(
                option = option,
                selected = option.transport == state.selectedTransport,
                expanded = option.transport == state.expandedTransport,
                onSelect = { onSelectTransport(option.transport) },
                onToggle = { onToggleOption(option.transport) }
            )
            if (option.transport == state.expandedTransport) {
                val hasCandidates = option.candidates.size > 1
                StepDetailCard(
                    title = if (hasCandidates) {
                        stringResource(R.string.route_option_candidate_detail_title, option.candidateIndex + 1)
                    } else {
                        stringResource(R.string.route_option_detail_title, option.title)
                    },
                    totalLabel = null,
                    steps = option.steps,
                    footnote = stringResource(R.string.route_estimate_note),
                    modifier = Modifier.testTag("route-option-detail-${option.transport.name}"),
                    header = if (hasCandidates) {
                        { CandidateList(option = option, onSelect = onSelectCandidate) }
                    } else {
                        null
                    }
                )
            }
        }
        state.selectedOption?.timeSummary?.let { TimeSummaryCard(it) }
    }
}

/** 이동수단 후보를 불러오는 동안 보이는 뼈대 카드 세 줄(ROU-001-05). */
@Composable
private fun OptionsSkeleton() {
    Column(
        modifier = Modifier.testTag("route-options-loading"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RouteTransport.entries.forEach { transport ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(Color.White)
                    .border(1.dp, AppColors.Monotone.Gray100, CardShape)
                    .padding(horizontal = 14.dp, vertical = AppDimens.Spacing12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(AppColors.Monotone.Gray100, CircleShape)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(transport.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = AppColors.Monotone.Gray700
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBar(Modifier.width(110.dp).height(12.dp))
                    SkeletonBar(Modifier.fillMaxWidth(0.8f).height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun SkeletonBar(modifier: Modifier) {
    Box(modifier = modifier.background(AppColors.Monotone.Gray100, RoundedCornerShape(4.dp)))
}

/** 이동수단 후보를 불러오지 못했을 때의 안내 카드. "다시 시도"를 누르면 같은 출발 위치로 다시 조회한다. */
@Composable
private fun OptionsFailedCard(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .border(1.dp, AppColors.Monotone.Gray100, CardShape)
            .padding(horizontal = 20.dp, vertical = 18.dp)
            .testTag("route-options-failed"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.route_options_failed_title),
            style = MaterialTheme.typography.titleSmall.sized(15, 20),
            color = AppColors.Monotone.SoftBlack
        )
        Text(
            text = stringResource(R.string.route_options_failed_body),
            style = MaterialTheme.typography.labelSmall.sized(11, 16),
            color = AppColors.Monotone.Gray600
        )
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(AppColors.MainGreen.Green900)
                .clickable(role = Role.Button, onClick = onRetry)
                .heightIn(min = 36.dp)
                .padding(horizontal = 16.dp)
                .testTag("route-options-retry"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.route_options_retry),
                style = MaterialTheme.typography.titleSmall.sized(13, 18),
                color = AppColors.MainGreen.Green200
            )
        }
    }
}

@Composable
private fun DestinationCard(state: RouteUiState, onOpenStartPicker: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(horizontal = AppDimens.Spacing16, vertical = AppDimens.Spacing12)
            .testTag("route-destination-card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.place),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = AppColors.Monotone.SoftBlack
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = state.destinationName,
                style = MaterialTheme.typography.titleSmall.sized(15, 20),
                color = AppColors.Monotone.SoftBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // 출발 위치를 고르기 전에는 "출발 위치 선택", 고른 뒤에는 "○○에서 출발"을 보여 주고 누르면 선택 화면이 열린다.
            // 선택 화면을 열 수 없는 단계(약속 이동)에서는 고른 위치만 글자로 보여 주고, 없으면 "약속 장소"를 쓴다.
            val startText = state.startLocation?.let { stringResource(R.string.route_start_from, it.name) }
                ?: if (onOpenStartPicker != null) {
                    stringResource(R.string.route_start_pick_prompt)
                } else {
                    stringResource(R.string.route_destination_caption)
                }
            Text(
                text = startText,
                style = MaterialTheme.typography.labelSmall.sized(11, 16),
                color = AppColors.Monotone.Gray600,
                textDecoration = if (onOpenStartPicker != null) TextDecoration.Underline else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (onOpenStartPicker != null) {
                    Modifier
                        .clickable(onClick = onOpenStartPicker)
                        .testTag("route-start-location-link")
                } else {
                    Modifier
                }
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // 경로를 찾는 중이거나 찾지 못했으면 도착 예정 시각 대신 상태 문구를 보여 준다.
            val pending = state.optionsStatus != RouteRequestStatus.IDLE
            val estimateTitle = when (state.optionsStatus) {
                RouteRequestStatus.LOADING -> stringResource(R.string.route_estimate_loading)
                RouteRequestStatus.FAILED -> stringResource(R.string.route_estimate_unknown)
                RouteRequestStatus.IDLE -> state.destinationEstimateTitle
            }
            val estimateNote = if (pending && state.meetingTimeLabel.isNotBlank()) {
                stringResource(R.string.route_estimate_meeting, state.meetingTimeLabel)
            } else {
                state.destinationEstimateNote
            }
            Text(
                text = estimateTitle,
                modifier = Modifier.testTag("route-destination-estimate-title"),
                style = MaterialTheme.typography.titleSmall.sized(13, 18),
                color = AppColors.MainGreen.Green700
            )
            Text(
                text = estimateNote,
                style = MaterialTheme.typography.labelSmall.sized(11, 16),
                color = AppColors.Monotone.Gray600
            )
        }
    }
}

@Composable
private fun OptionCard(
    option: RouteOptionUiState,
    selected: Boolean,
    expanded: Boolean,
    onSelect: () -> Unit,
    onToggle: () -> Unit
) {
    val borderModifier = if (selected) {
        Modifier.border(1.5.dp, AppColors.MainGreen.Green700, CardShape)
    } else {
        Modifier.border(1.dp, AppColors.Monotone.Gray100, CardShape)
    }
    val toggleDescription = stringResource(
        if (expanded) R.string.route_collapse_description else R.string.route_expand_description,
        option.title
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Color.White)
            .then(borderModifier)
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = AppDimens.Spacing12)
            .testTag("route-option-${option.transport.name}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .background(
                    if (selected) AppColors.MainGreen.Green900 else AppColors.Monotone.Gray100,
                    CircleShape
                )
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(option.transport.iconRes()),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = if (selected) Color.White else AppColors.Monotone.Gray700
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = option.title,
                    style = MaterialTheme.typography.titleSmall.sized(15, 20),
                    color = AppColors.Monotone.SoftBlack
                )
                Text(
                    text = option.durationLabel,
                    style = MaterialTheme.typography.titleSmall.sized(13, 18),
                    color = AppColors.Monotone.SoftBlack
                )
                if (option.candidateIndex > 0) {
                    CandidateTag(
                        text = stringResource(R.string.route_option_candidate_title, option.candidateIndex + 1),
                        highlighted = false
                    )
                }
            }
            Text(
                text = option.summary,
                style = MaterialTheme.typography.labelSmall.sized(11, 16),
                color = AppColors.Monotone.Gray600,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { contentDescription = toggleDescription }
                .testTag("route-option-toggle-${option.transport.name}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(if (expanded) R.drawable.chevron_up else R.drawable.chevron_down),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = AppColors.Monotone.Gray700
            )
        }
    }
}

/** 같은 이동수단의 경로 후보 목록(ROU-001-02 / 06~09). 하나를 고르면 아래 상세와 위 줄이 그 후보로 바뀐다. */
@Composable
private fun CandidateList(option: RouteOptionUiState, onSelect: (RouteTransport, Int) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.route_option_candidates_caption, option.candidates.size),
            style = MaterialTheme.typography.labelSmall.sized(11, 16),
            color = AppColors.Monotone.Gray600
        )
        option.candidates.forEachIndexed { index, candidate ->
            val selected = index == option.candidateIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (selected) AppColors.MainGreen.Green200 else Color.White)
                    .border(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) AppColors.MainGreen.Green700 else AppColors.Monotone.Gray200,
                        shape
                    )
                    .clickable(role = Role.RadioButton) { onSelect(option.transport, index) }
                    .semantics { this.selected = selected }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("route-option-candidate-${option.transport.name}-$index"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(if (selected) AppColors.MainGreen.Green700 else Color.White, CircleShape)
                        .border(
                            1.5.dp,
                            if (selected) AppColors.MainGreen.Green700 else AppColors.Monotone.Gray300,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) Box(Modifier.size(8.dp).background(Color.White, CircleShape))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.route_option_candidate_title, index + 1),
                            style = MaterialTheme.typography.titleSmall.sized(13, 18),
                            color = AppColors.Monotone.SoftBlack
                        )
                        Text(
                            text = candidate.durationLabel,
                            style = MaterialTheme.typography.titleSmall.sized(13, 18),
                            color = AppColors.Monotone.SoftBlack
                        )
                        candidate.candidateTag?.let { CandidateTag(it, highlighted = index == 0) }
                    }
                    Text(
                        text = summaryText(candidate),
                        style = MaterialTheme.typography.labelSmall.sized(11, 16),
                        color = AppColors.Monotone.Gray600
                    )
                }
            }
        }
    }
}

private const val SUMMARY_ARROW = " → "

/** 후보 목록 요약: 탄 노선(버스·지하철)만 굵게 한 줄로 잇는다. 도보와 시간은 아래 상세에서 본다. 노선 정보가 없으면 요약을 그대로 쓴다. */
@Composable
private fun summaryText(option: RouteOptionUiState): AnnotatedString {
    val lines = option.summarySegments.filter { it.transit }
    if (lines.isEmpty()) return AnnotatedString(option.summary)
    return buildAnnotatedString {
        lines.forEachIndexed { index, segment ->
            if (index > 0) append(SUMMARY_ARROW)
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = AppColors.Monotone.SoftBlack)) {
                append(segment.name)
            }
        }
    }
}

@Composable
private fun CandidateTag(text: String, highlighted: Boolean) {
    Text(
        text = text,
        modifier = Modifier
            .background(
                if (highlighted) AppColors.MainGreen.Green700 else AppColors.SubYellow.Yellow500,
                CircleShape
            )
            .padding(horizontal = 7.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall.sized(10, 14),
        color = if (highlighted) Color.White else AppColors.SubYellow.Yellow900
    )
}

@Composable
private fun StepDetailCard(
    title: String,
    totalLabel: String?,
    steps: List<RouteStepUiState>,
    footnote: String,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(AppDimens.Spacing16),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        header?.invoke()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall.sized(14, 21),
                color = AppColors.Monotone.SoftBlack
            )
            totalLabel?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleSmall.sized(12, 18),
                    color = AppColors.MainGreen.Green700
                )
            }
        }
        RouteStepList(steps)
        Text(
            text = footnote,
            style = MaterialTheme.typography.labelSmall.sized(11, 17),
            color = AppColors.Monotone.Gray600
        )
    }
}

@Composable
private fun RouteStepList(steps: List<RouteStepUiState>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        steps.forEachIndexed { index, step ->
            val transit = step.kind == RouteStepKind.BUS ||
                step.kind == RouteStepKind.SUBWAY ||
                step.kind == RouteStepKind.TAXI
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(AppColors.Monotone.Gray100, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(step.kind.iconRes()),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (transit) AppColors.MainGreen.Green700 else AppColors.Monotone.Gray700
                        )
                    }
                    if (index != steps.lastIndex) {
                        Spacer(Modifier.height(2.dp))
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(30.dp)
                                .background(AppColors.Monotone.Gray300)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall.sized(13, 20),
                        color = if (transit) AppColors.MainGreen.Green700 else AppColors.Monotone.SoftBlack
                    )
                    Text(
                        text = step.description,
                        style = MaterialTheme.typography.labelSmall.sized(12, 18),
                        color = AppColors.Monotone.Gray700
                    )
                    Text(
                        text = step.timeLabel,
                        style = MaterialTheme.typography.labelSmall.sized(11, 17),
                        color = AppColors.Monotone.Gray600
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeSummaryCard(summary: RouteTimeSummaryUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.MainGreen.Green700, CardShape)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("route-time-summary"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SummaryColumn(
            caption = summary.startCaption,
            time = summary.startTime,
            note = summary.startNote,
            modifier = Modifier.weight(1f)
        )
        Box(
            Modifier
                .width(1.dp)
                .height(44.dp)
                .background(Color.White.copy(alpha = 0.3f))
        )
        SummaryColumn(
            caption = summary.endCaption,
            time = summary.endTime,
            note = summary.endNote,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryColumn(caption: String, time: String, note: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall.sized(11, 16),
            color = AppColors.MainGreen.Green200
        )
        Text(
            text = time,
            style = MaterialTheme.typography.titleMedium.sized(22, 30),
            color = Color.White,
            maxLines = 1
        )
        Text(
            text = note,
            style = MaterialTheme.typography.labelSmall.sized(10, 15),
            color = AppColors.MainGreen.Green200
        )
    }
}

// ---------------------------------------------------------------- 약속 이동 (ROU-001-03)

@Composable
private fun MovingBody(
    state: RouteUiState,
    onToggleMyRoute: () -> Unit,
    onMyLocationClick: () -> Unit,
    onCorrectionClick: () -> Unit
) {
    RouteMap(state = state, onMyLocationClick = onMyLocationClick)
    Column(
        modifier = Modifier.padding(horizontal = AppDimens.Spacing20, vertical = AppDimens.Spacing12),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DestinationCard(state)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.route_member_movement_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall.sized(14, 21),
                color = AppColors.Monotone.SoftBlack
            )
            // 도착한 참여자가 있으면 같은 자리에 "도착 시각 수정"을 보여 준다(Figma ROU-001-03 10·11).
            if (state.canRequestCorrection) {
                Text(
                    text = stringResource(R.string.route_correction_entry),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(role = Role.Button, onClick = onCorrectionClick)
                        .testTag("route-correction-entry"),
                    style = MaterialTheme.typography.labelSmall.sized(11, 17),
                    color = AppColors.Monotone.Gray600
                )
            } else {
                Text(
                    text = stringResource(R.string.route_my_route_only_hint),
                    style = MaterialTheme.typography.labelSmall.sized(11, 17),
                    color = AppColors.Monotone.Gray600
                )
            }
        }
        val moving = state.moving
        state.members.forEach { member ->
            if (member.isMe && moving != null) {
                val (title, subtitle) = myRouteCardTexts(state, moving)
                MyRouteCard(
                    member = member,
                    moving = moving,
                    title = title,
                    subtitle = subtitle,
                    expanded = state.isMyRouteExpanded,
                    onToggle = onToggleMyRoute
                )
            } else {
                FriendCard(member)
            }
        }
        moving?.let { TimeSummaryCard(it.timeSummary) }
    }
}

/**
 * 내 카드의 두 줄. 위치 공유 종료, 수동 도착 요청(승인 대기·거절·GPS 도착 후 시각 확인), 확인해 줄 참여자 없음 순서로
 * 이동 중 문구 대신 보여 준다(Figma ROU-001-03 03·05·06·07·08).
 */
@Composable
private fun myRouteCardTexts(state: RouteUiState, moving: RouteMovingUiState): Pair<String, String> {
    val request = state.arrivalRequest
    val correction = state.correctionRequest
    return when {
        state.showsArrivalTimeCheck -> stringResource(R.string.route_my_title_arrival_time_check) to
            stringResource(R.string.route_my_subtitle_arrival_time_check)
        correction != null -> stringResource(R.string.route_my_title_correction_pending) to
            correctionPendingSubtitle(correction)
        state.showsSharingEnded -> stringResource(R.string.route_my_title_sharing_ended) to
            stringResource(R.string.route_my_subtitle_sharing_ended)
        moving.hasArrived -> moving.myTitle to moving.mySubtitle
        request.isPending -> stringResource(R.string.route_my_title_arrival_pending) to
            stringResource(R.string.route_my_subtitle_arrival_pending)
        request.isCoolingDown -> stringResource(R.string.route_my_title_arrival_rejected) to
            stringResource(R.string.route_my_subtitle_arrival_rejected)
        !state.hasArrivalApprover -> moving.myTitle to stringResource(R.string.route_my_subtitle_no_arrival_approver)
        else -> moving.myTitle to moving.mySubtitle
    }
}

/** 수정 요청 대기 중인 내 카드 두 번째 줄. 예: "태양 도착 시각 오후 4:58 → 4:52 수정 요청" */
@Composable
private fun correctionPendingSubtitle(correction: RouteCorrectionRequestUiState): String {
    val name = if (correction.targetIsMe) stringResource(R.string.route_correction_me) else correction.targetName
    val previous = correction.previousArrivedAtMillis
    return if (previous != null) {
        stringResource(
            R.string.route_my_subtitle_correction_pending,
            name,
            RouteTime.formatClock(previous),
            RouteTime.formatClockShort(correction.proposedArrivedAtMillis)
        )
    } else {
        stringResource(
            R.string.route_my_subtitle_correction_pending_no_previous,
            name,
            RouteTime.formatClock(correction.proposedArrivedAtMillis)
        )
    }
}

@Composable
private fun MyRouteCard(
    member: RouteMemberUiState,
    moving: RouteMovingUiState,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val toggleDescription = stringResource(
        if (expanded) R.string.route_my_route_collapse_description else R.string.route_my_route_expand_description
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Color.White)
            .border(1.5.dp, AppColors.MainGreen.Green700, CardShape)
            .padding(14.dp)
            .testTag("route-my-route-card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { contentDescription = toggleDescription }
                .testTag("route-my-route-toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileAvatar(
                name = member.name,
                size = 38.dp,
                profileColor = member.profileColor,
                profileImageUrl = member.profileImageUrl,
                isMe = true
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.sized(14, 21),
                    color = AppColors.Monotone.SoftBlack
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.sized(12, 18),
                    color = AppColors.Monotone.Gray600
                )
            }
            Icon(
                painter = painterResource(if (expanded) R.drawable.chevron_up else R.drawable.chevron_down),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = AppColors.Monotone.Gray700
            )
        }
        if (expanded) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(AppColors.Monotone.Gray100)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.route_my_route_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall.sized(14, 21),
                    color = AppColors.Monotone.SoftBlack
                )
                Text(
                    text = moving.routeTotalLabel,
                    style = MaterialTheme.typography.titleSmall.sized(12, 18),
                    color = AppColors.MainGreen.Green700
                )
            }
            RouteStepList(moving.steps)
            Text(
                text = moving.footnote,
                style = MaterialTheme.typography.labelSmall.sized(11, 17),
                color = AppColors.Monotone.Gray600,
                modifier = Modifier.testTag("route-my-route-detail")
            )
        }
    }
}

@Composable
private fun FriendCard(member: RouteMemberUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(AppDimens.Spacing12)
            .testTag("route-member-${member.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProfileAvatar(
            name = member.name,
            size = 38.dp,
            profileColor = member.profileColor,
            profileImageUrl = member.profileImageUrl,
            modifier = Modifier.alpha(if (member.hasStaleLocation) StaleDimAlpha else 1f)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = member.name,
                style = MaterialTheme.typography.titleSmall.sized(14, 21),
                color = AppColors.Monotone.SoftBlack
            )
            Text(
                text = member.staleMinutes?.takeIf { member.hasStaleLocation }
                    ?.let { RouteTravelLabels().staleCardLine(it) }
                    ?: member.description,
                style = MaterialTheme.typography.labelSmall.sized(12, 18),
                color = AppColors.Monotone.Gray600
            )
        }
        member.transport?.let {
            Icon(
                painter = painterResource(it.iconRes()),
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .alpha(if (member.hasStaleLocation) StaleDimAlpha else 1f),
                tint = AppColors.Monotone.Gray700
            )
        }
    }
}

// ---------------------------------------------------------------- 하단 버튼

@Composable
private fun ActionBar(
    state: RouteUiState,
    onStartMoving: () -> Unit,
    onArrive: () -> Unit,
    onCancelArrivalRequest: () -> Unit,
    onCancelCorrectionRequest: () -> Unit
) {
    val moving = state.moving
    val request = state.arrivalRequest
    if (state.actionStatus == RouteRequestStatus.FAILED) {
        Text(
            text = stringResource(R.string.route_action_failed),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Spacing20)
                .padding(bottom = AppDimens.Spacing8)
                .testTag("route-action-failed"),
            style = MaterialTheme.typography.labelSmall.sized(12, 18),
            color = AppColors.Danger.Red600,
            textAlign = TextAlign.Center
        )
    }
    val buttonModifier = Modifier
        .padding(horizontal = AppDimens.Spacing20)
        .padding(top = 1.dp, bottom = 15.dp)
    // 승인 대기 중에는 왼쪽 "요청 취소", 오른쪽 비활성 "승인 대기 중"(GPS로 먼저 도착했으면 "시각 확인 대기 중")을 둔다.
    if (state.stage == RouteStage.MOVING && request.isPending && !state.showsSharingEnded) {
        AppButtonPair(
            leftText = stringResource(R.string.route_action_cancel_arrival_request),
            rightText = stringResource(
                if (moving?.hasArrived == true) {
                    R.string.route_action_arrival_time_check_pending
                } else {
                    R.string.route_action_arrival_pending
                }
            ),
            onLeftClick = onCancelArrivalRequest,
            onRightClick = {},
            leftEnabled = state.actionStatus != RouteRequestStatus.LOADING,
            rightEnabled = false,
            modifier = buttonModifier,
            leftTestTag = "route-arrival-cancel-button",
            rightTestTag = "route-action-button"
        )
        return
    }
    // 도착 시각 수정 요청을 보낸 뒤에는 왼쪽 "요청 취소", 오른쪽 비활성 "수정 승인 대기 중"을 둔다(Figma ROU-001-03 11).
    if (state.stage == RouteStage.MOVING && state.correctionRequest != null) {
        AppButtonPair(
            leftText = stringResource(R.string.route_action_cancel_arrival_request),
            rightText = stringResource(R.string.route_action_correction_pending),
            onLeftClick = onCancelCorrectionRequest,
            onRightClick = {},
            rightEnabled = false,
            modifier = buttonModifier,
            leftTestTag = "route-correction-cancel-button",
            rightTestTag = "route-action-button"
        )
        return
    }
    val label = when (state.stage) {
        RouteStage.OVERVIEW -> stringResource(R.string.route_action_leave_now)
        RouteStage.SELECT -> stringResource(R.string.route_action_depart_now)
        RouteStage.MOVING -> when {
            state.showsSharingEnded -> stringResource(R.string.route_action_sharing_ended)
            moving?.hasArrived == true -> stringResource(R.string.route_action_arrive)
            request.isCoolingDown -> stringResource(
                R.string.route_action_arrival_retry_wait,
                request.retryRemainingSeconds
            )
            !state.hasArrivalApprover -> stringResource(R.string.route_action_arrival_unavailable)
            state.canArrive() -> stringResource(R.string.route_action_request_arrival)
            else -> stringResource(R.string.route_action_moving)
        }
    }
    val enabled = when (state.stage) {
        RouteStage.OVERVIEW -> false
        RouteStage.SELECT -> state.canStart()
        RouteStage.MOVING -> state.canArrive()
    }
    AppButton(
        text = label,
        variant = ButtonVariant.DEFAULT,
        enabled = enabled,
        onClick = if (state.stage == RouteStage.MOVING) onArrive else onStartMoving,
        modifier = buttonModifier.testTag("route-action-button")
    )
}

// ---------------------------------------------------------------- 미리보기

@Composable
private fun RoutePreview(state: RouteUiState) {
    JigmnnagaTheme {
        RouteScreen(
            state = state,
            onBackClick = {},
            onCalendarClick = {},
            onPlaceClick = {},
            onMoreClick = {},
            onChatTabClick = {},
            onMyCardClick = {},
            onSelectTransport = {},
            onToggleOption = {},
            onStartMoving = {},
            onToggleMyRoute = {},
            onArrive = {},
            onMyLocationClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun RouteOverviewPreview() = RoutePreview(RouteSampleData.overview)

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun RouteSelectPreview() = RoutePreview(RouteSampleData.selecting)

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun RouteSelectLoadingPreview() = RoutePreview(
    RouteSampleData.selecting.copy(
        options = emptyList(),
        destinationEstimateTitle = "",
        destinationEstimateNote = "",
        optionsStatus = RouteRequestStatus.LOADING
    )
)

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun RouteSelectFailedPreview() = RoutePreview(
    RouteSampleData.selecting.copy(
        options = emptyList(),
        destinationEstimateTitle = "",
        destinationEstimateNote = "",
        optionsStatus = RouteRequestStatus.FAILED
    )
)

@Preview(showBackground = true, widthDp = 412, heightDp = 1140)
@Composable
private fun RouteSelectBusExpandedPreview() =
    RoutePreview(RouteSampleData.selecting.toggleOptionExpanded(RouteTransport.BUS))

@Preview(showBackground = true, widthDp = 412, heightDp = 1140)
@Composable
private fun RouteSelectSubwayExpandedPreview() =
    RoutePreview(RouteSampleData.selecting.toggleOptionExpanded(RouteTransport.SUBWAY))

@Preview(showBackground = true, widthDp = 412, heightDp = 1140)
@Composable
private fun RouteSelectTaxiExpandedPreview() =
    RoutePreview(RouteSampleData.selecting.toggleOptionExpanded(RouteTransport.TAXI))

@Preview(showBackground = true, widthDp = 412, heightDp = 960)
@Composable
private fun RouteSelectBusSelectedPreview() =
    RoutePreview(RouteSampleData.selecting.selectTransport(RouteTransport.BUS))

@Preview(showBackground = true, widthDp = 412, heightDp = 960)
@Composable
private fun RouteMovingPreview() = RoutePreview(RouteSampleData.moving)

@Preview(showBackground = true, widthDp = 412, heightDp = 1250)
@Composable
private fun RouteMovingExpandedPreview() =
    RoutePreview(RouteSampleData.moving.toggleMyRouteExpanded())

@Preview(showBackground = true, widthDp = 412, heightDp = 960)
@Composable
private fun RouteNearArrivalPreview() = RoutePreview(RouteSampleData.nearArrival)

@Preview(showBackground = true, widthDp = 412, heightDp = 960)
@Composable
private fun RouteArrivedPreview() = RoutePreview(RouteSampleData.arrived)

@Preview(showBackground = true, widthDp = 412, heightDp = 892, name = "ROU-001-03 / 03 수동 도착 · 승인 대기")
@Composable
private fun RouteArrivalPendingPreview() = RoutePreview(RouteSampleData.moving.requestArrival())

@Preview(showBackground = true, widthDp = 412, heightDp = 892, name = "ROU-001-03 / 06 수동 도착 · 요청 거절")
@Composable
private fun RouteArrivalRejectedPreview() =
    RoutePreview(RouteSampleData.moving.requestArrival().arrivalRequestRejected(52))

@Preview(showBackground = true, widthDp = 412, heightDp = 892, name = "ROU-001-03 / 07 수동 도착 · 확인해 줄 참여자 없음")
@Composable
private fun RouteArrivalNoApproverPreview() =
    RoutePreview(RouteSampleData.moving.let { state -> state.copy(members = state.members.filter { it.isMe }) })

@Preview(showBackground = true, widthDp = 412, heightDp = 892, name = "ROU-001-03 / 08 GPS 도착 완료 · 시각 확인 대기")
@Composable
private fun RouteArrivalTimeCheckPreview() =
    RoutePreview(RouteSampleData.moving.requestArrival().forceArrive())

@Preview(showBackground = true, widthDp = 412, heightDp = 892, name = "ROU-001-03 / 11 도착 시각 수정 · 승인 대기")
@Composable
private fun RouteCorrectionPendingPreview() = RoutePreview(
    RouteSampleData.arrived.copy(
        correctionRequest = RouteCorrectionRequestUiState(
            targetId = "2",
            targetName = "태양",
            targetIsMe = false,
            previousArrivedAtMillis = 1_797_760_680_000L,
            proposedArrivedAtMillis = 1_797_760_320_000L
        )
    )
)
