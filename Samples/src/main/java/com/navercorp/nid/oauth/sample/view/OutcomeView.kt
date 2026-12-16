package com.navercorp.nid.oauth.sample.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.navercorp.nid.oauth.sample.domain.vo.ActionOutput
import com.navercorp.nid.oauth.sample.domain.vo.ActionRun

@Composable
fun OutcomeView(run: ActionRun) {
    val accent = if (run.isFailure) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HorizontalDivider()

        Text(
            text = header(run),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = accent,
        )

        when (val output = run.output) {
            is ActionOutput.Text -> Text(
                text = output.value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )

            is ActionOutput.Fields -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                output.fields.forEach { (key, value) ->
                    KeyValueRow(key = key, value = value)
                }
            }

            is ActionOutput.Failure -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = output.errorCode,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = accent,
                )
                Text(
                    text = output.errorDescription,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }
        }
    }
}

private fun header(run: ActionRun): String {
    val mark = if (run.isFailure) "실패" else "성공"
    return run.durationMillis?.let { "$mark · ${it}ms" } ?: mark
}
