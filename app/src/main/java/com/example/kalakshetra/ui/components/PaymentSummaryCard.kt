package com.example.kalakshetra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.data.model.Pricing
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R

/**
 * Payment breakdown for a booking.
 *
 * Prices include GST, so the total is shown first as the amount actually payable, with
 * the tax quoted underneath as a component of it. Nothing is added on top.
 */
@Composable
fun PaymentSummaryCard(
    title: String,
    label: String,
    totalAmount: Int,
    modifier: Modifier = Modifier,
    footnote: String = ""
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(14.dp)
            )
            .background(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 18.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Bold
        )

        AmountRow(label = label, amount = totalAmount, emphasised = true)

        Text(
            text = stringResource(
                R.string.includes_gst_of,
                Pricing.GST_PERCENT,
                Pricing.gstComponentOf(totalAmount)
            ),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )

        if (footnote.isNotEmpty()) {
            Text(
                text = footnote,
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
fun AmountRow(
    label: String,
    amount: Int,
    emphasised: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (emphasised) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondary
            },
            fontSize = if (emphasised) 16.sp else 14.sp,
            fontWeight = if (emphasised) FontWeight.Bold else FontWeight.Normal
        )

        Text(
            text = stringResource(R.string.rupees, amount),
            color = MaterialTheme.colorScheme.primary,
            fontSize = if (emphasised) 16.sp else 14.sp,
            fontWeight = if (emphasised) FontWeight.Bold else FontWeight.Medium
        )
    }
}
