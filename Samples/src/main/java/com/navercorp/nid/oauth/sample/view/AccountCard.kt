package com.navercorp.nid.oauth.sample.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.navercorp.nid.oauth.sample.domain.vo.ActionRun
import com.navercorp.nid.oauth.view.NidLoginButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountCard(
    isLoggedIn: Boolean,
    expiresAt: Long,
    loginRun: ActionRun?,
    onBindLoginButton: (NidLoginButton) -> Unit,
) {
    SampleCard {
        Text(
            text = if (isLoggedIn) "로그인됨" else "로그인하지 않음",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = expiryText(isLoggedIn, expiresAt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AndroidView(
            factory = ::NidLoginButton,
            update = onBindLoginButton,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        )

        if (loginRun != null) {
            OutcomeView(loginRun)
        }
    }
}

private fun expiryText(
    isLoggedIn: Boolean,
    expiresAt: Long,
): String = when {
    !isLoggedIn -> "토큰 없음"
    expiresAt <= 0L -> "만료 시각 없음"
    else -> {
        // SDK는 초 단위 epoch를 돌려줌
        val expiresAtMillis = expiresAt * 1000
        val at = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(expiresAtMillis))
        if (expiresAtMillis <= System.currentTimeMillis()) "만료됨 · $at" else "만료 $at"
    }
}
