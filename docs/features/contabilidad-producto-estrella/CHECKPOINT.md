# Checkpoint

Updated: 2026-12-02
Branch / HEAD: feature/330-erp-contable-producto-estrella / 0a814ee
Active task: T10
Active subtask: T10.1
Status: pending

## Completed behavior
- Issue #328 closed after PR #329 merge.
- Epic issue #330 created.
- Feature branch created from develop.
- Durable contract and task files created.
- T02 navigation and IA completed.
- T03 accounting dashboard hub completed.
- T04 onboarding and unreachable pages completed.
- T05 period closing completed: close guards, reopen rejection with audit, closing entry, and opening entry for the next open period.
- T06 PUC versioning and account management completed.
- T07 entry workflow completed: draft/approve/return/reversal transitions, `PATCH /asientos/{asientoId}/estado`, manual UI actions, and pessimistic period locking before numbering.
- T08 ERP traceability completed: third-party IDs resolved by document, orphan `PedidoAprobadoEvent` removed, and pending entries expose listing/retry API plus UI.
- T09.1 fixed asset acquisition completed: `ActivoAdquiridoEvent` posts debit `151405` and credit `220505` through `ADQUISICION_ACTIVO` entries.
- T09.2 fixed asset disposal completed: `ActivoDadoBajaEvent` posts debit `159215` plus `531020` and credit `151405` through `BAJA_ACTIVO` entries.
- T09.3 category-to-PUC mapping completed.
- T09.4 partial/scheduled depreciation completed: monthly cron (1st at 3 AM), pro-rata daily convention, accounts debit `516015` / credit `159215`, event type `DEPRECIACION_CALCULADA`, overloaded testable method, `magnetixdian.cron.depreciacion` in `application.yml`.

## Work in progress
- T10 tax accounting correctness: next T10.1 fix tax SQL filters and counts.

## Validation performed
- 2026-12-02: `mvn clean package` -> BUILD SUCCESS, 628 tests, 0 failures.
- 2026-12-02: `ServicioActivosTest` (12 tests), `ContabilizadorEventosErpTest` -> pass (T09.1/T09.2/T09.4).
- 2026-12-02: `ServicioAsientosPendientesTest`, `ServicioVentasTest` -> pass.
- 2026-12-02: `ServicioAsientosTest`, `ServicioPeriodosTest`, `ServicioAsientosNumeracionTest` -> pass.
- `pnpm run lint -- --max-warnings=0 && pnpm run test && pnpm run build` -> pass, 65 tests.
- `git status --short --branch` -> feature branch with T09.4 code committed and docs updated.

## Blockers or uncertainties
- Current admin password is unknown to the agent; user must provide it for authenticated smoke tests.

## Pre-existing or unrelated changes
- None observed.
