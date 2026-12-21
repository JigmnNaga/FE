package com.jigmnnaga.presentation.appointment.route

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme

/**
 * 도착 시각 수정(CORRECTION) 요청 바텀시트(Figma ROU-001-03 10).
 * 도착한 참여자 한 명과 바꿀 도착 시각(약속 당일, 지금보다 이른 시각)을 고르고 "수정 요청"을 누른다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RouteCorrectionSheet(
    state: RouteUiState,
    onDismiss: () -> Unit,
    onSelectTarget: (String) -> Unit,
    onSelectTime: (Long) -> Unit,
    onSubmit: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Monotone.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        RouteCorrectionSheetContent(
            state = state,
            onSelectTarget = onSelectTarget,
            onSelectTime = onSelectTime,
            onCancel = onDismiss,
            onSubmit = onSubmit
        )
    }
}

/** 바텀시트 안의 내용. 미리보기와 화면 테스트에서 시트 없이 바로 그릴 수 있게 나눴다. */
@Composable
internal fun RouteCorrectionSheetContent(
    state: RouteUiState,
    onSelectTarget: (String) -> Unit,
    onSelectTime: (Long) -> Unit,
    onCancel: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheet = state.correctionSheet
    val target = state.members.firstOrNull { it.id == sheet.targetId }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.Spacing24)
            .padding(bottom = 32.dp)
            .testTag("route-correction-sheet"),
        verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing16)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.warning),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.route_correction_sheet_title),
                fontSize = 18.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.Monotone.SoftBlack
            )
        }
        Text(
            text = stringResource(R.string.route_correction_sheet_message),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = AppColors.Monotone.Gray600
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel(stringResource(R.string.route_correction_target_label))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.members.forEach { member ->
                    MemberChip(
                        member = member,
                        selected = member.id == sheet.targetId,
                        onClick = { onSelectTarget(member.id) }
                    )
                }
            }
            FieldHint(stringResource(R.string.route_correction_target_hint))
        }
        CorrectionTimeField(
            sheet = sheet,
            targetArrivedAt = target?.arrivedAtMillis,
            onSelectTime = onSelectTime
        )
        if (sheet.submitStatus == RouteRequestStatus.FAILED) {
            Text(
                text = stringResource(
                    when (sheet.submitError) {
                        RouteCorrectionSubmitError.COOLDOWN -> R.string.route_correction_error_cooldown
                        RouteCorrectionSubmitError.ALREADY_PENDING -> R.string.route_correction_error_already_pending
                        RouteCorrectionSubmitError.GENERIC -> R.string.route_action_failed
                    }
                ),
                modifier = Modifier.testTag("route-correction-failed"),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = AppColors.Danger.Red600
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)) {
            RouteDialogButton(
                text = stringResource(R.string.route_correction_cancel),
                filled = false,
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .testTag("route-correction-cancel")
            )
            RouteDialogButton(
                text = stringResource(R.string.route_correction_submit),
                filled = true,
                onClick = onSubmit,
                enabled = sheet.canSubmit && sheet.submitStatus != RouteRequestStatus.LOADING,
                modifier = Modifier
                    .weight(1f)
                    .testTag("route-correction-submit")
            )
        }
    }
}

