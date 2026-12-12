package com.yuno.payments.example.features.payment.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import com.yuno.payments.example.BuildConfig
import com.yuno.payments.example.extensions.oneTimeToken
import com.yuno.payments.example.extensions.toLogString
import com.yuno.payments.example.features.payment.ManualPaymentConfirmation
import com.yuno.payments.example.features.payment.showSdkLoader
import com.yuno.payments.sdk.api.PaymentListController
import com.yuno.payments.sdk.api.TransactionController
import com.yuno.payments.sdk.api.models.PaymentMethodSelected
import com.yuno.payments.sdk.api.models.SelectionSource
import com.yuno.payments.sdk.api.models.TransactionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * UI states for the Checkout Complete flow.
 * Uses a sealed interface so the screen can render different layouts per state.
 * Field values (checkoutSession, countryCode) are held in the ViewModel as separate StateFlows
 * because they persist across state transitions (e.g., visible in both Config and PaymentList).
 */
sealed interface CheckoutCompleteUiState {
    object Config : CheckoutCompleteUiState
    data class PaymentList(val isPayEnabled: Boolean) : CheckoutCompleteUiState
    data class OttResult(val token: String) : CheckoutCompleteUiState
}

class CheckoutCompleteViewModel(
    private val sdkLoader: (isLoading: Boolean) -> Unit = ::showSdkLoader,
) : ViewModel() {
    private val paymentConfirmation = ManualPaymentConfirmation()

    private val _checkoutSession = MutableStateFlow(BuildConfig.YUNO_TEST_CHECKOUT_SESSION)
    val checkoutSession: StateFlow<String> = _checkoutSession.asStateFlow()

    private val _countryCode = MutableStateFlow(BuildConfig.YUNO_TEST_COUNTRY_CODE)
    val countryCode: StateFlow<String> = _countryCode.asStateFlow()

    private val _uiState = MutableStateFlow<CheckoutCompleteUiState>(CheckoutCompleteUiState.Config)
    val uiState: StateFlow<CheckoutCompleteUiState> = _uiState.asStateFlow()

    var selectedPaymentMethod: PaymentMethodSelected? = null
        private set

    // The SDK keeps calling the controllers it was given, so they live here: they outlive the
    // Activity when the screen is recreated and never reference one.
    val controller: TransactionController = object : TransactionController {
        override suspend fun createPayment(token: Map<String, Any>) {
            createPaymentOnBackend(oneTimeToken = token.oneTimeToken())
        }

        override fun onStatus(status: TransactionStatus) {
            Log.d("CheckoutComplete", "Payment ${status.toLogString()}")
            selectedPaymentMethod = null
            _uiState.value = CheckoutCompleteUiState.PaymentList(isPayEnabled = false)
        }
    }

    // The SDK also reports the selections it makes on its own (SelectionSource.AUTO). Only a
    // selection made by the shopper enables the Pay button.
    val paymentListController: PaymentListController = object : PaymentListController {
        override fun onPaymentSelected(paymentSelected: PaymentMethodSelected) {
            selectedPaymentMethod = paymentSelected
            onPaymentSelectionChanged(isSelected = paymentSelected.selectionSource == SelectionSource.USER)
        }
    }

    // This example has no backend: it shows the token and waits until you tap Continue. The SDK
    // loader is switched off meanwhile so the token stays visible. In your app, call your backend.
    private suspend fun createPaymentOnBackend(oneTimeToken: String) {
        _uiState.value = CheckoutCompleteUiState.OttResult(oneTimeToken)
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

    // A new list reports its own selection, so whatever the previous one selected no longer counts.
    fun onNewPaymentList() {
        selectedPaymentMethod = null
        _uiState.value = CheckoutCompleteUiState.PaymentList(isPayEnabled = false)
    }

    // The SDK list is a View that outlives the PaymentList state, so a selection reported
    // while another state is on screen must not replace it.
    private fun onPaymentSelectionChanged(isSelected: Boolean) {
        _uiState.update { state ->
            if (state is CheckoutCompleteUiState.PaymentList) state.copy(isPayEnabled = isSelected) else state
        }
    }

    fun onPaymentCreated() {
        paymentConfirmation.confirm()
    }

    override fun onCleared() {
        paymentConfirmation.abandon()
    }
}
