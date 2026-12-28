# Escopo de Produto — OpenMonetis Android

Documento de referência consolidado a partir do planejamento inicial com o repositório principal (`../openmonetis-v2`, v0.23.0).

**Princípio norteador:** o app Android não precisa replicar todas as ~35 rotas do cliente Web na v0.1 — ele precisa ser superior ao navegador nos momentos em que o usuário está longe do computador (captura automática, triagem rápida do Inbox, lançamento na rua, envio de comprovante PIX e consulta instantânea de saldos/faturas).

---

## v0.1 — Núcleo de bolso + Companion acoplado

### 1. Conexão, Autenticação e Segurança (Fase 0)
- Conexão com instância self-hosted (URL HTTPS + verificação de versão em `GET /api/health` e capacidades em `GET /api-proxy/auth-config`).
- Login por e-mail/senha e/ou pareamento via QR Code a partir de uma sessão web autenticada (suportando usuários de Google OAuth e Passkey).
- Bloqueio biométrico opcional (`BiometricPrompt`) e armazenamento criptografado de credenciais no Android Keystore.

### 2. Companion acoplado + Caixa de entrada (Inbox-first)
- Captura em background via `NotificationListenerService` + fila local persistida no Room + envio resiliente via `WorkManager` (`POST /api/inbox` e `POST /api/inbox/batch` com `timestampFormatVersion: 2` e `clientId`).
- Triagem ágil no Inbox:
  - Listagem de pendências com badge na barra inferior e filtros (app, data, status).
  - Conciliação em 1 toque quando a API identificar match com lançamento existente (`GET /inbox/{id}/matches` → `POST /inbox/{id}/process`).
  - Confirmação atômica (`POST /inbox/{id}/confirm`) abrindo o formulário já preenchido com sugestões do servidor.
  - Swipe e seleção múltipla para descartar (`POST /inbox/discard`), restaurar ou desvincular.
  - Notificação local opcional ao capturar compra, abrindo direto a confirmação do item.

### 3. Formulário unificado (Novo lançamento + Confirmação do Inbox)
- Despesa, receita e transferência; à vista, parcelado (`GET /transactions/installments/preview`) e recorrente básico.
- Compra no cartão mostra a fatura prevista (`GET /cards/{id}/invoice-period`) e permite escolher outro mês; o cálculo é sempre da API.
- **Divisão entre pessoas (`splits`)** usando as pessoas da conta.
- **Tags e Estabelecimentos** com autocomplete a partir do cache local e criação rápida inline quando necessário.
- **Anexos:** câmera (conversão para JPEG/WebP quando necessário), galeria e **Share Intent do Android** (receber comprovante PDF/imagem compartilhado direto do app do banco).

### 4. Início, Lançamentos e Carteira
- **Início:** layout nativo enxuto alimentado por `GET /dashboard/snapshot` e `GET /dashboard/attention` (saldo total, resumo do mês, saldo projetado e bloco *Precisa de atenção*).
- **Lançamentos:** lista mensal, busca, filtros essenciais e ações de dar baixa / desfazer baixa.
- **Carteira (Contas & Cartões):** saldos, extrato de conta (`view=accountStatement`), limite do cartão, itens da fatura do mês e pagamento de fatura.
- **Ajustes essenciais:** instância conectada, apps monitorados pelo Companion, status da fila de sincronização, biometria, tema (claro/escuro/sistema), `hideValuesOnStart` e aviso opcional de nova versão do APK.

### 5. Modo Offline em 3 camadas
| Camada | Cobertura na v0.1 | Comportamento |
| --- | --- | --- |
| **Leitura (cache-first)** | Dashboard do mês, Contas, Cartões/Faturas, Lançamentos do mês, Inbox e catálogos (pessoas, categorias, tags, estabelecimentos). | Abre instantaneamente pelo Room e atualiza em background ao voltar a rede, exibindo selo discreto de estado offline. |
| **Escrita em fila (Outbox)** | Capturas do Companion, novo lançamento manual (+ anexo salvo localmente) e descarte de Inbox. | Fica sinalizado como *Aguardando envio* e sincroniza automaticamente via `WorkManager` com proteção de idempotência. |
| **Somente online** | Edição de séries recorrentes, pagamento de fatura, conciliação de Inbox e exclusões críticas. | Exigem consistência transacional na API; ficam sinalizadas como *Requer conexão*. |

---

## v0.2 — Controle na rua & diferenciais nativos
- **Orçamentos (`budgets`)** com barras de acompanhamento por categoria.
- **Widgets na tela inicial** (lançamento rápido + saldo/vencimentos).
- **Lembretes locais** de contas a pagar e faturas próximas do vencimento.
- **Pessoas & Acertos (`people` / `person-settlements`)**.
- **Calendário**, **Metas (`goals`)**, **Dívidas (`debts`)**, **Anotações/Tarefas (`notes`)** e **Estornos (`refunds`)**.
- **Chat com Assistente de IA** (quando `AI_ENABLED=true` na instância).
- Sincronização opcional das 35 paletas da conta (via exportação gerada do CSS do web).
- **Relatórios de leitura** no Menu, com cache offline e todos os valores calculados pela API:
  - **Evolução por categoria** (`GET /reports/category-trends`): despesas e receitas dos últimos 7 meses por categoria, com tendência em linha, variação sobre o mês anterior e subcategorias; o mês em foco muda ao tocar no gráfico. Filtro de categorias e exportação CSV ficam para depois.
  - **Compromissos futuros** (`GET /reports/commitments`): comprometimento da receita, folga, próximo alívio e parcelamentos que terminam, em horizonte de 3 a 24 meses.
  - **Despesas parceladas** (`GET /reports/installments`): saldo a pagar, próximos meses e cronograma de cada compra.
  - **Despesas recorrentes** (`GET /recurring-transactions/report`): despesas e receitas recorrentes, projeção de 12 meses e situação de cada série.
  - Simulações (compra e quitação), antecipação de parcelas e pausar/editar/encerrar recorrências permanecem no Web.

---

## Fora do escopo inicial (permanece no Web)
- Importação/conciliação de extratos (`transactions/import`).
- Relatórios analíticos complexos (`financial-distribution`, diagnóstico com IA, etc.).
- Configurações administrativas pesadas (editor avançado de regras do Inbox, regras de vencimento, provedores/CLIs de IA, conexões/relatórios agendados por e-mail, reset/exportação).
- Personalização dos 22 widgets do Dashboard web.
