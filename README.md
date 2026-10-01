# GoUp Comandas

Sistema web para operação de comandas, mesas, produtos, estoque, vendas e caixa. A implementação segue `MVP.md` e `ESPEC-V2.md` por fases.

## Estado atual

Fases concluídas:

- Fase 1: estrutura, Spring Boot, PostgreSQL, Docker Compose, Flyway, entidade-base e erros padronizados.
- Fase 2: tenant, usuário, refresh token, Spring Security, JWT, BCrypt, login, refresh, logout e usuário autenticado.
- Fase 3: login responsivo, proteção de rotas, shell administrativo, sidebar, header, TanStack Query e cliente de API com renovação de sessão.
- Fase 4: categorias, produtos, busca, filtros, estoque inicial auditado e telas de gestão.
- Fase 5: cadastro de clientes e mesas, com status e isolamento por estabelecimento.
- Fase 6: abertura de comandas, numeração sequencial por estabelecimento, itens, quantidade, cancelamento, transferência de mesa e descontos administrativos.
- Fase 7: entradas, ajustes, histórico e alerta de estoque baixo.
- Fase 8: abertura e fechamento de caixa, suprimentos, sangrias e conciliação do dinheiro esperado.
- Fase 9: fechamento transacional da comanda com pagamentos divididos, venda imutável, baixa de estoque, movimentação de caixa, auditoria e idempotência.
- Fase 10: histórico de vendas, filtros, detalhe, comprovante não fiscal e cancelamento administrativo com estorno de caixa e estoque.
- Fase 11: dashboard com métricas reais, comandas recentes, estoque baixo e pagamentos do dia.
- Fase 12: relatórios de vendas por período, produtos mais vendidos e formas de pagamento.
- Fase 13: gestão de funcionários pelo ADMIN do estabelecimento.
- Fase 14: revisão de segurança, isolamento, concorrência, paginação e índices.
- Camada de plataforma: SUPER_ADMIN cria estabelecimentos e o primeiro ADMIN, bloqueia/reativa acessos e redefine a senha de administradores.

Indicadores financeiros e relatórios são exclusivos de `ADMIN`; atendentes veem somente o contexto operacional no dashboard.

## Estrutura

```text
.
├── backend/
│   ├── src/main/java/com/goup/comandas/
│   ├── src/main/resources/db/migration/
│   ├── Dockerfile
│   └── pom.xml
├── frontend/
│   ├── src/
│   ├── Dockerfile
│   └── package.json
├── docker-compose.yml
├── .env.example
├── MVP.md
└── ESPEC-V2.md
```

## Pré-requisitos

- Java 21
- Docker com Docker Compose
- Node.js 22 e npm

## Configuração

Copie `.env.example` para `.env` e troque os segredos antes de usar fora do ambiente local.

PowerShell:

```powershell
Copy-Item .env.example .env
```

## PostgreSQL

```bash
docker compose up -d postgres
```

O healthcheck aguarda o PostgreSQL aceitar conexões. O volume `postgres_data` mantém os dados locais.

## Backend

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE="dev"
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
cd backend
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

O backend usa variáveis de ambiente, executa Flyway no início e valida o schema pelo Hibernate. Health check: `http://localhost:8080/actuator/health`.

`JWT_SECRET` é obrigatório e precisa ter pelo menos 32 caracteres. O backend lê automaticamente `.env` na raiz ou dentro de `backend`.

## Autenticação

Endpoints implementados:

```text
POST /api/v1/auth/login
POST /api/v1/auth/refresh
POST /api/v1/auth/logout
GET  /api/v1/auth/me
```

Login retorna access token JWT de curta duração. Refresh token opaco fica em cookie `HttpOnly`, é armazenado somente como hash SHA-256 e muda a cada renovação.

