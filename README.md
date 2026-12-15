# OpenMonetis Android

<p>
  <a href="CHANGELOG.md"><img src="https://img.shields.io/badge/version-1.2.0-f97316" alt="Versão 1.2.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Play%20Services-none-22c55e" alt="Sem Google Play Services" />
</p>

Aplicativo Android nativo oficial para o [OpenMonetis V2](https://github.com/felipegcoutinho/openmonetis-v2) — cliente móvel unificado para uso diário com **captura de notificações bancárias (Companion acoplado)**, triagem rápida da Caixa de entrada (Inbox), lançamentos com rateio/tags/estabelecimentos, anexos e operação resiliente offline.

[Changelog](CHANGELOG.md) · [Releases](docs/releases.md) · [Contribuir](CONTRIBUTING.md)

## Relação com o repositório principal

- **Backend e Web:** [`openmonetis-v2`](https://github.com/felipegcoutinho/openmonetis-v2) (localmente em `../openmonetis-v2`, versão de referência inicial `0.23.0`).
- **Contrato HTTP:** gerado a partir do OpenAPI oficial da API (`/openapi.json`) e do protocolo do Companion (`../openmonetis-v2/docs/companion-api.md`).
- **Princípio central:** a API do OpenMonetis é a **única fonte de verdade** para regras financeiras e persistência; o app Android não reimplementa cálculos de saldo, faturas, recorrências ou parcelas.

## Decisões de arquitetura e produto

As diretrizes iniciais de arquitetura e produto estão registradas em:

- [AGENTS.md](AGENTS.md) — princípios de engenharia, camadas, segurança e convenções.
- [docs/product-scope.md](docs/product-scope.md) — recorte da v0.1, v0.2 e fronteira com o cliente Web.
- [docs/design-system.md](docs/design-system.md) — identidade visual oficial do OpenMonetis no Jetpack Compose (transparências, animações e acessibilidade).
- [docs/phase-0-connection-and-auth.md](docs/phase-0-connection-and-auth.md) — especificação da **Fase 0**: descoberta/conexão com o servidor self-hosted, autenticação mobile, pareamento por QR Code e preparação da API.

## Distribuição prevista

- Inicialmente distribuído via **APK assinado em GitHub Releases** (com `SHA256SUMS.txt` e compatível com **Obtainium**).
- Mantido livre de dependências proprietárias do Google Play Services para viabilizar distribuição futura via **IzzyOnDroid / F-Droid**.

## Status atual

- [x] Definição de escopo, design system e estratégia de distribuição
- [x] **Fase 0:** Conexão com instância self-hosted, autenticação mobile (e-mail/senha + pareamento QR Code), bloqueio biométrico e pré-requisitos na API (`openmonetis-v2`)
- [x] **Scaffold Android:** Estrutura Gradle modular (Kotlin, Jetpack Compose, Ktor, Room, DataStore, Tink Keystore, Haze, CameraX + ZXing, Koin)
- [x] **v0.1:** Companion + Inbox-first, Lançamentos (com `splits`, tags, estabelecimentos e anexos), Início, Contas/Cartões e modo offline
