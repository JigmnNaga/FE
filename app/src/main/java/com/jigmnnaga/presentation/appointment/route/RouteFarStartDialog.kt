package com.jigmnnaga.presentation.appointment.route

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme

/** 현재 위치가 출발지에서 멀 때 어디서 출발할지 묻는 팝업. 6차 QA(3쪽)의 문구와 버튼을 따른다. */
@Composable
fun RouteFarStartDialog(
    onDismiss: () -> Unit,
    onDepartFromCurrent: () -> Unit,
    onDepartFromStart: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.MainGreen.Green200, RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp)
                .padding(top = 28.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Text(
                text = stringResource(R.string.route_far_start_message),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 26.sp
                ),
                color = AppColors.MainGreen.Green900,
                textAlign = TextAlign.Center
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FarStartButton(
                    text = stringResource(R.string.route_far_start_from_current),
                    background = AppColors.MainGreen.Green600,
                    contentColor = AppColors.Monotone.White,
                    onClick = onDepartFromCurrent
                )
                FarStartButton(
                    text = stringResource(R.string.route_far_start_from_start),
                    background = AppColors.Monotone.Gray200,
                    contentColor = AppColors.Monotone.SoftBlack,
                    onClick = onDepartFromStart
                )
            }
        }
    }
}

@Composable
private fun FarStartButton(
    text: String,
    background: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(background, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            color = contentColor
        )
    }
}

@Preview(showBackground = true, name = "출발 확인 팝업 - 출발지에서 멀 때")
@Composable
private fun RouteFarStartDialogPreview() {
    JigmnnagaTheme {
        RouteFarStartDialog(onDismiss = {}, onDepartFromCurrent = {}, onDepartFromStart = {})
    }
}
