package com.jigmnnaga.presentation.appointment.route

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/** 현재 위치가 출발지에서 멀 때 출발 전에 한 번 더 묻는 팝업. */
@Composable
fun RouteFarStartDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.MainGreen.Green200, RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp)
                .padding(top = 26.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    text = stringResource(R.string.route_far_start_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 28.sp
                    ),
                    color = AppColors.MainGreen.Green900,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.route_far_start_body),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    ),
                    color = AppColors.MainGreen.Green700,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .size(height = 52.dp, width = 0.dp)
                        .background(AppColors.Monotone.Gray200, RoundedCornerShape(13.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.route_far_start_cancel),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        color = AppColors.Monotone.SoftBlack
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .size(height = 52.dp, width = 0.dp)
                        .background(AppColors.MainGreen.Green600, RoundedCornerShape(13.dp))
                        .clickable(onClick = onConfirm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.route_far_start_confirm),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        color = AppColors.Monotone.White
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "출발 확인 팝업 - 출발지에서 멀 때")
@Composable
private fun RouteFarStartDialogPreview() {
    JigmnnagaTheme {
        RouteFarStartDialog(onDismiss = {}, onConfirm = {})
    }
}
