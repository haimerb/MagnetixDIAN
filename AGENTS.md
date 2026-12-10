# AGENTS.md

## Tech Stack

- **Backend:** Java 17 (Temurin JDK en `C:/Users/hbarb/AppData/Local/jdk17`), Spring Boot 3.3.5, PostgreSQL 16 (Docker), Flyway, JWT (jjwt 0.12.6), Apache POI (Excel), JAXB/DOM (XML), Springdoc (Swagger)
- **Frontend:** React 18.3.1 + Vite 5.4.10 + MUI 6.1.6 (Material UI), TypeScript 5.6.3, pnpm@12.14.0 (lockfile `pnpm-lock.yaml`)
- Google the exact package.json version if unsure; never assume a library is present
- Deploy: Cloudflare Workers (frontend) + Render (backend) + Supabase (BD) — ver sección final
- **Worker URL actual**: `https://magnetixdian.shrub-picture.workers.dev` (temporary via `wrangler deploy --temporary`). Dominio permanente requiere `CLOUDFLARE_API_TOKEN` en GitHub secrets.

## Quick Commands

```bash
# Backend (JDK 17 obligatorio — el Maven global usa JDK 8)
export JAVA_HOME="C:\Users\hbarb\AppData\Local\jdk17"
export PATH="$JAVA_HOME/bin:$PATH"
MAVEN_OPTS="-Dfile.encoding=UTF-8" mvn -q spring-boot:run        # dev en :8080
MAVEN_OPTS="-Dfile.encoding=UTF-8" mvn clean package             # build + tests

# Frontend (gestor de paquetes: pnpm — NO usar npm)
cd frontend
pnpm install --frozen-lockfile
pnpm run lint -- --max-warnings=0   # wrapper: node lint.mjs — 0 errores y 0 warnings
pnpm run test                       # Vitest
pnpm run build                      # tsc -b (typecheck) + vite build
pnpm run dev                        # Local :5173 (proxy /api → :8080)
```

Order: `lint` → `test` → `build` → commit. Backend: `mvn clean package` antes de commit.
Nunca ejecutar Maven con el JDK 8 global. No reescribir bloques de texto Java (`"""`) con regex: Java 17 los soporta.
Si `tsc -b` falla con `ENOSPC`, borrar `frontend/tsconfig.tsbuildinfo` y reintentar `pnpm run build`.

## Deployment Workflow (Critical)

**Deploy manual (Cloudflare Workers temporary):**
```bash
npx wrangler deploy --temporary   # Sube a *.shrub-picture.workers.dev (no requiere API token)
```

**Deploy permanente (via CI/CD):**
- Push a `main` dispara `.github/workflows/deploy.yml` (requiere secrets: `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID`, `RENDER_DEPLOY_HOOK`)
- Jobs: `verificar-secretos` → `frontend` (Cloudflare Worker via `cloudflare/wrangler-action@v4`) → `backend` (Render deploy hook + health check + endpoint verification)
- `SW_VERSION` se inyecta como `${{ github.sha }}` para cache-busting del SW

**Keep-alive:**
- Worker: Cron trigger `*/5 * * * *` en `wrangler.toml` (Cloudflare Free admite Cron Triggers)
- Backup: GitHub Actions `keep-alive.yml` cada 10 min (`/actuator/health`)

**Flyway V35 checksum mismatch** (bloqueo conocido):
- Error: `Migration checksum mismatch for migration version 35` (applied: 862011770, local: -1432734295)
- Arreglo: `cd backend && mvn flyway:repair -Dflyway.url=... -Dflyway.user=... -Dflyway.password=...` (requiere BD accesible)
- El deployment CI/CD actual pasó este obstáculo; pero futuros deployments limpios lo requerirán

## GitFlow

- Cada issue tiene su rama: `feature/<issue>-slug`, `fix/<issue>-slug`, `hotfix/<issue>-slug`, `chore/<issue>-slug`, `docs/<issue>-slug`, `refactor/<issue>-slug`.
- `feature`/`fix`/`chore`/`docs`/`refactor` nacen de `develop` y vuelven a `develop` por PR; commits convencionales, PR enlazada al issue y CI verde.
- `hotfix/<issue>-slug` nace de `main`, se mergea a `main` y se back-mergea a `develop`.
- `release/<version>` nace de `develop`, se mergea a `main` y se back-mergea a `develop`.
- Squash para feature/fix/chore; merge para release/hotfix/sincronización. Nunca push directo a `main` ni `develop`.
- **CI obligatorio**: Siempre que se dispare un CI (GitHub Actions), observar y corregir cualquier error. No preguntar al usuario si desea monitoreo; es obligatorio. Si fallan tests/lint/build, arreglar antes de mergear. Checks de protección (`required-checks`, `seguridad`) pueden fallar sin bloquear deploy funcional, pero tests/backend/frontend deben pasar.

