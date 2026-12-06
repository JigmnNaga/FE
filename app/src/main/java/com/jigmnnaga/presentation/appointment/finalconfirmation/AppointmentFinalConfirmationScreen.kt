package com.jigmnnaga.presentation.appointment.finalconfirmation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
            // 응답을 보내면 화면이 닫히므로, 응답이 있고 전송 중이 아니면 이미 응답을 마치고 다시 들어온 것이다.
            val respondedChoice = state.attendanceChoice
            if (respondedChoice != null && !state.isSubmitting) AlreadyRespondedNotice(respondedChoice)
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
private fun AlreadyRespondedNotice(choice: AppointmentAttendanceChoice) {
    val answer = when (choice) {
        AppointmentAttendanceChoice.ATTENDING -> stringResource(R.string.final_confirmation_attending)
        AppointmentAttendanceChoice.NOT_ATTENDING -> stringResource(R.string.final_confirmation_not_attending)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppDimens.Spacing12))
            .background(AppColors.Monotone.White)
            .padding(horizontal = AppDimens.Spacing12, vertical = AppDimens.Spacing12)
            .testTag("final-confirmation-already-responded"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
    ) {
        Image(
            painter = painterResource(R.drawable.check),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            colorFilter = ColorFilter.tint(AppColors.MainGreen.Green700)
        )
        Text(
            text = stringResource(R.string.final_confirmation_already_responded, answer),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.MainGreen.Green900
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
                    AppointmentFinalConfirmationMemberUiState("태양", hasResponded = true),
                    AppointmentFinalConfirmationMemberUiState("하린"),
                    AppointmentFinalConfirmationMemberUiState("나", isCurrentUser = true)
                )
            ),
            actions = AppointmentFinalConfirmationActions(onBack = {}, onRespond = {})
        )
    }
}
