# Fase 0 — Conexão com o Servidor Self-Hosted e Autenticação Mobile

Esta fase estabelece a fundação segura de comunicação entre o **OpenMonetis Android** e uma instância self-hosted do **OpenMonetis V2** (`../openmonetis-v2`). Nenhuma tela financeira de negócio depende de gambiarras se esta camada nascer sólida.

---

## 1. Objetivos da Fase 0

1. Permitir que o app conecte a **qualquer instância self-hosted** do OpenMonetis (URL HTTPS), validando saúde e compatibilidade de versão.
2. Autenticar o usuário de forma nativa, segura e revogável — cobrindo **quem usa e-mail/senha** e **quem usa Google OAuth ou Passkey no web**.
3. Integrar o fluxo de credencial do **Companion** (captura de notificações em background) respeitando separação de privilégios e compatibilidade com o protocolo atual (`../openmonetis-v2/docs/companion-api.md`).
4. Preparar a API para escrita offline segura (`Idempotency-Key`) sem risco de duplicar lançamentos em redes móveis instáveis.

---

## 2. Topologia HTTP atual do OpenMonetis V2

Em produção (`../openmonetis-v2/compose.yml`), somente a porta do servidor web fica exposta atrás do proxy reverso HTTPS do usuário:

```text
https://<instancia-do-usuario>/api/*        -> encaminhado para API /api/* (Better Auth + Companion)
https://<instancia-do-usuario>/api-proxy/*  -> encaminhado para API /*     (endpoints financeiros + /auth-config + /openapi.json)
```

Fato verificado em `../openmonetis-v2/apps/web/src/lib/api-proxy.ts`:
- O proxy web **já preserva** os headers `Authorization` e `Idempotency-Key` (removendo apenas headers hop-by-hop e `x-forwarded-*`).
- Portanto, o app Android consegue falar com a instância usando a **mesma URL pública HTTPS** que o usuário já usa no navegador e no Companion — **zero mudança de Nginx/Caddy/Traefik/Docker para quem faz self-hosting**.

### Decisão fechada — Prefixo público `/api/v1/*`
- Os endpoints financeiros consumidos pelo app Android (e futuros clientes externos/SDK) usam **`/api/v1/*`** (`apps/web/src/routes/api.v1.$.ts`), que encaminha para `API /*` removendo `/api/v1`.
- O cliente Web mantém `/api-proxy/*` sem alterações, e o Companion/Better Auth continuam sob `/api/*`.
- **Zero impacto para self-hosting:** `/api/v1/*` entra pela mesma porta pública HTTPS do `web`, sem qualquer alteração em Docker Compose ou proxy reverso.

---

## 3. Fluxo de Conexão com a Instância (Onboarding)

Antes de pedir credenciais, o app valida a instância:

1. **Entrada da URL (ou leitura de QR Code de pareamento):**
   - Normalizar entrada (remover espaços e `/` final; assumir `https://` se omitido).
   - Em builds de release, exigir `https://` (`network_security_config.xml`). Em debug, permitir `http://10.0.2.2` / `localhost` / rede local.
2. **Descoberta de saúde e versão:** `GET /api/health`
   - Verifica `status === "ok"` e `name === "OpenMonetis"`.
   - Compara `version` com `MIN_SUPPORTED_SERVER_VERSION` do app.
   - Se o servidor for mais antigo, exibe aviso claro orientando a atualizar a instância Docker.
3. **Descoberta de capacidades de auth:** `GET /api/v1/auth-config`
   - Informa capacidades públicas de autenticação da instância.

### Instâncias atrás do Cloudflare Access (Zero Trust)

- Opcionalmente, o usuário informa um **Service Token** (`Client ID` + `Client Secret`) na tela de conexão ou em *Ajustes → Cloudflare Access*.
- As credenciais ficam criptografadas no Android Keystore (Tink), vinculadas ao host da instância, e os headers `CF-Access-Client-Id` / `CF-Access-Client-Secret` são enviados **somente** para esse host (API e imagens via Coil) — nunca para URLs de upload de anexos (S3/R2) ou redirecionamentos.
- Os headers são omitidos dos logs de debug. Um bloqueio do Access (redirecionamento para `*.cloudflareaccess.com` ou página HTML de negação) vira o erro `CloudflareAccessBlocked`, com mensagem orientando a configurar o token.
- O logout que preserva a URL da instância mantém o token; desconectar a instância o apaga.

