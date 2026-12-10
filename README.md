# GoUp Comandas

Sistema web de comandas para lanchonetes, bares e pequenos restaurantes. Cobre o atendimento completo: abrir a comanda, lançar produtos, dividir o pagamento, baixar o estoque e fechar o caixa.

É um projeto full stack com API em Java e Spring Boot, interface em Next.js e banco PostgreSQL. Um mesmo sistema atende vários estabelecimentos, cada um com seus dados isolados.

![Dashboard com métricas do dia, comandas recentes, estoque baixo e formas de pagamento](docs/images/dashboard.png)

![Tela de login](docs/images/login.png)

*Telas de uma versão inicial da interface, com dados fictícios.*

## Funcionalidades

- **Comandas e mesas:** abertura, itens com observação, transferência de mesa, descontos e reabertura antes do pagamento.
- **Pagamento:** divisão entre dinheiro, Pix e cartão, com cálculo de troco.
- **Caixa:** abertura, suprimento, sangria e fechamento com conferência do dinheiro contado.
- **Estoque:** entradas, ajustes, histórico de movimentações e alerta de estoque baixo.
- **Vendas e relatórios:** histórico com filtros, cancelamento com estorno, faturamento, ticket médio e produtos mais vendidos.
- **Impressão:** comanda, parcial e comprovante não fiscal em bobinas de 58 ou 80 mm.
- **Acessos:** atendente, administrador do estabelecimento e administrador da plataforma.

## Decisões técnicas

- **Isolamento por estabelecimento:** o estabelecimento vem do usuário autenticado, nunca de um valor enviado pelo navegador.
- **Fechamento em uma transação:** venda, pagamentos, estoque, caixa e mesa mudam juntos ou nada muda.
- **Sem venda duplicada:** o fechamento exige uma `Idempotency-Key`; repetir a requisição devolve o mesmo resultado.
- **Concorrência:** bloqueio pessimista nas operações críticas e controle de versão nas entidades.
- **Valores calculados no backend:** itens guardam nome e preço do momento do pedido, então mudar um preço não altera vendas antigas.
- **Sessão:** JWT de curta duração em memória e refresh token rotativo em cookie `HttpOnly` e `SameSite=Strict`, salvo no banco só como hash.
- **Proteção do login:** senhas com BCrypt, limite de tentativas e bloqueio temporário da conta.

## Tecnologias

| Camada | Tecnologias |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Security, Spring Data JPA, Flyway |
| Frontend | Next.js 16, React 19, TypeScript, TanStack Query, React Hook Form, Zod |
| Banco | PostgreSQL 17 |
| Testes | JUnit e Testcontainers |
| Infraestrutura | Docker |

## Como rodar

Você precisa de Java 21, Node.js 22 e Docker.

**1. Configure o ambiente**

```bash
cp .env.example .env
```

Gere um segredo e cole o resultado em `JWT_SECRET`, no `.env`. O backend não inicia sem ele.

```bash
openssl rand -hex 32
```

**2. Suba o banco**

```bash
docker compose up -d postgres
```

**3. Inicie o backend**

```bash
cd backend
SPRING_PROFILES_ACTIVE=dev sh mvnw spring-boot:run
```

**4. Em outro terminal, inicie o frontend**

```bash
cd frontend
cp .env.example .env.local
npm ci
npm run dev
```

Acesse `http://localhost:3000` e entre com `admin@goup.local` e a senha `admin123`. Essa conta só é criada no profile `dev`, que não deve ser usado em produção.

## Testes

Os testes de integração sobem um PostgreSQL temporário, então o Docker precisa estar ativo.

```bash
cd backend
sh mvnw test
```

## Documentação

- [Documentação técnica](docs/documentacao-tecnica.md): endpoints, regras de negócio, migrations, variáveis e deploy.
- [MVP](MVP.md): escopo funcional.
- [Especificação](ESPEC-V2.md): arquitetura e modelo de dados.

## Autor

Gabriel de Melo Tizziani, [@gabrielmtizziani](https://github.com/gabrielmtizziani) no GitHub.
