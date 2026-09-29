# GoUp Comandas — Especificação Técnica v2

## 1. Objetivo deste documento

Este documento complementa o MVP funcional do GoUp Comandas.

Agora o objetivo é definir tecnicamente:

- arquitetura;
- estrutura de pastas;
- banco de dados;
- relacionamentos;
- migrations;
- autenticação;
- multi-tenancy;
- entidades;
- DTOs;
- services;
- repositories;
- controllers;
- endpoints;
- regras financeiras;
- regras de estoque;
- concorrência;
- auditoria;
- idempotência;
- tratamento de erros;
- Docker;
- testes;
- ordem de implementação.

O Codex deve considerar este documento como fonte de verdade técnica.

Não alterar decisões arquiteturais sem necessidade concreta.

---

# 2. Stack obrigatória

## Backend

```text
Java 21
Spring Boot
Spring Web
Spring Security
Spring Data JPA
Hibernate
Bean Validation
PostgreSQL
Flyway
Maven
JWT
BCrypt
Testcontainers
JUnit 5
Mockito
```

## Frontend

```text
Next.js
TypeScript
App Router
TanStack Query
React Hook Form
Zod
CSS Modules
```

## Infraestrutura local

```text
Docker
Docker Compose
PostgreSQL
```

---

# 3. Estrutura geral

```text
goup-comandas/
│
├── backend/
│   ├── src/
│   ├── pom.xml
│   └── Dockerfile
│
├── frontend/
│   ├── src/
│   ├── package.json
│   └── Dockerfile
│
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

---

# 4. Arquitetura backend

Não utilizar uma arquitetura tradicional gigantesca dividida apenas por:

```text
controller/
service/
repository/
entity/
```

em nível global.

Organizar por domínio.

Estrutura:

```text
backend/src/main/java/com/goup/comandas/
│
├── GoUpComandasApplication.java
│
├── auth/
│   ├── controller/
│   ├── dto/
│   ├── service/
│   ├── security/
│   └── repository/
│
├── tenant/
│   ├── entity/
│   ├── repository/
│   └── service/
│
├── user/
│   ├── controller/
│   ├── dto/
│   ├── entity/
│   ├── repository/
│   ├── service/
│   └── mapper/
│
├── category/
│
├── product/
│
├── inventory/
│
├── customer/
│
├── table/
│
├── tab/
│
├── sale/
│
├── payment/
│
├── cashregister/
│
├── dashboard/
│
├── report/
│
├── audit/
│
└── shared/
    ├── config/
    ├── exception/
    ├── security/
    ├── pagination/
    ├── validation/
    └── util/
```

Cada feature pode possuir:

```text
controller
dto
entity
repository
service
mapper
```

somente quando necessário.

---

# 5. Packages

Package raiz:

```text
com.goup.comandas
```

Exemplo:

```java
package com.goup.comandas.product.entity;
```

---

# 6. Banco

Banco obrigatório:

```text
PostgreSQL
```

Database local:

```text
goup_comandas
```

Nunca utilizar H2 como banco principal de desenvolvimento.

Testes podem utilizar Testcontainers com PostgreSQL real.

---

# 7. UUID

Utilizar UUID como identificador das principais entidades.

Java:

```java
UUID
```

PostgreSQL:

```sql
uuid
```

Exemplo:

```text
id UUID PRIMARY KEY
```

Benefícios:

- evita IDs sequenciais públicos;
- melhor para multi-tenant;
- melhor para futuras APIs;
- reduz exposição de quantidade de registros.

---

# 8. Datas

Backend:

```java
Instant
```

Banco:

```sql
TIMESTAMPTZ
```

Armazenar horários em UTC.

Frontend converte para horário local.

---

# 9. Valores monetários

Nunca usar:

```java
double
float
```

Utilizar:

```java
BigDecimal
```

Banco:

```sql
NUMERIC(15,2)
```

---

# 10. Quantidades

Para estoque, considerar inicialmente:

```sql
NUMERIC(15,3)
```

Isso possibilita futuramente:

```text
1 unidade
1.5 kg
0.250 litro
```

Mesmo que inicialmente a maioria seja unidade.

---

# 11. Multi-tenancy

Todas as entidades de negócio devem possuir:

```text
tenant_id
```

Exemplo:

```text
product
category
customer
restaurant_table
tab
sale
payment
cash_register
inventory_movement
```

Não confiar em:

```text
tenantId
```

recebido do frontend.

Tenant deve vir do usuário autenticado.

---

# 12. Contexto autenticado

Criar:

```java
AuthenticatedUser
```

Contendo:

```java
UUID userId;
UUID tenantId;
String email;
UserRole role;
```

Disponibilizar através do contexto do Spring Security.

---

# 13. JWT

Claims:

```json
{
  "sub": "USER_UUID",
  "tenant": "TENANT_UUID",
  "role": "ADMIN",
  "type": "ACCESS"
}
```

Não incluir dados desnecessários.

---

# 14. Tokens

Access token:

```text
15 minutos
```

Refresh token:

```text
7 dias
```

Refresh token deve poder ser revogado.

Não armazenar refresh token puro no banco.

Guardar hash.

---

# 15. Entidade Tenant

Tabela:

```sql
tenants
```

Campos:

```text
id UUID
name VARCHAR(120)
slug VARCHAR(80)
active BOOLEAN

created_at TIMESTAMPTZ
updated_at TIMESTAMPTZ
```

Constraints:

```text
UNIQUE(slug)
```

---

# 16. Entidade User

Tabela:

```sql
users
```

Campos:

```text
id UUID
tenant_id UUID

name VARCHAR(120)
email VARCHAR(180)
password_hash VARCHAR(255)

role VARCHAR(30)

active BOOLEAN

failed_login_attempts INTEGER
locked_until TIMESTAMPTZ

created_at TIMESTAMPTZ
updated_at TIMESTAMPTZ

