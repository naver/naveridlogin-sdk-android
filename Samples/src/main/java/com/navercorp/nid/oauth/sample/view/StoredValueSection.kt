package com.navercorp.nid.oauth.sample.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.navercorp.nid.oauth.domain.vo.IdToken

@Composable
fun StoredValueSection(
    accessToken: String?,
    expiresAt: Long,
    tokenType: String?,
    loginState: String,
    idToken: IdToken?,
) {
    var isExpanded by remember { mutableStateOf(false) }

    SampleCard {
        val isExpandable = !accessToken.isNullOrEmpty() || idToken != null
        val rotation by animateFloatAsState(
            targetValue = if (isExpanded) 180f else 0f,
            label = "storedValueChevron",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = isExpandable) { isExpanded = !isExpanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "저장값", style = MaterialTheme.typography.titleSmall)

            if (isExpandable) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "접기" else "펼치기",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(rotation),
                )
            }
        }

        KeyValueRow(key = "accessToken", value = accessToken.summarize())
        KeyValueRow(key = "expiresAt", value = expiresAt.takeIf { it > 0 }?.toString().orDash())
        KeyValueRow(key = "tokenType", value = tokenType.orDash())
        KeyValueRow(key = "state", value = loginState.orDash())
        KeyValueRow(key = "id_token", value = idToken?.rawValue.summarize())

        AnimatedVisibility(visible = isExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!accessToken.isNullOrEmpty()) {
                    RawValue(label = "accessToken", value = accessToken)
                }
                if (idToken != null) {
                    RawValue(label = "id_token", value = idToken.rawValue)
                    IdTokenClaims(idToken)
                }
            }
        }
    }
}

@Composable
private fun RawValue(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
        )
    }
}

/** payload는 SDK가 이미 읽어 두므로 직접 디코딩하지 않음 */
@Composable
private fun IdTokenClaims(idToken: IdToken) {
    val claims = remember(idToken) { idToken.claims.entries.sortedBy { it.key } }
    if (claims.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = "claims", style = MaterialTheme.typography.labelMedium)
        claims.forEach { (key, value) ->
            KeyValueRow(key = key, value = value.toString())
        }
    }
}

private fun String?.orDash(): String = if (isNullOrEmpty()) "-" else this

private fun String?.summarize(): String = when {
    isNullOrEmpty() -> "-"
    length <= 20 -> this
    else -> "${take(8)}…${takeLast(8)} (${length}자)"
}
