package com.jigmnnaga.presentation.appointment.placevote

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.AppButton
import com.jigmnnaga.core.designsystem.component.BackHeader
import com.jigmnnaga.core.designsystem.component.ButtonVariant
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme

/** 역할 구분은 호출자가 제공하는 상태/동작에만 영향을 주며, 서버 권한을 판정하지 않습니다. */
enum class PlaceVoteRole {
    HOST,
    PARTICIPANT
}

data class PlaceCandidateUiModel(
    val id: String,
    val name: String,
    val address: String? = null,
    /** 서버 또는 상위 화면에서 전달된 집계 문구. 예: "3/3명". 집계가 있을 때만 전달합니다. */
    val voteLabel: String? = null,
    /** 모든 멤버가 투표했으면 true. 배지 배경이 달라집니다. */
    val isVoteComplete: Boolean = false
)

data class PlaceVoteProgressMemberUiModel(
    val initial: String,
    val isMe: Boolean = false,
    /** 펼친 현황에 보여 줄 멤버 이름. */
    val name: String = initial,
    /** 이 멤버가 고른 장소 이름. 아직 고르지 않았으면 null. */
    val placeName: String? = null
)

/** 참여자 화면 상단의 선택 현황 카드. 값은 모두 호출 측에서 계산해 전달합니다. */
data class PlaceVoteProgressUiState(
    val members: List<PlaceVoteProgressMemberUiModel>,
    val title: String,
    val subtitle: String? = null,
    val statusLabel: String? = null
)

data class PlaceVoteUiState(
    val role: PlaceVoteRole,
    val searchQuery: String,
    val candidates: List<PlaceCandidateUiModel>,
    val selectedCandidateIds: Set<String>,
    /** 헤더에 표시되는 제목. 예: 약속방 이름 */
    val title: String,
    /** 본문 질문 문구. 예: "어디서 만날까요?" */
    val question: String,
    /** 후보 목록 위의 안내 문구. 예: "희망 위치 선택", "위치 선택·최대 5개" */
    val listLabel: String? = null,
    val submitLabel: String,
    val submitEnabled: Boolean = selectedCandidateIds.isNotEmpty(),
    /** 해당 Figma 화면에 검색 입력이 있을 때만 호출 측에서 표시합니다. */
    val showSearchInput: Boolean = false,
    /** 검색창 안내 문구. 비어 있으면 기본 문구를 사용합니다. 예: "역 이름 검색..." */
    val searchHint: String? = null,
    /** 후보가 없고 이 값이 있을 때 목록 자리에 표시합니다. 예: "검색 결과가 없어요" */
    val emptyMessage: String? = null,
    /** 해당 화면에 지도 영역이 정의되어 있지만 SDK가 연결되지 않은 경우에만 표시합니다. */
    val showMapUnavailableNotice: Boolean = false,
    val progress: PlaceVoteProgressUiState? = null,
    /** 내가 이미 장소를 골라 제출한 상태로 들어왔다. 목록은 보기만 하고 "다시 투표하기"로 수정한다. */
    val isReviewing: Boolean = false,
    /** 장소를 제출한 직후. 완료 화면을 보여 준다. */
    val isCompleted: Boolean = false
)

/**
 * 장소 검색·선택 UI. 검색 결과와 선택 상태는 모두 호출 측에서 소유합니다.
 * 이 화면은 실제 검색, 후보 저장 또는 투표 제출을 수행하지 않습니다.
 */
