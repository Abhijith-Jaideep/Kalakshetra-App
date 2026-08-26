package com.example.kalakshetra

import android.content.Context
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
import com.example.kalakshetra.ui.theme.withAppLanguage
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import com.example.kalakshetra.ui.theme.AppLanguage
import com.example.kalakshetra.ui.theme.LanguagePreference
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import com.example.kalakshetra.notifications.Reminders
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.kalakshetra.ui.screens.SplashAnimation

/**
 * Implements [PaymentResultWithDataListener] because Razorpay reports payment results
 * to the Activity rather than to whoever opened the sheet. The results are forwarded to
 * [RazorpayCheckout], which hands them back to the screen that started the payment.
 */
class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    /**
     * Applies the saved language before any resource is read.
     *
     * It has to happen here rather than in onCreate: by the time onCreate runs the
     * activity has already resolved its theme and title from the old locale.
     */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withAppLanguage())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run before super.onCreate so the branded splash owns the first frame
        // instead of a blank system window.
        installSplashScreen()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Warms up the checkout so the sheet opens without a visible delay.
        Checkout.preload(applicationContext)

        setContent {
            val languagePreference = remember { LanguagePreference(this) }
            val isMalayalam = languagePreference.code == AppLanguage.MALAYALAM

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
                // Shown once per launch of the activity, over whatever is behind it.
                // Held in state rather than keyed to anything, so switching language
                // or theme -- both of which recreate the activity -- does not make
                // somebody sit through it again mid-task.
                var showSplash by rememberSaveable { mutableStateOf(true) }

                val authRepository = remember { AuthRepository() }

                var isLoggedIn by remember {
                    mutableStateOf(authRepository.isUserLoggedIn())
                }

                // Asked once, and only after signing in: a permission prompt on the
                // very first launch, before anything has been seen, is the one people
                // refuse out of hand. By this point there are bookings worth being
                // reminded about.
                //
                // Refusing costs reminders and nothing else -- Reminders checks the
                // permission before scheduling and before posting.
                val askForNotifications = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { }

                LaunchedEffect(isLoggedIn) {
                    if (isLoggedIn &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !Reminders.canNotify(this@MainActivity)
                    ) {
                        askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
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
                        },
                        isMalayalam = isMalayalam,
                        onToggleLanguage = {
                            languagePreference.code = if (isMalayalam) {
                                AppLanguage.ENGLISH
                            } else {
                                AppLanguage.MALAYALAM
                            }

                            // Recreated rather than recomposed: resources are resolved
                            // when the activity's context is built, so already-loaded
                            // strings do not change by themselves. attachBaseContext
                            // picks up the new choice on the way back in.
                            recreate()
                        }
                    )
                } else {
                    AuthScreen(
                        onAuthSuccess = {
                            isLoggedIn = true
                        }
                    )
                }

                // Over the top, not instead of: the screen underneath loads its data
                // while the notes are still crossing, so the animation costs nothing
                // beyond itself.
                if (showSplash) {
                    SplashAnimation(onFinished = { showSplash = false })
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
                    getString(R.string.error_payment_pending_note)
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
        Checkout.PAYMENT_CANCELED -> getString(R.string.payment_cancelled)
        Checkout.NETWORK_ERROR -> getString(R.string.error_payment_network)
        else -> getString(R.string.error_payment_failed)
    }
}
