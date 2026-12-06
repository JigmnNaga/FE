package com.jigmnnaga.presentation.appointment.finalconfirmation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.AppButton
import com.jigmnnaga.core.designsystem.component.BackHeader
import com.jigmnnaga.core.designsystem.component.ProfileAvatar
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme

private val ChipBackground = Color(0xFFE9EFE3)
private val StatusBoxBackground = Color(0xFFEDF1E5)
private val ProgressTrack = Color(0xFFD6DDD0)

/**
 * 참여자 약속 최종 확인 화면(APT-005-05).
 *
 * 확정된 약속 정보와 참여자 응답 현황을 보여 주고, `참석할게요`와 `참석이 어려워요` 중 하나를 누르면
 * 그 응답을 [AppointmentFinalConfirmationActions.onRespond]로 알린다. 화면 이동과 시스템 바 처리는 호출한 쪽이 맡는다.
 */
@Composable
fun AppointmentFinalConfirmationScreen(
    state: AppointmentFinalConfirmationUiState,
    actions: AppointmentFinalConfirmationActions,
    modifier: Modifier = Modifier
) {
    val savedChoice = state.attendanceChoice
    if (state.hasSavedResponse && savedChoice != null) {
        AppointmentResponseCompletedScreen(state = state, choice = savedChoice, actions = actions, modifier = modifier)
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
    ) {
        BackHeader(
            title = stringResource(R.string.final_confirmation_header),
            onBackClick = actions.onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.Spacing20)
                .padding(top = AppDimens.Spacing16, bottom = AppDimens.Spacing24),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing16)
        ) {
            AppointmentSummary(state)
            if (state.members.isNotEmpty()) MemberResponses(state.members)
            AttendanceQuestion(state.attendanceChoice)
            AttendanceNote()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.MainGreen.Green200)
                .padding(horizontal = AppDimens.Spacing20, vertical = AppDimens.Spacing12),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
        ) {
            Text(
                text = stringResource(R.string.final_confirmation_decline),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Normal),
                color = AppColors.Monotone.Gray600,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(AppDimens.ButtonCornerRadius))
                    .clickable(enabled = !state.isSubmitting, role = Role.Button) {
                        actions.onRespond(AppointmentAttendanceChoice.NOT_ATTENDING)
                    }
                    .padding(horizontal = AppDimens.Spacing16, vertical = AppDimens.Spacing8)
                    .testTag("final-confirmation-decline")
            )
            AppButton(
                text = stringResource(R.string.final_confirmation_attend),
                enabled = !state.isSubmitting,
                onClick = { actions.onRespond(AppointmentAttendanceChoice.ATTENDING) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("final-confirmation-attend")
            )
        }
    }
}

@Composable
private fun AppointmentSummary(state: AppointmentFinalConfirmationUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = AppColors.Monotone.White
    ) {
        Column(
            modifier = Modifier.padding(AppDimens.Spacing20),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing16)
        ) {
            Text(
                text = stringResource(R.string.final_confirmation_chip),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = AppColors.MainGreen.Green700,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ChipBackground)
                    .padding(horizontal = 10.dp, vertical = AppDimens.Spacing4)
            )
            Text(
                text = state.appointmentTitle,
                style = MaterialTheme.typography.titleLarge,
                color = AppColors.Monotone.SoftBlack,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider(thickness = 1.dp, color = AppColors.Monotone.Gray100)
            AppointmentInfoRow(
                icon = R.drawable.calendar,
                label = stringResource(R.string.final_confirmation_date),
                value = state.dateLabel
            )
            AppointmentInfoRow(
                icon = R.drawable.clock,
                label = stringResource(R.string.final_confirmation_time),
                value = state.timeLabel
            )
            AppointmentInfoRow(
                icon = R.drawable.place,
                label = stringResource(R.string.final_confirmation_place),
                value = state.placeName,
                subValue = state.detailLocation?.takeIf(String::isNotBlank)
            )
        }
    }
}

@Composable
private fun AppointmentInfoRow(icon: Int, label: String, value: String, subValue: String? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
            colorFilter = ColorFilter.tint(AppColors.MainGreen.Green700)
        )
        Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.Monotone.Gray600
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.Monotone.SoftBlack
            )
            subValue?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.Monotone.Gray600
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberResponses(members: List<AppointmentFinalConfirmationMemberUiState>) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("final-confirmation-members"),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing16),
        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
    ) {
        members.forEach { member ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
            ) {
                ProfileAvatar(
                    name = member.name,
                    size = 32.dp,
                    profileColor = member.profileColor,
                    profileImageUrl = member.profileImageUrl,
                    isMe = member.isCurrentUser,
                    inactive = !member.isCurrentUser && !member.hasResponded
                )
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    color = AppColors.Monotone.SoftBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 96.dp)
                )
            }
        }
    }
}