version BIGINT
```

Constraint:

```text
UNIQUE(tenant_id, email)
```

Roles:

```text
ADMIN
ATTENDANT
```

Preparar enum para futuramente:

```text
SUPER_ADMIN
MANAGER
KITCHEN
```

mas não implementar permissões desnecessárias agora.

---

# 17. RefreshToken

Tabela:

```text
refresh_tokens
```

Campos:

```text
id UUID

user_id UUID

token_hash VARCHAR(255)

expires_at TIMESTAMPTZ

revoked_at TIMESTAMPTZ

created_at TIMESTAMPTZ

user_agent VARCHAR(500)
ip_address VARCHAR(64)
```

---

# 18. Category

Tabela:

```text
categories
```

Campos:

```text
id UUID
tenant_id UUID

name VARCHAR(100)

display_order INTEGER

active BOOLEAN

created_at
updated_at

version
```

Constraint:

```text
UNIQUE(tenant_id, name)
```

---

# 19. Product

Tabela:

```text
products
```

Campos:

```text
id UUID
tenant_id UUID
category_id UUID

name VARCHAR(160)
description VARCHAR(500)

sku VARCHAR(80)

sale_price NUMERIC(15,2)
cost_price NUMERIC(15,2)

unit VARCHAR(30)

track_stock BOOLEAN

stock_quantity NUMERIC(15,3)
minimum_stock NUMERIC(15,3)

active BOOLEAN

created_at
updated_at

version BIGINT
```

Enum unit:

```text
UNIT
KG
GRAM
LITER
ML
PORTION
```

Inicialmente utilizar principalmente:

```text
UNIT
PORTION
```

---

# 20. Regras Product

Preço de venda:

```text
>= 0
```

Estoque:

se:

```text
track_stock = false
```

não bloquear venda por falta de estoque.

Se:

```text
track_stock = true
```

validar quantidade disponível antes do fechamento/venda.

---

# 21. Customer

Tabela:

```text
customers
```

Campos:

```text
id UUID
tenant_id UUID

name VARCHAR(160)

phone VARCHAR(30)

cpf VARCHAR(20)

notes VARCHAR(1000)

active BOOLEAN

created_at
updated_at
```

Cliente não é obrigatório para criar comanda.

---

# 22. RestaurantTable

Tabela:

```text
restaurant_tables
```

Campos:

```text
id UUID
tenant_id UUID

number INTEGER

name VARCHAR(80)

status VARCHAR(30)

active BOOLEAN

created_at
updated_at

version BIGINT
```

Enum:

```text
FREE
OCCUPIED
RESERVED
INACTIVE
```

Constraint:

```text
UNIQUE(tenant_id, number)
```

---

# 23. Tab

Comanda.

Tabela:

```text
tabs
```

Campos:

```text
id UUID
tenant_id UUID

number BIGINT

customer_id UUID
restaurant_table_id UUID

status VARCHAR(40)

subtotal NUMERIC(15,2)
discount_amount NUMERIC(15,2)
total NUMERIC(15,2)

notes VARCHAR(1500)

opened_by UUID
opened_at TIMESTAMPTZ

closed_by UUID
closed_at TIMESTAMPTZ

cancelled_by UUID
cancelled_at TIMESTAMPTZ
cancel_reason VARCHAR(500)

created_at
updated_at

version BIGINT
```

---

# 24. Número da comanda

O número deve ser sequencial por tenant.

Exemplo:

```text
000001
000002
000003
```

Não utilizar:

```text
MAX(number) + 1
```

porque gera race condition.

Criar tabela:

```text
tenant_sequences
```

Campos:

```text
tenant_id
sequence_name
current_value
```

Buscar próximo valor utilizando lock transacional.

---

# 25. TabStatus

```text
OPEN
WAITING_PAYMENT
CLOSED
CANCELLED
```

Evitar estados excessivos inicialmente.

---

# 26. TabItem

Tabela:

```text
tab_items
```

Campos:

```text
id UUID
tenant_id UUID
tab_id UUID
product_id UUID

product_name_snapshot VARCHAR(160)

unit_price NUMERIC(15,2)

quantity NUMERIC(15,3)

subtotal NUMERIC(15,2)

notes VARCHAR(1000)

status VARCHAR(30)

created_by UUID
created_at TIMESTAMPTZ

cancelled_by UUID
cancelled_at TIMESTAMPTZ
cancel_reason VARCHAR(500)

version BIGINT
```

Status:

```text
ACTIVE
CANCELLED
```

---

# 27. Snapshot

Ao adicionar um produto:

```text
product_name_snapshot = product.name
unit_price = product.sale_price
```

Não buscar preço atual posteriormente para recalcular venda antiga.

---

# 28. Cálculo TabItem

Backend calcula:

```text
subtotal = unit_price * quantity
```

Frontend não envia subtotal confiável.

---

# 29. Recalcular comanda

Criar método:

```java
recalculateTab(UUID tabId)
```

Deve:

1. buscar itens ACTIVE;
2. somar subtotais;
3. definir subtotal;
4. aplicar desconto;
5. definir total.

Nunca confiar no total fornecido pelo frontend.

---

# 30. Desconto

Na primeira versão permitir desconto no total da comanda.

Campos adicionais:

```text
discount_type
discount_value
discount_amount
discount_reason
discount_by
```

Enum:

```text
FIXED
PERCENTAGE
```

Exemplo:

```text
PERCENTAGE
10
```

gera desconto de 10%.

---

# 31. Regra de desconto

Percentual:

```text
0 <= discount <= 100
```

Valor fixo:

```text
discount <= subtotal
```

Total nunca pode ficar negativo.

---

# 32. InventoryMovement

Tabela:

```text
inventory_movements
```

Campos:

```text
id UUID
tenant_id UUID

product_id UUID

type VARCHAR(40)

quantity NUMERIC(15,3)

previous_quantity NUMERIC(15,3)
new_quantity NUMERIC(15,3)

reason VARCHAR(500)

reference_type VARCHAR(50)
reference_id UUID

