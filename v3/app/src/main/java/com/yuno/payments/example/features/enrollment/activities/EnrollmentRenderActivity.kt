package com.yuno.payments.example.features.enrollment.activities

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
import com.yuno.payments.example.features.enrollment.ENROLLMENT_PAYMENT_METHOD_TYPE
import com.yuno.payments.example.features.enrollment.ui.EnrollmentRenderScreen
import com.yuno.payments.example.features.enrollment.viewmodel.EnrollmentRenderUiState
import com.yuno.payments.example.features.enrollment.viewmodel.EnrollmentRenderViewModel
import com.yuno.payments.example.ui.theme.YunoTheme
import com.yuno.payments.sdk.api.Transaction
import com.yuno.payments.sdk.api.TransactionConfig
import com.yuno.payments.sdk.api.models.PaymentMethodSelected
import com.yuno.payments.sdk.api.models.TransactionProcess

/**
 * Enrollment Render — the SDK enrollment form is embedded in a merchant-controlled layout. The
 * showView() override in EnrollmentRenderViewModel.controller is what tells the SDK to hand the
 * form over instead of opening its own screen.
 *
 * IMPORTANT: This Activity must extend AppCompatActivity (not ComponentActivity) because the SDK
 * delivers its form as a Fragment, committed into a FrameLayout via supportFragmentManager.
 *
 * IMPORTANT: The TransactionProcess only works with the Fragment instance it was delivered with,
 * and a recreated Activity restores another instance. This Activity therefore declares
 * android:configChanges in the manifest, and ends the transaction when it is recreated anyway.
 *
 * Flow: Transaction.start() -> showView() with the form Fragment -> merchant calls
 *       TransactionProcess.onSubmit() -> onStatus()
 *
 * The TransactionController belongs to the ViewModel (see EnrollmentRenderViewModel), which
 * hands the Fragment over to this Activity.
 */
class EnrollmentRenderActivity : AppCompatActivity() {
    private val viewModel: EnrollmentRenderViewModel by viewModels()
    private var transactionProcess: TransactionProcess? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // A form restored by the fragment manager has lost its TransactionProcess. Removing it
        // makes the SDK end that transaction with USER_CANCEL instead of leaving a dead form.
        if (savedInstanceState != null) removeEnrollmentFragment()

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val pendingSdkView by viewModel.pendingSdkView.collectAsState()
            LaunchedEffect(pendingSdkView) { pendingSdkView?.let(::showSdkView) }
            LaunchedEffect(uiState) { onUiStateChanged(uiState) }
            YunoTheme {
                EnrollmentRenderScreen(
                    uiState = uiState,
                    customerSession = viewModel.customerSession,
                    countryCode = viewModel.countryCode,
                    showErrors = viewModel.showErrors,
                    onCustomerSessionChange = viewModel::onCustomerSessionChange,
                    onCountryCodeChange = viewModel::onCountryCodeChange,
                    onStartEnrollment = {
                        if (viewModel.validateAndStart()) {
                            startEnrollmentRenderFlow()
                        }
                    },
                    onSubmit = { transactionProcess?.onSubmit() },
                    onReset = viewModel::onReset,
                )
            }
        }
    }

    private fun startEnrollmentRenderFlow() {
        val config = TransactionConfig(
            countryCode = viewModel.countryCode.uppercase(),
            customerSession = viewModel.customerSession,
            controller = viewModel.controller,
        )
        Transaction(config).start(
            activity = this,
            paymentSelected = PaymentMethodSelected(type = ENROLLMENT_PAYMENT_METHOD_TYPE),
        )
    }

    // NOTE: The FrameLayout (R.id.enrollment_fragment_container) must ALWAYS be present in the
    // Compose hierarchy (see EnrollmentRenderScreen), or the fragment manager would not find it.
    private fun showSdkView(sdkView: PendingSdkView) {
        if (supportFragmentManager.isDestroyed) return
        transactionProcess = sdkView.process
        supportFragmentManager.beginTransaction()
            .replace(R.id.enrollment_fragment_container, sdkView.fragment)
            .commitAllowingStateLoss()
        viewModel.onSdkViewShown()
    }

    private fun onUiStateChanged(uiState: EnrollmentRenderUiState) {
        if (uiState !is EnrollmentRenderUiState.StatusResult) return
        removeEnrollmentFragment()
        showOutcome(uiState.status)
    }

    private fun showOutcome(status: String) {
        when (status.toTransactionOutcome()) {
            TransactionOutcome.SUCCEEDED -> {
                Toast.makeText(this, "Payment method enrolled successfully!", Toast.LENGTH_LONG).show()
                Handler(Looper.getMainLooper()).postDelayed({ finish() }, 2000)
            }
            TransactionOutcome.CANCELED_BY_USER -> {
                Toast.makeText(this, "Enrollment canceled", Toast.LENGTH_SHORT).show()
                finish()
            }
            TransactionOutcome.FAILED ->
                Toast.makeText(this, "Enrollment failed. Please try again.", Toast.LENGTH_LONG).show()
            TransactionOutcome.PENDING ->
                Toast.makeText(this, "Enrollment is being processed", Toast.LENGTH_SHORT).show()
            TransactionOutcome.UNKNOWN -> Log.w("EnrollmentRender", "Unhandled enrollment status: $status")
        }
    }

    private fun removeEnrollmentFragment() {
        transactionProcess = null
        if (supportFragmentManager.isDestroyed) return
        supportFragmentManager.findFragmentById(R.id.enrollment_fragment_container)?.let {
            supportFragmentManager.beginTransaction().remove(it).commitAllowingStateLoss()
        }
    }
}
