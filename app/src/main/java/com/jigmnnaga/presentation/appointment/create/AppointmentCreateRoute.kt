package com.jigmnnaga.presentation.appointment.create

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors

/**
 * Connects the UI-only APT-001 screen to its ViewModel and Android's clipboard/share sheet.
 * The parent still owns app-level navigation and supplies the exit action.
 */
@Composable
fun AppointmentCreateRoute(
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppointmentCreateViewModel = viewModel(),
    onLoginRequired: (resume: () -> Unit) -> Unit = {},
    onEnterRoom: (appointmentId: Long) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val notice by viewModel.notice.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // 복사 완료 안내는 Figma(APT-001-05)처럼 체크 아이콘이 있는 어두운 토스트로 보여 준다.
    var checkedToast by remember { mutableStateOf(false) }

    LaunchedEffect(notice) {
        val current = notice ?: return@LaunchedEffect
        if (current == AppointmentCreateNotice.LOGIN_REQUIRED) {
            viewModel.clearNotice()
            onLoginRequired(viewModel::resumeAfterLogin)
            return@LaunchedEffect
        }
        val messageResource = when (current) {
            AppointmentCreateNotice.CREATE_API_NOT_CONNECTED -> R.string.appointment_create_api_unavailable
            AppointmentCreateNotice.INVITE_LINK_UNAVAILABLE -> R.string.appointment_invite_link_pending
            AppointmentCreateNotice.SHARE_UNAVAILABLE -> R.string.appointment_share_unavailable
            AppointmentCreateNotice.LINK_COPIED -> R.string.appointment_invite_link_copied
            AppointmentCreateNotice.CODE_COPIED -> R.string.appointment_invite_code_copied
            AppointmentCreateNotice.INVALID_DATES -> R.string.appointment_create_invalid_dates
            AppointmentCreateNotice.INVALID_DEADLINE -> R.string.appointment_create_invalid_deadline
            AppointmentCreateNotice.INVALID_LOCATIONS -> R.string.appointment_create_invalid_locations
            AppointmentCreateNotice.INVALID_PREVIOUS_MEMBERS -> R.string.appointment_create_invalid_previous_members
            AppointmentCreateNotice.INVALID_INPUT -> R.string.appointment_create_invalid_input
            AppointmentCreateNotice.CREATE_FAILED -> R.string.appointment_create_failed
            AppointmentCreateNotice.CREATE_FAILED_RETRY -> R.string.appointment_create_failed_retry
            AppointmentCreateNotice.LOCATION_SEARCH_FAILED -> R.string.appointment_location_search_failed
            AppointmentCreateNotice.LOGIN_REQUIRED -> return@LaunchedEffect
        }
        checkedToast = current == AppointmentCreateNotice.LINK_COPIED ||
            current == AppointmentCreateNotice.CODE_COPIED
        snackbarHostState.showSnackbar(context.getString(messageResource))
        viewModel.clearNotice()
    }

    Box(modifier = modifier.fillMaxSize()) {
        AppointmentCreateScreen(
            state = state,
            onStateChange = viewModel::updateUiState,
            onBack = onExit,
            onPrevious = { viewModel.movePrevious() },
            onNext = { viewModel.moveNext() },
            onCreate = viewModel::requestCreate,
            onShare = { action, link -> context.handleInviteAction(action, link, viewModel) },
            onEnterRoom = onEnterRoom
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    // 생성 완료 화면에서는 "약속방으로 이동" 버튼 위에 토스트가 뜬다.
                    bottom = if (state.step == AppointmentCreateStep.INVITATION) COMPLETE_TOAST_BOTTOM_PADDING else 8.dp
                ),
            snackbar = { data ->
                if (checkedToast) CopiedToast(message = data.visuals.message) else Snackbar(data)
            }
        )
    }
}

private val COMPLETE_TOAST_BOTTOM_PADDING = 88.dp

/** 복사 완료 토스트: 어두운 알약 모양에 체크 아이콘과 문구를 가운데 정렬로 보여 준다. */
@Composable
private fun CopiedToast(message: String) {
    Row(
        modifier = Modifier
            .background(AppColors.Monotone.SoftBlack, CircleShape)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("appointment-copy-toast"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.check),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = AppColors.Monotone.White
        )
        Text(
            text = message,
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.Monotone.White
        )
    }
}

internal fun Context.handleInviteAction(
    action: AppointmentShareAction,
    link: String,
    viewModel: AppointmentCreateViewModel,
    hasShareTarget: ((Intent) -> Boolean)? = null
) {
    if (link.isBlank()) {
        viewModel.notifyShareUnavailable()
        return
    }

    when (action) {
        AppointmentShareAction.COPY_LINK -> runCatching {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.appointment_invite_link_label), link))
        }.onSuccess {
            viewModel.onInviteCopied()
        }.onFailure {
            viewModel.notifyShareUnavailable()
        }

        AppointmentShareAction.COPY_CODE -> runCatching {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.appointment_invite_code_label), link))
        }.onSuccess {
            viewModel.onInviteCodeCopied()
        }.onFailure {
            viewModel.notifyShareUnavailable()
        }

        AppointmentShareAction.KAKAO_TALK -> {
            val shareIntent = buildInviteShareIntent(link)
            val canShare = hasShareTarget?.invoke(shareIntent) ?: hasInviteShareTarget(shareIntent)
            if (!canShare) {
                viewModel.notifyShareUnavailable()
                return
            }
            runCatching {
                startActivity(
                    Intent.createChooser(
                        shareIntent,
                        getString(R.string.appointment_share_chooser_title)
                    )
                )
            }.onFailure {
                viewModel.notifyShareUnavailable()
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun Context.hasInviteShareTarget(intent: Intent): Boolean =
    packageManager.queryIntentActivities(
        intent,
        android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
    ).isNotEmpty()

internal fun buildInviteShareIntent(link: String): Intent =
    Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, link)
    }
