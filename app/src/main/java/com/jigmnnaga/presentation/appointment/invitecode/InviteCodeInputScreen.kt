package com.jigmnnaga.presentation.appointment.invitecode

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.AppButton
import com.jigmnnaga.core.designsystem.component.BackHeader
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme

/** 초대 코드 직접 입력 화면(APT-002-04). 입력 → 확인하기 → 유효하면 초대 수락/거절 화면으로 넘어간다. */
@Composable
fun InviteCodeInputScreen(
    state: InviteCodeInputUiState,
    actions: InviteCodeInputActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
            .testTag("invite-code-screen")
    ) {
        BackHeader(
            title = stringResource(R.string.invite_code_title),
            onBackClick = actions.onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.Spacing20)
                .padding(top = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.invite_code_heading),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = AppColors.MainGreen.Green900
            )
            Text(
                text = stringResource(R.string.invite_code_description),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = AppColors.Monotone.Gray500,
                modifier = Modifier.padding(top = 8.dp)
            )

            InviteCodeField(
                state = state,
                onCodeChange = actions.onCodeChange,
                onSubmit = actions.onSubmit,
                modifier = Modifier.padding(top = 20.dp)
            )

            state.error?.let { error ->
                Text(
                    text = stringResource(error.messageRes()),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 18.sp),
                    color = AppColors.Danger.Red600,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .testTag("invite-code-error")
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = AppDimens.Spacing20)
                .padding(bottom = 20.dp)
        ) {
            AppButton(
                text = stringResource(R.string.invite_code_submit),
                onClick = actions.onSubmit,
                enabled = state.canSubmit,
                modifier = Modifier.testTag("invite-code-submit")
            )
        }
    }
}

@Composable
private fun InviteCodeField(
    state: InviteCodeInputUiState,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val hasError = state.error != null
    val errorText = state.error?.let { stringResource(it.messageRes()) }.orEmpty()
    val placeholder = stringResource(R.string.invite_code_placeholder)

    BasicTextField(
        value = state.code,
        onValueChange = onCodeChange,
        enabled = !state.isSubmitting,
        singleLine = true,
        textStyle = TextStyle(
            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
            color = AppColors.Monotone.SoftBlack,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        ),
        cursorBrush = SolidColor(AppColors.MainGreen.Green700),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (state.code.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = AppColors.Monotone.Gray300
                    )
                }
                innerTextField()
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.Monotone.White, shape)
            .border(
                width = if (hasError) 1.5.dp else 1.dp,
                color = if (hasError) AppColors.Danger.Red600 else AppColors.Monotone.Gray100,
                shape = shape
            )
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .semantics { if (hasError) error(errorText) }
            .testTag("invite-code-field")
    )
}

private fun InviteCodeInputError.messageRes(): Int = when (this) {
    InviteCodeInputError.INVALID -> R.string.invite_code_error_invalid
    InviteCodeInputError.EXPIRED -> R.string.invite_code_error_expired
    InviteCodeInputError.NETWORK -> R.string.invite_code_error_network
    InviteCodeInputError.FAILED -> R.string.invite_code_error_failed
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun InviteCodeInputInitialPreview() {
    JigmnnagaTheme {
        InviteCodeInputScreen(InviteCodeInputUiState(), InviteCodeInputActions({}, {}, {}))
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun InviteCodeInputErrorPreview() {
    JigmnnagaTheme {
        InviteCodeInputScreen(
            InviteCodeInputUiState(code = "A7K2Q9ZZ", error = InviteCodeInputError.INVALID),
            InviteCodeInputActions({}, {}, {})
        )
    }
}
