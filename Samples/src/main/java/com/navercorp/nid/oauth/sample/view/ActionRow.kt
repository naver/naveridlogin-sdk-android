package com.navercorp.nid.oauth.sample.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.navercorp.nid.oauth.sample.domain.type.SampleAction
import com.navercorp.nid.oauth.sample.domain.vo.ActionRun

@Composable
fun ActionRow(
    action: SampleAction,
    run: ActionRun?,
    showsApiPath: Boolean,
    isRunning: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    SampleCard {
        Button(
            onClick = onClick,
            enabled = isEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = if (action.isDestructive) {
                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            } else {
                ButtonDefaults.buttonColors()
            },
        ) {
            if (isRunning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(text = action.title, style = MaterialTheme.typography.titleSmall)
            }
        }

        if (showsApiPath) {
            TraceText(action.trace)
        }

        if (run != null) {
            OutcomeView(run)
        }
    }
}
