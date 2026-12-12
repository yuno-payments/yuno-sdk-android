package com.yuno.payments.example.features.enrollment.activities

import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.yuno.payments.example.BuildConfig
import com.yuno.payments.example.features.enrollment.ENROLLMENT_PAYMENT_METHOD_TYPE
import com.yuno.payments.example.features.enrollment.ui.EnrollmentLiteScreen
import com.yuno.payments.example.features.enrollment.viewmodel.EnrollmentLiteViewModel
import com.yuno.payments.example.ui.theme.YunoTheme
import com.yuno.payments.sdk.api.Transaction
import com.yuno.payments.sdk.api.TransactionConfig
import com.yuno.payments.sdk.api.models.PaymentMethodSelected

/**
 * Enrollment Lite — the simplest enrollment flow: the same Transaction used for payments,
 * configured with a customer session. The SDK shows the form and its own status screen.
 *
 * This Activity also supports deep link enrollment via the URI scheme:
 *   yuno://www.y.uno/enrollment?customerSession=XXX
 * (Declared in AndroidManifest.xml as an intent filter.)
 *
 * The TransactionController belongs to the ViewModel (see EnrollmentLiteViewModel), so the
 * transaction keeps reporting to the same object when this Activity is recreated.
 */
class EnrollmentLiteActivity : AppCompatActivity() {
    private val viewModel: EnrollmentLiteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            intent.data?.let(::startEnrollmentFromDeeplink)
        }

        setContent {
            YunoTheme {
                EnrollmentLiteScreen(
                    initialCustomerSession = BuildConfig.YUNO_TEST_CUSTOMER_SESSION,
                    initialCountryCode = BuildConfig.YUNO_TEST_COUNTRY_CODE,
                    onStartEnrollment = { customerSession, countryCode ->
                        enrollmentTransaction(customerSession, countryCode).start(
                            activity = this,
                            paymentSelected = PaymentMethodSelected(type = ENROLLMENT_PAYMENT_METHOD_TYPE),
                        )
                    },
                )
            }
        }
    }

    // Transaction.handleDeeplink() reads the customer session from the URL and starts the
    // enrollment. It returns false when the SDK does not recognize the URL.
    // IMPORTANT: Anyone can open this link with any customer session. Before starting, a real app
    // checks that the session belongs to the signed-in shopper and takes the country from its
    // own state instead of BuildConfig.
    private fun startEnrollmentFromDeeplink(uri: Uri) {
        val customerSession = uri.getQueryParameter("customerSession")
        val isEnrollmentLink = uri.scheme == "yuno" && uri.host == "www.y.uno" && uri.path == "/enrollment"
        if (!isEnrollmentLink || customerSession.isNullOrBlank()) return

        val handled = enrollmentTransaction(customerSession, BuildConfig.YUNO_TEST_COUNTRY_CODE.uppercase())
            .handleDeeplink(activity = this, uri = uri)
        Log.d("EnrollmentLite", "Enrollment deep link handled by the SDK: $handled")
    }

    private fun enrollmentTransaction(customerSession: String, countryCode: String): Transaction =
        Transaction(
            TransactionConfig(
                countryCode = countryCode,
                customerSession = customerSession,
                controller = viewModel.controller,
                showStatusScreen = true,
            ),
        )
}
