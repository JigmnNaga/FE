package com.jigmnnaga.core.designsystem.component

import androidx.compose.ui.graphics.Color
import com.jigmnnaga.core.designsystem.theme.AppColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileAvatarTest {

    @Test
    fun `서버 색상 이름 7종을 색으로 바꾼다`() {
        assertEquals(Color(0xFF566149), profileColorOf("OLIVE"))
        assertEquals(Color(0xFFAEB9A3), profileColorOf("SAGE"))
        assertEquals(Color(0xFFDCE8B7), profileColorOf("LIME"))
        assertEquals(Color(0xFFF0DFA9), profileColorOf("YELLOW"))
        assertEquals(Color(0xFFF2CEB9), profileColorOf("PEACH"))
        assertEquals(Color(0xFFD8B4C0), profileColorOf("MAUVE"))
        assertEquals(Color(0xFFB8B5E4), profileColorOf("LAVENDER"))
    }

    @Test
    fun `대소문자와 공백은 무시하고 모르는 이름은 null이다`() {
        assertEquals(Color(0xFFAEB9A3), profileColorOf(" sage "))
        assertNull(profileColorOf("NEON"))
        assertNull(profileColorOf(null))
        assertNull(profileColorOf(""))
    }

    @Test
    fun `이니셜은 이름의 첫 글자이고 비어 있으면 빈 문자열이다`() {
        assertEquals("태", profileInitialOf("태희"))
        assertEquals("A", profileInitialOf(" Alice"))
        assertEquals("", profileInitialOf(null))
        assertEquals("", profileInitialOf("  "))
    }

    @Test
    fun `배경색은 나간 멤버면 회색 색상이 있으면 그 색 없으면 기본색이다`() {
        assertEquals(AppColors.Monotone.Gray300, profileBackgroundOf("OLIVE", isMe = true, inactive = true))
        assertEquals(Color(0xFFF2CEB9), profileBackgroundOf("PEACH"))
        assertEquals(AppColors.MainGreen.Green700, profileBackgroundOf(null, isMe = true))
        assertEquals(AppColors.MainGreen.Green400, profileBackgroundOf("NEON"))
    }

    @Test
    fun `밝은 배경에는 어두운 글자 어두운 배경에는 밝은 글자를 쓴다`() {
        assertEquals(AppColors.MainGreen.Green900, profileInitialColorOf(Color(0xFFDCE8B7)))
        assertEquals(AppColors.MainGreen.Green200, profileInitialColorOf(Color(0xFF566149)))
    }

    @Test
    fun `사진 주소가 있으면 사진을 그린다`() {
        assertTrue(shouldShowProfileImage("https://example.com/profile.jpg"))
    }

    @Test
    fun `사진 주소가 없거나 비어 있으면 사진을 그리지 않는다`() {
        assertFalse(shouldShowProfileImage(null))
        assertFalse(shouldShowProfileImage(""))
        assertFalse(shouldShowProfileImage("   "))
    }
}