created_by UUID
created_at TIMESTAMPTZ
```

Enum:

```text
ENTRY
SALE
ADJUSTMENT
SALE_CANCELLATION
MANUAL_EXIT
```

---

# 33. Estoque

Não reduzir estoque simplesmente quando produto for adicionado à comanda.

No MVP:

**baixar estoque no fechamento da comanda.**

Motivo:

produto adicionado à comanda ainda pode:

- ser removido;
- ser cancelado;
- ser alterado.

---

# 34. Estoque no fechamento

Ao fechar:

Para cada item ACTIVE:

```text
if product.trackStock:
    validar estoque
    baixar quantidade
    criar inventory_movement
```

Tudo na mesma transação.

---

# 35. Estoque negativo

Inicialmente:

```text
NÃO permitir estoque negativo
```

quando:

```text
track_stock = true
```

Retornar erro:

```text
INSUFFICIENT_STOCK
```

Exemplo:

```json
{
  "code": "INSUFFICIENT_STOCK",
  "message": "Estoque insuficiente para Coca-Cola 350ml.",
  "details": {
    "available": 2,
    "requested": 3
  }
}
```

---

# 36. Sale

Tabela:

```text
sales
```

Campos:

```text
id UUID
tenant_id UUID

number BIGINT

tab_id UUID

subtotal NUMERIC(15,2)

discount_amount NUMERIC(15,2)

total NUMERIC(15,2)

status VARCHAR(30)

created_by UUID
created_at TIMESTAMPTZ

cancelled_by UUID
cancelled_at TIMESTAMPTZ
cancel_reason VARCHAR(500)
```

Status:

```text
COMPLETED
CANCELLED
```

---

# 37. SaleItem

Criar tabela própria.

Não depender eternamente de:

```text
tab_items
```

Tabela:

```text
sale_items
```

Campos:

```text
id UUID
tenant_id UUID
sale_id UUID

product_id UUID

product_name_snapshot VARCHAR(160)

unit_price NUMERIC(15,2)

quantity NUMERIC(15,3)

subtotal NUMERIC(15,2)
```

Isso torna a venda imutável e independente da comanda.

---

# 38. Payment

Tabela:

```text
payments
```

Campos:

```text
id UUID
tenant_id UUID

sale_id UUID

method VARCHAR(30)

amount NUMERIC(15,2)

received_amount NUMERIC(15,2)

change_amount NUMERIC(15,2)

created_by UUID
created_at TIMESTAMPTZ
```

Métodos:

```text
CASH
PIX
DEBIT_CARD
CREDIT_CARD
OTHER
```

---

# 39. Regra de pagamento

Soma dos pagamentos deve ser:

```text
>= sale.total
```

Somente dinheiro pode gerar troco.

Para PIX/cartão:

```text
amount
```

não deve superar arbitrariamente o restante.

---

# 40. Exemplo pagamento dividido

Venda:

```text
R$ 100
```

Payload:

```json
{
  "payments": [
    {
      "method": "PIX",
      "amount": 50
    },
    {
      "method": "CREDIT_CARD",
      "amount": 50
    }
  ]
}
```

---

# 41. Pagamento em dinheiro

Exemplo:

```json
{
  "method": "CASH",
  "amount": 70,
  "receivedAmount": 100
}
```

Backend:

```text
change = 30
```

---

# 42. CashRegister

Tabela:

```text
cash_registers
```

Campos:

```text
id UUID
tenant_id UUID

status VARCHAR(20)

opening_amount NUMERIC(15,2)

opened_by UUID
opened_at TIMESTAMPTZ

expected_amount NUMERIC(15,2)

counted_amount NUMERIC(15,2)

difference_amount NUMERIC(15,2)

closed_by UUID
closed_at TIMESTAMPTZ

version BIGINT
```

Status:

```text
OPEN
CLOSED
```

---

# 43. Regra de caixa

Inicialmente permitir apenas:

```text
1 caixa aberto por tenant
```

Constraint lógica no service.

Também avaliar partial unique index no PostgreSQL:

```sql
CREATE UNIQUE INDEX ...
WHERE status = 'OPEN';
```

---

# 44. CashMovement

Tabela:

```text
cash_movements
```

Campos:

```text
id UUID
tenant_id UUID

cash_register_id UUID

type VARCHAR(40)

amount NUMERIC(15,2)

payment_method VARCHAR(30)

sale_id UUID

reason VARCHAR(500)

created_by UUID
created_at TIMESTAMPTZ
```

Tipos:

```text
OPENING
SALE
SUPPLY
WITHDRAWAL
REFUND
ADJUSTMENT
```

---

# 45. Movimento da venda

Venda PIX:

```text
SALE
paymentMethod = PIX
amount = 50
```

Venda dinheiro:

```text
SALE
paymentMethod = CASH
amount = 50
```

Isso possibilita fechar caixa por forma de pagamento.

---

# 46. Auditoria

Tabela:

```text
audit_logs
```

Campos:

```text
id UUID
tenant_id UUID

user_id UUID

action VARCHAR(80)

entity_type VARCHAR(80)
entity_id UUID

old_value JSONB
new_value JSONB

ip_address VARCHAR(64)

created_at TIMESTAMPTZ
```

---

# 47. Ações auditadas

Obrigatório:

```text
PRODUCT_PRICE_CHANGED

TAB_ITEM_CANCELLED

TAB_CANCELLED

DISCOUNT_APPLIED

SALE_CANCELLED

INVENTORY_ADJUSTED

CASH_REGISTER_OPENED

CASH_REGISTER_CLOSED

CASH_WITHDRAWAL

CASH_SUPPLY

USER_CREATED

USER_DISABLED
```

---

# 48. Índices

Criar índices para consultas frequentes.

Exemplos:

```sql
INDEX products(tenant_id, active)

INDEX products(tenant_id, category_id)

INDEX tabs(tenant_id, status)

INDEX tabs(tenant_id, opened_at)

INDEX sales(tenant_id, created_at)

INDEX inventory_movements(tenant_id, product_id)

INDEX cash_movements(tenant_id, cash_register_id)