## Database (Docker)

```bash
cd docker && docker compose up -d db       # contenedor magnetixdian-db (PostgreSQL 16, healthcheck)
# credenciales: magnetixdian/magnetixdian — URL: jdbc:postgresql://localhost:5432/magnetixdian
# Reset completo si cambias cualquier migración aplicada (V1–V34):
docker compose down -v && docker compose up -d db
```

- Migraciones Flyway (`backend/src/main/resources/db/migration/`, V1–V35): V1 esquema, V2 seed UVT/reglas/calendario, V3 usuario admin+empresa demo; V17 datos JSON, V18 RADIAN, V19 contabilidad, V20 migración contable, V21 mapeo/importación, V22 branding, V23 seguridad/auditoría; V24 núcleo contable base, V25 impuestos, V26 billing/comercial, V27 onboarding, V28 ERP transaccional, V29 motor tributario/exógena, V30 núcleo contable oficial, V31 firma de webhook billing, V32 asientos pendientes, V33 activos fijos y depreciación, V34 corrección concepto 1004 IVA generado; V35 cuenta 531020 pérdida en retiro de activos.
- Usuario demo: `admin` / `admin123` · Empresa demo: MAGNETIXDIAN SAS NIT 900123456 (id=1).
- Archivo de prueba: `backend/target/ejemplo-1001.xlsx`. Si se limpia `target/` (mvn clean), regenerarlo desde `backend/tools/GenXlsx.java` (usar rutas absolutas del JDK 17; en Git Bash el `javac` global es JDK 11):
  ```bash
  cd backend && mvn -q dependency:copy-dependencies -DincludeScope=runtime
  "C:/Users/hbarb/AppData/Local/jdk17/bin/javac" -encoding UTF-8 -cp "target/dependency/*" -d target tools/GenXlsx.java
  "C:/Users/hbarb/AppData/Local/jdk17/bin/java" -cp "target;target/dependency/*" GenXlsx
  ```
- Otros generadores: `GenXlsx1002.java` (formato 1002), `GenXlsxLimpio.java` (5 registros sin errores).
- Terminal UTF-8 (Git Bash): usar `MAVEN_OPTS="-Dfile.encoding=UTF-8"` para evitar mojibake.

## Backend Architecture

```
com.magnetixdian/
  interfaces/rest/   # Controllers (MedioMagnetico, Auth, Admin, Radian, Contabilidad, IntegracionMigracion, ImportacionUniversal, EntregaFactura, Branding, Erp)
  interfaces/dto/    # Records de respuesta (usar DTOs, NUNCA entidades JPA — open-in-view=false)
  application/       # Servicios (ServicioMedioMagnetico, ServicioValidacion, AuthService, JwtService, ServicioAdmin, ServicioCausacionRadian, ServicioContabilizacion, ServicioConciliacion, ServicioMigracionContable, ServicioMapeoColumnas, ServicioEntregaFactura, ServicioBranding, application/erp/*)
  infrastructure/    # excel ImportadorExcel (POI), xml GeneradorXml1001/1002 (XSD en resources/xsd/), jpa, notificacion, crypto CifradorAes, importacion MapperColumnasInteligente, integracion/erp/*
  domain/rule/       # ReglaValidacion (interface) + RuleEngine + reglas concretas + CatalogoConceptos
  domain/uvt/        # UvtManager
  domain/model/      # OperacionDatos, ResultadoRegla, Severidad
  domain/radian/     # LectorDocumentosRadian, TipoDocumentoRadian, DireccionDocumento, EstadoCausacion
  domain/contabilidad/ # PlanCuentas, GeneradorAsientoRadian
  domain/integracion/ # AdaptadorIntegracion, CapacidadIntegracion, ProveedorIntegracion, DTOs de integración
  domain/notificacion/ # NotificadorWhatsApp (puerto)
  config/            # SecurityConfig (JWT, CORS, roles — NO hay WebConfig)
  security/          # JwtAuthFilter, ApiKeyAuthFilter, TenantAccessFilter, CustomUserDetailsService, AutorizacionEmpresa
```

