package com.jigmnnaga.presentation.appointment.route

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jigmnnaga.R
import com.jigmnnaga.presentation.common.error.ErrorScreen
import com.jigmnnaga.presentation.common.error.ErrorType

/**
 * 약속방 "지도·현황" 탭에 들어가는 이동 경로 내용([RouteBody])과 [RouteViewModel]을 연결한다.
 * 헤더와 "채팅 / 지도·현황" 탭은 약속방이 그리므로 여기서는 본문만 그린다.
 * 뒤로 가기는 경로 선택 단계에서 초기화면으로만 돌아가고, 그 밖의 단계에서는 약속방의 기본 동작을 따른다.
 * 지도는 [RouteMap]이 카카오맵으로 그리고, "내 위치로 지도 이동"도 [RouteMap] 안에서 처리한다.
 * [onMyLocationClick]은 버튼을 눌렀다는 알림만 받는다.
 */
@Composable
fun RouteRoute(
    viewModel: RouteViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    BackHandler(enabled = state.stage == RouteStage.SELECT) { viewModel.onBack() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // 앱 설정에서 권한을 바꾸고 돌아오면 화면이 다시 앞에 오는 때 권한 상태를 새로 확인한다.
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onLocationPermissionChecked(context.hasLocationPermission())
                // 화면이 앞에 있는 동안만 일정 간격으로 위치·도착·승인 상태를 다시 받아 온다.
                Lifecycle.Event.ON_START -> viewModel.onScreenActive(true)
                Lifecycle.Event.ON_STOP -> viewModel.onScreenActive(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onScreenActive(false)
        }
    }

    // 홈 화면처럼 지도·현황 탭에 들어오면 한 번 자동으로 새로고침하고, 새로고침 중 표시를 보여 준다.
    LaunchedEffect(viewModel) { viewModel.onRefresh() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) viewModel.requestCurrentLocation() else viewModel.onCurrentLocationPermissionDenied()
    }

    // 마이페이지에서 위치 공유를 꺼 두어 내 위치를 보내지 못할 때 한 번 알린다.
    val snackbarHostState = remember { SnackbarHostState() }
    val sharingDisabledMessage = stringResource(R.string.route_location_sharing_disabled)
    LaunchedEffect(state.locationSharingDisabledNotice) {
        if (state.locationSharingDisabledNotice) {
            snackbarHostState.showSnackbar(sharingDisabledMessage)
            viewModel.onLocationSharingNoticeShown()
        }
    }

    // 약속이 끝나거나 취소되어 위치 공유가 종료됐을 때 한 번 알린다.
    val sharingEndedMessage = stringResource(R.string.route_location_sharing_ended)
    LaunchedEffect(state.locationSharingEndedNotice) {
        if (state.locationSharingEndedNotice) {
            snackbarHostState.showSnackbar(sharingEndedMessage)
            viewModel.onLocationSharingEndedNoticeShown()
        }
    }

    // 승인이 완료되면 누가 승인했는지 한 번 알린다.
    LaunchedEffect(state.approvalNotice) {
        val notice = state.approvalNotice ?: return@LaunchedEffect
        viewModel.onApprovalNoticeShown()
        val resId = if (notice.correction) R.string.route_correction_approved_by else R.string.route_arrival_approved_by
        snackbarHostState.showSnackbar(context.getString(resId, notice.approverName))
    }

    // 다른 참여자가 먼저 처리한 도착 요청이라 팝업을 닫았을 때 한 번 알린다.
    val arrivalHandledMessage = stringResource(R.string.route_arrival_approval_handled)
    LaunchedEffect(state.arrivalRequestHandledNotice) {
        if (state.arrivalRequestHandledNotice) {
            snackbarHostState.showSnackbar(arrivalHandledMessage)
            viewModel.onArrivalRequestHandledNoticeShown()
        }
    }

    Box(modifier = modifier) {
        if (state.needsLocationPermission) {
            ErrorScreen(
                type = ErrorType.LocationPermission,
                onActionClick = { context.openAppSettings() },
                modifier = Modifier.fillMaxSize()
            )
        } else RouteBody(
            state = state,
            onMyCardClick = viewModel::onMyCardClick,
            onSelectTransport = viewModel::onSelectTransport,
            onToggleOption = viewModel::onToggleOption,
            onSelectCandidate = viewModel::onSelectCandidate,
            onStartMoving = viewModel::onStartMoving,
            onToggleMyRoute = viewModel::onToggleMyRoute,
            onArrive = viewModel::onArrive,
            onMyLocationClick = {},
            onCancelArrivalRequest = viewModel::onCancelArrivalRequest,
            onCorrectionClick = viewModel::onOpenCorrectionSheet,
            onCancelCorrectionRequest = viewModel::onCancelCorrectionRequest,
            modifier = Modifier.fillMaxSize(),
            onOpenStartPicker = viewModel::onOpenStartPicker,
            onRetryOptions = viewModel::onRetryTravelOptions,
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::onRefresh
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 80.dp)
        )
    }

    state.incomingArrivalRequest?.let { request ->
        // 팝업을 연 때를 "지금"으로 보고 고를 수 있는 시각 목록을 만든다. 다음 요청이 오면 다시 만든다.
        val openedAt = remember(request.approvalId) { System.currentTimeMillis() }
        RouteArrivalApprovalDialog(
            request = request,
            nowMillis = openedAt,
            onSelectTime = viewModel::onSelectIncomingArrivalTime,
            onApprove = viewModel::onApproveIncomingArrival,
            onReject = viewModel::onRejectIncomingArrival,
            status = state.incomingArrivalStatus
        )
    }

    if (state.farFromStartConfirm) {
        RouteFarStartDialog(
            onDismiss = viewModel::onDismissFarStart,
            onDepartFromCurrent = viewModel::onDepartFromCurrent,
            onDepartFromStart = viewModel::onDepartFromStart
        )
    }

    if (state.correctionSheet.isOpen) {
        RouteCorrectionSheet(
            state = state,
            onDismiss = viewModel::onCloseCorrectionSheet,
            onSelectTarget = viewModel::onSelectCorrectionTarget,
            onSelectTime = viewModel::onSelectCorrectionTime,
            onSubmit = viewModel::onSubmitCorrection
        )
    }

    if (state.startPicker.isOpen) {
        // 약속방 헤더와 탭까지 덮는 전체 화면. 시스템 뒤로 가기는 Dialog가 받아 선택 화면만 닫는다.
        Dialog(
            onDismissRequest = viewModel::onCloseStartPicker,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            RouteStartPickerScreen(
                state = state.startPicker,
                onBackClick = viewModel::onCloseStartPicker,
                onSelect = viewModel::onSelectStartCandidate,
                onOpenLocationSettings = { context.openLocationSettings() },
                onOpenAppSettings = { context.openAppSettings() },
                onCurrentLocationClick = {
                    if (context.hasLocationPermission()) {
                        viewModel.onCurrentLocationClick()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    }
                },
                onQueryChange = viewModel::onStartQueryChange,
                onConfirm = viewModel::onConfirmStartLocation
            )
        }
    }
}

/** 멤버 카드 문구를 문자열 리소스에서 가져온다. */
@Composable
fun rememberRouteMemberLabels(): RouteMemberLabels {
    val notStarted = stringResource(R.string.route_member_not_started)
    val waiting = stringResource(R.string.route_member_waiting)
    val setRoute = stringResource(R.string.route_member_set_route_hint)
    return remember(notStarted, waiting, setRoute) { RouteMemberLabels(notStarted, waiting, setRoute) }
}
