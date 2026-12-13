package com.openmonetis.core.designsystem.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.openmonetis.core.designsystem.theme.OpenMonetisColors

/**
 * High-contrast surface palette for Wallet-style account and credit card passes,
 * matched directly to the predominant color of the actual OpenMonetis logo asset
 * with automatic luminance contrast for guaranteed text readability.
 */
@Immutable
data class WalletCardPalette(
    val highlightTone: Color,
    val containerColor: Color,
    val secondaryTone: Color,
    val contentColor: Color,
    val mutedContentColor: Color,
    val badgeBackground: Color,
    val borderColor: Color,
    val isLightSurface: Boolean,
)

object OpenMonetisWalletPalette {

    fun resolve(
        logo: String?,
        name: String,
        brand: String? = null,
        themeColors: OpenMonetisColors,
        fallbackIndex: Int = 0,
    ): WalletCardPalette {
        val base = matchBrandColor(logo, name, brand) ?: fallbackColor(themeColors, fallbackIndex)
        val lum = base.luminance()
        val isLight = lum > 0.38f

        // Smooth satin/matte physical card 3-stop tonal lighting (subtle top-left studio light -> brand core -> deep corner)
        val highlightTone = when {
            lum < 0.06f -> blend(base, Color.White, 0.10f)
            isLight -> blend(base, Color.White, 0.14f)
            else -> blend(base, Color.White, 0.08f)
        }
        val secondaryTone = when {
            lum < 0.06f -> blend(base, Color.Black, 0.28f)
            isLight -> blend(base, Color.Black, 0.13f)
            else -> blend(base, Color.Black, 0.24f)
        }

        val contentColor = if (isLight) Color(0xFF181614) else Color(0xFFFFFFFF)
        val mutedContentColor = if (isLight) {
            Color(0xFF181614).copy(alpha = 0.72f)
        } else {
            Color(0xFFFFFFFF).copy(alpha = 0.78f)
        }
        val badgeBackground = if (isLight) {
            Color.Black.copy(alpha = 0.10f)
        } else {
            Color.White.copy(alpha = 0.16f)
        }
        val borderColor = if (isLight) {
            Color.Black.copy(alpha = 0.10f)
        } else {
            Color.White.copy(alpha = 0.18f)
        }

        return WalletCardPalette(
            highlightTone = highlightTone,
            containerColor = base,
            secondaryTone = secondaryTone,
            contentColor = contentColor,
            mutedContentColor = mutedContentColor,
            badgeBackground = badgeBackground,
            borderColor = borderColor,
            isLightSurface = isLight,
        )
    }

