# GoUp Comandas — MVP Completo

## 1. Visão do produto

Desenvolver um sistema web moderno para gerenciamento operacional de lanchonetes, bares, pesqueiros, conveniências e pequenos restaurantes.

O sistema deve permitir que o estabelecimento controle:

- comandas;
- mesas;
- clientes;
- produtos;
- categorias;
- pedidos;
- estoque;
- pagamentos;
- vendas;
- caixa;
- impressão de comandas/recibos;
- histórico de movimentações.

O foco principal do MVP é simplicidade e velocidade de operação.

O funcionário deve conseguir abrir uma comanda e lançar um produto em poucos segundos.

---

# 2. Nome do sistema

**GoUp Comandas**

O sistema deve ter arquitetura preparada para futuramente se transformar em um SaaS multi-tenant da GoUp.

Mesmo que inicialmente exista apenas uma lanchonete utilizando o sistema, as principais entidades de negócio devem estar associadas a um `tenant_id`.

---

# 3. Stack

## Backend

- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA
- Hibernate
- Bean Validation
- JWT
- PostgreSQL
- Flyway
- Maven

## Frontend

- Next.js
- TypeScript
- App Router
- CSS Modules ou arquitetura equivalente organizada
- React Hook Form
- Zod
- TanStack Query

## Infraestrutura

- Docker
- Docker Compose
- PostgreSQL em container para desenvolvimento

Preparar aplicação para deploy posterior.

---

# 4. Arquitetura

Separar claramente:

```text
frontend/
backend/
docker-compose.yml
README.md
```

Backend organizado preferencialmente por domínio/feature, evitando uma arquitetura excessivamente acoplada.

Exemplo:

```text
backend/src/main/java/.../

auth/
users/
tenants/
categories/
products/
inventory/
customers/
tables/
tabs/
orders/
payments/
cashregister/
reports/
shared/
config/
```

Frontend:

```text
frontend/src/

app/
components/
features/
services/
hooks/
types/
lib/
styles/
```

---

# 5. Usuários e permissões

No MVP teremos dois tipos principais de usuário.

## ADMIN

Administrador/proprietário.

Pode:

- cadastrar funcionários;
- cadastrar produtos;
- cadastrar categorias;
- definir preços;
- alterar estoque;
- visualizar vendas;
- visualizar relatórios;
- abrir e fechar caixa;
- visualizar histórico;
- alterar configurações;
- cancelar vendas;
- aplicar descontos;
- acessar informações financeiras.

## ATENDENTE

Funcionário.

Pode:

- abrir comanda;
- localizar comanda;
- adicionar produtos;
- alterar quantidade;
- inserir observações;
- transferir mesa/comanda;
- fechar comanda;
- registrar pagamento;
- imprimir comanda.

Não pode:

- alterar preços;
- cadastrar usuários;
- alterar configurações administrativas;
- acessar determinados relatórios;
- excluir histórico financeiro.

Todas as permissões devem ser validadas também no backend.

Nunca confiar apenas no frontend.

---

# 6. Login

Tela:

```text
Logo GoUp Comandas

E-mail
Senha

[ Entrar ]
```

Implementar:

- autenticação JWT;
- senha com BCrypt;
- controle de sessão;
- refresh token, se necessário;
- logout;
- proteção das rotas;
- rate limiting básico para login;
- bloqueio temporário após muitas tentativas inválidas.

---

# 7. Dashboard

Após entrar:

```text
Bom dia, Gabriel

Comandas abertas
12

Vendas hoje
R$ 2.430,50

Pedidos hoje
87

Ticket médio
R$ 27,93
```

Abaixo:

### Comandas recentes

```text
#032
Mesa 04
R$ 83,50
ABERTA
```

### Produtos com estoque baixo

```text
Coca-Cola 2L
3 unidades
```

### Resumo diário

Exibir:

- dinheiro;
- Pix;
- débito;
- crédito;
- total vendido.

---

# 8. Menu principal

Desktop:

```text
Dashboard

Comandas

Mesas

Produtos

Categorias

Estoque

Clientes

Caixa

Vendas

Relatórios

Funcionários

Configurações
```

No celular/tablet usar sidebar ou bottom navigation quando adequado.