INDEX payments(tenant_id, sale_id)
```

---

# 49. Foreign keys

Todas as relações devem possuir foreign keys.

Exemplo:

```text
products.category_id
→ categories.id
```

Mas verificar tenant no service.

Nunca permitir produto do Tenant A apontando para categoria do Tenant B.

---

# 50. DTOs

Nunca retornar entidades JPA diretamente.

Criar DTOs separados.

Exemplo:

```text
ProductCreateRequest
ProductUpdateRequest
ProductResponse
ProductSummaryResponse
```

---

# 51. ProductCreateRequest

```java
public record ProductCreateRequest(

    @NotBlank
    @Size(max = 160)
    String name,

    @Size(max = 500)
    String description,

    @NotNull
    UUID categoryId,

    String sku,

    @NotNull
    @DecimalMin("0.00")
    BigDecimal salePrice,

    @DecimalMin("0.00")
    BigDecimal costPrice,

    @NotNull
    ProductUnit unit,

    boolean trackStock,

    @DecimalMin("0")
    BigDecimal initialStock,

    @DecimalMin("0")
    BigDecimal minimumStock

) {}
```

---

# 52. ProductResponse

```java
public record ProductResponse(

    UUID id,

    String name,

    String description,

    UUID categoryId,

    String categoryName,

    String sku,

    BigDecimal salePrice,

    BigDecimal costPrice,

    ProductUnit unit,

    boolean trackStock,

    BigDecimal stockQuantity,

    BigDecimal minimumStock,

    boolean active,

    Instant createdAt,

    Instant updatedAt

) {}
```

---

# 53. TabCreateRequest

```java
public record TabCreateRequest(

    UUID customerId,

    UUID tableId,

    @Size(max = 1500)
    String notes

) {}
```

---

# 54. AddTabItemRequest

```java
public record AddTabItemRequest(

    @NotNull
    UUID productId,

    @NotNull
    @DecimalMin("0.001")
    BigDecimal quantity,

    @Size(max = 1000)
    String notes

) {}
```

Não aceitar:

```text
unitPrice
subtotal
productName
```

vindos do cliente.

Backend busca.

---

# 55. ApplyDiscountRequest

```text
type
value
reason
```

Exemplo:

```json
{
  "type": "PERCENTAGE",
  "value": 10,
  "reason": "Cliente fidelidade"
}
```

---

# 56. CloseTabRequest

```json
{
  "payments": [
    {
      "method": "PIX",
      "amount": 35.00
    },
    {
      "method": "CASH",
      "amount": 30.00,
      "receivedAmount": 50.00
    }
  ]
}
```

Não enviar:

```text
total
subtotal
change
```

como fonte de verdade.

---

# 57. CloseTabResponse

```json
{
  "saleId": "...",
  "saleNumber": 1028,
  "tabId": "...",
  "tabNumber": 32,
  "subtotal": 65.00,
  "discount": 0,
  "total": 65.00,
  "payments": [],
  "closedAt": "..."
}
```

---

# 58. Controller

Controller deve:

- validar request;
- obter usuário autenticado;
- chamar service;
- retornar HTTP adequado.

Controller NÃO deve possuir regra de negócio.

---

# 59. Service

Services possuem regras.

Exemplo:

```text
TabService

ProductService

InventoryService

SaleService

PaymentService

CashRegisterService
```

---

# 60. Transaction boundaries

Usar:

```java
@Transactional
```

nos métodos que alteram múltiplas entidades.

Especialmente:

```text
closeTab
openCashRegister
closeCashRegister
cancelSale
adjustInventory
```

---

# 61. Fechamento da comanda

Método principal:

```java
CloseTabResponse closeTab(
    UUID tabId,
    CloseTabRequest request,
    AuthenticatedUser user
)
```

Fluxo:

```text
1. buscar comanda por tenant + id

2. validar status OPEN ou WAITING_PAYMENT

3. verificar se possui itens ativos

4. recalcular subtotal

5. recalcular desconto

6. recalcular total

7. validar pagamentos

8. validar estoque

9. gerar número da venda

10. criar Sale

11. copiar TabItems para SaleItems

12. criar Payments

13. baixar estoque

14. criar InventoryMovements

15. registrar CashMovements

16. marcar Tab como CLOSED

17. liberar RestaurantTable

18. registrar closedBy

19. registrar closedAt

20. salvar auditoria

21. commit
```

Se qualquer etapa falhar:

```text
ROLLBACK
```

---

# 62. Caixa obrigatório

Criar configuração:

```text
require_open_cash_register
```

Inicialmente:

```text
true
```

Se verdadeiro:

não permitir fechar comanda sem caixa aberto.

Erro:

```text
CASH_REGISTER_NOT_OPEN
```

---

# 63. Concorrência no fechamento

Uma comanda não pode ser fechada duas vezes.

Utilizar:

```java
@Version
```

na Tab.

Caso duas requisições tentem fechar:

uma vence.

Outra recebe conflito.

HTTP:

```text
409 Conflict
```

Código:

```text
TAB_ALREADY_MODIFIED
```

---

# 64. Lock de estoque

No fechamento de venda utilizar locking apropriado.

Repository pode possuir:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
```

para buscar produtos que terão estoque alterado.

Motivo:

dois caixas podem vender as últimas unidades simultaneamente.

---

# 65. Estratégia

No MVP:

- optimistic lock para entidades administrativas;
- pessimistic lock para estoque durante fechamento;
- transação curta;
- nunca manter lock enquanto espera input do usuário.

---

# 66. Idempotência

Endpoint:

```text
POST /tabs/{id}/close
```

deve aceitar header:

```text
Idempotency-Key
```

Exemplo:

```text
550e8400-e29b-41d4-a716-446655440000
```

Criar tabela:

```text
idempotency_keys
```

Campos:

```text
id UUID
tenant_id UUID

key VARCHAR(120)

operation VARCHAR(80)

request_hash VARCHAR(255)

response_status INTEGER

response_body JSONB

created_at
expires_at
```

Constraint:

```text
UNIQUE(tenant_id, key)
```

---

# 67. Regra idempotência

Se mesma chave for enviada novamente para mesma operação:

retornar resultado anterior.

Não executar fechamento novamente.

---

# 68. Endpoints Auth