    internal fun matchBrandColor(logo: String?, name: String, brand: String? = null): Color? {
        val logoKey = logo
            ?.substringAfterLast('/')
            ?.substringBeforeLast('.')
            ?.trim()
            ?.lowercase()
            .orEmpty()

        // 1. Exact 1-to-1 match against the pixel-sampled OpenMonetis logo catalog
        if (logoKey.isNotEmpty()) {
            EXACT_LOGO_COLORS[logoKey]?.let { return it }
        }

        // 2. Fallback heuristic by card/account name and network when no logo asset is set
        val haystack = "$logoKey ${name.lowercase()} ${brand.orEmpty().lowercase()}"
        return when {
            "ultravioleta" in haystack -> EXACT_LOGO_COLORS["nubank-ultravioleta"]
            "nu-invest" in haystack || "nuinvest" in haystack -> EXACT_LOGO_COLORS["nu-invest"]
            "nubank" in haystack || "nuconta" in haystack -> EXACT_LOGO_COLORS["nubank"]
            "personnalite" in haystack || "personnalité" in haystack -> EXACT_LOGO_COLORS["itaupersonnalite"]
            "uniclass" in haystack -> EXACT_LOGO_COLORS["itau-uniclass"]
            "iti" in haystack -> EXACT_LOGO_COLORS["iti"]
            "ion" in haystack -> EXACT_LOGO_COLORS["ion"]
            "itau" in haystack || "itaú" in haystack -> EXACT_LOGO_COLORS["itau"]
            "bradesco-prime" in haystack || "bradesco prime" in haystack -> EXACT_LOGO_COLORS["bradesco-prime"]
            "bradesco" in haystack -> EXACT_LOGO_COLORS["bradesco"]
            "banco do brasil" in haystack || name.equals("BB", ignoreCase = true) -> EXACT_LOGO_COLORS["bb"]
            "santander-private" in haystack || "santander private" in haystack -> EXACT_LOGO_COLORS["santander-private"]
            "santander" in haystack -> EXACT_LOGO_COLORS["santander"]
            "interpj" in haystack -> EXACT_LOGO_COLORS["interpj"]
            "intermedium" in haystack || "banco inter" in haystack || name.equals("Inter", ignoreCase = true) ->
                EXACT_LOGO_COLORS["intermedium"]
            "caixa" in haystack -> EXACT_LOGO_COLORS["caixa"]
            "c6bank" in haystack || "c6 bank" in haystack || name.equals("C6", ignoreCase = true) ->
                EXACT_LOGO_COLORS["c6bank"]
            "btg" in haystack -> EXACT_LOGO_COLORS["btg.empresas"]
            name.equals("XP", ignoreCase = true) || " xp" in haystack || "xp " in haystack -> EXACT_LOGO_COLORS["xp"]
            "rico" in haystack -> EXACT_LOGO_COLORS["rico"]
            "vuon" in haystack -> EXACT_LOGO_COLORS["vuon"]
            "mercadopagocartao" in haystack -> EXACT_LOGO_COLORS["mercadopagocartao"]
            "mercadopago" in haystack || "mercado pago" in haystack -> EXACT_LOGO_COLORS["mercadopago"]
            "mercadolivre" in haystack || "mercado livre" in haystack -> EXACT_LOGO_COLORS["mercadolivre"]
            "picpay" in haystack -> EXACT_LOGO_COLORS["picpay"]
            "pagbank" in haystack -> EXACT_LOGO_COLORS["pagbank"]
            "pagseguro" in haystack -> EXACT_LOGO_COLORS["pagseguro"]
            "neon" in haystack -> EXACT_LOGO_COLORS["neon"]
            "next" in haystack -> EXACT_LOGO_COLORS["next"]
            "digio" in haystack -> EXACT_LOGO_COLORS["digio"]
            "original" in haystack -> EXACT_LOGO_COLORS["original"]
            "banco pan" in haystack -> EXACT_LOGO_COLORS["pan"]
            "safra" in haystack -> EXACT_LOGO_COLORS["safra"]
            "stone" in haystack -> EXACT_LOGO_COLORS["stone"]
            "wise" in haystack -> EXACT_LOGO_COLORS["wise"]
            "nomad" in haystack -> EXACT_LOGO_COLORS["nomad"]
            "revolut" in haystack -> EXACT_LOGO_COLORS["revolut"]
            "n26" in haystack -> EXACT_LOGO_COLORS["n26"]
            "99pay" in haystack -> EXACT_LOGO_COLORS["99pay"]
            "recargapay" in haystack -> EXACT_LOGO_COLORS["recargapay"]
            "infinitepay" in haystack -> EXACT_LOGO_COLORS["infinitepay"]
            "meliuz" in haystack -> EXACT_LOGO_COLORS["meliuz"]
            "magalu" in haystack -> EXACT_LOGO_COLORS["magalu-pay"]
            "shopee" in haystack -> EXACT_LOGO_COLORS["shopee"]
            "ifood" in haystack -> EXACT_LOGO_COLORS["ifood-conta-digital"]
            "rappi" in haystack -> EXACT_LOGO_COLORS["rappi-bank"]
            "paypal" in haystack -> EXACT_LOGO_COLORS["paypal"]
            "samsung" in haystack -> EXACT_LOGO_COLORS["samsung"]
            "portoseguro" in haystack || "porto seguro" in haystack || "porto bank" in haystack ->
                EXACT_LOGO_COLORS["portoseguro"]
            "sicredi" in haystack -> EXACT_LOGO_COLORS["sicredi"]
            "sicoob" in haystack -> EXACT_LOGO_COLORS["sicoob"]
            "unicred" in haystack -> EXACT_LOGO_COLORS["unicred"]
            "ailos" in haystack -> EXACT_LOGO_COLORS["cooperativa-ailos"]
            "viacredi" in haystack -> EXACT_LOGO_COLORS["viacredi"]
            "cresol" in haystack -> EXACT_LOGO_COLORS["cooperativa-cresol"]
            "banrisul" in haystack -> EXACT_LOGO_COLORS["banrisul"]
            "brb" in haystack -> EXACT_LOGO_COLORS["brb"]
            "bmg" in haystack -> EXACT_LOGO_COLORS["bmg"]
            "banco bv" in haystack || "votorantim" in haystack -> EXACT_LOGO_COLORS["bv"]
            "agibank" in haystack -> EXACT_LOGO_COLORS["agibank"]
            "sofisa" in haystack -> EXACT_LOGO_COLORS["sofisadireto"]
            "bs2" in haystack -> EXACT_LOGO_COLORS["bs2"]
            "citibank" in haystack || "citi" in haystack -> EXACT_LOGO_COLORS["citibank"]
            "hsbc" in haystack -> EXACT_LOGO_COLORS["hsbc"]
            "alelo" in haystack -> EXACT_LOGO_COLORS["alelo"]
            "vale refeição" in haystack || "vr " in haystack -> EXACT_LOGO_COLORS["vr"]
            "sodexo" in haystack -> EXACT_LOGO_COLORS["sodexo"]
            "pluxee" in haystack || "pluxxe" in haystack -> EXACT_LOGO_COLORS["pluxxe"]
            "caju" in haystack -> EXACT_LOGO_COLORS["caju"]
            "flash" in haystack -> EXACT_LOGO_COLORS["flash"]
            "dinheiro" in haystack || "carteira" in haystack -> EXACT_LOGO_COLORS["dinheiro"]
            "tesouro" in haystack -> EXACT_LOGO_COLORS["tesourodireto"]
            "binance" in haystack -> EXACT_LOGO_COLORS["binance"]
            "black" in haystack -> EXACT_LOGO_COLORS["master-black"]
            "amex" in haystack -> EXACT_LOGO_COLORS["amex"]
            "elo" in haystack -> EXACT_LOGO_COLORS["elo"]
            "hipercard" in haystack -> EXACT_LOGO_COLORS["hipercard"]
            "visa" in haystack -> EXACT_LOGO_COLORS["visa"]
            "mastercard" in haystack -> EXACT_LOGO_COLORS["mastercard"]
            else -> null
        }
    }

