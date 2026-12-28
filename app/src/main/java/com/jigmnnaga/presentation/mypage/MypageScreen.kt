package com.jigmnnaga.presentation.mypage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.BackHeader
import com.jigmnnaga.core.designsystem.component.ProfileAvatar
import com.jigmnnaga.core.designsystem.component.ThreeDotsRefreshIndicator
import com.jigmnnaga.core.designsystem.component.pullRefreshContentOffset
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme

// Figma: 통계 숫자 색상 → Green700, 도착률 퍼센트 색상 → SubYellow Yellow600

/**
 * MYP-001 마이페이지 메인 화면 순수 UI Composable.
 * ViewModel 의존 없이 상태와 이벤트 콜백을 파라미터로 주고받는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MypageScreen(
    state: MypageUiState,
    onBackClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onNotificationSettingsClick: () -> Unit,
    onLocationSharingSettingsClick: () -> Unit,
    onHelpClick: () -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDefaultLocationClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onWithdrawClick: () -> Unit = {},
    onStatsRetry: () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val pullState = rememberPullToRefreshState()
    // BackHeader는 PullToRefreshBox 밖에 배치 → 인디케이터가 헤더 아래에 표시됨 (HomeScreen과 동일 구조)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.MainGreen.Green200)
    ) {
        BackHeader(
            title = "프로필",
            onBackClick = onBackClick
        )
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            state = pullState,
            indicator = {
                ThreeDotsRefreshIndicator(
                    state = pullState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .pullRefreshContentOffset(pullState)
            .background(AppColors.MainGreen.Green200)
            .verticalScroll(rememberScrollState())
    ) {
        // 상단 body: 프로필 + 통계 (Green200 배경)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.MainGreen.Green200)
                .padding(
                    horizontal = AppDimens.Spacing20,
                    vertical = AppDimens.Spacing20
                ),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Spacing20)
        ) {
            ProfileRow(
                nickname = state.nickname,
                email = state.email,
                profileInitial = state.profileInitial,
                profileImageUrl = state.profileImageUrl,
                profileColorIndex = state.profileColorIndex,
                onEditClick = onEditProfileClick
            )
            if (state.statsError != null) {
                StatsErrorSection(onRetry = onStatsRetry)
            } else {
                StatsRow(
                    totalAppointments = state.totalAppointments,
                    onTimeCount = state.onTimeCount,
                    lateCount = state.lateCount,
                    noShowCount = state.noShowCount,
                    onTimeRateText = state.onTimeRateText,
                    onTimeRatePercent = state.onTimeRatePercent
                )
            }
        }

        // 경계 곡선: Figma imgIcon6 — Green200 아치가 아래로 휘어 내려감
        WaveDivider()

        // 하단 body: 설정 메뉴 + 로그아웃/회원탈퇴 + Footer
        // Figma: Green200 위에 Green300 33% 오버레이
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.MainGreen.Green200)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.MainGreen.Green300.copy(alpha = 0.33f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = AppDimens.Spacing20,
                            end = AppDimens.Spacing20,
                            top = AppDimens.Spacing20,
                            bottom = 30.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    // "설정" 섹션
                    SettingsSection(
                        onNotificationSettingsClick = onNotificationSettingsClick,
                        onDefaultLocationClick = onDefaultLocationClick,
                        onLocationSharingSettingsClick = onLocationSharingSettingsClick
                    )
                    // "서비스 안내" 섹션
                    ServiceInfoSection(
                        onHelpClick = onHelpClick,
                        onTermsClick = onTermsClick,
                        onPrivacyClick = onPrivacyClick
                    )
                    LogoutWithdrawRow(
                        onLogoutClick = onLogoutClick,
                        onWithdrawClick = onWithdrawClick
                    )
                    AppFooter()
                    // 내비게이션 바 여백: 하단 body 배경(Green200 + 오버레이)과 동일하게 유지
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    } // end inner Column (verticalScroll)
        } // end PullToRefreshBox
    } // end outer Column
}

// ─────────────────────────────────────────
// 경계 곡선 (Figma imgIcon6)
// ─────────────────────────────────────────

/**
 * Green200/Green300 경계 곡선.
 * Figma SVG (imgIcon5): 412×30dp
 *   - 배경: Green200 (#F7F9ED) 전체
 *   - Green300 (#AEB9A3) 33% 오버레이가 아래로 볼록한 3차 베지어 곡선으로 하단을 덮음
 *   - path: M0 0 C137.333 32 274.667 32 412 0 V30 H0 Z
 */
