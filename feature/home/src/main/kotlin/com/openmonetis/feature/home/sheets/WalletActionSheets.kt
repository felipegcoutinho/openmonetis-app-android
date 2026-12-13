package com.openmonetis.feature.home.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisCurrencyField
import com.openmonetis.core.designsystem.components.OpenMonetisDatePickerField
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.parseBrlCurrencyMask
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.AccountBalanceAdjustmentPreview
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.AddAccountYieldPayload
import com.openmonetis.core.model.AdjustAccountBalancePayload
import com.openmonetis.core.model.AdjustInvoicePayload
import com.openmonetis.core.model.CardItem
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.UpdateInvoiceDatesPayload
import com.openmonetis.core.model.YearMonthPeriod
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs

private val BRAZIL_ZONE: ZoneId = ZoneId.of("America/Sao_Paulo")

private fun defaultDateForPeriod(period: YearMonthPeriod, capAtToday: Boolean): String {
    val today = LocalDate.now(BRAZIL_ZONE)
    val ym = YearMonth.of(period.year, period.month)
    val endOfPeriod = ym.atEndOfMonth()
    return when {
        today.year == period.year && today.monthValue == period.month -> today.toString()
        capAtToday && endOfPeriod.isAfter(today) -> today.toString()
        else -> endOfPeriod.toString()
    }
}

private fun parseSignedCurrencyOrZero(masked: String, isNegative: Boolean): Double {
    val magnitude = parseBrlCurrencyMask(masked) ?: 0.0
    return if (isNegative && magnitude > 0.0) -magnitude else magnitude
}

