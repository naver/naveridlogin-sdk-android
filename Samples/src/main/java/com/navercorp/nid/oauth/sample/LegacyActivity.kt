package com.navercorp.nid.oauth.sample

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.AdapterView.OnItemSelectedListener
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.navercorp.nid.NaverIdLoginSDK
import com.navercorp.nid.core.log.NidLog
import com.navercorp.nid.oauth.NidOAuthLogin
import com.navercorp.nid.oauth.domain.vo.LoginResult
import com.navercorp.nid.oauth.domain.vo.NidOAuthBehavior
import com.navercorp.nid.oauth.sample.databinding.ActivityLegacyBinding
import com.navercorp.nid.oauth.util.NidLoginCallback
import com.navercorp.nid.oauth.util.NidOAuthCallback
import com.navercorp.nid.profile.domain.vo.NidProfile
import com.navercorp.nid.profile.domain.vo.NidProfileMap
import com.navercorp.nid.profile.util.NidProfileCallback

class LegacyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLegacyBinding
    private lateinit var context: Context

    private var clientId = "jyvqXeaVOVmV"
    private var clientName = "네이버 아이디로 로그인"

    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        when (result.resultCode) {
            RESULT_OK -> {
                // 성공
                updateView()
            }
            RESULT_CANCELED -> {
                // 실패 or 에러
                val errorCode = NaverIdLoginSDK.getLastErrorCode().code
                val errorDescription = NaverIdLoginSDK.getLastErrorDescription()
                Toast.makeText(context, "errorCode:$errorCode, errorDesc:$errorDescription", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // View Binding
        binding = ActivityLegacyBinding.inflate(layoutInflater)
        binding.toolbar.title = title
        applyEdgeToEdge()
        setContentView(binding.root)

        init()
    }

    private fun applyEdgeToEdge() {
        // 화면 확장 36 미만 적용
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }

        val actionBarSize = getActionBarSize()

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            val systemBarInsets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            val imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime())

            val bottomPadding = if (windowInsets.isVisible(WindowInsetsCompat.Type.ime())) {
                maxOf(systemBarInsets.bottom, imeInsets.bottom)
            } else {
                systemBarInsets.bottom
            }

            binding.toolbar.updateLayoutParams {
                height = systemBarInsets.top + actionBarSize
            }

            binding.toolbar.updatePadding(
                left = systemBarInsets.left,
                top = systemBarInsets.top,
                right = systemBarInsets.right,
            )

            binding.container.updatePadding(
                left = systemBarInsets.left,
                right = systemBarInsets.right,
                bottom = bottomPadding,
            )
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun getActionBarSize(): Int {
        val typedArray = obtainStyledAttributes(intArrayOf(androidx.appcompat.R.attr.actionBarSize))
        val actionBarSize = typedArray.getDimensionPixelSize(0, 0)
        typedArray.recycle()
        return actionBarSize
    }

    private fun init() {
        context = this
        // Initialize NAVER id login SDK
        NaverIdLoginSDK.apply {
            showDevelopersLog(true)
            initialize(context, clientId, clientName)
            isShowMarketLink = true
            isShowBottomTab = true
        }

        // oauth 로그인 콜백 선언
        val nidOAuthCallback = object : NidOAuthCallback {
            override fun onSuccess() {
                updateView()
            }

            override fun onFailure(errorCode: String, errorDesc: String) {
                Toast.makeText(
                    context,
                    "errorCode:$errorCode, errorDesc:$errorDesc",
                    Toast.LENGTH_SHORT,
                ).show()
                updateView()
            }
        }

        // 로그인 결과를 값으로 받는 콜백
        val nidLoginCallback = object : NidLoginCallback {
            override fun onSuccess(result: LoginResult) {
                NidLog.d("LegacyActivity", "idToken: ${result.idToken?.rawValue}")
                updateView()
            }

            override fun onFailure(errorCode: String, errorDesc: String) {
                Toast.makeText(
                    context,
                    "errorCode:$errorCode, errorDesc:$errorDesc",
                    Toast.LENGTH_SHORT,
                ).show()
                updateView()
            }
        }

        binding.buttonOAuthLoginImg.setOAuthLogin(nidLoginCallback)

        // 로그인 Launcher
        binding.loginLauncher.setOnClickListener {
            NaverIdLoginSDK.behavior = NidOAuthBehavior.DEFAULT
            NaverIdLoginSDK.authenticate(context, launcher)
        }

        // 로그인 Callback
        binding.loginCallback.setOnClickListener {
            NaverIdLoginSDK.behavior = NidOAuthBehavior.DEFAULT
            NaverIdLoginSDK.authenticate(
                context = this,
                callback = nidLoginCallback,
            )
        }

        // 로그아웃
        binding.logout.setOnClickListener {
            NaverIdLoginSDK.logout(nidOAuthCallback)
        }

        // 연동 끊기
        binding.deleteToken.setOnClickListener {
            NidOAuthLogin().callDeleteTokenApi(nidOAuthCallback)
        }

        // 토큰 갱신 — v6는 refresh_token을 발급하지 않아 재로그인으로 대체
        binding.refreshToken.setOnClickListener {
            NaverIdLoginSDK.authenticate(this, nidLoginCallback)
        }

        // Api 호출
        binding.profileApi.setOnClickListener {
            NidOAuthLogin().callProfileApi(
                NaverIdLoginSDK.getAccessToken().orEmpty(),
                object : NidProfileCallback<NidProfile> {
                    override fun onSuccess(result: NidProfile) {
                        Toast.makeText(
                            context,
                            "$result",
                            Toast.LENGTH_SHORT,
                        ).show()
                        binding.tvApiResult.text = result.toString()
                    }

                    override fun onFailure(errorCode: String, errorDesc: String) {
                        Toast.makeText(
                            context,
                            "errorCode:$errorCode, errorDesc:$errorDesc",
                            Toast.LENGTH_SHORT,
                        ).show()
                        binding.tvApiResult.text = ""
                    }
                },
            )
        }

        // 프로필 Map 호출
        binding.profileMapApi.setOnClickListener {
            NidOAuthLogin().getProfileMap(
                NaverIdLoginSDK.getAccessToken().orEmpty(),
                object : NidProfileCallback<NidProfileMap> {
                    override fun onSuccess(result: NidProfileMap) {
                        Toast.makeText(
                            context,
                            "$result",
                            Toast.LENGTH_SHORT,
                        ).show()
                        binding.tvApiResult.text = result.toString()
                    }

                    override fun onFailure(errorCode: String, errorDesc: String) {
                        Toast.makeText(
                            context,
                            "errorCode:$errorCode, errorDesc:$errorDesc",
                            Toast.LENGTH_SHORT,
                        ).show()
                        binding.tvApiResult.text = ""
                    }
                },
            )
        }

        // 네이버앱 로그인 (Callback)
        binding.loginWithNaverapp.setOnClickListener {
            NaverIdLoginSDK.behavior = NidOAuthBehavior.NAVERAPP
            NaverIdLoginSDK.authenticate(
                context = this,
                callback = nidLoginCallback,
            )
        }

        // 커스텀탭 로그인 Callback
        binding.loginWithCustomtabs.setOnClickListener {
            NaverIdLoginSDK.behavior = NidOAuthBehavior.CUSTOMTABS
            NaverIdLoginSDK.authenticate(
                context = this,
                callback = nidLoginCallback,
            )
        }

        // 재동의 로그인 Launcher
        binding.reagreeLoginLauncher.setOnClickListener {
            NaverIdLoginSDK.behavior = NidOAuthBehavior.DEFAULT
            NaverIdLoginSDK.reagreeAuthenticate(
                context = this,
                launcher = launcher,
            )
        }

        // 재동의 로그인 Callback
        binding.reagreeLoginCallback.setOnClickListener {
            NaverIdLoginSDK.behavior = NidOAuthBehavior.DEFAULT
            NaverIdLoginSDK.reagreeAuthenticate(
                context = this,
                callback = nidLoginCallback,
            )
        }

        // ClientSpinner
        val oauthClientSpinnerAdapter = ArrayAdapter.createFromResource(
            this,
            R.array.client_list,
            android.R.layout.simple_spinner_item,
        )
        oauthClientSpinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        binding.consumerListSpinner.prompt = "샘플에서 이용할 client 를 선택하세요"
        binding.consumerListSpinner.adapter = oauthClientSpinnerAdapter
        binding.consumerListSpinner.onItemSelectedListener = object : OnItemSelectedListener {
            override fun onItemSelected(
                parents: AdapterView<*>?,
                view: View?,
                pos: Int,
                id: Long,
            ) {
                Toast.makeText(
                    this@LegacyActivity,
                    oauthClientSpinnerAdapter.getItem(pos).toString() + "가 선택됨",
                    Toast.LENGTH_SHORT,
                ).show()
                if (oauthClientSpinnerAdapter.getItem(pos) == "네이버아이디로로그인") {
                    clientId = "jyvqXeaVOVmV"
                    clientName = "네이버 아이디로 로그인"
                } else if (oauthClientSpinnerAdapter.getItem(pos) == "소셜게임(12G)") {
                    clientId = "5875kZ1sZ_aL"
                    clientName = "소셜게임"
                } else if (oauthClientSpinnerAdapter.getItem(pos) == "ERROR_NO_NAME") {
                    clientId = "5875kZ1sZ_aL"
                    clientName = ""
                } else if (oauthClientSpinnerAdapter.getItem(pos) == "ERROR_CLIENT_ID") {
                    clientId = "5875kZ1sZ_a"
                    clientName = "ERROR_CLIENT_ID"
                } else {
                    return
                }
                updateUserData()
                NaverIdLoginSDK.initialize(context, clientId, clientName)
            }

            override fun onNothingSelected(parents: AdapterView<*>?) {
                // do nothing
            }
        }

        // Client 정보 변경
        binding.buttonOAuthInit.setOnClickListener {
            clientId = binding.oauthClientid.text.toString()
            clientName = binding.oauthClientname.text.toString()

            NaverIdLoginSDK.initialize(context, clientId, clientName)
            updateUserData()
        }
        updateUserData()
    }

    private fun updateView() {
        binding.tvAccessToken.text = NaverIdLoginSDK.getAccessToken()
        binding.tvExpires.text = NaverIdLoginSDK.getExpiresAt().toString()
        binding.tvType.text = NaverIdLoginSDK.getTokenType()
        binding.tvState.text = NaverIdLoginSDK.getState().toString()
    }

    private fun updateUserData() {
        binding.oauthClientid.setText(clientId)
        binding.oauthClientname.setText(clientName)
    }
}
