package com.example.kalakshetra.data.repository

import com.example.kalakshetra.data.model.HallRates
import com.example.kalakshetra.data.model.KaraokeRates
import com.google.firebase.firestore.FirebaseFirestore
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.AppStrings

/**
 * Rates, read from the "pricing" collection.
 *
 * Prices used to be constants compiled into the app, which meant a rate change was a
 * new release and, worse, a change that had to land in the security rules in the same
 * breath or every booking would be rejected. Both sides now read the same document.
 *
 * Nothing here has a fallback. A missing or unreadable rate has to stop the screen,
 * because the alternative is quoting a figure the rules will then refuse -- which the
 * customer experiences as the app being broken at the moment they try to pay.
 */
class PricingRepository {

    private val firestore = FirebaseFirestore.getInstance()

    fun getHallRates(
        onSuccess: (HallRates) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection(COLLECTION_PRICING)
            .document(DOCUMENT_HALL)
            .get()
            .addOnSuccessListener { document ->
                val rates = document.toObject(HallRates::class.java)

                if (rates == null || !rates.isLoaded) {
                    onError(MISSING_RATES)
                    return@addOnSuccessListener
                }

                onSuccess(rates)
            }
            .addOnFailureListener {
                // The reason does not help here: whether the read was denied or the
                // network was down, the screen cannot quote a price either way.
                onError(MISSING_RATES)
            }
    }

    fun getKaraokeRates(
        onSuccess: (KaraokeRates) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection(COLLECTION_PRICING)
            .document(DOCUMENT_KARAOKE)
            .get()
            .addOnSuccessListener { document ->
                val rates = document.toObject(KaraokeRates::class.java)

                if (rates == null || !rates.isLoaded) {
                    onError(MISSING_RATES)
                    return@addOnSuccessListener
                }

                onSuccess(rates)
            }
            .addOnFailureListener {
                // The reason does not help here: whether the read was denied or the
                // network was down, the screen cannot quote a price either way.
                onError(MISSING_RATES)
            }
    }

    private companion object {
        const val COLLECTION_PRICING = "pricing"
        const val DOCUMENT_HALL = "hall"
        const val DOCUMENT_KARAOKE = "karaoke"

        val MISSING_RATES: String
            get() = AppStrings.get(R.string.error_rates_unavailable)
    }
}
