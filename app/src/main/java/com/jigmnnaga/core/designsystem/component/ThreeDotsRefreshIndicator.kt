package com.jigmnnaga.core.designsystem.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.jigmnnaga.core.designsystem.theme.AppColors
import kotlin.math.roundToInt

/**
 * Pull-to-refresh 커스텀 3-dot 인디케이터.
 *
 * - **당기는 중**: [PullToRefreshState.distanceFraction]에 비례해 3개의 점이 나타난다.
 * - **새로고침 중**: 가운데 점이 위아래로 반복 애니메이션된다.
 * - **기본/완료**: 점이 표시되지 않는다.
 *
 * Figma 미명세 애니메이션 스펙 (임의 결정):
 * - 가운데 점 이동 거리: 6dp (위로)
 * - 1 사이클: 300ms(위로) + 300ms(아래로) = 600ms
 * - Easing: [FastOutSlowInEasing]
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreeDotsRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier
) {
    val showDots = isRefreshing || state.distanceFraction > 0f
    if (!showDots) return

    // 당기는 중: distanceFraction에 비례한 불투명도 / 새로고침 중: 완전 불투명
    val dotAlpha = if (isRefreshing) 1f else state.distanceFraction.coerceIn(0f, 1f)
    val dotColor = AppColors.MainGreen.Green700

    // 가운데 점 위아래 애니메이션 (새로고침 중에만 동작)
    var middleOffsetDp by remember { mutableStateOf(0f) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            while (true) {
                animate(
                    initialValue = 0f,
                    targetValue = -6f,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                ) { value, _ -> middleOffsetDp = value }
                animate(
                    initialValue = -6f,
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                ) { value, _ -> middleOffsetDp = value }
            }
        } else {
            middleOffsetDp = 0f
        }
    }

    Box(
        modifier = modifier.size(width = 46.dp, height = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor.copy(alpha = dotAlpha), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .offset(y = middleOffsetDp.dp)
                    .background(dotColor.copy(alpha = dotAlpha), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor.copy(alpha = dotAlpha), CircleShape)
            )
        }
    }
}

/**
 * Pull-to-refresh 중 콘텐츠를 아래로 밀어 인디케이터 공간을 확보하는 Modifier.
 *
 * [state.distanceFraction] 0→1 에 비례해 최대 [maxOffsetDp]만큼 아래로 이동한다.
 * layout phase에서 읽으므로 recomposition 없이 부드럽게 처리된다.
 * PullToRefreshBox에 `.clipToBounds()`를 함께 적용해 화면 밖 오버플로우를 막아야 한다.
 */
@OptIn(ExperimentalMaterial3Api::class)
fun Modifier.pullRefreshContentOffset(
    state: PullToRefreshState,
    maxOffsetDp: Dp = 24.dp
): Modifier = this.offset {
    val px = (state.distanceFraction.coerceIn(0f, 1f) * maxOffsetDp.toPx()).roundToInt()
    IntOffset(0, px)
}
