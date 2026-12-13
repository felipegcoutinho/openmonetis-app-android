package com.openmonetis.feature.home.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisCurrencyField
import com.openmonetis.core.designsystem.components.OpenMonetisDatePickerField
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.parseBrlCurrencyMask
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.CreateInvoicePaymentPayload
import com.openmonetis.core.model.DashboardInvoice
import com.openmonetis.core.model.InvoicePaymentAccountOption
import com.openmonetis.core.model.InvoicePaymentAllocationInput
import com.openmonetis.core.model.MoneyFormatter
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun InvoiceSummaryHeaderCard(
    invoice: DashboardInvoice,
    accounts: List<InvoicePaymentAccountOption>,
    hideValues: Boolean,
    isSubmittingPayment: Boolean,
    onPayInvoice: (CreateInvoicePaymentPayload) -> Unit,
    onUndoPayment: (paymentId: String) -> Unit,
    onReopenInvoice: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var showPayDialog by remember { mutableStateOf(false) }
    var showReopenDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OpenMonetisSurfaceCard(
            containerColor = colors.background,
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Restante da fatura",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                    OpenMonetisMoneyText(
                        amount = invoice.remainingAmount,
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (invoice.remainingAmount <= 0.004) colors.success else colors.foreground,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Vencimento",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                    Text(
                        text = MoneyFormatter.formatCompactDatePtBr(invoice.dueDate),
                        style = MaterialTheme.typography.titleSmall.asTabularMono(),
                        color = colors.foreground,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Total", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    OpenMonetisMoneyText(
                        amount = invoice.amount,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.foreground,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Pago", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    OpenMonetisMoneyText(
                        amount = invoice.paidAmount,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.success,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
            }

            // Payments history
            if (invoice.payments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colors.border)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Pagamentos registrados",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
                invoice.payments.forEach { payment ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            OpenMonetisMoneyText(
                                amount = payment.amount,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.success,
                                hideValues = hideValues,
                                animateChanges = false,
                            )
                            Text(
                                text = "Em ${MoneyFormatter.formatCompactDatePtBr(payment.paidAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedForeground,
                            )
                        }
                        IconButton(
                            onClick = { onUndoPayment(payment.id) },
                            enabled = !isSubmittingPayment,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Desfazer pagamento",
                                tint = colors.destructive,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (invoice.remainingAmount > 0.004 && invoice.people.any { it.remainingAmount > 0.004 }) {
                OpenMonetisPrimaryButton(
                    text = if (isSubmittingPayment) "Pagando..." else "Pagar fatura",
                    onClick = { showPayDialog = true },
                    loading = isSubmittingPayment,
                    leadingIcon = Icons.Outlined.CheckCircle,
                    modifier = Modifier.weight(1f),
                )
            }
            if (invoice.paidAmount > 0.004) {
                OpenMonetisSecondaryButton(
                    text = "Reabrir",
                    onClick = { showReopenDialog = true },
                    enabled = !isSubmittingPayment,
                    leadingIcon = Icons.Outlined.Replay,
                    modifier = if (invoice.remainingAmount <= 0.004) Modifier.fillMaxWidth() else Modifier.weight(0.55f),
                )
            }
        }
    }

    if (showPayDialog) {
        PayInvoiceDialog(
            invoice = invoice,
            accounts = accounts,
            onDismiss = { showPayDialog = false },
            onConfirm = { payload ->
                showPayDialog = false
                onPayInvoice(payload)
            },
        )
    }

    if (showReopenDialog) {
        AlertDialog(
            onDismissRequest = { showReopenDialog = false },
            title = { Text("Reabrir fatura?") },
            text = { Text("Todos os pagamentos registrados para esta fatura serão estornados.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReopenDialog = false
                        onReopenInvoice()
                    },
                ) {
                    Text("Reabrir", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReopenDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun PayInvoiceDialog(
    invoice: DashboardInvoice,
    accounts: List<InvoicePaymentAccountOption>,
    onDismiss: () -> Unit,
    onConfirm: (CreateInvoicePaymentPayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val payablePeople = remember(invoice) { invoice.people.filter { it.remainingAmount > 0.004 } }
    var selectedAccountId by remember(invoice, accounts) {
        mutableStateOf(
            accounts.firstOrNull { it.id == invoice.accountId }?.id
                ?: accounts.firstOrNull()?.id,
        )
    }
    var paidAtInput by remember(invoice) { mutableStateOf(LocalDate.now().toString()) }
    val selectedPeople = remember(payablePeople) {
        mutableStateMapOf<String, Boolean>().apply {
            payablePeople.forEach { put(it.personId, true) }
        }
    }
    val amountInputs = remember(payablePeople) {
        mutableStateMapOf<String, String>().apply {
            payablePeople.forEach { person ->
                put(person.personId, formatDoubleToBrlMask(person.remainingAmount))
            }
        }
    }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pagar fatura") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Account picker
                if (accounts.isNotEmpty()) {
                    Text(
                        text = "Conta pagadora",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedForeground,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        accounts.forEach { account ->
                            val isSelected = account.id == selectedAccountId
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                    .background(if (isSelected) colors.accent else colors.background)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) colors.brandStrong else colors.border,
                                        shape = RoundedCornerShape(OpenMonetisRadii.Control),
                                    )
                                    .clickable { selectedAccountId = account.id }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OpenMonetisBrandLogo(
                                    logo = account.logo,
                                    fallbackIcon = Icons.Outlined.AccountBalance,
                                    size = 24.dp,
                                    cornerRadius = 6.dp,
                                )
                                Text(
                                    text = account.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                OpenMonetisDatePickerField(
                    label = "Data do pagamento",
                    isoDate = paidAtInput,
                    onDateSelected = {
                        paidAtInput = it
                        localError = null
                    },
                )

                Text(
                    text = "Valores por pessoa",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedForeground,
                )

                payablePeople.forEach { person ->
                    val checked = selectedPeople[person.personId] == true
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { selectedPeople[person.personId] = it },
                                colors = CheckboxDefaults.colors(checkedColor = colors.brandStrong),
                            )
                            OpenMonetisPersonAvatar(
                                name = person.personName,
                                avatarUrl = person.personAvatarUrl,
                                size = 26.dp,
                            )
                            Text(
                                text = person.personName,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.foreground,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        AnimatedVisibility(visible = checked) {
                            OpenMonetisCurrencyField(
                                value = amountInputs[person.personId].orEmpty(),
                                onValueChange = {
                                    amountInputs[person.personId] = it
                                    localError = null
                                },
                                label = "",
                                placeholder = "0,00",
                            )
                        }
                    }
                }

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.destructive,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val date = paidAtInput.trim()
                    if (runCatching { LocalDate.parse(date) }.isFailure) {
                        localError = "Use a data no formato AAAA-MM-DD."
                        return@TextButton
                    }
                    val allocations = mutableListOf<InvoicePaymentAllocationInput>()
                    for (person in payablePeople) {
                        if (selectedPeople[person.personId] != true) continue
                        val raw = parseBrlCurrencyMask(amountInputs[person.personId].orEmpty())
                        if (raw == null || raw <= 0.0) {
                            localError = "Valor inválido para ${person.personName}."
                            return@TextButton
                        }
                        if (raw > person.remainingAmount + 0.005) {
                            localError = "O valor de ${person.personName} excede ${MoneyFormatter.formatBrl(person.remainingAmount)}."
                            return@TextButton
                        }
                        val rounded = (raw * 100.0).roundToInt() / 100.0
                        allocations += InvoicePaymentAllocationInput(personId = person.personId, amount = rounded)
                    }
                    if (allocations.isEmpty()) {
                        localError = "Selecione pelo menos uma pessoa para pagar."
                        return@TextButton
                    }
                    val hasAdminAllocation = allocations.any { alloc ->
                        payablePeople.firstOrNull { it.personId == alloc.personId }?.personRole == "admin"
                    }
                    onConfirm(
                        CreateInvoicePaymentPayload(
                            accountId = if (hasAdminAllocation) selectedAccountId else null,
                            paidAt = date,
                            allocations = allocations,
                        ),
                    )
                },
            ) {
                Text("Confirmar pagamento", color = colors.brandStrong)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}
