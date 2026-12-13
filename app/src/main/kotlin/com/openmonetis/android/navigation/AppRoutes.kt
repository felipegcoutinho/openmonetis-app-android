package com.openmonetis.android.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object ConnectInstance : AppRoute

    @Serializable
    data class SignIn(val sessionExpired: Boolean = false) : AppRoute

    @Serializable
    data class QrPairing(val deepLinkUri: String? = null) : AppRoute

    @Serializable
    data object ConnectionHome : AppRoute

    @Serializable
    data object CompanionSettings : AppRoute

    @Serializable
    data object Notes : AppRoute

    @Serializable
    data object People : AppRoute

    @Serializable
    data object Categories : AppRoute

    @Serializable
    data object Tags : AppRoute

    @Serializable
    data object Attachments : AppRoute

    @Serializable
    data object Settings : AppRoute
}
