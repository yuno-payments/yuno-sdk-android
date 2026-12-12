package com.yuno.payments.example.features.enrollment.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import com.yuno.payments.example.extensions.toLogString
import com.yuno.payments.sdk.api.TransactionController
import com.yuno.payments.sdk.api.models.TransactionStatus

class EnrollmentLiteViewModel : ViewModel() {
    // The SDK keeps calling the controller it was started with, so the controller lives here: it
    // outlives the Activity when the screen is recreated and never references one.
    val controller: TransactionController = object : TransactionController {
        override fun onStatus(status: TransactionStatus) {
            Log.d("EnrollmentLite", "Enrollment ${status.toLogString()}")
        }
    }
}