@Composable
fun PlaceVoteScreen(
    state: PlaceVoteUiState,
    onBackClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCandidateSelectionChange: (Set<String>) -> Unit,
    onSubmitSelection: () -> Unit,
    modifier: Modifier = Modifier,
    onRevote: () -> Unit = {},
    onGoToChat: () -> Unit = {}
) {
    if (state.isCompleted) {
        PlaceVoteCompletion(
            state = state,
            onBackClick = onBackClick,
            onGoToChat = onGoToChat,
            modifier = modifier
        )
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
    ) {
        BackHeader(title = state.title, onBackClick = onBackClick)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Spacing20)
        ) {
            state.progress?.let { progress ->
                PlaceVoteProgressCard(
                    progress = progress,
                    modifier = Modifier.padding(top = AppDimens.Spacing8)
                )
            }
            Text(
                text = state.question,
                style = MaterialTheme.typography.titleSmall,
                color = AppColors.Monotone.SoftBlack,
                modifier = Modifier.padding(
                    top = if (state.progress != null) AppDimens.Spacing16 else AppDimens.Spacing8
                )
            )
            if (state.showSearchInput) {
                PlaceSearchField(
                    value = state.searchQuery,
                    hint = state.searchHint ?: stringResource(R.string.place_vote_search_hint),
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppDimens.Spacing12)
                )
            }
            state.listLabel?.let { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.Monotone.Gray500,
                    modifier = Modifier.padding(top = AppDimens.Spacing12)
                )
            }
            if (state.showMapUnavailableNotice) {
                MapUnavailableNotice(modifier = Modifier.padding(top = AppDimens.Spacing12))
            }
            if (state.candidates.isEmpty() && state.emptyMessage != null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("place-empty-message"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Monotone.Gray500,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = AppDimens.Spacing12)
                        .testTag("place-candidate-list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.candidates, key = { it.id }) { candidate ->
                        val selected = candidate.id in state.selectedCandidateIds
                        PlaceCandidateCard(
                            candidate = candidate,
                            selected = selected,
                            onClick = {
                                if (state.isReviewing) return@PlaceCandidateCard
                                val updated = state.selectedCandidateIds.toMutableSet().apply {
                                    if (selected) remove(candidate.id) else add(candidate.id)
                                }
                                onCandidateSelectionChange(updated)
                            }
                        )
                    }
                }
            }
        }
        Surface(color = AppColors.MainGreen.Green200, shadowElevation = 0.dp) {
            AppButton(
                text = if (state.isReviewing) stringResource(R.string.place_vote_revote) else state.submitLabel,
                variant = ButtonVariant.DEFAULT,
                enabled = state.isReviewing || state.submitEnabled,
                onClick = if (state.isReviewing) onRevote else onSubmitSelection,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppDimens.Spacing20, vertical = AppDimens.Spacing12)
                    .testTag("place-vote-submit")
            )
        }
    }
}

/** 장소 제출 직후 화면. 일정 선택 완료 화면과 같은 모양이다. */
@Composable
private fun PlaceVoteCompletion(
    state: PlaceVoteUiState,
    onBackClick: () -> Unit,
    onGoToChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val me = stringResource(R.string.place_vote_complete_me)
    val labels = state.progress?.members.orEmpty().let { members ->
        val chosen = members.filter { it.placeName != null }
            .sortedByDescending { it.isMe }
            .map { if (it.isMe) me else it.name }
        val pending = members.filter { it.placeName == null }
            .map { if (it.isMe) me else stringResource(R.string.place_vote_complete_pending_member, it.name) }
        chosen to pending
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
            .testTag("place-vote-complete")
    ) {
        BackHeader(title = state.title, onBackClick = onBackClick)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Spacing20),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Surface(
                shape = CircleShape,
                color = AppColors.Monotone.Gray100,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.check),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = AppColors.MainGreen.Green700
                    )
                }
            }
            Spacer(Modifier.height(AppDimens.Spacing16))
            Text(
                text = stringResource(R.string.place_vote_complete_title),
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.Monotone.SoftBlack,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.appointment_schedule_complete_description),
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.Monotone.Gray600,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = AppDimens.Spacing8)
            )
            Spacer(Modifier.height(AppDimens.Spacing32))
            if (state.progress != null) {
                Surface(
                    color = AppColors.Monotone.White,
                    shape = RoundedCornerShape(AppDimens.Spacing16),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(AppDimens.Spacing12),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
                    ) {
                        Text(
                            text = stringResource(R.string.appointment_schedule_completion_status),
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.Monotone.SoftBlack
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)) {
                            (labels.first + labels.second).forEach { label ->
                                Surface(shape = CircleShape, color = AppColors.Monotone.Gray100) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AppColors.Monotone.Gray600,
                                        modifier = Modifier.padding(
                                            horizontal = AppDimens.Spacing8,
                                            vertical = AppDimens.Spacing4
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
        }
        AppButton(
            text = stringResource(R.string.appointment_schedule_go_to_chat),
            variant = ButtonVariant.DEFAULT,
            onClick = onGoToChat,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Spacing20, vertical = AppDimens.Spacing12)
                .testTag("place-vote-go-to-chat")
        )
    }
}

