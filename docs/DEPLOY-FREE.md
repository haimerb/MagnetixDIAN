# Deploy gratuito — Cloudflare Workers + Render + Supabase

Arquitectura de **costo cero**:

```
Navegador → Cloudflare Worker (SPA + proxy /api + PWA + keep-alive)
                         │
                         ▼
              Render free (Spring Boot, JVM -Xmx256m)
                         │
                         ▼
        Supabase free (PostgreSQL 16, Session pooler IPv4)
```

La URL del frontend desplegado es `https://magnetixdian.hbarbetti-ing.workers.dev`
(o, en otra cuenta, `https://magnetixdian.<cuenta>.workers.dev`; también
`https://magnetixdian.pages.dev`). Backend: `https://magnetixdian-backend.onrender.com`.

## 1. Base de datos (Supabase)

1. Crear proyecto free en la región deseada.
2. Usar **Session pooler (IPv4)**: `aws-0-<REGION>.pooler.supabase.com:5432`,
   usuario `postgres.<ref>`. La conexión directa es IPv6-only y no funciona desde Render.
3. `DB_URL` debe incluir `?sslmode=require`. Flyway usa `baseline-on-migrate=true` porque
   el schema `public` ya existe.
4. No commitear contraseñas: `DB_PASSWORD` se configura como secreto en Render.

## 2. Backend (Render)

1. New → Blueprint → seleccionar `render.yaml`.
2. Completar los secretos marcados `sync: false`. **No** usar valores de ejemplo.
3. `SEGURIDAD_FAIL_FAST=true`: la aplicación falla al arrancar si falta cualquiera de:

   | Variable | Uso |
   | --- | --- |
   | `JWT_SECRET` | Firma de tokens (base64 de 64 bytes) |
   | `CRYPTO_KEY` | Cifrado AES-GCM de credenciales/tokens (32 bytes) |
   | `CRYPTO_KEY_ID` | Identificador de la clave activa (p. ej. `primary`) |
   | `FRONTEND_URL` | Enlaces de correo y invitaciones |
   | `WOMPI_EVENTS_SECRET` | Firma de webhooks de Wompi |
   | `MERCADOPAGO_WEBHOOK_SECRET` | Firma de webhooks de MercadoPago |

4. Rotación de claves: mantener `CRYPTO_KEY` anterior en `CRYPTO_EXTRA_KEYS` con otro
   `CRYPTO_KEY_ID` (formato `id=secreto,id2=secreto2`). Los valores cifrados con `enc:`
   y `enc:v2:` siguen siendo legibles. **Nunca regenerar `CRYPTO_KEY` sin conservar la anterior.**
   Para JWT: fijar `JWT_KEY_ID` y poner las claves anteriores en `JWT_EXTRA_KEYS` como
   **JSON objeto** `{"kid":"base64secret"}` (vacío → `{}`); así los tokens con `kid` anterior
   siguen válidos hasta expirar.
5. `PAGOS_EXIGIR_FIRMA_WEBHOOK=true` e `INTEGRACIONES_EXIGIR_FIRMA_WEBHOOK=true` (fail-closed).
   No se permite pasarela `SIMULADO` ni secretos de ejemplo en producción: la app no arranca.
6. `CORS_ORIGINS` debe incluir `https://magnetixdian.hbarbetti-ing.workers.dev`
   (o `https://magnetixdian.<cuenta>.workers.dev` en otra cuenta) y
   `https://magnetixdian.pages.dev` (el worker ya los incluye por defecto en `SecurityConfig`).
7. Healthcheck: `GET /actuator/health`.

## 3. Frontend (Cloudflare Worker)

`wrangler.toml` compila Vite (`pnpm install --frozen-lockfile && pnpm run build`), sirve
`frontend/dist` y `worker.js`:

- `/api/*` se proxya a `BACKEND_ORIGIN` (Render).
- Rutas cliente devuelven `index.html` (`not_found_handling = single-page-application`).
- `run_worker_first` garantiza cabeceras propias para `/manifest.webmanifest`, `/sw.js`, `/sw-*.js` e `/icon.svg`.

| Ruta | Content-Type | Cache-Control |
| --- | --- | --- |
| `/sw.js`, `/sw-*.js` | `application/javascript; charset=utf-8` | `no-cache, no-store, must-revalidate` + `Service-Worker-Allowed: /` |
| `/manifest.webmanifest` | `application/manifest+json; charset=utf-8` | `public, max-age=3600` |
| `/icon.svg` | `image/svg+xml` | `public, max-age=86400` |

