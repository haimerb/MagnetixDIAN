# Despliegue Multi-Ambiente: Cloudflare Workers (DEV) + AWS Amplify (STAGING/PROD) + Elastic Beanstalk

## Arquitectura Multi-Ambiente

| Entorno | Frontend | Backend | Base de Datos | Rama Git | URL |
|---------|----------|---------|---------------|----------|-----|
| **DEV** | Cloudflare Workers | Local/Docker Compose | Local Docker (Postgres) | `develop` | `https://magnetixdian.hbarbetti-ing.workers.dev` |
| **STAGING** | AWS Amplify | Elastic Beanstalk (staging) | RDS PostgreSQL (staging) | `staging` | `https://staging.magnetixdian.com` / `https://staging-api.magnetixdian.com` |
| **PROD** | AWS Amplify | Elastic Beanstalk (prod) | RDS PostgreSQL (prod Multi-AZ) | `main` | `https://magnetixdian.com` / `https://api.magnetixdian.com` |

---

## 1. Preparar Ramas Git

```bash
# Crear rama staging desde develop
git checkout develop
git checkout -b staging
git push origin staging

# main ya existe para producción
git checkout main
```

---

## 2. Preparar Base de Datos (RDS PostgreSQL)

### STAGING
```bash
aws rds create-db-instance \
  --db-instance-identifier magnetixdian-staging-db \
  --db-instance-class db.t3.small \
  --engine postgres \
  --engine-version 16.4 \
  --master-username magnetixdian \
  --master-user-password "staging-secure-password" \
  --allocated-storage 50 \
  --storage-type gp3 \
  --vpc-security-group-ids sg-xxxxxxxx \
  --db-subnet-group-name magnetixdian-db-subnet-group \
  --backup-retention-period 7 \
  --deletion-protection
```

### PRODUCCIÓN (Multi-AZ)
```bash
aws rds create-db-instance \
  --db-instance-identifier magnetixdian-prod-db \
  --db-instance-class db.t3.medium \
  --engine postgres \
  --engine-version 16.4 \
  --master-username magnetixdian \
  --master-user-password "prod-secure-password" \
  --allocated-storage 100 \
  --storage-type gp3 \
  --vpc-security-group-ids sg-xxxxxxxx \
  --db-subnet-group-name magnetixdian-db-subnet-group \
  --backup-retention-period 30 \
  --multi-az \
  --deletion-protection
```

---

## 3. Elastic Beanstalk: Dos Entornos

### STAGING
```bash
# Crear aplicación
aws elasticbeanstalk create-application --application-name magnetixdian-backend-staging

# Crear entorno
aws elasticbeanstalk create-environment \
  --application-name magnetixdian-backend-staging \
  --environment-name magnetixdian-backend-staging \
  --solution-stack-name "64bit Amazon Linux 2023 v4.1.0 running Docker" \
  --option-settings file://backend/.ebextensions/01-staging-environment.config
```

### PRODUCCIÓN
```bash
aws elasticbeanstalk create-application --application-name magnetixdian-backend-prod

aws elasticbeanstalk create-environment \
  --application-name magnetixdian-backend-prod \
  --environment-name magnetixdian-backend-prod \
  --solution-stack-name "64bit Amazon Linux 2023 v4.1.0 running Docker" \
  --option-settings file://backend/.ebextensions/01-production-environment.config
```

### Configuraciones EB (crear ambos archivos):

