# Decisions

- 2026-12-01: Accounting becomes the primary navigation surface; DIAN inbox is labeled "Asentar facturacion".
- 2026-12-01: Unreachable accounting/import/migration pages are exposed before deletion.
- 2026-12-01: Period closing uses one guarded flow instead of `cerrar-registro`.
- 2026-12-01: PUC remains version-aware by regime and syncs from the global catalog.
- 2026-12-01: No credentials, tokens, private data, or sensitive command output are stored in tracking docs.
- 2026-12-01: `main` promotion requires explicit user approval.
- 2026-12-02: T09.1 uses default debit `151405` and credit `220505` because `ActivoRequestDto` has no IVA, vendor, or payment fields; category-to-PUC mapping is deferred to T09.3.