---

# 9. Comandas

Esta é a principal funcionalidade.

## Tela de comandas

Exibir cards:

```text
COMANDA #032

Mesa 4

João

3 itens

R$ 58,00

Aberta há 32 min
```

Status:

```text
ABERTA
EM_ATENDIMENTO
AGUARDANDO_PAGAMENTO
FECHADA
CANCELADA
```

Filtros:

- todas;
- abertas;
- aguardando pagamento;
- mesa;
- nome;
- número da comanda.

Busca rápida:

```text
Buscar por cliente, mesa ou comanda...
```

---

# 10. Abrir comanda

Botão:

```text
+ Nova comanda
```

Campos:

```text
Cliente
opcional

Mesa
opcional

Quantidade de pessoas
opcional

Observação
opcional
```

O sistema gera automaticamente:

```text
Comanda #0001
```

Guardar:

```text
opened_at
opened_by
```

---

# 11. Tela interna da comanda

Exemplo:

```text
COMANDA #032

João
Mesa 04
Aberta às 19:43
```

Produtos:

```text
2x Coca-Cola lata
R$ 12,00

1x X-Bacon
R$ 25,00

1x Fritas Grande
R$ 28,00
```

Resumo:

```text
Subtotal
R$ 65,00

Desconto
R$ 0,00

Total
R$ 65,00
```

Botões:

```text
+ Adicionar produto

Adicionar observação

Aplicar desconto

Transferir mesa

Imprimir parcial

Fechar comanda
```

---

# 12. Adicionar produto

Ao clicar:

```text
+ Adicionar produto
```

abrir uma interface extremamente rápida.

Categorias:

```text
Lanches
Porções
Bebidas
Sucos
Sobremesas
Outros
```

Produtos apresentados como cards.

Exemplo:

```text
Coca-Cola lata

R$ 6,00
```

Ao tocar no produto:

```text
Quantidade

-  1  +

Observação

Sem gelo

[ Adicionar ]
```

Possibilitar adicionar rapidamente sem modal quando não houver observação.

---

# 13. Busca de produto

Campo:

```text
Buscar produto...
```

Busca por:

- nome;
- código interno;
- código de barras, futuramente.

A busca deve responder rapidamente.

---

# 14. Observação de item

Cada item pode possuir observações.

Exemplos:

```text
Sem cebola

Sem tomate

Ponto da carne: bem passada

Adicionar bacon
```

---

# 15. Alteração de quantidade

Permitir:

```text
-
2
+
```

Se quantidade chegar a zero:

perguntar:

```text
Deseja remover este item?
```

---

# 16. Cancelamento de item

Guardar auditoria.

Nunca simplesmente apagar registros importantes.

Registrar:

```text
cancelled_at
cancelled_by
cancel_reason
```

Para determinadas ações, exigir permissão ADMIN.

---

# 17. Produtos

CRUD completo.

Campos:

```text
Nome

Descrição

Categoria

Preço de venda

Preço de custo
opcional

Controla estoque?
Sim / Não

Estoque atual

Estoque mínimo

Unidade

Ativo
```

Exemplo:

```text
Coca-Cola 350ml

Categoria:
Bebidas

Preço:
R$ 6,00

Estoque:
36

Estoque mínimo:
10
```

---

# 18. Categorias

CRUD.

Campos:

```text
Nome

Ícone
opcional

Ordem

Ativa
```

Exemplo:

```text
Lanches
Bebidas
Porções
Sucos
Sobremesas
```

---

# 19. Estoque

Produtos podem ou não controlar estoque.

Exemplo:

```text
Coca-Cola lata

Estoque:
36

Mínimo:
10
```

Movimentações:

```text
ENTRADA
SAÍDA
VENDA
AJUSTE
CANCELAMENTO
```

Toda movimentação deve gerar registro.

Nunca apenas alterar a quantidade sem histórico.

---

# 20. Histórico de estoque

Exemplo:

```text
20/09/2026 18:32

Coca-Cola lata

VENDA

-2

Comanda #032

Responsável:
Gabriel
```

---

# 21. Entrada de estoque

Tela:

```text
Produto

Quantidade

Custo
opcional

Fornecedor
opcional

Observação
```

---

