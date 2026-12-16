package com.navercorp.nid.core.log

/**
 *
 * Created on 2021.09.16
 * Updated on 2021.09.16
 *
 * @author Namhoon Kim. (namhun.kim@navercorp.com)
 *         Naver Authentication Platform Development.
 *
 * NidLog 인터페이스
 */
interface INidLog {
    fun setPrefix(prefix: String)

    fun v(
        tag: String,
        message: String,
    )

    fun d(
        tag: String,
        message: String,
    )

    fun i(
        tag: String,
        message: String,
    )

    fun w(
        tag: String,
        message: String,
    )

    fun e(
        tag: String,
        message: String,
    )

    fun wtf(
        tag: String,
        message: String,
    )
}