### Invalidación del service worker

- `frontend/public/sw.js` usa `const CACHE = 'magnetixdian-__CACHE_VERSION__'`.
- En cada deploy, `deploy.yml` usa `cloudflare/wrangler-action@v4` con Wrangler 4
  y la entrada `vars: SW_VERSION`, enlazada al SHA del commit; equivale a
  `wrangler deploy --var SW_VERSION:<sha>`.
- El workflow verifica que `/sw.js` devuelva `magnetixdian-<sha>` antes de marcar el deploy como verde.
- `frontend/src/main.tsx` registra el SW en `/sw-<hash-del-bundle>.js`; el Worker
  sirve el mismo asset en esa ruta y en `/sw.js`, de modo que la URL cambia en cada build.
- `worker.js` sustituye el placeholder por ese SHA; si no está disponible, usa el
  ETag de `index.html` o el hash `index-<hash>.js` del bundle, que cambia en cada
  build, y responde sin cachear el SW.
- Al activarse, el SW elimina las cachés `magnetixdian-*` anteriores y toma el control.

## 4. Variables de entorno

Plantilla completa: [`.env.example`](../.env.example). Grupos:

- **BD/servidor:** `DB_URL`, `DB_USER`, `DB_PASSWORD`, `SERVER_PORT`, `UPLOAD_DIR`.
- **Seguridad:** `JWT_SECRET`, `JWT_KEY_ID`, `JWT_EXTRA_KEYS`, `CRYPTO_KEY`, `CRYPTO_KEY_ID`, `CRYPTO_EXTRA_KEYS`,
  `SEGURIDAD_FAIL_FAST`, `AUTH_EXPOSE_TOKEN=false`, `CORS_ORIGINS`, `FRONTEND_URL`.
- **Pagos:** `WOMPI_PUBLIC_KEY`, `WOMPI_INTEGRITY_SECRET`, `WOMPI_EVENTS_SECRET`,
  `WOMPI_API_TOKEN`, `WOMPI_API_URL`, `WOMPI_QR_POLL_ATTEMPTS=10`,
  `WOMPI_QR_POLL_INTERVAL_MS=500`, `WOMPI_BREB_QR_SANDBOX_STATUS=APPROVED` (solo sandbox),
  `MERCADOPAGO_ACCESS_TOKEN`, `MERCADOPAGO_WEBHOOK_SECRET`,
  `PAGOS_EXIGIR_FIRMA_WEBHOOK=true`, `PAGOS_WEBHOOK_TOLERANCE_SECONDS=300`.
- **DIAN:** `DIAN_URL_HABILITACION`, `DIAN_URL_PRODUCCION`, timeouts,
  `DIAN_CATALOGO_*`. Los tokens de usuario y certificados **no** son variables de entorno:
  se cifran por empresa.
- **Correo/PWA/observabilidad:** `MAIL_*`, `BRANDING_*`, `WHATSAPP_*`, `SENTRY_DSN`.
- **Frontend:** `VITE_API_BASE_URL=/api`, `VITE_SENTRY_DSN`.

## 5. CI y deploy automático

Checks requeridos en pull request: `backend`, `frontend`, `e2e`, `seguridad` y
`required-checks`. El job `seguridad` ejecuta `git diff --check`, gitleaks (con `--redact`,
sin secretos en logs) y `mvn -q clean package`. `frontend` ejecuta
`pnpm run lint -- --max-warnings=0` y `pnpm run build`.

`deploy.yml` (push a `main`) **falla** si falta `CLOUDFLARE_API_TOKEN`,
`CLOUDFLARE_ACCOUNT_ID` o `RENDER_DEPLOY_HOOK`; nunca publica verde. Tras el deploy espera
a que `/actuator/health` devuelva `"status":"UP"`; si el backend no arranca por secretos
faltantes, el workflow falla.

Secretos en GitHub → Settings → Secrets and variables → Actions:

| Secreto | Uso |
| --- | --- |
| `CLOUDFLARE_API_TOKEN` | Deploy del Worker |
| `CLOUDFLARE_ACCOUNT_ID` | Cuenta de Cloudflare |
| `RENDER_DEPLOY_HOOK` | Disparar deploy en Render |
| `GITLEAKS_LICENSE` | Solo si el repo pertenece a una organización |