# 22. Estoque baixo

Definir:

```text
minimum_stock
```

Quando:

```text
stock <= minimum_stock
```

mostrar alerta.

Dashboard:

```text
5 produtos com estoque baixo
```

---

# 23. Mesas

CRUD simples.

Exemplo:

```text
Mesa 01

LIVRE
```

Status:

```text
LIVRE
OCUPADA
RESERVADA
INATIVA
```

Se houver uma comanda vinculada:

```text
Mesa 04

João

R$ 83,50

42 minutos
```

---

# 24. Transferência de mesa

Permitir:

```text
Mesa 04
↓
Mesa 12
```

Guardar histórico da transferência.

---

# 25. Clientes

Cadastro opcional.

Campos:

```text
Nome

Telefone

CPF
opcional

Observação
```

O sistema deve funcionar perfeitamente sem cadastrar cliente.

Pode existir simplesmente:

```text
Consumidor
```

---

# 26. Fechar comanda

Ao selecionar:

```text
Fechar comanda
```

mostrar:

```text
Subtotal

Desconto

Total
```

Depois selecionar método de pagamento.

---

# 27. Formas de pagamento

Inicialmente:

```text
Dinheiro
Pix
Cartão de débito
Cartão de crédito
Outro
```

---

# 28. Pagamento dividido

Muito importante.

Permitir uma comanda de:

```text
R$ 100
```

ser paga:

```text
R$ 50 Pix
R$ 50 cartão
```

Tabela:

```text
Forma          Valor

Pix            R$ 50
Crédito        R$ 50

Total pago     R$ 100
```

---

# 29. Pagamento individual

Preparar estrutura para futuramente permitir:

```text
Pessoa 1 paga:
X-Bacon
Coca

Pessoa 2 paga:
Porção
Cerveja
```

Não precisa necessariamente entrar na primeira versão visual do MVP.

---

# 30. Troco

Pagamento dinheiro:

```text
Total

R$ 67,50

Recebido

R$ 100,00

Troco

R$ 32,50
```

---

# 31. Desconto

Tipos:

```text
Valor

Porcentagem
```

Exemplo:

```text
10%

ou

R$ 15
```

Registrar:

```text
discount
discount_type
discount_reason
discount_by
```

Somente usuários autorizados podem fornecer desconto.

---

# 32. Finalização da venda

Ao pagamento ser concluído:

1. validar valor total;
2. criar venda;
3. registrar pagamentos;
4. fechar comanda;
5. atualizar estoque;
6. atualizar caixa;
7. guardar usuário responsável;
8. registrar horário.

Tudo deve acontecer em uma única transação no backend.

Caso algo dê errado:

nenhuma alteração parcial deve permanecer.

---

# 33. Impressão

Permitir:

```text
Imprimir comanda

Imprimir parcial

Imprimir fechamento
```

Primeira versão:

gerar layout HTML otimizado para impressoras térmicas.

Suportar principalmente:

```text
58 mm
80 mm
```

Exemplo:

```text
GOUP LANCHES

COMANDA #032

20/09/2026 21:32

Mesa 04

----------------------

2 Coca-Cola
R$ 12,00

1 X-Bacon
R$ 25,00

1 Fritas
R$ 28,00

----------------------

TOTAL

R$ 65,00

Pagamento:
PIX

Obrigado!
```

Usar CSS específico:

```css
@media print
```

A primeira versão pode utilizar impressão pelo navegador.

A arquitetura deve permitir futura integração direta com ESC/POS.

---

# 34. Caixa

O estabelecimento deve possuir controle diário de caixa.

## Abrir caixa

Informar:

```text
Valor inicial

R$ 200
```

Registrar:

```text
opened_at
opened_by
opening_amount
```

---

# 35. Caixa aberto

Mostrar:

```text
Caixa aberto

Desde 17:30

Valor inicial:
R$ 200

Vendas:
R$ 2.380

Dinheiro:
R$ 780

Pix:
R$ 920

Débito:
R$ 380

Crédito:
R$ 300
```

---

# 36. Sangria

Permitir retirar dinheiro do caixa.

Exemplo:

```text
Sangria

R$ 300

Motivo:
Retirada administrativa
```