---

## 4. Arquitetura de Autenticação Mobile

### O gap atual na API (`openmonetis-v2`)
- `requireAuth` (`apps/api/src/middlewares/auth.ts`) chama `auth.api.getSession({ headers })` do Better Auth (`^1.7.25`), que hoje aceita **apenas cookies de sessão**.
- `device-token` (`opm_...`) só autoriza `/api/auth/device/verify`, `/api/inbox` e `/api/inbox/batch`.
- O pacote `better-auth` já instalado no `openmonetis-v2` inclui nativamente o plugin **`bearer()`** (`better-auth/plugins`).

### Solução proposta em 2 caminhos complementares

#### Caminho A — E-mail e senha (direto no app)
1. Ativar o plugin `bearer()` em `apps/api/src/auth.ts`.
2. O app faz `POST /api/auth/sign-in/email` enviando `email`, `password` e um `User-Agent` descritivo (ex.: `OpenMonetisAndroid/0.1.0 (Pixel 8; Android 15)`).
3. O Better Auth cria uma sessão normal na tabela `session` e retorna o token de sessão (header `set-auth-token` / corpo JSON).
4. O app armazena o token criptografado no **Android Keystore** e envia `Authorization: Bearer <session-token>` em todas as chamadas autenticadas.
5. `requireAuth` passa a autenticar nativamente sem alterar nenhuma rota de negócio!

#### Caminho B — Pareamento por QR Code (essencial para usuários de Google OAuth / Passkey!)
Muitos usuários do OpenMonetis entram na web apenas com **Google OAuth** ou **Passkey** (sem senha cadastrada). O pareamento por QR resolve isso sem exigir configuração complexa de OAuth/AssetLinks em self-hosted:

1. No cliente Web (sessão autenticada, em *Ajustes → Integrações / Aplicativo Android*), o usuário clica em **"Conectar celular"** e informa um nome para o aparelho (ex.: *"Pixel 8"*).
2. A API gera um **código de pareamento efêmero e de uso único**:
   - Alta entropia (256 bits), validade curta (**3 a 5 minutos**), salvo no banco apenas como digest HMAC-SHA-256 (mesmo padrão seguro de `device-tokens`).
   - O web renderiza localmente um QR Code com payload versionado:
     ```text
     openmonetis://mobile/pair?v=1&server=https%3A%2F%2Ffinancas.exemplo.com&code=opmp_<codigo>
     ```
     *(nunca enviado a serviço externo de QR, nunca logado).*
3. No app Android, o usuário toca em **"Escanear QR Code"** (CameraX + ZXing):
   - O app valida `scheme`, `host`, `path`, `v=1` e `https://` do `server`.
   - Envia `POST /api/auth/mobile/pair/exchange` com `{ code, deviceName }`.
   - A API valida o digest, marca o código como consumido atomicamente (uso único), cria uma **sessão Better Auth** real para aquele usuário e retorna `{ sessionToken, expiresAt, user }` — além de, opcionalmente, permitir provisionar o `device-token` (`opm_...`) para a captura em background do Companion no mesmo fluxo (ou sob demanda quando o usuário ativar o Companion no app).
4. O usuário pode ver e **revogar sessões/dispositivos** no web a qualquer momento; no app, `POST /api/auth/sign-out` revoga a sessão atual e limpa o Keystore + cache Room.

### Separação de privilégios com o Companion acoplado
- **UI interativa:** usa `Bearer <session-token>` (protegido por `BiometricPrompt` ao abrir o app).
- **Serviço de captura em background (`NotificationListenerService` + `WorkManager`):** usa `Bearer <opm_device_token>` dedicado apenas ao `/api/inbox` e `/api/inbox/batch`.
- Se o app ainda não tiver um `opm_...` configurado, quando o usuário ativar "Captura de notificações" nos Ajustes do app, o próprio app (já autenticado com sua sessão Bearer!) pode chamar `POST /api-proxy/device-tokens` para gerar o token daquele aparelho automaticamente — **sem precisar copiar/colar token manualmente!**

