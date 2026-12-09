package com.jigmnnaga.presentation.appointment.hostconfirmation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import com.jigmnnaga.presentation.appointment.placevote.PlaceSearchField

/**
 * 방장 약속 확정 화면. 요약 화면에서 날짜·시간 / 장소 / 세부 장소를 항목별로 따로 확정한다.
 * 부모가 이동, 저장 규칙, 서버 값을 맡고 이 화면은 상태를 그리고 동작을 전달만 한다.
 */
@Composable
fun HostAppointmentConfirmationScreen(
    state: HostConfirmationUiState,
    actions: HostConfirmationActions,
    modifier: Modifier = Modifier
) {
    if (state.isCompleted) {
        CompletedContent(actions = actions, modifier = modifier)
        return
    }
    val headerTitle = when (state.step) {
        HostConfirmationStep.REVIEW -> stringResource(R.string.host_confirmation_header)
        HostConfirmationStep.DATE_TIME -> stringResource(R.string.host_confirmation_date_time_header)
        HostConfirmationStep.PLACE -> stringResource(R.string.host_confirmation_place_header)
        HostConfirmationStep.DETAIL_LOCATION -> state.appointmentTitle
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
            .testTag("host-confirmation-screen")
    ) {
        BackHeader(title = headerTitle, onBackClick = actions.onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.Spacing20)
                .padding(top = AppDimens.Spacing16, bottom = AppDimens.Spacing24),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing20)
        ) {
            when (state.step) {
                HostConfirmationStep.REVIEW -> ReviewContent(state, actions)
                HostConfirmationStep.DATE_TIME -> DateTimeContent(state, actions)
                HostConfirmationStep.PLACE -> PlaceContent(state, actions)
                HostConfirmationStep.DETAIL_LOCATION -> DetailLocationContent(state, actions)
            }
        }

        if (state.step == HostConfirmationStep.REVIEW) {
            AppButton(
                text = stringResource(R.string.host_confirmation_final_confirm),
                enabled = state.canFinalConfirm,
                onClick = actions.onFinalConfirm,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppDimens.Spacing20)
                    .padding(top = AppDimens.Spacing12, bottom = AppDimens.Spacing16)
                    .testTag("host-final-confirm")
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppDimens.Spacing20)
                    .padding(top = AppDimens.Spacing12, bottom = AppDimens.Spacing16),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.step == HostConfirmationStep.DETAIL_LOCATION && state.isEditing && !state.detailLocation.confirmed) {
                    Text(
                        text = stringResource(R.string.host_confirmation_choose_later),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button, onClick = actions.onChooseDetailLater)
                            .padding(horizontal = AppDimens.Spacing12, vertical = AppDimens.Spacing12)
                            .testTag("choose-detail-later"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Monotone.Gray600
                    )
                }
                if (state.isEditing) {
                    AppButton(
                        text = stringResource(R.string.host_confirmation_save),
                        enabled = state.canSave,
                        onClick = actions.onSave,
                        modifier = Modifier.fillMaxWidth().testTag("host-save")
                    )
                } else {
                    AppButton(
                        text = stringResource(R.string.host_confirmation_change_button),
                        onClick = actions.onStartEditing,
                        modifier = Modifier.fillMaxWidth().testTag("host-start-editing")
                    )
                }
            }
        }
    }
}

/** 최종 확정 완료 화면(Figma APT-004-04 약속 최종 확정). 확정 안내와 약속방 이동 버튼만 둔다. */
@Composable
private fun CompletedContent(actions: HostConfirmationActions, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
            .testTag("host-confirmation-completed")
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Spacing20),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(AppColors.MainGreen.Green700.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.check),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    colorFilter = ColorFilter.tint(AppColors.MainGreen.Green800)
                )
            }
            Text(
                text = stringResource(R.string.host_confirmation_completed_title),
                modifier = Modifier
                    .padding(top = AppDimens.Spacing20)
                    .testTag("host-confirmation-completed-title"),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = AppColors.Monotone.SoftBlack,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.host_confirmation_completed_description),
                modifier = Modifier.padding(top = AppDimens.Spacing8),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
                color = AppColors.Monotone.Gray500,
                textAlign = TextAlign.Center
            )
        }
        AppButton(
            text = stringResource(R.string.host_confirmation_go_to_room),
            onClick = actions.onGoToRoom,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Spacing20)
                .padding(top = AppDimens.Spacing12, bottom = AppDimens.Spacing16)
                .testTag("host-confirmation-go-to-room")
        )
    }
}