Registrar usuário.

---

# 37. Suprimento

Adicionar dinheiro:

```text
Suprimento

R$ 100

Motivo:
Troco
```

---

# 38. Fechar caixa

Mostrar:

```text
Valor inicial

Vendas

Entradas

Saídas

Valor esperado
```

Usuário informa:

```text
Valor contado
```

Sistema calcula:

```text
Diferença
```

Exemplo:

```text
Esperado:
R$ 1.280

Contado:
R$ 1.275

Diferença:
-R$ 5
```

Registrar tudo.

---

# 39. Histórico de vendas

Página:

```text
Vendas
```

Filtros:

```text
Hoje
Ontem
7 dias
30 dias
Personalizado
```

Busca por:

- comanda;
- cliente;
- usuário;
- forma de pagamento.

Tabela:

```text
#1028

20/09/2026 21:32

Mesa 4

R$ 83,50

PIX

Gabriel
```

---

# 40. Detalhes da venda

Exibir:

```text
Venda #1028

Comanda #032

Itens

Pagamentos

Desconto

Total

Cliente

Mesa

Horário

Funcionário
```

---

# 41. Relatórios do MVP

Não criar BI complexo inicialmente.

Criar:

## Vendas por período

```text
Hoje
7 dias
30 dias
Personalizado
```

## Produtos mais vendidos

```text
1. X-Bacon
125

2. Coca-Cola
98
```

## Faturamento

```text
R$ 12.850,00
```

## Ticket médio

```text
R$ 38,20
```

## Formas de pagamento

```text
Pix        45%
Crédito    25%
Débito     20%
Dinheiro   10%
```

---

# 42. Funcionários

ADMIN pode cadastrar usuários.

Campos:

```text
Nome

E-mail

Senha

Função

Ativo
```

Funções iniciais:

```text
ADMIN
ATTENDANT
```

---

# 43. Configurações

Página:

```text
Configurações
```

Dados do estabelecimento:

```text
Nome

Nome fantasia

CNPJ
opcional

Telefone

WhatsApp

Endereço

Logo
```

Impressão:

```text
58 mm

80 mm
```

Preferências:

```text
Controlar mesas?

Controlar estoque?

Permitir desconto para atendentes?

Exigir caixa aberto para vender?
```

---

# 44. Entidades principais

## Tenant

```text
id
name
slug
active
created_at
updated_at
```

---

## User

```text
id
tenant_id

name
email
password_hash

role

active

created_at
updated_at
```

---

## Category

```text
id
tenant_id

name

display_order

active

created_at
updated_at
```

---

## Product

```text
id
tenant_id
category_id

name
description

sale_price
cost_price

track_stock

stock_quantity
minimum_stock

unit

active

created_at
updated_at
```

Nunca usar `double` para dinheiro.

Usar:

```text
BigDecimal
```

---

# 45. InventoryMovement

```text
id
tenant_id
product_id

type

quantity

previous_quantity
new_quantity

reason

reference_type
reference_id

created_by
created_at
```

---

# 46. Customer

```text
id
tenant_id

name
phone
cpf

notes

created_at
updated_at
```

---

# 47. RestaurantTable

Evitar nome SQL reservado `table`.

Usar:

```text
restaurant_table
```

Campos:

```text
id
tenant_id

number
name

status

active
```

---

# 48. Tab

Representa a comanda.

```text
id
tenant_id

number

customer_id

restaurant_table_id

status

subtotal
discount
total

notes

opened_by
opened_at

closed_by
closed_at

created_at
updated_at
```

---

# 49. TabItem

```text
id
tenant_id
tab_id
product_id

product_name_snapshot

unit_price

quantity

subtotal

notes

status

created_by
created_at

cancelled_by
cancelled_at
cancel_reason
```

O nome e preço devem ser armazenados também como snapshot.

Se amanhã o produto mudar de:

```text
R$ 6
```

para:

```text
R$ 7
```

a venda antiga deve continuar mostrando:

```text
R$ 6
```

---

# 50. Sale

```text
id
tenant_id

tab_id

subtotal
discount
total

status

created_by

created_at
```

---

# 51. Payment

```text
id
tenant_id
sale_id

method

amount

received_amount
change_amount

created_by
created_at
```

