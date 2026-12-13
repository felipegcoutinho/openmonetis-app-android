package com.openmonetis.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstanceAndPairingModelTest {

    @Test
    fun `normalizes bare hostname to https and strips trailing slash`() {
        val result = ServerUrlNormalizer.normalize("  financas.exemplo.com/  ", allowCleartext = false)
        assertTrue(result is UrlNormalizationResult.Valid)
        val valid = result as UrlNormalizationResult.Valid
        assertEquals("https://financas.exemplo.com", valid.normalizedUrl)
        assertEquals("financas.exemplo.com", valid.host)
        assertTrue(valid.isHttps)
    }

    @Test
    fun `rejects http in release mode`() {
        val result = ServerUrlNormalizer.normalize("http://financas.exemplo.com", allowCleartext = false)
        assertEquals(UrlNormalizationResult.Invalid(UrlValidationError.HTTPS_REQUIRED), result)
    }

    @Test
    fun `allows http for emulator and local lan hosts in debug mode`() {
        val emulator = ServerUrlNormalizer.normalize("http://10.0.2.2:7002/", allowCleartext = true)
        assertTrue(emulator is UrlNormalizationResult.Valid)
        assertEquals("http://10.0.2.2:7002", (emulator as UrlNormalizationResult.Valid).normalizedUrl)

        val lan = ServerUrlNormalizer.normalize("http://192.168.1.50:7002", allowCleartext = true)
        assertTrue(lan is UrlNormalizationResult.Valid)

        val publicHttp = ServerUrlNormalizer.normalize("http://example.com", allowCleartext = true)
        assertEquals(
            UrlNormalizationResult.Invalid(UrlValidationError.CLEARTEXT_HOST_NOT_ALLOWED),
            publicHttp,
        )
    }

    @Test
    fun `compares semantic versions properly`() {
        val min = SemanticVersion.parse("0.23.0")!!
        assertTrue(SemanticVersion.parse("0.23.0")!! >= min)
        assertTrue(SemanticVersion.parse("0.23.1")!! >= min)
        assertTrue(SemanticVersion.parse("0.24.0")!! >= min)
        assertTrue(SemanticVersion.parse("1.0.0")!! >= min)
        assertFalse(SemanticVersion.parse("0.22.9")!! >= min)
        assertFalse(SemanticVersion.parse("0.23.0-beta.1")!! >= min)
    }

    @Test
    fun `parses valid pairing qr payload`() {
        val code = "opmp_" + "A".repeat(43)
        val raw = "openmonetis://mobile/pair?v=1&server=https%3A%2F%2Ffinancas.exemplo.com&code=$code"
        val result = PairingQrParser.parse(raw, allowCleartext = false)
        assertTrue(result is PairingQrParseResult.Valid)
        val payload = (result as PairingQrParseResult.Valid).payload
        assertEquals(1, payload.version)
        assertEquals("https://financas.exemplo.com", payload.serverUrl)
        assertEquals("financas.exemplo.com", payload.serverHost)
        assertEquals(code, payload.code)
    }

    @Test
    fun `rejects pairing qr with http server in release mode`() {
        val code = "opmp_" + "B".repeat(43)
        val raw = "openmonetis://mobile/pair?v=1&server=http%3A%2F%2F10.0.2.2%3A7002&code=$code"
        assertEquals(
            PairingQrParseResult.Invalid(PairingQrError.HTTPS_REQUIRED),
            PairingQrParser.parse(raw, allowCleartext = false),
        )
        assertTrue(PairingQrParser.parse(raw, allowCleartext = true) is PairingQrParseResult.Valid)
    }

    @Test
    fun `rejects unrecognized qr or invalid code prefix`() {
        assertEquals(
            PairingQrParseResult.Invalid(PairingQrError.UNRECOGNIZED_QR),
            PairingQrParser.parse("https://example.com/something", allowCleartext = true),
        )
        assertEquals(
            PairingQrParseResult.Invalid(PairingQrError.UNSUPPORTED_VERSION),
            PairingQrParser.parse(
                "openmonetis://mobile/pair?v=2&server=https%3A%2F%2Fapp.test&code=opmp_${"C".repeat(43)}",
                allowCleartext = false,
            ),
        )
        assertEquals(
            PairingQrParseResult.Invalid(PairingQrError.MISSING_OR_INVALID_CODE),
            PairingQrParser.parse(
                "openmonetis://mobile/pair?v=1&server=https%3A%2F%2Fapp.test&code=invalid_token",
                allowCleartext = false,
            ),
        )
    }
}
