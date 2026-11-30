package com.jigmnnaga.presentation.mypage.help

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.jigmnnaga.R
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** 도움말 및 문의 화면 네비게이션 목적지 타입. */
@Serializable
data object HelpSupportRoute

/**
 * 도움말 및 문의 화면 Route Composable.
 *
 * 문의하기 버튼 클릭 시 [R.string.help_support_inquiry_url]에 정의된 Google Forms URL을
 * 외부 브라우저로 열어준다. 브라우저를 실행할 수 없는 경우 Snackbar로 안내한다.
 */
@Composable
fun HelpSupportRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val faqCount = 4
    var expandedStates by remember { mutableStateOf(List(faqCount) { false }) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        HelpSupportScreen(
            expandedStates = expandedStates,
            onBackClick = onBackClick,
            onItemToggle = { index ->
                expandedStates = expandedStates.toMutableList().also { it[index] = !it[index] }
            },
            onInquiryClick = {
                val url = context.getString(R.string.help_support_inquiry_url)
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                try {
                    context.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.help_support_inquiry_open_failed)
                        )
                    }
                } catch (e: SecurityException) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.help_support_inquiry_open_failed)
                        )
                    }
                }
            }
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