@Composable
private fun WaveDivider(modifier: Modifier = Modifier) {
    val green200 = AppColors.MainGreen.Green200
    val overlayColor = AppColors.MainGreen.Green300.copy(alpha = 0.33f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
    ) {
        val w = size.width
        val h = size.height

        // Green200 배경 (상단 body와 동일한 색)
        drawRect(color = green200)

        // Green300 33% 오버레이: 상단 경계가 아래로 볼록한 3차 베지어, 하단은 사각형
        // Figma control points: (w/3, h*32/30), (w*2/3, h*32/30)
        val path = Path().apply {
            moveTo(0f, 0f)
            cubicTo(
                w / 3f, h * 32f / 30f,       // 첫 번째 제어점
                w * 2f / 3f, h * 32f / 30f,  // 두 번째 제어점
                w, 0f                          // 오른쪽 상단
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = path, color = overlayColor)
    }
}

// ─────────────────────────────────────────
// 프로필 행
// ─────────────────────────────────────────

@Composable
private fun ProfileRow(
    nickname: String,
    email: String,
    profileInitial: String?,
    profileImageUrl: String?,
    profileColorIndex: Int = 0,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ProfileAvatar(
            name = null,
            size = 76.dp,
            profileColorIndex = profileColorIndex,
            profileImageUrl = profileImageUrl,
            borderWidth = 1.dp,
            borderColor = AppColors.Monotone.White
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            // 이름: Figma 22sp / font-black → Bold 대체 (Noto Sans KR Black 미등록)
            Text(
                text = nickname,
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    lineHeight = 33.sp
                ),
                color = AppColors.Monotone.SoftBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            // 이메일: 14sp / Regular / Gray700
            Text(
                text = email,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.Monotone.Gray700,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 프로필 수정 버튼: 42dp 원형, White 배경, Green500 테두리
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(AppColors.Monotone.White, CircleShape)
                .border(1.dp, AppColors.MainGreen.Green500, CircleShape)
                .clip(CircleShape)
                .clickable(onClick = onEditClick),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.edit),
                contentDescription = "프로필 수정",
                modifier = Modifier.size(18.dp),
                colorFilter = ColorFilter.tint(AppColors.Monotone.SoftBlack)
            )
        }
    }
}


// ─────────────────────────────────────────
// 통계 오류 섹션
// ─────────────────────────────────────────

@Composable
private fun StatsErrorSection(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "통계를 불러오지 못했어요",
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.Monotone.Gray600,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        // 최소 터치 영역 48×48dp, 시각적 크기 38dp (Figma Circle Button)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onRetry),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(AppColors.MainGreen.Green200, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_refresh),
                    contentDescription = "다시 시도",
                    modifier = Modifier.size(24.dp),
                    colorFilter = ColorFilter.tint(AppColors.Monotone.SoftBlack)
                )
            }
        }
    }
}

// ─────────────────────────────────────────
// 통계 행
// ─────────────────────────────────────────

@Composable
private fun StatsRow(
    totalAppointments: Int,
    onTimeCount: Int,
    lateCount: Int,
    noShowCount: Int,
    onTimeRateText: String,
    onTimeRatePercent: Float,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 제때 도착률 원형 차트 (142×142dp)
        ArrivalRateChart(
            ratePercent = onTimeRatePercent,
            rateText = onTimeRateText,
            modifier = Modifier.size(142.dp)
        )

        // 중앙 구분선: 1dp × 108dp, Gray200
        Spacer(modifier = Modifier.width(16.dp))
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(108.dp)
                .background(AppColors.Monotone.Gray200)
        )
        Spacer(modifier = Modifier.width(16.dp))

        // 오른쪽 통계 목록 — Figma 순서: 총 약속 · 노쇼 · 제때 도착 · 지각
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 총 약속: calendar_gray (라이트 배경용, 18dp)
            StatItem(
                icon = {
                    Image(
                        painter = painterResource(R.drawable.calendar_gray),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        colorFilter = ColorFilter.tint(AppColors.Monotone.SoftBlack)
                    )
                },
                label = "총 약속",
                count = totalAppointments
            )
            // 노쇼: appointment_cancel (달력+X, 22dp)
            StatItem(
                icon = {
                    Image(
                        painter = painterResource(R.drawable.appointment_cancel),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        colorFilter = ColorFilter.tint(AppColors.Monotone.SoftBlack)
                    )
                },
                label = "노쇼",
                count = noShowCount
            )
            // 제때 도착: on_time_arrival (22dp)
            StatItem(
                icon = {
                    Image(
                        painter = painterResource(R.drawable.on_time_arrival),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        colorFilter = ColorFilter.tint(AppColors.Monotone.SoftBlack)
                    )
                },
                label = "제때 도착",
                count = onTimeCount
            )
            // 지각: late_arrival (22dp)
            StatItem(
                icon = {
                    Image(
                        painter = painterResource(R.drawable.late_arrival),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        colorFilter = ColorFilter.tint(AppColors.Monotone.SoftBlack)
                    )
                },
                label = "지각",
                count = lateCount
            )
        }
    }
}

