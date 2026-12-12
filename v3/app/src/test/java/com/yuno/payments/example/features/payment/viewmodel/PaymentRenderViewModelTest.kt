package com.yuno.payments.example.features.payment.viewmodel

import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelStore
import com.yuno.payments.example.features.payment.PaymentNotCreatedException
import com.yuno.payments.example.testing.awaitOutcome
import com.yuno.payments.example.testing.startCapturing
import com.yuno.payments.example.testing.viewModel
import com.yuno.payments.sdk.api.models.TransactionProcess
import com.yuno.payments.sdk.api.models.TransactionStatus
import com.yuno.payments.sdk.api.models.TransactionViewStep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentRenderViewModelTest {
    private val viewModelStore = ViewModelStore()
    private val viewModel = viewModelStore.viewModel { PaymentRenderViewModel() }
    private val controller = viewModel.controller
    private val form = Fragment()
    private val process = object : TransactionProcess {
        override fun onSubmit() = Unit
    }

    @Test
    fun `the view the SDK delivers waits for an Activity and tells the screen which step it is`() {
        controller.showView(form, process, TransactionViewStep.FORM)

        val pending = viewModel.pendingSdkView.value
        assertSame(form, pending?.fragment)
        assertSame(process, pending?.process)
        assertEquals(PaymentRenderUiState.FragmentVisible(TransactionViewStep.FORM), viewModel.uiState.value)
    }

    @Test
    fun `the view is released once an Activity has shown it`() {
        controller.showView(form, process, TransactionViewStep.ACTION)

        viewModel.onSdkViewShown()

        assertNull(viewModel.pendingSdkView.value)
        assertEquals(PaymentRenderUiState.FragmentVisible(TransactionViewStep.ACTION), viewModel.uiState.value)
    }

    @Test
    fun `hiding the loader goes back to what was on screen before it`() {
        controller.showView(form, process, TransactionViewStep.FORM)

        controller.showLoading(true)
        assertEquals(PaymentRenderUiState.Loading, viewModel.uiState.value)
        controller.showLoading(false)

        assertEquals(PaymentRenderUiState.FragmentVisible(TransactionViewStep.FORM), viewModel.uiState.value)
    }

    @Test
    fun `showing the loader twice still goes back to what was on screen before the first one`() {
        controller.showView(form, process, TransactionViewStep.FORM)

        controller.showLoading(true)
        controller.showLoading(true)
        controller.showLoading(false)

        assertEquals(PaymentRenderUiState.FragmentVisible(TransactionViewStep.FORM), viewModel.uiState.value)
    }

    @Test
    fun `hiding a loader that is not on screen changes nothing`() {
        controller.showLoading(false)

        assertEquals(PaymentRenderUiState.Config, viewModel.uiState.value)
    }

    @Test
    fun `a token that arrives while loading stays on screen when the loader is hidden`() = runBlocking {
        controller.showLoading(true)
        val createPayment = startCapturing { controller.createPayment(tokenPayload("one-time-token")) }

        controller.showLoading(false)

        assertEquals(PaymentRenderUiState.OttReceived("one-time-token"), viewModel.uiState.value)
        viewModel.onPaymentCreated()
        createPayment.awaitOutcome()
        Unit
    }

    @Test
    fun `confirming the payment returns from createPayment and shows the loader`() = runBlocking {
        val createPayment = startCapturing { controller.createPayment(tokenPayload("one-time-token")) }
        assertFalse(createPayment.isCompleted)

        viewModel.onPaymentCreated()

        assertTrue(createPayment.awaitOutcome().isSuccess)
        assertEquals(PaymentRenderUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `hiding the loader after the payment is confirmed does not bring the used token back`() = runBlocking {
        val createPayment = startCapturing { controller.createPayment(tokenPayload("one-time-token")) }
        viewModel.onPaymentCreated()
        assertTrue(createPayment.awaitOutcome().isSuccess)

        controller.showLoading(false)

        assertEquals(PaymentRenderUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `closing the screen for good fails createPayment with an error that is not a cancellation`() = runBlocking {
        val createPayment = startCapturing { controller.createPayment(tokenPayload("one-time-token")) }

        viewModelStore.clear()

        val failure = createPayment.awaitOutcome().exceptionOrNull()
        assertTrue(failure is PaymentNotCreatedException)
        assertFalse(failure is CancellationException)
        assertEquals(PaymentRenderUiState.OttReceived("one-time-token"), viewModel.uiState.value)
    }

    @Test
    fun `the final status replaces the loader and survives the loader being hidden`() {
        controller.showLoading(true)

        controller.onStatus(TransactionStatus(status = "SUCCEEDED"))
        controller.showLoading(false)

        assertEquals(PaymentRenderUiState.StatusResult("SUCCEEDED"), viewModel.uiState.value)
    }

    @Test
    fun `the final status drops a view no Activity has shown yet`() {
        controller.showView(form, process, TransactionViewStep.FORM)

        controller.onStatus(TransactionStatus(status = "USER_CANCEL"))

        assertNull(viewModel.pendingSdkView.value)
        assertEquals(PaymentRenderUiState.StatusResult("USER_CANCEL"), viewModel.uiState.value)
    }

    @Test
    fun `trying again after a failure starts from the configuration even if the loader is hidden later`() {
        controller.showView(form, process, TransactionViewStep.FORM)
        controller.showLoading(true)
        controller.onStatus(TransactionStatus(status = "DECLINED"))

        viewModel.onReset()
        controller.showLoading(true)
        controller.showLoading(false)

        assertEquals(PaymentRenderUiState.Config, viewModel.uiState.value)
    }

    private fun tokenPayload(token: String): Map<String, Any> = mapOf("token" to token)
}
