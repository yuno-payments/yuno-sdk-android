package com.yuno.payments.example.features.payment

import com.yuno.payments.example.testing.awaitOutcome
import com.yuno.payments.example.testing.startCapturing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualPaymentConfirmationTest {
    private val confirmation = ManualPaymentConfirmation()

    @Test
    fun `await stays suspended until the payment is confirmed`() = runBlocking {
        val waiting = startCapturing { confirmation.await() }

        assertFalse(waiting.isCompleted)
        confirmation.confirm()

        assertTrue(waiting.awaitOutcome().isSuccess)
    }

    @Test
    fun `confirming with nothing waiting does not release a later await`() = runBlocking {
        confirmation.confirm()

        val waiting = launch(start = CoroutineStart.UNDISPATCHED) { confirmation.await() }

        assertFalse(waiting.isCompleted)
        waiting.cancelAndJoin()
    }

    @Test
    fun `confirming twice does not release the next await`() = runBlocking {
        val first = startCapturing { confirmation.await() }
        confirmation.confirm()
        confirmation.confirm()
        first.awaitOutcome()

        val second = launch(start = CoroutineStart.UNDISPATCHED) { confirmation.await() }

        assertFalse(second.isCompleted)
        second.cancelAndJoin()
    }

    @Test
    fun `a confirmation arriving after the wait was cancelled does not release the next await`() = runBlocking {
        val cancelled = launch(start = CoroutineStart.UNDISPATCHED) { confirmation.await() }
        cancelled.cancelAndJoin()
        confirmation.confirm()

        val waiting = startCapturing { confirmation.await() }

        assertFalse(waiting.isCompleted)
        confirmation.confirm()
        assertTrue(waiting.awaitOutcome().isSuccess)
    }

    @Test
    fun `abandoning fails the wait with an error that is not a cancellation`() = runBlocking {
        val waiting = startCapturing { confirmation.await() }

        confirmation.abandon()

        val failure = waiting.awaitOutcome().exceptionOrNull()
        assertTrue(failure is PaymentNotCreatedException)
        assertFalse(failure is CancellationException)
    }

    @Test
    fun `abandoning with nothing waiting does not fail a later await`() = runBlocking {
        confirmation.abandon()

        val waiting = startCapturing { confirmation.await() }
        confirmation.confirm()

        assertTrue(waiting.awaitOutcome().isSuccess)
    }

    @Test
    fun `a new wait fails the one it replaces and is the one a confirmation releases`() = runBlocking {
        val replaced = startCapturing { confirmation.await() }
        val current = startCapturing { confirmation.await() }

        assertTrue(replaced.awaitOutcome().exceptionOrNull() is PaymentNotCreatedException)
        assertFalse(current.isCompleted)
        confirmation.confirm()
        assertTrue(current.awaitOutcome().isSuccess)
    }
}
