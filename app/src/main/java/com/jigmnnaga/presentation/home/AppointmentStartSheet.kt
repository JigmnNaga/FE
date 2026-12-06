package com.jigmnnaga.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens

/**
 * 홈 + 버튼을 누르면 열리는 "약속" 바텀시트.
 * "새 약속 만들기"와 "초대 코드로 참여" 중 하나를 고른다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentStartSheet(
    onDismiss: () -> Unit,
    onCreateAppointment: () -> Unit,
    onJoinWithInviteCode: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Monotone.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Spacing20)
                .padding(bottom = AppDimens.Spacing16)
                .testTag(START_SHEET_TAG),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
        ) {
            Text(
                text = stringResource(R.string.home_start_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.Monotone.SoftBlack
            )
            StartOptionRow(
                title = stringResource(R.string.home_start_create_title),
                subtitle = stringResource(R.string.home_start_create_subtitle),
                iconResource = R.drawable.plus,
                iconTint = AppColors.MainGreen.Green700,
                onClick = onCreateAppointment,
                testTag = START_SHEET_CREATE_TAG
            )
            StartOptionRow(
                title = stringResource(R.string.home_start_join_title),
                subtitle = stringResource(R.string.home_start_join_subtitle),
                iconResource = R.drawable.link,
                iconTint = AppColors.MainGreen.Green700,
                onClick = onJoinWithInviteCode,
                testTag = START_SHEET_JOIN_TAG
            )
        }
    }
}

@Composable
private fun StartOptionRow(
    title: String,
    subtitle: String,
    iconResource: Int,
    iconTint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Monotone.White,
        border = BorderStroke(1.dp, AppColors.Monotone.Gray100)
    ) {
        Row(
            modifier = Modifier.padding(AppDimens.Spacing12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Spacing12)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppColors.MainGreen.Green200),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconResource),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = iconTint
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Monotone.SoftBlack
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.Monotone.Gray600
                )
            }
            Icon(
                painter = painterResource(R.drawable.arrow_right),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = AppColors.Monotone.Gray600
            )
        }
    }
}

const val START_SHEET_TAG = "home-start-sheet"
const val START_SHEET_CREATE_TAG = "home-start-sheet-create"
const val START_SHEET_JOIN_TAG = "home-start-sheet-join"
