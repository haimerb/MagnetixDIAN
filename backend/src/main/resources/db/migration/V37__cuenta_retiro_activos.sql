INSERT INTO cuenta_contable (empresa_id, codigo, nombre, tipo, version_puc, naturaleza, nivel, acepta_auxiliar, activa, cuenta_padre_id)
SELECT NULL, '531020', 'Pérdida en retiro de activos', 'EGRESO', versiones.version_puc, 'DEUDORA', 4, FALSE, TRUE, NULL
FROM (VALUES ('2025'), ('NIIF_FULL'), ('NIIF_PYMES')) AS versiones(version_puc)
WHERE NOT EXISTS (
    SELECT 1 FROM cuenta_contable c
    WHERE c.empresa_id IS NULL AND c.version_puc = versiones.version_puc AND c.codigo = '531020'
);
