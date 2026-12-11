package com.yuno.payments.example.features.enrollment.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import com.yuno.payments.example.BuildConfig
import com.yuno.payments.example.extensions.PendingSdkView
import com.yuno.payments.example.extensions.toLogString
import com.yuno.payments.sdk.api.TransactionController
import com.yuno.payments.sdk.api.models.TransactionProcess
import com.yuno.payments.sdk.api.models.TransactionStatus
import com.yuno.payments.sdk.api.models.TransactionViewStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * UI states for the Enrollment Render flow.
 * Config -> user enters session info -> FragmentVisible (SDK fragment shown)
 * -> StatusResult (final enrollment status)
 * Loading is a transient overlay state shown during SDK processing.
 *
 * While the SDK form is embedded, the merchant provides the "Submit" button and calls
 * TransactionProcess.onSubmit().
 */
sealed interface EnrollmentRenderUiState {
    object Config : EnrollmentRenderUiState
    object FragmentVisible : EnrollmentRenderUiState
    object Loading : EnrollmentRenderUiState
    data class StatusResult(val status: String) : EnrollmentRenderUiState
}

class EnrollmentRenderViewModel : ViewModel() {
    var customerSession by mutableStateOf(BuildConfig.YUNO_TEST_CUSTOMER_SESSION)
        private set
    var countryCode by mutableStateOf(BuildConfig.YUNO_TEST_COUNTRY_CODE)
        private set
    var showErrors by mutableStateOf(false)
        private set

    private val _uiState = MutableStateFlow<EnrollmentRenderUiState>(EnrollmentRenderUiState.Config)
    val uiState: StateFlow<EnrollmentRenderUiState> = _uiState.asStateFlow()

    private val _pendingSdkView = MutableStateFlow<PendingSdkView?>(null)
    val pendingSdkView: StateFlow<PendingSdkView?> = _pendingSdkView.asStateFlow()

    // What was on screen before the loader, to go back to it when the SDK hides the loader.
    private var preLoadingState: EnrollmentRenderUiState = EnrollmentRenderUiState.Config

    // The SDK keeps calling the controller it was started with, so the controller lives here: it
    // outlives the Activity when the screen is recreated and never references one.
    val controller: TransactionController = object : TransactionController {
        override fun showView(view: Fragment, process: TransactionProcess, step: TransactionViewStep) {
            _pendingSdkView.value = PendingSdkView(fragment = view, process = process, step = step)
            _uiState.value = EnrollmentRenderUiState.FragmentVisible
        }

        override fun showLoading(isLoading: Boolean) {
            onLoading(isLoading)
        }

        override fun onStatus(status: TransactionStatus) {
            Log.d("EnrollmentRender", "Enrollment ${status.toLogString()}")
            _pendingSdkView.value = null
            _uiState.value = EnrollmentRenderUiState.StatusResult(status.status)
        }
    }

    fun onCustomerSessionChange(value: String) {
        customerSession = value
    }

    fun onCountryCodeChange(value: String) {
        countryCode = value
    }

    /** Validates fields and sets showErrors. Returns true if Activity should proceed. */
    fun validateAndStart(): Boolean {
        showErrors = true
        return customerSession.isNotBlank() && countryCode.isNotBlank()
    }

    fun onSdkViewShown() {
        _pendingSdkView.value = null
    }

    // In 3.3.0 the SDK invokes the controller on the main thread, so these transitions never race.
    private fun onLoading(isLoading: Boolean) {
        if (isLoading) showLoader() else hideLoader()
    }

    // A second showLoading(true) must not save Loading as the state to go back to.
    private fun showLoader() {
        val current = _uiState.value
        if (current is EnrollmentRenderUiState.Loading) return
        preLoadingState = current
        _uiState.value = EnrollmentRenderUiState.Loading
    }

    // A final status that arrived while loading already replaced the loader.
    private fun hideLoader() {
        if (_uiState.value is EnrollmentRenderUiState.Loading) _uiState.value = preLoadingState
    }

    fun onReset() {
        showErrors = false
        preLoadingState = EnrollmentRenderUiState.Config
        _uiState.value = EnrollmentRenderUiState.Config
    }
}
