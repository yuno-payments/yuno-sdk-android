package com.yuno.payments.example.extensions

import com.yuno.payments.sdk.api.models.StatusMessage
import com.yuno.payments.sdk.api.models.TransactionStatus

/**
 * Formats a [StatusMessage] for logging. The SDK attaches one only to error outcomes so you can
 * tell a backend rejection ([StatusMessage.SOURCE_BACKEND]) apart from an SDK failure
 * ([StatusMessage.SOURCE_SDK]). The raw backend payload is left out on purpose.
 */
fun StatusMessage?.toLogString(): String =
    this?.let { "[${it.source}] code=${it.code} reason=${it.reason}" } ?: "none"

fun TransactionStatus.toLogString(): String =
    "status=$status substatus=$substatus message=${message.toLogString()}"
