# Versionamento, Segurança e Publicação

O OpenMonetis Android publica versões estáveis no formato `MAJOR.MINOR.PATCH` diretamente a partir
da branch `main` (não utiliza canal `beta`).

A versão oficial fica centralizada em [`version.properties`](../version.properties) e deve
permanecer sincronizada com:

- `VERSION_NAME` em [`version.properties`](../version.properties);
- a entrada mais recente e datada de [`CHANGELOG.md`](../CHANGELOG.md);
- o badge de versão do [`README.md`](../README.md).

O `versionCode` do Android é calculado de forma determinística pelo Gradle a partir de
`VERSION_NAME`:

```text
versionCode = MAJOR * 1_000_000 + MINOR * 1_000 + PATCH
```

Exemplo: `1.0.0` gera `1000000`, `1.0.1` gera `1000001` e `1.1.0` gera `1001000`. Esse cálculo
garante código estritamente crescente para atualizações no aparelho e builds reproduzíveis.

## Concluir cada mudança

1. Revise uma mudança por vez e atualize seus testes e documentação.
2. Registre mudanças notáveis em `## [Unreleased]` no `CHANGELOG.md`, incluindo `### Notas de
   atualização` quando aplicável. Preserve registros existentes e **não** altere `version.properties`
   nem o badge do `README.md`.