@Composable
private fun ReviewContent(state: HostConfirmationUiState, actions: HostConfirmationActions) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)) {
        Text(
            text = state.appointmentTitle,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.Monotone.Gray600,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.host_confirmation_review_heading),
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.Monotone.SoftBlack
        )
        Text(
            text = stringResource(R.string.host_confirmation_review_description),
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.Monotone.Gray700
        )
    }
    ConfirmationCard(
        iconRes = R.drawable.host_confirmation_date_time,
        title = stringResource(R.string.host_confirmation_card_date_time),
        card = state.dateTime,
        supportingText = voteSummary(state.dateTime, R.string.host_confirmation_vote_summary_dates, R.string.host_confirmation_candidates_dates),
        actionText = stringResource(
            if (state.dateTime.confirmed) R.string.host_confirmation_change_date_time else R.string.host_confirmation_confirm_date_time
        ),
        onAction = actions.onEditDateTime,
        tag = "edit-date-time"
    )
    ConfirmationCard(
        iconRes = R.drawable.host_confirmation_place,
        title = stringResource(R.string.host_confirmation_card_place),
        card = state.place,
        supportingText = voteSummary(state.place, R.string.host_confirmation_vote_summary_places, R.string.host_confirmation_candidates_places),
        actionText = stringResource(
            if (state.place.confirmed) R.string.host_confirmation_change_place else R.string.host_confirmation_confirm_place
        ),
        onAction = actions.onEditPlace,
        tag = "edit-place"
    )
    ConfirmationCard(
        iconRes = R.drawable.location_sharing_settings,
        title = stringResource(R.string.host_confirmation_card_detail_location),
        card = state.detailLocation,
        supportingText = stringResource(R.string.host_confirmation_detail_location_hint),
        actionText = stringResource(
            if (state.detailLocation.confirmed) R.string.host_confirmation_change_detail_location else R.string.host_confirmation_confirm_detail_location
        ),
        onAction = actions.onOpenDetailLocation,
        tag = "open-detail-location"
    )
}

/** "후보 8개 · 3명 중 2명 투표". 투표 현황을 아직 모르면 후보 수만, 후보 수도 모르면 null. */
@Composable
private fun voteSummary(card: HostConfirmationCard, summaryRes: Int, candidatesOnlyRes: Int): String? {
    val candidates = card.candidateCount ?: return null
    val total = card.totalCount
    val voted = card.votedCount
    return if (total != null && voted != null) {
        stringResource(summaryRes, candidates, total, voted)
    } else {
        stringResource(candidatesOnlyRes, candidates)
    }
}

@Composable
private fun ConfirmationCard(
    iconRes: Int,
    title: String,
    card: HostConfirmationCard,
    supportingText: String?,
    actionText: String,
    onAction: () -> Unit,
    tag: String
) {
    // Figma(APT-004-04): 반경 12, 테두리 1, 안쪽 여백 18, 간격 12.
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("card-$tag"),
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Monotone.White,
        border = BorderStroke(1.dp, CardBorderColor)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(IconBackgroundColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(AppDimens.HeaderIconSize),
                        tint = Color.Unspecified
                    )
                }
                Text(
                    text = title,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.Monotone.SoftBlack
                )
                StatusBadge(confirmed = card.confirmed, modifier = Modifier.testTag("badge-$tag"))
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)) {
                Text(
                    text = card.value?.takeIf(String::isNotBlank)
                        ?: stringResource(R.string.host_confirmation_not_confirmed_yet),
                    style = if (card.confirmed) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = if (card.confirmed) AppColors.Monotone.SoftBlack else BodyTextColor
                )
                supportingText?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = BodyTextColor)
                }
            }
            CardActionButton(text = actionText, onClick = onAction, modifier = Modifier.testTag(tag))
        }
    }
}

/** 카드 안 버튼. Figma 기준 높이 48(세로 여백 12 + 글자 24), 반경 16. 공용 [AppButton]은 더 커서 쓰지 않는다. */
@Composable
private fun CardActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.ButtonCornerRadius),
        color = AppColors.MainGreen.Green900,
        contentColor = AppColors.MainGreen.Green200
    ) {
        Box(
            modifier = Modifier.padding(vertical = AppDimens.Spacing12),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun StatusBadge(confirmed: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (confirmed) AppColors.MainGreen.Green300 else CardBorderColor
    ) {
        Text(
            text = stringResource(
                if (confirmed) R.string.host_confirmation_badge_confirmed else R.string.host_confirmation_badge_unconfirmed
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = AppDimens.Spacing4),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (confirmed) AppColors.MainGreen.Green900 else BodyTextColor
        )
    }
}

private val CardBorderColor = Color(0xFFEEF0ED)
private val IconBackgroundColor = Color(0xFFEDF1E5)
private val BodyTextColor = Color(0xFF555B56)

@Composable
private fun SelectionHeading(state: HostConfirmationUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)) {
        Text(
            text = state.appointmentTitle,
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.Monotone.SoftBlack
        )
        Text(
            text = stringResource(R.string.host_confirmation_select_description),
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.Monotone.Gray700
        )
    }
}

@Composable
private fun DateTimeContent(state: HostConfirmationUiState, actions: HostConfirmationActions) {
    HostConfirmationDateTimeBody(state, actions.onSelectTimeCell, actions.onChangeConfirmedTime)
}