---

# 52. CashRegister

```text
id
tenant_id

status

opening_amount

opened_by
opened_at

closing_amount
expected_amount
difference_amount

closed_by
closed_at
```

---

# 53. CashMovement

```text
id
tenant_id
cash_register_id

type

amount

reason

created_by
created_at
```

Tipos:

```text
SALE
SUPPLY
WITHDRAWAL
REFUND
ADJUSTMENT
```

---

# 54. Auditoria

Criar uma estrutura de auditoria para ações críticas.

Exemplos:

```text
DELETE_PRODUCT

CHANGE_PRICE

CANCEL_ITEM

CANCEL_SALE

APPLY_DISCOUNT

CLOSE_CASH_REGISTER
```

Tabela:

```text
audit_log
```

Campos:

```text
id
tenant_id

user_id

action

entity_type
entity_id

old_value
new_value

created_at
```

---

# 55. Regras multi-tenant

Apesar de inicialmente termos apenas um estabelecimento:

NUNCA realizar algo semelhante a:

```sql
SELECT * FROM products
```

sem tenant.

Toda consulta de domínio deve respeitar:

```text
tenant_id
```

O usuário autenticado possui tenant.

O tenant deve ser obtido do contexto autenticado.

Nunca aceitar `tenant_id` arbitrário enviado pelo frontend para decidir acesso.

---

# 56. API

Prefixo:

```text
/api/v1
```

---

# 57. Auth API

```text
POST /api/v1/auth/login

POST /api/v1/auth/refresh

POST /api/v1/auth/logout

GET /api/v1/auth/me
```

---

# 58. Products API

```text
GET /api/v1/products

GET /api/v1/products/{id}

POST /api/v1/products

PUT /api/v1/products/{id}

PATCH /api/v1/products/{id}/status
```

Evitar hard delete para registros que possuem histórico.

---

# 59. Categories API

```text
GET /api/v1/categories

POST /api/v1/categories

PUT /api/v1/categories/{id}

PATCH /api/v1/categories/{id}/status
```

---

# 60. Tabs API

```text
GET /api/v1/tabs

GET /api/v1/tabs/{id}

POST /api/v1/tabs

POST /api/v1/tabs/{id}/items

PATCH /api/v1/tabs/{id}/items/{itemId}

DELETE /api/v1/tabs/{id}/items/{itemId}

POST /api/v1/tabs/{id}/transfer

POST /api/v1/tabs/{id}/discount

POST /api/v1/tabs/{id}/close

POST /api/v1/tabs/{id}/cancel
```

---

# 61. Tables API

```text
GET /api/v1/tables

POST /api/v1/tables

PUT /api/v1/tables/{id}
```

---

# 62. Inventory API

```text
GET /api/v1/inventory

GET /api/v1/inventory/movements

POST /api/v1/inventory/entry

POST /api/v1/inventory/adjustment
```

---

# 63. Cash API

```text
GET /api/v1/cash-register/current

POST /api/v1/cash-register/open

POST /api/v1/cash-register/supply

POST /api/v1/cash-register/withdraw

POST /api/v1/cash-register/close
```

---

# 64. Sales API

```text
GET /api/v1/sales

GET /api/v1/sales/{id}
```

---

# 65. Dashboard API

```text
GET /api/v1/dashboard
```

Retornar dados agrupados para evitar dezenas de requisições.

---

# 66. Segurança

Implementar obrigatoriamente:

- Spring Security;
- JWT;
- BCrypt;
- CORS corretamente configurado;
- validação de DTO;
- autorização por role;
- tenant isolation;
- proteção contra IDOR;
- controle de acesso por recurso;
- rate limiting em endpoints sensíveis;
- tratamento centralizado de erros;
- logs de segurança;
- auditoria de ações críticas.

Nunca retornar:

```text
password_hash
```

ou informações internas sensíveis.

---

# 67. Validação

Backend é a fonte final de validação.

Exemplo:

não confiar no frontend informando:

```json
{
  "total": 50
}
```

O backend deve calcular:

```text
preço × quantidade
```

e gerar o total.

O cliente nunca decide o valor financeiro final.

---

# 68. Concorrência

Muito importante.