/** 제때 도착률 원형 차트. Canvas로 아크를 그리고 중앙에 텍스트를 배치한다. */
@Composable
private fun ArrivalRateChart(
    ratePercent: Float,
    rateText: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 13.dp.toPx()
            val padding = strokeWidth / 2f + 4.dp.toPx()
            val diameter = size.minDimension - padding * 2f
            val topLeft = Offset(padding, padding)
            val arcSize = Size(diameter, diameter)

            // 배경 원호 (빈 부분): Green300, 각진 끝단 (StrokeCap.Butt)
            drawArc(
                color = AppColors.MainGreen.Green300,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                topLeft = topLeft,
                size = arcSize
            )

            // 채워진 원호 (도착률 비율): Green700, 각진 끝단 (StrokeCap.Butt)
            if (ratePercent > 0f) {
                drawArc(
                    color = AppColors.MainGreen.Green700,
                    startAngle = -90f,
                    sweepAngle = 360f * (ratePercent / 100f).coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    topLeft = topLeft,
                    size = arcSize
                )
            }
        }

        // 중앙 텍스트
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "제때 도착률",
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.titleSmall.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = AppColors.Monotone.SoftBlack
            )
            Spacer(modifier = Modifier.height(4.dp))
            // Figma: 23sp / font-black → Bold 대체, 색상 SubYellow Yellow600 (#DDC55B)
            Text(
                text = rateText,
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.titleSmall.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp,
                    lineHeight = 34.5.sp
                ),
                color = AppColors.SubYellow.Yellow600
            )
        }
    }
}

/** 통계 항목 행. icon 슬롯에 원하는 아이콘 Composable을 넣는다. */
@Composable
private fun StatItem(
    icon: @Composable () -> Unit,
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 아이콘 컨테이너: 28dp 너비 고정 (Figma 기준)
        Box(
            modifier = Modifier.width(28.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        // 레이블: Bold 14sp
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = AppColors.Monotone.SoftBlack,
            modifier = Modifier.weight(1f)
        )
        // 숫자: 22sp / font-black → Bold 대체, 색상 Green700 (#566149)
        Text(
            text = count.toString(),
            style = TextStyle(
                fontFamily = MaterialTheme.typography.titleSmall.fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                lineHeight = 33.sp
            ),
            color = AppColors.MainGreen.Green700
        )
    }
}

// ─────────────────────────────────────────
// 설정 섹션 (알림 설정 · 기본 위치 · 위치 공유)
// ─────────────────────────────────────────

@Composable
private fun SettingsSection(
    onNotificationSettingsClick: () -> Unit,
    onDefaultLocationClick: () -> Unit,
    onLocationSharingSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Figma: Section / 설정 — 라벨 + 카드
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionLabel(text = "설정")
        // Figma: rounded-[24px], bg rgba(255,255,255,0.86), shadow 0px 8px 24px rgba(65,74,56,0.08)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .figmaCardShadow()
                .background(Color.White.copy(alpha = 0.86f), RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
        ) {
            SettingsMenuItem(
                iconRes = R.drawable.bell,
                title = "알림 설정",
                subtitle = "약속·멤버 도착 알림",
                onClick = onNotificationSettingsClick,
                isLast = false
            )
            SettingsMenuItem(
                iconRes = R.drawable.location_sharing_settings,
                title = "기본 위치 설정",
                subtitle = "집·회사 등 자주 출발하는 위치 등록",
                onClick = onDefaultLocationClick,
                isLast = false
            )
            SettingsMenuItem(
                iconRes = R.drawable.place,
                title = "위치 공유 설정",
                subtitle = "자동 공유 시작 시간",
                onClick = onLocationSharingSettingsClick,
                isLast = true
            )
        }
    }
}

