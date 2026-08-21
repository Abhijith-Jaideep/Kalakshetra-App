package com.example.kalakshetra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.kalakshetra.data.repository.AuthRepository
import com.example.kalakshetra.ui.navigation.AppNavigation
import com.example.kalakshetra.ui.payment.RazorpayCheckout
import com.example.kalakshetra.ui.screens.AuthScreen
import com.example.kalakshetra.ui.theme.KalakshetraTheme
import com.example.kalakshetra.ui.theme.ThemeMode
import com.example.kalakshetra.ui.theme.ThemePreference
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener

/**
 * Implements [PaymentResultWithDataListener] because Razorpay reports payment results
 * to the Activity rather than to whoever opened the sheet. The results are forwarded to
 * [RazorpayCheckout], which hands them back to the screen that started the payment.
 */
class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run before super.onCreate so the branded splash owns the first frame
        // instead of a blank system window.
        installSplashScreen()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Warms up the checkout so the sheet opens without a visible delay.
        Checkout.preload(applicationContext)

        setContent {
            val themePreference = remember { ThemePreference(this) }
            var themeMode by remember { mutableStateOf(themePreference.mode) }

            // SYSTEM follows the phone until the user picks a side, after which their
            // choice sticks across launches.
            val useDarkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> isSystemInDarkTheme()
            }

            KalakshetraTheme(darkTheme = useDarkTheme) {
                val authRepository = remember { AuthRepository() }

                var isLoggedIn by remember {
                    mutableStateOf(authRepository.isUserLoggedIn())
                }

                if (isLoggedIn) {
                    AppNavigation(
                        onLogout = {
                            authRepository.logout()
                            isLoggedIn = false
                        },
                        isDarkTheme = useDarkTheme,
                        onToggleTheme = {
                            // Toggling from whatever is showing now, so the first tap
                            // always visibly flips the theme even when following system.
                            val next = if (useDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK
                            themePreference.mode = next
                            themeMode = next
                        }
                    )
                } else {
                    AuthScreen(
                        onAuthSuccess = {
                            isLoggedIn = true
                        }
                    )
                }
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, data: PaymentData?) {
        val orderId = data?.orderId
        val paymentId = data?.paymentId ?: razorpayPaymentId
        val signature = data?.signature

        if (orderId == null || paymentId == null || signature == null) {
            // Without the signature the payment cannot be proven, so it is not treated
            // as success. The hourly reconciliation job will catch it if the money did
            // in fact arrive.
            RazorpayCheckout.deliver(
                RazorpayCheckout.Result.Failed(
                    "Payment could not be confirmed. If money was deducted it will be " +
                        "reconciled shortly."
                )
            )
            return
        }

        RazorpayCheckout.deliver(
            RazorpayCheckout.Result.Success(
                orderId = orderId,
                paymentId = paymentId,
                signature = signature
            )
        )
    }

    override fun onPaymentError(code: Int, response: String?, data: PaymentData?) {
        RazorpayCheckout.deliver(
            RazorpayCheckout.Result.Failed(readableError(code, response))
        )
    }

    /** Razorpay's raw response is a JSON blob; this keeps the user-facing text plain. */
    private fun readableError(code: Int, response: String?): String = when (code) {
        Checkout.PAYMENT_CANCELED -> "Payment cancelled."
        Checkout.NETWORK_ERROR -> "Network problem during payment. Please try again."
        else -> response?.takeIf { it.isNotBlank() }?.let { "Payment failed." }
            ?: "Payment failed."
    }
}
