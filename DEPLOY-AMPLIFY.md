# Migración a AWS Amplify + Elastic Beanstalk

## Arquitectura
- **Frontend**: AWS Amplify (React + Vite + PWA)
- **Backend**: AWS Elastic Beanstalk (Spring Boot + Docker)
- **Base de datos**: Amazon RDS PostgreSQL (Multi-AZ)
- **CDN/Cache**: CloudFront (via Amplify)

---

## 1. Preparar Base de Datos (RDS PostgreSQL)

```bash
# Crear VPC, Subnets, Security Groups
aws rds create-db-instance \
  --db-instance-identifier magnetixdian-db \
  --db-instance-class db.t3.medium \
  --engine postgres \
  --engine-version 16.4 \
  --master-username magnetixdian \
  --master-user-password "your-secure-password" \
  --allocated-storage 100 \
  --storage-type gp3 \
  --vpc-security-group-ids sg-xxxxxxxx \
  --db-subnet-group-name magnetixdian-db-subnet-group \
  --backup-retention-period 7 \
  --multi-az \
  --deletion-protection
```

Obtener endpoint: `magnetixdian-db.cluster-xxx.us-east-1.rds.amazonaws.com:5432`

---

## 2. Deploy Backend (Elastic Beanstalk)

### Opción A: Docker (recomendado)
```bash
# Build y push a ECR
aws ecr create-repository --repository-name magnetixdian-backend
aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin 123456789.dkr.ecr.us-east-1.amazonaws.com

cd backend
docker build -t magnetixdian-backend .
docker tag magnetixdian-backend:latest 123456789.dkr.ecr.us-east-1.amazonaws.com/magnetixdian-backend:latest
docker push 123456789.dkr.ecr.us-east-1.amazonaws.com/magnetixdian-backend:latest
```

### Opción B: JAR directo
```bash
cd backend
./mvnw clean package -Dfile.encoding=UTF-8
# Subir target/*.jar a Elastic Beanstalk
```

### Configurar Elastic Beanstalk
1. Crear aplicación: `magnetixdian-backend`
2. Entorno: `magnetixdian-backend-prod`
3. Plataforma: Docker (o Java 17 Corretto)
4. Configurar variables de entorno en `.ebextensions/01-environment.config`
4. Adjuntar RDS Security Group
5. Configurar Auto Scaling (min: 2, max: 4, t3.medium)

Endpoint resultante: `http://magnetixdian-backend-prod.elasticbeanstalk.com` o dominio custom

---

## 3. Deploy Frontend (AWS Amplify)

### En Amplify Console:
1. **Conectar repositorio** → GitHub → `haimerb/MagnetixDIAN` → rama `develop` o `main`
2. **Configurar build**:
   - `amplify.yml` ya está en la raíz
   - Directorio base: `frontend`
3. **Variables de entorno** (App Settings > Environment Variables):
   ```
   VITE_API_BASE_URL=https://api.magnetixdian.com
   VITE_SENTRY_DSN=https://xxx@sentry.io/xxx
   ```
3. **Dominio personalizado** (opcional):
   - Agregar `magnetixdian.com` y `www.magnetixdian.com`
   - Amplify maneja SSL automáticamente

### Build Spec (`amplify.yml` ya incluido):
```yaml
version: 1
applications:
  - appRoot: frontend
    frontend:
      phases:
        preBuild:
          commands:
            - corepack enable
            - corepack prepare pnpm@12.14.0 --activate
            - pnpm install --frozen-lockfile
        build:
          commands:
            - pnpm run build
      artifacts:
        baseDirectory: dist
        files:
          - '**/*'
      cache:
        paths:
          - node_modules/**/*
          - ~/.pnpm-store/**/*
```

---

## 4. Configurar DNS (Route 53)

```
magnetixdian.com        → ALIAS → amplifyapp.com (Amplify)
www.magnetixdian.com    → ALIAS → amplifyapp.com (Amplify)
api.magnetixdian.com    → ALIAS → elasticbeanstalk.com (EB)
```

---

## 5. Configurar CORS y Variables Críticas

