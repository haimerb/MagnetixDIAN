# Tasks

## T00 - Baseline and issue state
- [x] T00.1 Verify and close issue #328.
- [x] T00.2 Confirm develop clean and synchronized.
- [x] T00.3 Create epic issue #330.
- [x] T00.4 Create feature branch.
- [x] T00.5 Create durable contract files.
- Status: done
- Evidence: issue #328 closed; issue #330 created; branch `feature/330-erp-contable-producto-estrella`; contract files created.

## T01 - Contract and feature track
- [x] T01.1 Create `docs/features/README.md`.
- [x] T01.2 Create contract, tasks, checkpoint, decisions, validation files.
- Status: done
- Evidence: files created in `docs/features/contabilidad-producto-estrella/`.

## T02 - Navigation and IA
- [x] T02.1 Separate "Contabilidad" from "Asentar facturacion" in `AppLayout.tsx`.
- [x] T02.2 Fix active-state logic.
- [x] T02.3 Add `PageHeader` to `ContabilidadPage.tsx`.
- [x] T02.4 Update affected tests/E2E.
- Status: done
- Dependencies: T01

## T03 - Dashboard as accounting hub
- [x] T03.1 Replace legacy KPIs with accounting KPIs.
- [x] T03.2 Add quick actions to accounting tabs.
- [x] T03.3 Fix empty-state CTA.
- [x] T03.4 Add first-use banner.
- Status: done
- Dependencies: T02

## T04 - Onboarding and unreachable pages
- [x] T04.1 Expose or remove dead accounting/import/migration pages.
- [x] T04.2 Add guided first-run path.
- [x] T04.3 Add post-registration guidance.
- Status: done
- Dependencies: T02

## T05 - Period closing correctness
- [x] T05.1 Remove or gate `cerrar-registro`.
- [x] T05.2 Prevent reopening closed periods.
- [x] T05.3 Add close guards.
- [x] T05.4 Generate closing/opening entries.
- [x] T05.5 Add reopen audit.
- Status: done
- Evidence: closing entry is generated on period close; opening entry is generated for the next open period when it exists and has no prior `APERTURA` entry.
- Dependencies: T01

## T06 - PUC version and account management
- [x] T06.1 Filter `asegurar` by active version.
- [x] T06.2 Sync global catalog changes.
- [x] T06.3 Make PUC tab use company ID.
- [x] T06.4 Add manual account creation UI.
- Status: done
- Dependencies: T05

## T07 - Entry workflow and manual UI
- [x] T07.1 Add entry status transitions.
- [x] T07.2 Add manual create/reversal UI.
- [x] T07.3 Fix concurrent numbering.
- Status: done
- Evidence: `BORRADOR`/`CONTABILIZADO`/`APROBADO`/`ANULADO` transitions guarded in `ServicioAsientos`; `PATCH /asientos/{asientoId}/estado`; UI actions for draft, approve, return and reversal; pessimistic period lock before assigning numbers.
- Dependencies: T05, T06

## T08 - ERP traceability and pending entries
- [x] T08.1 Propagate third-party IDs in ERP events.
- [x] T08.2 Resolve orphan `PedidoAprobadoEvent`.
- [x] T08.3 Add pending accounting retry surface.
- Status: done
- Evidence: ERP events resolve `tercero_contable.id` by document; `PedidoAprobadoEvent` removed because order approval is not an accounting event (revenue is driven by `FacturaEmitidaEvent`); pending entries expose `GET /asientos-pendientes` and `POST /asientos-pendientes/{id}/reintentar` plus the `Pendientes` tab.
- Dependencies: T07

