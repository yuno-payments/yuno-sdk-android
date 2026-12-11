# Yuno SDK Android 3.x - Example App

![Kotlin](https://img.shields.io/badge/Kotlin-1.8.0-blue?logo=kotlin)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-1.5.4-green?logo=jetpackcompose)
![Min SDK](https://img.shields.io/badge/Min%20SDK-23-yellow)
![Target SDK](https://img.shields.io/badge/Target%20SDK-35-brightgreen)
![Yuno SDK](https://img.shields.io/badge/Yuno%20SDK-3.3.0-purple)

An Android example app that integrates the **Yuno Payments SDK 3.x**: checkout (Lite, Complete and Render) and enrollment (Lite and Render).

> **3.x is a major release.** It is **not** API-compatible with the 2.x line: `startCheckout`, `startPayment`, `startPaymentLite`, `continuePayment`, `startEnrollment` and the render listeners were replaced by a single `Transaction`. The 2.x example app and its guide live at the [root of this repository](../README.md).

This folder is a standalone Gradle project. Open `v3/` in Android Studio, not the repository root.

---

## Table of Contents

- [Requirements](#requirements)
- [Run the example](#run-the-example)
- [Add the SDK to your project](#add-the-sdk-to-your-project)
- [How it works](#how-it-works)
  - [Before you start](#before-you-start)
  - [How a payment flows](#how-a-payment-flows)
  - [How an enrollment flows](#how-an-enrollment-flows)
- [Usage](#usage)
  - [Initialize](#initialize)
  - [Transaction controller](#transaction-controller)
  - [Payment](#payment)
  - [Create the payment](#create-the-payment)
  - [Enrollment](#enrollment)
  - [Deeplinks](#deeplinks)
  - [Status](#status)
- [Moving from 2.x](#moving-from-2x)
- [Not covered by this example](#not-covered-by-this-example)

---

## Requirements

This example builds with:

| Requirement | Version |
|---|---|
| `minSdkVersion` | 23 |
| `compileSdk` / `targetSdk` | 35 |
| Java | 17 |
| Android Gradle Plugin | 8.4.0 |
| Kotlin Gradle Plugin | 1.8.0 |
| Gradle wrapper | 8.10 |
| AndroidX | Required |

## Run the example

1. Set your public API key as `test.api_key` in `v3/local.properties` (git-ignored; read in debug builds only, release builds never embed it). [`CustomApplication.kt`](app/src/main/java/com/yuno/payments/example/CustomApplication.kt) reads it and falls back to the `YOUR_API_KEY` placeholder when it is missing, so you can also replace that placeholder.
2. Create a checkout session (payments) or a customer session (enrollment) from your backend; see [Before you start](#before-you-start). Type them in the app, or pre-fill them in the same `v3/local.properties`. Without that file the fields start empty and the app still builds:

```properties
test.api_key="your-public-api-key"
test.checkout_session="your-checkout-session"
test.customer_session="your-customer-session"
test.countryCode="CO"
```

3. Build and install:

```bash
cd v3
./gradlew :app:assembleDebug
./gradlew installDebug
```

The app installs as `com.yuno.payments.example.v3` ("Yuno SDK 3.x Example"), so it can sit next to the 2.x example on the same device.

The app has no backend. In the payment flows it shows the one-time token on screen; create the payment with that token from your backend (or any API client) and tap **Continue**. Have the request ready: the SDK waits a limited time for the payment to be created, and after that the transaction ends with an `INTERNAL_ERROR` status.

## Add the SDK to your project

Add the repository:

```Gradle
maven { url "https://yunopayments.jfrog.io/artifactory/snapshots-libs-release" }
```

Add the dependency:

```Gradle
implementation 'com.yuno.payments:android-sdk:3.3.0'
```

## How it works

### Before you start

The SDK never sees your private keys. Two things come from your backend, created with the Yuno API:

| You want to | Your backend creates | The app receives |
|---|---|---|
| Take a payment | A [checkout session](https://docs.y.uno/reference/checkout-sessions/create-checkout-session) | `checkoutSession` |
| Save a payment method | A [customer session](https://docs.y.uno/reference/customer-sessions-enrollment/create-customer-session) | `customerSession` |

The app only holds your **public** API key, the session and the country code of the session.

### How a payment flows

```mermaid
sequenceDiagram
    participant B as Your backend
    participant A as Your app
    participant S as Yuno SDK
    participant Y as Yuno API
    B->>Y: Create checkout session
    B-->>A: checkoutSession
    A->>S: Transaction(config).start(activity, paymentSelected)
    Note over S: The shopper fills in and submits the form
    S->>A: createPayment(token)
    A->>B: One-time token
    B->>Y: Create payment
    B-->>A: Payment created
    A-->>S: createPayment returns
    Note over S: 3DS, redirects and other steps, if the payment needs them
    S->>A: onStatus(status)
```

1. Your backend creates a checkout session and hands it to the app.
2. The app builds a `Transaction` with that session and calls `start` with the payment method. Which method depends on the mode: you already know it ([Lite](#lite-you-choose-the-payment-method)), the shopper picks it from the SDK list ([Complete](#complete-the-sdk-payment-method-list)), or either one with the form embedded in your layout ([Render](#render-embed-the-form-in-your-layout)).
3. The SDK shows the form. When the shopper submits it, the SDK calls `createPayment` with a one-time token.
4. The app sends that token to your backend, which [creates the payment](https://docs.y.uno/reference/payments/create-payment). The app returns from `createPayment` once the payment exists.
5. The SDK takes over again: it shows any extra step the payment needs (3DS, a redirect, a QR code) and reads the result.
6. The SDK calls `onStatus` with the final status. That is the end of the transaction.

There is no "continue payment" call: step 5 starts by itself when `createPayment` returns.

### How an enrollment flows

1. Your backend creates a customer session and hands it to the app.
2. The app builds a `Transaction` with that session and calls `start` with the payment method type to save.
3. The SDK shows the form and any extra step, and saves the payment method. `createPayment` is never called.
4. The SDK calls `onStatus` with the final status (`ENROLLED` on success).

## Usage

### Initialize

Initialize the SDK once with your public API key, in your `Application`:

```kotlin
class CustomApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SdkPayments.initialize(this, BuildConfig.YUNO_TEST_API_KEY.ifBlank { "YOUR_API_KEY" })
    }
}
```

`BuildConfig.YUNO_TEST_API_KEY` is the `test.api_key` of `v3/local.properties` in debug builds and empty in release builds; it only exists so the example runs without editing code. In your app, pass your public API key.

### Transaction controller

Every payment and enrollment runs through a `Transaction` and reports back through a `TransactionController`. Every method of the controller has a default implementation, so you override only what you need:

| Method | When you override it | When you do not |
|---|---|---|
| `onStatus(status)` | You receive the final status of the transaction. | The status is delivered nowhere. Always override it. |
| `createPayment(token)` | You create the payment on your backend with the one-time token. | The SDK creates the payment itself, which needs a checkout session created for it (see [Create the payment](#create-the-payment)). |
| `showView(view, process, step)` | You embed the SDK form in your own layout (Render). | The SDK opens the form in its own screen. |
| `showLoading(isLoading)` | You draw your own loader. | The SDK shows its own loader: full-screen, or the loader of the payment method list while that list is embedded in your screen. |
| `onInstallmentSelected(installment)` | You are told which installment the shopper picked. | Nothing happens; the selection travels with the payment either way. |

The session, the country and the controller go in a `TransactionConfig`. There is one constructor for payments (`checkoutSession`) and one for enrollments (`customerSession`). The configuration is frozen: use a new `Transaction` for a new session.

In 3.3.0 the SDK invokes the controller on the main thread.

#### Where the controller lives

The SDK calls the controller you passed in the `TransactionConfig` until the transaction ends. When the Activity you passed to `start` is recreated (a rotation, a dark mode or language change), the SDK moves its own screens to the new instance, but it keeps calling the same controller. A controller that is the Activity itself would therefore receive the token and the status in an instance that no longer exists.

In this example every controller is an object owned by the screen's `ViewModel`, which survives the recreation and references no Activity. This is the one of [`CheckoutLiteViewModel`](app/src/main/java/com/yuno/payments/example/features/payment/viewmodel/CheckoutLiteViewModel.kt):

```kotlin
    val controller: TransactionController = object : TransactionController {
        override suspend fun createPayment(token: Map<String, Any>) {
            createPaymentOnBackend(oneTimeToken = token.oneTimeToken())
        }

        override fun onStatus(status: TransactionStatus) {
            Log.d("CheckoutLite", "Payment ${status.toLogString()}")
            _uiState.value = CheckoutLiteUiState.Config
        }
    }
```

The Activities only start the transaction and render the state the `ViewModel` exposes.

### Payment

#### Lite: you choose the payment method

[`CheckoutLiteActivity`](app/src/main/java/com/yuno/payments/example/features/payment/activities/CheckoutLiteActivity.kt) starts the payment with a payment method type (and optionally a vaulted token) it already knows. The SDK shows the form, any additional step (3DS, redirect) and, with `showStatusScreen = true`, its own status screen.

```kotlin
    private fun startPayment(paymentMethodType: String, vaultedToken: String) {
        val config = TransactionConfig(
            countryCode = viewModel.countryCode.value.uppercase(),
            checkoutSession = viewModel.checkoutSession.value,
            controller = viewModel.controller,
            showStatusScreen = true,
        )
        Transaction(config).start(
            activity = this,
            paymentSelected = PaymentMethodSelected(
                type = paymentMethodType,
                vaultedToken = vaultedToken.ifBlank { null },
            ),
        )
    }
```

#### Complete: the SDK payment method list

[`CheckoutCompleteActivity`](app/src/main/java/com/yuno/payments/example/features/payment/activities/CheckoutCompleteActivity.kt) asks the SDK for the payment method list as a `View`, embeds it in its own layout and starts the payment with the method the shopper selected. The list and the payment use the same `Transaction`. The `View` belongs to the Activity instance that asked for it, so a recreated Activity asks for it again.

```kotlin
    private fun showPaymentMethods(checkoutSession: String, countryCode: String) {
        val config = TransactionConfig(
            countryCode = countryCode,
            checkoutSession = checkoutSession,
            controller = viewModel.controller,
            showStatusScreen = true,
        )
        val newTransaction = Transaction(config)
        transaction = newTransaction
        viewModel.onNewPaymentList()
        paymentMethodListView = newTransaction.getPaymentMethodsViews(
            host = this,
            types = listOf(PaymentMethodType.PaymentMethodList),
            controller = viewModel.paymentListController,
        )[PaymentMethodType.PaymentMethodList]
    }

    private fun startPayment() {
        val paymentSelected = viewModel.selectedPaymentMethod ?: return
        transaction?.start(activity = this, paymentSelected = paymentSelected)
    }
```

Selections arrive through a `PaymentListController`, which the `ViewModel` owns as well. The SDK also reports the selections it makes on its own, so check `selectionSource` before enabling your Pay button:

```kotlin
    val paymentListController: PaymentListController = object : PaymentListController {
        override fun onPaymentSelected(paymentSelected: PaymentMethodSelected) {
            selectedPaymentMethod = paymentSelected
            onPaymentSelectionChanged(isSelected = paymentSelected.selectionSource == SelectionSource.USER)
        }
    }
```

The list sizes itself to its content. In Compose, host it with an `AndroidView`:

```kotlin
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
```

#### Render: embed the form in your layout

[`PaymentRenderViewModel`](app/src/main/java/com/yuno/payments/example/features/payment/viewmodel/PaymentRenderViewModel.kt) overrides `showView`, which is what tells the SDK to hand the form over as a `Fragment` instead of opening its own screen. The controller keeps the `Fragment` only until an Activity is there to embed it:

```kotlin
        override fun showView(view: Fragment, process: TransactionProcess, step: TransactionViewStep) {
            _pendingSdkView.value = PendingSdkView(fragment = view, process = process, step = step)
            _uiState.value = PaymentRenderUiState.FragmentVisible(step)
        }
```

[`PaymentRenderActivity`](app/src/main/java/com/yuno/payments/example/features/payment/activities/PaymentRenderActivity.kt) commits it into its layout and tells the `ViewModel`, which then drops its reference. The Activity must extend `AppCompatActivity` to commit the `Fragment`:

```kotlin
    private fun showSdkView(sdkView: PendingSdkView) {
        if (supportFragmentManager.isDestroyed) return
        transactionProcess = sdkView.process
        supportFragmentManager.beginTransaction()
            .replace(R.id.payment_fragment_container, sdkView.fragment)
            .commitAllowingStateLoss()
        viewModel.onSdkViewShown()
    }
```

`step` is `FORM` for the input form and `ACTION` for a screen the SDK draws after the payment is created, such as a QR code. 3DS challenges and redirects are always shown full-screen by the SDK.

Your own button submits the embedded view through the `TransactionProcess` received in `showView`:

```kotlin
                    onSubmitPayment = { transactionProcess?.onSubmit() },
```

A Render integration usually draws its own loader as well:

```kotlin
        override fun showLoading(isLoading: Boolean) {
            onLoading(isLoading)
        }
```

**Recreating the Activity while the form is embedded.** The `TransactionProcess` only works with the `Fragment` instance it was delivered with. A recreated Activity restores another instance of that `Fragment`, so your submit button would stop working. The two Render Activities of the example therefore declare the configuration changes they handle themselves, and are not recreated by a rotation, a dark mode switch or a window resize:

```xml
            android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout|uiMode"
```

Any other recreation (a language or font size change, or the system destroying the Activity in the background) is a limit of the embedded form: the example removes the restored `Fragment`, and the SDK ends that transaction with `USER_CANCEL`. The Lite and Complete flows have no such limit, because the SDK shows the form in its own screen.

### Create the payment

When the shopper submits the form, the SDK calls `createPayment` with the one-time token payload. Send the token to your backend, create the payment there, and return:

```kotlin
        override suspend fun createPayment(token: Map<String, Any>) {
            createPaymentOnBackend(oneTimeToken = token.oneTimeToken())
        }
```

`createPayment` is a `suspend` function: the SDK shows its loader while it runs and waits for it to return. When it returns, the SDK settles the payment (3DS, redirects, final result) and calls `onStatus`:

```kotlin
        override fun onStatus(status: TransactionStatus) {
            Log.d("CheckoutLite", "Payment ${status.toLogString()}")
            _uiState.value = CheckoutLiteUiState.Config
        }
```

What you need to know:

- **The token** is the `"token"` entry of the payload:

```kotlin
fun Map<String, Any>.oneTimeToken(): String =
    checkNotNull(this[ONE_TIME_TOKEN_KEY] as? String) { "createPayment was called without a one-time token" }
```

- **Errors.** If `createPayment` throws, the transaction ends with an `INTERNAL_ERROR` status. That status only reaches `onStatus`: the SDK does not show its status screen for it, even with `showStatusScreen = true`. A `CancellationException` is the exception: it ends the transaction without calling `onStatus` at all, so do not use one to report a failure.
- **Time.** The SDK waits a limited time for `createPayment` to return. If your backend takes too long, the transaction ends with an `INTERNAL_ERROR` status.
- **Leaving the screen.** Closing your screen does not release `createPayment`: the SDK keeps waiting until it returns, throws or runs out of time. When the screen is closed for good, make the pending call fail. The example does it when the `ViewModel` is cleared:

```kotlin
    override fun onCleared() {
        paymentConfirmation.abandon()
    }
```

- **Without an override.** If you do not override `createPayment`, the SDK creates the payment itself. The Yuno API accepts that only for a checkout session your backend created with `workflow: SDK_SEAMLESS` (see [Create Checkout Session](https://docs.y.uno/reference/checkout-sessions/create-checkout-session)).

**In this example** there is no backend, so `createPaymentOnBackend` shows the token on screen and waits until you tap **Continue** ([`ManualPaymentConfirmation`](app/src/main/java/com/yuno/payments/example/features/payment/ManualPaymentConfirmation.kt)). It also hides the SDK loader meanwhile, so the token stays visible. Your app does neither: it calls your backend.

```kotlin
    private suspend fun createPaymentOnBackend(oneTimeToken: String) {
        _uiState.value = CheckoutLiteUiState.OttResult(oneTimeToken)
        sdkLoader(false)
        paymentConfirmation.await()
        sdkLoader(true)
    }
```

### Enrollment

Enrollment uses the same `Transaction`, configured with a customer session. `start` always takes the payment method to save; this example saves a card, so it passes `"CARD"`:

```kotlin
internal const val ENROLLMENT_PAYMENT_METHOD_TYPE = "CARD"
```

[`EnrollmentLiteActivity`](app/src/main/java/com/yuno/payments/example/features/enrollment/activities/EnrollmentLiteActivity.kt) lets the SDK show the form and its status screen:

```kotlin
    private fun enrollmentTransaction(customerSession: String, countryCode: String): Transaction =
        Transaction(
            TransactionConfig(
                countryCode = countryCode,
                customerSession = customerSession,
                controller = viewModel.controller,
                showStatusScreen = true,
            ),
        )
```

```kotlin
                        enrollmentTransaction(customerSession, countryCode).start(
                            activity = this,
                            paymentSelected = PaymentMethodSelected(type = ENROLLMENT_PAYMENT_METHOD_TYPE),
                        )
```

[`EnrollmentRenderActivity`](app/src/main/java/com/yuno/payments/example/features/enrollment/activities/EnrollmentRenderActivity.kt) embeds the form the same way the payment Render flow does (`showView`, `TransactionProcess.onSubmit()`, `showLoading`), with the same limit when the Activity is recreated:

```kotlin
    private fun startEnrollmentRenderFlow() {
        val config = TransactionConfig(
            countryCode = viewModel.countryCode.uppercase(),
            customerSession = viewModel.customerSession,
            controller = viewModel.controller,
        )
        Transaction(config).start(
            activity = this,
            paymentSelected = PaymentMethodSelected(type = ENROLLMENT_PAYMENT_METHOD_TYPE),
        )
    }
```

### Deeplinks

`Transaction.handleDeeplink` runs the flow a URL describes and returns `false` when the SDK does not recognize the URL. The example uses it for its enrollment link, `yuno://www.y.uno/enrollment?customerSession=XXX`, which starts an enrollment with the customer session of the URL:

```kotlin
    private fun startEnrollmentFromDeeplink(uri: Uri) {
        val customerSession = uri.getQueryParameter("customerSession")
        val isEnrollmentLink = uri.scheme == "yuno" && uri.host == "www.y.uno" && uri.path == "/enrollment"
        if (!isEnrollmentLink || customerSession.isNullOrBlank()) return

        val handled = enrollmentTransaction(customerSession, BuildConfig.YUNO_TEST_COUNTRY_CODE.uppercase())
            .handleDeeplink(activity = this, uri = uri)
        Log.d("EnrollmentLite", "Enrollment deep link handled by the SDK: $handled")
    }
```

The example takes the country from `BuildConfig` because it has nothing else. A real app takes it from its own state.

> **Security.** The Activity that receives this link is exported, so any app or web page can open it with any `customerSession`. The example starts the enrollment with whatever session the URL carries. In your app, check that the session belongs to the signed-in shopper before you start, and ignore the link otherwise.

### Status

`onStatus` receives a `TransactionStatus`:

| Field | Description |
|---|---|
| `status` | The backend status as is (`SUCCEEDED`, `PENDING`, `DECLINED`, `REJECTED`, `EXPIRED`, `ENROLLED`, ...), or one of the two SDK statuses: `USER_CANCEL` and `INTERNAL_ERROR`. |
| `substatus` | The backend substatus, or `null`. |
| `message` | A `StatusMessage` on error outcomes only; `null` on success and on user cancellation. Its `source` is `"backend"` or `"sdk"`, with a `code` and a `reason`. |

The example groups the statuses it reacts to in [`TransactionOutcome.kt`](app/src/main/java/com/yuno/payments/example/extensions/TransactionOutcome.kt):

```kotlin
fun String.toTransactionOutcome(): TransactionOutcome =
    when (uppercase()) {
        "SUCCEEDED", "VERIFIED", "ENROLLED" -> TransactionOutcome.SUCCEEDED
        "PENDING", "CREATED", "READY_TO_PAY", "ENROLL_IN_PROCESS" -> TransactionOutcome.PENDING
        "USER_CANCEL" -> TransactionOutcome.CANCELED_BY_USER
        "DECLINED", "REJECTED", "CANCELED", "ERROR", "EXPIRED", "INTERNAL_ERROR" -> TransactionOutcome.FAILED
        else -> TransactionOutcome.UNKNOWN
    }
```

With `showStatusScreen = true` in the `TransactionConfig`, the SDK shows its own status screen and calls `onStatus` when that screen closes. With `false` (the default) it only calls `onStatus`.

In 3.3.0 these endings skip the status screen even with `showStatusScreen = true`, and only call `onStatus`:

- `USER_CANCEL`: the shopper left the flow, or you called `start` again while a transaction was still in progress (the one that was replaced ends this way).
- `INTERNAL_ERROR` because your `createPayment` threw.

A `CancellationException` thrown from `createPayment` ends the transaction with no status screen and no `onStatus`.

Never log card data or tokens. The example logs only the status and the message source, code and reason:

```kotlin
fun StatusMessage?.toLogString(): String =
    this?.let { "[${it.source}] code=${it.code} reason=${it.reason}" } ?: "none"

fun TransactionStatus.toLogString(): String =
    "status=$status substatus=$substatus message=${message.toLogString()}"
```

## Moving from 2.x

| 2.x | 3.x |
|---|---|
| `Yuno.initialize(context, apiKey, config)` | `SdkPayments.initialize(context, apiKey)` |
| `startCheckout(...)` in `onCreate()`, `updateCheckoutSession(...)` | `Transaction(TransactionConfig(countryCode, checkoutSession, controller))`. No `onCreate()` ordering; a new session is a new `Transaction`. |
| `startPaymentLite(PaymentSelected(...))` | `transaction.start(activity, PaymentMethodSelected(type, vaultedToken))` |
| `PaymentMethodListViewComponent` + `startPayment()` | `transaction.getPaymentMethodsViews(host, types, controller)` + `transaction.start(activity, paymentSelected)` |
| `callbackOTT` / `returnOneTimeToken` | `TransactionController.createPayment(token)` |
| `continuePayment()` | Returning from `createPayment`; the SDK continues on its own. |
| `callbackPaymentState` / `returnStatus` | `TransactionController.onStatus(status)` |
| `startPaymentRender(...)` with `YunoPaymentRenderListener.showView(fragment)` and `submitForm()` | `TransactionController.showView(view, process, step)` and `process.onSubmit()` |
| `loadingListener(isLoading)` | `TransactionController.showLoading(isLoading)` |
| `initEnrollment()` + `startEnrollment(customerSession, countryCode)` | `Transaction(TransactionConfig(countryCode, customerSession, controller)).start(activity, PaymentMethodSelected(type))` |
| `startEnrollmentRender(...)` with `showView(fragment, needSubmit)` | `TransactionController.showView(view, process, step)`. There is no `needSubmit` flag: submit the embedded form with `process.onSubmit()`. |
| Statuses `SUCCEEDED`, `FAIL`, `PROCESSING`, `REJECT`, `CANCELED` | The backend status as is, plus `USER_CANCEL` and `INTERNAL_ERROR` |
| `StatusMessage` in `com.yuno.payments.features.payment.models` | `StatusMessage` in `com.yuno.payments.sdk.api.models` |

`SdkPayments.initialize` takes no configuration object. The `language` of the 2.x `YunoConfig` is now `TransactionConfig(language = ...)`, and the look of the SDK screens is set with `TransactionConfig(appearance = Appearance(...))`. The other `YunoConfig` options (`saveCardEnabled`, `keepLoader`, `isDynamicViewEnabled`) are not available through `SdkPayments.initialize`.

## Not covered by this example

- Seamless payments and enrollments, where you pass the payment data in `PaymentMethodSelected.transactionData` and the SDK skips its form.
- The Google Pay button (`PaymentMethodType.GooglePay`) and the shipping callback (`onShippingAddressChanged`).
- UI customization (`Appearance`), the language override (`language`), the card information callback (`onCardInfoChanged`) and `autoContinuePayment = false`.
- Split payments (`transaction.start(activity, paymentsSelected)`).
- Return links for payments: handing `handleDeeplink` the URL your app receives after a redirect, so that the SDK resumes that payment. The example declares no return link for payments.
- Process death: a transaction that was in progress when the system killed the app process is not restored.

For the full integration guide, see the [Yuno documentation](https://docs.y.uno).
