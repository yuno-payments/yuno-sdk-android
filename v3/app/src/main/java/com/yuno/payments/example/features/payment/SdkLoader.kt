package com.yuno.payments.example.features.payment

import com.yuno.payments.sdk.api.TransactionController

private object SdkDefaults : TransactionController

/**
 * Shows or hides the loader the SDK draws when `TransactionController.showLoading` is not
 * overridden. Only this example needs it, to keep the one-time token visible while it waits.
 */
internal fun showSdkLoader(isLoading: Boolean) {
    SdkDefaults.showLoading(isLoading)
}
