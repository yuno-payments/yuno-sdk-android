package com.yuno.payments.example.features.payment.viewmodel

import androidx.lifecycle.ViewModelStore
import com.yuno.payments.example.features.payment.PaymentNotCreatedException
import com.yuno.payments.example.testing.awaitOutcome
import com.yuno.payments.example.testing.startCapturing
import com.yuno.payments.example.testing.viewModel
import com.yuno.payments.sdk.api.models.PaymentMethodSelected
import com.yuno.payments.sdk.api.models.SelectionSource
import com.yuno.payments.sdk.api.models.TransactionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckoutCompleteViewModelTest {
    private val sdkLoaderCalls = mutableListOf<Boolean>()
    private val viewModelStore = ViewModelStore()
    private val viewModel = viewModelStore.viewModel { CheckoutCompleteViewModel(sdkLoader = { sdkLoaderCalls += it }) }
    private val shopperSelection = PaymentMethodSelected(type = "CARD", selectionSource = SelectionSource.USER)
    private val sdkSelection = PaymentMethodSelected(type = "PIX", selectionSource = SelectionSource.AUTO)

    @Test
    fun `a shopper selection enables the pay button while the list is on screen`() {
        viewModel.onNewPaymentList()

        viewModel.paymentListController.onPaymentSelected(shopperSelection)

        assertEquals(CheckoutCompleteUiState.PaymentList(isPayEnabled = true), viewModel.uiState.value)
        assertEquals(shopperSelection, viewModel.selectedPaymentMethod)
    }

    @Test
    fun `a selection made by the SDK does not enable the pay button`() {
        viewModel.onNewPaymentList()

        viewModel.paymentListController.onPaymentSelected(sdkSelection)

        assertEquals(CheckoutCompleteUiState.PaymentList(isPayEnabled = false), viewModel.uiState.value)
    }

    @Test
    fun `a selection reported while the one-time token is on screen keeps the token on screen`() = runBlocking {
        viewModel.onNewPaymentList()
        val createPayment = startCapturing { viewModel.controller.createPayment(tokenPayload("one-time-token")) }

        viewModel.paymentListController.onPaymentSelected(shopperSelection)

        assertEquals(CheckoutCompleteUiState.OttResult("one-time-token"), viewModel.uiState.value)
        viewModel.onPaymentCreated()
        createPayment.awaitOutcome()
        Unit
    }

    @Test
    fun `a selection reported before the session is set keeps the configuration on screen`() {
        viewModel.paymentListController.onPaymentSelected(shopperSelection)

        assertEquals(CheckoutCompleteUiState.Config, viewModel.uiState.value)
    }

    @Test
    fun `a new list drops the selection of the previous one`() {
        viewModel.onNewPaymentList()
        viewModel.paymentListController.onPaymentSelected(shopperSelection)

        viewModel.onNewPaymentList()

        assertEquals(CheckoutCompleteUiState.PaymentList(isPayEnabled = false), viewModel.uiState.value)
        assertNull(viewModel.selectedPaymentMethod)
    }

    @Test
    fun `confirming the payment returns from createPayment and shows the SDK loader again`() = runBlocking {
        val createPayment = startCapturing { viewModel.controller.createPayment(tokenPayload("one-time-token")) }
        assertEquals(listOf(false), sdkLoaderCalls)

        viewModel.onPaymentCreated()

        assertTrue(createPayment.awaitOutcome().isSuccess)
        assertEquals(listOf(false, true), sdkLoaderCalls)
    }

    @Test
    fun `closing the screen for good fails createPayment with an error that is not a cancellation`() = runBlocking {
        val createPayment = startCapturing { viewModel.controller.createPayment(tokenPayload("one-time-token")) }

        viewModelStore.clear()

        val failure = createPayment.awaitOutcome().exceptionOrNull()
        assertTrue(failure is PaymentNotCreatedException)
        assertFalse(failure is CancellationException)
    }

    @Test
    fun `the final status brings the list back and asks for a new selection`() {
        viewModel.onNewPaymentList()
        viewModel.paymentListController.onPaymentSelected(shopperSelection)

        viewModel.controller.onStatus(TransactionStatus(status = "DECLINED"))

        assertEquals(CheckoutCompleteUiState.PaymentList(isPayEnabled = false), viewModel.uiState.value)
        assertNull(viewModel.selectedPaymentMethod)
    }

    private fun tokenPayload(token: String): Map<String, Any> = mapOf("token" to token)
}