```text
POST /api/v1/auth/login

POST /api/v1/auth/refresh

POST /api/v1/auth/logout

GET /api/v1/auth/me
```

---

# 69. LoginRequest

```json
{
  "email": "admin@goup.local",
  "password": "..."
}
```

---

# 70. LoginResponse

```json
{
  "accessToken": "...",
  "expiresIn": 900,
  "user": {
    "id": "...",
    "name": "Administrador",
    "email": "admin@goup.local",
    "role": "ADMIN"
  }
}
```

Preferencialmente refresh token deve ser:

```text
HttpOnly cookie
Secure
SameSite
```

quando arquitetura permitir.

---

# 71. Users API

```text
GET    /api/v1/users

GET    /api/v1/users/{id}

POST   /api/v1/users

PUT    /api/v1/users/{id}

PATCH  /api/v1/users/{id}/status
```

ADMIN only.

---

# 72. Categories API

```text
GET    /api/v1/categories

POST   /api/v1/categories

PUT    /api/v1/categories/{id}

PATCH  /api/v1/categories/{id}/status
```

---

# 73. Products API

```text
GET    /api/v1/products

GET    /api/v1/products/{id}

POST   /api/v1/products

PUT    /api/v1/products/{id}

PATCH  /api/v1/products/{id}/status
```

Filtros:

```text
?search=coca
?categoryId=
?active=true
?lowStock=true
?page=0
?size=20
```

---

# 74. Customers API

```text
GET    /api/v1/customers

GET    /api/v1/customers/{id}

POST   /api/v1/customers

PUT    /api/v1/customers/{id}
```

---

# 75. Tables API

```text
GET    /api/v1/tables

GET    /api/v1/tables/{id}

POST   /api/v1/tables

PUT    /api/v1/tables/{id}

PATCH  /api/v1/tables/{id}/status
```

---

# 76. Tabs API

```text
GET    /api/v1/tabs

GET    /api/v1/tabs/{id}

POST   /api/v1/tabs

POST   /api/v1/tabs/{id}/items

PATCH  /api/v1/tabs/{id}/items/{itemId}

POST   /api/v1/tabs/{id}/items/{itemId}/cancel

POST   /api/v1/tabs/{id}/discount

POST   /api/v1/tabs/{id}/transfer-table

POST   /api/v1/tabs/{id}/wait-payment

POST   /api/v1/tabs/{id}/close

POST   /api/v1/tabs/{id}/cancel
```

---

# 77. Nunca usar DELETE físico em TabItem

Em vez de:

```text
DELETE /item
```

utilizar:

```text
POST /cancel
```

porque precisa de auditoria.

---

# 78. Inventory API

```text
GET  /api/v1/inventory

GET  /api/v1/inventory/movements

POST /api/v1/inventory/entries

POST /api/v1/inventory/adjustments
```

---

# 79. InventoryEntryRequest

```json
{
  "productId": "...",
  "quantity": 24,
  "cost": 96.00,
  "reason": "Compra fornecedor"
}
```

---

# 80. InventoryAdjustmentRequest

```json
{
  "productId": "...",
  "newQuantity": 18,
  "reason": "Contagem física"
}
```

Admin only.

---

# 81. Sales API

```text
GET /api/v1/sales

GET /api/v1/sales/{id}

POST /api/v1/sales/{id}/cancel
```

Cancelamento de venda inicialmente:

ADMIN only.

---

# 82. Cancelamento de venda

Ao cancelar venda:

1. validar que não está cancelada;
2. reverter estoque;
3. criar movimentos SALE_CANCELLATION;
4. registrar movimentação financeira adequada;
5. mudar Sale para CANCELLED;
6. auditar.

Não simplesmente deletar.

---

# 83. Cash Register API

```text
GET  /api/v1/cash-register/current

GET  /api/v1/cash-register/history

POST /api/v1/cash-register/open

POST /api/v1/cash-register/supply

POST /api/v1/cash-register/withdrawal

POST /api/v1/cash-register/close
```

---

# 84. OpenCashRegisterRequest

```json
{
  "openingAmount": 200
}
```

---

# 85. SupplyRequest

```json
{
  "amount": 100,
  "reason": "Troco adicional"
}
```

---

# 86. WithdrawalRequest

```json
{
  "amount": 300,
  "reason": "Retirada administrativa"
}
```

---

# 87. CloseCashRegisterRequest

```json
{
  "countedCash": 935.50
}
```

Backend calcula esperado.

Nunca frontend decide:

```text
expectedAmount
difference
```

---

# 88. Dashboard API

```text
GET /api/v1/dashboard
```

Retornar:

```json
{
  "openTabs": 12,
  "salesToday": 2430.50,
  "ordersToday": 87,
  "averageTicket": 27.93,
  "lowStockProducts": [],
  "recentTabs": [],
  "paymentSummary": {
    "cash": 500,
    "pix": 930,
    "debit": 500,
    "credit": 500
  }
}
```

---

# 89. Reports API

```text
GET /api/v1/reports/sales-summary

GET /api/v1/reports/top-products

GET /api/v1/reports/payment-methods
```

Parâmetros:

```text
from
to
```

Exemplo:

```text
/api/v1/reports/sales-summary?from=2026-09-01&to=2026-09-20
```

---

# 90. Paginação

Formato:

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 150,
  "totalPages": 8
}
```

Definir limite máximo:

```text
100
```

Evitar requests gigantes.

---

# 91. Erros

Criar:

```text
GlobalExceptionHandler
```

Formato:

```json
{
  "timestamp": "2026-09-20T22:00:00Z",
  "status": 409,
  "code": "TAB_ALREADY_CLOSED",
  "message": "Esta comanda já foi fechada.",
  "path": "/api/v1/tabs/..."
}
```

---

# 92. Erros principais

Criar códigos:

```text
AUTH_INVALID_CREDENTIALS

USER_LOCKED

ACCESS_DENIED

RESOURCE_NOT_FOUND

VALIDATION_ERROR

TAB_ALREADY_CLOSED

TAB_CANCELLED

TAB_EMPTY

TAB_ALREADY_MODIFIED

INSUFFICIENT_STOCK

