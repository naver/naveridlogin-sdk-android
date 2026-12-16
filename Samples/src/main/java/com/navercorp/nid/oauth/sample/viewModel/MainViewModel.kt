package com.navercorp.nid.oauth.sample.viewModel

import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.oauth.domain.vo.IdToken
import com.navercorp.nid.oauth.domain.vo.LoginResult
import com.navercorp.nid.oauth.sample.SampleClient
import com.navercorp.nid.oauth.sample.data.datasource.AppSettings
import com.navercorp.nid.oauth.sample.data.datasource.OAuthDataSource
import com.navercorp.nid.oauth.sample.domain.exception.NidFailure
import com.navercorp.nid.oauth.sample.domain.type.ResultChannel
import com.navercorp.nid.oauth.sample.domain.type.SampleAction
import com.navercorp.nid.oauth.sample.domain.usecase.VerifyIdToken
import com.navercorp.nid.oauth.sample.domain.vo.ActionOutput
import com.navercorp.nid.oauth.sample.domain.vo.ActionRun
import com.navercorp.nid.oauth.sample.domain.vo.SampleSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 결과를 하나만 들고 있어 화면에 결과 블록이 둘 이상 뜨지 않음 */
data class MainUiState(
    val accessToken: String? = null,
    val expiresAt: Long = 0L,
    val tokenType: String? = null,
    val loginState: String = "",
    val idToken: IdToken? = null,
    val lastRun: ActionRun? = null,
    val runningAction: SampleAction? = null,
    val settings: SampleSettings = SampleSettings(),
) {
    val isLoggedIn: Boolean
        get() = !accessToken.isNullOrEmpty()

    fun outcomeOf(action: SampleAction): ActionRun? = lastRun?.takeIf { it.action == action }
}

/**
 * 액션을 실행하고 그 결과, 토큰 상태를 화면에 흘려보냄
 *
 * [Context]는 보관하지 않음 — SDK가 요구하는 시점에 호출부가 넘김
 */
