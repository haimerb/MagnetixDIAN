INSERT INTO dian_concepto (ano, formato, codigo_concepto, descripcion, tipo_tercero, tipo_documento, valor_minimo)
SELECT anio.ano, '1001', 'IVA_GENERADO', 'IVA generado', 'JURIDICA', 'NIT', 0
FROM generate_series(2025, EXTRACT(YEAR FROM CURRENT_DATE)::int + 1) AS anio(ano)
WHERE NOT EXISTS (
    SELECT 1 FROM dian_concepto c
    WHERE c.ano = anio.ano AND c.formato = '1001' AND c.codigo_concepto = 'IVA_GENERADO'
);

INSERT INTO dian_concepto (ano, formato, codigo_concepto, descripcion, tipo_tercero, tipo_documento, valor_minimo)
SELECT anio.ano, '1004', '0001', 'Concepto genérico 1004', NULL, NULL, 0
FROM generate_series(2025, EXTRACT(YEAR FROM CURRENT_DATE)::int + 1) AS anio(ano)
WHERE NOT EXISTS (
    SELECT 1 FROM dian_concepto c
    WHERE c.ano = anio.ano AND c.formato = '1004' AND c.codigo_concepto = '0001'
);

UPDATE dian_cuenta_concepto dcc
SET concepto_id = nuevo.id
FROM dian_concepto nuevo
JOIN dian_concepto anterior
  ON anterior.ano = nuevo.ano
 AND anterior.formato = '1001'
 AND anterior.codigo_concepto = '1004'
WHERE dcc.ano = nuevo.ano
  AND dcc.concepto_id = anterior.id
  AND dcc.cuenta_codigo IN ('240805', '240810')
  AND nuevo.formato = '1001'
  AND nuevo.codigo_concepto = 'IVA_GENERADO';

UPDATE dian_concepto
SET descripcion = 'Descuentos tributarios solicitados'
WHERE formato = '1001'
  AND codigo_concepto = '1004'
  AND descripcion = 'IVA generado';