Exemplo:

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@goup.local","password":"sua-senha"}'
```

O profile `dev` cria dados locais idempotentes:

```text
E-mail: admin@goup.local
Senha:  admin123
```

Altere `DEV_ADMIN_EMAIL` e `DEV_ADMIN_PASSWORD` no `.env` quando necessário. O inicializador não executa fora do profile `dev`; produção permanece sem credencial fixa.

## Catálogo

Após entrar como administrador, crie uma categoria em `/categorias` e então cadastre produtos em `/produtos`. Preço aceita ponto ou vírgula no formulário. O estoque inicial é registrado como movimentação `ENTRY`. Use `/estoque` para registrar entradas e ajustes posteriores; editar um produto não altera seu saldo. Produtos e categorias são isolados por estabelecimento, e apenas `ADMIN` pode modificá-los.

API: `GET/POST /api/v1/categories`, `PUT /api/v1/categories/{id}`, `PATCH /api/v1/categories/{id}/status`, `GET/POST /api/v1/products`, `GET/PUT /api/v1/products/{id}` e `PATCH /api/v1/products/{id}/status`. A listagem de produtos aceita `search`, `categoryId`, `active`, `lowStock`, `page` e `size`.

## Clientes, mesas e comandas

Use `/clientes` para cadastrar clientes opcionais, `/mesas` para configurar mesas e `/comandas` para abrir atendimentos. Administradores configuram mesas e aplicam descontos; atendentes podem cadastrar clientes e operar itens. Uma mesa só pode ter uma comanda ativa. Itens guardam nome e preço do momento da inclusão; totais e descontos são calculados exclusivamente no backend. Cancelamentos preservam motivo e auditoria. O estoque ainda não é baixado ao adicionar itens.

As APIs seguem `/api/v1/customers`, `/api/v1/tables` e `/api/v1/tabs`. Comandas permitem adicionar/editar/cancelar itens, aplicar desconto, transferir mesa, marcar como aguardando pagamento e fechar com pagamentos divididos. O fechamento exige caixa aberto por padrão, aceita `Idempotency-Key`, cria venda e pagamentos, baixa estoque e libera a mesa na mesma transação. Apenas `ADMIN` aplica descontos.

## Estoque, caixa e fechamento

Em `/estoque`, o administrador consulta saldos e histórico, registra entradas e ajusta saldo com motivo. Produtos com controle de estoque não podem ficar negativos. A baixa por venda ocorre somente no fechamento da comanda.

Em `/caixa`, abra o caixa com o valor inicial antes de fechar comandas. Suprimento e sangria são exclusivos de `ADMIN`; o fechamento registra o dinheiro contado e a diferença para o esperado. Vendas em dinheiro alteram o saldo esperado; Pix e cartão aparecem no histórico de movimentos sem aumentar o dinheiro físico.

Na comanda, distribua o total entre as formas de pagamento e confirme. Em dinheiro, informe o valor recebido para calcular troco. O backend recalcula os totais e exige que os pagamentos cubram o total; somente dinheiro pode excedê-lo e o troco não aumenta o saldo do caixa. Uma repetição com a mesma chave devolve o mesmo resultado, sem duplicar venda ou movimentos. `REQUIRE_OPEN_CASH_REGISTER` é `true` por padrão.

APIs: `/api/v1/inventory` (`/movements`, `/entries`, `/adjustments`), `/api/v1/cash-register` (`/current`, `/history`, `/open`, `/supply`, `/withdrawal`, `/close`) e `POST /api/v1/tabs/{id}/close`.

## Vendas, dashboard e relatórios

Em `/vendas`, o administrador filtra vendas por período, número, cliente, funcionário, forma de pagamento e status. O detalhe mostra os snapshots da venda e imprime um comprovante operacional **não fiscal**. Cancelar uma venda exige motivo e caixa aberto; o sistema registra estorno dos pagamentos, restaura apenas o estoque baixado na venda e mantém todo o histórico. Pix e cartão não são devolvidos automaticamente por provedores externos: faça a devolução ao cliente antes de confirmar o cancelamento. Se faltar dinheiro esperado para estornar uma venda em espécie, faça um suprimento antes. O atendente pode abrir o comprovante da venda que ele concluiu pela comanda, inclusive após recarregar a página.

O `/dashboard` usa a API agregada real. `/relatorios` mostra faturamento e ticket médio por período, produtos mais vendidos e distribuição por forma de pagamento. Todos os valores financeiros consideram apenas vendas concluídas; datas são interpretadas no fuso `America/Sao_Paulo`. A consulta aceita no máximo 366 dias.

APIs: `GET /api/v1/sales`, `GET /api/v1/sales/{id}`, `GET /api/v1/sales/by-tab/{tabId}`, `POST /api/v1/sales/{id}/cancel`, `GET /api/v1/dashboard` e `GET /api/v1/reports/{sales-summary|top-products|payment-methods}`.

## Funcionários e proteção operacional

Em `/funcionarios`, apenas o ADMIN cadastra e altera usuários do próprio estabelecimento. É possível editar nome, e-mail, função, senha e status; a senha não aparece nas respostas. O ADMIN não pode remover o próprio acesso, e o último administrador ativo não pode ser desativado. Desativação e mudança de função passam a valer na próxima requisição com o token existente; alterações de credenciais revogam os refresh tokens. O cadastro de novos **estabelecimentos** continua fora desta tela e não existe autoinscrição pública.

APIs: `GET /api/v1/users?page=0&size=20`, `GET /api/v1/users/{id}`, `POST /api/v1/users`, `PUT /api/v1/users/{id}` e `PATCH /api/v1/users/{id}/status`. O histórico de caixa paginado está em `GET /api/v1/cash-register/history/page`; a rota `/history` permanece para clientes anteriores, limitada aos 20 caixas fechados mais recentes. O login utiliza somente e-mail, então a migration V16 exige unicidade global de e-mail. Se houver e-mails repetidos entre estabelecimentos em uma instalação existente, resolva-os antes de aplicar a migration.

## SUPER_ADMIN da plataforma

Para criar o primeiro SUPER_ADMIN, configure `PLATFORM_ADMIN_EMAIL` e `PLATFORM_ADMIN_PASSWORD` no `.env` **antes de iniciar o backend**. A senha deve ter pelo menos 12 caracteres. O backend cria a conta apenas se ainda não existir um SUPER_ADMIN; não há cadastro público nem senha padrão. Depois da primeira inicialização, remova a senha do `.env` e guarde-a em um gerenciador de senhas. Reinicie o backend para aplicar a migration V17.

Entre pelo login normal com esse e-mail. O SUPER_ADMIN será enviado para `/plataforma`, onde pode criar estabelecimentos com seu primeiro ADMIN, bloquear ou reativar o estabelecimento inteiro e redefinir a senha de um ADMIN. O bloqueio preserva os dados, invalida as sessões e impede login, refresh e requisições de todos os usuários daquele estabelecimento. A área operacional não é acessível pelo SUPER_ADMIN; o ADMIN do estabelecimento não acessa a plataforma nem pode criar SUPER_ADMIN. As credenciais iniciais não são enviadas por e-mail automaticamente: compartilhe-as por um canal seguro.

APIs: `GET/POST /api/v1/platform/tenants`, `GET /api/v1/platform/tenants/{id}`, `PATCH /api/v1/platform/tenants/{id}/status` e `PATCH /api/v1/platform/tenants/{id}/admins/{adminId}/password`. Planos, assinaturas e cobrança ainda não estão implementados.

## Configurações e impressão

Em `/configuracoes`, o ADMIN edita nome, nome fantasia, CNPJ opcional, contatos, endereço, URL da logo, largura da bobina (58 ou 80 mm) e a exigência de caixa aberto. A API `GET /api/v1/settings` permite que usuários do estabelecimento leiam esses dados para imprimir; `PUT /api/v1/settings` é exclusivo de ADMIN e audita a alteração. Descontos continuam exclusivos de ADMIN, mesas são opcionais e o controle de estoque é definido por produto.

Se a exigência de caixa for desativada, uma venda por Pix ou cartão pode ser fechada sem caixa aberto. Pagamento em dinheiro sempre exige caixa aberto para manter a movimentação financeira registrada.

Na comanda, use **Imprimir comanda** ou **Imprimir parcial** (pré-conta). Após a venda, use **Imprimir comprovante**. As rotas `/comandas/{id}/print` e `/vendas/{id}/print` exibem somente o documento, sem menu, e usam a largura configurada. Configure a mesma bobina no driver da impressora; os documentos são operacionais e não fiscais.

## Frontend

```bash
cd frontend
npm ci
Copy-Item .env.example .env.local
npm run dev
```

O frontend fica em `http://localhost:3000`. Configure `NEXT_PUBLIC_API_URL` com a origem do backend, sem o sufixo `/api/v1`.

