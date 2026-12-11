# Yuno SDK Android - Example App

## Which SDK line are you on?

| SDK line | Current version | Example app and integration guide |
|---|---|---|
| 2.x (Legacy) | 2.29.0 | This folder: the `app/` module and the rest of this README |
| 3.x | 3.3.0 | [`v3/`](v3/README.md) |

3.x is a major release and is not API-compatible with 2.x. Each line is a standalone Gradle project: open the repository root for 2.x, or the `v3/` folder for 3.x.

![Kotlin](https://img.shields.io/badge/Kotlin-1.8.0-blue?logo=kotlin)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-1.5.4-green?logo=jetpackcompose)
![Min SDK](https://img.shields.io/badge/Min%20SDK-23-yellow)
![Target SDK](https://img.shields.io/badge/Target%20SDK-35-brightgreen)
![Yuno SDK](https://img.shields.io/badge/Yuno%20SDK-2.29.0-purple)

An Android example app that demonstrates the integration of the **Yuno Payments SDK**, including enrollment, checkout, payment flows, and render mode (advanced integration).

---

## Table of Contents

- [Requirements](#requirements)
- [Adding the SDK to the project](#adding-the-sdk-to-the-project)
  - [Initialize Yuno](#initialize-yuno)
  - [Available Languages](#available-languages)
  - [Styles](#styles)
- [ProGuard / R8](#proguard--r8)
- [Functions](#functions)
  - [Enroll a new payment method](#enroll-a-new-payment-method)
  - [Enrollment Render Mode (Advanced)](#enrollment-render-mode-advanced-integration)
  - [Checkout](#checkout)
  - [Headless](#headless)
  - [Payment Render Mode (Advanced)](#payment-render-mode-advanced-integration)

---

## Requirements

| Requirement | Minimum version |
|---|---|
| `minSdkVersion` | 23 |
| Java | 17 |
| Android Gradle Plugin | 8.0.0 |
| Kotlin Gradle Plugin | 1.8.0 |
| AndroidX | Required |

## Adding the SDK to the project

First, add the repository source using the following code line:

```Gradle
maven { url "https://yunopayments.jfrog.io/artifactory/snapshots-libs-release" }
```

After that, include the code snippet below in the "build.gradle" file to add the Yuno SDK dependency
to the application.

```Gradle
dependencies {
    implementation 'com.yuno.payments:android-sdk:{last_version}'
}
```

#### Permissions

We have already included the INTERNET permission by default as we need it to make network requests.

```xml

<uses-permission android:name="android.permission.INTERNET" />
```

### Initialize Yuno

To initialize the Yuno SDK, first, you need to get your public API keys from the Yuno dashboard.
Then, if you have not implemented a custom application yet, you will need to create one and call the
initialize function in the onCreate() method of your application class.

The following code snippet includes an example of a custom application:

```kotlin
class CustomApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Yuno.initialize(
            this,
            "your api key",
            config: YunoConfig, // This is a data class to use custom configs in the SDK.
        )
    }
}
```

Please use the YunoConfig data class presented as follows:

```kotlin
data class YunoConfig(
    val saveCardEnabled: Boolean = false,
    val cardFormDeployed: Boolean = false,
    val language: YunoLanguage? = null,
    val styles: YunoStyles? = null,
)
```

The following table describes each customization option:

| Customization option | Description |
|---------------------|-------------|
| `saveCardEnabled` | Enables the Save card checkbox on card flows. |
| `cardFormDeployed` | This is only for SDK FULL. Choose if show card form deployed on payment methods list (TRUE) or if show normal card form in another screen (FALSE). |
| `language` | Defines the language to be used in the payment forms. You can set it to one of the available language options (see Available Languages below). If you send null or don't send it, Yuno SDK will take device language. |
| `styles` | Enables SDK-wide UI customization. Use it to define global visual styles like font family and button appearance (color, padding, radius, typography) through a `YunoStyles` object. For more information, see the Styles section below. |

> **Since 2.11.0:** The `cardFlow` parameter (`CardFormType`) has been removed from `YunoConfig`. Card form configuration is now managed through the Checkout Builder.

### Available Languages

The following languages are supported:

```kotlin
enum class YunoLanguage {
    SPANISH,                // es - Spanish
    ENGLISH,                // en - English
    PORTUGUESE,             // pt - Portuguese
    INDONESIAN,             // id - Indonesian
    MALAYSIAN,              // ms - Malay
    FRENCH,                 // fr - French
    POLISH,                 // pl - Polish
    ITALIAN,                // it - Italian
    GERMAN,                 // de - German
    RUSSIAN,                // ru - Russian
    TURKISH,                // tr - Turkish
    DUTCH,                  // nl - Dutch
    SWEDISH,                // sv - Swedish
    THAI,                   // th - Thai
    FILIPINO,               // fil - Filipino
    VIETNAMESE,             // vi - Vietnamese
    CHINESE_SIMPLIFIED,     // zh-CN - Chinese (Simplified, China)
    CHINESE_TRADITIONAL,    // zh-TW - Chinese (Traditional, Taiwan)
    HINDI,                  // hi - Hindi
    BENGALI,                // bn - Bengali
    MALAYALAM,              // ml - Malayalam
    URDU                    // ur - Urdu
}
```

### Styles

With the `styles` customization option, you can define global visual styles through a `YunoStyles` object. It lets you apply consistent branding across the SDK by customizing button appearance and typography.

```kotlin
data class YunoStyles(
    val buttonStyles: YunoButtonStyles? = null,
    val fontFamily: FontFamily? = null
)
```

| Parameter | Description |
|-----------|-------------|
| `buttonStyles` | Customizes the primary buttons displayed in the SDK. |
| `fontFamily` | Sets the font family used across all SDK text elements. |

The `YunoButtonStyles` object lets you define specific settings for button appearance:

```kotlin
data class YunoButtonStyles(
    val backgroundColor: Color? = null,
    val contentColor: Color? = null,
    val cornerRadius: Dp? = null,
    val elevation: Dp? = null,
    val padding: Dp? = null,
    val fontFamily: FontFamily? = null,
    val fontSize: TextUnit? = null,
    val fontStyle: FontStyle? = null
)
```

In addition, you need to update your manifest to use your application:

```XML

<application android:name=".CustomApplication"></application>
```

## ProGuard / R8

If your project has `minifyEnabled = true`, add these rules to your `proguard-rules.pro`:

```proguard
# Preserve generic type signatures and annotations
-keepattributes Signature
-keepattributes *Annotation*

# Yuno SDK
-keep class com.yuno.** { *; }
-dontwarn com.yuno.**

# Gson — R8 full mode compatibility
-keep class com.google.gson.** { *; }
-keep,allowobfuscation,allowshrinking,allowoptimization class * extends com.google.gson.reflect.TypeToken
-dontwarn com.google.gson.**

# Retrofit — R8 full mode compatibility
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn retrofit2.**

# OkHttp + Okio — Suppress warnings
-dontwarn okhttp3.**
-dontwarn okio.**
```

> **Why are these rules necessary?** AGP 8.x+ enables R8 full mode by default, which aggressively strips generic type signatures. Without `-keepattributes Signature`, Gson's `TypeToken<T>` fails at runtime with `java.lang.Class cannot be cast to java.lang.reflect.ParameterizedType`.

## Functions

### Enroll a new payment method

To start an enrollment flow is a must to call initEnrollment method on the onCreate method of your
activity, this because we use it to register the contract to give you the final enrollment state.

````Kotlin
fun ComponentActivity.initEnrollment(
    callbackEnrollmentState: ((String?, StatusMessage?) -> Unit)? = null, //Default null | To register this callback is a must to call ```initEnrollment``` method on the onCreate method of activity.
)
````

Call the following method from your activity to start an enrollment flow of a new payment method.

````Kotlin
fun Activity.startEnrollment(
    customerSession: String,
    countryCode: String,
    showEnrollmentStatus: Boolean = true, //Optional - Default true
    callbackEnrollmentState: ((String?, StatusMessage?) -> Unit)? = null, //Optional - You can send again another callback that is gonna override the one you sent on initEnrollment function.
)
````

### Callback Enrollment State

To register a callback to get the final enrollment state, it is necessary call the `initEnrollment`
method on the onCreate method of activity.

### Get Enrollment State

To only get the final enrollment state, it is necessary call the `initEnrollment`
method on the onCreate method of activity, in that method you register a callback function
called `callbackEnrollmentState`, we are gonna give you the status in that callback.

# IMPORTANT: This function is not gonna start the enrollment process, is only to check a previous enrollment state this based on customer session.

````Kotlin
fun AppCompatActivity.enrollmentStatus(
    customerSession: String,
    countryCode: String,
    showEnrollmentStatus: Boolean = false, //Optional - Default false
    callbackEnrollmentState: ((String?, StatusMessage?) -> Unit)? = null, //Optional - You can send again another callback that is gonna override the one you sent on initEnrollment function.
)
````

### Enrollment Render Mode (Advanced Integration)

For developers requiring advanced UI control, the SDK supports **Render Mode** integration. This mode provides fragment-based UI components that you can integrate into custom layouts, offering more flexibility while maintaining SDK functionality.

#### Setup

**Step 1:** Call `startEnrollment()` in your activity's `onCreate()` method. This initializes the enrollment flow and injects necessary dependencies:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_enrollment)

    // IMPORTANT: Must be called before startEnrollmentRender
    startEnrollment()

    initViews()
    initListeners()
}
```

**Step 2:** Implement `YunoEnrollmentRenderListener` in your activity:

```kotlin
class EnrollmentActivity : AppCompatActivity(), YunoEnrollmentRenderListener {

    private lateinit var fragmentController: YunoEnrollmentFragmentController

    private fun startEnrollmentFlow() {
        fragmentController = startEnrollmentRender(
            customerSession = "customer_session_id",
            countryCode = "CO",
            coroutineScope = lifecycleScope,
            listener = this
        )
    }

    // Implement listener methods below
}
```

#### Listener Methods

**showView() - Display the enrollment form:**

```kotlin
override fun showView(fragment: Fragment, needSubmit: Boolean) {
    // Insert the SDK fragment into your layout
    supportFragmentManager.beginTransaction()
        .replace(R.id.enrollment_fragment_container, fragment)
        .commit()

    // Show/hide custom submit button based on needSubmit
    if (needSubmit) {
        customSubmitButton.visibility = View.VISIBLE
        customSubmitButton.setOnClickListener {
            fragmentController.submitForm()
        }
    }
}
```

**returnStatus() - Handle enrollment completion:**

```kotlin
override fun returnStatus(resultCode: Int, paymentStatus: String, message: StatusMessage?) {
    when (paymentStatus) {
        "SUCCEEDED" -> {
            // Payment method enrolled successfully
            // Remove fragment and show success message
        }
        "FAIL" -> {
            // Enrollment failed — message?.source tells you if it was the backend or the SDK,
            // message?.code / message?.reason give the detail
            // Show error and allow retry
        }
        "CANCELED" -> {
            // User canceled enrollment
        }
    }
}
```

**loadingListener() - Handle loading states:**

```kotlin
override fun loadingListener(isLoading: Boolean) {
    progressBar.isVisible = isLoading
    if (needsSubmit) {
        customSubmitButton.isEnabled = !isLoading
    }
}
```

#### Key Benefits

- **Custom UI Integration**: Embed enrollment components in your existing layouts
- **Fragment Compatibility**: Works with both XML and Jetpack Compose
- **Flow Control**: Manage form submission manually with custom buttons

#### Layout Example

```xml
<FrameLayout
    android:id="@+id/enrollment_fragment_container"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />

<Button
    android:id="@+id/custom_submit_button"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:text="Submit Enrollment"
    android:visibility="gone" />
```

### Checkout

To start a new payment process, you need to call the following method on the onCreate method of
activity that calls the SDK:

```Kotlin
startCheckout(
    checkoutSession: "checkout_session",
countryCode: "country_code_iso",
callbackOTT: (String?) -> Unit,
callbackPaymentState: ((String?, String?, StatusMessage?) -> Unit)?,
merchantSessionId: String? = null //Optional - Default null
)
```

#### Callback One Time Token (OTT)

The `callbackOTT` parameter is a function that returns an OTT needed to complete the payment back to
back. This function is mandatory.

#### Callback Payment State

The `callbackPaymentState` parameter is a function that returns the current payment process state and sub-state. Sending
this function is not mandatory if you do not need the result.

The callback receives three parameters:
- **paymentState** (String?): The main payment state
- **paymentSubState** (String?): Additional sub-state information providing more details about the payment status
- **statusMessage** (StatusMessage?): Structured error detail, available since SDK 2.22.0. It is non-null only on `FAIL` and `INTERNAL_ERROR` outcomes and always null on success, drop-off and user cancellation. See [Status Message](#status-message) below.

#### Status Message

> **Breaking change in 2.22.0:** `callbackPaymentState`, `callbackEnrollmentState` and the render listeners' `returnStatus` now receive an extra `StatusMessage?` parameter. Add it to your lambdas and overrides and recompile against 2.22.0. Reading the message is optional.

`StatusMessage` lets you tell a backend rejection apart from an SDK failure and read its code and reason:

| Property | Description |
|----------|-------------|
| `source` | Where the error came from: `StatusMessage.SOURCE_BACKEND` or `StatusMessage.SOURCE_SDK`. |
| `code` | Error code (for example the backend rejection code). |
| `reason` | Human-readable reason for the failure. |
| `raw` | Raw message as received, useful for logging. |
| `context` | Extra context about where in the flow the error happened. |

```kotlin
callbackPaymentState = { paymentState, paymentSubState, statusMessage ->
    if (paymentState == "FAIL" || paymentState == "INTERNAL_ERROR") {
        val origin = if (statusMessage?.source == StatusMessage.SOURCE_BACKEND) "backend" else "sdk"
        Log.e("Checkout", "Payment failed ($origin): ${statusMessage?.code} - ${statusMessage?.reason}")
    }
}
```

The possible payment states are:

```Kotlin
const val PAYMENT_STATE_SUCCEEDED = "SUCCEEDED"
const val PAYMENT_STATE_FAIL = "FAIL"
const val PAYMENT_STATE_PROCESSING = "PROCESSING"
const val PAYMENT_STATE_REJECT = "REJECT"
const val PAYMENT_STATE_INTERNAL_ERROR = "INTERNAL_ERROR"
const val PAYMENT_STATE_STATE_CANCELED_BY_USER = "CANCELED"
```

#### Show Payment Methods

When implementing the Full SDK version, use `PaymentMethodListViewComponent` to display the
available payment methods list in your Compose screen:

```Kotlin
PaymentMethodListViewComponent(
    activity = activity,
    onPaymentSelected = { isSelected, paymentSelected ->
        // isSelected: true when the user picks a method, false when deselected
        // paymentSelected: contains the chosen method details (available since SDK 2.10.2)
    },
)
```

| Parameter | Type | Description |
|-----------|------|-------------|
| `activity` | `Activity` | The host Activity. Must be an `AppCompatActivity` instance. |
| `onPaymentSelected` | `(Boolean, PaymentSelected?) -> Unit` | Callback fired when the user selects or deselects a payment method. |

The `onPaymentSelected` callback provides:

| Parameter | Type | Description |
|-----------|------|-------------|
| `isSelected` | `Boolean` | `true` when a payment method is selected, `false` when deselected. Use this to enable/disable your Pay button. |
| `paymentSelected` | `PaymentSelected?` | The selected payment method details. Pass this directly to `startPaymentLite()` if using the Lite flow. |

`PaymentSelected` fields:

| Field | Type | Description |
|-------|------|-------------|
| `paymentMethodType` | `String` | The payment method type identifier (e.g. `"CARD"`, `"BANCOLOMBIA_TRANSFER"`). |
| `vaultedToken` | `String?` | A vaulted token for previously saved payment methods. `null` for new methods. |

> **Note:** `PaymentMethodListViewComponent` must not be placed inside a `verticalScroll` container.
> Give it a bounded height (e.g. `Modifier.weight(1f)`) to avoid a runtime crash if the component
> uses a scrollable layout internally.

#### Start Payment

To start a payment process, you have to call the method `startPayment`. However, if you are using
the lite version of the SDK, you must call the method `startPaymentLite`.

###### Full SDK Version

```Kotlin
startPayment(
    showStatusYuno: Boolean = true, //Optional - Default true
    callbackOTT: (String?) -> Unit, //Optional - Default null
    callBackTokenWithInformation: (OneTimeTokenModel?) -> Unit //Optional - Default null
)
```

Configure the payment with the following options:

| Parameter | Description |
|-----------|-------------|
| `showStatusYuno` | A boolean that specifies whether the payment status should be displayed within the Yuno interface. Default is `true`. |
| `callbackOTT` | A function that returns the updated one-time token (OTT) needed to complete the payment process. This token is required to complete the payment. |
| `callBackTokenWithInformation` | A function that supplies detailed information about the one-time token, wrapped in a `OneTimeTokenModel` object, allowing for comprehensive handling of token details. |

###### Lite SDK Version

```Kotlin
startPaymentLite(
    paymentSelected: PaymentSelected,
    showPaymentStatus: Boolean = true, //Optional - Default true
    callbackOTT: (String?) -> Unit, //Optional - Default null
    callBackTokenWithInformation: (OneTimeTokenModel?) -> Unit //Optional - Default null
)
```

The following table describes the required parameters to start the payment:

| Parameter | Description |
|-----------|-------------|
| `paymentSelected` | Inform the payment method selected by the buyer. |
| `showPaymentStatus` | A boolean that specifies whether the payment status should be displayed within the Yuno interface. Default is `true`. |
| `callbackOTT` | A function that returns the updated one-time token needed to complete the payment process. |
| `callBackTokenWithInformation` | A function that supplies detailed information about the one-time token, wrapped in a `OneTimeTokenModel` object, allowing for comprehensive handling of token details. |

For the Lite version, you need to send an additional parameter, which is the vaulted token and/or
the payment type that the user selected to make the payment.

```Kotlin
PaymentSelected(
    vaultedToken: String? = null, //Optional - The vaulted token for saved payment methods
    paymentMethodType: String //Required - The payment method type (e.g., "CARD", "NEQUI", etc.)
)
```

At the end of this process, you will obtain the OTT, which is a required parameter to create a
payment via the Payments API POST/payments.

##### OneTimeTokenModel

The `callBackTokenWithInformation` callback provides detailed information about the one-time token through the `OneTimeTokenModel` object:

```kotlin
@Parcelize
data class OneTimeTokenModel(
    val token: String? = null,
    val vaultedToken: String? = null,
    val vaultOnSuccess: Boolean? = null,
    val type: String? = null,
    val cardData: CardInformationModel? = null,
    val customer: CustomerPayerInformationModel? = null,
) : Parcelable
```

**Card Information Model:**

```kotlin
@Parcelize
data class CardInformationModel(
    val holderName: String? = null,
    val iin: String? = null,
    val lfd: String? = null,
    val numberLength: Int? = null,
    val securityCodeLength: Int? = null,
    val brand: String? = null,
    val type: String? = null,
    val category: String? = null,
    val issuerName: String? = null,
    val issuerCode: String? = null,
    val countryCode: String? = null,
) : Parcelable
```

**Customer Payer Information Model:**

```kotlin
@Parcelize
data class CustomerPayerInformationModel(
    val name: String? = null,
    val lastName: String? = null,
    val email: String? = null,
    val document: Document? = null,
    val phone: Phone? = null,
    val address: Address? = null,
    val deviceFingerPrint: String? = null,
    val thirdPartySessionId: String? = null,
) : Parcelable
```

**Supporting Models:**

```kotlin
@Parcelize
data class Document(
    val documentNumber: String? = null,
    val documentType: String? = null,
) : Parcelable

@Parcelize
data class Phone(
    val number: String,
    val countryCode: String,
) : Parcelable

@Parcelize
data class Address(
    val addressLine1: String? = null,
    val addressLine2: String? = null,
    val country: String? = null,
    val city: String? = null,
    val state: String? = null,
    val zipCode: String? = null,
    val neighborhood: String? = null,
) : Parcelable
```

#### Complete Payment

If in the create_payment response the sdk_action_required parameter is true you need to call the
following method:

```Kotlin
continuePayment(
    showPaymentStatus: Boolean, //Optional - Default true
    callbackPaymentState: ((String?, String?, StatusMessage?) -> Unit)?, //Optional - Default null
)
```

To show your own payment status screens, you should send `false` in the `showPaymentStatus`
parameter and then get the payment state by callback.

### Headless

The Headless integration gives you full control over the payment UI. You render your own forms, the SDK tokenizes the card data into a One-Time Token (OTT), you create the payment in your backend, and the SDK resumes any pending action (such as a 3DS challenge) for you.

#### Create the API client

```kotlin
val apiClient = Yuno.apiClientPayment(
    checkoutSession = "checkout_session",
    countryCode = "country_code_iso", //Optional - Default ""
    context = context,
)
```

#### Generate the One-Time Token

Collect the card data with your own UI and pass it to `generateToken` to obtain the OTT.

```kotlin
suspend fun ApiClientPayment.generateToken(
    collectedData: TokenCollectedData,
    context: Context,
): Map<String, Any?>
```

`TokenCollectedData` describes the data sent for tokenization:

```kotlin
data class TokenCollectedData(
    val checkoutSession: String? = null,
    val customerSession: String? = null,
    val paymentMethod: PaymentMethod,
)

data class PaymentMethod(
    val type: String, //Required - The payment method type (e.g., "CARD")
    val vaultedToken: String? = null,
    val card: CardData? = null,
    val customer: Customer? = null,
)
```

Call it from a coroutine. The returned map contains the OTT under the `token` key (or an `error` key on failure):

```kotlin
lifecycleScope.launch {
    val result = apiClient.generateToken(tokenCollectedData, context)
    val ott = result["token"] as? String
    // Send the OTT to your backend to create the payment via POST /payments
}
```

#### Continue the payment (if required)

If the create_payment response returns `sdk_action_required = true` (for example, a 3DS challenge), call `continueCardPayment`. The SDK executes the pending action internally — including rendering the 3DS challenge — waits for the result, and delivers the final payment state to your callback.

```kotlin
fun ApiClientPayment.continueCardPayment(
    activity: ComponentActivity,
    showPaymentStatus: Boolean = true, //Optional - Default true
    callbackPaymentState: ((String?, String?, StatusMessage?) -> Unit)? = null, //Optional - Default null
)
```

| Parameter | Description |
|-----------|-------------|
| `activity` | The `ComponentActivity` the SDK uses to present the pending action. |
| `showPaymentStatus` | A boolean that specifies whether the payment status should be displayed within the Yuno interface. Send `false` to use your own status UI and rely only on the callback. Default is `true`. |
| `callbackPaymentState` | A function that returns the final payment state, sub-state and `StatusMessage?` once the flow completes. Uses the same payment states described in the [Callback Payment State](#callback-payment-state) section. |

```kotlin
Yuno.apiClientPayment(
    checkoutSession = "checkout_session",
    countryCode = "country_code_iso",
    context = this,
).continueCardPayment(
    activity = this,
    showPaymentStatus = false,
) { paymentState, paymentSubState, statusMessage ->
    when (paymentState) {
        "SUCCEEDED" -> { }
        "PROCESSING" -> { }
        "REJECT", "FAIL" -> { }
        "CANCELED_BY_USER" -> { }
        "INTERNAL_ERROR" -> { }
        else -> { }
    }
}
```

> **Note:** `continueCardPayment` supports `CARD` payments only.

#### Headless Flow Steps

1. **Create the API client**: call `Yuno.apiClientPayment()` with the checkout session
2. **Collect card data**: render your own payment form
3. **Generate the OTT**: call `generateToken()` and read the `token` key
4. **Create payment**: call your backend with the OTT via `POST /payments`
5. **Continue**: if `sdk_action_required` is `true`, call `continueCardPayment()`
6. **Complete**: handle the final state in `callbackPaymentState`

### Payment Render Mode (Advanced Integration)

For developers requiring advanced UI control, the SDK supports **Payment Render Mode**. This mode provides fragment-based UI components that you can integrate into custom layouts, offering complete control over the payment flow presentation.

#### Setup

**Step 1:** Call `startCheckout()` in your activity's `onCreate()` method. This initializes the payment flow and injects necessary dependencies:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_payment)

    // IMPORTANT: Must be called before startPaymentRender
    startCheckout()

    initViews()
    initListeners()
}
```

**Step 2:** Update the checkout session and country before starting the render:

```kotlin
private fun startPaymentFlow() {
    // Update session configuration
    updateCheckoutSession(
        checkoutSession = "checkout_session_id",
        countryCode = "CO"
    )

    // Start payment render
    fragmentController = startPaymentRender(
        checkoutSession = "checkout_session_id",
        countryCode = "CO",
        coroutineScope = lifecycleScope,
        paymentSelected = PaymentSelected(
            vaultedToken = null,
            paymentMethodType = "CARD"
        ),
        listener = this
    )
}
```

**Step 3:** Implement `YunoPaymentRenderListener` in your activity:

```kotlin
class PaymentActivity : AppCompatActivity(), YunoPaymentRenderListener {

    private lateinit var fragmentController: YunoPaymentFragmentController

    // Implement listener methods below
}
```

#### Listener Methods

**showView() - Display the payment form:**

```kotlin
override fun showView(fragment: Fragment) {
    // Insert the SDK fragment into your layout
    supportFragmentManager.beginTransaction()
        .replace(R.id.payment_fragment_container, fragment)
        .commit()

    // Hide configuration fields and show submit button
    configurationContainer.visibility = View.GONE
    customSubmitButton.visibility = View.VISIBLE
    customSubmitButton.setOnClickListener {
        fragmentController.submitForm()
    }
}
```

**returnOneTimeToken() - Receive the OTT after form submission:**

```kotlin
override fun returnOneTimeToken(oneTimeToken: String, additionalData: OneTimeTokenModel?) {
    // Remove the SDK form fragment
    supportFragmentManager.findFragmentById(R.id.payment_fragment_container)?.let {
        supportFragmentManager.beginTransaction().remove(it).commit()
    }

    // Display the OTT (e.g., in a TextView for testing/debugging)
    ottTextView.text = "One-Time Token: $oneTimeToken"
    ottTextView.visibility = View.VISIBLE

    // Show continue button
    continuePaymentButton.visibility = View.VISIBLE

    // Here you would call your backend to create the payment with this OTT
    // After creating the payment, user clicks "Continue Payment"
}
```

**continuePayment() - Continue with payment after backend creation:**

```kotlin
continuePaymentButton.setOnClickListener {
    if (::fragmentController.isInitialized) {
        // This handles 3DS, redirects, and other payment method requirements
        fragmentController.continuePayment()
    }
}
```

**returnStatus() - Handle payment completion:**

```kotlin
override fun returnStatus(
    resultCode: Int,
    paymentStatus: String,
    paymentSubStatus: String?,
    message: StatusMessage?,
) {
    when (paymentStatus) {
        "SUCCEEDED" -> {
            // Payment completed successfully
            // Remove fragment and show success
        }
        "FAIL" -> {
            // Payment failed — message?.source tells you if it was the backend or the SDK,
            // message?.code / message?.reason give the detail
            // Show error and allow retry
        }
        "PROCESSING" -> {
            // Payment is being processed
            // Show processing message, can include paymentSubStatus for details
        }
        "REJECT" -> {
            // Payment rejected
        }
        "CANCELED" -> {
            // User canceled payment
        }
    }
}
```

**loadingListener() - Handle loading states:**

```kotlin
override fun loadingListener(isLoading: Boolean) {
    progressBar.isVisible = isLoading
}
```

#### Payment Flow Steps

1. **User fills form**: SDK fragment displays payment form
2. **Submit form**: Custom button calls `fragmentController.submitForm()`
3. **Receive OTT**: SDK calls `returnOneTimeToken()` with the token
4. **Remove form**: Remove SDK fragment, display OTT
5. **Create payment**: Call your backend with the OTT
6. **Continue**: User clicks continue, call `fragmentController.continuePayment()`
7. **Complete**: SDK handles 3DS/redirects and calls `returnStatus()` with final result

#### Key Benefits

- **Custom UI Integration**: Embed payment components in your existing layouts
- **Complete Control**: Manage when to show/hide form, display OTT, continue payment
- **Fragment Compatibility**: Works with both XML and Jetpack Compose
- **Flow Control**: Manually control form submission and payment continuation

#### Layout Example

```xml
<!-- Configuration inputs (hidden after form loads) -->
<LinearLayout
    android:id="@+id/configuration_container"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical">

    <EditText
        android:id="@+id/checkout_session_input"
        android:hint="Checkout Session" />

    <Button
        android:id="@+id/start_payment_button"
        android:text="Start Payment" />
</LinearLayout>

<!-- SDK payment form container -->
<FrameLayout
    android:id="@+id/payment_fragment_container"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />

<!-- Custom submit button (shown below form) -->
<Button
    android:id="@+id/submit_button"
    android:text="Submit Payment"
    android:visibility="gone" />

<!-- OTT display (shown after submission) -->
<TextView
    android:id="@+id/ott_text_view"
    android:text="One-Time Token: "
    android:clickable="true"
    android:visibility="gone" />

<!-- Continue button (shown after OTT) -->
<Button
    android:id="@+id/continue_payment_button"
    android:text="Continue Payment"
    android:visibility="gone" />
```

#### Best Practices

- Always call `startCheckout()` in `onCreate()` before using render functions
- Call `updateCheckoutSession()` before `startPaymentRender()`
- Remove the SDK fragment after receiving the OTT for cleaner UI
- Create the payment in your backend after receiving the OTT
- Call `continuePayment()` after payment creation for 3DS/redirect handling
- Handle all payment states in `returnStatus()` (SUCCEEDED, FAIL, PROCESSING, etc.)