- **Reglas nuevas:** crear clase Java que implemente `ReglaValidacion` y registrarla como `@Component` (auto-detectadas por `RuleEngine`). NO añadir lógica al engine.
- **CORS + auth** en `SecurityConfig.java`: `localhost:5173` y `localhost:4173` permitidos. `OPTIONS` permitido para preflight.
- Endpoints `/api/auth/**`, `/swagger-ui/**`, `/v3/api-docs/**`, `/actuator/health` permitidos; todo lo demás exige `Authorization: Bearer`.
- `/api/admin/**` requiere `hasRole("ADMIN")`.
- No usar features de Java 21 (ej. pattern matching en switch) — compila con Java 17.
- `validar`/`reporte` devuelven `ValidacionProcesoDto`; las columnas con error usan `regla.severidad` VARCHAR(15) y `dv` INT (no SMALLINT).
- Formatos 1001 y 1002: generador XML, reglas y tests disponibles.
- Tareas programadas habilitadas (`@EnableScheduling`): recordatorios y generador automático.
- **Auth**: reset de contraseña e invitaciones con tokens de un solo uso (`password_reset_token`, hash SHA-256, TTL 30 min / 7 días); refresh tokens persistidos en BD con rotación/revocación (`refresh_token`); bloqueo 5 intentos → 15 min; rate limit 20 req/min por IP en `/api/auth/**`.
- **Auditoría**: `evento_auditoria` registra login, cambios de clave, CRUD admin, emisión/rechazo de facturas; consulta en `GET /api/admin/auditoria` y pestaña en Administración.
- **Env nuevas**: `FRONTEND_URL` (enlaces de correo), `AUTH_EXPOSE_TOKEN` (solo dev; `false` en prod), `SENTRY_DSN` / `VITE_SENTRY_DSN`.
- **Pagos (Fase 3)**: puerto `PasarelaPago` + adaptadores `PasarelaSimulada` (default, sin credenciales, aprueba al instante), `PasarelaWompi` y `PasarelaMercadoPago` (inertes sin credenciales). Wompi soporta `CARD`, `NEQUI`, `PSE`, `BREB_QR` y `DAVIPLATA`: los dos últimos usan `POST /v1/transactions` con `acceptance_token`, `aceptaTerminos=true` y consulta/polling por `GET /v1/transactions/{id}`; `BREB_QR` devuelve `qrImage` en base64 al frontend y persiste `wompi-qr:{qrId}` como checkout URL. Daviplata usa la URL OTP alojada por Wompi (`payment_method.extra.url`), sin endpoints propios. Env: `WOMPI_PUBLIC_KEY`, `WOMPI_INTEGRITY_SECRET`, `WOMPI_EVENTS_SECRET`, `WOMPI_API_TOKEN`, `MERCADOPAGO_ACCESS_TOKEN` (+ opcionales `WOMPI_CHECKOUT_URL`, `WOMPI_API_URL`, `WOMPI_QR_POLL_ATTEMPTS`, `WOMPI_QR_POLL_INTERVAL_MS`, `WOMPI_BREB_QR_SANDBOX_STATUS`, `MERCADOPAGO_BASE_URL`, `MERCADOPAGO_BACK_URL`). Webhook público `POST /api/pagos/webhook/{proveedor}` (permitAll).
- **E2E**: Playwright en `frontend/e2e/` (`pnpm run test:e2e`); el job `e2e` de CI levanta Postgres + backend + preview.
- **Reintentos**: `envio_factura` guarda el último envío por factura; `ProgramadorReintentos` reintenta cada 60 s con backoff (1→5→15→60→240 min, máx. 5). Panel admin en `GET /api/admin/transmision` + `POST /api/admin/transmision/{id}/reintentar`.
- **Nuevos endpoints**: RADIAN `/api/empresas/{empresaId}/radian/documentos` (importar/listar/causar/contabilizar); contabilidad `/api/empresas/{empresaId}/contabilidad/asientos` y `/conciliacion`; migración `/api/empresas/{empresaId}/integraciones/{proveedor}/migrar-contabilidad` (reporte/reintento); importación `/api/empresas/{empresaId}/importaciones/vista-previa` (multipart), `/confirmar` y `/mapeos`; WhatsApp `POST /api/empresas/{empresaId}/facturacion/{facturaId}/entregar-whatsapp`; branding `GET|PUT /api/empresas/{empresaId}/branding` y `GET /api/branding/{publicSlug}` (público).
- **Seguridad/entrega**: `CifradorAes` con prefijos `enc:`/`enc:v2:` y claves rotables (`CRYPTO_KEY`, `CRYPTO_KEY_ID`, `CRYPTO_EXTRA_KEYS`, `SEGURIDAD_FAIL_FAST`); JWT rotable con `JWT_KEY_ID` + `JWT_EXTRA_KEYS` (JSON objeto `{kid:base64}`, `kid` en el header); WhatsApp es Click-to-Chat (`https://wa.me`), sin token de API.
- **Fail-fast producción**: `SEGURIDAD_FAIL_FAST=true` exige `PAGOS_EXIGIR_FIRMA_WEBHOOK=true`, `INTEGRACIONES_EXIGIR_FIRMA_WEBHOOK=true`, `TENANT_FILTER_ENABLED=true` y `AUTH_EXPOSE_TOKEN=false`; por lo que `SIMULADO` queda bloqueado. Las credenciales de integraciones se cifran con `CifradorAes`.

