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
    onReject: () -> Unit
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
            modifier = Modifier.padding(horizontal = 34.dp)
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
    modifier: Modifier = Modifier
) {
    val (title, message) = if (request.requesterArrived) {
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
            ArrivalTimeField(request = request, nowMillis = nowMillis, onSelectTime = onSelectTime)
            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)) {
                ApprovalButton(
                    text = stringResource(R.string.route_arrival_approval_reject),
                    filled = false,
                    onClick = onReject,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("route-arrival-approval-reject")
                )
                ApprovalButton(
                    text = stringResource(R.string.route_arrival_approval_approve),
                    filled = true,
                    onClick = onApprove,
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

@Composable
private fun ApprovalButton(text: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (filled) AppColors.MainGreen.Green900 else AppColors.Monotone.White,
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