---

## 5. Pré-requisito de Offline Seguro na API (`Idempotency-Key`)

Para que a fila offline de lançamentos manuais (`WorkManager`) nunca crie lançamentos duplicados em quedas de 4G/5G:
- Suportar o header opcional `Idempotency-Key` (UUID v4) em:
  - `POST /transactions`
  - `POST /inbox/{id}/confirm`
- Escopo da chave: `(userId, endpoint, idempotencyKey)` com validação de hash do payload (mesma chave + mesmo payload retorna o recurso criado originalmente; mesma chave + payload diferente retorna `409`).
- Retenção enxuta (ex.: 24–72h com limpeza oportunista/agendada).

---

## 6. Ciclo de Vida de Sessão e Erros no Android

- **401 Unauthorized em qualquer rota:**
  - Diferenciar *sessão expirada/revogada* (redireciona para tela de reautenticação preservando a URL da instância e itens pendentes no Outbox!) de *erro de rede/offline* (mantém dados em cache e não desloga o usuário!).
- **Segurança local:**
  - `BiometricPrompt` configurável (exigir ao abrir ou após X minutos em background), com fallback para PIN/padrão do dispositivo (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`).
  - Ao fazer logout explícito: revogar sessão na API (best-effort), opcionalmente revogar o `device-token` do Companion, apagar chaves do Keystore, limpar banco Room e arquivos temporários de anexos.

---

## 7. Checklist de Execução da Fase 0

### Lado Backend (`../openmonetis-v2`)
- [x] Decidir e expor prefixo público `/api/v1/*` (`apps/web/src/routes/api.v1.$.ts`).
- [x] Habilitar plugin `bearer({ requireSignature: true })` do Better Auth em `apps/api/src/auth.ts`, preservando `HttpOnly` no navegador (strip de `set-auth-token` em requisições de browser).
- [x] Atualizar `/openapi.json` documentando o security scheme `sessionBearer` e o servidor `/api/v1`.
- [x] Implementar fluxo de pareamento por QR Code (tabela `mobile_pairing_codes`, endpoints `/mobile-pairing` e `/api/auth/mobile/pair/exchange`, listagem/revogação de sessões e UI Web em *Ajustes → Integrações*).
- [x] Implementar suporte a `Idempotency-Key` em `POST /transactions` e `POST /inbox/{id}/confirm` (tabela `idempotency_keys`, migration `0044_mobile_auth_and_idempotency`).
- [x] Documentar o protocolo mobile em `../openmonetis-v2/docs/mobile-auth.md` e registrar em `CHANGELOG.md` (`Unreleased`).

### Lado Android (`openmonetis-app-android`)
- [x] Criar scaffold Gradle modular (Kotlin, Jetpack Compose, Material 3, Haze, Ktor, `kotlinx.serialization`, Room, CameraX + ZXing, Tink Keystore, BiometricPrompt, Koin).
- [x] Implementar `OpenMonetisTheme` (light + dark oficial, Geist + Geist Mono tabular, tokens de cor/forma/movimento/transparência).
- [x] Implementar módulo `:core:network` (Ktor client com base URL dinâmica por instância, `Authorization: Bearer`, `Idempotency-Key`, leitura de `set-auth-token`, tratamento tipado de `{ data, error }`).
- [x] Implementar telas da Fase 0:
  1. **Conectar à instância** (URL HTTPS + teste `/api/health` + checagem de versão + botão "Escanear QR Code").
  2. **Login** (e-mail/senha + pareamento QR Code) + **Bloqueio biométrico**.
  3. **Shell autenticado inicial** (exibindo usuário/instância conectada, status da conexão, alternância de tema/biometria e botão de sair) para validar de ponta a ponta contra o `openmonetis-v2` local!
