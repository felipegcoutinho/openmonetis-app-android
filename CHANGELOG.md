# Changelog

Todas as mudanças notáveis do OpenMonetis Android serão documentadas neste arquivo.

O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e o projeto usa
[Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [Unreleased]

### Adicionado

- Relatórios: no Menu, novas telas de Evolução por categoria, Compromissos futuros, Despesas parceladas e Despesas recorrentes, com consulta offline.

### Corrigido

- Navegação: a barra inferior volta a desfocar o conteúdo que rola por baixo nas telas abertas pelo Menu.

## [1.2.0] - 2026-12-15

Pareamento por QR Code em destaque na tela inicial com orientação de onde gerar o código no
OpenMonetis web, além de mensagens de erro no login que indicam claramente o próximo passo.

### Alterado

- Conexão: o pareamento por QR Code passa a ser a ação principal da primeira tela, com o caminho no
  OpenMonetis web para gerar o código; a conexão pelo endereço fica como alternativa.
- Login: as mensagens de erro dizem o que fazer, como usar o QR Code em contas com Google ou
  passkey ou quando a instância não aceita login com senha pelo app.

## [1.1.0] - 2026-12-15

Conexão com instâncias protegidas pelo Cloudflare Access usando Service Token, nova opção de tema
Preto AMOLED e uma tela de abertura redesenhada com transição suave para o conteúdo.

### Adicionado

- Conexão e segurança: suporte opcional a Service Token do Cloudflare Access para instâncias atrás
  do Zero Trust, configurável na conexão e em Ajustes.
- Ajustes: opção Preto AMOLED, com fundo preto puro no modo escuro.

### Alterado

- Abertura do app: nova tela de abertura com a marca e transição suave para o conteúdo.

## [1.0.0] - 2026-12-13

Primeira versão completa do cliente Android nativo do OpenMonetis, conectada à sua instância
self-hosted com captura automática de notificações bancárias, triagem ágil da Caixa de entrada,
planejamento financeiro completo e operação resiliente offline.

### Adicionado

- Conexão e segurança: pareamento por QR Code ou login com e-mail e senha, armazenamento
  criptografado de credenciais no Android Keystore e desbloqueio biométrico opcional.
- Visão geral: saldo consolidado, projeção mensal, ações rápidas (incluindo criação direta de
  anotações) e widgets interativos na tela inicial.
- Lançamentos: lista mensal com busca, filtros avançados, edição, estorno, rateio entre pessoas,
  anexos via câmera/galeria/Share Intent e liquidação em lote.
- Carteira: contas e cartões em carrossel, contas ocultas com desfoque, ajuste de saldo,
  rendimentos e acompanhamento e pagamento de faturas.
- Caixa de entrada e Companion: captura em background de notificações bancárias com fila local
  resiliente, conciliação rápida e confirmação com preenchimento inteligente.
- Planejamento e organização: orçamentos, regra 50/30/20, metas, dívidas, pessoas, categorias,
  etiquetas, estabelecimentos, anotações e anexos.
- Ajustes: sincronização de perfil, preferências, regras de vencimento, segurança, integrações,
  dados da conta e histórico de novidades do aplicativo.
