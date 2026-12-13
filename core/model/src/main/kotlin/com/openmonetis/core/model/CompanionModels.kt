package com.openmonetis.core.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import java.security.MessageDigest
import kotlin.math.roundToInt

@Serializable
data class DeviceTokenInfo(
    val id: String,
    val name: String,
    val tokenPrefix: String,
    val expiresAt: String,
    val expiresSoon: Boolean = false,
)

@Serializable
data class CreatedDeviceToken(
    val info: DeviceTokenInfo,
    val rawToken: String,
)

@Serializable
data class CompanionTokenVerification(
    val valid: Boolean,
    val tokenId: String? = null,
    val tokenName: String? = null,
    val expiresAt: String? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CompanionInboxPayload(
    val sourceApp: String,
    val sourceAppName: String? = null,
    val originalTitle: String? = null,
    val originalText: String,
    val notificationTimestamp: String,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val timestampFormatVersion: Int = 2,
    val parsedName: String? = null,
    val parsedAmount: Double? = null,
    val clientId: String? = null,
)

@Serializable
data class CompanionBatchItemResult(
    val clientId: String? = null,
    val serverId: String? = null,
    val success: Boolean,
    val error: String? = null,
)

@Serializable
data class CompanionBatchResult(
    val total: Int,
    val success: Int,
    val failed: Int,
    val results: List<CompanionBatchItemResult>,
)

data class MonitoredBankApp(
    val packageName: String,
    val displayName: String,
    val enabledByDefault: Boolean = true,
)

data class ParsedBankNotification(
    val parsedName: String?,
    val parsedAmount: Double?,
    val clientId: String,
)

data class CompanionCaptureRecord(
    val clientId: String,
    val sourceApp: String,
    val sourceAppName: String?,
    val originalTitle: String?,
    val originalText: String,
    val notificationTimestamp: String,
    val parsedName: String?,
    val parsedAmount: Double?,
    val status: CompanionCaptureStatus,
    val attemptCount: Int,
    val lastError: String?,
    val createdAtEpochMs: Long,
)

enum class CompanionCaptureStatus {
    PENDING,
    SENT,
    FAILED,
}

object KnownBrazilianBankApps {
    val catalog: List<MonitoredBankApp> = listOf(
        MonitoredBankApp("com.nu.production", "Nubank"),
        MonitoredBankApp("com.itau", "Itaú"),
        MonitoredBankApp("com.itau.pers", "Itaú Personnalité"),
        MonitoredBankApp("com.itaucard.activity", "Itaú Cartões"),
        MonitoredBankApp("br.com.intermedium", "Inter"),
        MonitoredBankApp("com.bradesco", "Bradesco"),
        MonitoredBankApp("com.bradesco.cartoes", "Bradesco Cartões"),
        MonitoredBankApp("br.com.bradesco.next", "Next"),
        MonitoredBankApp("com.santander.app", "Santander"),
        MonitoredBankApp("br.com.santander.way", "Santander Way"),
        MonitoredBankApp("br.com.bb.android", "Banco do Brasil"),
        MonitoredBankApp("br.com.gabba.Caixa", "Caixa"),
        MonitoredBankApp("com.c6bank.app", "C6 Bank"),
        MonitoredBankApp("com.btg.pactual.banking", "BTG Pactual"),
        MonitoredBankApp("br.com.xp.carteira", "XP"),
        MonitoredBankApp("com.mercadopago.wallet", "Mercado Pago"),
        MonitoredBankApp("com.picpay", "PicPay"),
        MonitoredBankApp("br.com.uol.ps.myaccount", "PagBank"),
        MonitoredBankApp("br.com.sicredi.app", "Sicredi"),
        MonitoredBankApp("br.com.sicoob.sicoobnet", "Sicoob"),
        MonitoredBankApp("br.com.neon", "Neon"),
        MonitoredBankApp("com.transferwise.android", "Wise"),
        MonitoredBankApp("com.google.android.apps.walletnfcrel", "Carteira do Google"),
        MonitoredBankApp("com.samsung.android.spay", "Samsung Wallet"),
    )

    val defaultEnabledPackages: Set<String> = catalog
        .filter { it.enabledByDefault }
        .map { it.packageName }
        .toSet()

    fun displayNameFor(packageName: String): String? =
        catalog.firstOrNull { it.packageName == packageName }?.displayName
}

/**
 * Pure Kotlin parser for Brazilian bank/card/PIX notifications.
 * Filters obvious security/OTP/marketing noise and extracts BRL amounts + merchant/counterparty.
 */
object BankNotificationParser {

    private val BRL_AMOUNT_REGEX = Regex(
        """R\$\s*(\d{1,3}(?:\.\d{3})*,\d{2}|\d+,\d{2})""",
        RegexOption.IGNORE_CASE,
    )

    private val IGNORED_PHRASES = listOf(
        "código de verificação",
        "codigo de verificacao",
        "código de segurança",
        "codigo de seguranca",
        "token de acesso",
        "não compartilhe",
        "nao compartilhe",
        "convide seus amigos",
        "indique e ganhe",
        "atualize seu aplicativo",
        "oferta imperdível",
        "oferta imperdivel",
        "limite pré-aprovado",
        "limite pre-aprovado",
        "empréstimo disponível",
        "emprestimo disponivel",
        "seu saldo está rendendo",
        "fatura fechada",
        "sua fatura fecha",
        "lembrete de vencimento",
    )

    private val TRANSACTION_KEYWORDS = listOf(
        "compra",
        "aprovada",
        "aprovado",
        "pix",
        "transferência",
        "transferencia",
        "pagamento",
        "débito",
        "debito",
        "crédito",
        "credito",
        "recebeu",
        "recebido",
        "enviou",
        "enviado",
        "gasto",
        "saque",
        "boleto",
        "estorno",
        "passou",
        "pagou",
    )

    private val MERCHANT_PATTERNS = listOf(
        // e.g. "Compra de R$ 45,90 aprovada em PADARIA CENTRAL para o cartão..."
        Regex("""(?:aprovad[ao]|realizad[ao]|efetuad[ao]|compra(?:\s+no\s+valor)?)\s+.*?\b(?:em|na|no)\s+(?!R\$)([^.,;!\n]{2,80})""", RegexOption.IGNORE_CASE),
        // e.g. "Você enviou um Pix de R$ 1.250,00 para Maria Souza"
        Regex("""\bpara\s+(?!o\s+cart[ãa]o\b|R\$)([A-ZÀ-Úa-zà-ú0-9][^.,;!\n]{1,70})""", RegexOption.IGNORE_CASE),
        // e.g. "Você recebeu um Pix de R$ 50,00 de João Silva"
        Regex("""\bde\s+(?!R\$|\d)([A-ZÀ-Úa-zà-ú][^.,;!\n]{1,70})""", RegexOption.IGNORE_CASE),
        // e.g. "Compra em UBER TRIP no valor de R$ 23,40"
        Regex("""\b(?:em|na|no)\s+(?!R\$)([A-ZÀ-Ú0-9][A-ZÀ-Úa-zà-ú0-9 *&./-]{1,70}?)(?:\s+(?:no valor|de R\$|por R\$|com o cart[ãa]o|para o cart[ãa]o|via|em \d+x|$))""", RegexOption.IGNORE_CASE),
    )

    fun parse(
        packageName: String,
        title: String?,
        text: String,
        timestampEpochMs: Long,
    ): ParsedBankNotification? {
        val cleanTitle = title?.trim().orEmpty()
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return null

        val combined = if (cleanTitle.isNotEmpty()) "$cleanTitle $cleanText" else cleanText
        val lower = combined.lowercase()

        if (IGNORED_PHRASES.any { lower.contains(it) }) {
            return null
        }

        val amount = extractBrlAmount(combined)
        val hasTransactionKeyword = TRANSACTION_KEYWORDS.any { lower.contains(it) }
        if (amount == null && !hasTransactionKeyword) {
            return null
        }

        val merchant = extractMerchantName(cleanTitle, cleanText)
        val clientId = buildDeterministicClientId(
            packageName = packageName,
            title = cleanTitle,
            text = cleanText,
            timestampEpochMs = timestampEpochMs,
        )

        return ParsedBankNotification(
            parsedName = merchant,
            parsedAmount = amount,
            clientId = clientId,
        )
    }

    internal fun extractBrlAmount(text: String): Double? {
        val match = BRL_AMOUNT_REGEX.find(text) ?: return null
        val numeric = match.groupValues[1]
            .replace(".", "")
            .replace(',', '.')
            .toDoubleOrNull()
            ?: return null
        val rounded = (numeric * 100.0).roundToInt() / 100.0
        return rounded.takeIf { it > 0.0 && it <= 999_999_999.99 }
    }

    internal fun extractMerchantName(title: String, text: String): String? {
        val combined = text.ifBlank { title }
        for (pattern in MERCHANT_PATTERNS) {
            val raw = pattern.find(combined)?.groupValues?.getOrNull(1)?.trim() ?: continue
            val cleaned = cleanMerchantCandidate(raw)
            if (cleaned != null) return cleaned
        }

        // Fallback: if title itself isn't a generic phrase like "Compra aprovada", use it
        val genericTitles = setOf(
            "compra aprovada",
            "compra no crédito",
            "compra no débito",
            "pix enviado",
            "pix recebido",
            "transferência recebida",
            "transferência enviada",
            "notificação",
        )
        val normalizedTitle = title.trim()
        if (
            normalizedTitle.length in 2..80 &&
            normalizedTitle.lowercase() !in genericTitles &&
            !normalizedTitle.contains("R$", ignoreCase = true)
        ) {
            return normalizedTitle.take(160)
        }
        return null
    }

    private fun cleanMerchantCandidate(raw: String): String? {
        var candidate = raw
            .replace(Regex("""\s+(?:no valor de|com o cart[ãa]o|para o cart[ãa]o|no cart[ãa]o|cart[ãa]o final|final \d{4}|via pix|pelo pix).*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+R\$.*$""", RegexOption.IGNORE_CASE), "")
            .trim(' ', '-', ':', '.', ',', ';')

        if (candidate.length < 2) return null
        val lower = candidate.lowercase()
        if (lower in setOf("valor", "cartão", "cartao", "crédito", "credito", "débito", "debito", "pix", "sua conta", "seu cartão")) {
            return null
        }
        return candidate.take(160)
    }

    internal fun buildDeterministicClientId(
        packageName: String,
        title: String,
        text: String,
        timestampEpochMs: Long,
    ): String {
        // Bucket by 5-second window so Android re-posting the same notification does not duplicate
        val bucket = timestampEpochMs / 5_000L
        val seed = "${packageName.trim().lowercase()}|$bucket|${title.trim().lowercase()}|${text.trim().lowercase()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        val hex = digest.take(16).joinToString("") { "%02x".format(it) }
        return "and_$hex"
    }
}
