package com.openmonetis.core.model

data class AppChangelogSection(
    val title: String,
    val items: List<String>,
)

data class AppChangelogRelease(
    val version: String,
    val date: String,
    val summary: String?,
    val sections: List<AppChangelogSection>,
    val upgradeNotes: List<String>,
)

object AppChangelogParser {
    private val releaseHeadingRegex = Regex("""^## \[((?:0|[1-9]\d*)\.(?:0|[1-9]\d*)\.(?:0|[1-9]\d*))\] - (\d{4}-\d{2}-\d{2})$""")
    private val referenceLinkRegex = Regex("""^\[(?:Unreleased|\d)""")

    fun parse(markdown: String): List<AppChangelogRelease> {
        val releases = mutableListOf<AppChangelogRelease>()

        var currentVersion: String? = null
        var currentDate = ""
        val summaryLines = mutableListOf<String>()
        val sections = mutableListOf<Pair<String, MutableList<String>>>()
        var currentSectionTitle: String? = null
        var currentSectionItems: MutableList<String>? = null
        var skippingSection = false

        fun flushRelease() {
            val version = currentVersion ?: return
            val summary = summaryLines
                .joinToString(" ") { it.trim() }
                .replace(Regex("""\s+"""), " ")
                .trim()
                .takeIf { it.isNotEmpty() }

            val upgradeNotes = mutableListOf<String>()
            val regularSections = mutableListOf<AppChangelogSection>()
            for ((title, items) in sections) {
                val cleaned = items.map { it.trim() }.filter { it.isNotEmpty() }
                if (cleaned.isEmpty()) continue
                if (title.equals("Notas de atualização", ignoreCase = true)) {
                    upgradeNotes += cleaned
                } else {
                    regularSections += AppChangelogSection(title = title, items = cleaned)
                }
            }

            releases += AppChangelogRelease(
                version = version,
                date = currentDate,
                summary = summary,
                sections = regularSections,
                upgradeNotes = upgradeNotes,
            )

            currentVersion = null
            currentDate = ""
            summaryLines.clear()
            sections.clear()
            currentSectionTitle = null
            currentSectionItems = null
        }

        for (rawLine in markdown.lineSequence()) {
            val line = rawLine.trimEnd()

            if (referenceLinkRegex.containsMatchIn(line)) {
                flushRelease()
                break
            }

            if (line.startsWith("## [")) {
                flushRelease()
                val match = releaseHeadingRegex.matchEntire(line)
                if (match != null) {
                    currentVersion = match.groupValues[1]
                    currentDate = match.groupValues[2]
                    skippingSection = false
                } else {
                    // Ignores ## [Unreleased] and any non-release heading
                    skippingSection = true
                }
                continue
            }

            if (skippingSection || currentVersion == null) continue

            if (line.startsWith("### ")) {
                val title = line.removePrefix("### ").trim()
                val items = mutableListOf<String>()
                sections += title to items
                currentSectionTitle = title
                currentSectionItems = items
                continue
            }

            if (currentSectionTitle == null) {
                if (line.isNotBlank()) {
                    summaryLines += line.trim()
                }
                continue
            }

            val items = currentSectionItems ?: continue
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            if (trimmed.startsWith("- ")) {
                items += trimmed.removePrefix("- ").trim()
            } else if (items.isNotEmpty()) {
                val lastIndex = items.lastIndex
                items[lastIndex] = "${items[lastIndex]} $trimmed"
            }
        }

        flushRelease()
        return releases
    }

    fun formatDatePtBr(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        return "${parts[2]}/${parts[1]}/${parts[0]}"
    }
}
