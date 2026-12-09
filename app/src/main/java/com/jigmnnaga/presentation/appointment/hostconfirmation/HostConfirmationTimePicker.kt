package com.jigmnnaga.presentation.appointment.hostconfirmation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens

/** 시간표 카드 안의 "확정 시각" 행. 값을 누르면 시각 선택창이 열린다. */
@Composable
internal fun ConfirmedTimeSection(
    time: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.host_confirmation_confirmed_time_label),
                style = MaterialTheme.typography.titleSmall,
                color = AppColors.Monotone.SoftBlack,
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(AppDimens.Spacing8),
                color = AppColors.Monotone.White,
                border = BorderStroke(1.dp, AppColors.Monotone.Gray100),
                modifier = Modifier.testTag("confirmed-time-value")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = AppDimens.Spacing12, vertical = AppDimens.Spacing8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing4)
                ) {
                    Text(
                        text = time,
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.Monotone.SoftBlack
                    )
                    Text(
                        text = "▾",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.Monotone.Gray600
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.host_confirmation_confirmed_time_hint, time),
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.Monotone.Gray600,
            modifier = Modifier.testTag("confirmed-time-hint")
        )
    }
}

/** 시·분(5분 단위) 휠 선택창. 적용을 눌러야 [onApply]로 "HH:mm"이 전달된다. */
@Composable
internal fun ConfirmedTimePickerDialog(
    initialTime: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    val parts = initialTime.split(":")
    val initialHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
    val initialMinute = ((parts.getOrNull(1)?.toIntOrNull() ?: 0) / MinuteStep * MinuteStep).coerceIn(0, 55)
    var hour by remember(initialTime) { mutableIntStateOf(initialHour) }
    var minute by remember(initialTime) { mutableIntStateOf(initialMinute) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(AppDimens.ButtonCornerRadius),
            color = AppColors.Monotone.White,
            modifier = Modifier.testTag("confirmed-time-picker")
        ) {
            Column(
                modifier = Modifier.padding(AppDimens.Spacing20),
                verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
            ) {
                Text(
                    text = stringResource(R.string.host_confirmation_time_picker_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.Monotone.SoftBlack
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelColumn(
                        values = (0..23).toList(),
                        selected = hour,
                        tagPrefix = "confirmed-time-hour",
                        onSelect = { hour = it },
                        modifier = Modifier.weight(1f)
                    )
                    Text(":", style = MaterialTheme.typography.titleMedium, color = AppColors.Monotone.SoftBlack)
                    WheelColumn(
                        values = (0..55 step MinuteStep).toList(),
                        selected = minute,
                        tagPrefix = "confirmed-time-minute",
                        onSelect = { minute = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing8)) {
                    PickerAction(
                        text = stringResource(R.string.appointment_schedule_cancel),
                        primary = false,
                        onClick = onDismiss,
                        tag = "confirmed-time-cancel",
                        modifier = Modifier.weight(1f)
                    )
                    PickerAction(
                        text = stringResource(R.string.appointment_schedule_apply),
                        primary = true,
                        onClick = { onApply(formatHourMinute(hour, minute)) },
                        tag = "confirmed-time-apply",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WheelColumn(
    values: List<Int>,
    selected: Int,
    tagPrefix: String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (values.indexOf(selected) - 2).coerceAtLeast(0)
    )
    LaunchedEffect(selected) {
        val index = values.indexOf(selected)
        if (index >= 0) listState.animateScrollToItem((index - 2).coerceAtLeast(0))
    }
    LazyColumn(
        state = listState,
        modifier = modifier.height(160.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(values) { value ->
            val isSelected = value == selected
            val label = "%02d".format(value)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(AppDimens.Spacing8))
                    .background(if (isSelected) AppColors.MainGreen.Green200 else AppColors.Monotone.White)
                    .clickable { onSelect(value) }
                    .testTag("$tagPrefix-$label")
                    .semantics {
                        this.selected = isSelected
                        contentDescription = label
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isSelected) AppColors.MainGreen.Green900 else AppColors.Monotone.Gray400
                )
            }
        }
    }
}

@Composable
private fun PickerAction(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(AppDimens.Spacing8),
        color = if (primary) AppColors.MainGreen.Green900 else AppColors.Monotone.Gray100,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (primary) AppColors.Monotone.White else AppColors.Monotone.Gray600
            )
        }
    }
}

internal const val MinuteStep = 5

internal fun formatHourMinute(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)