## Frontend Architecture

```
src/
  api/client.ts          # Axios instance (baseURL /api), JWT refresh, TypeScript types
  features/auth/         # AuthContext, AuthProvider, useAuth hook
  components/
    layout/AppLayout.tsx # AppBar + Outlet + Footer
    ui/EstadoChip.tsx    # Atom: maps status strings to MUI Chip colors
  pages/                 # All page components (business logic lives here, not in hooks)
  theme/                 # theme.ts + augment.d.ts (custom palette types)
```

- `pnpm run build` ejecuta `tsc -b` (typecheck) antes de `vite build`.
- Grid v2: importar de `@mui/material/Grid2` y usar `<Grid size={{ xs: 12, md: N }}>`.
- Colores custom (`amber`, `clay`) declarados en `src/theme/augment.d.ts`.
- API client: interceptor de 401 intenta refresh con token de `localStorage` (`magnetixdian_token`).
- Páginas grandes: `RadianPage.tsx` y `ContabilidadPage.tsx` concentran la lógica de los módulos nuevos; `AdminPage.tsx` y `ValidacionPage.tsx` ya no superan las 200 líneas.

## Anti-Patterns — Never Do

- Hardcoded colors (except `#fff`/`#000` en SVG gradients) — usar tokens del tema
- `key={index}` en listas dinámicas
- `useEffect` para derivaciones síncronas — usar `useMemo`
- `import _ from 'lodash'` — importar funciones individuales (`import debounce from 'lodash/debounce'`)
- Animations en height/width (causa CLS)

## Quality Gates

- ESLint: 0 errors, 0 warnings
- TypeScript: `tsc -b` must pass (included in `pnpm run build`)
- No `console.log` en producción
- No unused variables
- Conventional commits: `feat:`, `fix:`, `chore:`, `style:`, `refactor:`, `docs:`

## Deploy activo de MagnetixDIAN — Cloudflare Workers + Render + Supabase

- **Frontend**: Cloudflare Worker (`worker.js` proxya `/api` a Render) + `wrangler.toml`
  (`[build]` compila Vite solo; `not_found_handling = single-page-application`).
  URL temporal: `https://magnetixdian.shrub-picture.workers.dev` (via `wrangler deploy --temporary`).
  URL permanente objetivo: `https://magnetixdian.hbarbetti-ing.workers.dev` (requiere `CLOUDFLARE_API_TOKEN` en GitHub secrets).
- **Assets PWA**: `/manifest.webmanifest`, `/sw.js` e `/icon.svg` se sirven desde `ASSETS` con cabeceras propias (`worker.js` + `run_worker_first` en `wrangler.toml`); no pasan por el proxy `/api`.
- **Backend**: Render free (`render.yaml` + `backend/Dockerfile.render`, JVM `-Xmx256m`), 15 min de sleep mitigado por el Cron Trigger del worker cada 5 min (`[triggers] crons = ["*/5 * * * *"]` en `wrangler.toml`, handler en `worker.js`) y por GitHub Actions como respaldo (no es SLA). Cloudflare Free admite Cron Triggers.
- **BD**: Supabase free — conectar por **Session pooler (IPv4)** (`aws-0-<REGION>.pooler.supabase.com:5432`,
  user `postgres.<ref>`); la conexión directa es IPv6-only y no funciona desde Render.
  Flyway usa `baseline-on-migrate` (schema `public` ocupado).
- `CORS_ORIGINS` en Render debe incluir el dominio del worker (si el bundle usa `VITE_API_BASE_URL`):
  `https://magnetixdian.hbarbetti-ing.workers.dev,https://magnetixdian.pages.dev`
- Guía completa: `docs/DEPLOY-FREE.md`. Requiere **no** commitear `.env` ni secretos.

## CI Checks — Qué falla y qué no

- `required-checks` y `seguridad` son checks de protección de rama; **no bloquean el deployment funcional** si fallan.
- `seguridad` ejecuta `git diff --check` + Gitleaks + build Maven; falla si hay whitespace o secretos.
- El merge #391 (Epic #330) ya está en `main`; el pipeline CI actual pasó (`backend`, `frontend`, `e2e`, `verificar-secretos`, `deploy` exitosos).
