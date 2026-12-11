package com.yuno.payments.example.features.payment.activities

import android.os.Bundle
import android.view.View
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.yuno.payments.example.features.payment.ui.CheckoutCompleteScreen
import com.yuno.payments.example.features.payment.viewmodel.CheckoutCompleteUiState
import com.yuno.payments.example.features.payment.viewmodel.CheckoutCompleteViewModel
import com.yuno.payments.example.ui.theme.YunoTheme
import com.yuno.payments.sdk.api.Transaction
import com.yuno.payments.sdk.api.TransactionConfig
import com.yuno.payments.sdk.api.models.PaymentMethodType

/**
 * Checkout Complete — the SDK provides the payment method list as a View the merchant embeds in
 * its own layout, and the payment starts with the method the shopper selected in that list.
 *
 * Flow: Transaction.getPaymentMethodsViews() -> onPaymentSelected() -> Transaction.start()
 *       -> createPayment() delivers the one-time token -> create the payment on your backend and
 *       return -> the SDK settles the payment -> onStatus()
 *
 * The list and the payment use the same Transaction. Its configuration is frozen, so a new
 * checkout session needs a new Transaction.
 *
 * Both controllers belong to the ViewModel (see CheckoutCompleteViewModel), so the transaction
 * keeps reporting to the same objects when this Activity is recreated. The list View belongs to
 * the Activity instance that asked for it and is built again by the new one.
 */
class CheckoutCompleteActivity : AppCompatActivity() {
    private val viewModel: CheckoutCompleteViewModel by viewModels()
    private var transaction: Transaction? = null
    private var paymentMethodListView by mutableStateOf<View?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            LaunchedEffect(uiState, paymentMethodListView) {
                if (uiState is CheckoutCompleteUiState.PaymentList && paymentMethodListView == null) {
                    showPaymentMethods(viewModel.checkoutSession.value, viewModel.countryCode.value.uppercase())
                }
            }
            YunoTheme {
                CheckoutCompleteScreen(
                    viewModel = viewModel,
                    paymentMethodListView = paymentMethodListView,
                    onUpdateCheckoutSession = ::showPaymentMethods,
                    onStartPayment = ::startPayment,
                    onContinuePayment = viewModel::onPaymentCreated,
                )
            }
        }
    }

    private fun showPaymentMethods(checkoutSession: String, countryCode: String) {
        val config = TransactionConfig(
            countryCode = countryCode,
            checkoutSession = checkoutSession,
            controller = viewModel.controller,
            showStatusScreen = true,
        )
        val newTransaction = Transaction(config)
        transaction = newTransaction
        viewModel.onNewPaymentList()
        paymentMethodListView = newTransaction.getPaymentMethodsViews(
            host = this,
            types = listOf(PaymentMethodType.PaymentMethodList),
            controller = viewModel.paymentListController,
        )[PaymentMethodType.PaymentMethodList]
    }

    private fun startPayment() {
        val paymentSelected = viewModel.selectedPaymentMethod ?: return
        transaction?.start(activity = this, paymentSelected = paymentSelected)
    }
}
