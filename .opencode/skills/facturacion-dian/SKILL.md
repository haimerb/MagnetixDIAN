---
name: facturacion-dian
description: Use when working on facturación electrónica DIAN in MagnetixDIAN — emisión de FEV/notas/documento soporte, CUFE/CUDE, UBL 2.1, DianExtensions, firma XAdES, PDF/QR, canales de transmisión (PAC/DIAN) o catálogos DIAN. Keywords: factura, CUFE, CUDE, UBL, XAdES, DIAN, PAC, RADIAN, DianExtensions, FEV.
---

# Facturación electrónica DIAN (MagnetixDIAN)

Norma: **Anexo Técnico de Factura Electrónica de Venta v1.9** (Res. 000165 de 2023), UBL 2.1. Modelo **multi-tenant**: cada `empresa` emite con su propia `empresa_fe_config`.

## Mapa de archivos

```
backend/src/main/java/com/magnetixdian/
  domain/factura/        # FacturaDatos, LineaFactura, ImpuestoFactura, TipoDocumento, DatosEmisor/Adquirente
  domain/cufe/           # CufeCalculator (CUFE/CUDE + softwareSecurityCode), QrUrlGenerator
  domain/firma/          # FirmadorXml, FirmadorNoOp (default), FirmadorXades (Santuario+BC)
  domain/transmision/    # CanalTransmision, ResultadoTransmision
  domain/rule/factura/   # ReglaFactura + reglas FE-001..FE-005 + ValidadorFactura
  infrastructure/xml/    # GeneradorUblFactura, GeneradorAttachedDocument, GeneradorApplicationResponse
  infrastructure/pdf/    # GeneradorPdfFactura (OpenPDF + ZXing)
  infrastructure/transmision/  # CanalSimulado, pac/ClientePac, dian/ClienteDianSoap
  application/           # ServicioFacturacion, ServicioConfigFe, ServicioFirma, ServicioTransmision, ServicioNumeracion
  interfaces/rest/       # FacturaController (/api/facturacion/**), ConfiguracionFeController
  db/migration/V4,V5     # esquema + catálogos DIAN
```

## Mecanismos de control (SHA-384)

`CufeCalculator.calcular(FacturaDatos)` — concatenación exacta v1.9:
`NumFac + FecFac(yyyy-MM-dd) + HorFac(HH:mm:ss-05:00) + ValFac + CodImp1+ValImp1 + CodImp2+ValImp2 + CodImp3+ValImp3 + ValTot + NitOFE + NumAdq + ClTec + TipoAmbiente` → SHA-384 hex.
- Códigos de tributo: **IVA=01, INC=04, ICA=03**. Valores con 2 decimales.
- Factura (01) usa **CUFE**; notas (91/92) y doc soporte (05) usan **CUDE**.
- `softwareSecurityCode = SHA-384(softwareId + softwarePin + numeroDocumento)` → `sts:SoftwareSecurityCode`.
- `ClTec` = `software_pin` (clave técnica del software).

`QrUrlGenerator.generar(cufe, ambiente)`: prod `catalogo-vpfe.dian.gov.co/document/searchqr?documentkey=<CUFE>`, habilitación con `-hab`.

## UBL y DianExtensions

- Namespaces: `cbc`=CommonBasicComponents-2, `cac`=CommonAggregateComponents-2, `ext`=CommonExtensionComponents-2, `sts`=`dian:gov:co:facturaelectronica:Structures-2-1`, `ds`=xmldsig.
- Raíz según `TipoDocumento`: `Invoice` / `CreditNote` / `DebitNote`.
- `ProfileID`: ambiente habilitación = `2`, producción = `1` (ver `TipoDocumento.getProfileId` y `FacturaDatos.ambiente`).
- `sts:DianExtensions` incluye `InvoiceControl` (autorización, período, prefijo/from/to), `SoftwareProvider` (SoftwareID + SoftwareSecurityCode), `AuthorizationProvider`, `QRCode`.

## Firma (XAdES-EPES)

- Pluggable: sin certificado → `FirmadorNoOp` (devuelve el XML intacto). Con `.p12` → `FirmadorXades`.
- Algoritmos: **C14N EXCLUSIVE**, **RSA-SHA256**, digest SHA-256. Firma enveloped + `xades:SignedProperties`.
- Política DIAN v2: URL `https://facturaelectronica.dian.gov.co/politicadefirma/v2/politicadefirmav2.pdf`, hash `dMoMvtcG5aIzgYo0tIsSQeVJBD7IZQ2ImM/7g2GRNRw=`.
- Dependencias: `org.apache.santuario:xmlsec` + `org.bouncycastle:bcpkix-jdk18on`.

## Transmisión

Seleccionable por `empresa_fe_config.canal`:
- `SIMULADO` (default en dev) → `CanalSimulado`, acepta sin contactar DIAN.
- `PAC` → `ClientePac` (REST genérico, preset Factus; `pac_base_url`, `pac_api_key`).
- `DIAN` → `ClienteDianSoap` (`SendBillSync`; hab `vpfe-hab.dian.gov.co`, prod `vpfe.dian.gov.co`).

Ambiente: **1=producción, 2=habilitación** (default 2).

## Reglas y numeración

- Añadir regla FE: crear clase que implemente `ReglaFactura` como `@Component` en `domain/rule/factura/` — la auto-detecta `ValidadorFactura`. Códigos actuales: FE-001 obligatorios, FE-002 DV del NIT, FE-003 líneas, FE-004 cuadre de totales, FE-005 rango/vigencia de resolución.
- Numeración: `ServicioNumeracion.siguiente()` con `@Lock(PESSIMISTIC_WRITE)` sobre `consecutivo` (empresa+prefijo+tipo). No asignar números fuera de este servicio.

## Catálogos (`catalogo_dian.tipo`)

`TIPO_DOCUMENTO`, `TRIBUTO`, `TIPO_OPERACION`, `UNIDAD`, `FORMA_PAGO`, `MEDIO_PAGO`, `RESPONSABILIDAD`, `TIPO_IDENTIFICACION`, `TIPO_EVENTO`. Consulta: `GET /api/facturacion/catalogo/{tipo}`.

## Flujo de emisión

`POST /api/facturacion/{empresaId}/emitir` → valida (`ValidadorFactura`) → numera → genera UBL → firma → calcula CUFE → QR → transmite → persiste `factura` + líneas + impuestos + `factura_evento`.

## Gotchas

- **No** meter entidades JPA en DTOs (open-in-view=false): usar `interfaces/dto/*`.
- `GET /api/facturacion/catalogo/{tipo}` es literal y gana sobre `/{empresaId}/{id}` (PathPattern).
- Config: los secretos (pin, api key, contraseña cert) no se devuelven; `null` al guardar = conservar.
- `dv` en BD es `INT`; columnas de severidad usan `regla.severidad` VARCHAR(15).
- Para probar sin certificado ni PAC: `canal=SIMULADO`, `ambiente=2`.
