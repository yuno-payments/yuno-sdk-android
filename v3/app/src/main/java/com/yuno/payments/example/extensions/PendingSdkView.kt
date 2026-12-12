package com.yuno.payments.example.extensions

import androidx.fragment.app.Fragment
import com.yuno.payments.sdk.api.models.TransactionProcess
import com.yuno.payments.sdk.api.models.TransactionViewStep

/**
 * What `TransactionController.showView` delivers, kept by the ViewModel only until an Activity
 * embeds it. The Fragment has not been attached yet, so nothing here references a screen.
 */
class PendingSdkView(
    val fragment: Fragment,
    val process: TransactionProcess,
    val step: TransactionViewStep,
)
