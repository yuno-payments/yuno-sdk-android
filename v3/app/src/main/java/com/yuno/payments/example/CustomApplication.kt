package com.yuno.payments.example

import android.app.Application
import com.yuno.payments.sdk.api.SdkPayments

class CustomApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SdkPayments.initialize(this, BuildConfig.YUNO_TEST_API_KEY.ifBlank { "YOUR_API_KEY" })
    }
}