### Backend (Beanstalk Environment Variables):
```bash
CORS_ORIGINS=https://main.d123456.amplifyapp.com,https://magnetixdian.com,https://www.magnetixdian.com
FRONTEND_URL=https://magnetixdian.com
```

### Frontend (Amplify Environment Variables):
```bash
VITE_API_BASE_URL=https://api.magnetixdian.com
```

---

## 6. Secrets Management (AWS Secrets Manager)

```bash
# Crear secrets
aws secretsmanager create-secret \
  --name magnetixdian/db \
  --secret-string '{"username":"magnetixdian","password":"xxx","host":"magnetixdian-db.cluster-xxx.us-east-1.rds.amazonaws.com","port":5432,"dbname":"magnetixdian"}'

aws secretsmanager create-secret \
  --name magnetixdian/jwt \
  --secret-string '{"secret":"base64-secret","keyId":"primary","extraKeys":{}}'

aws secretsmanager create-secret \
  --name magnetixdian/crypto \
  --secret-string '{"key":"32-char-key","keyId":"primary","extraKeys":{}}'

# Referenciar en BeanStalk con:
# DB_PASSWORD={{resolve:secretsmanager:magnetixdian/db:SecretString:password}}
```

---

## 7. CI/CD Pipeline (GitHub Actions → Amplify + EB)

`.github/workflows/deploy.yml`:
```yaml
name: Deploy
on:
  push:
    branches: [main]
jobs:
  frontend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          aws-access-key-id: ${{ secrets.AWS_ACCESS_KEY_ID }}
          aws-secret-access-key: ${{ secrets.AWS_SECRET_ACCESS_KEY }}
          aws-region: us-east-1
      - name: Deploy to Amplify
        run: |
          aws amplify start-job --app-id $AMPLIFY_APP_ID --branch-name main --job-type RELEASE

  backend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Build & Push Docker
        run: |
          docker build -t $ECR_REPO:latest ./backend
          docker push $ECR_REPO:latest
      - name: Deploy to Elastic Beanstalk
        run: |
          aws elasticbeanstalk update-environment \
            --environment-name magnetixdian-backend-prod \
            --version-label $GITHUB_SHA
```

---

## 8. Verificación Post-Deploy

```bash
# Health checks
curl https://api.magnetixdian.com/actuator/health
curl https://magnetixdian.com

# Logs
aws logs tail /aws/elasticbeanstalk/magnetixdian-backend-prod --follow
aws amplify list-jobs --app-id $APP_ID --branch-name main
```

---

## 9. Rollback Rápido

```bash
# Frontend (Amplify)
aws amplify start-job --app-id $APP_ID --branch-name main --job-type RELEASE --commit-id <prev-commit>

# Backend (Elastic Beanstalk)
aws elasticbeanstalk update-environment \
  --environment-name magnetixdian-backend-prod \
  --version-label <prev-version-label>
```

---

## Costos Estimados (Mensual)

| Servicio | Config | Costo USD/mes |
|----------|--------|---------------|
| RDS PostgreSQL | db.t3.medium, Multi-AZ, 100GB gp3 | ~$180 |
| Elastic Beanstalk | 2x t3.medium, ALB | ~$70 |
| Amplify Hosting | 100GB transfer, 10GB storage | ~$15 |
| Route 53 | 2 hosted zones + queries | ~$1 |
| CloudWatch Logs | 10GB ingestion | ~$5 |
| **Total** | | **~$271/mes** |

---

## Checklist Final

- [ ] RDS PostgreSQL creado y accesible desde EB
- [ ] Elastic Beanstalk deploy exitoso
- [ ] Amplify build y deploy exitoso
- [ ] DNS propagado (A/ALIAS records)
- [ ] SSL funcionando en ambos dominios
- [ ] CORS configurado correctamente
- [ ] Health checks pasando (`/actuator/health`)
- [ ] Login y flujo completo funcionando
- [ ] Secrets en Secrets Manager
- [ ] Backups RDS automáticos (7 días)
- [ ] Alertas CloudWatch configuradas