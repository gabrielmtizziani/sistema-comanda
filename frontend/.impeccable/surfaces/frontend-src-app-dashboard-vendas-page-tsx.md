---
version: 1
slug: "frontend-src-app-dashboard-vendas-page-tsx"
primary_target: "frontend/src/app/(dashboard)/vendas/page.tsx"
related_targets: ["frontend/src/app/(dashboard)/vendas/[id]/page.tsx"]
---

# Histórico de vendas

Escopo: `/vendas` e `/vendas/[id]`. Modo Operate. ADMIN consulta o histórico; o atendente pode abrir apenas o comprovante da venda que concluiu.

## Direction contract

THESIS: Uma trilha financeira verificável, não uma coleção de cards; localizar, conferir e imprimir uma venda deve ser direto.

OWN-WORLD: Bancada branca, tabelas legíveis, roxo GoUp só em ações, status por texto e cor, numerais tabulares.

STORY: O administrador filtra por data, número, pessoa, forma e estado; abre a venda e verifica itens, pagamentos e cancelamento. O comprovante não fiscal elimina o chrome na impressão.

FIRST VIEWPORT: Faixa de filtros acima de tabela compacta e paginada; cada linha deixa número, horário, contexto, valor, forma e estado imediatamente comparáveis. Detalhe começa pelo número e total, segue com itens e pagamentos.

FORM: Extensão code-led da Estação de Serviço; filtros rápidos Hoje/Ontem/7/30 dias são a interação principal. Sem conceito visual novo.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
