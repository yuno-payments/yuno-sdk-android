package com.yuno.payments.example.extensions

import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionOutcomeTest {
    @Test
    fun `approved payments and enrollments are reported as succeeded`() {
        assertEquals(TransactionOutcome.SUCCEEDED, "SUCCEEDED".toTransactionOutcome())
        assertEquals(TransactionOutcome.SUCCEEDED, "VERIFIED".toTransactionOutcome())
        assertEquals(TransactionOutcome.SUCCEEDED, "ENROLLED".toTransactionOutcome())
    }

    @Test
    fun `statuses still in progress are reported as pending`() {
        val pendingStatuses = listOf("PENDING", "CREATED", "READY_TO_PAY", "ENROLL_IN_PROCESS")

        pendingStatuses.forEach { status ->
            assertEquals(status, TransactionOutcome.PENDING, status.toTransactionOutcome())
        }
    }

    @Test
    fun `a shopper closing the flow is reported as canceled by user`() {
        assertEquals(TransactionOutcome.CANCELED_BY_USER, "USER_CANCEL".toTransactionOutcome())
    }

    @Test
    fun `backend rejections and SDK errors are reported as failed`() {
        val failedStatuses = listOf("DECLINED", "REJECTED", "CANCELED", "ERROR", "EXPIRED", "INTERNAL_ERROR")

        failedStatuses.forEach { status ->
            assertEquals(status, TransactionOutcome.FAILED, status.toTransactionOutcome())
        }
    }

    @Test
    fun `status matching ignores letter case`() {
        assertEquals(TransactionOutcome.SUCCEEDED, "succeeded".toTransactionOutcome())
        assertEquals(TransactionOutcome.FAILED, "Declined".toTransactionOutcome())
    }

    @Test
    fun `a status the app does not know is reported as unknown`() {
        assertEquals(TransactionOutcome.UNKNOWN, "REFUNDED".toTransactionOutcome())
        assertEquals(TransactionOutcome.UNKNOWN, "".toTransactionOutcome())
    }
}
