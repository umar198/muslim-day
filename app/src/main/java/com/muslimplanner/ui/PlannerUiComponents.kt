package com.muslimplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

private val RussianLocale = Locale.forLanguageTag("ru-RU")
private val FullDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", RussianLocale)
private val ShortDateFormatter = DateTimeFormatter.ofPattern("d MMMM", RussianLocale)
private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm", RussianLocale)

@Composable
fun SectionTitle(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (action != null && onAction != null) {
            OutlinedButton(onClick = onAction) {
                Text(action)
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun DateStepper(
    date: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(onClick = onPrevious) { Text("‹") }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(formatFullDate(date), style = MaterialTheme.typography.titleMedium)
            if (date == LocalDate.now()) {
                Text(
                    "Сегодня",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        OutlinedButton(onClick = onNext) { Text("›") }
    }
}

fun formatFullDate(date: LocalDate): String = date.format(FullDateFormatter)

fun formatShortDate(date: LocalDate): String = date.format(ShortDateFormatter)

fun formatTime(instant: Instant?, zoneId: String = ZoneId.systemDefault().id): String {
    if (instant == null) return "Время не рассчитано"
    val zone = runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.systemDefault() }
    return instant.atZone(zone).format(TimeFormatter)
}

fun formatMoney(minorUnits: Long, currencyCode: String): String {
    val formatter = NumberFormat.getCurrencyInstance(RussianLocale)
    val currency = runCatching { Currency.getInstance(currencyCode) }.getOrNull()
    if (currency != null) formatter.currency = currency
    val fractionDigits = currency?.defaultFractionDigits?.takeIf { it >= 0 } ?: 2
    val divisor = 10.0.pow(fractionDigits)
    return formatter.format(minorUnits / divisor)
}

private fun Double.pow(exponent: Int): Double {
    var result = 1.0
    repeat(exponent) { result *= this }
    return result
}