@Composable
private fun AttendanceQuestion(choice: AppointmentAttendanceChoice?) {
    val label = when (choice) {
        null -> stringResource(R.string.final_confirmation_my_response_pending)
        AppointmentAttendanceChoice.ATTENDING -> stringResource(R.string.final_confirmation_attending)
        AppointmentAttendanceChoice.NOT_ATTENDING -> stringResource(R.string.final_confirmation_not_attending)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.final_confirmation_attendance_question),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = AppColors.Monotone.SoftBlack
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = AppColors.Monotone.Gray600,
            modifier = Modifier
                .clip(CircleShape)
                .background(AppColors.Monotone.Gray100)
                .padding(horizontal = 10.dp, vertical = AppDimens.Spacing4)
                .testTag("final-confirmation-my-response")
        )
    }
}

@Composable
private fun AttendanceNote() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
    ) {
        Image(
            painter = painterResource(R.drawable.help),
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(R.string.final_confirmation_note),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.Monotone.Gray600
        )
    }
}

/** 응답을 마친 뒤 보여 주는 화면(②참석·③불참). 응답 변경은 바텀시트로 한다. */
@Composable
private fun AppointmentResponseCompletedScreen(
    state: AppointmentFinalConfirmationUiState,
    choice: AppointmentAttendanceChoice,
    actions: AppointmentFinalConfirmationActions,
    modifier: Modifier = Modifier
) {
    var showChangeSheet by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
            .testTag("final-confirmation-completed")
    ) {
        BackHeader(
            title = stringResource(R.string.final_confirmation_header),
            onBackClick = actions.onBack
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.Spacing20)
                .padding(top = AppDimens.Spacing24, bottom = AppDimens.Spacing24),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing20)
        ) {
            CompletedHero(choice)
            CompletedSummaryCard(state)
            MyStatusBox(
                choice = choice,
                enabled = !state.isSubmitting,
                onChange = { showChangeSheet = true }
            )
            ResponseStatusSection(state)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.MainGreen.Green200)
                .padding(horizontal = AppDimens.Spacing20, vertical = AppDimens.Spacing12)
        ) {
            AppButton(
                text = stringResource(R.string.final_confirmation_go_to_room),
                onClick = actions.onGoToRoom,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("final-confirmation-go-to-room")
            )
        }
    }
    if (showChangeSheet) {
        ChangeResponseSheet(
            currentChoice = choice,
            onDismiss = { showChangeSheet = false },
            onConfirm = { newChoice ->
                showChangeSheet = false
                actions.onRespond(newChoice)
            }
        )
    }
}

@Composable
private fun CompletedHero(choice: AppointmentAttendanceChoice) {
    val attending = choice == AppointmentAttendanceChoice.ATTENDING
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (attending) AppColors.MainGreen.Green600 else AppColors.Danger.Red600),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(if (attending) R.drawable.check else R.drawable.close),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(AppColors.Monotone.White)
            )
        }
        Text(
            text = stringResource(
                if (attending) R.string.final_confirmation_done_attending_title
                else R.string.final_confirmation_done_not_attending_title
            ),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
            color = AppColors.Monotone.SoftBlack,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("final-confirmation-done-title")
        )
        Text(
            text = stringResource(
                if (attending) R.string.final_confirmation_done_attending_sub
                else R.string.final_confirmation_done_not_attending_sub
            ),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = AppColors.Monotone.Gray700,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompletedSummaryCard(state: AppointmentFinalConfirmationUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Monotone.White,
        border = BorderStroke(1.dp, AppColors.Monotone.Gray100)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
        ) {
            Text(
                text = state.appointmentTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                color = AppColors.Monotone.SoftBlack,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            CompletedInfoRow(R.drawable.calendar, stringResource(R.string.final_confirmation_date), state.dateLabel)
            CompletedInfoRow(R.drawable.clock, stringResource(R.string.final_confirmation_time), state.timeLabel)
            CompletedInfoRow(R.drawable.place, stringResource(R.string.final_confirmation_place), state.placeName)
        }
    }
}

