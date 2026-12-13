# Contribuindo com o OpenMonetis Android

O OpenMonetis Android é o cliente nativo oficial do [OpenMonetis V2](https://github.com/felipegcoutinho/openmonetis-v2).
As regras obrigatórias de arquitetura, segurança e UI estão em [`AGENTS.md`](AGENTS.md) e o recorte
de produto em [`docs/product-scope.md`](docs/product-scope.md).

## Ambiente local

- JDK 17 (Temurin recomendado)
- Android SDK 35 (`compileSdk = 35`, `minSdk = 26`)
- Gradle Wrapper incluído no repositório (`./gradlew`)

```bash
./gradlew test
./gradlew assembleDebug
```

## Regras de engenharia e segurança

- **API-first:** o app nunca duplica regras financeiras do `openmonetis-v2`; Room é usado apenas
  para cache de leitura e fila de envio (Outbox).
- **Portabilidade:** `:core:model` e `:core:network` são Kotlin puro (sem `import android.*`).
- **Zero Play Services:** não adicione Firebase, `com.google.android.gms` ou ML Kit proprietário.
- **Segurança:** HTTPS obrigatório em release, `allowBackup="false"`, tokens protegidos via Android
  Keystore/Tink, separação entre sessão interativa (Bearer) e token restrito do Companion
  (`opm_...`), zero logs de segredos ou textos de notificações bancárias e limpeza de arquivos
  temporários de anexos após upload.
- **Idioma:** código, pacotes e logs técnicos em inglês; UI e mensagens ao usuário em PT-BR claro.

## Concluir uma mudança

Revise e registre uma mudança por vez em commits coesos (implementação + testes + documentação).
Registre mudanças notáveis em `## [Unreleased]` no [`CHANGELOG.md`](CHANGELOG.md), sem alterar
`version.properties` ou o badge do `README.md`. O versionamento e a publicação acontecem em uma
etapa independente documentada em [`docs/releases.md`](docs/releases.md).

## Antes de enviar

Execute todas as validações abaixo antes de abrir um pull request ou preparar uma versão:

```bash
./gradlew verifyReleaseMetadata verifyReleaseSecurity --no-daemon
./gradlew test --no-daemon
./gradlew lintDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon
./gradlew :app:assembleRelease --no-daemon
```

Ao adicionar ou atualizar dependências em [`gradle/libs.versions.toml`](gradle/libs.versions.toml),
verifique a procedência do artefato, a ausência de dependências proprietárias do Google Play
Services e a necessidade real da biblioteca.
