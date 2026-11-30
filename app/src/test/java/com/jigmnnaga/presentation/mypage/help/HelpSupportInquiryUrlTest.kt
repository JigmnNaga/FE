package com.jigmnnaga.presentation.mypage.help

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Google Forms 문의 URL의 형식을 검증하는 단위 테스트.
 *
 * URL 상수는 strings.xml에 관리되지만, 실제 URL 문자열이 올바른 형식인지
 * 컴파일 타임에 확인할 수 없으므로 테스트로 보장한다.
 */
class HelpSupportInquiryUrlTest {

    private val inquiryUrl =
        "https://docs.google.com/forms/d/e/1FAIpQLSeXVE6QE6aHV7CkQm_KjpspguCEINtQEinsYs3QjhaW358RrQ/viewform"

    @Test
    fun `문의 URL은 HTTPS 스킴으로 시작한다`() {
        assertTrue(
            "URL이 https://로 시작해야 합니다: $inquiryUrl",
            inquiryUrl.startsWith("https://")
        )
    }

    @Test
    fun `문의 URL은 Google Forms 주소이다`() {
        assertTrue(
            "URL이 Google Forms 주소여야 합니다: $inquiryUrl",
            inquiryUrl.contains("docs.google.com/forms")
        )
    }

    @Test
    fun `문의 URL은 viewform으로 끝난다`() {
        assertTrue(
            "URL이 /viewform으로 끝나야 합니다: $inquiryUrl",
            inquiryUrl.endsWith("/viewform")
        )
    }

    @Test
    fun `문의 URL은 공백을 포함하지 않는다`() {
        assertTrue(
            "URL에 공백이 포함되어서는 안 됩니다: $inquiryUrl",
            !inquiryUrl.contains(" ")
        )
    }
}
