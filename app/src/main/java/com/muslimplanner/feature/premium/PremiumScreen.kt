package com.muslimplanner.feature.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.muslimplanner.domain.entitlement.EntitlementAccessPolicy
import com.muslimplanner.domain.entitlement.EntitlementState
import com.muslimplanner.domain.entitlement.FeatureAccessStatus
import com.muslimplanner.domain.entitlement.PremiumFeature

/**
 * Reusable optional-Premium screen. The default state intentionally offers no
 * purchase action until a real Google Play Billing adapter is introduced.
 */
@Composable
fun PremiumScreen(
    state: PremiumUiState,
    onRestorePurchases: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Premium", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Premium — это дополнительный слой возможностей. Молитвы, планирование, " +
                "привычки, базовые финансы, темы и резервные копии остаются бесплатными.",
            style = MaterialTheme.typography.bodyLarge,
        )
        StatusCard(state.entitlementState)

        Button(
            onClick = onRestorePurchases,
            enabled = state.restorePurchasesEnabled && state.entitlementState !is EntitlementState.Restoring,
        ) {
            Text("Восстановить покупки")
        }
        if (!state.restorePurchasesEnabled) {
            Text(
                "В этой MVP-версии Google Play Billing ещё не подключён: приложение не " +
                    "имитирует покупку и не сохраняет Premium как локальную галочку.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        FeatureSection("Бесплатно", state.freeFeatures, state.entitlementState)
        FeatureSection("Premium", state.premiumFeatures, state.entitlementState)
    }
}

@Composable
private fun StatusCard(entitlementState: EntitlementState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Статус доступа", style = MaterialTheme.typography.titleMedium)
            Text(entitlementState.toDisplayText(), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun FeatureSection(
    title: String,
    features: List<PremiumFeature>,
    entitlementState: EntitlementState,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        features.forEach { feature ->
            val access = EntitlementAccessPolicy.availabilityFor(feature, entitlementState)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(feature.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(feature.description, style = MaterialTheme.typography.bodyMedium)
                    Text(access.toDisplayText(), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun EntitlementState.toDisplayText(): String = when (this) {
    EntitlementState.Free -> "Бесплатный режим"
    is EntitlementState.Active -> "Premium активен"
    is EntitlementState.CancelledUntil -> "Premium отменён, но действует до ${accessUntil}"
    is EntitlementState.Expired -> "Срок Premium завершён; ваши данные сохранены"
    EntitlementState.Restoring -> "Восстановление покупок"
    EntitlementState.Offline -> "Нет соединения для проверки Premium"
    is EntitlementState.VerificationError -> "Не удалось проверить Premium"
}

private fun com.muslimplanner.domain.entitlement.FeatureAccess.toDisplayText(): String = when (status) {
    FeatureAccessStatus.AVAILABLE_FREE -> "Доступно бесплатно"
    FeatureAccessStatus.AVAILABLE_WITH_PREMIUM -> "Доступно по Premium"
    FeatureAccessStatus.REQUIRES_PREMIUM -> "Требуется Premium"
    FeatureAccessStatus.RESTORING_PURCHASES -> "Проверяем восстановление покупок"
    FeatureAccessStatus.OFFLINE_UNVERIFIED -> "Недоступно до проверки подключения"
    FeatureAccessStatus.VERIFICATION_FAILED -> "Недоступно до проверки покупки"
}
