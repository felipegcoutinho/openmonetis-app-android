package com.openmonetis.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.roundToLong

private val PT_BR_LOCALE = Locale.forLanguageTag("pt-BR")

private val MONTHS_TITLE_ABBR = arrayOf(
    "Jan.", "Fev.", "Mar.", "Abr.", "Mai.", "Jun.",
    "Jul.", "Ago.", "Set.", "Out.", "Nov.", "Dez.",
)

/**
 * Formats an ISO date ("2026-12-10") as "10 de Dez. 2026".
 */
fun formatPrettyDatePtBr(isoDate: String): String {
    val parsed = runCatching { LocalDate.parse(isoDate.take(10)) }.getOrNull() ?: return isoDate
    val monthAbbr = MONTHS_TITLE_ABBR.getOrElse(parsed.monthValue - 1) { "" }
    return "${parsed.dayOfMonth} de $monthAbbr ${parsed.year}"
}

/**
 * Right-to-left BRL currency mask helper:
 * takes any user input, strips non-digits, interprets as cents, and returns "1.234,56" (or "" when 0).
 */
fun maskBrlCurrencyInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.trimStart('0')
    if (digits.isEmpty()) return ""
    val cents = digits.take(12).toLongOrNull() ?: return ""
    if (cents == 0L) return ""
    val value = cents / 100.0
    val symbols = DecimalFormatSymbols(PT_BR_LOCALE).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    return DecimalFormat("#,##0.00", symbols).format(value)
}

fun formatDoubleToBrlMask(amount: Double): String {
    if (amount <= 0.004) return ""
    val cents = (amount * 100.0).roundToLong()
    return maskBrlCurrencyInput(cents.toString())
}

fun parseBrlCurrencyMask(masked: String): Double? {
    val cleaned = masked
        .replace("R$", "")
        .replace(" ", "")
        .replace(".", "")
        .replace(',', '.')
        .trim()
    return cleaned.toDoubleOrNull()?.takeIf { it > 0.0 }
}

/**
 * Standardized BRL currency text field with automatic right-to-left cents mask ("1.250,00"),
 * pinned end cursor, and clean "R$" prefix.
 */
@Composable
fun OpenMonetisCurrencyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "0,00",
    enabled: Boolean = true,
    errorText: String? = null,
) {
    val colors = OpenMonetisTheme.colors
    val isError = !errorText.isNullOrBlank()
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.foreground,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        OutlinedTextField(
            value = currencyTextFieldValue(value),
            onValueChange = { next -> onValueChange(maskBrlCurrencyInput(next.text)) },
            enabled = enabled,
            singleLine = true,
            isError = isError,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge.asTabularMono(),
                    color = colors.mutedForeground.copy(alpha = 0.72f),
                )
            },
            leadingIcon = {
                Text(
                    text = "R$",
                    style = MaterialTheme.typography.titleSmall.asTabularMono().copy(fontWeight = FontWeight.SemiBold),
                    color = colors.mutedForeground,
                    modifier = Modifier.padding(start = 12.dp, end = 2.dp),
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(OpenMonetisRadii.Control),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.card,
                unfocusedContainerColor = colors.card,
                disabledContainerColor = colors.muted,
                focusedBorderColor = colors.brandStrong,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.destructive,
                focusedTextColor = colors.foreground,
                unfocusedTextColor = colors.foreground,
                cursorColor = colors.brandStrong,
            ),
            textStyle = MaterialTheme.typography.bodyLarge.asTabularMono().copy(fontWeight = FontWeight.Medium),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 58.dp),
        )
        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.destructive,
                modifier = Modifier.padding(start = 2.dp, top = 6.dp),
            )
        }
    }
}

/**
 * Standardized date selector field formatted as "10 de Dez. 2026" that opens
 * a native Material 3 Calendar DatePickerDialog on click.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenMonetisDatePickerField(
    label: String,
    isoDate: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Selecionar data",
    enabled: Boolean = true,
    onClear: (() -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    var showPicker by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(OpenMonetisRadii.Control)
    val hasDate = isoDate.trim().length >= 10

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.foreground,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.card)
                .border(1.dp, colors.border, shape)
                .clickable(enabled = enabled) { showPicker = true }
                .padding(start = 14.dp, end = if (hasDate && onClear != null) 6.dp else 14.dp, top = 13.dp, bottom = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = if (hasDate) colors.brandStrong else colors.mutedForeground,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = if (hasDate) formatPrettyDatePtBr(isoDate) else placeholder,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (hasDate) FontWeight.Medium else FontWeight.Normal,
                ),
                color = if (hasDate) colors.foreground else colors.mutedForeground.copy(alpha = 0.72f),
                modifier = Modifier.weight(1f),
            )
            if (hasDate && onClear != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Limpar data",
                        tint = colors.mutedForeground,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Escolher data",
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    if (showPicker) {
        val initialMillis = runCatching {
            val target = if (hasDate) LocalDate.parse(isoDate.take(10)) else LocalDate.now()
            target.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onDateSelected(picked.toString())
                        }
                        showPicker = false
                    },
                ) {
                    Text("Confirmar", color = colors.brandStrong, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/**
 * Helper to keep cursor pinned to end for BasicTextField masked currency inputs.
 */
fun currencyTextFieldValue(masked: String): TextFieldValue =
    TextFieldValue(text = masked, selection = TextRange(masked.length))