3. Execute as validações locais documentadas em [`CONTRIBUTING.md`](../CONTRIBUTING.md#antes-de-enviar).
4. Crie commits coesos com implementação, testes e documentação. Essa etapa pode ser repetida para
   várias mudanças locais antes de preparar uma versão.

## Escrever no changelog

As entradas do `CHANGELOG.md` são empacotadas automaticamente no APK e exibidas dentro do app em
**Ajustes → Novidades**, além de comporem as notas da GitHub Release. Por isso:

- **Curta:** uma frase, no máximo duas linhas (cerca de 200 caracteres), dizendo o que muda para
  quem usa o app. Detalhes técnicos ficam em `docs/`, não no changelog.
- **Área primeiro:** comece pela área afetada, como `Visão geral:`, `Lançamentos:`, `Carteira:`,
  `Caixa de entrada:`, `Companion:` ou `Ajustes:`.
- **Texto puro:** sem negrito nem links em Markdown. Use crases apenas para nomes técnicos (rotas,
  campos, permissões ou códigos).
- **Issue e autor:** mudanças pedidas ou relatadas em uma issue terminam com `(#N, @autor)`, em que
  `@autor` é quem abriu a issue. Não cite issue sem vínculo direto.
- **Só o notável:** mudanças exclusivamente internas (refactors, testes ou ajustes de CI) não entram.

```markdown
### Adicionado

- Carteira: novo resumo mensal de fatura com previsão de fechamento (#12, @autor).

### Corrigido

- Caixa de entrada: duplicação ao sincronizar capturas offline (#15, @autor).
```

## Notas de atualização

Inclua `### Notas de atualização` sempre que a versão exigir atenção do usuário ou do operador da
instância OpenMonetis, por exemplo:

- **Instância / API:** versão mínima exigida do `openmonetis-v2` ou novo endpoint necessário.
- **Permissões:** novas permissões Android solicitadas (ex.: notificações, câmera) e como ativá-las.
- **Cache local / Room:** alterações de schema ou limpeza necessária do cache local.

## Preparar uma versão com as mudanças commitadas

Comece com todas as mudanças de produto e seus registros em `Unreleased` já commitados na `main`.

1. Revise os commits acumulados desde a última tag `vX.Y.Z` e determine o incremento SemVer pelo
   maior impacto.
2. Atualize `VERSION_NAME` em `version.properties`.
3. No `CHANGELOG.md`, mova as entradas de `Unreleased` para `## [X.Y.Z] - YYYY-MM-DD` (data local),
   escreva um resumo curto de 2 a 3 frases antes das seções e mantenha `Unreleased` vazio.
4. Atualize o badge `version-X.Y.Z-` no `README.md`.
5. Execute a validação completa local:

   ```bash
   ./gradlew verifyReleaseMetadata verifyReleaseSecurity --no-daemon
   ./gradlew test --no-daemon
   ./gradlew lintDebug --no-daemon
   ./gradlew :app:assembleDebug --no-daemon
   ./gradlew :app:assembleRelease --no-daemon
   ```

6. Crie um único commit `chore(release): prepare version X.Y.Z` contendo apenas os metadados de
   release (`version.properties`, `CHANGELOG.md`, `README.md`).
7. Envie para `origin/main` e aguarde a CI (`.github/workflows/ci.yml`) passar no mesmo SHA antes de
   criar a tag.

## Segurança e assinatura de release

O aplicativo lida com dados financeiros e credenciais de acesso. O pipeline de release aplica
controles obrigatórios antes de qualquer publicação:

- **Assinatura obrigatória:** o workflow `.github/workflows/release.yml` exige
  `OPENMONETIS_REQUIRE_RELEASE_SIGNING=true`, falha imediatamente se qualquer secret de assinatura
  estiver ausente, valida o APK com `apksigner verify` e confirma via `aapt2` que o APK não está
  marcado como `debuggable`.
- **Proteção da keystore:** a chave de assinatura **nunca** é versionada no Git. Na CI ela é
  decodificada em arquivo temporário (`chmod 600`) apenas durante o build e removida em uma etapa
  `if: always()`.
- **Backup seguro da keystore:** perder a keystore impede atualizar o app em todos os aparelhos já
  instalados. Guarde cópia cifrada em cofre seguro fora do repositório.
- **Invariantes verificadas automaticamente (`verifyReleaseSecurity`):**
  - `android:allowBackup="false"`, `android:fullBackupContent="false"` e exclusão completa em
    `data_extraction_rules.xml`;
  - HTTPS obrigatório em produção (`network_security_config.xml` sem cleartext e sem certificados
    de usuário);
  - minificação R8, `shrinkResources` e remoção de logs verbosos/debug em release;
  - zero dependências proprietárias do Google Play Services / Firebase / ML Kit;
  - ausência de segredos ou chaves privadas nos fontes e proteção no `.gitignore`.
- **ProGuard/R8 `mapping.txt`:** enviado apenas como artifact privado do workflow (nunca como asset
  público da GitHub Release).

### Configurar a keystore e os GitHub Secrets (uma única vez)

Gere a keystore localmente (fora do repositório):

```bash
keytool -genkeypair -v \
  -keystore openmonetis-release.jks \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -alias openmonetis
```

Converta para Base64 (macOS) para cadastrar no GitHub Actions:

```bash
base64 -i openmonetis-release.jks | pbcopy
```

Cadastre em **Settings → Secrets and variables → Actions** do repositório:

| Secret | Conteúdo |
| --- | --- |
| `OPENMONETIS_KEYSTORE_BASE64` | Conteúdo Base64 do arquivo `.jks` |
| `OPENMONETIS_KEYSTORE_PASSWORD` | Senha da keystore |
| `OPENMONETIS_KEY_ALIAS` | Alias da chave (ex.: `openmonetis`) |
| `OPENMONETIS_KEY_PASSWORD` | Senha da chave |

## Publicar

A publicação é disparada exclusivamente por uma tag anotada `vX.Y.Z` apontando para o commit já
validado na `main`:

```bash
git tag -a v1.0.0 -m "OpenMonetis Android 1.0.0"
git push origin v1.0.0
```

O workflow `.github/workflows/release.yml` confirma que a tag é anotada, verifica ancestralidade em
`origin/main`, executa a CI completa, compila e assina o APK, valida a assinatura, gera
`SHA256SUMS.txt` e publica a GitHub Release oficial com:

- `openmonetis-android-vX.Y.Z.apk` (compatível com instalação direta e **Obtainium**);
- `SHA256SUMS.txt` para verificação de integridade.
