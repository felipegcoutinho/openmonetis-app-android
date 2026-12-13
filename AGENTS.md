# AGENTS.md — OpenMonetis Android

Cliente Android nativo do **OpenMonetis V2** (`../openmonetis-v2`). Este documento define as fronteiras arquiteturais, de segurança, de UI e de engenharia do aplicativo.

---

## 1. Princípio Central

A API do OpenMonetis (`openmonetis-v2`) é a **única fonte de verdade** para dados financeiros, cálculos e persistência.

- O app Android **nunca** duplica regras financeiras de `packages/domain` (cálculo de saldo, faturas, expansão de recorrências, distribuição de centavos em parcelas, rateios complexos ou projeções).
- O banco local (**Room**) existe exclusivamente para **cache de leitura** e **fila de envio (Outbox)** de operações idempotentes/seguras (capturas do Companion, novos lançamentos offline e descartes do Inbox).

## 2. Stack e Preparação Futura (KMP-friendly)

- **Linguagem & UI:** Kotlin, Jetpack Compose, Material 3 (como fundação estrutural/acessibilidade sob `OpenMonetisTheme`), Haze (blur/frosted glass em Android 12+ com fallback gracioso).
- **Rede & Contratos:** Ktor Client + `kotlinx.serialization`, alinhados ao `/openapi.json` do `openmonetis-v2`.
- **Persistência & Background:** Room (cache + Outbox), DataStore, WorkManager, `NotificationListenerService` (módulo Companion acoplado).
- **Segurança:** Android Keystore + criptografia autenticada (Tink / Encrypted storage) para tokens; `BiometricPrompt` para desbloqueio local.
- **Portabilidade futura:** manter módulos `:core:model` e `:core:network` em **Kotlin puro** (sem importar `android.*`), deixando a porta aberta para Kotlin Multiplatform (iOS) sem custo adicional agora.
- **Zero dependências proprietárias do Google Play Services:** não usar Firebase Analytics/Crashlytics nem ML Kit proprietário (ex.: usar CameraX + ZXing para leitura de QR Code), preservando compatibilidade com **IzzyOnDroid / F-Droid**.

## 3. Direção de Dependência e Modularização

```text
app (di, navigation, MainActivity, Share Intent)
 ├─> feature:<nome> (UI Compose, ViewModel/StateFlow)
 │    ├─> core:designsystem (OpenMonetisTheme, tokens, animações, componentes)
 │    └─> core:data (repositories, Room cache, Outbox/WorkManager)
 │         ├─> core:network (Ktor client, interceptors auth/idempotency, DTOs)
 │         └─> core:database (Room DAOs e entidades locais)
 ├─> feature:companion (NotificationListenerService, parsers bancários, fila local)
 └─> core:model (modelos de domínio da UI em Kotlin puro)
```

- Telas Compose nunca chamam HTTP ou Room diretamente.
- ViewModels expõem estado imutável (`StateFlow<UiState>`) e eventos unidirecionais (UDF).
- Usar sempre o mesmo termo de domínio em inglês do `openmonetis-v2` (`accounts`, `cards`, `invoices`, `transactions`, `inbox`, `people`, `tags`, `establishments`, `attachments`, `preferences`).

## 4. Segurança (não negociável)

- **HTTPS obrigatório em produção:** recusar conexões HTTP em texto claro fora de debug/localhost (`network_security_config.xml`).
- **Separação de privilégios:**
  - Sessão interativa do app (Bearer token do Better Auth): armazenada criptografada no Keystore e protegida por bloqueio biométrico (quando habilitado).
  - Credencial do Companion (`opm_...`): usada apenas para envio em background ao `/api/inbox` e `/api/inbox/batch`, sem acesso às rotas financeiras destrutivas.
- **Zero vazamento de segredos:** nunca logar tokens, payloads de QR Code de pareamento, senhas ou textos completos de notificações bancárias em `Logcat` de release.
- **Anexos:** converter imagens fora da whitelist da API (ex.: HEIC → JPEG/WebP) antes do `prepare` e limpar arquivos temporários locais após confirmação do upload.
- **Keystore de release:** nunca versionar `.jks`, `.keystore` ou senhas no Git.

## 5. Idioma

- **UI e mensagens ao usuário:** PT-BR claro e conciso (nunca exibir mensagens técnicas ou em inglês vindas da API/exceções).
- **Código, pacotes, modelos, logs técnicos e contratos:** inglês.

## 6. Identidade Visual e Qualidade de Interface

- Seguir fielmente o **tema oficial do OpenMonetis** (`openmonetis-light` e `openmonetis-dark`), conforme `docs/design-system.md`.
- Sem cores hardcoded em componentes — usar exclusivamente `OpenMonetisTheme.colors` e `MaterialTheme`.
- Valores monetários sempre em fonte monoespaçada/tabular (`tnum`) e respeitando `hideValuesOnStart`.
- Transparências/blur (`Haze`) apenas no *chrome* flutuante (barras de topo/base, sheets) para garantir 60/120fps; respeitar a configuração do sistema de reduzir animações.

## 7. Referências

- Backend / Web original: `../openmonetis-v2/AGENTS.md` e `../openmonetis-v2/docs/`
- Escopo do produto: `docs/product-scope.md`
- Design System: `docs/design-system.md`
- Fase 0 (Conexão & Auth): `docs/phase-0-connection-and-auth.md`
