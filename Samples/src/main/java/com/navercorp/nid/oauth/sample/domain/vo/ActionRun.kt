package com.navercorp.nid.oauth.sample.domain.vo

import com.navercorp.nid.oauth.sample.domain.type.SampleAction

/** 액션 하나가 남기는 출력 */
sealed interface ActionOutput {
    data class Text(
        val value: String,
    ) : ActionOutput

    data class Fields(
        val fields: List<Pair<String, String>>,
    ) : ActionOutput

    data class Failure(
        val errorCode: String,
        val errorDescription: String,
    ) : ActionOutput
}

/**
 * 마지막으로 실행한 액션과 그 결과
 *
 * @property action 실행한 액션 (그 행 아래에만 결과를 그리는 데 쓰임)
 * @property output 실행이 남긴 출력
 * @property durationMillis 실행에 걸린 시간 (SDK 버튼처럼 시작 시각을 알 수 없는 경로에서는 null)
 */
data class ActionRun(
    val action: SampleAction,
    val output: ActionOutput,
    val durationMillis: Long?,
) {
    val isFailure: Boolean
        get() = output is ActionOutput.Failure
}