@Composable
private fun PlaceVoteProgressCard(
    progress: PlaceVoteProgressUiState,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.ButtonCornerRadius),
        color = AppColors.Monotone.White,
        border = BorderStroke(0.6.dp, AppColors.Monotone.Gray100)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .padding(horizontal = AppDimens.Spacing16, vertical = AppDimens.Spacing12)
                    .semantics(mergeDescendants = true) {}
                    .testTag("place-progress-toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                    progress.members.forEach { member -> PlaceVoteMemberAvatar(member) }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = progress.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AppColors.Monotone.SoftBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    progress.subtitle?.let { subtitle ->
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                            color = AppColors.Monotone.Gray500,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                progress.statusLabel?.let { status ->
                    Text(
                        text = status,
                        modifier = Modifier
                            .background(AppColors.SubYellow.Yellow600.copy(alpha = 0.18f), CircleShape)
                            .padding(horizontal = AppDimens.Spacing8, vertical = AppDimens.Spacing4),
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.SubYellow.Yellow600,
                        maxLines = 1
                    )
                }
                Icon(
                    painter = painterResource(if (expanded) R.drawable.chevron_up else R.drawable.chevron_down),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = Color.Unspecified
                )
            }
            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppDimens.Spacing16)
                        .padding(bottom = AppDimens.Spacing12)
                        .testTag("place-progress-members"),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
                ) {
                    progress.members.forEach { member ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
                        ) {
                            PlaceVoteMemberAvatar(member)
                            Text(
                                text = member.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AppColors.Monotone.SoftBlack,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = member.placeName ?: stringResource(R.string.place_vote_member_pending),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                                color = if (member.placeName != null) {
                                    AppColors.Monotone.SoftBlack
                                } else {
                                    AppColors.Monotone.Gray500
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceVoteMemberAvatar(member: PlaceVoteProgressMemberUiModel) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .background(
                if (member.isMe) AppColors.MainGreen.Green700 else AppColors.MainGreen.Green400,
                CircleShape
            )
            .border(1.7.dp, AppColors.Monotone.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = member.initial,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (member.isMe) AppColors.SubYellow.Yellow200 else AppColors.MainGreen.Green200,
            maxLines = 1
        )
    }
}

@Composable
internal fun PlaceSearchField(
    value: String,
    hint: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(AppDimens.ButtonCornerRadius),
        color = AppColors.Monotone.White,
        border = BorderStroke(1.dp, AppColors.Monotone.Gray100)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppDimens.Spacing16),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.search),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = Color.Unspecified
            )
            Spacer(Modifier.width(AppDimens.Spacing8))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = hint }
                    .testTag("place-search-input"),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Monotone.SoftBlack),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppColors.Monotone.SoftBlack.copy(alpha = 0.5f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

@Composable
private fun MapUnavailableNotice(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AppColors.Monotone.Gray100,
        shape = RoundedCornerShape(AppDimens.Spacing12)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppDimens.Spacing12, vertical = AppDimens.Spacing8),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.place_vote_map_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.Monotone.Gray700
            )
        }
    }
}