Dois funcionários podem utilizar a mesma comanda simultaneamente.

Usar estratégia para evitar:

- sobrescrita;
- estoque negativo;
- duplicação;
- fechamento duplo.

Utilizar:

```text
@Version
```

com optimistic locking quando apropriado.

Operações financeiras críticas devem possuir transações.

---

# 69. Idempotência

Operações como:

```text
fechar comanda
registrar pagamento
```

não podem ser executadas duas vezes acidentalmente.

Preparar mecanismos de idempotência.

---

# 70. Soft delete

Não apagar registros importantes.

Utilizar:

```text
active = false
```

para:

- produtos;
- categorias;
- funcionários;
- mesas.

Histórico financeiro nunca deve desaparecer.

---

# 71. Banco de dados

PostgreSQL.

Usar Flyway para migrations.

Nunca usar:

```text
ddl-auto=create
```

em produção.

Desenvolvimento pode utilizar:

```text
validate
```

após migrations.

---

# 72. Docker

Criar:

```text
docker-compose.yml
```

com PostgreSQL.

Exemplo de serviços:

```text
postgres
```

Configurar:

```text
POSTGRES_DB
POSTGRES_USER
POSTGRES_PASSWORD
```

Utilizar `.env`.

Nunca commitar senha real.

---

# 73. UX

O sistema será utilizado em:

- computador;
- tablet;
- celular.

Prioridade:

**tablet e desktop para operação.**

Elementos devem possuir área grande de clique.

Evitar telas excessivamente cheias.

Funcionário deve conseguir operar rapidamente durante horários de pico.

---

# 74. Design

Visual moderno.

Características:

- profissional;
- limpo;
- rápido;
- contraste forte;
- boa hierarquia;
- cards;
- bordas suaves;
- pouca poluição visual.

Não criar aparência de sistema ERP antigo.

---

# 75. Cores

Base inicial GoUp:

```text
Primary:
#7C3AED

Primary Dark:
#5B21B6

Background:
#F8FAFC

Surface:
#FFFFFF

Text:
#111827

Text Secondary:
#6B7280

Success:
#16A34A

Warning:
#F59E0B

Danger:
#DC2626
```

Dark mode pode ser implementado posteriormente.

---

# 76. Estados visuais

Comanda aberta:

```text
verde
```

Aguardando pagamento:

```text
laranja
```

Fechada:

```text
cinza
```

Cancelada:

```text
vermelho
```

Estoque baixo:

```text
vermelho/laranja
```

---

# 77. Loading

Utilizar:

- skeleton;
- optimistic UI quando seguro;
- feedback visual imediato.

Nunca deixar funcionário clicando sem saber se operação foi executada.

---

# 78. Toasts

Exemplos:

```text
Produto adicionado à comanda.

Pagamento registrado.

Comanda fechada com sucesso.

Estoque atualizado.
```

---

# 79. Confirmações

Ações destrutivas precisam confirmação.

Exemplo:

```text
Cancelar item?

Esta ação ficará registrada no histórico.
```

---

# 80. Responsividade

Breakpoints devem ser bem definidos.

O sistema precisa funcionar bem em:

```text
1366x768

1920x1080

tablets

smartphones
```

---

# 81. Testes

Backend:

- unit tests;
- integration tests.

Priorizar testes em:

```text
fechamento de comanda

pagamentos

estoque

tenant isolation

controle de acesso

caixa

descontos
```

---

# 82. Cenário de teste principal

Criar automaticamente ambiente de desenvolvimento com dados de exemplo.

Usuário:

```text
admin@goup.local
```

Senha apenas para ambiente dev.

Categorias:

```text
Lanches
Bebidas
Porções
```

Produtos:

```text
X-Bacon
R$ 25

Coca-Cola
R$ 6

Fritas
R$ 28
```

---

# 83. Fluxo completo esperado

Funcionário entra.

↓

Dashboard.

↓

Clica:

```text
Nova comanda
```

↓

Seleciona:

```text
Mesa 4
```

↓

Sistema cria:

```text
Comanda #032
```

↓

Funcionário adiciona:

```text
2 Coca-Cola
1 X-Bacon
1 Fritas
```

↓

Sistema calcula:

```text
R$ 65
```

