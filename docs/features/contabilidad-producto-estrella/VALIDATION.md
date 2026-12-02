# Validation

## Baseline
- 2026-12-01: `git status --short --branch` -> clean feature branch.
- 2026-12-01: Issue #328 -> CLOSED.
- 2026-12-01: Issue #330 -> OPEN.

## Passed
- 2026-12-02: backend `mvn clean package` -> 615 tests, 0 failures, 0 errors.
- 2026-12-02: `ServicioAsientosTest`, `ServicioPeriodosTest`, `ServicioAsientosNumeracionTest` -> pass.
- 2026-12-02: `ServicioAsientosPendientesTest`, `ServicioVentasTest`, `ContabilizadorEventosErpTest` -> pass.
- 2026-12-02: frontend `pnpm run lint -- --max-warnings=0 && pnpm run test && pnpm run build` -> pass, 65 tests.
- T02 navigation tests/build.
- T05 period closing, reopen audit, closing/opening entry tests.
- T06 PUC tests.
- T07 entry status, manual UI, reversal, and concurrent numbering tests.
- T08 ERP traceability and pending retry tests.

## Pending
- T09 fixed asset tests.
- T10 tax report tests.
- T11 exogena XSD/mapping tests.
- T12 report/reconciliation/performance tests.
- T13 mobile/accessibility/E2E tests.
- T14 CI/release/production smoke.
