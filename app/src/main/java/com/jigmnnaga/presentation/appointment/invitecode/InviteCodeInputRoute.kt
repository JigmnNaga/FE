package com.jigmnnaga.presentation.appointment.invitecode

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

/** 초대 코드 직접 입력 화면 진입점. 조회 결과 이벤트를 호스트 내비게이션에 넘긴다. */
@Composable
fun InviteCodeInputRoute(
    viewModel: InviteCodeInputViewModel,
    onBack: () -> Unit,
    onOpenInvite: (inviteCode: String) -> Unit,
    onLoginRequired: (resumeAfterLogin: () -> Unit) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val event by viewModel.event.collectAsState()

    LaunchedEffect(event) {
        when (val current = event) {
            is InviteCodeInputEvent.OpenInvite -> onOpenInvite(current.inviteCode)
            InviteCodeInputEvent.LoginRequired -> onLoginRequired(viewModel::resumeAfterLogin)
            null -> return@LaunchedEffect
        }
        viewModel.consumeEvent()
    }

    InviteCodeInputScreen(
        state = state,
        actions = InviteCodeInputActions(
            onBack = onBack,
            onCodeChange = viewModel::onCodeChange,
            onSubmit = viewModel::submit
        )
    )
}