↓

Cliente pede conta.

↓

Funcionário seleciona:

```text
Fechar comanda
```

↓

Pagamento:

```text
PIX
```

↓

Sistema:

- registra pagamento;
- cria venda;
- reduz estoque;
- atualiza caixa;
- fecha comanda.

↓

Exibe:

```text
Comanda fechada com sucesso.
```

↓

Permite:

```text
Imprimir recibo
```

---

# 84. O que NÃO entra inicialmente

Não adicionar complexidade desnecessária.

Ficar fora da primeira versão:

- delivery próprio;
- integração iFood;
- cardápio público;
- pedidos via QR Code;
- programa de fidelidade;
- emissão fiscal;
- NF-e;
- NFC-e;
- integração TEF;
- divisão complexa por pessoa;
- cozinha/KDS avançado;
- WhatsApp automático;
- aplicativo nativo;
- integração contábil;
- BI avançado.

A arquitetura pode ser preparada para esses recursos futuramente.

---

# 85. Evolução futura

## Fase 2

Adicionar:

- KDS/tela da cozinha;
- impressão automática na cozinha;
- divisão da conta por pessoa;
- adicionais e complementos;
- combos;
- fichas técnicas;
- controle de insumos;
- fornecedores;
- contas a pagar.

## Fase 3

Adicionar:

- QR Code na mesa;
- cardápio digital;
- pedido pelo cliente;
- delivery;
- WhatsApp;
- fidelidade.

## Fase 4

Transformar definitivamente em SaaS.

Adicionar:

```text
SUPER_ADMIN
```

Painel GoUp:

```text
Estabelecimentos

Planos

Assinaturas

Usuários

Uso

Bloqueios

Financeiro
```

Planos:

```text
GoUp Comandas Básico

GoUp Comandas Pro
```

---

# 86. Princípio do projeto

O sistema precisa ser extremamente simples no operacional.

O funcionário não deve precisar entender tecnologia.

A operação principal deve ser:

```text
abrir comanda

adicionar produtos

receber pagamento

fechar
```

Quanto menos cliques, melhor.

---

# 87. Regras obrigatórias para desenvolvimento

Antes de implementar cada funcionalidade:

1. entender a regra de negócio;
2. validar segurança;
3. considerar isolamento de tenant;
4. considerar concorrência;
5. considerar impacto financeiro;
6. considerar auditoria;
7. evitar duplicação;
8. manter código modular;
9. evitar abstrações prematuras;
10. manter arquitetura preparada para crescimento.

---

# 88. Objetivo inicial de implementação

Não tente construir todo o sistema de uma vez.

Primeira etapa:

1. criar estrutura frontend/backend;
2. configurar PostgreSQL;
3. Docker Compose;
4. migrations Flyway;
5. Tenant;
6. User;
7. autenticação;
8. autorização;
9. layout administrativo;
10. Category;
11. Product.

Depois implementar:

12. RestaurantTable;
13. Tab;
14. TabItem;
15. estoque;
16. fechamento;
17. pagamentos;
18. caixa;
19. histórico;
20. relatórios.

Cada etapa deve estar funcional antes da próxima.

---

# 89. Critério para considerar o MVP pronto

O MVP estará pronto quando for possível executar sem erros:

```text
Login

↓

Abrir caixa

↓

Abrir comanda

↓

Adicionar produtos

↓

Editar produtos da comanda

↓

Transferir mesa

↓

Aplicar desconto autorizado

↓

Fechar comanda

↓

Registrar um ou vários pagamentos

↓

Atualizar estoque

↓

Registrar venda

↓

Atualizar caixa

↓

Imprimir recibo

↓

Consultar histórico

↓

Fechar caixa
```

Todo esse fluxo deve possuir segurança, isolamento por tenant, auditoria e consistência financeira.

---

# 90. Prioridade máxima

As três características mais importantes do GoUp Comandas são:

**1. Velocidade**

O atendente precisa operar rapidamente.

**2. Simplicidade**

Nenhuma tela deve ser mais complicada que o necessário.

**3. Confiabilidade**

Valores, estoque e pagamentos não podem simplesmente desaparecer ou duplicar.

Construir o sistema seguindo esses princípios.