package com.yuno.payments.example.testing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeout

private const val AWAIT_TIMEOUT_MS = 2_000L

/** Registers the ViewModel in the store, so that clearing the store closes it as a finished screen does. */
internal inline fun <reified VM : ViewModel> ViewModelStore.viewModel(crossinline create: () -> VM): VM {
    val factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = create() as T
    }
    return ViewModelProvider(this, factory)[VM::class.java]
}

/** Runs [block] up to its first suspension point and captures how it ends instead of failing the test. */
internal fun CoroutineScope.startCapturing(block: suspend () -> Unit): Deferred<Result<Unit>> =
    async(start = CoroutineStart.UNDISPATCHED) { runCatching { block() } }

internal suspend fun Deferred<Result<Unit>>.awaitOutcome(): Result<Unit> = withTimeout(AWAIT_TIMEOUT_MS) { await() }
