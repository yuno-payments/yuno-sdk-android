package com.yuno.payments.example.features.payment.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import com.yuno.payments.example.BuildConfig
import com.yuno.payments.example.extensions.oneTimeToken
import com.yuno.payments.example.extensions.toLogString
import com.yuno.payments.example.features.payment.ManualPaymentConfirmation
import com.yuno.payments.example.features.payment.showSdkLoader
import com.yuno.payments.sdk.api.TransactionController
import com.yuno.payments.sdk.api.models.TransactionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * UI states for the Checkout Lite flow.
 * Config -> user enters session info -> PaymentEntry -> user enters payment method
 * -> SDK returns OTT -> OttResult
 */
sealed interface CheckoutLiteUiState {
    object Config : CheckoutLiteUiState
    object PaymentEntry : CheckoutLiteUiState
    data class OttResult(val token: String) : CheckoutLiteUiState
}

class CheckoutLiteViewModel(
    private val sdkLoader: (isLoading: Boolean) -> Unit = ::showSdkLoader,
) : ViewModel() {
    private val paymentConfirmation = ManualPaymentConfirmation()

    private val _checkoutSession = MutableStateFlow(BuildConfig.YUNO_TEST_CHECKOUT_SESSION)
    val checkoutSession: StateFlow<String> = _checkoutSession.asStateFlow()

    private val _countryCode = MutableStateFlow(BuildConfig.YUNO_TEST_COUNTRY_CODE)
    val countryCode: StateFlow<String> = _countryCode.asStateFlow()

    private val _paymentMethodType = MutableStateFlow("")
    val paymentMethodType: StateFlow<String> = _paymentMethodType.asStateFlow()

    private val _vaultedToken = MutableStateFlow("")
    val vaultedToken: StateFlow<String> = _vaultedToken.asStateFlow()

    private val _uiState = MutableStateFlow<CheckoutLiteUiState>(CheckoutLiteUiState.Config)
    val uiState: StateFlow<CheckoutLiteUiState> = _uiState.asStateFlow()

    // The SDK keeps calling the controller it was started with, so the controller lives here: it
    // outlives the Activity when the screen is recreated and never references one.
    val controller: TransactionController = object : TransactionController {
        override suspend fun createPayment(token: Map<String, Any>) {
            createPaymentOnBackend(oneTimeToken = token.oneTimeToken())
        }

        override fun onStatus(status: TransactionStatus) {
            Log.d("CheckoutLite", "Payment ${status.toLogString()}")
            _uiState.value = CheckoutLiteUiState.Config
        }
    }

    // This example has no backend: it shows the token and waits until you tap Continue. The SDK
    // loader is switched off meanwhile so the token stays visible. In your app, call your backend.
    private suspend fun createPaymentOnBackend(oneTimeToken: String) {
        _uiState.value = CheckoutLiteUiState.OttResult(oneTimeToken)
        sdkLoader(false)
        paymentConfirmation.await()
        sdkLoader(true)
    }

    fun onCheckoutSessionChanged(value: String) {
        _checkoutSession.value = value
    }

    fun onCountryCodeChanged(value: String) {
        _countryCode.value = value
    }

    fun onSessionConfirmed() {
        _paymentMethodType.value = ""
        _vaultedToken.value = ""
        _uiState.value = CheckoutLiteUiState.PaymentEntry
    }

    fun onPaymentMethodTypeChanged(value: String) {
        _paymentMethodType.value = value
    }

    fun onVaultedTokenChanged(value: String) {
        _vaultedToken.value = value
    }

    fun onPaymentCreated() {
        paymentConfirmation.confirm()
    }

    fun onReset() {
        paymentConfirmation.abandon()
        _uiState.value = CheckoutLiteUiState.Config
    }

    override fun onCleared() {
        paymentConfirmation.abandon()
    }
}
