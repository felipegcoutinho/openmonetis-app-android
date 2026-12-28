package com.openmonetis.feature.home.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.InvoicePeriodChoice
import com.openmonetis.core.model.YearMonthPeriod

/** Which invoice the purchase goes to: the one the API calculated, or the month the user picked. */
@Composable
internal fun ComposerInvoiceField(
    title: String,
    invoice: InvoicePeriodChoice,
    isLoadingQuote: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val label = invoice.effective?.let(YearMonthPeriod::parse)?.fullLabelPtBr()
    val support = when {
        invoice.selected != null && invoice.selected == invoice.original -> "Fatura atual deste lançamento"
        invoice.selected != null -> "Escolhida por você"
        invoice.quoted != null -> "Prevista pela data da compra e pelo fechamento"
        isLoadingQuote -> "Consultando o fechamento do cartão"
        else -> "Sem previsão agora. Você pode escolher o mês."
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
            .background(colors.background)
            .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
            .clickable(onClickLabel = "Escolher a fatura", role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.mutedForeground,
            )
            Text(
                text = label ?: if (isLoadingQuote) "Calculando…" else "Calculada ao salvar",
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            Text(
                text = support,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
        Text(
            text = "Alterar",
            style = MaterialTheme.typography.labelLarge,
            color = colors.brandStrong,
        )
    }
}

/** Month grid with a year navigator. Selecting `null` goes back to the automatic invoice. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ComposerInvoiceSheet(
    invoice: InvoicePeriodChoice,
    fallbackPeriod: String,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val effective = invoice.effective?.let(YearMonthPeriod::parse)
    val quoted = invoice.quoted?.let(YearMonthPeriod::parse)
    var year by remember {
        mutableIntStateOf((effective ?: YearMonthPeriod.parse(fallbackPeriod) ?: YearMonthPeriod.current()).year)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.foreground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Escolha a fatura",
                style = MaterialTheme.typography.titleMedium,
                color = colors.foreground,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { year -= 1 }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Ano anterior", tint = colors.foreground)
                }
                Text(
                    text = year.toString(),
                    style = MaterialTheme.typography.titleMedium.asTabularMono(),
                    color = colors.foreground,
                )
                IconButton(onClick = { year += 1 }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Próximo ano", tint = colors.foreground)
                }
            }
            (1..12).chunked(3).forEach { months ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    months.forEach { month ->
                        val period = YearMonthPeriod(year, month)
                        InvoiceMonthCell(
                            period = period,
                            isSelected = period == effective,
                            isQuoted = period == quoted,
                            onClick = { onSelect(period.apiValue) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            if (quoted != null && invoice.selected != null && invoice.selected != invoice.quoted) {
                OpenMonetisSecondaryButton(
                    text = "Usar a prevista: ${quoted.fullLabelPtBr()}",
                    onClick = { onSelect(null) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun InvoiceMonthCell(
    period: YearMonthPeriod,
    isSelected: Boolean,
    isQuoted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val shape = RoundedCornerShape(OpenMonetisRadii.Control)
    val description = period.fullLabelPtBr() + if (isQuoted) ", fatura prevista" else ""
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (isSelected) colors.accent else colors.background)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.brandStrong else colors.border,
                shape = shape,
            )
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = period.shortLabelPtBr().substringBefore(' '),
            style = MaterialTheme.typography.titleSmall,
            color = if (isSelected) colors.accentForeground else colors.foreground,
        )
        if (isQuoted) {
            Text(
                text = "Prevista",
                style = MaterialTheme.typography.bodySmall,
                color = if (isSelected) colors.accentForeground else colors.mutedForeground,
            )
        }
    }
}
