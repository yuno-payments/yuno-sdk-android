package com.yuno.payments.example.features.payment.ui

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yuno.payments.example.features.payment.viewmodel.CheckoutCompleteUiState
import com.yuno.payments.example.features.payment.viewmodel.CheckoutCompleteViewModel
import com.yuno.payments.example.ui.components.CreatePaymentHint
import com.yuno.payments.example.ui.components.OttResultPanel
import com.yuno.payments.example.ui.components.YunoButton
import com.yuno.payments.example.ui.components.YunoTextField
import com.yuno.payments.example.ui.components.YunoTonalButton

@Composable
fun CheckoutCompleteScreen(
    viewModel: CheckoutCompleteViewModel,
    paymentMethodListView: View?,
    onUpdateCheckoutSession: (checkoutSession: String, countryCode: String) -> Unit,
    onStartPayment: () -> Unit,
    onContinuePayment: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val checkoutSession by viewModel.checkoutSession.collectAsState()
    val countryCode by viewModel.countryCode.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Checkout Complete",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))

        // contentKey maps each state to its class so AnimatedContent only animates when the
        // state *type* changes (e.g., Config -> PaymentList), not when data within the same
        // state changes (e.g., isPayEnabled toggle in PaymentList). Without this, Compose may
        // fail to match the old and new states correctly, causing visual glitches.
        AnimatedContent(
            targetState = uiState,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            contentKey = { it::class },
            label = "checkout-complete-state",
            modifier = Modifier.weight(1f),
        ) { state ->
            when (state) {
                is CheckoutCompleteUiState.Config -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Configure your checkout session",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        YunoTextField(
                            value = checkoutSession,
                            onValueChange = viewModel::onCheckoutSessionChanged,
                            label = "Checkout Session",
                        )
                        YunoTextField(
                            value = countryCode,
                            onValueChange = viewModel::onCountryCodeChanged,
                            label = "Country Code",
                        )
                        YunoButton(
                            text = "Set Checkout Session",
                            onClick = { onUpdateCheckoutSession(checkoutSession, countryCode.uppercase()) },
                            enabled = checkoutSession.isNotBlank() && countryCode.isNotBlank(),
                        )
                    }
                }

                is CheckoutCompleteUiState.PaymentList -> {
                    // The SDK payment method list sizes itself to its content, so it is hosted
                    // with wrap-content height inside the scrollable area above the Pay button.
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Select a payment method",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        YunoTextField(
                            value = checkoutSession,
                            onValueChange = viewModel::onCheckoutSessionChanged,
                            label = "Checkout Session",
                        )
                        YunoTextField(
                            value = countryCode,
                            onValueChange = viewModel::onCountryCodeChanged,
                            label = "Country Code",
                        )
                        YunoTonalButton(
                            text = "Set Checkout Session",
                            onClick = { onUpdateCheckoutSession(checkoutSession, countryCode.uppercase()) },
                            enabled = checkoutSession.isNotBlank() && countryCode.isNotBlank(),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            paymentMethodListView?.let { listView ->
                                EmbeddedSdkView(view = listView, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        YunoButton(
                            text = "Pay",
                            onClick = onStartPayment,
                            enabled = state.isPayEnabled,
                        )
                    }
                }

                is CheckoutCompleteUiState.OttResult -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OttResultPanel(token = state.token)
                        CreatePaymentHint()
                        YunoTonalButton(
                            text = "Continue",
                            onClick = onContinuePayment,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun EmbeddedSdkView(view: View, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context -> FrameLayout(context) },
        update = { container ->
            if (view.parent !== container) {
                (view.parent as? ViewGroup)?.removeView(view)
                container.removeAllViews()
                container.addView(view)
            }
        },
    )
}