El keep-alive (`.github/workflows/keep-alive.yml` y el cron del worker cada 5 min) mitiga el
sleep del plan free; **no es un SLA**.

## 6. Checklist de habilitación PT

1. Resolución de habilitación vigente, prefijo y rangos aprobados.
2. `softwareId` y `testSetId` aprobados en habilitación.
3. Certificado PKCS#12 vigente por empresa (cifrado en BD).
4. Emisiones de prueba en el entorno de habilitación y notificación al adquirente.
5. Plan con soporte para facturación a terceros (`PT_MAGNETIXDIAN` / `PT_EXTERNO`).
6. Webhooks de pago con firma activa y secretos presentes antes de habilitar el cobro.

### Desbloqueo de emisión en producción

- `TEST_SET_APROBADO` habilita el switchover; solo `PRODUCCION` permite emitir.
- El switchover se confirma con `APRUEBO_SWITCHOVER` y queda en `evento_auditoria`.
- Con `SEGURIDAD_FAIL_FAST=true`, no se permite canal `SIMULADO`: exija certificado DIAN,
  WSDL oficiales y URLs reales de habilitación/producción.
- Paso a paso para el usuario: [MANUAL-USUARIO.md](MANUAL-USUARIO.md#checklist-para-desbloquear-la-emisión).

## 7. Límites honestos

- La exógena se valida con **XSD local**; no se ofrece prevalidación oficial de la DIAN.
- La generación automática / aceptación tácita y los reintentos son mitigaciones, no garantía.
- Ningún secreto, token de DIAN ni certificado se guarda en el repositorio ni en variables del worker.

## 8. Backups

### Staging — RDS `magnetixdian-staging-db`

- Snapshots automáticos diarios. En el free tier el almacenamiento de backups es gratuito
  hasta el 100% del storage aprovisionado (20 GB).
- Retención actual: **1 día** (`BackupRetentionPeriod=1`). Recomendar subirla a 7 días sin
  costo adicional (cambio en línea, sin reboot):

  ```bash
  aws rds modify-db-instance --db-instance-identifier magnetixdian-staging-db \
    --backup-retention-period 7 --apply-immediately
  ```

- Restaurar: consola de AWS o `aws rds restore-db-instance-from-db-snapshot`.

### Producción — Supabase (plan free)

- El plan free **no incluye** backups automáticos diarios ni PITR (add-on de pago); la
  restricción del proyecto es costo $0/mes.
- Recomendación oficial de Supabase para el plan free: exports lógicos periódicos con
  almacenamiento off-site. Hacer un dump **semanal y antes de cada migración**:

  ```bash
  supabase db dump \
    --db-url "postgresql://postgres.bzkiibkvvmkghgeohugq:<PASSWORD>@aws-0-us-east-2.pooler.supabase.com:5432/postgres" \
    -f "backup-$(date +%Y%m%d).sql"
  ```

  La cadena de conexión está en Dashboard → Settings → Database (usar la del *session
  pooler*; la conexión directa es solo IPv6 y no funciona desde Render/CI).
- Guardar el dump off-site: artefactos de GitHub Actions (gratis, 90 días) o almacenamiento
  local cifrado. El dump cubre la base de datos; la app no usa Supabase Storage.
- Restaurar: `supabase db restore` o `psql "<db-url>" < backup.sql`.

## 9. Monitoreo

| Capa | Mecanismo | Frecuencia |
| --- | --- | --- |
| Disponibilidad | Cron keep-alive del worker (`wrangler*.toml`) | cada 5 min |
| Disponibilidad | `.github/workflows/keep-alive.yml` → `/actuator/health` | cada 10 min |
| Backend | Elastic Beanstalk EnhancedHealth + ManagedUpdates | continuo |
| Infraestructura | CloudWatch métricas default (gratis) | continuo |
| Base de datos | Supabase Dashboard (reportes/logs); consola RDS | a demanda |
| Errores | Sentry vía `SENTRY_DSN` / `VITE_SENTRY_DSN` (opcional: configurar si se desea) | en vivo |
| CI/CD | gitleaks + build + E2E por PR; `deploy.yml` con health-check | por push |
| Costo | Alarma de presupuesto $1 (**pendiente**: requiere el email del titular) | diaria |

- El keep-alive mitiga el sleep de los planes free pero **no es un SLA**.
- Las acciones sensibles quedan en `evento_auditoria`; el panel **Admin → Auditoría** las
  lista y permite filtrar por acción, usuario, entidad y documento (entidad + id).
