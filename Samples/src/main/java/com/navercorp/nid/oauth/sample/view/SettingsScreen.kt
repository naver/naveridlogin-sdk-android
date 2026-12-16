package com.navercorp.nid.oauth.sample.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.oauth.domain.vo.LoginBehavior
import com.navercorp.nid.oauth.sample.SampleClient
import com.navercorp.nid.oauth.sample.domain.type.ResultChannel
import com.navercorp.nid.oauth.sample.domain.vo.SampleSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SampleSettings,
    packageName: String,
    onChange: ((SampleSettings) -> SampleSettings) -> Unit,
    onClose: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("설정") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "닫기")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionTitle("로그인 방식")
            SampleCard {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    LoginBehavior.entries.forEachIndexed { index, behavior ->
                        SegmentedButton(
                            selected = settings.loginBehavior == behavior,
                            onClick = { onChange { it.copy(loginBehavior = behavior) } },
                            shape = SegmentedButtonDefaults.itemShape(index, LoginBehavior.entries.size),
                        ) {
                            SegmentLabel(behavior.label)
                        }
                    }
                }
                Hint("인가 화면을 어디에 띄울지 고름")
            }

            SectionTitle("결과 수신")
            SampleCard {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ResultChannel.entries.forEachIndexed { index, channel ->
                        SegmentedButton(
                            selected = settings.resultChannel == channel,
                            onClick = { onChange { it.copy(resultChannel = channel) } },
                            shape = SegmentedButtonDefaults.itemShape(index, ResultChannel.entries.size),
                        ) {
                            SegmentLabel(channel.label)
                        }
                    }
                }
                Hint("어느 쪽이든 같은 결과가 와야 함. 재인증은 콜백만 지원")
            }

            SectionTitle("scope")
            SampleCard {
                SwitchRow("profile", settings.includesProfileScope) { on ->
                    onChange { it.copy(includesProfileScope = on) }
                }
                SwitchRow("openid", settings.includesOpenIdScope) { on ->
                    onChange { it.copy(includesOpenIdScope = on) }
                }
                MonospaceField(
                    value = settings.customScope,
                    placeholder = "직접 입력 (쉼표로 구분)",
                ) { text -> onChange { it.copy(customScope = text) } }
                Hint("openid 를 켜야 id_token 을 받음")
            }

            SectionTitle("nonce")
            SampleCard {
                MonospaceField(value = settings.nonce, placeholder = "비우면 SDK 가 생성") { text ->
                    onChange { it.copy(nonce = text) }
                }
                Hint("id_token 의 nonce 와 대조할 값")
            }

            SectionTitle("동작")
            SampleCard {
                SwitchRow("API 경로 표시", settings.showsApiPath) { on ->
                    onChange { it.copy(showsApiPath = on) }
                }
            }

            SectionTitle("클라이언트")
            SampleCard {
                KeyValueRow(key = "Client ID", value = SampleClient.ID)
                KeyValueRow(key = "앱 이름", value = SampleClient.NAME)
            }

            SectionTitle("정보")
            SampleCard {
                KeyValueRow(key = "SDK 버전", value = NidOAuth.getVersion())
                KeyValueRow(key = "패키지명", value = packageName)
            }
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MonospaceField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(text = placeholder, style = MaterialTheme.typography.bodySmall) },
        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        singleLine = true,
    )
}

@Composable
private fun SegmentLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private val LoginBehavior.label: String
    get() = when (this) {
        LoginBehavior.DEFAULT -> "기본"
        LoginBehavior.NAVERAPP -> "네이버앱"
        LoginBehavior.CUSTOMTABS -> "커스텀탭"
    }
