package com.jigmnnaga.presentation.appointment.hostconfirmation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.presentation.appointment.detail.formatTimeLabel
import com.jigmnnaga.presentation.appointment.schedule.AvailabilityLevel

private val TimeColumnWidth = 40.dp
private val CellWidth = 53.75.dp
private val CellHeight = 29.dp
private val CellGap = 3.dp
private val CellCorner = 3.dp
private val HeaderHeight = 15.dp

/** 날짜·시간 확정 화면 본문: 선택 현황 카드와 칸을 눌러 고르는 시간표. */
@Composable
internal fun HostConfirmationDateTimeBody(
    state: HostConfirmationUiState,
    onSelectCell: (Int, Int) -> Unit,
    onChangeConfirmedTime: (String) -> Unit
) {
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
    if (state.members.isNotEmpty()) {
        ScheduleStatusCard(state.members)
    }
    state.heatmap?.let { map ->
        TimetableCard(map, state.timeSelection, state.confirmedTime, state.isEditing, onSelectCell, onChangeConfirmedTime)
    }
}

@Composable
private fun ScheduleStatusCard(members: List<HostConfirmationMember>) {
    val done = members.filter { it.submitted }
    val pending = members.filterNot { it.submitted }
    Surface(
        shape = RoundedCornerShape(AppDimens.ButtonCornerRadius),
        color = AppColors.Monotone.White,
        border = BorderStroke(1.dp, AppColors.Monotone.Gray100),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("schedule-status-card")
    ) {
        Column(
            modifier = Modifier.padding(AppDimens.Spacing16),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.appointment_schedule_status_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.Monotone.SoftBlack,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(
                        R.string.appointment_schedule_status_count_badge, done.size, members.size
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.MainGreen.Green800
                )
            }
            ProgressBar(done.size, members.size)
            MemberGroup(stringResource(R.string.appointment_schedule_status_completed_group, done.size), done)
            MemberGroup(stringResource(R.string.appointment_schedule_status_pending_group, pending.size), pending)
            Text(
                text = stringResource(R.string.appointment_schedule_status_footer),
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.Monotone.Gray600
            )
        }
    }
}

@Composable
private fun ProgressBar(done: Int, total: Int) {
    val fraction = if (total == 0) 0f else done.toFloat() / total
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(AppColors.Monotone.Gray100)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(6.dp)
                .background(AppColors.MainGreen.Green500)
        )
    }
}

@Composable
private fun MemberGroup(title: String, members: List<HostConfirmationMember>) {
    if (members.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = AppColors.Monotone.Gray700)
        Text(
            text = members.joinToString("  ·  ") { it.name },
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.Monotone.SoftBlack
        )
    }
}

@Composable
private fun TimetableCard(
    map: HostConfirmationHeatmap,
    selection: HostConfirmationTimeSelection?,
    confirmedTime: String?,
    editable: Boolean,
    onSelectCell: (Int, Int) -> Unit,
    onChangeConfirmedTime: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(AppDimens.ButtonCornerRadius),
        color = AppColors.Monotone.White,
        border = BorderStroke(1.dp, AppColors.Monotone.Gray100),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timetable-card")
    ) {
        Column(
            modifier = Modifier.padding(AppDimens.Spacing16),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.appointment_schedule_heatmap_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.Monotone.SoftBlack,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.appointment_schedule_heatmap_unit),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.Monotone.Gray600
                )
            }
            Text(map.monthLabel, style = MaterialTheme.typography.labelMedium, color = AppColors.Monotone.Gray700)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Column(verticalArrangement = Arrangement.spacedBy(CellGap)) {
                    Spacer(HeaderHeight)
                    map.rows.forEach { row ->
                        Box(Modifier.width(TimeColumnWidth).height(CellHeight), contentAlignment = Alignment.CenterStart) {
                            Text(
                                text = formatTimeLabel(row.startTime) ?: row.startTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.Monotone.Gray600
                            )
                        }
                    }
                }
                map.columns.forEachIndexed { columnIndex, column ->
                    Column(
                        modifier = Modifier.padding(start = CellGap),
                        verticalArrangement = Arrangement.spacedBy(CellGap)
                    ) {
                        Box(Modifier.width(CellWidth).height(HeaderHeight), contentAlignment = Alignment.Center) {
                            Text(
                                text = column.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.Monotone.Gray700,
                                textAlign = TextAlign.Center
                            )
                        }
                        map.rows.forEachIndexed { rowIndex, row ->
                            TimeCell(
                                level = AvailabilityLevel.fromCount(
                                    row.counts.getOrElse(columnIndex) { 0 },
                                    map.maxCount
                                ),
                                selected = selection?.contains(columnIndex, rowIndex) == true,
                                description = stringResource(
                                    R.string.appointment_schedule_heatmap_cell_description,
                                    column.label,
                                    formatTimeLabel(row.startTime) ?: row.startTime,
                                    row.counts.getOrElse(columnIndex) { 0 }
                                ),
                                onClick = { onSelectCell(columnIndex, rowIndex) },
                                tag = "time-cell-$columnIndex-$rowIndex"
                            )
                        }
                    }
                }
            }
            Legend(maxCount = map.maxCount)
            selection?.let { current ->
                map.rows.getOrNull(current.row)?.let { row ->
                    ConfirmedTimeBlock(time = confirmedTime ?: row.startTime, enabled = editable, onChange = onChangeConfirmedTime)
                }
            }
        }
    }
}

/** 확정 시각을 보여 주고, 누르면 5분 단위 선택 창을 연다. 기본값은 고른 칸의 시작 시각이다. */
@Composable
private fun ConfirmedTimeBlock(time: String, enabled: Boolean, onChange: (String) -> Unit) {
    var pickerVisible by remember { mutableStateOf(false) }
    ConfirmedTimeSection(time = time, enabled = enabled, onClick = { pickerVisible = true })
    if (pickerVisible) {
        ConfirmedTimePickerDialog(
            initialTime = time,
            onDismiss = { pickerVisible = false },
            onApply = {
                onChange(it)
                pickerVisible = false
            }
        )
    }
}

@Composable
private fun Spacer(height: androidx.compose.ui.unit.Dp) {
    Box(Modifier.height(height))
}

@Composable
private fun TimeCell(
    level: AvailabilityLevel,
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .width(CellWidth)
            .height(CellHeight)
            .clip(RoundedCornerShape(CellCorner))
            .background(levelColor(level))
            .then(
                if (selected) {
                    Modifier.border(2.dp, AppColors.Icon.Yellow, RoundedCornerShape(CellCorner))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                this.selected = selected
                contentDescription = description
            }
            .testTag(tag)
    )
}

@Composable
private fun Legend(maxCount: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.appointment_schedule_heatmap_legend_title),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = AppColors.Monotone.Gray600
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvailabilityLevel.legendLevels(maxCount).forEach { level ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing4),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(CellCorner))
                            .background(levelColor(level))
                    )
                    Text(
                        text = stringResource(
                            R.string.appointment_schedule_heatmap_legend_count,
                            level.legendCountFor(maxCount)
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                        color = AppColors.Monotone.Gray600
                    )
                }
            }
        }
    }
}

private fun levelColor(level: AvailabilityLevel) = when (level) {
    AvailabilityLevel.NONE -> AppColors.Monotone.Gray100
    AvailabilityLevel.LOW -> AppColors.MainGreen.Green300
    AvailabilityLevel.MEDIUM -> AppColors.MainGreen.Green500
    AvailabilityLevel.HIGH -> AppColors.MainGreen.Green800
}
