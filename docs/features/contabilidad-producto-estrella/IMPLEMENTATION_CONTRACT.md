# Implementation Contract: ERP contable como producto estrella

Issue: #330
Branch: feature/330-erp-contable-producto-estrella
Baseline: develop `5ace0fe`
Stable: main `fdc8f10` (`v0.5.20.1`)

## Objective
Convert the accounting application inside the ERP into a viable, winning star product against other market applications, while preserving the existing DIAN/exogena flow.

## Plans
- Plan A: accounting engine (entries, PUC, periods/closing, fixed assets, taxes, exogena, books/balances/statements, reconciliation, ERP automation).
- Plan B: product/UX (navigation IA, accounting dashboard, onboarding, empty/loading/error states, mobile/accessibility, visual consistency, E2E).

## In scope
- Backend accounting services, controllers, migrations, automation, reports, reconciliation.
- Frontend accounting navigation, dashboard, onboarding, forms, tables, E2E.
- Documentation and quality gates.

## Out of scope
- Payroll redesign, POS, external WhatsApp API, official DIAN prevalidation claims.
- Promoting to `main` without explicit user approval.
- Rewriting unrelated modules.

## Operating rules
- One issue, one branch, PR to `develop`, CI green before merge.
- Squash for feature/fix/chore; merge for release/back-merge.
- Never push directly to `main` or `develop`.
- Ask before promoting `develop` to `main`.
- No secrets, tokens, private data, or sensitive command output in tracking docs.
- Flyway migrations run in transaction: no `CREATE INDEX CONCURRENTLY`.
- Use `grep`, not `rg`.
- Backend uses JDK 17: `JAVA_HOME=C:/Users/hbarb/AppData/Local/jdk17`.
- Frontend package manager is pnpm.

## Definition of done
- Navigation makes accounting the primary product surface.
- Accounting dashboard replaces legacy medios magneticos KPIs.
- No unreachable accounting/import/migration pages.
- Period closing has one path with guards and audit.
- PUC is version-aware and manageable per company.
- Manual entry create/reversal works in UI.
- ERP events propagate third-party IDs.
- Fixed assets generate accounting entries.
- Tax reports reconcile with posted entries.
- Exogena mappings and XSD validation are auditable.
- Reports reconcile and reconcile against ERP data.
- Mobile/accessibility/E2E coverage exists for accounting.
- Backend and frontend quality gates pass.
- Production smoke passes after deploy.

## Task map
- T00 Baseline and issue state
- T01 Contract and feature track
- T02 Navigation and IA
- T03 Dashboard as accounting hub
- T04 Onboarding and unreachable pages
- T05 Period closing correctness
- T06 PUC version and account management
- T07 Entry workflow and manual UI
- T08 ERP traceability and pending entries
- T09 Fixed assets accounting lifecycle
- T10 Tax accounting correctness
- T11 Exogena reliability
- T12 Reports, reconciliation, performance
- T13 UI states, mobile, accessibility, E2E
- T14 Release and promotion

## References
- `AGENTS.md`
- `README.md`
- `docs/MANUAL-TECNICO.md`
- `docs/MANUAL-USUARIO.md`
- `docs/DEPLOY-FREE.md`
- Issue #330
