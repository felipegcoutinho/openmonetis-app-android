# Design System — OpenMonetis Android

Diretrizes visuais para traduzir a identidade oficial do OpenMonetis V2 (`../openmonetis-v2/apps/web/src/styles/`) em um aplicativo Android moderno, fluido e tátil com **Jetpack Compose**.

---

## 1. Identidade Visual Oficial

Na v0.1, o aplicativo adota exclusivamente o tema oficial **`openmonetis`** (claro e escuro), respeitando o modo (`system`, `light` ou `dark`) salvo em `/preferences` — sem sobrescrita pelo Material You genérico.

- **Tema claro (`openmonetis-light`):**
  - Fundo areia quente (`warm sand`), tinta carvão (`charcoal`), marca coral/âmbar (`#fc941d` / oklch coral).
  - Cards claros sobre o canvas areia, delimitados por borda *hairline* real (`1.dp`) de baixa opacidade.
- **Tema escuro (`openmonetis-dark`):**
  - Superfícies escuras aquecidas (baixo chroma no matiz quente), subindo em luminosidade conforme a elevação — nunca preto puro `#000000` chapado.
  - **Exceção opcional — Preto AMOLED (`OpenMonetisAmoledColors`):** preferência local do aparelho (não sincronizada com `/preferences`) que usa canvas `#000000` mantendo superfícies levemente elevadas para preservar a hierarquia; cores de marca e semânticas não mudam.
  - **Atmosfera do Hero:** azul noturno (`heroAtmosphereTint` = `#257DDF`, equivalente ao `--palette-blue` do web) a 30% de opacidade, evitando tons amarronzados em baixa luminância.
- **Atmosfera do Hero (`dashboardAtmosphereBackground`):** a mesma `.dashboard-atmosphere` do web: faixas onduladas de cor chapada que se dissolvem uma na outra por um pontilhado regular, como uma impressão em retícula. A cor é sólida atrás da barra superior e as faixas terminam `336.dp` abaixo dela.
  - No claro, usa a marca (`heroAtmosphereTint`) e um tom mais pálido (`heroAtmosphereOuter`, 60% da marca sobre o fundo em Oklab).
  - O desenho vem de duas máscaras PNG em `core/designsystem/src/main/res/drawable-nodpi/`, cópias das geradas no web por `scripts/generate-dashboard-atmosphere.mjs`. Para mudar as ondas, gere lá e copie os arquivos.
- **Semântica financeira fixa:**
  - Receitas em `success` (verde), despesas em `destructive` (vermelho), alertas em `warning`, informativos em `info`, simulações/quitação em `teal`, marca em `brand` / `brandStrong`.
  - Contraste mínimo garantido (WCAG 2.2): `4.5:1` para texto e `3:1` para elementos gráficos.

### Arquitetura de tokens no Compose
- `MaterialTheme` configurado com a base do OpenMonetis (`colorScheme`, `typography`, `shapes` adaptados ao toque nativo no Android: `14.dp` para controles/inputs e `20.dp` para cards/grupos, com raios concêntricos nos elementos internos).
- `LocalOpenMonetisColors` (`CompositionLocal`) expondo os tokens semânticos extras (`success`, `warning`, `info`, `teal`, `muted`, `mutedForeground`, `border`, `material`, `chartIncome`, `chartExpense`, `chartBalance`).

---

## 2. Tipografia e Linguagem Nativa Mobile

- **Título de cada tela:** **Instrument Serif** (licença OFL, embarcada em `res/font/`), pelos estilos `MaterialTheme.typography.pageTitle` (barra superior, `26.sp`) e `pageTitleLarge` (conexão, login, bloqueio e abertura, `40.sp`). Tem só o peso Regular: nunca aplicar negrito. Equivale ao `page-title` do web.
- **UI, cabeçalhos de seção, sheets e valores:** **Geist** (embarcada em `res/font/`).
- **Escala mobile generosa (nunca escala web/PWA):**
  - Títulos principais de tela: `pageTitle` / `pageTitleLarge`; destaques e valores grandes: `28–34.sp` Bold (`displaySmall` / `headlineMedium`).
  - Cabeçalhos de seção e nomes: `18–22.sp` SemiBold.
  - Corpo e inputs: `16–17.sp`; rótulos de botão/segmento: `16.sp` SemiBold; textos secundários: mínimo `14.sp` (evitar microtextos `11–12.sp`).
- **Ergonomia e microcopy nativa:**
  - Botões principais altos (`54–56.dp`) ancorados na zona do polegar; inputs confortáveis (`58.dp`); listas agrupadas nativas com ícone em badge suave + rótulo + valor/controle.
  - **Zero verbosidade de página web:** telas de fluxo (conexão, login, formulários) vivem direto no canvas com títulos fortes e subtítulos de 1 linha — sem empilhar cards com parágrafos explicativos.
- **Valores monetários, percentuais e datas numéricas:** fonte monoespaçada tabular (`fontFeatureSettings = "tnum"`) — **Geist Mono** (100% open-source, compatível com F-Droid).
- **Modo privacidade (`hideValuesOnStart`):** respeitar a preferência da conta; ao ocultar valores, aplicar **blur suave** sobre os montantes (com toggle rápido no topo) em vez de apenas caracteres fixos.

---

## 3. Transparências e Profundidade (Modern Glass / `--material`)

Espelhando o token `--material` do web (`78–80%` da cor do canvas + blur):
- **Edge-to-edge total:** o conteúdo rola por trás da barra de status e da barra de gestos sem faixas sólidas.
- **Frosted glass real com `Haze` (`RenderEffect` no Android 12+):**
  - Aplicado no *chrome* flutuante: **Top Bar / seletor de mês**, **Bottom Navigation Dock flutuante** e **ModalBottomSheets** com borda *hairline* iluminada.
  - Fallback limpo e translúcido automático para versões anteriores ao Android 12.
- **Disciplina de performance (120fps):** nunca aplicar blur em tempo real em dezenas de cards individuais dentro de listas roláveis — reservar o blur ao *chrome* fixo/flutuante e overlays.

---

## 4. Movimento, Gestos e Háptica

Inspirado em `../openmonetis-v2/apps/web/src/styles/animations.css` e elevado com recursos nativos do Compose:

- **Física de mola interrompível (`spring`):** rápida e sem quique exagerado (`DampingRatioNoBouncy` / `0.85f`), mantendo o ritmo decisivo (`120–220ms`) do web.
- **Shared Element Transitions (`SharedTransitionLayout`):** expansão orgânica de cards (conta, cartão/fatura, item do Inbox) para detalhes, integrada ao **Predictive Back Gesture** nativo do Android.
- **Micro-interações:**
  - *Rolling numbers* (`AnimatedContent`) ao alternar mês ou atualizar saldos.
  - Swipe elástico no Inbox (`SwipeToDismissBox`) + `animateItem()` na `LazyColumn`.
  - Micro-escala no toque (`0.97f`, `~120ms`) em cards e ações principais.
  - Entrada em cascata leve (*stagger*, ~30ms até 8 itens) na abertura de listas/cards principais e preenchimento animado em barras de limite.
  - **Feedback háptico contextual** ao confirmar lançamento, dar baixa ou descartar item do Inbox.
- **Acessibilidade:** respeitar automaticamente a configuração do Android para remover/reduzir animações (degradando deslocamentos para *cross-fade* simples).
