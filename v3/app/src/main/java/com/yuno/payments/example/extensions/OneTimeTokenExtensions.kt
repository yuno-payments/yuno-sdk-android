package com.yuno.payments.example.extensions

private const val ONE_TIME_TOKEN_KEY = "token"

/**
 * Reads the one-time token from the payload the SDK passes to `TransactionController.createPayment`.
 * Throwing from `createPayment` makes the SDK end the transaction with an `INTERNAL_ERROR` status.
 */
fun Map<String, Any>.oneTimeToken(): String =
    checkNotNull(this[ONE_TIME_TOKEN_KEY] as? String) { "createPayment was called without a one-time token" }
