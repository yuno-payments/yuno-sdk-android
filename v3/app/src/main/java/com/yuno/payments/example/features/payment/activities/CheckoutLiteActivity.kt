package com.yuno.payments.example.features.payment.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.yuno.payments.example.features.payment.ui.CheckoutLiteScreen
import com.yuno.payments.example.features.payment.viewmodel.CheckoutLiteViewModel
import com.yuno.payments.example.ui.theme.YunoTheme
import com.yuno.payments.sdk.api.Transaction
import com.yuno.payments.sdk.api.TransactionConfig
import com.yuno.payments.sdk.api.models.PaymentMethodSelected

/**
 * Checkout Lite — the merchant chooses the payment method and the SDK shows the form, any
 * additional step (3DS, redirect) and its own status screen.
 *
 * Flow: Transaction.start() -> createPayment() delivers the one-time token -> create the payment
 *       on your backend and return -> the SDK settles the payment -> onStatus()
 *
 * The TransactionController belongs to the ViewModel (see CheckoutLiteViewModel), so the
 * transaction keeps reporting to the same object when this Activity is recreated.
 */
class CheckoutLiteActivity : AppCompatActivity() {
    private val viewModel: CheckoutLiteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            YunoTheme {
                CheckoutLiteScreen(
                    viewModel = viewModel,
                    onStartPaymentLite = ::startPayment,
                    onContinuePayment = viewModel::onPaymentCreated,
                )
            }
        }
    }

    private fun startPayment(paymentMethodType: String, vaultedToken: String) {
        val config = TransactionConfig(
            countryCode = viewModel.countryCode.value.uppercase(),
            checkoutSession = viewModel.checkoutSession.value,
            controller = viewModel.controller,
            showStatusScreen = true,
        )
        Transaction(config).start(
            activity = this,
            paymentSelected = PaymentMethodSelected(
                type = paymentMethodType,
                vaultedToken = vaultedToken.ifBlank { null },
            ),
        )
    }
}
