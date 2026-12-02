# Decisions

- 2026-12-01: Accounting becomes the primary navigation surface; DIAN inbox is labeled "Asentar facturacion".
- 2026-12-01: Unreachable accounting/import/migration pages are exposed before deletion.
- 2026-12-01: Period closing uses one guarded flow instead of `cerrar-registro`.
- 2026-12-01: PUC remains version-aware by regime and syncs from the global catalog.
- 2026-12-01: No credentials, tokens, private data, or sensitive command output are stored in tracking docs.
- 2026-12-01: `main` promotion requires explicit user approval.
- 2026-12-02: T09.1 uses default debit `151405` and credit `220505` because `ActivoRequestDto` has no IVA, vendor, or payment fields; category-to-PUC mapping is deferred to T09.3.
- 2026-12-02: T09.2 models retiro sin contraprestación because `BajaActivoRequestDto` only has `fechaBaja` and `motivo`: debit `159215` and `531020`, credit `151405`; sale proceeds/gain/loss are not modeled yet.
- 2026-12-02: T09.3 category-to-PUC mapping uses keyword matching on normalized `categoria`: if contains "software", "licencia", "intangible", "aplicacion", "programa" -> `170505` (Software); otherwise -> `151405` (Equipo de oficina). Normalization lowercases, trims, replaces accented vowels (áéíóúñ).
