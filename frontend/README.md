# GoUp Comandas — Frontend

Frontend operacional em Next.js, TypeScript e App Router.

## Desenvolvimento

```powershell
Copy-Item .env.example .env.local
npm ci
npm run dev
```

Acesse `http://localhost:3000`. O backend deve estar disponível em `NEXT_PUBLIC_API_URL`.

## Estrutura

```text
src/
├── app/          rotas e layouts
├── components/   layout, providers e UI compartilhada
├── features/     autenticação e módulos de negócio
├── lib/          cliente HTTP e infraestrutura
└── types/        contratos TypeScript
```

## Autenticação

- Access token mantido somente em memória.
- Refresh token enviado automaticamente pelo cookie HttpOnly.
- Renovação única para requisições concorrentes.
- Rotas administrativas protegidas pelo `AuthGuard`.
- Logout limpa token, usuário e cache do TanStack Query.

## Validação

```bash
npm run lint
npm run build
```