**`backend/.ebextensions/01-staging-environment.config`**
```yaml
option_settings:
  aws:elasticbeanstalk:application:environment:
    DB_URL: jdbc:postgresql://magnetixdian-staging-db.cluster-xxx.us-east-1.rds.amazonaws.com:5432/magnetixdian?characterEncoding=UTF-8
    DB_USER: magnetixdian
    DB_PASSWORD: "staging-db-password"
    JWT_SECRET: "staging-jwt-secret-base64"
    JWT_KEY_ID: primary
    JWT_EXPIRATION_MS: "86400000"
    JWT_REFRESH_EXPIRATION_MS: "604800000"
    CRYPTO_KEY: "staging-crypto-key-32-chars-min"
    CRYPTO_KEY_ID: primary
    FRONTEND_URL: "https://staging.magnetixdian.com"
    CORS_ORIGINS: "https://staging.magnetixdian.com"
    MAIL_HOST: smtp-relay.brevo.com
    MAIL_PORT: "2525"
    MAIL_USERNAME: "staging-mail-user"
    MAIL_PASSWORD: "staging-mail-password"
    MAIL_FROM: "noreply@staging.magnetixdian.com"
    WOMPI_EVENTS_SECRET: "staging-wompi-secret"
    MERCADOPAGO_WEBHOOK_SECRET: "staging-mp-secret"
    SENTRY_DSN: "staging-sentry-dsn"
    SEGURIDAD_FAIL_FAST: "true"
    TENANT_FILTER_ENABLED: "true"
    PAGOS_EXIGIR_FIRMA_WEBHOOK: "true"
    INTEGRACIONES_EXIGIR_FIRMA_WEBHOOK: "true"
    DIAN_WSDL_URL_OFICIAL: "https://vpfe.dian.gov.co/WcfDianCustomerServices.svc?wsdl"
    SERVER_PORT: "5000"
  aws:elasticbeanstalk:container:java:
    JavaVersion: "17"
    JVMOptions: "-Xms512m -Xmx1g -XX:MaxRAMPercentage=75.0"
  aws:autoscaling:launchconfiguration:
    InstanceType: t3.small
  aws:autoscaling:asg:
    MinSize: 1
    MaxSize: 2
```

**`backend/.ebextensions/01-production-environment.config`** (ya existe, verificar que apunta a prod DB)

---

## 4. AWS Amplify: Dos Aplicaciones

### En Amplify Console:

#### STAGING App
1. **New app** → Host web app → GitHub → `haimerb/MagnetixDIAN`
2. **Branch**: `staging` → **Next**
3. **Build settings**: Detecta `amplify.yml` automáticamente
4. **Environment variables** (App Settings > Environment variables):
   ```
   VITE_API_BASE_URL=https://staging-api.magnetixdian.com
   VITE_SENTRY_DSN=https://staging-sentry-dsn@sentry.io/xxx
   VITE_ENABLE_DEBUG=true
   ```
5. **Domain**: `staging.magnetixdian.com` (Amplify genera SSL)

#### PRODUCTION App
1. **New app** → Host web app → GitHub → `haimerb/MagnetixDIAN`
2. **Branch**: `main` → **Next**
3. **Build settings**: Detecta `amplify.yml`
4. **Environment variables**:
   ```
   VITE_API_BASE_URL=https://api.magnetixdian.com
   VITE_SENTRY_DSN=https://prod-sentry-dsn@sentry.io/xxx
   VITE_GA_MEASUREMENT_ID=G-XXXXXXXXXX
   VITE_ENABLE_DEBUG=false
   ```
5. **Domain**: `magnetixdian.com` + `www.magnetixdian.com` (SSL automático)

---

## 5. Variables de Entorno por Ambiente

### Frontend (Amplify Console)

| Variable | DEV (Workers) | STAGING (Amplify) | PROD (Amplify) |
|----------|---------------|-------------------|----------------|
| `VITE_API_BASE_URL` | `https://dev-api.magnetixdian.com` | `https://staging-api.magnetixdian.com` | `https://api.magnetixdian.com` |
| `VITE_SENTRY_DSN` | - | Staging DSN | Prod DSN |
| `VITE_GA_MEASUREMENT_ID` | - | - | `G-XXXXXXXXXX` |
| `VITE_ENABLE_DEBUG` | `true` | `true` | `false` |

### Backend (Elastic Beanstalk / Secrets Manager)

| Secreto | STAGING | PROD |
|---------|---------|------|
| `DB_URL` | staging-db.cluster-xxx | prod-db.cluster-xxx |
| `DB_PASSWORD` | staging-pass | prod-pass |
| `JWT_SECRET` | staging-secret | prod-secret |
| `CRYPTO_KEY` | staging-key | prod-key |
| `WOMPI_EVENTS_SECRET` | staging | prod |
| `MERCADOPAGO_WEBHOOK_SECRET` | staging | prod |
| `SENTRY_DSN` | staging | prod |
| `SEGURIDAD_FAIL_FAST` | `true` | `true` |
| `PAGOS_EXIGIR_FIRMA_WEBHOOK` | `true` | `true` |

---

## 5. DNS (Route 53)