@Composable
private fun PlaceCandidateCard(
    candidate: PlaceCandidateUiModel,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                this.selected = selected
                contentDescription = buildString {
                    append(candidate.name)
                    candidate.address?.let { append(", ").append(it) }
                }
            }
            .clickable(role = Role.Checkbox, onClick = onClick)
            .testTag("place-candidate-${candidate.id}"),
        shape = RoundedCornerShape(AppDimens.ButtonCornerRadius),
        color = AppColors.Monotone.White,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) AppColors.MainGreen.Green500 else AppColors.Monotone.Gray100
        )
    ) {
        Row(
            modifier = Modifier.padding(AppDimens.Spacing16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(AppColors.Monotone.Gray100, RoundedCornerShape(AppDimens.Spacing12)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.place),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = AppColors.MainGreen.Green900
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)
            ) {
                Text(
                    text = candidate.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.Monotone.SoftBlack,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                candidate.address?.takeIf(String::isNotBlank)?.let { address ->
                    Text(
                        text = address,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = AppColors.Monotone.Gray500,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun PlaceVoteParticipantPreview() {
    JigmnnagaTheme {
        PlaceVoteScreen(
            state = PlaceVoteUiState(
                role = PlaceVoteRole.PARTICIPANT,
                searchQuery = "",
                candidates = listOf(
                    PlaceCandidateUiModel("gangnam", "강남역", "2호선, 신분당선·서울특별시 강남구 역삼동"),
                    PlaceCandidateUiModel("jamsil", "잠실역", "2호선, 8호선·서울특별시 송파구 잠실동")
                ),
                selectedCandidateIds = setOf("gangnam"),
                title = "중간고사 카공 모임",
                question = "어디서 만날까요?",
                listLabel = "희망 위치 선택",
                submitLabel = "저장",
                progress = PlaceVoteProgressUiState(
                    members = listOf(
                        PlaceVoteProgressMemberUiModel("태"),
                        PlaceVoteProgressMemberUiModel("하"),
                        PlaceVoteProgressMemberUiModel("나", isMe = true)
                    ),
                    title = "1명 선택 완료",
                    subtitle = "2명 더 선택하면 돼요!",
                    statusLabel = "장소 선택중"
                )
            ),
            onBackClick = {},
            onSearchQueryChange = {},
            onCandidateSelectionChange = {},
            onSubmitSelection = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun PlaceVoteHostVotePreview() {
    JigmnnagaTheme {
        PlaceVoteScreen(
            state = PlaceVoteUiState(
                role = PlaceVoteRole.HOST,
                searchQuery = "",
                candidates = listOf(
                    PlaceCandidateUiModel(
                        "gangnam", "강남역", "2호선, 신분당선·서울특별시 강남구 역삼동",
                        voteLabel = "3/3명", isVoteComplete = true
                    ),
                    PlaceCandidateUiModel(
                        "jamsil", "잠실역", "2호선, 8호선·서울특별시 송파구 잠실동",
                        voteLabel = "0/3명"
                    )
                ),
                selectedCandidateIds = emptySet(),
                title = "일정 조율",
                question = "어디서 만날까요?",
                submitLabel = "저장"
            ),
            onBackClick = {},
            onSearchQueryChange = {},
            onCandidateSelectionChange = {},
            onSubmitSelection = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun PlaceVoteSearchPreview() {
    JigmnnagaTheme {
        PlaceVoteScreen(
            state = PlaceVoteUiState(
                role = PlaceVoteRole.HOST,
                searchQuery = "",
                candidates = emptyList(),
                selectedCandidateIds = setOf("gangnam", "jamsil"),
                title = "중간고사 카공 모임",
                question = "어디서 만날까요?",
                listLabel = "위치 선택·최대 5개",
                submitLabel = "변경사항 저장",
                submitEnabled = true,
                showSearchInput = true,
                searchHint = "역 이름 검색..."
            ),
            onBackClick = {},
            onSearchQueryChange = {},
            onCandidateSelectionChange = {},
            onSubmitSelection = {}
        )
    }
}