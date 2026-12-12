package com.jigmnnaga.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jigmnnaga.R

/** Typography metrics provided in PR #16 review (Figma comparison). */
internal val BrandSans = FontFamily(
    Font(R.font.noto_sans_kr_regular, weight = FontWeight.Normal),
    Font(R.font.noto_sans_kr_semibold, weight = FontWeight.SemiBold),
    Font(R.font.noto_sans_kr_bold, weight = FontWeight.Bold)
)

/** Figma에서 따로 정하지 않은 스타일은 Material 기본 크기를 쓰되, 글꼴만 BrandSans로 맞춘다. */
private val MaterialDefaults = Typography()

val Typography = Typography(
    displayLarge = MaterialDefaults.displayLarge.copy(fontFamily = BrandSans),
    displayMedium = MaterialDefaults.displayMedium.copy(fontFamily = BrandSans),
    displaySmall = MaterialDefaults.displaySmall.copy(fontFamily = BrandSans),
    headlineLarge = MaterialDefaults.headlineLarge.copy(fontFamily = BrandSans),
    headlineMedium = MaterialDefaults.headlineMedium.copy(fontFamily = BrandSans),
    headlineSmall = MaterialDefaults.headlineSmall.copy(fontFamily = BrandSans),
    titleLarge = MaterialDefaults.titleLarge.copy(fontFamily = BrandSans),
    bodyLarge = TextStyle(
        fontFamily = BrandSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BrandSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BrandSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = BrandSans,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = BrandSans,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BrandSans,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BrandSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BrandSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    )
)