| Registro | Tipo | Valor |
|----------|------|-------|
| `magnetixdian.com` | ALIAS | `xxx.amplifyapp.com` (Prod Amplify) |
| `www.magnetixdian.com` | ALIAS | `xxx.amplifyapp.com` (Prod Amplify) |
| `staging.magnetixdian.com` | ALIAS | `yyy.amplifyapp.com` (Staging Amplify) |
| `api.magnetixdian.com` | ALIAS | `magnetixdian-backend-prod.elasticbeanstalk.com` |
| `staging-api.magnetixdian.com` | ALIAS | `magnetixdian-backend-staging.elasticbeanstalk.com` |

---

## 6. GitHub Actions: Pipeline Multi-Ambiente

`.github/workflows/deploy.yml`:
```yaml
name: Deploy Multi-Env
on:
  push:
    branches: [develop, staging, main]
  pull_request:
    branches: [staging, main]

jobs:
  # Shared quality checks
  quality:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with: { node-version: '22', cache: 'pnpm', cache-dependency-path: 'frontend/pnpm-lock.yaml' }
      - run: cd frontend && pnpm install --frozen-lockfile
      - run: cd frontend && pnpm run lint -- --max-warnings=0
      - run: cd frontend && pnpm run test
      - run: cd frontend && pnpm run build
      - run: cd backend && mvn -q clean package -Dfile.encoding=UTF-8

  # Deploy DEV (Cloudflare Workers) - on develop
  deploy-dev:
    needs: quality
    if: github.ref == 'refs/heads/develop'
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: cloudflare/wrangler-action@v3
        with:
          apiToken: ${{ secrets.CLOUDFLARE_API_TOKEN }}
          accountId: ${{ secrets.CLOUDFLARE_ACCOUNT_ID }}
          command: deploy
        env:
          WRANGLER_CONFIG: wrangler.dev.toml

  # Deploy STAGING (Amplify + EB) - on staging branch
  deploy-staging:
    needs: quality
    if: github.ref == 'refs/heads/staging'
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          aws-access-key-id: ${{ secrets.AWS_ACCESS_KEY_ID }}
          aws-secret-access-key: ${{ secrets.AWS_SECRET_ACCESS_KEY }}
          aws-region: us-east-1
      
      - name: Deploy Frontend to Amplify Staging
        run: |
          aws amplify start-job \
            --app-id ${{ secrets.AMPLIFY_STAGING_APP_ID }} \
            --branch-name staging \
            --job-type RELEASE
      
      - name: Deploy Backend to EB Staging
        run: |
          docker build -t $ECR_REPO:staging ./backend
          docker push $ECR_REPO:staging
          aws elasticbeanstalk update-environment \
            --environment-name magnetixdian-backend-staging \
            --version-label staging-$GITHUB_SHA

  # Deploy PRODUCTION (Amplify + EB) - on main branch
  deploy-prod:
    needs: quality
    if: github.ref == 'refs/heads/main'
    runs-on: ubuntu-latest
    environment: production
    steps:
      - uses: actions/checkout@v4
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          aws-access-key-id: ${{ secrets.AWS_ACCESS_KEY_ID }}
          aws-secret-access-key: ${{ secrets.AWS_SECRET_ACCESS_KEY }}
          aws-region: us-east-1
      
      - name: Deploy Frontend to Amplify Production
        run: |
          aws amplify start-job \
            --app-id ${{ secrets.AMPLIFY_PROD_APP_ID }} \
            --branch-name main \
            --job-type RELEASE
      
      - name: Deploy Backend to EB Production
        run: |
          docker build -t $ECR_REPO:prod ./backend
          docker push $ECR_REPO:prod
          aws elasticbeanstalk update-environment \
            --environment-name magnetixdian-backend-prod \
            --version-label prod-$GITHUB_SHA
```

---

## 7. Configuración Local (DEV) - Sin Cambios

```bash
# Levantar todo localmente
cd docker && docker compose up -d db
cd backend && ./mvnw spring-boot:run
cd frontend && pnpm run dev

# URLs locales
# Frontend: http://localhost:5173
# Backend:  http://localhost:8080
# Proxy /api → :8080 configurado en vite.config.ts
```

---

## 8. Secrets Manager (AWS)

