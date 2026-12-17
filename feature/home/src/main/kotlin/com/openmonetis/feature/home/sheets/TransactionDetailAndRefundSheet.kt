package com.openmonetis.feature.home.sheets

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisEstablishmentLogo
import com.openmonetis.core.designsystem.components.OpenMonetisCurrencyField
import com.openmonetis.core.designsystem.components.OpenMonetisDatePickerField
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.parseBrlCurrencyMask
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.TransactionActionScope
import com.openmonetis.core.model.TransactionAttachmentItem
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.feature.home.TransactionDetailState
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

@Composable
fun TransactionDetailSheetContent(
    detail: TransactionDetailState,
    hideValues: Boolean,
    isSettling: Boolean,
    onToggleSettlement: () -> Unit,
    onEdit: (TransactionItem) -> Unit,
    onDuplicate: (TransactionItem) -> Unit,
    onDelete: (TransactionItem, TransactionActionScope) -> Unit,
    onCreateRefund: (amount: Double, receivedAt: String, invoicePeriod: String?, note: String?) -> Unit,
    onOpenAttachment: (TransactionAttachmentItem, onUrlReady: (String) -> Unit) -> Unit,
    onDetachAttachment: (TransactionAttachmentItem) -> Unit,
    onDismiss: (() -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val item = detail.item
    val isSettled = item.isSettled == true

    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteScope by remember(item.id) { mutableStateOf(TransactionActionScope.SINGLE) }
    var showRefundDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Clean receipt header: Logo + Title + Category + circular Close button (Image 3 right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OpenMonetisEstablishmentLogo(
                name = item.name,
                categoryIcon = item.categoryIcon,
                size = 46.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.foreground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.categoryName
                        ?: when (item.type) {
                            "income" -> "Receita"
                            "transfer" -> "Transferência"
                            else -> "Despesa"
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onDismiss != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.secondary)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Fechar",
                        tint = colors.foreground,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Giant Hero Amount + Date subtitle
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OpenMonetisMoneyText(
                amount = if (item.type == "expense") -abs(item.displayAmount) else abs(item.displayAmount),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = when (item.type) {
                    "income" -> colors.success
                    "transfer" -> colors.info
                    else -> colors.foreground
                },
                hideValues = hideValues,
                showPlusSign = item.type == "income",
                animateChanges = false,
                mutedDecimals = true,
            )
            val dateLine = buildList {
                add(MoneyFormatter.formatCompactDatePtBr(item.purchaseDate))
                if (item.currentInstallment != null && item.installmentCount != null) {
                    add("Parcela ${item.currentInstallment}/${item.installmentCount}")
                }
                if (item.isRecurring) {
                    add(recurrenceLabelPtBr(item.recurrenceFrequency))
                }
            }.joinToString(" · ")
            Text(
                text = dateLine,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
            )
        }

        // Refund badge if partially/fully refunded or is a refund
        if (item.refundedAmount > 0.004) {
            OpenMonetisStatusBanner(
                message = "Estornado: ${MoneyFormatter.formatBrl(item.refundedAmount)} · Disponível para estorno: ${MoneyFormatter.formatBrl(item.refundableAmount)}",
                tone = BannerTone.INFO,
            )
        } else if (item.refundSourceId != null) {
            OpenMonetisStatusBanner(
                message = "Este lançamento é um estorno vinculado a uma despesa.",
                tone = BannerTone.INFO,
            )
        }

        AnimatedVisibility(visible = !detail.errorMessage.isNullOrBlank()) {
            OpenMonetisStatusBanner(
                message = detail.errorMessage.orEmpty(),
                tone = BannerTone.ERROR,
            )
        }

        // Quick action tiles row (Edit, Refund, Duplicate, Delete)
        if (item.canEditOrDelete) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.Edit,
                    label = "Editar",
                    tint = colors.foreground,
                    enabled = !detail.isSubmittingAction,
                    onClick = { onEdit(item) },
                    modifier = Modifier.weight(1f),
                )
                if (item.canRefund) {
                    QuickActionTile(
                        icon = Icons.Outlined.Replay,
                        label = "Estornar",
                        tint = colors.info,
                        enabled = !detail.isSubmittingAction,
                        onClick = { showRefundDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
                QuickActionTile(
                    icon = Icons.Outlined.ContentCopy,
                    label = "Duplicar",
                    tint = colors.foreground,
                    enabled = !detail.isSubmittingAction,
                    onClick = { onDuplicate(item) },
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Excluir",
                    tint = colors.destructive,
                    enabled = !detail.isSubmittingAction,
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Clean Details key-value table directly on the sheet (Image 3 right)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Detalhes",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.foreground,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            val originLabel = item.cardName
                ?: item.accountName
                ?: if (item.sourceAccountName != null && item.destinationAccountName != null) {
                    "${item.sourceAccountName} → ${item.destinationAccountName}"
                } else {
                    null
                }
            if (originLabel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (item.cardName != null) "Cartão" else "Conta",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OpenMonetisBrandLogo(
                            logo = item.cardLogo ?: item.accountLogo ?: item.sourceAccountLogo,
                            fallbackIcon = if (item.cardName != null) Icons.Outlined.CreditCard else Icons.Outlined.AccountBalance,
                            size = 22.dp,
                            cornerRadius = 6.dp,
                        )
                        Text(
                            text = originLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider(color = colors.border)
            }

            item.paymentMethod?.let {
                DetailMetaRow("Forma de pagamento", paymentMethodLabelPtBr(it))
                HorizontalDivider(color = colors.border)
            }

            if (item.canToggleSettlement) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isSettled) colors.success else colors.warning),
                        )
                        Text(
                            text = if (isSettled) "Confirmado" else "Pendente",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSettled) colors.success else colors.warning,
                        )
                    }
                }
                HorizontalDivider(color = colors.border)
            }

            item.personName?.let { personName ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Pessoa",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OpenMonetisPersonAvatar(
                            name = personName,
                            avatarUrl = item.personAvatarUrl,
                            size = 24.dp,
                        )
                        Text(
                            text = personName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                        )
                    }
                }
                HorizontalDivider(color = colors.border)
            }

            if (item.currentInstallment != null && item.installmentCount != null) {
                DetailMetaRow("Parcela", "${item.currentInstallment} de ${item.installmentCount}")
                HorizontalDivider(color = colors.border)
            }
            if (item.isRecurring) {
                DetailMetaRow("Recorrência", recurrenceLabelPtBr(item.recurrenceFrequency))
                HorizontalDivider(color = colors.border)
            }
        }

        // Notes section: label + discreet card with the full note text
        item.note?.trim()?.takeIf { it.isNotEmpty() }?.let { noteText ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Notas",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.mutedForeground,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.secondary.copy(alpha = if (colors.isDark) 0.55f else 0.7f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = noteText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.foreground,
                    )
                }
            }
        }

        // Split shares section
        if (item.splitShares.size >= 2) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Divisão entre pessoas",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.mutedForeground,
                )
                OpenMonetisSurfaceCard(
                    containerColor = colors.background,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    item.splitShares.forEachIndexed { idx, share ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OpenMonetisPersonAvatar(
                                name = share.personName,
                                avatarUrl = share.personAvatarUrl,
                                size = 28.dp,
                            )
                            Text(
                                text = share.personName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.foreground,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            OpenMonetisMoneyText(
                                amount = abs(share.amount),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.foreground,
                                hideValues = hideValues,
                                animateChanges = false,
                            )
                        }
                        if (idx < item.splitShares.lastIndex) {
                            HorizontalDivider(color = colors.border)
                        }
                    }
                }
            }
        }

        // Attachments section
        if (item.hasAttachments || detail.attachments.isNotEmpty() || detail.isLoadingAttachments) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Comprovantes",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.mutedForeground,
                )
                OpenMonetisSurfaceCard(
                    containerColor = colors.background,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    if (detail.isLoadingAttachments && detail.attachments.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.brand,
                            )
                        }
                    } else if (detail.attachments.isEmpty()) {
                        Text(
                            text = "Nenhum anexo disponível.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(8.dp),
                        )
                    } else {
                        detail.attachments.forEachIndexed { idx, attachment ->
                            val isPdf = attachment.mimeType.contains("pdf", ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenAttachment(attachment) { signedUrl ->
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(signedUrl))
                                                context.startActivity(intent)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.AttachFile,
                                    contentDescription = null,
                                    tint = colors.brandStrong,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = attachment.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = formatBytes(attachment.fileSize),
                                        style = MaterialTheme.typography.labelSmall.asTabularMono(),
                                        color = colors.mutedForeground,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = "Abrir",
                                    tint = colors.mutedForeground,
                                    modifier = Modifier.size(18.dp),
                                )
                                IconButton(
                                    onClick = { onDetachAttachment(attachment) },
                                    enabled = !detail.isSubmittingAction,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remover anexo",
                                        tint = colors.destructive,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (idx < detail.attachments.lastIndex) {
                                HorizontalDivider(color = colors.border)
                            }
                        }
                    }
                }
            }
        }

        // Settlement action
        if (item.canToggleSettlement) {
            if (isSettled) {
                OpenMonetisSecondaryButton(
                    text = if (isSettling) "Atualizando..." else "Desfazer baixa",
                    onClick = onToggleSettlement,
                    enabled = !isSettling && !detail.isSubmittingAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OpenMonetisPrimaryButton(
                    text = if (isSettling) "Confirmando..." else "Dar baixa",
                    onClick = onToggleSettlement,
                    loading = isSettling,
                    enabled = !detail.isSubmittingAction,
                    leadingIcon = Icons.Outlined.CheckCircle,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Excluir lançamento?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (item.supportsSeriesScope) {
                            "Escolha quais ocorrências de \"${item.name}\" deseja excluir."
                        } else {
                            "\"${item.name}\" será excluído permanentemente."
                        },
                    )
                    if (item.supportsSeriesScope) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TransactionActionScope.entries.forEach { scope ->
                                val selected = scope == deleteScope
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                        .background(if (selected) colors.accent else colors.background)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) colors.brandStrong else colors.border,
                                            shape = RoundedCornerShape(OpenMonetisRadii.Control),
                                        )
                                        .clickable { deleteScope = scope }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = scope.labelPtBr,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) colors.foreground else colors.mutedForeground,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(item, if (item.supportsSeriesScope) deleteScope else TransactionActionScope.SINGLE)
                    },
                ) {
                    Text("Excluir", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    if (showRefundDialog) {
        TransactionRefundDialog(
            transaction = item,
            onDismiss = { showRefundDialog = false },
            onConfirm = { amount, receivedAt, invoicePeriod, note ->
                showRefundDialog = false
                onCreateRefund(amount, receivedAt, invoicePeriod, note)
            },
        )
    }
}

@Composable
private fun TransactionRefundDialog(
    transaction: TransactionItem,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, receivedAt: String, invoicePeriod: String?, note: String?) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val maxAmount = transaction.refundableAmount.coerceAtLeast(0.0)
    var amountInput by remember(transaction.id) {
        mutableStateOf(formatDoubleToBrlMask(maxAmount))
    }
    var dateInput by remember(transaction.id) { mutableStateOf(LocalDate.now().toString()) }
    var noteInput by remember(transaction.id) { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Registrar estorno") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Disponível para estornar: ${MoneyFormatter.formatBrl(maxAmount)}",
                    style = MaterialTheme.typography.bodyMedium.asTabularMono(),
                    color = colors.mutedForeground,
                )
                OpenMonetisCurrencyField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it
                        localError = null
                    },
                    label = "Valor do estorno",
                    placeholder = "0,00",
                )
                OpenMonetisDatePickerField(
                    label = "Data de recebimento",
                    isoDate = dateInput,
                    onDateSelected = {
                        dateInput = it
                        localError = null
                    },
                )
                OpenMonetisTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = "Observação",
                    placeholder = "Opcional",
                )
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
                    val parsed = parseBrlCurrencyMask(amountInput)
                    if (parsed == null || parsed <= 0.0) {
                        localError = "Informe um valor maior que zero."
                        return@TextButton
                    }
                    if (parsed > maxAmount + 0.005) {
                        localError = "O estorno não pode exceder ${MoneyFormatter.formatBrl(maxAmount)}."
                        return@TextButton
                    }
                    val trimmedDate = dateInput.trim()
                    if (runCatching { LocalDate.parse(trimmedDate) }.isFailure) {
                        localError = "Use a data no formato AAAA-MM-DD."
                        return@TextButton
                    }
                    val invoicePeriod = if (transaction.paymentMethod == "credit_card") {
                        transaction.period
                    } else {
                        null
                    }
                    onConfirm(
                        parsed,
                        trimmedDate,
                        invoicePeriod,
                        noteInput.trim().takeIf { it.isNotEmpty() },
                    )
                },
            ) {
                Text("Confirmar estorno", color = colors.brandStrong)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) 0.96f else 1f,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "detailActionScale",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
            .background(colors.background)
            .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else colors.mutedForeground.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = if (enabled) colors.foreground else colors.mutedForeground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.mutedForeground,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.foreground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun paymentMethodLabelPtBr(method: String): String = when (method) {
    "pix" -> "Pix"
    "credit_card" -> "Cartão de crédito"
    "debit_card" -> "Cartão de débito"
    "bank_transfer" -> "Transferência"
    "boleto" -> "Boleto"
    "cash" -> "Dinheiro"
    "benefits" -> "Benefício"
    else -> method
}

private fun recurrenceLabelPtBr(frequency: String?): String = when (frequency) {
    "weekly" -> "Semanal"
    "biweekly" -> "Quinzenal"
    "monthly" -> "Mensal"
    "yearly" -> "Anual"
    else -> "Recorrente"
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> "%.1f MB".format(Locale.forLanguageTag("pt-BR"), bytes / 1_048_576.0)
    bytes >= 1_024L -> "${bytes / 1_024L} KB"
    else -> "$bytes B"
}
