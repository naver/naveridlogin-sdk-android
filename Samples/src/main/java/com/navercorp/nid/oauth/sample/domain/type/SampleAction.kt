package com.navercorp.nid.oauth.sample.domain.type

/**
 * 화면에 행으로 노출하는 SDK 호출
 *
 * @property title 행에 적을 이름
 * @property trace 실제로 부르는 것 (서버 호출이면 메서드와 주소)
 * @property section 목록에서 묶일 구역
 * @property requiresAuthorization 인가 화면을 띄우는 동작 (결과 수신 경로 설정이 여기에만 적용됨)
 * @property isDestructive 되돌릴 수 없는 동작 (버튼을 빨강으로 그림)
 */
enum class SampleAction(
    val title: String,
    val trace: String,
    val section: Section,
    val requiresAuthorization: Boolean = false,
    val isDestructive: Boolean = false,
) {
    LOGIN(
        title = "로그인",
        trace = "authorize → POST nid.naver.com/oauth2/token",
        section = Section.AUTHENTICATION,
        requiresAuthorization = true,
    ),
    REPROMPT(
        title = "재동의",
        trace = "authorize prompt=consent → POST nid.naver.com/oauth2/token",
        section = Section.AUTHENTICATION,
        requiresAuthorization = true,
    ),
    REAUTHENTICATE(
        title = "재인증",
        trace = "authorize prompt=login → POST nid.naver.com/oauth2/token · 커스텀탭 경로에서만 적용",
        section = Section.AUTHENTICATION,
        requiresAuthorization = true,
    ),
    USER_PROFILE(
        title = "프로필 조회 (NidProfile)",
        trace = "GET openapi.naver.com/v1/nid/me",
        section = Section.API_CALL,
    ),
    USER_PROFILE_MAP(
        title = "프로필 조회 (Map)",
        trace = "GET openapi.naver.com/v1/nid/me",
        section = Section.API_CALL,
    ),
    VERIFY_ID_TOKEN(
        title = "id_token 서명 검증",
        trace = "GET nid.naver.com/oauth2/jwks",
        section = Section.API_CALL,
    ),
    LOGOUT(
        title = "로그아웃",
        trace = "로컬 — 저장된 토큰 삭제",
        section = Section.SESSION,
    ),
    DISCONNECT(
        title = "연동 끊기",
        trace = "POST nid.naver.com/oauth2/revoke",
        section = Section.SESSION,
        isDestructive = true,
    ),
    ;

    enum class Section(
        val title: String,
    ) {
        AUTHENTICATION("인증"),
        API_CALL("API 호출"),
        SESSION("세션"),
    }

    companion object {
        /** [LOGIN]은 계정 카드에서 부르므로 뺌 */
        fun actions(section: Section): List<SampleAction> = entries.filter { it.section == section && it != LOGIN }
    }
}
