package com.navercorp.nid.oauth.sample

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.oauth.domain.vo.LoginResult
import com.navercorp.nid.oauth.ext.toLoginResult
import com.navercorp.nid.oauth.sample.domain.type.ResultChannel
import com.navercorp.nid.oauth.sample.domain.vo.SampleSettings
import com.navercorp.nid.oauth.sample.view.MainScreen
import com.navercorp.nid.oauth.sample.view.SampleTheme
import com.navercorp.nid.oauth.sample.view.SettingsScreen
import com.navercorp.nid.oauth.sample.viewModel.MainViewModel
import com.navercorp.nid.oauth.util.NidLoginCallback
import com.navercorp.nid.oauth.view.NidLoginButton

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    /** ActivityResultLauncher는 Activity 생명주기에 묶임 */
    private val launcher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            viewModel.onLauncherResult(
                isSuccess = result.resultCode == RESULT_OK,
                loginResult = result.data.toLoginResult(),
            )
        }

    private val loginCallback =
        object : NidLoginCallback {
            override fun onSuccess(result: LoginResult) = viewModel.onLoginSuccess(result)

            override fun onFailure(
                errorCode: String,
                errorDesc: String,
            ) = viewModel.onLoginFailure(errorCode, errorDesc)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        NidOAuth.apply {
            // initialize()가 심는 로그 prefix를 살리려면 로그를 먼저 켜야 함
            setLogEnabled(true)
            initialize(this@MainActivity, SampleClient.ID, SampleClient.NAME)
            isShowMarketLink = true
            isShowBottomTab = true
        }
        viewModel.loadSettings(this)

        setContent {
            SampleTheme {
                val state by viewModel.uiState.collectAsState()
                var isShowingSettings by rememberSaveable { mutableStateOf(false) }

                // 설정은 별도 목적지가 아니라 상태 전환이라 뒤로가기를 직접 받아야 함
                BackHandler(enabled = isShowingSettings) { isShowingSettings = false }

                if (isShowingSettings) {
                    SettingsScreen(
                        settings = state.settings,
                        packageName = packageName,
                        onChange = viewModel::updateSettings,
                        onClose = { isShowingSettings = false },
                    )
                } else {
                    MainScreen(
                        state = state,
                        onAction = { action -> viewModel.runAction(action, this, launcher) },
                        onBindLoginButton = { button -> bindLoginButton(button, state.settings) },
                        onOpenSettings = { isShowingSettings = true },
                    )
                }
            }
        }
    }

    /** 초기화가 끝나기 전에는 저장값이 비어 보임 */
    override fun onResume() {
        super.onResume()
        viewModel.loadStoredValues()
    }

    /** 버튼은 자체 scope를 들고 있어 넘기지 않으면 profile로 고정됨 */
    private fun bindLoginButton(
        button: NidLoginButton,
        settings: SampleSettings,
    ) {
        val scopes = settings.toLoginOptions().scopes
        when (settings.resultChannel) {
            ResultChannel.CALLBACK -> button.setOAuthLogin(loginCallback, scopes)
            ResultChannel.LAUNCHER -> button.setOAuthLogin(launcher, scopes)
        }
    }
}
