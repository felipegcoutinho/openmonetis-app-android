package com.openmonetis.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChangelogParserTest {
    @Test
    fun parsesDatedReleasesIgnoresUnreleasedAndJoinsWrappedLines() {
        val markdown = """
            # Changelog

            ## [Unreleased]

            ### Adicionado

            - Algo ainda não publicado.

            ## [1.1.0] - 2026-12-20

            Resumo da versão 1.1.0
            que continua na segunda linha.

            ### Adicionado

            - Cartões: novo resumo mensal de fatura
              com previsão de fechamento (#12, @autor).

            ### Corrigido

            - Caixa de entrada: duplicação ao sincronizar offline.

            ### Notas de atualização

            - Banco: migração local automática do cache Room.

            ## [1.0.0] - 2026-12-13

            Primeira versão estável.

            ### Adicionado

            - Visão geral: saldo consolidado.

            [1.1.0]: https://github.com/felipegcoutinho/openmonetis-app-android/releases/tag/v1.1.0
        """.trimIndent()

        val releases = AppChangelogParser.parse(markdown)

        assertEquals(2, releases.size)

        val latest = releases[0]
        assertEquals("1.1.0", latest.version)
        assertEquals("2026-12-20", latest.date)
        assertEquals("Resumo da versão 1.1.0 que continua na segunda linha.", latest.summary)
        assertEquals(2, latest.sections.size)
        assertEquals("Adicionado", latest.sections[0].title)
        assertEquals(
            listOf("Cartões: novo resumo mensal de fatura com previsão de fechamento (#12, @autor)."),
            latest.sections[0].items,
        )
        assertEquals("Corrigido", latest.sections[1].title)
        assertEquals(
            listOf("Caixa de entrada: duplicação ao sincronizar offline."),
            latest.sections[1].items,
        )
        assertEquals(
            listOf("Banco: migração local automática do cache Room."),
            latest.upgradeNotes,
        )

        val initial = releases[1]
        assertEquals("1.0.0", initial.version)
        assertEquals("Primeira versão estável.", initial.summary)
        assertEquals(1, initial.sections.size)
        assertEquals(emptyList(), initial.upgradeNotes)
    }

    @Test
    fun handlesReleaseWithoutSummary() {
        val markdown = """
            ## [1.0.1] - 2026-12-15

            ### Corrigido

            - Ajustes: exibição da versão instalada.
        """.trimIndent()

        val releases = AppChangelogParser.parse(markdown)
        assertEquals(1, releases.size)
        assertNull(releases[0].summary)
        assertEquals(listOf("Ajustes: exibição da versão instalada."), releases[0].sections[0].items)
    }

    @Test
    fun formatsIsoDateToPtBr() {
        assertEquals("13/12/2026", AppChangelogParser.formatDatePtBr("2026-12-13"))
        assertEquals("desconhecida", AppChangelogParser.formatDatePtBr("desconhecida"))
    }
}
