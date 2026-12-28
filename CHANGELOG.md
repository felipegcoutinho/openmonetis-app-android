# Changelog

Todas as mudanças notáveis do OpenMonetis Android serão documentadas neste arquivo.

O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e o projeto usa
[Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [Unreleased]

## [1.4.0] - 2026-12-28

As compras no cartão agora mostram em qual fatura vão entrar, com a opção de escolher outro mês. Os
títulos e o fundo do Início passam a seguir o visual da versão web, e o Cloudflare Access ganha o
logo da marca.

### Adicionado

- Lançamentos: nas compras no cartão, o formulário mostra a fatura prevista pela data da compra e pelo fechamento, e permite escolher outro mês.

### Alterado

- Cloudflare Access: o logo da Cloudflare identifica a opção na conexão e nos Ajustes.
- Geral: o título de cada tela usa a fonte Instrument Serif, a mesma da versão web.
- Início: o fundo colorido do topo ganhou faixas onduladas com pontilhado, como na versão web.

## [1.3.0] - 2026-12-17

Quatro novos relatórios no Menu (Evolução por categoria, Compromissos futuros, Despesas parceladas e
Despesas recorrentes), um formulário de lançamento que valida cada campo e sugere a categoria, e uma
rodada de refinamento visual com listas vazias guiadas e confirmações de conclusão. A barra inferior
volta a desfocar o conteúdo e valores ocultos deixam de ser lidos por leitores de tela.

### Adicionado

- Relatórios: no Menu, novas telas de Evolução por categoria, Compromissos futuros, Despesas parceladas e Despesas recorrentes, com consulta offline.
- Carteira, Categorias, Pessoas, Etiquetas e Anexos: listas vazias explicam o que fazer e oferecem o botão de cadastro.
- Dívidas e Metas: celebração ao quitar uma dívida ou concluir uma meta.
- Geral: vibração leve de confirmação ao concluir uma ação, como dar baixa ou pagar uma fatura.
- Lançamentos: o formulário mostra o erro junto de cada campo, rola até o primeiro e pergunta antes de descartar o que foi preenchido.
- Lançamentos: a categoria é sugerida pelo histórico do mesmo nome e escolhida numa lista com busca, com as mais usadas primeiro; nenhuma vem marcada por padrão.
- Lançamentos: etiquetas, comprovantes e observação ficam num bloco recolhível, e salvar mostra uma confirmação animada.

### Alterado

- Navegação: a barra inferior ficou maior, com rótulo curto no atalho configurável, e o Menu não repete o item que já está nela.
- Início: o botão + só aparece depois que os atalhos rápidos saem da tela, e orçamentos acima do limite ficam em destaque vermelho.
- Caixa de entrada: a contagem dos filtros fica ao lado do nome e passa a mostrar 99+.
- Visual: espaçamentos e áreas de toque seguem uma grade de 8pt, e as barras de progresso animam ao carregar.

### Corrigido

- Navegação: a barra inferior volta a desfocar o conteúdo que rola por baixo nas telas abertas pelo Menu.
- Privacidade: com os valores ocultos, leitores de tela passam a anunciar "Valor oculto" em vez do valor real.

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
