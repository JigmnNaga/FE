package com.jigmnnaga.presentation.appointment.route

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme

/**
 * 다른 참여자의 도착 요청을 승인하거나 거절하는 팝업(Figma ROU-001-03 04, GPS로 이미 도착한 경우 09).
 * 승인하는 참여자가 실제 도착 시각을 요청 10분 전부터 지금([nowMillis])까지 1분 단위로 고른다.
 * 승인이나 거절 중 하나를 골라야 하므로 바깥을 누르거나 뒤로 가기로는 닫히지 않는다.
 */
@Composable
internal fun RouteArrivalApprovalDialog(
    request: RouteIncomingArrivalRequest,
    nowMillis: Long,
    onSelectTime: (Long) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    status: RouteRequestStatus = RouteRequestStatus.IDLE
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0.44f) }
        RouteArrivalApprovalContent(
            request = request,
            nowMillis = nowMillis,
            onSelectTime = onSelectTime,
            onApprove = onApprove,
            onReject = onReject,
            modifier = Modifier.padding(horizontal = 34.dp),
            status = status
        )
    }
}

/** 팝업 안의 내용. 미리보기와 화면 테스트에서 Dialog 없이 바로 그릴 수 있게 나눴다. */
@Composable
internal fun RouteArrivalApprovalContent(
    request: RouteIncomingArrivalRequest,
    nowMillis: Long,
    onSelectTime: (Long) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
    status: RouteRequestStatus = RouteRequestStatus.IDLE
) {
    val correction = request.correction
    val buttonsEnabled = status != RouteRequestStatus.LOADING
    val (title, message) = if (correction != null) {
        stringResource(R.string.route_correction_approval_title) to when {
            correction.targetIsMe ->
                stringResource(R.string.route_correction_approval_message_me, request.requesterName)
            correction.targetId == request.requesterId ->
                stringResource(R.string.route_correction_approval_message_self, request.requesterName)
            else -> stringResource(
                R.string.route_correction_approval_message,
                request.requesterName,
                correction.targetName
            )
        }
    } else if (request.requesterArrived) {
        stringResource(R.string.route_arrival_approval_gps_title, request.requesterName) to
            stringResource(R.string.route_arrival_approval_gps_message)
    } else {
        stringResource(R.string.route_arrival_approval_title, request.requesterName) to
            stringResource(R.string.route_arrival_approval_message)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("route-arrival-approval-dialog"),
        shape = RoundedCornerShape(20.dp),
        color = AppColors.Monotone.White
    ) {
        Column(
            modifier = Modifier.padding(AppDimens.Spacing24),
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
                    text = title,
                    modifier = Modifier.weight(1f),
                    fontSize = 18.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Monotone.SoftBlack
                )
            }
            Text(
                text = message,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = AppColors.Monotone.Gray600
            )
            if (correction != null) {
                CorrectionTimeChange(correction)
            } else {
                ArrivalTimeField(request = request, nowMillis = nowMillis, onSelectTime = onSelectTime)
            }
            if (status == RouteRequestStatus.FAILED) {
                Text(
                    text = stringResource(R.string.route_action_failed),
                    modifier = Modifier.testTag("route-arrival-approval-failed"),
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = AppColors.Danger.Red600
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)) {
                RouteDialogButton(
                    text = stringResource(R.string.route_arrival_approval_reject),
                    filled = false,
                    onClick = onReject,
                    enabled = buttonsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("route-arrival-approval-reject")
                )
                RouteDialogButton(
                    text = stringResource(R.string.route_arrival_approval_approve),
                    filled = true,
                    onClick = onApprove,
                    enabled = buttonsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("route-arrival-approval-approve")
                )
            }
        }
    }
}

/** "실제 도착 시각" 선택 칸. 누르면 고를 수 있는 시각 목록이 펼쳐진다. */
@Composable
private fun ArrivalTimeField(
    request: RouteIncomingArrivalRequest,
    nowMillis: Long,
    onSelectTime: (Long) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val options = remember(request.earliestArrivedAtMillis, nowMillis) {
        arrivalTimeOptions(request.earliestArrivedAtMillis, nowMillis)
    }
    val fieldShape = RoundedCornerShape(10.dp)
    val selectDescription = stringResource(R.string.route_arrival_approval_time_select_description)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.route_arrival_approval_time_label),
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.Monotone.Gray600
        )
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .background(AppColors.Monotone.White, fieldShape)
                    .border(1.dp, AppColors.Monotone.Gray200, fieldShape)
                    .clickable(role = Role.DropdownList) { expanded = true }
                    .semantics { contentDescription = selectDescription }
                    .padding(horizontal = 14.dp, vertical = 11.dp)
                    .testTag("route-arrival-approval-time"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = RouteTime.formatClock(request.selectedArrivedAtMillis),
                    modifier = Modifier.weight(1f),
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Monotone.SoftBlack
                )
                Icon(
                    painter = painterResource(if (expanded) R.drawable.chevron_up else R.drawable.chevron_down),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = AppColors.Monotone.Gray700
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .heightIn(max = 240.dp)
                    .background(AppColors.Monotone.White)
                    .testTag("route-arrival-approval-time-options")
            ) {
                options.forEach { time ->
                    val label = RouteTime.formatClock(time)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                fontSize = 15.sp,
                                fontWeight = if (time == request.selectedArrivedAtMillis) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                color = AppColors.Monotone.SoftBlack
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelectTime(time)
                        },
                        modifier = Modifier.testTag("route-arrival-approval-time-option-$label")
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.route_arrival_approval_time_hint),
            fontSize = 11.sp,
            lineHeight = 13.sp,
            color = AppColors.Monotone.Gray600
        )
    }
}

