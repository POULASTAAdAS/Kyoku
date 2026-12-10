package com.poulastaa.kyoku.catalog.utils

import org.slf4j.LoggerFactory

object DebugUtils {
    private const val IS_DEBUG = true

    private val LOGGER = LoggerFactory.getLogger(this::class.java)

    fun d(message: String) = if (IS_DEBUG) LOGGER.debug(message) else Unit
    fun i(message: String) = LOGGER.info(message)
    fun w(message: String) = LOGGER.warn(message)
    fun e(
        message: String,
        throwable: Throwable? = null,
    ) = if (throwable != null) LOGGER.error(message, throwable) else LOGGER.error(message)
}
