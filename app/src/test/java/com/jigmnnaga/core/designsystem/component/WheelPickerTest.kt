package com.jigmnnaga.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WheelPickerTest {

    @Test
    fun `시작 번호는 값 개수의 배수라서 번호를 개수로 나눈 나머지가 값 순서와 맞는다`() {
        listOf(1, 12, 24, 60).forEach { size ->
            assertEquals(0, wheelStartIndex(size) % size)
            assertTrue(wheelStartIndex(size) > 0)
        }
    }

    @Test
    fun `이미 가운데에 있는 값은 그대로 둔다`() {
        assertEquals(1_200, wheelNearestIndex(currentIndex = 1_200, targetValueIndex = 0, size = 12))
    }

    @Test
    fun `가까운 값은 아래로 한 칸씩 가서 찾는다`() {
        // 분 휠(00 05 10 ... 55)에서 00 → 15 는 세 칸 아래
        assertEquals(1_203, wheelNearestIndex(currentIndex = 1_200, targetValueIndex = 3, size = 12))
    }

    @Test
    fun `끝에서 처음으로 이어지는 값은 돌아서 가까운 쪽으로 간다`() {
        // 55(마지막 값)에서 00(첫 값)으로는 한 칸 아래, 00에서 55로는 한 칸 위
        assertEquals(1_199 + 1, wheelNearestIndex(currentIndex = 1_199, targetValueIndex = 0, size = 12))
        assertEquals(1_200 - 1, wheelNearestIndex(currentIndex = 1_200, targetValueIndex = 11, size = 12))
    }

    @Test
    fun `반대편 값은 위나 아래 어느 쪽이든 절반 거리다`() {
        val target = wheelNearestIndex(currentIndex = 1_200, targetValueIndex = 6, size = 12)
        assertEquals(6, target - 1_200)
        assertEquals(6, wheelNearestIndex(currentIndex = 1_200, targetValueIndex = 6, size = 12) % 12)
    }

    @Test
    fun `찾은 번호는 항상 목표 값 순서와 맞는다`() {
        val size = 24
        for (current in 2_400..2_423) {
            for (valueIndex in 0 until size) {
                val index = wheelNearestIndex(current, valueIndex, size)
                assertEquals(valueIndex, index % size)
                assertTrue(kotlin.math.abs(index - current) <= size / 2)
            }
        }
    }

    @Test
    fun `가운데는 선명하고 멀어질수록 흐리고 작아진다`() {
        assertEquals(1f, wheelAlpha(0f), 0f)
        assertEquals(1f, wheelScale(0f), 0f)
        assertTrue(wheelAlpha(1f) < wheelAlpha(0f))
        assertTrue(wheelAlpha(2f) < wheelAlpha(1f))
        assertTrue(wheelScale(2f) < wheelScale(1f))
    }

    @Test
    fun `아주 멀어도 완전히 사라지거나 너무 작아지지 않는다`() {
        assertTrue(wheelAlpha(100f) >= 0.15f)
        assertTrue(wheelScale(100f) >= 0.7f)
    }
}