@Composable
fun AddAccountYieldSheetContent(
    account: AccountItem,
    period: YearMonthPeriod,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSubmit: (AddAccountYieldPayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var mode by remember(account.id) { mutableStateOf("amount") } // "amount" | "currentBalance"
    var amountInput by remember(account.id) { mutableStateOf("") }
    var balanceInput by remember(account.id) {
        mutableStateOf(if (abs(account.balance) > 0.004) formatDoubleToBrlMask(abs(account.balance)) else "")
    }
    var isNegativeBalance by remember(account.id) { mutableStateOf(account.balance < 0.0) }
    var date by remember(account.id, period) { mutableStateOf(defaultDateForPeriod(period, capAtToday = false)) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Adicionar rendimento",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
            )
            Text(
                text = "Informe o rendimento recebido ou o saldo que aparece na conta real.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
            )
        }

        // Account summary pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                .background(colors.secondary)
                .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = account.name,
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            Text(
                text = "Saldo atual: ${MoneyFormatter.formatBrl(account.balance)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }

        // Mode segmented bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                .background(colors.secondary)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val innerRadius = OpenMonetisRadii.concentricInner(OpenMonetisRadii.Control, 4.dp)
            listOf(
                "amount" to "Valor do rendimento",
                "currentBalance" to "Saldo da conta real",
            ).forEach { (key, label) ->
                val selected = mode == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(innerRadius))
                        .background(if (selected) colors.card else colors.secondary)
                        .then(
                            if (selected) Modifier.border(1.dp, colors.border, RoundedCornerShape(innerRadius))
                            else Modifier,
                        )
                        .clickable(enabled = !isSubmitting) {
                            mode = key
                            localError = null
                        }
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.foreground else colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (mode == "amount") {
            OpenMonetisCurrencyField(
                value = amountInput,
                onValueChange = {
                    amountInput = it
                    localError = null
                },
                label = "Valor do rendimento",
                placeholder = "0,00",
                enabled = !isSubmitting,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SignToggleRow(
                    isNegative = isNegativeBalance,
                    enabled = !isSubmitting,
                    onToggle = {
                        isNegativeBalance = it
                        localError = null
                    },
                )
                OpenMonetisCurrencyField(
                    value = balanceInput,
                    onValueChange = {
                        balanceInput = it
                        localError = null
                    },
                    label = "Saldo atual na conta real",
                    placeholder = "0,00",
                    enabled = !isSubmitting,
                )
                Text(
                    text = "O rendimento será calculado pela diferença entre os dois saldos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
        }

        OpenMonetisDatePickerField(
            label = "Data do rendimento",
            isoDate = date,
            onDateSelected = {
                date = it
                localError = null
            },
            enabled = !isSubmitting,
        )

        val shownError = localError ?: errorMessage
        if (!shownError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = shownError, tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = "Adicionar rendimento",
            onClick = {
                if (mode == "amount") {
                    val parsed = parseBrlCurrencyMask(amountInput)
                    if (parsed == null || parsed <= 0.0) {
                        localError = "Informe um valor de rendimento maior que zero."
                        return@OpenMonetisPrimaryButton
                    }
                    onSubmit(
                        AddAccountYieldPayload(
                            mode = "amount",
                            amount = parsed,
                            date = date,
                        ),
                    )
                } else {
                    val parsedBalance = parseSignedCurrencyOrZero(balanceInput, isNegativeBalance)
                    if (parsedBalance <= account.balance + 0.004) {
                        localError = "O saldo real precisa ser maior que o saldo atual."
                        return@OpenMonetisPrimaryButton
                    }
                    onSubmit(
                        AddAccountYieldPayload(
                            mode = "currentBalance",
                            balance = parsedBalance,
                            date = date,
                        ),
                    )
                }
            },
            loading = isSubmitting,
            leadingIcon = Icons.AutoMirrored.Outlined.TrendingUp,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun AdjustAccountBalanceSheetContent(
    account: AccountItem,
    period: YearMonthPeriod,
    isSubmitting: Boolean,
    errorMessage: String?,
    onPreview: suspend (AdjustAccountBalancePayload) -> AccountBalanceAdjustmentPreview?,
    onSubmit: (AdjustAccountBalancePayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var balanceInput by remember(account.id) {
        mutableStateOf(if (abs(account.balance) > 0.004) formatDoubleToBrlMask(abs(account.balance)) else "")
    }
    var isNegative by remember(account.id) { mutableStateOf(account.balance < 0.0) }
    var date by remember(account.id, period) { mutableStateOf(defaultDateForPeriod(period, capAtToday = true)) }
    var preview by remember { mutableStateOf<AccountBalanceAdjustmentPreview?>(null) }
    var isLoadingPreview by remember { mutableStateOf(false) }

    val desiredBalance = parseSignedCurrencyOrZero(balanceInput, isNegative)

    LaunchedEffect(account.id, desiredBalance, date) {
        isLoadingPreview = true
        delay(260)
        preview = onPreview(AdjustAccountBalancePayload(balance = desiredBalance, date = date))
        isLoadingPreview = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Ajustar saldo",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
            )
            Text(
                text = "Informe o saldo correto. A diferença será registrada como um lançamento.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                .background(colors.secondary)
                .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = account.name,
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            Text(
                text = "Saldo acumulado até ${period.fullLabelPtBr()}: ${MoneyFormatter.formatBrl(account.balance)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SignToggleRow(
                isNegative = isNegative,
                enabled = !isSubmitting,
                onToggle = { isNegative = it },
            )
            OpenMonetisCurrencyField(
                value = balanceInput,
                onValueChange = { balanceInput = it },
                label = "Saldo correto",
                placeholder = "0,00",
                enabled = !isSubmitting,
            )
            Text(
                text = "A entrada ou saída necessária será calculada automaticamente.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }

        OpenMonetisDatePickerField(
            label = "Data do ajuste",
            isoDate = date,
            onDateSelected = { date = it },
            enabled = !isSubmitting,
        )

        // Adjustment preview banner
        if (isLoadingPreview) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.brand)
                Text(
                    text = "Calculando diferença do ajuste...",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
        } else if (preview != null) {
            val diff = preview!!.adjustmentAmount
            val previewMsg = when {
                abs(diff) < 0.005 -> "O saldo já está igual ao valor informado. Nenhum lançamento será criado."
                diff > 0 -> "Será registrada uma entrada de ajuste de ${MoneyFormatter.formatBrl(diff)}."
                else -> "Será registrada uma saída de ajuste de ${MoneyFormatter.formatBrl(abs(diff))}."
            }
            OpenMonetisStatusBanner(
                message = previewMsg,
                tone = if (abs(diff) < 0.005) BannerTone.INFO else BannerTone.SUCCESS,
            )
        }

        if (!errorMessage.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = errorMessage, tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = "Ajustar saldo",
            onClick = {
                onSubmit(
                    AdjustAccountBalancePayload(
                        balance = desiredBalance,
                        date = date,
                    ),
                )
            },
            loading = isSubmitting,
            leadingIcon = Icons.Outlined.Balance,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun AdjustInvoiceSheetContent(
    card: CardItem,
    period: YearMonthPeriod,
    people: List<PersonItem>,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSubmit: (AdjustInvoicePayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val summary = card.invoiceSummary
    var amountInput by remember(card.id, summary.amount) {
        mutableStateOf(if (summary.amount > 0.004) formatDoubleToBrlMask(summary.amount) else "")
    }
    var date by remember(card.id, period) { mutableStateOf(defaultDateForPeriod(period, capAtToday = false)) }
    var selectedPersonId by remember(card.id, people) {
        mutableStateOf(people.firstOrNull { it.isAdmin }?.id ?: people.firstOrNull()?.id.orEmpty())
    }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Ajustar fatura",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
            )
            Text(
                text = "Informe o total correto. A diferença aumentará ou reduzirá as despesas da fatura.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                .background(colors.secondary)
                .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            Text(
                text = "Valor atual: ${MoneyFormatter.formatBrl(summary.amount)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }

        OpenMonetisCurrencyField(
            value = amountInput,
            onValueChange = {
                amountInput = it
                localError = null
            },
            label = "Novo valor da fatura",
            placeholder = "0,00",
            enabled = !isSubmitting,
        )

        if (people.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pessoa responsável",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.foreground,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    people.forEach { person ->
                        val selected = person.id == selectedPersonId
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(if (selected) colors.primary else colors.card)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) colors.primary else colors.border,
                                    shape = RoundedCornerShape(OpenMonetisRadii.Pill),
                                )
                                .clickable(enabled = !isSubmitting) {
                                    selectedPersonId = person.id
                                    localError = null
                                }
                                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OpenMonetisPersonAvatar(
                                name = person.name,
                                avatarUrl = person.effectiveAvatarUrl,
                                size = 22.dp,
                            )
                            Text(
                                text = person.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.primaryForeground else colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        OpenMonetisDatePickerField(
            label = "Data do ajuste",
            isoDate = date,
            onDateSelected = {
                date = it
                localError = null
            },
            enabled = !isSubmitting,
        )

        val shownError = localError ?: errorMessage
        if (!shownError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = shownError, tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = "Ajustar fatura",
            onClick = {
                val parsedAmount = parseBrlCurrencyMask(amountInput) ?: 0.0
                if (selectedPersonId.isBlank()) {
                    localError = "Selecione uma pessoa responsável."
                    return@OpenMonetisPrimaryButton
                }
                onSubmit(
                    AdjustInvoicePayload(
                        amount = parsedAmount,
                        date = date,
                        personId = selectedPersonId,
                    ),
                )
            },
            loading = isSubmitting,
            leadingIcon = Icons.Outlined.Balance,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun InvoiceDatesSheetContent(
    card: CardItem,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSubmit: (UpdateInvoiceDatesPayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var closingDate by remember(card.id, card.invoiceSummary.closingDate) {
        mutableStateOf(card.invoiceSummary.closingDate.take(10))
    }
    var dueDate by remember(card.id, card.invoiceSummary.dueDate) {
        mutableStateOf(card.invoiceSummary.dueDate.take(10))
    }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Ajustar datas da fatura",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
            )
            Text(
                text = "Altere somente esta fatura de ${card.name}. A regra padrão do cartão será preservada.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
            )
        }

        OpenMonetisDatePickerField(
            label = "Data de fechamento",
            isoDate = closingDate,
            onDateSelected = {
                closingDate = it
                localError = null
            },
            enabled = !isSubmitting,
        )

        OpenMonetisDatePickerField(
            label = "Data de vencimento",
            isoDate = dueDate,
            onDateSelected = {
                dueDate = it
                localError = null
            },
            enabled = !isSubmitting,
        )

        val shownError = localError ?: errorMessage
        if (!shownError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = shownError, tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = "Salvar datas",
            onClick = {
                if (closingDate.length < 10 || dueDate.length < 10) {
                    localError = "Informe as duas datas."
                    return@OpenMonetisPrimaryButton
                }
                if (closingDate >= dueDate) {
                    localError = "O fechamento precisa acontecer antes do vencimento."
                    return@OpenMonetisPrimaryButton
                }
                onSubmit(
                    UpdateInvoiceDatesPayload(
                        closingDate = closingDate,
                        dueDate = dueDate,
                    ),
                )
            },
            loading = isSubmitting,
            leadingIcon = Icons.Outlined.CalendarMonth,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun SignToggleRow(
    isNegative: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(false to "Positivo (+)", true to "Negativo (-)").forEach { (neg, label) ->
            val selected = isNegative == neg
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                    .background(
                        when {
                            selected && neg -> colors.destructive.copy(alpha = 0.16f)
                            selected -> colors.brand.copy(alpha = 0.16f)
                            else -> colors.secondary
                        },
                    )
                    .border(
                        width = 1.dp,
                        color = when {
                            selected && neg -> colors.destructive.copy(alpha = 0.45f)
                            selected -> colors.brandStrong.copy(alpha = 0.45f)
                            else -> colors.border
                        },
                        shape = RoundedCornerShape(OpenMonetisRadii.Pill),
                    )
                    .clickable(enabled = enabled) { onToggle(neg) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = when {
                        selected && neg -> colors.destructive
                        selected -> colors.brandStrong
                        else -> colors.mutedForeground
                    },
                )
            }
        }
    }
}
