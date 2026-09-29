---
name: GoUp Comandas
description: Estação operacional clara, rápida e confiável para atendimento.
colors:
  primary: "#7c3aed"
  primary-dark: "#5b21b6"
  primary-soft: "#ede9fe"
  operational-ground: "#f6f7fb"
  surface: "#ffffff"
  ink: "#111827"
  secondary-text: "#5f6b7a"
  border: "#e4e7ec"
  sidebar: "#171321"
  success: "#15803d"
  warning: "#b45309"
  danger: "#dc2626"
typography:
  display:
    fontFamily: "Geist, Arial, Helvetica, sans-serif"
    fontSize: "2.45rem"
    fontWeight: 700
    lineHeight: 1.1
    letterSpacing: "-0.035em"
  body:
    fontFamily: "Geist, Arial, Helvetica, sans-serif"
    fontSize: "0.93rem"
    fontWeight: 400
    lineHeight: 1.5
  label:
    fontFamily: "Geist, Arial, Helvetica, sans-serif"
    fontSize: "0.78rem"
    fontWeight: 650
rounded:
  small: "8px"
  medium: "12px"
  large: "16px"
spacing:
  compact: "8px"
  control: "12px"
  section: "24px"
  page: "44px"
components:
  button-primary:
    background: "{colors.primary}"
    color: "{colors.surface}"
    borderRadius: "{rounded.small}"
    padding: "0 16px"
    fontWeight: 700
  input:
    background: "{colors.surface}"
    color: "{colors.ink}"
    borderColor: "#d0d5dd"
    borderWidth: "1px"
    borderRadius: "{rounded.small}"
    padding: "0 14px"
  nav-active:
    background: "#2d233f"
    color: "{colors.surface}"
    borderRadius: "10px"
    padding: "0 12px"
---

# Design System: GoUp Comandas

## Overview

**Creative North Star: "Estação de Serviço"**

O sistema se comporta como um posto de atendimento bem organizado: controles previsíveis, leitura curta e sinais operacionais visíveis. A identidade aparece no trilho escuro, no roxo GoUp e nos estados sem disputar atenção com o trabalho.

Desktop privilegia densidade e comparação. Tablet e celular reorganizam a mesma informação sem reduzir alvos de toque ou esconder ações essenciais.

**Key Characteristics:**

- Campo claro com trilho operacional escuro.
- Uma ação roxa dominante por contexto.
- Estados semânticos diretos.
- Números tabulares e hierarquia compacta.

## Colors

Paleta fria e contida; roxo identifica seleção e ação, não decoração.

### Primary

- **Roxo de Comando:** ação primária, foco de navegação e progresso.
- **Roxo Profundo:** superfícies de marca e hover principal.
- **Lavanda de Contexto:** avatar, ícones e estados selecionados suaves.

### Neutral

- **Piso Operacional:** fundo contínuo das áreas autenticadas.
- **Bancada Branca:** formulários, painéis e métricas.
- **Tinta de Serviço:** títulos, totais e informações críticas.
- **Trilho Noturno:** navegação persistente no desktop.

### Named Rules

**The One Command Rule.** Cada contexto mostra uma ação roxa dominante; ações secundárias permanecem neutras.

**The Signal Rule.** Verde, âmbar e vermelho comunicam estado. Essas cores não decoram superfícies neutras.

## Typography

**Display Font:** Geist (com Arial, Helvetica e sans-serif)
**Body Font:** Geist (com Arial, Helvetica e sans-serif)

**Character:** Uma única família reduz ruído e mantém textos, valores e controles coerentes durante operação rápida.

### Hierarchy

- **Display** (700, até 2.45rem, 1.1): saudação e mensagem principal do login.
- **Headline** (700, 2rem, 1.15): título de autenticação.
- **Title** (700, 1rem): cabeçalhos de painéis e rotas.
- **Body** (400, 0.93rem, 1.5): instruções e contexto.
- **Label** (650, 0.78rem): campos, métricas e navegação auxiliar.

### Named Rules

**The Fast Scan Rule.** Valores usam numerais tabulares; rótulos permanecem menores e nunca competem com o dado.

## Layout

No desktop, sidebar fixa de 252px sustenta o shell e o conteúdo ocupa uma coluna fluida com até 1500px. O dashboard usa faixa contínua de métricas, grade principal assimétrica e resumo horizontal. Abaixo de 1024px, sidebar vira painel temporário. Abaixo de 700px, métricas, listas e pagamentos empilham em uma coluna.

Controles interativos mantêm pelo menos 44px. Espaçamento parte de 8px e cresce para 12px, 24px e 44px conforme muda a hierarquia.

## Elevation & Depth

Profundidade é baixa e funcional. Bordas separam painéis em repouso; sombra difusa aparece no shell, ações primárias e superfícies que precisam destacar-se do fundo.

### Shadow Vocabulary

- **Ambient Low** (`0 1px 2px rgb(16 24 40 / 5%)`): painéis e faixas de conteúdo.
- **Action Lift** (`0 6px 16px rgb(91 33 182 / 18%)`): botão primário.
- **Shell Separation** (`8px 0 30px rgb(20 13 29 / 8%)`): sidebar sobre o campo operacional.

### Named Rules

**The Flat-at-Rest Rule.** Use borda ou sombra leve. Não combine borda forte com elevação pesada.

## Shapes

Controles usam cantos de 8px. Elementos compactos e avatares usam 9–11px. Painéis usam 16px. Pills ficam reservadas a status e metadados curtos.

## Components

### Buttons

- **Shape:** retângulo suavemente curvo (8–10px), altura mínima de 44px.
- **Primary:** roxo de comando, texto branco e peso 700.
- **Hover / Focus:** roxo profundo, leve elevação e foco lavanda visível.
- **Ghost:** fundo transparente; superfície semântica aparece no hover.

### Chips

- **Style:** pill compacta, fundo semântico suave e texto mais escuro da mesma família.
- **State:** verde para aberta, âmbar para pagamento e vermelho para erro ou perigo.

### Cards / Containers

- **Corner Style:** 16px.
- **Background:** bancada branca sobre piso operacional.
- **Shadow Strategy:** sombra ambiente baixa.
- **Border:** 1px em cinza frio.
- **Internal Padding:** 16–26px conforme densidade.

### Inputs / Fields

- **Style:** superfície branca, borda cinza e raio de 8px; altura de 48px.
- **Focus:** borda roxa com anel lavanda de 3px.
- **Error / Disabled:** borda vermelha para erro; opacidade e cursor explícitos quando desabilitado.

### Navigation

Sidebar escura usa texto lavanda-cinza. Hover recebe superfície branca translúcida; item ativo recebe violeta carvão, texto branco e indicador roxo. No mobile, menu abre como painel com backdrop.

### Metric Strip

Uma única superfície agrupa métricas separadas por divisores. No celular, métricas empilham com divisores horizontais.

## Do's and Don'ts

### Do:

- **Do** reserve roxo saturado para ação, seleção e progresso.
- **Do** mantenha estados legíveis por texto e cor.
- **Do** preserve 44px em todos os alvos de toque.
- **Do** identifique dados simulados ou ainda não conectados à API.

### Don't:

- **Don't** crie uma segunda linguagem de botão para outra feature.
- **Don't** use pills como recipiente genérico.
- **Don't** esconda ações operacionais essenciais no hover.
- **Don't** reduza a sidebar móvel sem backdrop e botão de fechamento.
