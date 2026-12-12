package com.yuno.payments.example.extensions

/**
 * How this app reacts to `TransactionStatus.status`. The SDK forwards the backend status as is
 * and adds two of its own: `USER_CANCEL` and `INTERNAL_ERROR`.
 */
enum class TransactionOutcome {
    SUCCEEDED,
    PENDING,
    CANCELED_BY_USER,
    FAILED,
    UNKNOWN,
}

fun String.toTransactionOutcome(): TransactionOutcome =
    when (uppercase()) {
        "SUCCEEDED", "VERIFIED", "ENROLLED" -> TransactionOutcome.SUCCEEDED
        "PENDING", "CREATED", "READY_TO_PAY", "ENROLL_IN_PROCESS" -> TransactionOutcome.PENDING
        "USER_CANCEL" -> TransactionOutcome.CANCELED_BY_USER
        "DECLINED", "REJECTED", "CANCELED", "ERROR", "EXPIRED", "INTERNAL_ERROR" -> TransactionOutcome.FAILED
        else -> TransactionOutcome.UNKNOWN
    }