/** 참여자 칩. 도착한 참여자만 고를 수 있고, 도착하지 않은 참여자는 흐리게 보인다. */
@Composable
private fun MemberChip(member: RouteMemberUiState, selected: Boolean, onClick: () -> Unit) {
    val arrived = member.status == RouteMemberStatus.ARRIVED
    val name = if (member.isMe) stringResource(R.string.route_correction_me) else member.name
    val label = when {
        !arrived -> stringResource(R.string.route_correction_chip_not_arrived, name)
        member.arrivedAtMillis != null ->
            stringResource(R.string.route_correction_chip_time, name, RouteTime.formatClockShort(member.arrivedAtMillis))
        else -> stringResource(R.string.route_correction_chip_arrived, name)
    }
    val shape = RoundedCornerShape(10.dp)
    Text(
        text = label,
        modifier = Modifier
            .alpha(if (arrived) 1f else 0.4f)
            .clip(shape)
            .background(if (selected) AppColors.MainGreen.Green900 else AppColors.Monotone.White, shape)
            .then(if (selected) Modifier else Modifier.border(1.dp, AppColors.Monotone.Gray200, shape))
            .clickable(enabled = arrived, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag("route-correction-target-${member.id}"),
        fontSize = 15.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold,
        color = if (selected) AppColors.Monotone.White else AppColors.Monotone.SoftBlack
    )
}

/** "바꿀 도착 시각" 칸. 누르면 약속 당일 0시부터 지금까지 1분 간격 목록이 아래로 펼쳐진다. 참여자를 먼저 골라야 한다. */
@Composable
private fun CorrectionTimeField(
    sheet: RouteCorrectionSheetUiState,
    targetArrivedAt: Long?,
    onSelectTime: (Long) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val enabled = sheet.targetId != null
    val options = remember(sheet.earliestMillis, sheet.latestMillis) {
        arrivalTimeOptions(sheet.earliestMillis, sheet.latestMillis)
    }
    val fieldShape = RoundedCornerShape(10.dp)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(stringResource(R.string.route_correction_time_label))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .clip(fieldShape)
                .background(AppColors.Monotone.White, fieldShape)
                .border(1.dp, AppColors.Monotone.Gray200, fieldShape)
                .clickable(enabled = enabled, role = Role.DropdownList) { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 11.dp)
                .testTag("route-correction-time"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val selected = sheet.arrivedAtMillis
            Text(
                text = if (selected != null) {
                    RouteTime.formatClock(selected)
                } else {
                    stringResource(R.string.route_correction_time_placeholder)
                },
                modifier = Modifier.weight(1f),
                fontSize = 15.sp,
                lineHeight = 18.sp,
                fontWeight = if (selected != null) FontWeight.Bold else FontWeight.Normal,
                color = if (selected != null) AppColors.Monotone.SoftBlack else AppColors.Monotone.Gray500
            )
            Icon(
                painter = painterResource(if (expanded) R.drawable.chevron_up else R.drawable.chevron_down),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = AppColors.Monotone.Gray700
            )
        }
        if (expanded && enabled) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
                    .border(1.dp, AppColors.Monotone.Gray200, fieldShape)
                    .testTag("route-correction-time-options")
            ) {
                items(options) { time ->
                    val label = RouteTime.formatClock(time)
                    val isSelected = time == sheet.arrivedAtMillis
                    Text(
                        text = label,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expanded = false
                                onSelectTime(time)
                            }
                            .semantics { this.selected = isSelected }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("route-correction-time-option-$label"),
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = AppColors.Monotone.SoftBlack
                    )
                }
            }
        }
        FieldHint(
            if (targetArrivedAt != null) {
                stringResource(R.string.route_correction_time_hint_with_record, RouteTime.formatClock(targetArrivedAt))
            } else {
                stringResource(R.string.route_correction_time_hint)
            }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        color = AppColors.Monotone.Gray600
    )
}

@Composable
private fun FieldHint(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        color = AppColors.Monotone.Gray600
    )
}

// ---------------------------------------------------------------- 미리보기

@Preview(showBackground = true, widthDp = 412, name = "ROU-001-03 / 10 도착 시각 수정 · 수정 요청 바텀시트")
@Composable
private fun RouteCorrectionSheetPreview() {
    val dayStart = 1_797_692_400_000L
    val now = dayStart + 17 * 60 * 60_000L
    val state = RouteSampleData.arrived.let { arrived ->
        arrived.copy(
            members = arrived.members.mapIndexed { index, member ->
                when {
                    member.isMe -> member.copy(arrivedAtMillis = now - 10 * 60_000L)
                    index == 1 -> member.copy(status = RouteMemberStatus.ARRIVED, arrivedAtMillis = now - 2 * 60_000L)
                    else -> member
                }
            }
        )
    }.openCorrectionSheet(dayStart, now)
    val selected = state.selectCorrectionTarget(state.members[1].id)
    JigmnnagaTheme {
        RouteCorrectionSheetContent(
            state = selected,
            onSelectTarget = {},
            onSelectTime = {},
            onCancel = {},
            onSubmit = {}
        )
    }
}
