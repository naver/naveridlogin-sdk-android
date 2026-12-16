package com.navercorp.nid.oauth.view

import android.content.Context
import android.content.Intent
import android.util.AttributeSet
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.widget.AppCompatImageView
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.oauth.domain.vo.NidScope
import com.navercorp.nid.oauth.util.NidLoginCallback
import com.nhn.android.oauth.R

class NidLoginButton : AppCompatImageView {
    companion object {
        const val TAG = "NidLoginButton"
        var launcher: ActivityResultLauncher<Intent>? = null
        var oauthLoginCallback: NidLoginCallback? = null
    }

    private var scopes: Set<NidScope> = setOf(NidScope.Profile)
    private var nonce: String? = null

    constructor(context: Context) : super(context) {
        init()
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        init()
    }

    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle) {
        init()
    }

    fun init() {
        setImageDrawable(context.getDrawable(R.drawable.login_btn_img))
        setOnClickListener {
            launcher?.let { launcher ->
                NidOAuth.requestLogin(context, launcher, scopes, nonce)
                return@setOnClickListener
            }

            oauthLoginCallback?.let { callback ->
                NidOAuth.requestLogin(context, callback, scopes, nonce)
                return@setOnClickListener
            }
        }
    }

    /**
     * 로그인 방식과 요청할 scope, nonce 지정
     * 생략하면 기본값으로 되돌아감
     *
     * @param launcher 로그인 결과를 받을 ActivityResultLauncher
     * @param scopes 요청할 scope (생략 시 [NidScope.Profile])
     * @param nonce ID Token에 실을 nonce (미지정 시 SDK가 생성, openid scope가 없으면 무시)
     */
    @JvmOverloads
    fun setOAuthLogin(
        launcher: ActivityResultLauncher<Intent>,
        scopes: Set<NidScope> = setOf(NidScope.Profile),
        nonce: String? = null,
    ) {
        Companion.launcher = launcher
        this.scopes = scopes
        this.nonce = nonce
    }

    /**
     * 로그인 방식과 요청할 scope, nonce 지정
     * 생략하면 기본값으로 되돌아감
     *
     * @param oauthLoginCallback 로그인 결과를 받을 콜백
     * @param scopes 요청할 scope (생략 시 [NidScope.Profile])
     * @param nonce ID Token에 실을 nonce (미지정 시 SDK가 생성, openid scope가 없으면 무시)
     */
    @JvmOverloads
    fun setOAuthLogin(
        oauthLoginCallback: NidLoginCallback,
        scopes: Set<NidScope> = setOf(NidScope.Profile),
        nonce: String? = null,
    ) {
        Companion.oauthLoginCallback = oauthLoginCallback
        this.scopes = scopes
        this.nonce = nonce
    }
}
