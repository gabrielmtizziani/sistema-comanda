---
version: 1
slug: "frontend-src-app-dashboard-plataforma-page-tsx"
primary_target: "frontend/src/app/(dashboard)/plataforma/page.tsx"
related_targets: ["frontend/src/features/platform/platform-view.tsx"]
---

# Plataforma GoUp

Escopo: `/plataforma`. Modo Operate. Uso exclusivo do SUPER_ADMIN para criar estabelecimentos, controlar acesso e recuperar a senha de um ADMIN.

## Direction contract

THESIS: Uma mesa de controle de contas; cada estabelecimento mostra claramente quem administra e se consegue acessar o sistema.

OWN-WORLD: A Estação de Serviço existente — piso cinza frio, bancada branca, trilho escuro, roxo GoUp para criar, verde para ativo e vermelho para bloqueado.

STORY: O SUPER_ADMIN cria estabelecimento e primeiro ADMIN em uma ação; encontra contas pela lista; confirma bloqueios sem perder dados; reativa ou redefine a senha quando necessário.

FIRST VIEWPORT: Título e ação única de criação acima de uma tabela comparável com estabelecimento, administrador e estado. O formulário abre em linha, sem modal; a confirmação de bloqueio acontece junto da conta afetada.

FORM: Extensão code-led, sem novo conceito visual porque a tarefa e a identidade já estão definidas. Interação principal: criar e bloquear com feedback explícito; mudanças são refletidas na mesma lista.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
