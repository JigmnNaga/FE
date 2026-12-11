package com.jigmnnaga.presentation.appointment.participant

import com.jigmnnaga.core.designsystem.component.ProfileAvatar
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.BackHeader
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens

private val SectionBadgeBackground = Color(0xFFE9EFE3)

/** 참여자 약속방 관리 화면(APT-005-02 / APT-005-06). 약속 정보는 읽기만 하고, 내 참여 설정만 바꾼다. */
@Composable
fun ParticipantAppointmentManagementScreen(
    state: ParticipantAppointmentManagementUiState,
    onBackClick: () -> Unit,
    onEditAvailabilityClick: () -> Unit,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onLeaveAppointmentClick: () -> Unit,
    modifier: Modifier = Modifier,
    onConfirmationClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
            .testTag("participant-appointment-management")
    ) {
        BackHeader(
            title = stringResource(R.string.participant_room_management_title),
            onBackClick = onBackClick
        )
        // 항목이 네 개뿐이라 지연 목록 대신 일반 스크롤을 쓴다. 큰 글자에서도 모든 항목이 항상 존재한다.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = AppDimens.Spacing20,
                    end = AppDimens.Spacing20,
                    top = AppDimens.Spacing16,
                    bottom = AppDimens.Spacing16 + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
        ) {
            AppointmentInfoSection(state)
            MembersSection(state)
            PersonalSettingsSection(state, onEditAvailabilityClick, onConfirmationClick, onNotificationsEnabledChange)
            LeaveCard(onLeaveAppointmentClick)
        }
    }
}

@Composable
private fun AppointmentInfoSection(state: ParticipantAppointmentManagementUiState) {
    // 확정 전에는 아직 정해지지 않은 값을 "확정 전"으로 보여 준다(Figma APT-005-02).
    val unavailable = stringResource(
        if (state.isConfirmed) R.string.participant_room_unavailable_value
        else R.string.participant_management_before_confirm
    )
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeading(
                text = stringResource(R.string.participant_room_appointment_info),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.participant_room_badge),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = AppColors.MainGreen.Green700,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SectionBadgeBackground)
                    .padding(horizontal = 10.dp, vertical = AppDimens.Spacing4)
            )
        }
        ManagementCard {
            SettingRow(
                icon = R.drawable.edit,
                title = stringResource(R.string.participant_management_item_name),
                subtitle = state.appointmentName
            )
            CardDivider()
            SettingRow(
                icon = R.drawable.calendar,
                tintIcon = true,
                title = stringResource(R.string.participant_management_item_date),
                subtitle = state.dateSummary ?: unavailable
            )
            CardDivider()
            SettingRow(
                icon = R.drawable.place,
                tintIcon = true,
                title = stringResource(R.string.participant_management_item_place),
                subtitle = state.placeSummary ?: unavailable
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)
        ) {
            Image(
                painter = painterResource(R.drawable.lock),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.participant_room_host_only_note),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.Monotone.Gray600
            )
        }
    }
}

@Composable
private fun MembersSection(state: ParticipantAppointmentManagementUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)) {
        SectionHeading(text = stringResource(R.string.participant_management_members_section))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = AppColors.Monotone.White
        ) {
            Column(
                modifier = Modifier.padding(AppDimens.Spacing20),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.participant_management_members_total),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        color = AppColors.Monotone.SoftBlack
                    )
                    Text(
                        text = stringResource(R.string.participant_room_member_count, state.members.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AppColors.Monotone.Gray600,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AppColors.Monotone.Gray100)
                            .padding(horizontal = 10.dp, vertical = AppDimens.Spacing4)
                    )
                }
                // Figma(APT-005-02·06): 멤버는 가로로 나열하지 않고 한 줄에 한 명씩 세로로 보여 준다.
                Column(
                    modifier = Modifier.fillMaxWidth().testTag("participant-management-members"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    state.members.forEach { member ->
                        MemberItem(member = member, isConfirmed = state.isConfirmed)
                    }
                }
                if (!state.isConfirmed) {
                    Text(
                        text = stringResource(R.string.participant_management_members_note),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = AppColors.Monotone.Gray600
                    )
                }
            }
        }
    }
}

