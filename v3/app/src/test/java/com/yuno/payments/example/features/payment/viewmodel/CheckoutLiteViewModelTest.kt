package com.yuno.payments.example.features.payment.viewmodel

import androidx.lifecycle.ViewModelStore
import com.yuno.payments.example.features.payment.PaymentNotCreatedException
import com.yuno.payments.example.testing.awaitOutcome
import com.yuno.payments.example.testing.startCapturing
import com.yuno.payments.example.testing.viewModel
import com.yuno.payments.sdk.api.models.TransactionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckoutLiteViewModelTest {
    private val sdkLoaderCalls = mutableListOf<Boolean>()
    private val viewModelStore = ViewModelStore()
    private val viewModel = viewModelStore.viewModel { CheckoutLiteViewModel(sdkLoader = { sdkLoaderCalls += it }) }
    private val controller = viewModel.controller

    @Test
    fun `the one-time token goes on screen with the SDK loader hidden while the payment is not created`() = runBlocking {
        val createPayment = startCapturing { controller.createPayment(tokenPayload("first-token")) }

        assertEquals(CheckoutLiteUiState.OttResult("first-token"), viewModel.uiState.value)
        assertEquals(listOf(false), sdkLoaderCalls)
        assertFalse(createPayment.isCompleted)
        viewModel.onPaymentCreated()
        createPayment.awaitOutcome()
        Unit
    }

    @Test
    fun `confirming the payment returns from createPayment and shows the SDK loader again`() = runBlocking {
        val createPayment = startCapturing { controller.createPayment(tokenPayload("first-token")) }

        viewModel.onPaymentCreated()

        assertTrue(createPayment.awaitOutcome().isSuccess)
        assertEquals(listOf(false, true), sdkLoaderCalls)
    }

    @Test
    fun `closing the screen for good fails createPayment with an error that is not a cancellation`() = runBlocking {
        val createPayment = startCapturing { controller.createPayment(tokenPayload("first-token")) }

        viewModelStore.clear()

        val failure = createPayment.awaitOutcome().exceptionOrNull()
        assertTrue(failure is PaymentNotCreatedException)
        assertFalse(failure is CancellationException)
        assertEquals(listOf(false), sdkLoaderCalls)
    }

    @Test
    fun `resetting while the token is on screen fails createPayment and goes back to the configuration`() = runBlocking {
        val createPayment = startCapturing { controller.createPayment(tokenPayload("first-token")) }

        viewModel.onReset()

        assertTrue(createPayment.awaitOutcome().exceptionOrNull() is PaymentNotCreatedException)
        assertEquals(CheckoutLiteUiState.Config, viewModel.uiState.value)
    }

    @Test
    fun `a second createPayment fails the pending one and its token is the one confirmed`() = runBlocking {
        val pending = startCapturing { controller.createPayment(tokenPayload("first-token")) }
        val current = startCapturing { controller.createPayment(tokenPayload("second-token")) }

        assertTrue(pending.awaitOutcome().exceptionOrNull() is PaymentNotCreatedException)
        assertEquals(CheckoutLiteUiState.OttResult("second-token"), viewModel.uiState.value)
        assertFalse(current.isCompleted)
        viewModel.onPaymentCreated()
        assertTrue(current.awaitOutcome().isSuccess)
    }

    @Test
    fun `tapping Continue twice does not confirm the next payment`() = runBlocking {
        val first = startCapturing { controller.createPayment(tokenPayload("first-token")) }
        viewModel.onPaymentCreated()
        viewModel.onPaymentCreated()
        first.awaitOutcome()

        val second = startCapturing { controller.createPayment(tokenPayload("second-token")) }

        assertFalse(second.isCompleted)
        viewModel.onPaymentCreated()
        assertTrue(second.awaitOutcome().isSuccess)
    }

    @Test
    fun `a payload without a token fails createPayment and leaves the screen as it was`() = runBlocking {
        viewModel.onSessionConfirmed()

        val createPayment = startCapturing { controller.createPayment(emptyMap()) }

        assertTrue(createPayment.awaitOutcome().exceptionOrNull() is IllegalStateException)
        assertEquals(CheckoutLiteUiState.PaymentEntry, viewModel.uiState.value)
        assertTrue(sdkLoaderCalls.isEmpty())
    }

    @Test
    fun `the final status takes the flow back to the configuration`() = runBlocking {
        val createPayment = startCapturing { controller.createPayment(tokenPayload("first-token")) }
        viewModel.onPaymentCreated()
        createPayment.awaitOutcome()

        controller.onStatus(TransactionStatus(status = "SUCCEEDED"))

        assertEquals(CheckoutLiteUiState.Config, viewModel.uiState.value)
    }

    private fun tokenPayload(token: String): Map<String, Any> = mapOf("token" to token)
}