```bash
# STAGING
aws secretsmanager create-secret --name magnetixdian/staging/db \
  --secret-string '{"username":"magnetixdian","password":"xxx","host":"staging-db.cluster-xxx.us-east-1.rds.amazonaws.com","port":5432,"dbname":"magnetixdian"}'

aws secretsmanager create-secret --name magnetixdian/staging/jwt \
  --secret-string '{"secret":"base64-secret","keyId":"primary","extraKeys":{}}'

# PRODUCCIÓN
aws secretsmanager create-secret --name magnetixdian/prod/db \
  --secret-string '{"username":"magnetixdian","password":"xxx","host":"prod-db.cluster-xxx.us-east-1.rds.amazonaws.com","port":5432,"dbname":"magnetixdian"}'

aws secretsmanager create-secret --name magnetixdian/prod/jwt \
  --secret-string '{"secret":"base64-secret","keyId":"primary","extraKeys":{}}'
```

En `.ebextensions` referenciar:
```yaml
DB_PASSWORD: '{{resolve:secretsmanager:magnetixdian/staging/db:SecretString:password}}'
# o para prod
DB_PASSWORD: '{{resolve:secretsmanager:magnetixdian/prod/db:SecretString:password}}'
```

---

## 9. Checklist de Deploy por Ambiente

### STAGING
- [ ] Rama `staging` creada y pusheada
- [ ] RDS Staging creado y accesible desde EB Staging SG
- [ ] EB Staging deployado y health check verde
- [ ] Amplify Staging app creada, rama `staging` conectada
- [ ] Variables de entorno en Amplify Staging configuradas
- [ ] DNS `staging.magnetixdian.com` → ALIAS Amplify Staging
- [ ] DNS `staging-api.magnetixdian.com` → ALIAS EB Staging
- [ ] Secrets Manager staging creados
- [ ] Health checks: `https://staging-api.magnetixdian.com/actuator/health` + `https://staging.magnetixdian.com`

### PRODUCCIÓN
- [ ] Rama `main` protegida (requiere PR + CI verde)
- [ ] RDS Prod Multi-AZ creado y accesible desde EB Prod SG
- [ ] EB Prod deployado, health check verde, ASG 2-4 instancias
- [ ] Amplify Prod app creada, rama `main` conectada
- [ ] Variables de entorno en Amplify Prod configuradas
- [ ] DNS `magnetixdian.com` + `www` → ALIAS Amplify Prod
- [ ] DNS `api.magnetixdian.com` → ALIAS EB Prod
- [ ] Secrets Manager prod creados
- [ ] Health checks: `https://api.magnetixdian.com/actuator/health` + `https://magnetixdian.com`
- [ ] SSL válido en ambos dominios
- [ ] Alertas CloudWatch configuradas (CPU > 80%, RDS storage > 80%, EB health degraded)

---

## 10. Rollback Rápido

```bash
# STAGING Frontend
aws amplify start-job --app-id $STAGING_APP_ID --branch-name staging --job-type RELEASE --commit-id <prev-commit>

# STAGING Backend
aws elasticbeanstalk update-environment --environment-name magnetixdian-backend-staging --version-label <prev-version>

# PRODUCCIÓN Frontend
aws amplify start-job --app-id $PROD_APP_ID --branch-name main --job-type RELEASE --commit-id <prev-commit>

# PRODUCCIÓN Backend
aws elasticbeanstalk update-environment --environment-name magnetixdian-backend-prod --version-label <prev-version>
```

---

## 10. Costos Estimados (Mensual)

| Servicio | STAGING | PROD | Total |
|----------|---------|------|-------|
| RDS PostgreSQL | db.t3.small, Single-AZ, 50GB | db.t3.medium, Multi-AZ, 100GB | ~$45 + $180 = $225 |
| Elastic Beanstalk | 1x t3.small | 2x t3.medium, ALB | ~$15 + $70 = $85 |
| Amplify Hosting | Free Tier | Free Tier | $0 |
| Route 53 / SSL | Incluido | Incluido | $0 |
| **Total/mes** | **~$60** | **~$250** | **~$310** |

---

## Próximos Pasos

1. **Crear rama `staging`** y pushear
2. **Crear RDS Staging + Prod** en AWS Console
3. **Crear EB Staging + Prod** con configs `.ebextensions`
4. **Crear Amplify Staging + Prod** en Console, conectar ramas
5. **Configurar DNS** en Route 53
6. **Configurar Secrets Manager** para cada ambiente
7. **Configurar GitHub Actions** con secrets AWS
8. **Probar pipeline completo**: `develop` → DEV, `staging` → STAGING, `main` → PROD