INVALID_PAYMENT_TOTAL

INVALID_DISCOUNT

TABLE_OCCUPIED

CASH_REGISTER_ALREADY_OPEN

CASH_REGISTER_NOT_OPEN

SALE_ALREADY_CANCELLED

TENANT_ACCESS_DENIED
```

---

# 93. Segurança por tenant

Repository nunca deve usar apenas:

```java
findById(id)
```

para entidades tenant-based.

Preferir:

```java
findByIdAndTenantId(id, tenantId)
```

---

# 94. Exemplo ProductRepository

```java
Optional<Product> findByIdAndTenantId(
    UUID id,
    UUID tenantId
);
```

---

# 95. Regra crítica

Isto é proibido:

```java
Product product = repository.findById(id).orElseThrow();
```

Em domínio multi-tenant.

Utilizar sempre escopo do tenant.

---

# 96. Spring Security

Endpoints:

```text
/auth/**
```

públicos conforme necessário.

Restante:

```text
authenticated()
```

Admin endpoints:

```text
hasRole("ADMIN")
```

---

# 97. CORS

Configurar via variável:

```text
APP_ALLOWED_ORIGINS
```

Local:

```text
http://localhost:3000
```

Produção:

domínio real.

Não utilizar:

```text
*
```

em produção com credenciais.

---

# 98. Rate Limit

Aplicar especialmente:

```text
login
refresh
```

Pode utilizar biblioteca como Bucket4j.

Exemplo:

```text
5 tentativas / minuto / IP
```

---

# 99. Senhas

BCrypt.

Nunca:

```text
MD5
SHA puro
plaintext
```

---

# 100. Password policy

MVP:

```text
mínimo 8 caracteres
```

Não exagerar em regras.

---

# 101. Logging

Utilizar logs estruturados.

Nunca logar:

```text
senha
access token
refresh token
dados completos de cartão
```

Como não existe captura de cartão real no sistema:

não armazenar número de cartão.

Somente método:

```text
CREDIT_CARD
```

---

# 102. Docker Compose

Criar:

```yaml
services:

  postgres:
    image: postgres:17

    environment:
      POSTGRES_DB: ${POSTGRES_DB}
      POSTGRES_USER: ${POSTGRES_USER}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}

    ports:
      - "5432:5432"

    volumes:
      - postgres_data:/var/lib/postgresql/data

    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${POSTGRES_USER}"]
      interval: 5s
      timeout: 5s
      retries: 10

volumes:
  postgres_data:
```

Não colocar senha real no arquivo.

---

# 103. .env.example

```text
POSTGRES_DB=goup_comandas

POSTGRES_USER=goup

POSTGRES_PASSWORD=change_me

DATABASE_URL=jdbc:postgresql://localhost:5432/goup_comandas

JWT_SECRET=change_me

JWT_ACCESS_EXPIRATION=900

JWT_REFRESH_EXPIRATION=604800

APP_ALLOWED_ORIGINS=http://localhost:3000
```

---

# 104. application.yml

Utilizar environment variables.

Não deixar secrets versionados.

---

# 105. Flyway

Estrutura:

```text
resources/db/migration/
```

Exemplo:

```text
V1__create_tenants.sql

V2__create_users.sql

V3__create_auth_tables.sql

V4__create_categories.sql

V5__create_products.sql

V6__create_customers.sql

V7__create_restaurant_tables.sql

V8__create_tabs.sql

V9__create_tab_items.sql

V10__create_inventory.sql

V11__create_sales.sql

V12__create_payments.sql

V13__create_cash_register.sql

V14__create_audit.sql

V15__create_indexes.sql
```

---

# 106. Hibernate

Produção:

```text
ddl-auto=validate
```

Nunca:

```text
create
create-drop
update
```

como estratégia de migrations de produção.

---

# 107. Frontend

Estrutura:

```text
frontend/src/
│
├── app/
│   ├── (auth)/
│   ├── (dashboard)/
│   └── layout.tsx
│
├── features/
│   ├── auth/
│   ├── dashboard/
│   ├── tabs/
│   ├── products/
│   ├── categories/
│   ├── inventory/
│   ├── tables/
│   ├── sales/
│   ├── cash-register/
│   └── users/
│
├── components/
│   ├── ui/
│   ├── layout/
│   └── feedback/
│
├── lib/
│   ├── api/
│   ├── auth/
│   ├── query/
│   └── utils/
│
├── hooks/
│
├── types/
│
└── styles/
```

---

# 108. Rotas Frontend

```text
/login

/dashboard

/comandas

/comandas/nova

/comandas/[id]

/mesas

/produtos

/produtos/novo

/produtos/[id]

/categorias

/estoque

/clientes

/caixa

/vendas

/vendas/[id]

/relatorios

/funcionarios

/configuracoes
```

---

# 109. TanStack Query

Usar para dados server-side.

Exemplo query keys:

```text
["products"]

["product", id]

["tabs"]

["tab", id]

["tables"]

["cash-register"]

["sales"]

["dashboard"]
```

---

# 110. Não armazenar todo estado no frontend

Estado financeiro oficial sempre vem do backend.

Após adicionar item:

invalidar:

```text
["tab", tabId]
```

Backend retorna novo total.

---

# 111. Fluxo de comanda frontend

Página:

```text
/comandas/[id]
```

Layout recomendado:

Desktop:

```text
┌────────────────────────────────────────────┐
│ Comanda #032        Mesa 4       João      │
├──────────────────────┬─────────────────────┤
│                      │                     │
│ Produtos / busca     │ Comanda atual       │
│                      │                     │
│ [Coca] [Água]        │ 2x Coca       12   │
│ [XBacon] [Fritas]    │ 1x XBacon      25  │
│                      │                     │
│                      │ Subtotal       37   │
│                      │                     │
│                      │ [Fechar comanda]    │
└──────────────────────┴─────────────────────┘
```

Objetivo:

adicionar item com poucos cliques.

---

# 112. Tablet

Tablet é prioridade alta.

Produtos como grid grande.

Botões com:

```text
mínimo ~44px área clicável
```

---

# 113. Modal de fechamento

Ao clicar:

```text
Fechar comanda
```

mostrar:

```text
Total
R$ 65,00

Forma de pagamento

[ Dinheiro ]
[ Pix ]
[ Débito ]
[ Crédito ]

+ Dividir pagamento

[ Confirmar fechamento ]
```

---

# 114. Impressão

Criar rota:

```text
/comandas/[id]/print
```

e:

```text
/vendas/[id]/print
```

Layout sem menu.

CSS:

```css
@media print {
  ...
}
```

Suportar:

```text
58mm
80mm
```

---

# 115. Offline

Não implementar offline completo no MVP.

Mas tratar falha de conexão corretamente.

Não mostrar venda como concluída antes do backend confirmar.

---

# 116. Optimistic UI

Pode utilizar para:

```text
ações visuais simples
```

Evitar optimistic UI em:

```text
fechamento
pagamento
estoque
caixa
```

Essas operações devem esperar confirmação real.

---

# 117. Loading states

Criar:

```text
Spinner
Skeleton
ButtonLoading
```

Botão:

```text
Fechar comanda
```

deve ficar desabilitado enquanto request estiver sendo processada.

---

# 118. Double click

Evitar duplicidade.

Frontend:

desabilitar botão após envio.

Backend:

idempotência.

As duas proteções são necessárias.

---

# 119. Testes de domínio

Criar testes para:

### Tab

```text
deve abrir comanda

deve adicionar item

deve recalcular subtotal

deve aplicar desconto

deve impedir desconto maior que total

deve impedir fechamento vazio

deve impedir fechar duas vezes
```

---

# 120. Testes de pagamento

```text
deve aceitar pagamento único

deve aceitar pagamento dividido

deve calcular troco

deve rejeitar pagamento insuficiente

deve rejeitar troco em PIX
```

---

# 121. Testes de estoque

```text
deve baixar estoque ao fechar venda

não deve baixar estoque ao adicionar item

deve rejeitar venda sem estoque

deve restaurar estoque ao cancelar venda

deve criar inventory movement
```

---

# 122. Testes multi-tenant

Obrigatórios.

Tenant A cria produto.

Tenant B tenta acessar UUID do produto.

Resultado:

```text
404
```

ou equivalente sem vazar existência.

Nunca retornar:

```text
403 produto pertence a outro tenant
```

se isso revelar informação.

---

# 123. Testes do caixa

```text
deve abrir caixa

não deve abrir segundo caixa

deve registrar venda

deve registrar sangria

deve registrar suprimento

deve calcular fechamento

deve calcular diferença
```

---

# 124. Testcontainers

Integration tests devem subir PostgreSQL real.

Evitar diferenças de comportamento entre H2 e PostgreSQL.

---

# 125. Dados de desenvolvimento

Criar profile:

```text
dev
```

Opcionalmente criar seed.

Tenant:

```text
GoUp Lanches Demo
```

Admin:

```text
admin@goup.local
```

Atendente:

```text
atendente@goup.local
```

Categorias:

```text
Lanches
Porções
Bebidas
```

Produtos:

```text
X-Bacon
25.00

Coca-Cola 350ml
6.00

Fritas Grande
28.00

Água
4.00
```

Mesas:

```text
1
2
3
4
5
```

---

# 126. Não colocar senha demo fixa em produção

Seeds somente:

```text
dev
test
```

Nunca production.

---

# 127. Sequência de implementação

Não construir telas aleatoriamente.

---

## FASE 1 — infraestrutura

Criar:

```text
projeto Spring Boot

PostgreSQL

Docker Compose

Flyway

exception handling

base entity

timestamps

UUID
```

Confirmar:

backend inicia.

Database conecta.

Migrations executam.

---

# 128. FASE 2 — autenticação

Criar:

```text
Tenant
User
RefreshToken

Spring Security
JWT
BCrypt

login
refresh
logout
me
```

Criar testes.

---

# 129. FASE 3 — frontend base

Criar:

```text
Next.js

layout

login

auth guard

sidebar

header

TanStack Query

API client
```

Dashboard ainda pode utilizar placeholders.

---

# 130. FASE 4 — produtos

Criar:

```text
Category

Product

CRUD

busca

filtros

estoque inicial
```

Frontend completo.

---

# 131. FASE 5 — mesas e clientes

Criar:

```text
Customer

RestaurantTable
```

CRUD.

---

# 132. FASE 6 — comandas

Criar:

```text
Tab

TabItem

abrir

adicionar item

editar quantidade

cancelar item

transferir mesa

desconto
```

Esta é a primeira grande feature.

Testar bem antes de avançar.

---

# 133. FASE 7 — estoque

Criar:

```text
InventoryMovement

entrada

ajuste

histórico

estoque baixo
```

---

# 134. FASE 8 — caixa

Criar:

```text
CashRegister

CashMovement

abrir

suprimento

sangria

consultar caixa
```

---

# 135. FASE 9 — fechamento

Criar:

```text
Sale

SaleItem

Payment

closeTab
```

Implementar toda transação.

Adicionar:

```text
locks
idempotência
auditoria
```

---

# 136. FASE 10 — histórico

Criar:

```text
vendas

detalhes venda

filtros

impressão
```

---

# 137. FASE 11 — dashboard

Implementar métricas reais.

---

# 138. FASE 12 — relatórios

Criar apenas relatórios definidos no MVP.

Não criar BI complexo.

---

# 139. FASE 13 — funcionários

CRUD de users para ADMIN.

---

# 140. FASE 14 — hardening

Revisar:

```text
segurança

multi-tenancy

locks

transactions

idempotência

logs

erros

performance

indexes

paginação
```

---

# 141. Regra para Codex

Não tentar implementar as 14 fases em um único passo.

Após cada fase:

```text
compilar backend

executar testes

executar frontend lint

executar frontend build

corrigir erros

somente depois seguir
```

---

# 142. Definition of Done por feature

Uma feature só está pronta quando:

```text
backend implementado

frontend implementado

validação implementada

controle de tenant aplicado

permissões aplicadas

tratamento de erro aplicado

testes principais criados

build funcionando
```

---

# 143. Regras de qualidade

Evitar:

```text
classes gigantes

services com centenas de métodos

controllers com regra de negócio

SQL espalhado

any no TypeScript

catch(Exception) genérico

magic numbers

duplicação

DTO retornando entity inteira
```

---

# 144. Lombok

Pode utilizar Lombok moderadamente para:

```text
@Getter
@Builder
@RequiredArgsConstructor
```

Evitar:

```text
@Data
```

em entidades JPA.

---

# 145. JPA

Evitar relacionamentos:

```text
EAGER
```

por padrão.

Preferir:

```text
LAZY
```

e buscar explicitamente o que precisar.

---

# 146. N+1

Monitorar queries.

Usar:

```text
fetch join
EntityGraph
projections
```

quando necessário.

Não solucionar todos os problemas antecipadamente, mas não ignorar N+1 evidente.

---

# 147. Cascade

Não utilizar:

```text
CascadeType.ALL
```

indiscriminadamente.

Definir cascades conscientemente.

Entidades financeiras não devem sumir em cascata.

---

# 148. Delete

Dados históricos:

```text
Sale
Payment
CashMovement
InventoryMovement
AuditLog
```

nunca devem possuir endpoint de delete no MVP.

---

# 149. Cancelamento

Financeiro deve preferir:

```text
cancel
reverse
```

ao invés de:

```text
delete
```

---

# 150. Estado financeiro imutável

Após uma venda ser COMPLETED:

não alterar:

```text
sale item
preço
quantidade
total
pagamento
```

diretamente.

Mudanças posteriores devem ser feitas através de:

```text
cancelamento
estorno
nova operação
```

---

# 151. Segurança adicional

Implementar headers adequados.

Considerar:

```text
Content-Security-Policy
X-Content-Type-Options
Referrer-Policy
```

principalmente no frontend/deploy.

---

# 152. Health Check

Criar:

```text
/actuator/health
```

Se usar Spring Actuator.

Não expor endpoints administrativos sensíveis publicamente.

---

# 153. Observabilidade futura

Preparar logs para futuramente utilizar:

```text
Grafana
Loki
Sentry
OpenTelemetry
```

Não precisa implementar tudo no MVP.

---

# 154. Backup

Produção deverá possuir backup automático do PostgreSQL.

Banco contém informações críticas do estabelecimento.

Nunca depender apenas do volume do container.

---

# 155. Deploy futuro

Arquitetura deve suportar:

Frontend:

```text
Vercel
```

ou container.

Backend:

```text
Railway
```

ou VPS/container.

Banco:

```text
PostgreSQL gerenciado
```

Não acoplar aplicação ao provedor.

---

# 156. Variáveis produção

Exemplo:

```text
SPRING_PROFILES_ACTIVE=prod

DATABASE_URL=

DATABASE_USERNAME=

DATABASE_PASSWORD=

JWT_SECRET=

APP_ALLOWED_ORIGINS=
```

---

# 157. README obrigatório

README deve explicar:

```text
pré-requisitos

como subir PostgreSQL

como iniciar backend

como iniciar frontend

como rodar migrations

como rodar testes

variáveis de ambiente

credenciais demo apenas do ambiente dev
```

---

# 158. Primeira execução

Fluxo esperado:

```bash
docker compose up -d
```

Depois:

```bash
cd backend
./mvnw spring-boot:run
```

Frontend:

```bash
cd frontend
npm install
npm run dev
```

---

# 159. Critério técnico final

O MVP deve conseguir executar este cenário com consistência:

```text
1. ADMIN faz login.

2. Abre caixa com R$200.

3. Cria uma comanda na Mesa 4.

4. Adiciona:
   2 Coca-Cola
   1 X-Bacon
   1 Fritas.

5. Outro terminal abre a mesma comanda.

6. Um funcionário adiciona Água.

7. Totais continuam consistentes.

8. Cliente solicita fechamento.

9. Total é calculado pelo backend.

10. Cliente paga:
    R$50 PIX
    restante em dinheiro.

11. Backend valida pagamento.

12. Backend valida estoque.

13. Backend bloqueia produtos necessários.

14. Backend gera venda.

15. Backend gera itens da venda.

16. Backend registra pagamentos.

17. Backend reduz estoque.

18. Backend gera movimentos de estoque.

19. Backend registra movimentos de caixa.

20. Backend fecha comanda.

21. Backend libera mesa.

22. Backend registra auditoria.

23. Toda operação é commitada.

24. Página exibe venda concluída.

25. Recibo pode ser impresso.

26. Dashboard é atualizado.

27. Histórico mostra venda.

28. Caixa mostra valores corretos.

29. Estoque mostra quantidades corretas.
```

Caso qualquer operação entre os passos financeiros falhe:

```text
ROLLBACK COMPLETO
```

---

# 160. Princípio mais importante

Não construir apenas telas bonitas.

O GoUp Comandas lida com:

```text
dinheiro

estoque

vendas

caixa

histórico
```

Portanto:

**consistência de dados é mais importante que conveniência de implementação.**

O frontend pode falhar.

Uma conexão pode cair.

O usuário pode clicar duas vezes.

Dois funcionários podem utilizar a mesma comanda.

Uma requisição pode chegar repetida.

Mesmo assim:

```text
vendas não podem duplicar

estoque não pode desaparecer

pagamentos não podem duplicar

comanda não pode fechar duas vezes

tenant não pode acessar dados de outro tenant
```

Esse deve ser o padrão técnico do projeto.

---

# 161. Instrução final para implementação

Comece exclusivamente pela:

```text
FASE 1 — infraestrutura
```

Não implemente o sistema inteiro nesta primeira execução.

Ao concluir a FASE 1:

1. mostre a estrutura criada;
2. informe migrations criadas;
3. informe configuração Docker;
4. execute testes/build disponíveis;
5. corrija todos os erros encontrados;
6. liste exatamente o que ficou pronto;
7. não avance automaticamente para a FASE 2.

Aguardar nova instrução antes da próxima fase.