O access token fica somente em memória. O refresh token permanece no cookie `HttpOnly`; o cliente renova a sessão e repete uma requisição protegida uma única vez.

## Testes e builds

O teste do backend usa Testcontainers e precisa de Docker ativo:

```powershell
cd backend
.\mvnw.cmd test
```

```bash
cd frontend
npm run lint
npm run build
```

## Migrations

As migrations ficam em `backend/src/main/resources/db/migration`. Flyway executa automaticamente ao iniciar o backend.

Migrations atuais:

- `V1__baseline_infrastructure.sql`: habilita `pgcrypto`; tabelas de domínio começam na Fase 2.
- `V2__create_tenants.sql`: cria estabelecimentos.
- `V3__create_users.sql`: cria usuários, papéis, bloqueio e índices por tenant.
- `V4__create_refresh_tokens.sql`: cria sessões renováveis e revogáveis.
- `V5__create_categories.sql`: cria categorias por estabelecimento.
- `V6__create_products.sql`: cria produtos, preços e saldo inicial.
- `V7__create_inventory_movements.sql`: registra a trilha de movimentações de estoque.
- `V8__create_customers.sql`: cria clientes.
- `V9__create_restaurant_tables.sql`: cria mesas.
- `V10__create_tabs.sql`: cria comandas e sequências por estabelecimento.
- `V11__create_tab_items.sql`: cria itens com snapshots de nome e preço.
- `V12__create_cash_registers.sql`: cria caixas e movimentos financeiros.
- `V13__create_sales.sql`: cria vendas, itens e pagamentos.
- `V14__audit_and_idempotency.sql`: cria auditoria e chaves de idempotência.
- `V15__sale_context_snapshots.sql`: preserva número da comanda, cliente, mesa e responsável na venda.
- `V16__staff_pagination_index.sql`: índices de paginação para funcionários e caixas, e unicidade global de e-mail para evitar login ambíguo.
- `V17__super_admin_role.sql`: papel SUPER_ADMIN e versão de sessão para invalidar tokens após bloqueios ou troca de credenciais.
- `V18__tenant_settings.sql`: dados do estabelecimento, bobina de impressão e exigência de caixa por estabelecimento.

## Variáveis principais

- `DATABASE_URL`
- `DATABASE_USERNAME`
- `DATABASE_PASSWORD`
- `JWT_SECRET`
- `JWT_ACCESS_EXPIRATION`
- `JWT_REFRESH_EXPIRATION`
- `APP_ALLOWED_ORIGINS`
- `NEXT_PUBLIC_API_URL`
- `REQUIRE_OPEN_CASH_REGISTER`
- `PLATFORM_ADMIN_EMAIL` e `PLATFORM_ADMIN_PASSWORD` (somente criação inicial do SUPER_ADMIN)

Credenciais de demonstração existem somente no profile `dev`. Nunca use esse profile em produção.
