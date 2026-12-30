package com.jigmnnaga.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors

private val ProfileColorOlive = Color(0xFF566149)

/** 서버가 내려주는 프로필 색상 이름(OLIVE, SAGE, LIME, YELLOW, PEACH, MAUVE, LAVENDER)을 색으로 바꾼다. 모르는 값이면 null. */
fun profileColorOf(name: String?): Color? = when (name?.trim()?.uppercase()) {
    "OLIVE" -> ProfileColorOlive
    "SAGE" -> Color(0xFFAEB9A3)
    "LIME" -> Color(0xFFDCE8B7)
    "YELLOW" -> Color(0xFFF0DFA9)
    "PEACH" -> Color(0xFFF2CEB9)
    "MAUVE" -> Color(0xFFD8B4C0)
    "LAVENDER" -> Color(0xFFB8B5E4)
    else -> null
}

/**
 * 프로필 색상 인덱스(0~6)를 색으로 바꾼다. 범위 초과 시 null.
 * 순서: OLIVE, SAGE, LIME, YELLOW, PEACH, MAUVE, LAVENDER
 */
fun profileColorByIndex(index: Int): Color? = when (index) {
    0 -> ProfileColorOlive
    1 -> Color(0xFFAEB9A3) // SAGE
    2 -> Color(0xFFDCE8B7) // LIME
    3 -> Color(0xFFF0DFA9) // YELLOW
    4 -> Color(0xFFF2CEB9) // PEACH
    5 -> Color(0xFFD8B4C0) // MAUVE
    6 -> Color(0xFFB8B5E4) // LAVENDER
    else -> null
}

/** 이름의 첫 글자. 이름이 비어 있으면 빈 문자열. */
fun profileInitialOf(name: String?): String = name?.trim()?.firstOrNull()?.toString().orEmpty()

/**
 * 아바타 배경색 — 색상 이름 버전. 나간 멤버처럼 [inactive]이면 회색, 색상 이름을 알면 그 색,
 * 모르면 내 아바타는 진한 올리브, 다른 사람은 기본 초록으로 둔다.
 */
fun profileBackgroundOf(profileColor: String?, isMe: Boolean = false, inactive: Boolean = false): Color = when {
    inactive -> AppColors.Monotone.Gray300
    else -> profileColorOf(profileColor)
        ?: if (isMe) AppColors.MainGreen.Green700 else AppColors.MainGreen.Green400
}

/**
 * 아바타 배경색 — 색상 인덱스 버전. 나간 멤버처럼 [inactive]이면 회색, 인덱스에 맞는 색,
 * 모르면 내 아바타는 진한 올리브, 다른 사람은 기본 초록으로 둔다.
 */
fun profileBackgroundOf(profileColorIndex: Int, isMe: Boolean = false, inactive: Boolean = false): Color = when {
    inactive -> AppColors.Monotone.Gray300
    else -> profileColorByIndex(profileColorIndex)
        ?: if (isMe) AppColors.MainGreen.Green700 else AppColors.MainGreen.Green400
}

/**
 * 프로필 사진을 그릴지 정한다. 사진 주소가 있으면 아직 응답하지 않은 멤버처럼 [ProfileAvatar]의 inactive 상태여도
 * 사진을 그대로 보여 주고, 주소가 없거나 비어 있으면 기본 아이콘을 쓴다.
 */
fun shouldShowProfileImage(profileImageUrl: String?): Boolean = !profileImageUrl.isNullOrBlank()

/** 밝은 배경에서는 어두운 아이콘, 어두운 배경에서는 밝은 아이콘을 쓴다. */
fun profileInitialColorOf(background: Color): Color =
    if (background.luminance() > 0.6f) AppColors.MainGreen.Green900 else AppColors.MainGreen.Green200

/**
 * 참여자 프로필 원형 아바타. 사진이 있으면 사진, 없거나 불러오지 못하면 사람 아이콘을 사용자 색 위에 보여 준다.
 * 약속방·투표·일정 현황·채팅에서 같은 모양으로 쓴다.
 *
 * 색상은 [profileColor](색상 이름) 또는 [profileColorIndex](0~6 인덱스) 중 하나로 지정한다.
 * 둘 다 지정하면 [profileColor]가 우선한다.
 * [borderWidth] > 0 이면 [borderColor] 색상의 원형 테두리를 그린다.
 */
@Composable
fun ProfileAvatar(
    name: String?,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    profileColor: String? = null,
    profileColorIndex: Int? = null,
    profileImageUrl: String? = null,
    isMe: Boolean = false,
    inactive: Boolean = false,
    borderWidth: Dp = 0.dp,
    borderColor: Color = Color.Transparent
) {
    val background = when {
        inactive -> AppColors.Monotone.Gray300
        else -> profileColorOf(profileColor)
            ?: profileColorIndex?.let { profileColorByIndex(it) }
            ?: if (isMe) AppColors.MainGreen.Green700 else AppColors.MainGreen.Green400
    }
    Box(
        modifier = modifier
            .size(size)
            .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(background, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val profileIcon: @Composable () -> Unit = {
            Icon(
                painter = painterResource(R.drawable.profile),
                contentDescription = null,
                tint = AppColors.MainGreen.Green200,
                modifier = Modifier.size(size)
            )
        }
        if (shouldShowProfileImage(profileImageUrl)) {
            val context = LocalPlatformContext.current
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context).data(profileImageUrl).crossfade(true).build(),
                contentDescription = null,
                modifier = Modifier.size(size),
                loading = { profileIcon() },
                error = { profileIcon() },
                success = { SubcomposeAsyncImageContent(contentScale = ContentScale.Crop) }
            )
        } else {
            profileIcon()
        }
    }
}