@Composable
private fun CompletedInfoRow(icon: Int, label: String, value: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            colorFilter = ColorFilter.tint(AppColors.MainGreen.Green900)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.Monotone.Gray700,
            modifier = Modifier.widthIn(min = 40.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = AppColors.Monotone.SoftBlack,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MyStatusBox(choice: AppointmentAttendanceChoice, enabled: Boolean, onChange: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)) {
        Text(
            text = stringResource(R.string.final_confirmation_my_status),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
            color = AppColors.Monotone.SoftBlack
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(StatusBoxBackground)
                .padding(horizontal = AppDimens.Spacing16, vertical = AppDimens.Spacing16),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                StatusBadge(choice = choice, large = true, modifier = Modifier.testTag("final-confirmation-my-status"))
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(1.dp, AppColors.MainGreen.Green900, CircleShape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onChange)
                    .padding(horizontal = AppDimens.Spacing12, vertical = AppDimens.Spacing8)
                    .testTag("final-confirmation-change"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)
            ) {
                Image(
                    painter = painterResource(R.drawable.edit),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    colorFilter = ColorFilter.tint(AppColors.MainGreen.Green900)
                )
                Text(
                    text = stringResource(R.string.final_confirmation_change),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = AppColors.MainGreen.Green700
                )
            }
        }
    }
}

/** 참석(초록)·불참(빨강) 뱃지. [large]면 내 상태 박스용 크기, 아니면 목록 줄용 크기. */
@Composable
private fun StatusBadge(choice: AppointmentAttendanceChoice?, large: Boolean = false, modifier: Modifier = Modifier) {
    val (background, content, label, icon) = when (choice) {
        AppointmentAttendanceChoice.ATTENDING -> StatusStyle(
            ChipBackground, AppColors.MainGreen.Green700,
            stringResource(R.string.final_confirmation_attending), R.drawable.check
        )
        AppointmentAttendanceChoice.NOT_ATTENDING -> StatusStyle(
            AppColors.Danger.Red200, AppColors.Danger.Red600,
            stringResource(R.string.final_confirmation_not_attending), R.drawable.close
        )
        null -> StatusStyle(
            AppColors.Monotone.Gray100, AppColors.Monotone.Gray600,
            stringResource(R.string.final_confirmation_pending), null
        )
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = if (large) AppDimens.Spacing12 else 10.dp, vertical = if (large) 6.dp else AppDimens.Spacing4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)
    ) {
        if (icon != null) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(if (large) 16.dp else 12.dp),
                colorFilter = ColorFilter.tint(content)
            )
        }
        Text(
            text = label,
            style = (if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelSmall)
                .copy(fontWeight = FontWeight.Bold),
            color = content
        )
    }
}

private data class StatusStyle(val background: Color, val content: Color, val label: String, val icon: Int?)

@Composable
private fun ResponseStatusSection(state: AppointmentFinalConfirmationUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stringResource(R.string.final_confirmation_status_title),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                color = AppColors.Monotone.SoftBlack,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.final_confirmation_total_count, state.members.size),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.Monotone.Gray600
            )
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("final-confirmation-status-list"),
            shape = RoundedCornerShape(20.dp),
            color = AppColors.Monotone.White
        ) {
            Column(modifier = Modifier.padding(horizontal = AppDimens.Spacing20, vertical = AppDimens.Spacing16)) {
                ResponseProgress(state)
                state.members.forEach { member ->
                    HorizontalDivider(
                        modifier = Modifier.padding(top = AppDimens.Spacing12),
                        thickness = 1.dp,
                        color = AppColors.Monotone.Gray100
                    )
                    ResponseMemberRow(member)
                }
            }
        }
    }
}

@Composable
private fun ResponseProgress(state: AppointmentFinalConfirmationUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(ProgressTrack)
                .testTag("final-confirmation-progress")
        ) {
            if (state.attendingCount > 0) {
                Box(Modifier.weight(state.attendingCount.toFloat()).fillMaxSize().background(AppColors.MainGreen.Green600))
            }
            if (state.notAttendingCount > 0) {
                Box(Modifier.weight(state.notAttendingCount.toFloat()).fillMaxSize().background(AppColors.Danger.Red600))
            }
            if (state.pendingCount > 0) Box(Modifier.weight(state.pendingCount.toFloat()).fillMaxSize())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)) {
            LegendItem(AppColors.MainGreen.Green600, stringResource(R.string.final_confirmation_legend_attending, state.attendingCount))
            LegendItem(AppColors.Danger.Red600, stringResource(R.string.final_confirmation_legend_not_attending, state.notAttendingCount))
            LegendItem(ProgressTrack, stringResource(R.string.final_confirmation_legend_pending, state.pendingCount))
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = AppColors.Monotone.Gray700)
    }
}

@Composable
private fun ResponseMemberRow(member: AppointmentFinalConfirmationMemberUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AppDimens.Spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
    ) {
        ProfileAvatar(
            name = member.name,
            size = 40.dp,
            profileColor = member.profileColor,
            profileImageUrl = member.profileImageUrl,
            isMe = member.isCurrentUser,
            inactive = !member.isCurrentUser && !member.hasResponded
        )
        Text(
            text = if (member.isCurrentUser) stringResource(R.string.final_confirmation_member_me, member.name) else member.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = AppColors.Monotone.SoftBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        StatusBadge(choice = member.attendance)
    }
}

