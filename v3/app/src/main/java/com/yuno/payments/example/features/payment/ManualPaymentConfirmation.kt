package com.yuno.payments.example.features.payment

import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.atomic.AtomicReference

/**
 * Stand-in for the call to your backend inside `TransactionController.createPayment`.
 * This app has no backend, so [await] suspends until the user confirms on screen that the
 * payment was created with the one-time token. In your app, call your backend instead.
 */
class ManualPaymentConfirmation {
    private val pending = AtomicReference<CompletableDeferred<Unit>?>(null)

    suspend fun await() {
        val confirmation = CompletableDeferred<Unit>()
        pending.getAndSet(confirmation)?.completeExceptionally(PaymentNotCreatedException())
        try {
            confirmation.await()
        } finally {
            pending.compareAndSet(confirmation, null)
        }
    }

    fun confirm() {
        pending.getAndSet(null)?.complete(Unit)
    }

    /**
     * Ends the wait when nobody is left to confirm. It fails with a regular exception on purpose:
     * the SDK then reports `INTERNAL_ERROR`, while a `CancellationException` would end the
     * transaction without calling `onStatus`.
     */
    fun abandon() {
        pending.getAndSet(null)?.completeExceptionally(PaymentNotCreatedException())
    }
}

class PaymentNotCreatedException : Exception("The payment was not created with the one-time token")
