package com.jigmnnaga.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.jigmnnaga.core.designsystem.theme.AppDimens
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlin.math.abs

private val WheelItemHeight = 32.dp

/** 한 번에 보이는 줄 수. 가운데 줄이 선택값이다. */
private const val WheelVisibleRows = 5

/** 맨 위 줄에서 가운데 줄까지의 거리(줄 수). */
private const val WheelCenterOffset = WheelVisibleRows / 2

/** 끝없이 돌아가는 것처럼 보이게 하려고 값 목록을 이 개수만큼 이어 붙여서 보여 준다. */
private const val WheelItemCount = Int.MAX_VALUE

/**
 * 끝없이 돌아가는 숫자 휠(시·분 선택용).
 *
 * - 마지막 값 다음에 첫 값이 이어진다(예: 분은 55 다음에 00).
 * - 손을 떼면 가운데 줄에 맞춰 멈추고, 멈춘 가운데 값이 [onSelect]로 전달된다. 값을 눌러도 그 값이 가운데로 와서 선택된다.
 * - 가운데에서 멀어질수록 숫자가 작고 흐려진다.
 * - [selected]가 바깥에서 바뀌면 가까운 쪽으로 돌아서 그 값을 가운데에 맞춘다.
 *
 * @param values 보여 줄 값 목록. 비어 있으면 안 된다.
 * @param itemTagPrefix 값이 보이는 줄에 붙일 테스트 태그 앞부분. "앞부분-00" 꼴이 된다. 화면에 보이는 줄에만 태그가 있다.
 */
@Composable
fun WheelPicker(
    values: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemTagPrefix: String? = null
) {
    require(values.isNotEmpty()) { "휠에 보여 줄 값이 없습니다." }
    val size = values.size
    val itemHeightPx = with(LocalDensity.current) { WheelItemHeight.toPx() }
    val startCenter = wheelStartIndex(size) + values.indexOf(selected).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startCenter - WheelCenterOffset)
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // 손을 떼서 멈추면 가운데 값을 선택한다.
    LaunchedEffect(listState, values) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                val value = values[listState.wheelCenterIndex(itemHeightPx) % size]
                if (value != currentSelected) currentOnSelect(value)
            }
    }
    // 바깥에서 선택값이 바뀌면(값을 눌렀을 때 포함) 가까운 쪽으로 돌려 가운데에 맞춘다.
    LaunchedEffect(selected, values) {
        val target = values.indexOf(selected)
        if (target < 0 || listState.isScrollInProgress) return@LaunchedEffect
        val center = listState.wheelCenterIndex(itemHeightPx)
        if (center % size != target) {
            listState.animateScrollToItem(wheelNearestIndex(center, target, size) - WheelCenterOffset)
        }
    }

    Box(
        modifier = modifier.height(WheelItemHeight * WheelVisibleRows),
        contentAlignment = Alignment.Center
    ) {
        // 가운데 줄 표시
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(WheelItemHeight)
                .clip(RoundedCornerShape(AppDimens.Spacing8))
                .background(AppColors.MainGreen.Green200)
        )
        LazyColumn(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState),
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(count = WheelItemCount) { index ->
                val value = values[index % size]
                val label = "%02d".format(value)
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WheelItemHeight)
                        .graphicsLayer {
                            // 가운데에서 멀수록 작고 흐리게. 스크롤 중에도 다시 그리기만 한다.
                            val info = listState.layoutInfo
                            val item = info.visibleItemsInfo.firstOrNull { it.index == index }
                            if (item != null) {
                                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                                val distance = abs(item.offset + item.size / 2f - viewportCenter) / item.size
                                alpha = wheelAlpha(distance)
                                scaleX = wheelScale(distance)
                                scaleY = wheelScale(distance)
                            }
                        }
                        .clickable { onSelect(value) }
                        .then(if (itemTagPrefix != null) Modifier.testTag("$itemTagPrefix-$label") else Modifier)
                        .semantics {
                            this.selected = isSelected
                            contentDescription = label
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelected) AppColors.MainGreen.Green900 else AppColors.Monotone.Gray600
                    )
                }
            }
        }
    }
}

/** 지금 가운데 줄에 있는 항목의 번호. 맞춰 멈추기 전이면 가까운 쪽 줄로 본다. */
private fun LazyListState.wheelCenterIndex(itemHeightPx: Float): Int {
    val extra = if (firstVisibleItemScrollOffset > itemHeightPx / 2f) 1 else 0
    return firstVisibleItemIndex + extra + WheelCenterOffset
}

/** 처음 보여 줄 때 쓰는 시작 번호. 값 개수의 배수라서 `번호 % 개수`가 값 목록의 순서와 맞는다. */
internal fun wheelStartIndex(size: Int): Int = (WheelItemCount / 2) / size * size

/**
 * 지금 가운데 번호([currentIndex])에서 [targetValueIndex]번째 값까지 가장 가깝게 가는 번호.
 * 위로 가든 아래로 가든 가까운 쪽을 고른다(같은 거리면 아래쪽).
 */
internal fun wheelNearestIndex(currentIndex: Int, targetValueIndex: Int, size: Int): Int {
    var delta = Math.floorMod(targetValueIndex - currentIndex % size, size)
    if (delta > size / 2) delta -= size
    return currentIndex + delta
}

/** 가운데에서 [distance]줄 떨어진 줄의 투명도. */
internal fun wheelAlpha(distance: Float): Float = (1f - distance * 0.36f).coerceIn(0.15f, 1f)

/** 가운데에서 [distance]줄 떨어진 줄의 크기 비율. */
internal fun wheelScale(distance: Float): Float = (1f - distance * 0.1f).coerceIn(0.7f, 1f)
