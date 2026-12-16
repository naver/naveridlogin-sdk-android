package com.navercorp.nid.oauth.sample.domain.type

/**
 * 인가 결과를 받는 경로
 *
 * SDK가 둘 다 공개하므로 어느 쪽이든 같은 결과가 와야 함
 */
enum class ResultChannel(
    val label: String,
) {
    CALLBACK("콜백"),
    LAUNCHER("런처"),
}
