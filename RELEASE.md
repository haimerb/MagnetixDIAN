# Release notes — MagnetixDIAN

## v1.0.0 — 2026-12-19 (primer release en infraestructura AWS free tier)

### Infraestructura (costo $0/mes, capa gratuita AWS)

| Ambiente | Frontend | Backend | Base de datos |
|---|---|---|---|
| **PROD** | https://main.d1uyocn61ho6oc.amplifyapp.com | Elastic Beanstalk `magnetixdian-staging-env` (t3.micro single instance) + Cloudflare Worker `https://magnetixdian-prod.hbarbetti-ing.workers.dev` | Supabase (prod) |
| **STAGING** | https://staging.d1uyocn61ho6oc.amplifyapp.com | Misma instancia EB + Worker `https://magnetixdian-staging.hbarbetti-ing.workers.dev` | RDS staging + Supabase (comparte API) |
| **DEV** | https://magnetixdian.hbarbetti-ing.workers.dev (Cloudflare Worker) | Render | Supabase (prod) |

- Deploy backend: imagen Docker en ECR (`magnetixdian-backend:latest`), versiones EB `v1`–`v6` en S3.
- Deploy frontend: push a `staging`/`main` dispara builds de Amplify automáticamente.
- HTTPS del backend: Cloudflare Worker proxy (`/api/*` → EB); cron keep-alive `*/5`.
- Flyway: V1–V55 aplicadas (V36 restaurada; V55 crea tablas ERP faltantes).
- Secretos: en variables de entorno de EB (nunca en el repo).

### Correcciones principales en este release

- **auth**: NPE al emitir refresh token (`Map.of` con `empresaActualId=null`) — el login fallaba desde el PR #400.
- **auth**: sesión inicial síncrona desde el token; un reload en `/app/*` ya no cierra la sesión.
- **e2e**: suite completa 37/37 (mockApi con `route.fallback()`, service workers bloqueados en tests, mocks por método HTTP).
- **CI**: E2E bloqueante dentro de `required-checks` (ya sin `continue-on-error`).
- **amplify.yml**: buildspec válido (el YAML duplicado rompía todos los builds).
- **catálogos DIAN**: claves duplicadas eliminadas (`05`, `2131`, `R-99-PN`→`R-98-PN`).

### Deuda conocida

- `SPRING_JPA_HIBERNATE_DDL_AUTO=update` activo: generar migración V56 con el diff real del esquema y volver a `validate`.
- Staging y prod comparten la única instancia free tier; aislar requiere una segunda instancia (~$7.5/mes).
- `WOMPI_EVENTS_SECRET`/`MERCADOPAGO_WEBHOOK_SECRET` de EB son random: actualizar si se configuran webhooks reales.
