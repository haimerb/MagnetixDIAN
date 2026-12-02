# Validation

## Baseline
- 2026-12-01: `git status --short --branch` -> clean feature branch.
- 2026-12-01: Issue #328 -> CLOSED.
- 2026-12-01: Issue #330 -> OPEN.

## Passed
- 2026-12-02: backend `mvn clean package` -> 623 tests, 0 failures, 0 errors (T09.3 adds 4 tests).
- 2026-12-02: `ServicioAsientosTest`, `ServicioPeriodosTest`, `ServicioAsientosNumeracionTest` -> pass.
- 2026-12-02: `ServicioActivosTest`, `ContabilizadorEventosErpTest` -> pass (T09.1/T09.2).
- 2026-12-02: `ServicioAsientosPendientesTest`, `ServicioVentasTest` -> pass.
- 2026-12-02: frontend `pnpm run lint -- --max-warnings=0 && pnpm run test && pnpm run build` -> pass, 65 tests.
- T02 navigation tests/build.
- T05 period closing, reopen audit, closing/opening entry tests.
- T06 PUC tests.
- T07 entry status, manual UI, reversal, and concurrent numbering tests.
- T08 ERP traceability and pending retry tests.
- T09.1 fixed asset acquisition event and entry tests.
- T09.2 fixed asset disposal event, duplicate rejection, and entry tests.
- T09.3 category-to-PUC mapping tests: `MapeoCuentasActivoTest` (2), `ContabilizadorEventosErpTest` software acquisition/disposal (2), `ServicioActivosTest` category assertion (1).

## Pending
- T09.3-T09.4 fixed asset lifecycle tests.
- T10 tax report tests.
- T11 exogena XSD/mapping tests.
- T12 report/reconciliation/performance tests.
- T13 mobile/accessibility/E2E tests.
- T14 CI/release/production smoke.
