package com.yuno.payments.example.features.payment.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import com.yuno.payments.example.BuildConfig
import com.yuno.payments.example.extensions.PendingSdkView
import com.yuno.payments.example.extensions.oneTimeToken
import com.yuno.payments.example.extensions.toLogString
import com.yuno.payments.example.features.payment.ManualPaymentConfirmation
import com.yuno.payments.sdk.api.TransactionController
import com.yuno.payments.sdk.api.models.TransactionProcess
import com.yuno.payments.sdk.api.models.TransactionStatus
import com.yuno.payments.sdk.api.models.TransactionViewStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * UI states for the Payment Render flow.
 * Config -> user enters session info -> FragmentVisible (SDK fragment shown)
 * -> OttReceived (token ready) -> StatusResult (final payment status)
 * Loading is a transient overlay state shown during SDK processing.
 */
sealed interface PaymentRenderUiState {
    object Config : PaymentRenderUiState
    data class FragmentVisible(val step: TransactionViewStep) : PaymentRenderUiState
    data class OttReceived(val token: String) : PaymentRenderUiState
    object Loading : PaymentRenderUiState
    data class StatusResult(val status: String) : PaymentRenderUiState
}

class PaymentRenderViewModel : ViewModel() {
    private val paymentConfirmation = ManualPaymentConfirmation()

    var checkoutSession by mutableStateOf(BuildConfig.YUNO_TEST_CHECKOUT_SESSION)
        private set
    var countryCode by mutableStateOf(BuildConfig.YUNO_TEST_COUNTRY_CODE)
        private set
    var paymentMethod by mutableStateOf("CARD")
        private set
    var showErrors by mutableStateOf(false)
        private set

    private val _uiState = MutableStateFlow<PaymentRenderUiState>(PaymentRenderUiState.Config)
    val uiState: StateFlow<PaymentRenderUiState> = _uiState.asStateFlow()

    private val _pendingSdkView = MutableStateFlow<PendingSdkView?>(null)
    val pendingSdkView: StateFlow<PendingSdkView?> = _pendingSdkView.asStateFlow()

    // What was on screen before the loader, to go back to it when the SDK hides the loader.
    private var preLoadingState: PaymentRenderUiState = PaymentRenderUiState.Config

    // The SDK keeps calling the controller it was started with, so the controller lives here: it
    // outlives the Activity when the screen is recreated and never references one.
    val controller: TransactionController = object : TransactionController {
        // The SDK calls showView() with the input form (TransactionViewStep.FORM) and again with any
        // screen it draws after the payment is created, such as a QR code (TransactionViewStep.ACTION).
        // 3DS challenges and redirects are always shown full-screen by the SDK.
        override fun showView(view: Fragment, process: TransactionProcess, step: TransactionViewStep) {
            _pendingSdkView.value = PendingSdkView(fragment = view, process = process, step = step)
            _uiState.value = PaymentRenderUiState.FragmentVisible(step)
        }

        override fun showLoading(isLoading: Boolean) {
            onLoading(isLoading)
        }

        override suspend fun createPayment(token: Map<String, Any>) {
            createPaymentOnBackend(oneTimeToken = token.oneTimeToken())
        }

        override fun onStatus(status: TransactionStatus) {
            Log.d("PaymentRender", "Payment ${status.toLogString()}")
            _pendingSdkView.value = null
            _uiState.value = PaymentRenderUiState.StatusResult(status.status)
        }
    }

    // This example has no backend: it shows the token and waits until you tap Continue.
    // In your app, call your backend.
    private suspend fun createPaymentOnBackend(oneTimeToken: String) {
        _uiState.value = PaymentRenderUiState.OttReceived(oneTimeToken)
        paymentConfirmation.await()
        onLoading(true)
    }

    fun onCheckoutSessionChange(value: String) {
        checkoutSession = value
    }

    fun onCountryCodeChange(value: String) {
        countryCode = value
    }

    fun onPaymentMethodChange(value: String) {
        paymentMethod = value
    }

    /** Validates fields and sets showErrors. Returns true if Activity should proceed. */
    fun validateAndStart(): Boolean {
        showErrors = true
        return checkoutSession.isNotBlank() && countryCode.isNotBlank() && paymentMethod.isNotBlank()
    }

    fun onSdkViewShown() {
        _pendingSdkView.value = null
    }

    fun onPaymentCreated() {
        paymentConfirmation.confirm()
    }

    // In 3.3.0 the SDK invokes the controller on the main thread, so these transitions never race.
    private fun onLoading(isLoading: Boolean) {
        if (isLoading) showLoader() else hideLoader()
    }

    // A second showLoading(true) must not save Loading as the state to go back to, and a token that
    // was already used must not come back: the loader stays until the SDK reports what is next.
    private fun showLoader() {
        val current = _uiState.value
        if (current is PaymentRenderUiState.Loading) return
        preLoadingState = when (current) {
            is PaymentRenderUiState.OttReceived -> PaymentRenderUiState.Loading
            else -> current
        }
        _uiState.value = PaymentRenderUiState.Loading
    }

    // A token or a final status that arrived while loading already replaced the loader.
    private fun hideLoader() {
        if (_uiState.value is PaymentRenderUiState.Loading) _uiState.value = preLoadingState
    }

    fun onReset() {
        showErrors = false
        preLoadingState = PaymentRenderUiState.Config
        _uiState.value = PaymentRenderUiState.Config
    }

    override fun onCleared() {
        paymentConfirmation.abandon()
    }
}
