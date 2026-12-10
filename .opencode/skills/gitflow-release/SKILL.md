---
name: gitflow-release
description: Use when committing, branching, merging or releasing in MagnetixDIAN — flujo de ramas (feature → develop → main), conventional commits, gates de CI (mvn clean package, pnpm run lint/build) o sincronización de ramas. Keywords: gitflow, commit, rama, feature, develop, main, release, merge, push, CI.
---

# Flujo de ramas y release (MagnetixDIAN)

Repo: `https://github.com/haimerb/MagnetixDIAN.git`. Ramas activas: **`main`** (release) y **`develop`** (integración).

## Flujo (issue-driven)

1. **Crea el issue primero** (`gh issue create` con `--title`, `--body` y labels del repo: `backend`, `frontend`, `tests`, `infra`, `documentation`, `bug`, `enhancement`).
2. Ramifica desde `develop`: `git checkout develop && git pull && git checkout -b feature/<issue#>-<slug>` (ej. `feature/9-validar-empresa-por-usuario`).
3. Trabaja, luego valida (ver Gates).
4. Commit con **conventional commits**: `feat:`, `fix:`, `chore:`, `style:`, `refactor:`, `docs:`. Referencia el issue (`(#<n>)` o `Closes #<n>`).
5. `git push -u origin feature/<issue#>-<slug>` → **PR hacia `develop`** (`gh pr create --base develop`).
6. Release: merge `develop` → `main` (fast-forward o PR).

> Histórico: el trabajo previo se fue directo a `main`; `develop` se sincronizó con `main` el 2026-11-18. Backlog inicial creado en issues #9–#22. De aquí en adelante: issue → feature/<issue#>-<slug> → PR a develop → main.

## Gates antes de commitear (obligatorios)

```bash
# Backend
export JAVA_HOME="C:\Users\hbarb\AppData\Local\jdk17"; export PATH="$JAVA_HOME/bin:$PATH"
MAVEN_OPTS="-Dfile.encoding=UTF-8" mvn clean package      # compila + tests

# Frontend
cd frontend && pnpm run lint && pnpm run build            # lint 0 errores + tsc + vite
```

CI (`.github/workflows/ci.yml`) corre exactamente esto en push/PR a `main` y `develop`.

## Sincronizar ramas

```bash
git checkout develop && git merge --ff-only main && git push origin develop && git checkout main
```

## Reglas

- **No** commitear/pushear sin pedido explícito del usuario.
- Commits atómicos, mensaje en el estilo del repo; un solo propósito por commit.
- Nunca commitear secretos (`.env`). `AGENTS.md` está en `.git/info/exclude` (local, no se sube).
- Antes de commitear: `git status`, `git diff`, `git log --oneline -10`.
- El push a `main` dispara deploy (Worker + Render) — ver skill `deploy-free`.