    private fun fallbackColor(themeColors: OpenMonetisColors, index: Int): Color {
        val palette = listOf(
            Color(0xFF2E2620),
            Color(0xFF1E3A5F),
            Color(0xFF1B4D3E),
            Color(0xFF4A2C1D),
            themeColors.brandStrong,
        )
        return palette[index.mod(palette.size)]
    }

    private fun blend(from: Color, to: Color, fraction: Float): Color {
        val f = fraction.coerceIn(0f, 1f)
        return Color(
            red = from.red + (to.red - from.red) * f,
            green = from.green + (to.green - from.green) * f,
            blue = from.blue + (to.blue - from.blue) * f,
            alpha = from.alpha + (to.alpha - from.alpha) * f,
        )
    }

    /**
     * Predominant brand colors sampled directly from all 140 official OpenMonetis logo assets (/logos/<key>.png).
     */
    private val EXACT_LOGO_COLORS: Map<String, Color> = mapOf(
        "99pay" to Color(0xFFFFDC00),
        "abnamro" to Color(0xFF008B80),
        "agbank" to Color(0xFF019982),
        "agibank" to Color(0xFF85BE4F),
        "agora" to Color(0xFF01464D),
        "alelo" to Color(0xFF01A37F),
        "amex" to Color(0xFF00A8E4),
        "azul" to Color(0xFF0666C6),
        "b3" to Color(0xFF023677),
        "bancopatagonia" to Color(0xFF004A85),
        "banrisul" to Color(0xFF000050),
        "bb" to Color(0xFFF9E900),
        "bemol" to Color(0xFFFF4539),
        "binance" to Color(0xFFFEC531),
        "bmg" to Color(0xFFFF6301),
        "bradesco-prime" to Color(0xFF15161A),
        "bradesco" to Color(0xFFD20D2A),
        "brb" to Color(0xFF01ACF3),
        "bs2" to Color(0xFF3333CC),
        "btg.empresas" to Color(0xFF384355),
        "bv" to Color(0xFF6275CA),
        "c-a" to Color(0xFF1E2B37),
        "c6bank" to Color(0xFF1F1F1F),
        "caixa" to Color(0xFF1C6EAA),
        "caju" to Color(0xFFEE2637),
        "carrefour" to Color(0xFF1852CC),
        "cetelem" to Color(0xFF2D9040),
        "citibank" to Color(0xFF006EBA),
        "coinbase" to Color(0xFF0052FF),
        "contasimples" to Color(0xFF01AC3A),
        "cooperativa-ailos" to Color(0xFFF8A402),
        "cooperativa-cresol" to Color(0xFFEF8023),
        "coopercard" to Color(0xFF168331),
        "credicard-on" to Color(0xFF000B59),
        "credicard-zero" to Color(0xFF000B59),
        "credicard" to Color(0xFF1D4D5A),
        "creditas" to Color(0xFF8EDB00),
        "credito.agricola" to Color(0xFF00A661),
        "creditoemiliano" to Color(0xFF005940),
        "crefisa" to Color(0xFF00BCE6),
        "cruzeirodosul" to Color(0xFF60BBE7),
        "crypto-com" to Color(0xFF062865),
        "digio" to Color(0xFF012861),
        "digiplus" to Color(0xFF0F00A5),
        "diners" to Color(0xFF0379C2),
        "dinheiro" to Color(0xFF3AB3A3),
        "dotz" to Color(0xFFFF4F0D),
        "easynvest" to Color(0xFFFFBB01),
        "elo" to Color(0xFF15161A),
        "eqi" to Color(0xFFEE8E54),
        "flash" to Color(0xFFFF6963),
        "foxbit" to Color(0xFFFF6F01),
        "genial" to Color(0xFF29388F),
        "grao" to Color(0xFF33E5B0),
        "havan" to Color(0xFF003676),
        "hipercard" to Color(0xFFB61512),
        "hotmart" to Color(0xFFEF4E22),
        "hsbc" to Color(0xFFED200B),
        "ifood-conta-digital" to Color(0xFFED000F),
        "infinitepay" to Color(0xFFD2D2D2),
        "intermedium" to Color(0xFFFF7A00),
        "interpj" to Color(0xFF194A69),
        "iob-beneficio" to Color(0xFFFF1557),
        "ion" to Color(0xFF354C51),
        "itau-uniclass" to Color(0xFF204254),
        "itau" to Color(0xFFEC7000),
        "itaupersonnalite" to Color(0xFF000E3D),
        "iti" to Color(0xFFF05C59),
        "latam.pass" to Color(0xFF1A0088),
        "lojasamericanas" to Color(0xFFE72216),
        "magalu-pay" to Color(0xFF0172F3),
        "marisa" to Color(0xFFE30487),
        "master-black" to Color(0xFF2B2B2B),
        "mastercard" to Color(0xFFFB9F02),
        "meliuz" to Color(0xFFFF3859),
        "mercadobitcoin" to Color(0xFFEB8F14),
        "mercadolivre" to Color(0xFFF6DF01),
        "mercadopago" to Color(0xFF01A2E8),
        "mercadopagocartao" to Color(0xFF242C37),
        "midway" to Color(0xFF50EBE6),
        "modalmais" to Color(0xFF1C2136),
        "n26" to Color(0xFF15161A),
        "neon" to Color(0xFF00AEDA),
        "next" to Color(0xFF00FF4A),
        "nomad" to Color(0xFFFFD400),
        "nu-invest" to Color(0xFF52087D),
        "nubank-ultravioleta" to Color(0xFF2A0B4E),
        "nubank.pj" to Color(0xFF820AD1),
        "nubank" to Color(0xFF820AD1),
        "nubank_chroma" to Color(0xFFC9BEB0),
        "nuconta" to Color(0xFF820AD1),
        "original" to Color(0xFF18AD47),
        "pag" to Color(0xFF3E5263),
        "pagar-me" to Color(0xFF15161A),
        "pagbank" to Color(0xFF42AA36),
        "pagseguro" to Color(0xFF51AF3E),
        "pan" to Color(0xFF414141),
        "pao-acucar" to Color(0xFF1E5433),
        "paypal" to Color(0xFF004FA0),
        "petrobras" to Color(0xFF018A4E),
        "picpay" to Color(0xFF21C15D),
        "pix" to Color(0xFF01BDAE),
        "pluxxe" to Color(0xFF00EB5E),
        "portoseguro" to Color(0xFF00B0E2),
        "rappi-bank" to Color(0xFFFF7864),
        "recargapay" to Color(0xFF344A50),
        "renner" to Color(0xFFFF121A),
        "revolut" to Color(0xFF017EC9),
        "riachuelo" to Color(0xFF1D1C1A),
        "rico" to Color(0xFF010043),
        "safra" to Color(0xFF000035),
        "samsung" to Color(0xFF1428A0),
        "santander-private" to Color(0xFF1E252E),
        "santander" to Color(0xFFFF0A00),
        "sem-parar" to Color(0xFF474745),
        "serasa-consumidor" to Color(0xFF3868AA),
        "shopee" to Color(0xFFFF5520),
        "shoptime" to Color(0xFF791FD1),
        "sicoob" to Color(0xFFC8D501),
        "sicredi" to Color(0xFF59C804),
        "sodexo" to Color(0xFF374B8A),
        "sofisadireto" to Color(0xFF008C69),
        "stone" to Color(0xFF02AC40),
        "tesourodireto" to Color(0xFFFABE00),
        "tesouronacional" to Color(0xFFF6D335),
        "ton" to Color(0xFF00B600),
        "toroinvestimentos" to Color(0xFF081828),
        "trigg" to Color(0xFF3CA992),
        "tudoazul" to Color(0xFF011841),
        "uber.drive" to Color(0xFF15161A),
        "unicred" to Color(0xFF065743),
        "unimed.seguros" to Color(0xFF0F2B52),
        "up.brasil" to Color(0xFFFF9400),
        "viacredi" to Color(0xFFF6A202),
        "visa" to Color(0xFF1C3895),
        "votorantim" to Color(0xFF5C73B8),
        "vr" to Color(0xFF019D12),
        "vuon" to Color(0xFF4527A3),
        "wise" to Color(0xFF87EB5C),
        "xp" to Color(0xFF121212),
    )
}
