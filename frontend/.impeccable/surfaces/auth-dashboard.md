# Auth and dashboard shell

## THESIS

Uma estação de atendimento: rápida para escanear, discreta quando o usuário está trabalhando e precisa nos estados operacionais.

## OWN-WORLD

- Campo operacional branco e cinza frio.
- Trilho lateral em carvão-violeta, inspirado no posto de atendimento do salão.
- Roxo GoUp reservado para seleção e ação primária.
- Status usam verde, âmbar e vermelho sem decoração extra.
- Geist mantém números, rótulos e ações legíveis em alta densidade.

## STORY

Login apresenta produto e credenciais sem distração. Após autenticação, shell mantém navegação fixa, contexto do usuário e acesso rápido à nova comanda. Dashboard oferece leitura curta: movimento, comandas recentes, estoque baixo e pagamentos.

## FIRST VIEWPORT

Desktop mostra toda a estação: navegação, resumo diário e listas operacionais. Celular mantém header compacto, ação primária e métricas empilhadas; sidebar vira painel temporário.

## FORM

- Concept seed: `be682c2f`.
- Implementação code-first nesta sessão; preferência não persistida.
- Alvos de toque com no mínimo 44 px.
- Movimento restrito a estados de hover, menu e carregamento.
- Métricas financeiras vêm da API da Fase 11; para atendentes, o dashboard mostra apenas contexto operacional.
