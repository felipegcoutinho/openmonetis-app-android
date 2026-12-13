package com.openmonetis.core.designsystem

import androidx.compose.ui.graphics.Color
import com.openmonetis.core.designsystem.components.OpenMonetisWalletPalette
import com.openmonetis.core.designsystem.theme.OpenMonetisLightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletBrandPaletteTest {

    @Test
    fun `resolves exact sampled brand colors for specific logo assets`() {
        val mpCard = OpenMonetisWalletPalette.resolve(
            logo = "/logos/mercadopagocartao.png",
            name = "Mercado Pago",
            brand = "visa",
            themeColors = OpenMonetisLightColors,
        )
        assertEquals(Color(0xFF242C37), mpCard.containerColor)
        assertFalse(mpCard.isLightSurface)

        val vuon = OpenMonetisWalletPalette.resolve(
            logo = "/logos/vuon.png",
            name = "Vuon",
            brand = "other",
            themeColors = OpenMonetisLightColors,
        )
        assertEquals(Color(0xFF4527A3), vuon.containerColor)
        assertFalse(vuon.isLightSurface)

        val chroma = OpenMonetisWalletPalette.resolve(
            logo = "/logos/nubank_chroma.png",
            name = "Nuconta",
            themeColors = OpenMonetisLightColors,
        )
        assertEquals(Color(0xFFC9BEB0), chroma.containerColor)
        assertTrue(chroma.isLightSurface)

        val nuInvest = OpenMonetisWalletPalette.resolve(
            logo = "/logos/nu-invest.png",
            name = "NuInvest",
            themeColors = OpenMonetisLightColors,
        )
        assertEquals(Color(0xFF52087D), nuInvest.containerColor)
        assertFalse(nuInvest.isLightSurface)
    }
}
