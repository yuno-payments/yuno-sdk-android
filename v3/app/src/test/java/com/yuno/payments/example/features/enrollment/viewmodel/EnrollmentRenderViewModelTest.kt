package com.yuno.payments.example.features.enrollment.viewmodel

import androidx.fragment.app.Fragment
import com.yuno.payments.sdk.api.models.TransactionProcess
import com.yuno.payments.sdk.api.models.TransactionStatus
import com.yuno.payments.sdk.api.models.TransactionViewStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class EnrollmentRenderViewModelTest {
    private val viewModel = EnrollmentRenderViewModel()
    private val controller = viewModel.controller
    private val form = Fragment()
    private val process = object : TransactionProcess {
        override fun onSubmit() = Unit
    }

    @Test
    fun `the view the SDK delivers waits for an Activity until it is shown`() {
        controller.showView(form, process, TransactionViewStep.FORM)

        assertSame(form, viewModel.pendingSdkView.value?.fragment)
        assertSame(process, viewModel.pendingSdkView.value?.process)
        assertEquals(EnrollmentRenderUiState.FragmentVisible, viewModel.uiState.value)

        viewModel.onSdkViewShown()

        assertNull(viewModel.pendingSdkView.value)
    }

    @Test
    fun `hiding the loader goes back to what was on screen before it`() {
        controller.showView(form, process, TransactionViewStep.FORM)

        controller.showLoading(true)
        assertEquals(EnrollmentRenderUiState.Loading, viewModel.uiState.value)
        controller.showLoading(false)

        assertEquals(EnrollmentRenderUiState.FragmentVisible, viewModel.uiState.value)
    }

    @Test
    fun `showing the loader twice still goes back to what was on screen before the first one`() {
        controller.showLoading(true)
        controller.showLoading(true)
        controller.showLoading(false)

        assertEquals(EnrollmentRenderUiState.Config, viewModel.uiState.value)
    }

    @Test
    fun `the final status replaces the loader, drops the pending view and survives the loader being hidden`() {
        controller.showView(form, process, TransactionViewStep.FORM)
        controller.showLoading(true)

        controller.onStatus(TransactionStatus(status = "ENROLLED"))
        controller.showLoading(false)

        assertNull(viewModel.pendingSdkView.value)
        assertEquals(EnrollmentRenderUiState.StatusResult("ENROLLED"), viewModel.uiState.value)
    }

    @Test
    fun `trying again after a failure starts from the configuration`() {
        controller.showLoading(true)
        controller.onStatus(TransactionStatus(status = "DECLINED"))

        viewModel.onReset()
        controller.showLoading(false)

        assertEquals(EnrollmentRenderUiState.Config, viewModel.uiState.value)
    }
}