class MainViewModel(
    private val oauth: OAuthDataSource = OAuthDataSource(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val verifyIdToken = VerifyIdToken()

    /** 설정 저장소는 SharedPreferences를 열어야 해서 [loadSettings]로 늦게 받음 */
    private var store: AppSettings? = null

    /**
     * launcher 콜백은 성공 여부만 줄 뿐 로그인이었는지 재동의였는지 알려주지 않음
     * 결과를 부른 행 아래에 그리려면 필요해서 띄우기 직전에 남겨 둠
     */
    private var pendingLauncherAction: SampleAction? = null

    /** 저장된 설정을 읽어 SDK에 밀어 넣음 */
    fun loadSettings(context: Context) {
        val restored = (store ?: AppSettings(context).also { store = it }).read()
        applyToSdk(restored)
        _uiState.update { it.copy(settings = restored) }
    }

    /** 고친 즉시 SDK에 반영하고 영속함 — 화면과 SDK 상태가 어긋나면 안 됨 */
    fun updateSettings(transform: (SampleSettings) -> SampleSettings) {
        val updated = transform(_uiState.value.settings)
        applyToSdk(updated)
        _uiState.update { it.copy(settings = updated) }
        store?.write(updated)
    }

    fun runAction(
        action: SampleAction,
        context: Context,
        launcher: ActivityResultLauncher<Intent>,
    ) {
        val usesLauncher = action.requiresAuthorization &&
            _uiState.value.settings.resultChannel == ResultChannel.LAUNCHER

        if (usesLauncher) {
            runOnLauncher(action, context, launcher)
        } else {
            runOnCallback(action, context)
        }
    }

    /**
     * @param loginResult SDK가 Intent extra로 회신한 결과 (id_token이 여기에만 실려 옴)
     */
    fun onLauncherResult(
        isSuccess: Boolean,
        loginResult: LoginResult?,
    ) {
        // SDK 로그인 버튼도 같은 launcher를 쓰며, 그 경로는 언제나 로그인임
        val action = pendingLauncherAction ?: SampleAction.LOGIN
        pendingLauncherAction = null
        oauth.endReauthentication()

        val output = if (isSuccess) {
            loginResult?.let(::rememberLogin) ?: ActionOutput.Text("성공")
        } else {
            ActionOutput.Failure(
                NidOAuth.getLastErrorCode().code,
                NidOAuth.getLastErrorDescription().orEmpty(),
            )
        }

        recordResult(action, output, startedAt = null)
    }

    /** SDK 로그인 버튼처럼 ViewModel 밖에서 끝난 로그인의 결과 */
    fun onLoginSuccess(result: LoginResult) {
        recordResult(SampleAction.LOGIN, rememberLogin(result), startedAt = null)
    }

    fun onLoginFailure(
        errorCode: String,
        errorDescription: String,
    ) {
        recordResult(SampleAction.LOGIN, ActionOutput.Failure(errorCode, errorDescription), startedAt = null)
    }

    fun loadStoredValues() {
        _uiState.update {
            it.copy(
                accessToken = oauth.accessToken,
                expiresAt = oauth.expiresAt,
                tokenType = oauth.tokenType,
                loginState = oauth.state.toString(),
            )
        }
    }

    private fun runOnCallback(
        action: SampleAction,
        context: Context,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(runningAction = action, lastRun = null) }
            val startedAt = System.currentTimeMillis()

            val output = try {
                callSdk(action, context)
            } catch (e: NidFailure) {
                ActionOutput.Failure(e.errorCode, e.errorDescription)
            } catch (e: Exception) {
                ActionOutput.Failure(e.javaClass.simpleName, e.message.orEmpty())
            }

            recordResult(action, output, startedAt)
        }
    }

    private fun runOnLauncher(
        action: SampleAction,
        context: Context,
        launcher: ActivityResultLauncher<Intent>,
    ) {
        pendingLauncherAction = action
        _uiState.update { it.copy(lastRun = null) }

        runCatching {
            val options = _uiState.value.settings.toLoginOptions()
            when (action) {
                SampleAction.REPROMPT -> oauth.repromptPermissions(context, launcher, options)
                SampleAction.REAUTHENTICATE -> oauth.reauthenticate(context, launcher, options)
                else -> oauth.requestLogin(context, launcher, options)
            }
        }.onFailure { throwable ->
            pendingLauncherAction = null
            recordResult(action, throwable.toOutput(), startedAt = null)
        }
    }

    private suspend fun callSdk(
        action: SampleAction,
        context: Context,
    ): ActionOutput {
        val settings = _uiState.value.settings
        val options = settings.toLoginOptions()

        return when (action) {
            SampleAction.LOGIN -> rememberLogin(oauth.requestLogin(context, options))

            SampleAction.REPROMPT -> rememberLogin(oauth.repromptPermissions(context, options))

            SampleAction.REAUTHENTICATE -> rememberLogin(oauth.reauthenticate(context, options))

            SampleAction.USER_PROFILE -> ActionOutput.Text(
                oauth.getUserProfile(oauth.accessToken.orEmpty()).toString(),
            )

            SampleAction.USER_PROFILE_MAP -> ActionOutput.Fields(
                oauth.getUserProfileMap(oauth.accessToken.orEmpty())
                    .profile
                    .map { it.key to it.value.toString() }
                    .sortedBy { it.first },
            )

            SampleAction.VERIFY_ID_TOKEN -> verify(options.nonce)

            SampleAction.LOGOUT -> {
                oauth.logout()
                forgetLogin()
                ActionOutput.Text("로그아웃 완료 — 저장된 토큰을 지웠다")
            }

            SampleAction.DISCONNECT -> {
                oauth.disconnect()
                forgetLogin()
                ActionOutput.Text("연동 끊기 완료")
            }
        }
    }

    private suspend fun verify(expectedNonce: String?): ActionOutput {
        val idToken = _uiState.value.idToken
            ?: return ActionOutput.Text("id_token 없음 — openid scope 로 로그인해야 받는다")

        val verification = verifyIdToken(idToken.rawValue, SampleClient.ID, expectedNonce)
        return ActionOutput.Fields(
            listOf("result" to if (verification.isValid) "OK" else "NG") +
                verification.checks.map { it.name to "${it.result.mark} ${it.value}" },
        )
    }

    /**
     * id_token은 SDK가 보관하지 않음
     * 검증하려면 마지막 결과를 들고 있어야 함
     */
    private fun rememberLogin(result: LoginResult): ActionOutput {
        _uiState.update { it.copy(idToken = result.idToken) }
        return result.toOutput()
    }

    private fun forgetLogin() = _uiState.update { it.copy(idToken = null) }

    private fun applyToSdk(settings: SampleSettings) {
        NidOAuth.behavior = settings.loginBehavior
    }

    private fun LoginResult.toOutput(): ActionOutput {
        val received = if (idToken == null) "없음 (openid scope 필요)" else "수신"
        return ActionOutput.Text("성공 — id_token $received")
    }

    private fun Throwable.toOutput(): ActionOutput {
        val failure = this as? NidFailure
        return ActionOutput.Failure(
            errorCode = failure?.errorCode ?: javaClass.simpleName,
            errorDescription = failure?.errorDescription ?: message.orEmpty(),
        )
    }

    private fun recordResult(
        action: SampleAction,
        output: ActionOutput,
        startedAt: Long?,
    ) {
        _uiState.update {
            it.copy(
                lastRun = ActionRun(
                    action = action,
                    output = output,
                    durationMillis = startedAt?.let { start -> System.currentTimeMillis() - start },
                ),
                runningAction = null,
            )
        }
        loadStoredValues()
    }
}
