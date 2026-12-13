package com.openmonetis.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BankNotificationParserTest {

    @Test
    fun `parses Nubank credit purchase with amount and merchant`() {
        val parsed = BankNotificationParser.parse(
            packageName = "com.nu.production",
            title = "Compra aprovada",
            text = "Compra de R$ 45,90 aprovada em Padaria Central para o cartão final 1234.",
            timestampEpochMs = 1_700_000_000_000L,
        )
        assertNotNull(parsed)
        assertEquals(45.90, parsed!!.parsedAmount!!, 0.001)
        assertEquals("Padaria Central", parsed.parsedName)
        assert(parsed.clientId.startsWith("and_"))
    }

    @Test
    fun `parses PIX transfer with thousand separator and recipient`() {
        val parsed = BankNotificationParser.parse(
            packageName = "com.itau",
            title = "Pix enviado",
            text = "Você enviou um Pix de R$ 1.250,00 para Maria Souza.",
            timestampEpochMs = 1_700_000_000_000L,
        )
        assertNotNull(parsed)
        assertEquals(1250.00, parsed!!.parsedAmount!!, 0.001)
        assertEquals("Maria Souza", parsed.parsedName)
    }

    @Test
    fun `ignores OTP security codes and promotional notifications`() {
        val otp = BankNotificationParser.parse(
            packageName = "com.nu.production",
            title = "Código de verificação",
            text = "Seu código de verificação é 849201. Não compartilhe com ninguém.",
            timestampEpochMs = 1_700_000_000_000L,
        )
        assertNull(otp)

        val promo = BankNotificationParser.parse(
            packageName = "br.com.intermedium",
            title = "Oferta imperdível",
            text = "Convide seus amigos e ganhe R$ 20,00 de bônus!",
            timestampEpochMs = 1_700_000_000_000L,
        )
        assertNull(promo)
    }

    @Test
    fun `produces deterministic clientId within same 5-second window`() {
        val first = BankNotificationParser.parse(
            packageName = "com.nu.production",
            title = "Compra aprovada",
            text = "Compra de R$ 19,90 aprovada em Cafe Express",
            timestampEpochMs = 1_700_000_001_000L,
        )!!
        val second = BankNotificationParser.parse(
            packageName = "com.nu.production",
            title = "Compra aprovada",
            text = "Compra de R$ 19,90 aprovada em Cafe Express",
            timestampEpochMs = 1_700_000_003_500L,
        )!!
        assertEquals(first.clientId, second.clientId)
    }
}