@Composable
private fun MemberItem(member: ParticipantRoomMemberUiState, isConfirmed: Boolean) {
    val status = if (isConfirmed) {
        member.statusLabel
    } else if (member.hasResponded) {
        stringResource(R.string.participant_management_member_attending)
    } else {
        stringResource(R.string.participant_management_member_no_response)
    }
    Row(
        modifier = Modifier.fillMaxWidth().testTag("participant-management-member-${member.id}"),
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
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = member.name,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                    color = AppColors.Monotone.SoftBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (member.isHost) {
                    // Figma(APT-005-02·06): 방장은 이름 옆에 초록색 작은 알약으로 표시한다.
                    Text(
                        text = stringResource(R.string.host_room_host_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = AppColors.MainGreen.Green700,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AppColors.MainGreen.Green700.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 1.dp)
                            .testTag("participant-management-host-badge-${member.id}")
                    )
                }
            }
            status?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = AppColors.Monotone.Gray600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PersonalSettingsSection(
    state: ParticipantAppointmentManagementUiState,
    onEditAvailabilityClick: () -> Unit,
    onConfirmationClick: () -> Unit,
    onNotificationsEnabledChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)) {
        SectionHeading(text = stringResource(R.string.participant_room_my_settings))
        ManagementCard {
            SettingRow(
                icon = R.drawable.participation_confirm,
                title = stringResource(R.string.participant_room_edit_availability),
                subtitle = state.myAvailabilitySummary.orEmpty(),
                showChevron = true,
                onClick = onEditAvailabilityClick,
                modifier = Modifier.testTag("participant-room-edit-availability")
            )
            CardDivider()
            // 약속이 확정된 뒤에만 보인다. 누르면 약속 최종 확인 화면(APT-005-05)에서 참석 여부를 고른다.
            if (state.isConfirmed) {
                SettingRow(
                    icon = R.drawable.members,
                    title = stringResource(R.string.participant_management_item_confirmation),
                    subtitle = state.myConfirmationSummary
                        ?: stringResource(R.string.participant_management_item_confirmation_pending),
                    showChevron = true,
                    onClick = onConfirmationClick,
                    modifier = Modifier.testTag("participant-room-confirmation")
                )
                CardDivider()
            }
            SettingRow(
                icon = R.drawable.bell,
                title = stringResource(R.string.participant_room_notifications),
                subtitle = stringResource(R.string.participant_room_notifications_description),
                trailing = {
                    ManagementSwitch(
                        checked = state.isNotificationsEnabled,
                        onCheckedChange = onNotificationsEnabledChange,
                        modifier = Modifier.testTag("participant-room-notifications")
                    )
                }
            )
        }
    }
}

@Composable
private fun LeaveCard(onClick: () -> Unit) {
    ManagementCard {
        SettingRow(
            icon = R.drawable.leave_meeting,
            title = stringResource(R.string.participant_room_leave),
            subtitle = stringResource(R.string.participant_room_leave_description),
            titleColor = AppColors.Danger.Red600,
            showChevron = true,
            onClick = onClick,
            modifier = Modifier.testTag("participant-room-leave")
        )
    }
}

@Composable
private fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium,
        color = AppColors.Monotone.SoftBlack
    )
}

@Composable
private fun ManagementCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = AppColors.Monotone.White
    ) {
        Column(modifier = Modifier.padding(horizontal = AppDimens.Spacing20)) { content() }
    }
}

@Composable
private fun CardDivider() {
    HorizontalDivider(thickness = 1.dp, color = AppColors.Monotone.Gray100)
}

@Composable
private fun SettingRow(
    icon: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    tintIcon: Boolean = false,
    titleColor: Color = AppColors.Monotone.SoftBlack,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val clickable = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(clickable)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            colorFilter = if (tintIcon) ColorFilter.tint(AppColors.MainGreen.Green700) else null
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = titleColor
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.Monotone.Gray600,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
        if (showChevron) {
            Image(
                painter = painterResource(R.drawable.details),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Figma 스위치(42×24, 손잡이 18)를 그대로 그린다. 켜면 초록 트랙, 끄면 회색 트랙. */
@Composable
private fun ManagementSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 42.dp, height = 24.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(if (checked) AppColors.MainGreen.Green600 else AppColors.Monotone.Gray300)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(AppColors.Monotone.White)
        )
    }
}
