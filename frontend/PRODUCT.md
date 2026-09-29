# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

Administradores e atendentes de lanchonetes, bares, pesqueiros, conveniências e pequenos restaurantes. Usam o sistema durante a operação, principalmente em desktop e tablet, para atender com rapidez sem precisar entender tecnologia.

## Product Purpose

GoUp Comandas centraliza comandas, mesas, produtos, estoque, pagamentos, vendas e caixa. O fluxo principal deve permitir abrir uma comanda, adicionar produtos, receber o pagamento e fechar com poucos cliques.

## Positioning

Operação simples e rápida com consistência financeira, histórico e isolamento por estabelecimento desde o início.

## Operating Context

Uso frequente em balcão e salão, inclusive em horários de pico. Tablet e desktop são prioritários; celular também deve funcionar. A interface deve suportar alvos de toque com pelo menos 44 px e feedback imediato.

## Capabilities and Constraints

- Next.js, TypeScript, App Router, TanStack Query, React Hook Form e Zod.
- Backend REST sob `/api/v1`.
- Access token JWT curto; refresh token em cookie HttpOnly.
- Papéis `SUPER_ADMIN` (plataforma), `ADMIN` e `ATTENDANT` (estabelecimento); autorização final pertence ao backend.
- Dados e valores oficiais sempre vêm do backend.
- Fase 3 inclui login, proteção de rotas, shell administrativo, sidebar, header, cliente de API e dashboard ilustrativo.
- Português do Brasil é o idioma da interface.

## Brand Commitments

- Nome: GoUp Comandas.
- Voz: direta, profissional e simples.
- Cor primária: `#7C3AED`; primária escura: `#5B21B6`.
- Fundo: `#F8FAFC`; superfície: `#FFFFFF`.
- Sucesso: `#16A34A`; alerta: `#F59E0B`; perigo: `#DC2626`.

## Evidence on Hand

- Requisitos funcionais: `../MVP.md`.
- Especificação técnica e fases: `../ESPEC-V2.md`.
- Nenhum logotipo gráfico, fotografia, depoimento ou dado comercial foi fornecido. Não fabricar esses materiais.

## Product Principles

1. Velocidade operacional.
2. Simplicidade para usuários não técnicos.
3. Confiabilidade de valores, estoque e pagamentos.
4. Segurança e isolamento multi-tenant.
5. Feedback claro para cada ação.

## Accessibility & Inclusion

Interface responsiva, navegação por teclado, foco visível, contraste legível e alvos de toque de pelo menos 44 px.