## T09 - Fixed assets accounting lifecycle
- [x] T09.1 Generate acquisition entries.
- [x] T09.2 Generate disposal entries.
- [x] T09.3 Add category-to-PUC mapping.
- [x] T09.4 Add partial/scheduled depreciation.
- Status: done
- Evidence: alta de activo publica `ActivoAdquiridoEvent` (débito `151405` / crédito `220505`, tipo `ADQUISICION_ACTIVO`); baja publica `ActivoDadoBajaEvent` (débito `159215` + `531020`, crédito `151405`, tipo `BAJA_ACTIVO`); depreciación mensual programada con `@Scheduled(cron = "${magnetixdian.cron.depreciacion:0 0 3 1 * *}")` en `ServicioActivos.ejecutarDepreciacionMensual()`, pro-rata diaria para adquisiciones a mitad de mes, débito `516015` / crédito `159215`, evento `DEPRECIACION_CALCULADA`; método sobrecargado `procesarDepreciacionEmpresa(Long empresaId, String periodoStr, LocalDate fechaCalculo)` para testabilidad; cubierto por `ServicioActivosTest` (12 tests) y `ContabilizadorEventosErpTest`.
- Dependencies: T06, T07

## T10 - Tax accounting correctness
- [x] T10.1 Fix tax SQL filters and counts.
- [x] T10.2 Generate tax causation entries.
- [ ] T10.3 Add declaration artifacts.
- Status: in progress
- Dependencies: T07, T08
- Evidence: query in `ImpuestoPagoRepository.sumarPorEmpresaImpuestoPeriodo` ahora exige `c.empresa_id = :empresaId` (sin filtrar por `p.empresa_id` a medias) y filtra por `p.fecha` (fecha de pago) dentro del periodo solicitado, en lugar de `c.fecha` (fecha de causación). Backend 628 tests verdes.
  - Creado `ImpuestoCausadoEvent` en `domain/erp/evento/` con campos: empresaId, causacionId, impuestoCodigo, conceptoCodigo, origen, origenId, terceroId, periodo, fecha, base, tarifa, valor, causedAt.
  - `ServicioCausacionImpuestos.causar()` publica evento tras guardar `ImpuestoCausacionJpa`.
  - Listener `ContabilizadorImpuestos` ( `@TransactionalEventListener(phase = AFTER_COMMIT)` ) genera asientos por código:
    - 01 IVA: FACTURA/NOTA_DEBITO → débito 130505 CLIENTES / crédito 240805 IVA_GENERADO; COMPRA/NOTA_CREDITO_PROVEEDOR → débito 135515 IVA_DESCONTABLE / crédito 220505 PROVEEDORES.
    - 05 RETENCION_FUENTE: crédito 236505 RETENCION_FUENTE; débito CLIENTES (venta) o PROVEEDORES (compra) o CAJA.
    - 06 RETENCION_IVA: crédito 135520 RETENCIONES; débito CLIENTES/PROVEEDORES/CAJA.
    - 07 RETENCION_ICA: crédito 135520 RETENCIONES; débito CLIENTES/PROVEEDORES/CAJA.
  - Fallback: registra en `AsientoPendienteJpa` si falla `servicioAsientos.crear`.
  - Tests: 8 tests en `ContabilizadorImpuestosTest` cubren los 4 códigos, valor cero, impuesto no soportado y fallback pendiente. Backend 636 tests verdes.

## T11 - Exogena reliability
- [ ] T11.1 Validate account-concept mappings.
- [ ] T11.2 Improve mapping/error UI.
- [ ] T11.3 Clarify duplicate exogena surfaces.
- Status: pending
- Dependencies: T06, T10

## T12 - Reports, reconciliation, performance
- [ ] T12.1 Validate accounting equation in balance sheet.
- [ ] T12.2 Make third-party balances nature-aware.
- [ ] T12.3 Fix cash flow signs.
- [ ] T12.4 Expand reconciliation to ERP purchases/treasury.
- [ ] T12.5 Push report filtering/pagination to DB.
- Status: pending
- Dependencies: T07, T08, T10

## T13 - UI states, mobile, accessibility, E2E
- [ ] T13.1 Add retry actions to accounting error states.
- [ ] T13.2 Standardize empty/loading states.
- [ ] T13.3 Improve mobile tables.
- [ ] T13.4 Replace index keys.
- [ ] T13.5 Add accounting E2E coverage.
- Status: pending
- Dependencies: T02, T03, T04, T07, T11, T12

## T14 - Release and promotion
- [ ] T14.1 Open PR to develop and verify CI.
- [ ] T14.2 Release/tag/back-merge.
- [ ] T14.3 Production smoke.
- [ ] T14.4 Request approval before main.
- Status: pending
- Dependencies: all previous
