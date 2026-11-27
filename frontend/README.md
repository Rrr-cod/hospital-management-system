# SwasthyaHMS — Frontend Web App (React 18 + TypeScript + Ant Design + Vite)

Commercial multi-tenant Hospital & Clinic Management UI featuring RBAC navigation, `en`/`hi`/`mr` localization, Recharts executive analytics, and a dedicated Patient Self-Service Portal (`/portal`).

## Tech Stack
- React 18, TypeScript (strict), Vite 5
- Ant Design v5, Recharts
- TanStack Query v5, Zustand (in-memory access token)
- React Hook Form + Zod, `react-i18next`, Axios

## Scripts
```bash
npm install
npm run dev      # Dev server on http://localhost:5173 (proxies /api -> localhost:8080)
npm run build    # TypeScript check + production bundle
npm test         # Vitest unit tests
```
