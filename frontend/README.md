# NexaBank — Frontend

React 18 · Vite · TypeScript · TailwindCSS · Zustand · React Hook Form · Recharts

## Pages
| Route | Page |
|---|---|
| `/login` | Login with JWT auth |
| `/register` | 2-step registration with PAN/Aadhar |
| `/dashboard` | Balance overview, sparkline chart, quick actions |
| `/accounts` | Account cards with masked numbers, open new account |
| `/transactions` | Paginated table, fund transfer modal |
| `/payments` | UPI/card payments, payment history |
| `/loans` | EMI calculator, loan application, amortization schedule |
| `/statements` | Generate & download PDF statements |
| `/settings` | Profile, change password, 2FA, notification toggles |

## Features
- JWT auto-refresh with retry queue — transparent to users
- Protected routes redirect to `/login` when unauthenticated
- Optimistic UI with `useApi` / `useAsyncAction` hooks
- Zod form validation on all forms
- Tailwind design system: navy/gold theme, Playfair Display + DM Sans fonts
- Responsive layout (sidebar collapses on mobile)

## Setup

```bash
cp .env.example .env
npm install
npm run dev        # http://localhost:3001
```

Point `VITE_API_URL` at your running API Gateway (default: `http://localhost:8080/api`).

## Connect to Backend

Make sure the Spring API Gateway is running:
```bash
cd ../banking-microservices
docker-compose up -d
```

The Vite dev server proxies `/api/*` → `http://localhost:8080` automatically.