/** 응답 변경 바텀시트(④). 현재와 다른 응답을 골라야 `변경하기`를 누를 수 있다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangeResponseSheet(
    currentChoice: AppointmentAttendanceChoice,
    onDismiss: () -> Unit,
    onConfirm: (AppointmentAttendanceChoice) -> Unit
) {
    var selected by rememberSaveable { mutableStateOf(currentChoice) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Monotone.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Spacing20)
                .padding(bottom = AppDimens.Spacing20)
                .testTag("final-confirmation-change-sheet"),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.final_confirmation_change_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    color = AppColors.Monotone.SoftBlack,
                    modifier = Modifier.weight(1f)
                )
                Image(
                    painter = painterResource(R.drawable.close),
                    contentDescription = stringResource(R.string.final_confirmation_change_close),
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(AppDimens.Spacing4)
                        .testTag("final-confirmation-change-close"),
                    colorFilter = ColorFilter.tint(AppColors.Monotone.Gray600)
                )
            }
            Text(
                text = stringResource(R.string.final_confirmation_change_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.Monotone.Gray600
            )
            ChangeOption(
                label = stringResource(R.string.final_confirmation_attend_option),
                selected = selected == AppointmentAttendanceChoice.ATTENDING,
                onClick = { selected = AppointmentAttendanceChoice.ATTENDING },
                tag = "final-confirmation-option-attending"
            )
            ChangeOption(
                label = stringResource(R.string.final_confirmation_decline),
                selected = selected == AppointmentAttendanceChoice.NOT_ATTENDING,
                onClick = { selected = AppointmentAttendanceChoice.NOT_ATTENDING },
                tag = "final-confirmation-option-not-attending"
            )
            AppButton(
                text = stringResource(R.string.final_confirmation_change_confirm),
                enabled = selected != currentChoice,
                onClick = { onConfirm(selected) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("final-confirmation-change-confirm")
            )
        }
    }
}

@Composable
private fun ChangeOption(label: String, selected: Boolean, onClick: () -> Unit, tag: String) {
    val shape = RoundedCornerShape(AppDimens.ButtonCornerRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) ChipBackground else AppColors.Monotone.White)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) AppColors.MainGreen.Green700 else ProgressTrack,
                shape = shape
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = AppDimens.Spacing16, vertical = AppDimens.Spacing16)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 6.dp else 1.5.dp,
                    color = if (selected) AppColors.MainGreen.Green700 else AppColors.Monotone.Gray300,
                    shape = CircleShape
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = AppColors.Monotone.SoftBlack
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AppointmentFinalConfirmationPreview() {
    JigmnnagaTheme {
        AppointmentFinalConfirmationScreen(
            state = AppointmentFinalConfirmationUiState(
                appointmentTitle = "중간고사 카공 모임",
                dateLabel = "9월 6일(일)",
                timeLabel = "오후 5:00",
                placeName = "강남역 · 스터디카페",
                detailLocation = "서울 강남구 강남대로 390",
                members = listOf(
                    AppointmentFinalConfirmationMemberUiState("태양", attendance = AppointmentAttendanceChoice.ATTENDING),
                    AppointmentFinalConfirmationMemberUiState("하린"),
                    AppointmentFinalConfirmationMemberUiState("나", isCurrentUser = true)
                )
            ),
            actions = AppointmentFinalConfirmationActions(onBack = {}, onRespond = {})
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun AppointmentFinalConfirmationCompletedPreview() {
    JigmnnagaTheme {
        AppointmentFinalConfirmationScreen(
            state = AppointmentFinalConfirmationUiState(
                appointmentTitle = "중간고사 카공 모임",
                dateLabel = "9월 6일(일)",
                timeLabel = "오후 5:00",
                placeName = "강남역 · 스터디카페",
                members = listOf(
                    AppointmentFinalConfirmationMemberUiState("태양", attendance = AppointmentAttendanceChoice.ATTENDING),
                    AppointmentFinalConfirmationMemberUiState("하린", attendance = AppointmentAttendanceChoice.NOT_ATTENDING),
                    AppointmentFinalConfirmationMemberUiState("지우"),
                    AppointmentFinalConfirmationMemberUiState("나", isCurrentUser = true, attendance = AppointmentAttendanceChoice.ATTENDING)
                ),
                attendanceChoice = AppointmentAttendanceChoice.ATTENDING,
                hasSavedResponse = true
            ),
            actions = AppointmentFinalConfirmationActions(onBack = {}, onRespond = {})
        )
    }
}
