package com.openmonetis.core.model

/**
 * Invoice of a credit card purchase in the transaction form. The app never computes it: [quoted]
 * comes from the API, and [selected] is the month the user picked by hand (null = automatic).
 */
data class InvoicePeriodChoice(
    val selected: String? = null,
    val quoted: String? = null,
    /** Invoice the entry already belongs to, when editing a card purchase. */
    val original: String? = null,
) {
    val effective: String?
        get() = selected ?: quoted

    /** New entries leave the automatic invoice out, so the API computes it when saving. */
    fun periodForCreate(): String? = selected

    /**
     * On edits the API keeps the current invoice when the field is missing, even if the card
     * changed, so the automatic invoice has to be sent too. Null means "unchanged".
     */
    fun periodForUpdate(): String? = effective?.takeIf { it != original }
}
