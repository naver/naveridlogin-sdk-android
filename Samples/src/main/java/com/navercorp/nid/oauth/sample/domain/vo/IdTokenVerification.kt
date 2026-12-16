package com.navercorp.nid.oauth.sample.domain.vo

/**
 * id_token 검증 보고서
 *
 * @property isValid 검사 항목 중 하나라도 어긋나면 false
 * @property checks 사람이 읽을 항목별 결과
 */
data class IdTokenVerification(
    val isValid: Boolean,
    val checks: List<Check>,
) {
    /**
     * @property name 검사 항목 이름
     * @property value 실제로 들어 있던 값
     * @property result 통과 여부 (대조할 기준이 없으면 [Result.SKIPPED])
     */
    data class Check(
        val name: String,
        val value: String,
        val result: Result,
    )

    enum class Result(
        val mark: String,
    ) {
        PASS("OK"),
        FAIL("NG"),
        SKIPPED("—"),
    }
}
