package com.yuno.payments.example.extensions

import com.yuno.payments.sdk.api.models.StatusMessage
import com.yuno.payments.sdk.api.models.TransactionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class StatusMessageExtensionsTest {
    @Test
    fun `a missing status message is logged as none`() {
        val message: StatusMessage? = null

        assertEquals("none", message.toLogString())
    }

    @Test
    fun `a status message is logged with its source code and reason`() {
        val message = StatusMessage(source = StatusMessage.SOURCE_BACKEND, code = "INSUFFICIENT_FUNDS", reason = "Declined by issuer")

        assertEquals("[backend] code=INSUFFICIENT_FUNDS reason=Declined by issuer", message.toLogString())
    }

    @Test
    fun `the raw backend payload is never logged`() {
        val message = StatusMessage(
            source = StatusMessage.SOURCE_BACKEND,
            code = "ERROR",
            reason = "Rejected",
            raw = "{\"payload\":\"private\"}",
        )

        assertFalse(message.toLogString().contains("private"))
    }

    @Test
    fun `a transaction status is logged with status substatus and message`() {
        val status = TransactionStatus(
            status = "DECLINED",
            substatus = "INSUFFICIENT_FUNDS",
            message = StatusMessage(source = StatusMessage.SOURCE_SDK, code = "TIMEOUT", reason = "Timed out"),
        )

        assertEquals(
            "status=DECLINED substatus=INSUFFICIENT_FUNDS message=[sdk] code=TIMEOUT reason=Timed out",
            status.toLogString(),
        )
    }

    @Test
    fun `a successful transaction status is logged without message`() {
        val status = TransactionStatus(status = "SUCCEEDED")

        assertEquals("status=SUCCEEDED substatus=null message=none", status.toLogString())
    }
}
