package com.yuno.payments.example.features.payment.activities

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.yuno.payments.example.R
import com.yuno.payments.example.extensions.PendingSdkView
import com.yuno.payments.example.extensions.TransactionOutcome
import com.yuno.payments.example.extensions.toTransactionOutcome
import com.yuno.payments.example.features.payment.ui.PaymentRenderScreen
import com.yuno.payments.example.features.payment.viewmodel.PaymentRenderUiState
import com.yuno.payments.example.features.payment.viewmodel.PaymentRenderViewModel
import com.yuno.payments.example.ui.theme.YunoTheme
import com.yuno.payments.sdk.api.Transaction
import com.yuno.payments.sdk.api.TransactionConfig
import com.yuno.payments.sdk.api.models.PaymentMethodSelected
import com.yuno.payments.sdk.api.models.TransactionProcess

/**
 * Payment Render — the SDK payment form is embedded in a merchant-controlled layout. The showView()
 * override in PaymentRenderViewModel.controller is what tells the SDK to hand the form over instead
 * of opening its own screen.
 *
 * IMPORTANT: This Activity must extend AppCompatActivity (not ComponentActivity) because the SDK
 * delivers its form as a Fragment, committed into a FrameLayout via supportFragmentManager.
 *
 * IMPORTANT: The TransactionProcess only works with the Fragment instance it was delivered with,
 * and a recreated Activity restores another instance. This Activity therefore declares
 * android:configChanges in the manifest, and ends the transaction when it is recreated anyway.
 *
 * Flow: Transaction.start() -> showView() with the form Fragment -> merchant calls
 *       TransactionProcess.onSubmit() -> createPayment() delivers the one-time token -> create
 *       the payment on your backend and return -> the SDK settles the payment -> onStatus()
 *
 * The TransactionController belongs to the ViewModel (see PaymentRenderViewModel), which hands
 * the Fragment over to this Activity.
 */
class PaymentRenderActivity : AppCompatActivity() {
    private val viewModel: PaymentRenderViewModel by viewModels()
    private var transactionProcess: TransactionProcess? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // A form restored by the fragment manager has lost its TransactionProcess. Removing it
        // makes the SDK end that transaction with USER_CANCEL instead of leaving a dead form.
        if (savedInstanceState != null) removePaymentFragment()

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val pendingSdkView by viewModel.pendingSdkView.collectAsState()
            LaunchedEffect(pendingSdkView) { pendingSdkView?.let(::showSdkView) }
            LaunchedEffect(uiState) { onUiStateChanged(uiState) }
            YunoTheme {
                PaymentRenderScreen(
                    uiState = uiState,
                    checkoutSession = viewModel.checkoutSession,
                    countryCode = viewModel.countryCode,
                    paymentMethod = viewModel.paymentMethod,
                    showErrors = viewModel.showErrors,
                    onCheckoutSessionChange = viewModel::onCheckoutSessionChange,
                    onCountryCodeChange = viewModel::onCountryCodeChange,
                    onPaymentMethodChange = viewModel::onPaymentMethodChange,
                    onStartPayment = {
                        if (viewModel.validateAndStart()) {
                            startPaymentRenderFlow()
                        }
                    },
                    onSubmitPayment = { transactionProcess?.onSubmit() },
                    onContinuePayment = viewModel::onPaymentCreated,
                    onReset = viewModel::onReset,
                )
            }
        }
    }

    private fun startPaymentRenderFlow() {
        val config = TransactionConfig(
            countryCode = viewModel.countryCode.uppercase(),
            checkoutSession = viewModel.checkoutSession,
            controller = viewModel.controller,
        )
        Transaction(config).start(
            activity = this,
            paymentSelected = PaymentMethodSelected(type = viewModel.paymentMethod.uppercase()),
        )
    }

    // NOTE: The FrameLayout (R.id.payment_fragment_container) must ALWAYS be present in the
    // Compose hierarchy (see PaymentRenderScreen), or the fragment manager would not find it.
    private fun showSdkView(sdkView: PendingSdkView) {
        if (supportFragmentManager.isDestroyed) return
        transactionProcess = sdkView.process
        supportFragmentManager.beginTransaction()
            .replace(R.id.payment_fragment_container, sdkView.fragment)
            .commitAllowingStateLoss()
        viewModel.onSdkViewShown()
    }

    private fun onUiStateChanged(uiState: PaymentRenderUiState) {
        when (uiState) {
            is PaymentRenderUiState.OttReceived -> {
                removePaymentFragment()
                Toast.makeText(this, CREATE_PAYMENT_TOAST, Toast.LENGTH_LONG).show()
            }
            is PaymentRenderUiState.StatusResult -> {
                removePaymentFragment()
                showOutcome(uiState.status)
            }
            PaymentRenderUiState.Config,
            is PaymentRenderUiState.FragmentVisible,
            PaymentRenderUiState.Loading,
            -> Unit
        }
    }

    private fun showOutcome(status: String) {
        when (status.toTransactionOutcome()) {
            TransactionOutcome.SUCCEEDED -> {
                Toast.makeText(this, "Payment completed successfully!", Toast.LENGTH_LONG).show()
                Handler(Looper.getMainLooper()).postDelayed({ finish() }, 2000)
            }
            TransactionOutcome.CANCELED_BY_USER -> {
                Toast.makeText(this, "Payment canceled", Toast.LENGTH_SHORT).show()
                finish()
            }
            TransactionOutcome.FAILED ->
                Toast.makeText(this, "Payment failed. Please try again.", Toast.LENGTH_LONG).show()
            TransactionOutcome.PENDING ->
                Toast.makeText(this, "Payment is being processed", Toast.LENGTH_SHORT).show()
            TransactionOutcome.UNKNOWN -> Log.w("PaymentRender", "Unhandled payment status: $status")
        }
    }

    private fun removePaymentFragment() {
        transactionProcess = null
        if (supportFragmentManager.isDestroyed) return
        supportFragmentManager.findFragmentById(R.id.payment_fragment_container)?.let {
            supportFragmentManager.beginTransaction().remove(it).commitAllowingStateLoss()
        }
    }

    private companion object {
        const val CREATE_PAYMENT_TOAST =
            "Token received. Create the payment and tap Continue: the SDK waits a limited time before it ends " +
                "the transaction with INTERNAL_ERROR."
    }
}