// ─────────────────────────────────────────
// 서비스 안내 섹션 (도움말 · 이용약관 · 개인정보처리방침)
// ─────────────────────────────────────────

@Composable
private fun ServiceInfoSection(
    onHelpClick: () -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Figma: Section / 서비스 안내 — 라벨 + 카드
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionLabel(text = "서비스 안내")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .figmaCardShadow()
                .background(Color.White.copy(alpha = 0.86f), RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
        ) {
            SettingsMenuItem(
                iconRes = R.drawable.contact_help,
                title = "도움말 및 문의",
                subtitle = null,
                onClick = onHelpClick,
                isLast = false
            )
            SettingsMenuItem(
                iconRes = R.drawable.participation_confirm,
                title = "이용약관",
                subtitle = null,
                onClick = onTermsClick,
                isLast = false
            )
            SettingsMenuItem(
                iconRes = R.drawable.privacy,
                title = "개인정보 처리방침",
                subtitle = null,
                onClick = onPrivacyClick,
                isLast = true
            )
        }
    }
}

// ─────────────────────────────────────────
// 카드 Shadow (Figma: 0px 8px 24px rgba(65,74,56,0.08))
// ─────────────────────────────────────────

/**
 * Figma shadow `0px 8px 24px rgba(65,74,56,0.08)`을 재현하는 Modifier.
 * elevation을 높이고 shadow color를 Figma에 맞게 연한 초록빛으로 조정.
 * elevation = 2.dp의 짙은 테두리 선 문제를 해결한다.
 */
private fun Modifier.figmaCardShadow(cornerRadius: Dp = 24.dp): Modifier =
    shadow(
        elevation = 8.dp,
        shape = RoundedCornerShape(cornerRadius),
        clip = false,
        ambientColor = Color(0xFF414A38).copy(alpha = 0.03f),
        spotColor = Color(0xFF414A38).copy(alpha = 0.08f)
    )

// ─────────────────────────────────────────
// 섹션 라벨
// ─────────────────────────────────────────

/** Figma: 13sp Bold, #6f756f, 왼쪽 6dp 패딩 */
@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = MaterialTheme.typography.titleSmall.fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        color = AppColors.Monotone.Gray600,
        modifier = modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsMenuItem(
    iconRes: Int,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    isLast: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                // Figma: px-[20px] py-[14px]
                .padding(horizontal = AppDimens.Spacing20, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 아이콘 컨테이너: 32dp 너비 고정 (Figma 기준)
            Box(
                modifier = Modifier.width(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    colorFilter = ColorFilter.tint(AppColors.Monotone.SoftBlack)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                // 메뉴 타이틀: 15sp Bold
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = MaterialTheme.typography.titleSmall.fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 22.5.sp
                    ),
                    color = AppColors.Monotone.SoftBlack
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    // 부제목: 12sp Regular, Gray600
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.Monotone.Gray600,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 오른쪽 화살표: 10dp × 17dp (Figma: h-[17px] w-[10px])
            Image(
                painter = painterResource(R.drawable.arrow_right),
                contentDescription = null,
                modifier = Modifier.size(width = 10.dp, height = 17.dp),
                colorFilter = ColorFilter.tint(AppColors.Monotone.Gray500)
            )
        }

        if (!isLast) {
            // Figma: border-b-[0.667px] border-[var(--monotone\/100,#eef0ed)]
            HorizontalDivider(
                color = AppColors.Monotone.Gray100,
                thickness = (0.667).dp
            )
        }
    }
}

// ─────────────────────────────────────────
// 로그아웃 / 회원탈퇴 행
// ─────────────────────────────────────────

/**
 * Figma MYP-001: "로그아웃 · 회원탈퇴" 텍스트 버튼 행.
 * Gray700, 14sp Bold, 중앙 정렬. 가운데 점 구분자.
 */
