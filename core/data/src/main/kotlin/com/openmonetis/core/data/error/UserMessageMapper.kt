package com.openmonetis.core.data.error

import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.PairingQrError
import com.openmonetis.core.model.UrlValidationError

object UserMessageMapper {

    fun mapUrlValidationError(error: UrlValidationError): String = when (error) {
        UrlValidationError.EMPTY -> "Informe o endereço da sua instância OpenMonetis."
        UrlValidationError.INVALID_FORMAT -> "Endereço inválido. Use algo como financas.exemplo.com."
        UrlValidationError.HTTPS_REQUIRED -> "Conexões em produção exigem HTTPS para proteger seus dados."
        UrlValidationError.CLEARTEXT_HOST_NOT_ALLOWED ->
            "HTTP sem criptografia só é permitido em endereços locais durante o desenvolvimento."
    }

    fun mapPairingQrError(error: PairingQrError): String = when (error) {
        PairingQrError.UNRECOGNIZED_QR ->
            "Este QR Code não é um código de pareamento do OpenMonetis."
        PairingQrError.UNSUPPORTED_VERSION ->
            "Este QR Code usa uma versão incompatível. Atualize o aplicativo ou o servidor."
        PairingQrError.MISSING_OR_INVALID_CODE ->
            "Código de pareamento inválido. Gere um novo QR Code nos Ajustes do OpenMonetis Web."
        PairingQrError.HTTPS_REQUIRED ->
            "A instância informada no QR Code precisa usar HTTPS."
        PairingQrError.INVALID_SERVER_URL ->
            "Endereço da instância inválido no QR Code."
    }

    /**
     * Sign-in failures name what to do next. Pairing by QR Code works for every account and does
     * not depend on the instance accepting password sign-in from native clients, so it is the
     * fallback each message points to.
     */
    fun mapSignInError(error: AppError): String {
        val code = when (error) {
            is AppError.Unauthorized -> error.code
            is AppError.ApiFailure -> error.code
            else -> null
        }?.uppercase()
        return when {
            code == "EMAIL_NOT_VERIFIED" ->
                "Confirme seu e-mail pelo link que você recebeu e tente entrar de novo."
            error is AppError.Unauthorized && error.code?.lowercase() != "session_expired" ->
                "E-mail ou senha incorretos. Se você entra com Google ou passkey, use o QR Code."
            code == "MISSING_SIGNED_BEARER_TOKEN" ->
                "Esta instância ainda não permite entrar com senha pelo app. Entre pelo QR Code ou atualize o servidor."
            error is AppError.ApiFailure && error.statusCode == 403 ->
                "Esta instância não aceitou o login com senha pelo app. Entre pelo QR Code."
            else -> mapAppError(error)
        }
    }

    fun mapAppError(error: AppError): String = when (error) {
        AppError.NetworkUnavailable ->
            "Não foi possível conectar ao servidor. Verifique sua conexão e o endereço informado."
        AppError.TlsError ->
            "Não foi possível validar o certificado HTTPS deste servidor."
        AppError.Timeout ->
            "O servidor demorou muito para responder. Tente novamente em instantes."
        is AppError.Unauthorized -> when (error.code?.lowercase()) {
            "invalid_mobile_pairing_code" ->
                "Código de pareamento inválido ou expirado. Gere um novo QR Code no navegador."
            "session_expired" ->
                "Sua sessão expirou ou foi revogada. Entre novamente para continuar."
            else ->
                "E-mail ou senha inválidos. Confira suas credenciais e tente novamente."
        }
        is AppError.RateLimited ->
            "Muitas tentativas em sequência. Aguarde um minuto antes de tentar novamente."
        is AppError.UnsupportedServerVersion ->
            "Sua instância OpenMonetis (${error.detectedVersion}) está desatualizada. Atualize para a versão ${error.minSupportedVersion} ou superior."
        AppError.NotOpenMonetisInstance ->
            "Este endereço não respondeu como uma instância válida do OpenMonetis."
        AppError.CloudflareAccessBlocked ->
            "Acesso bloqueado pelo Cloudflare Access. Configure ou verifique o Service Token (Client ID e Client Secret)."
        is AppError.ApiFailure -> when (error.code) {
            UrlValidationError.EMPTY.name -> mapUrlValidationError(UrlValidationError.EMPTY)
            UrlValidationError.INVALID_FORMAT.name -> mapUrlValidationError(UrlValidationError.INVALID_FORMAT)
            UrlValidationError.HTTPS_REQUIRED.name -> mapUrlValidationError(UrlValidationError.HTTPS_REQUIRED)
            UrlValidationError.CLEARTEXT_HOST_NOT_ALLOWED.name ->
                mapUrlValidationError(UrlValidationError.CLEARTEXT_HOST_NOT_ALLOWED)
            "INVOICE_ALREADY_PAID" -> "A fatura selecionada já foi paga. Escolha outra fatura."
            else -> when (error.statusCode) {
                403 -> "Esta ação não está permitida nesta instância."
                404 -> "Endpoint não encontrado. Verifique se o servidor está na versão ${com.openmonetis.core.model.MIN_SUPPORTED_SERVER_VERSION} ou superior."
                in 500..599 -> "O servidor enfrentou um erro interno. Tente novamente em instantes."
                else -> "Não foi possível concluir a solicitação. Tente novamente."
            }
        }
        is AppError.Unknown ->
            "Ocorreu um erro inesperado ao comunicar com o servidor. Tente novamente."
    }
}
