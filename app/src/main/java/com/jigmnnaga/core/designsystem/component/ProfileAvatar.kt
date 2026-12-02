package com.jigmnnaga.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.request.ImageRequest
import coil3.request.crossfade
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

/** 이름의 첫 글자. 이름이 비어 있으면 빈 문자열. */
fun profileInitialOf(name: String?): String = name?.trim()?.firstOrNull()?.toString().orEmpty()

/**
 * 아바타 배경색. 나간 멤버처럼 [inactive]이면 회색, 색상 이름을 알면 그 색,
 * 모르면 내 아바타는 진한 올리브, 다른 사람은 기본 초록으로 둔다.
 */
fun profileBackgroundOf(profileColor: String?, isMe: Boolean = false, inactive: Boolean = false): Color = when {
    inactive -> AppColors.Monotone.Gray300
    else -> profileColorOf(profileColor)
        ?: if (isMe) AppColors.MainGreen.Green700 else AppColors.MainGreen.Green400
}

/** 밝은 배경에서는 어두운 글자, 어두운 배경에서는 밝은 글자를 쓴다. */
fun profileInitialColorOf(background: Color): Color =
    if (background.luminance() > 0.6f) AppColors.MainGreen.Green900 else AppColors.MainGreen.Green200

/**
 * 참여자 프로필 원형 아바타. 사진이 있으면 사진, 없거나 불러오지 못하면 이름 첫 글자를 사용자 색 위에 보여 준다.
 * 약속방·투표·일정 현황·채팅에서 같은 모양으로 쓴다.
 */
@Composable
fun ProfileAvatar(
    name: String?,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    profileColor: String? = null,
    profileImageUrl: String? = null,
    isMe: Boolean = false,
    inactive: Boolean = false
) {
    val background = profileBackgroundOf(profileColor, isMe, inactive)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val initial: @Composable () -> Unit = {
            Text(
                text = profileInitialOf(name),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (size.value * 0.42f).sp
                ),
                color = profileInitialColorOf(background),
                maxLines = 1
            )
        }
        if (!inactive && !profileImageUrl.isNullOrBlank()) {
            val context = LocalPlatformContext.current
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context).data(profileImageUrl).crossfade(true).build(),
                contentDescription = null,
                modifier = Modifier.size(size),
                loading = { initial() },
                error = { initial() },
                success = { SubcomposeAsyncImageContent(contentScale = ContentScale.Crop) }
            )
        } else {
            initial()
        }
    }
}