@Composable
private fun LogoutWithdrawRow(
    onLogoutClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "로그아웃",
            style = TextStyle(
                fontFamily = MaterialTheme.typography.titleSmall.fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            color = AppColors.Monotone.Gray700,
            modifier = Modifier
                .clickable(onClick = onLogoutClick)
                .padding(vertical = 8.dp)
        )
        Spacer(modifier = Modifier.width(20.dp))
        Text(
            text = "·",
            style = TextStyle(
                fontFamily = MaterialTheme.typography.titleSmall.fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            color = AppColors.Monotone.Gray700
        )
        Spacer(modifier = Modifier.width(20.dp))
        Text(
            text = "회원탈퇴",
            style = TextStyle(
                fontFamily = MaterialTheme.typography.titleSmall.fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            color = AppColors.Monotone.Gray700,
            modifier = Modifier
                .clickable(onClick = onWithdrawClick)
                .padding(vertical = 8.dp)
        )
    }
}

// ─────────────────────────────────────────
// Footer
// ─────────────────────────────────────────

@Composable
private fun AppFooter(modifier: Modifier = Modifier) {
    // Figma: 12sp Regular, #a5aaa5, 중앙 정렬, gap 10dp
    val footerColor = Color(0xFFA5AAA5)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "지금 나가 v1.0.0",
            style = MaterialTheme.typography.labelSmall,
            color = footerColor
        )
        Text(
            text = "made by JigmnNaga.team",
            style = MaterialTheme.typography.labelSmall,
            color = footerColor
        )
    }
}

// ─────────────────────────────────────────
// Preview
// ─────────────────────────────────────────

@Preview(showSystemUi = true, name = "기본 마이페이지 화면")
@Composable
private fun MypageScreenDefaultPreview() {
    JigmnnagaTheme {
        MypageScreen(
            state = MypageUiState.PreviewDefault,
            onBackClick = {},
            onEditProfileClick = {},
            onNotificationSettingsClick = {},
            onLocationSharingSettingsClick = {},
            onHelpClick = {},
            onTermsClick = {},
            onPrivacyClick = {}
        )
    }
}

@Preview(showSystemUi = true, name = "프로필 이미지 없는 화면")
@Composable
private fun MypageScreenNoProfileImagePreview() {
    JigmnnagaTheme {
        MypageScreen(
            state = MypageUiState.PreviewNoProfileImage,
            onBackClick = {},
            onEditProfileClick = {},
            onNotificationSettingsClick = {},
            onLocationSharingSettingsClick = {},
            onHelpClick = {},
            onTermsClick = {},
            onPrivacyClick = {}
        )
    }
}

@Preview(showSystemUi = true, name = "긴 닉네임 및 이메일")
@Composable
private fun MypageScreenLongNamePreview() {
    JigmnnagaTheme {
        MypageScreen(
            state = MypageUiState.PreviewLongName,
            onBackClick = {},
            onEditProfileClick = {},
            onNotificationSettingsClick = {},
            onLocationSharingSettingsClick = {},
            onHelpClick = {},
            onTermsClick = {},
            onPrivacyClick = {}
        )
    }
}

@Preview(showSystemUi = true, name = "집계 대상 약속 없음 (- 표시)")
@Composable
private fun MypageScreenNoStatsPreview() {
    JigmnnagaTheme {
        MypageScreen(
            state = MypageUiState.PreviewNoStats,
            onBackClick = {},
            onEditProfileClick = {},
            onNotificationSettingsClick = {},
            onLocationSharingSettingsClick = {},
            onHelpClick = {},
            onTermsClick = {},
            onPrivacyClick = {}
        )
    }
}

@Preview(showSystemUi = true, name = "모두 지각 (0.00% 표시)")
@Composable
private fun MypageScreenZeroRatePreview() {
    JigmnnagaTheme {
        MypageScreen(
            state = MypageUiState.PreviewZeroRate,
            onBackClick = {},
            onEditProfileClick = {},
            onNotificationSettingsClick = {},
            onLocationSharingSettingsClick = {},
            onHelpClick = {},
            onTermsClick = {},
            onPrivacyClick = {}
        )
    }
}

@Preview(showSystemUi = true, name = "통계 API 실패 (인라인 오류)")
@Composable
private fun MypageScreenStatsErrorPreview() {
    JigmnnagaTheme {
        MypageScreen(
            state = MypageUiState.PreviewStatsError,
            onBackClick = {},
            onEditProfileClick = {},
            onNotificationSettingsClick = {},
            onLocationSharingSettingsClick = {},
            onHelpClick = {},
            onTermsClick = {},
            onPrivacyClick = {}
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    name = "Figma 원본 프레임 크기 (412×892)"
)
@Composable
private fun MypageScreenFigmaSizePreview() {
    JigmnnagaTheme {
        MypageScreen(
            state = MypageUiState.PreviewDefault,
            onBackClick = {},
            onEditProfileClick = {},
            onNotificationSettingsClick = {},
            onLocationSharingSettingsClick = {},
            onHelpClick = {},
            onTermsClick = {},
            onPrivacyClick = {}
        )
    }
}
