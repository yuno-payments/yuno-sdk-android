package com.yuno.payments.example.extensions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OneTimeTokenExtensionsTest {
    @Test
    fun `the one-time token is read from the token payload`() {
        val payload = mapOf<String, Any>("token" to "one-time-token", "type" to "CARD")

        assertEquals("one-time-token", payload.oneTimeToken())
    }

    @Test
    fun `a payload without a token fails so the SDK ends the transaction`() {
        val payload = mapOf<String, Any>("type" to "CARD")

        assertThrows(IllegalStateException::class.java) { payload.oneTimeToken() }
    }

    @Test
    fun `a token that is not text fails so the SDK ends the transaction`() {
        val payload = mapOf<String, Any>("token" to 42)

        assertThrows(IllegalStateException::class.java) { payload.oneTimeToken() }
    }
}