/** 도착 시각 수정 승인 팝업의 "기존 시각 → 수정 시각" 칸. 고를 수 없고 보여 주기만 한다(Figma ROU-001-03 12). */
@Composable
private fun CorrectionTimeChange(correction: RouteIncomingCorrection) {
    val fieldShape = RoundedCornerShape(10.dp)
    val proposed = RouteTime.formatClock(correction.proposedArrivedAtMillis)
    val previous = correction.previousArrivedAtMillis
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.route_correction_approval_time_label),
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.Monotone.Gray600
        )
        Text(
            text = if (previous != null) {
                stringResource(R.string.route_correction_approval_time_change, RouteTime.formatClock(previous), proposed)
            } else {
                proposed
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .background(AppColors.Monotone.White, fieldShape)
                .border(1.dp, AppColors.Monotone.Gray200, fieldShape)
                .padding(horizontal = 14.dp, vertical = 11.dp)
                .testTag("route-correction-approval-time"),
            fontSize = 15.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.Monotone.SoftBlack
        )
        Text(
            text = stringResource(R.string.route_correction_approval_time_hint),
            fontSize = 11.sp,
            lineHeight = 13.sp,
            color = AppColors.Monotone.Gray600
        )
    }
}

/** 팝업·바텀시트 하단 버튼. [filled]면 진한 초록 "승인", 아니면 흰 바탕 "거절·취소" 모양이다. */
@Composable
internal fun RouteDialogButton(
    text: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(12.dp),
        color = when {
            !filled -> AppColors.Monotone.White
            enabled -> AppColors.MainGreen.Green900
            else -> AppColors.Monotone.Gray400
        },
        border = if (filled) null else BorderStroke(1.dp, AppColors.Monotone.Gray300)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (filled) AppColors.Monotone.White else AppColors.MainGreen.Green700,
                maxLines = 1
            )
        }
    }
}

// ---------------------------------------------------------------- 미리보기

private const val PREVIEW_NOW = 1_797_760_320_000L

private val previewRequest = RouteIncomingArrivalRequest(
    approvalId = 101L,
    requesterId = "2",
    requesterName = "태양",
    requestedAtMillis = PREVIEW_NOW - 60_000L
)

@Preview(showBackground = true, widthDp = 412, name = "ROU-001-03 / 04 도착 승인 팝업")
@Composable
private fun RouteArrivalApprovalPreview() {
    JigmnnagaTheme {
        RouteArrivalApprovalContent(
            request = previewRequest,
            nowMillis = PREVIEW_NOW,
            onSelectTime = {},
            onApprove = {},
            onReject = {},
            modifier = Modifier.padding(34.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 412, name = "ROU-001-03 / 09 GPS 도착 완료 · 도착 시각 확인 팝업")
@Composable
private fun RouteArrivalApprovalGpsPreview() {
    JigmnnagaTheme {
        RouteArrivalApprovalContent(
            request = previewRequest.copy(requesterArrived = true),
            nowMillis = PREVIEW_NOW,
            onSelectTime = {},
            onApprove = {},
            onReject = {},
            modifier = Modifier.padding(34.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 412, name = "ROU-001-03 / 12 도착 시각 수정 · 승인 팝업")
@Composable
private fun RouteCorrectionApprovalPreview() {
    JigmnnagaTheme {
        RouteArrivalApprovalContent(
            request = previewRequest.copy(
                requesterId = "3",
                requesterName = "하은",
                correction = RouteIncomingCorrection(
                    targetId = "2",
                    targetName = "태양",
                    previousArrivedAtMillis = PREVIEW_NOW + 6 * 60_000L,
                    proposedArrivedAtMillis = PREVIEW_NOW
                )
            ),
            nowMillis = PREVIEW_NOW,
            onSelectTime = {},
            onApprove = {},
            onReject = {},
            modifier = Modifier.padding(34.dp)
        )
    }
}
