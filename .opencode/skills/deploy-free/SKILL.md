---
name: deploy-free
description: Use when deploying or debugging the free MagnetixDIAN deploy (Cloudflare Workers + Render free + Supabase free) — frontend no carga, backend caído/health 000, login falla en producción, CORS, migraciones Flyway en Supabase o pooler IPv4. Keywords: deploy, Render, Cloudflare, Workers, wrangler, Supabase, pooler, CORS, Render pausado, producción.
---

# Deploy gratuito de MagnetixDIAN

Arquitectura: **Cloudflare Worker** (sirve el SPA y proxya `/api` → Render) + **Render free** (backend Spring Boot) + **Supabase free** (PostgreSQL). Guía completa: `docs/DEPLOY-FREE.md`.

## URLs

- Frontend: `https://magnetixdian.hbarbetti-ing.workers.dev`
- Backend: `https://magnetixdian-backend.onrender.com`
- Supabase ref: `bzkiibkvvmkghgeohugq` (Session pooler IPv4: `aws-0-<REGION>.pooler.supabase.com:5432`, user `postgres.<ref>`)

## Cómo se dispara

- `push` a `main` → el hook `[build]` de `wrangler.toml` (`cwd = "frontend"`, `pnpm install --frozen-lockfile && pnpm run build`) reconstruye el **Worker**.
- El mismo push → **Render** auto-despliega el backend.
- **No** toques el build command del Worker en la UI de Cloudflare: vive en `wrangler.toml`.

## Síntomas y causas típicas

| Síntoma | Causa | Solución |
|---|---|---|
| `curl` a Render `health=000` (TCP conecta, TLS nunca responde) | Proyecto Render **pausado** (free tier) | Dashboard Render → **Resume project** |
| Deploy "failed" en Render | Push mientras el proyecto estaba pausado | Resume y vuelve a pushear (deploy previo sigue sirviendo) |
| Login falla en prod | `CORS_ORIGINS` sin el dominio del Worker | Render env `CORS_ORIGINS=https://magnetixdian.hbarbetti-ing.workers.dev,https://magnetixdian.pages.dev` |
| Backend arranca pero falla migración | Flyway contra `public` ocupado | `baseline-on-migrate` activo; si cambias V1–V5: `docker compose down -v` local y redeploy |
| No conecta a Supabase desde Render | Conexión directa es **IPv6-only** | Usar **Session pooler (IPv4)** |

El bundle del Worker **no** contiene `onrender.com`: la app usa `/api` relativo vía el proxy del Worker (CORS no interviene en login mismo-origen).

## Verificación rápida

```bash
curl -s --max-time 30 -o /dev/null -w "%{http_code}\n" https://magnetixdian-backend.onrender.com/actuator/health
# 200 = OK; 000 = pausado/durmiendo/redeployando
```

Login de humo: `admin` / `admin123` → luego `GET /api/auth/me` debe devolver `empresaId`.

## Reglas

- **Nunca** commitear `.env` ni secretos; van como env vars en Render.
- Render free duerme a los ~15 min (cold start en la primera request).
- Backend Render corre con JVM `-Xmx256m` (`backend/Dockerfile.render`).
- El deploy de GoDaddy (ZIP) es del proyecto **inpoga**, no aplica aquí.