@Composable
private fun PlaceContent(state: HostConfirmationUiState, actions: HostConfirmationActions) {
    SelectionHeading(state)
    Text(
        text = stringResource(R.string.host_confirmation_place_question),
        style = MaterialTheme.typography.titleMedium,
        color = AppColors.Monotone.SoftBlack
    )
    state.placeChoices.forEach { choice ->
        ChoiceCard(
            choice = choice,
            iconRes = R.drawable.place,
            onClick = { actions.onSelectPlace(choice.id) },
            tag = "place-choice-${choice.id}"
        )
    }
}

@Composable
private fun DetailLocationContent(state: HostConfirmationUiState, actions: HostConfirmationActions) {
    Text(
        text = stringResource(R.string.host_confirmation_detail_question, state.place.value.orEmpty()),
        style = MaterialTheme.typography.titleMedium,
        color = AppColors.Monotone.SoftBlack
    )
    PlaceSearchField(
        value = state.detailSearchQuery,
        hint = stringResource(R.string.host_confirmation_detail_search_hint),
        onValueChange = actions.onDetailSearchQueryChange,
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        text = stringResource(R.string.host_confirmation_detail_label),
        style = MaterialTheme.typography.bodySmall,
        color = AppColors.Monotone.Gray600
    )
    state.detailLocationChoices.forEach { choice ->
        ChoiceCard(
            choice = choice,
            iconRes = R.drawable.place,
            onClick = { actions.onSelectDetailLocation(choice.id) },
            tag = "detail-choice-${choice.id}"
        )
    }
}

/** 선택 화면의 후보 카드. 선택하면 초록 테두리가 생기고, 선택 인원이 있으면 오른쪽에 "2/3명"을 보여 준다. */
@Composable
private fun ChoiceCard(
    choice: HostConfirmationChoice,
    iconRes: Int,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = choice.selected }
            .testTag(tag),
        shape = RoundedCornerShape(AppDimens.ButtonCornerRadius),
        color = AppColors.Monotone.White,
        border = if (choice.selected) BorderStroke(2.dp, AppColors.MainGreen.Green600) else null
    ) {
        Row(
            modifier = Modifier.padding(AppDimens.Spacing12),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(AppColors.Monotone.Gray100, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(AppDimens.HeaderIconSize),
                    tint = AppColors.MainGreen.Green900
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = AppDimens.Spacing12),
                verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)
            ) {
                Text(choice.title, style = MaterialTheme.typography.titleSmall, color = AppColors.Monotone.SoftBlack)
                choice.supportingText?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.Monotone.Gray600,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val votes = choice.voteCount
            val total = choice.totalCount
            if (votes != null && total != null) {
                Surface(shape = RoundedCornerShape(50), color = AppColors.MainGreen.Green200) {
                    Text(
                        text = stringResource(R.string.host_confirmation_vote_badge, votes, total),
                        modifier = Modifier.padding(horizontal = AppDimens.Spacing12, vertical = AppDimens.Spacing4),
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.MainGreen.Green900,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun HostConfirmationPreview() {
    JigmnnagaTheme {
        HostAppointmentConfirmationScreen(
            state = HostConfirmationUiState(
                appointmentTitle = "저녁 식사 모임",
                dateTime = HostConfirmationCard(
                    value = "9월 5일 토요일 · 오후 12:00",
                    candidateCount = 8,
                    votedCount = 2,
                    totalCount = 3
                ),
                place = HostConfirmationCard(value = "강남역", candidateCount = 2, votedCount = 2, totalCount = 3)
            ),
            actions = PreviewActions
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun HostConfirmationAllConfirmedPreview() {
    JigmnnagaTheme {
        HostAppointmentConfirmationScreen(
            state = HostConfirmationUiState(
                appointmentTitle = "저녁 식사 모임",
                dateTime = HostConfirmationCard(value = "9월 5일 토요일 · 오후 12:00", candidateCount = 8, votedCount = 2, totalCount = 3),
                place = HostConfirmationCard(value = "강남역", candidateCount = 2, votedCount = 2, totalCount = 3),
                detailLocation = HostConfirmationCard(value = "강남역 · 스터디카페")
            ),
            actions = PreviewActions
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun HostConfirmationCompletedPreview() {
    JigmnnagaTheme {
        HostAppointmentConfirmationScreen(
            state = HostConfirmationUiState(appointmentTitle = "저녁 식사 모임", isCompleted = true),
            actions = PreviewActions
        )
    }
}

private val PreviewActions = HostConfirmationActions(
    onBack = {}, onEditDateTime = {}, onEditPlace = {}, onSelectTimeCell = { _, _ -> },
    onChangeConfirmedTime = {},
    onSelectPlace = {}, onOpenDetailLocation = {}, onSelectDetailLocation = {},
    onChooseDetailLater = {}, onSave = {}, onStartEditing = {}
)
