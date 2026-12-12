import { useCallback, useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import FormControl from '@mui/material/FormControl'
import Grid from '@mui/material/Grid2'
import InputLabel from '@mui/material/InputLabel'
import MenuItem from '@mui/material/MenuItem'
import Select from '@mui/material/Select'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import BalanceOutlinedIcon from '@mui/icons-material/BalanceOutlined'
import FileDownloadOutlinedIcon from '@mui/icons-material/FileDownloadOutlined'
import {
  exportarReporteContable,
  obtenerBalanceComprobacion,
  obtenerBalanceGeneral,
  obtenerBalanceGeneralComparativo,
  obtenerBalanceGeneralNiif,
  obtenerEstadoResultados,
  obtenerEstadoResultadosComparativo,
  obtenerEstadoResultadosNiif,
  obtenerFlujoEfectivo,
  type BalanceComprobacion,
  type EstadoFinanciero,
  type EstadoFinancieroComparativo,
  type EstadoFinancieroNiif,
  type EstadoResultadosNiif,
  type FiltrosReporteContable,
  type FlujoEfectivo,
  type FormatoExportacionContable,
  type ReporteContableExportable,
} from '../../api/client'
import SectionCard from '../../components/ui/SectionCard'
import StatCard from '../../components/ui/StatCard'
import { descargarBlob } from '../../utils/descargarArchivo'
import { money } from '../facturacion/calculos'
import TablaDatos, { type ColumnaTabla, type FilaTabla } from './TablaDatos'

type BalancesTabProps = {
  empresaId: number | null
  cargandoEmpresa: boolean
}

type TipoBalance =
  | 'comprobacion'
  | 'general'
  | 'generalNiif'
  | 'generalComparativo'
  | 'resultados'
  | 'resultadosNiif'
  | 'resultadosComparativo'
  | 'flujo'

const REPORTE_POR_TIPO: Record<TipoBalance, ReporteContableExportable> = {
  comprobacion: 'balance-comprobacion',
  general: 'balance-general',
  generalNiif: 'balance-general-niif',
  generalComparativo: 'balance-general-comparativo',
  resultados: 'estado-resultados',
  resultadosNiif: 'estado-resultados-niif',
  resultadosComparativo: 'estado-resultados-comparativo',
  flujo: 'flujo-efectivo',
}

const COLUMNAS_SALDOS: ColumnaTabla[] = [
  { id: 'grupo', label: 'Grupo' },
  { id: 'codigo', label: 'Código' },
  { id: 'nombre', label: 'Cuenta' },
  { id: 'saldoInicial', label: 'Inicial', align: 'right' },
  { id: 'debito', label: 'Débito', align: 'right' },
  { id: 'credito', label: 'Crédito', align: 'right' },
  { id: 'saldoFinal', label: 'Final', align: 'right' },
]

const COLUMNAS_COMPARATIVO: ColumnaTabla[] = [
  { id: 'grupo', label: 'Grupo' },
  { id: 'codigo', label: 'Código' },
  { id: 'nombre', label: 'Cuenta' },
  { id: 'saldoActual', label: 'Actual', align: 'right' },
  { id: 'saldoComparativo', label: 'Anterior', align: 'right' },
  { id: 'variacion', label: 'Variación', align: 'right' },
]

const COLUMNAS_FLUJO: ColumnaTabla[] = [
  { id: 'fecha', label: 'Fecha' },
  { id: 'codigoCuenta', label: 'Cuenta' },
  { id: 'numeroAsiento', label: 'Asiento' },
  { id: 'descripcion', label: 'Descripción' },
  { id: 'debito', label: 'Entrada', align: 'right' },
  { id: 'credito', label: 'Salida', align: 'right' },
  { id: 'saldo', label: 'Acumulado', align: 'right' },
]

function hoy() {
  return new Date().toISOString().slice(0, 10)
}

function esComparativo(tipo: TipoBalance) {
  return tipo === 'generalComparativo' || tipo === 'resultadosComparativo'
}

function esFechaCorte(tipo: TipoBalance) {
  return tipo === 'general' || tipo === 'generalNiif' || tipo === 'generalComparativo'
}

export default function BalancesTab({ empresaId, cargandoEmpresa }: BalancesTabProps) {
  const [tipo, setTipo] = useState<TipoBalance>('comprobacion')
  const [fechaDesde, setFechaDesde] = useState(hoy)
  const [fechaHasta, setFechaHasta] = useState(hoy)
  const [comprobacion, setComprobacion] = useState<BalanceComprobacion | null>(null)
  const [estado, setEstado] = useState<EstadoFinanciero | null>(null)
  const [niif, setNiif] = useState<EstadoFinancieroNiif | null>(null)
  const [resultadosNiif, setResultadosNiif] = useState<EstadoResultadosNiif | null>(null)
  const [comparativo, setComparativo] = useState<EstadoFinancieroComparativo | null>(null)
  const [flujo, setFlujo] = useState<FlujoEfectivo | null>(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [exportando, setExportando] = useState<FormatoExportacionContable | null>(null)
  const [errorExportacion, setErrorExportacion] = useState<string | null>(null)

  const exportar = useCallback(
    async (formato: FormatoExportacionContable) => {
      if (empresaId == null) return
      setExportando(formato)
      setErrorExportacion(null)
      const filtros: FiltrosReporteContable = {}
      if (esFechaCorte(tipo)) {
        if (fechaHasta) filtros.fechaCorte = fechaHasta
      } else {
        if (fechaDesde) filtros.fechaDesde = fechaDesde
        if (fechaHasta) filtros.fechaHasta = fechaHasta
      }
      const fechaArchivo = fechaHasta || fechaDesde || hoy()
      try {
        const reporte = REPORTE_POR_TIPO[tipo]
        const blob = await exportarReporteContable(empresaId, reporte, formato, filtros)
        descargarBlob(blob, `${reporte}-${fechaArchivo}.${formato}`)
      } catch {
        setErrorExportacion('No se pudo exportar el reporte.')
      } finally {
        setExportando(null)
      }
    },
    [empresaId, fechaDesde, fechaHasta, tipo],
  )

  const consultar = useCallback(async () => {
    if (empresaId == null) {
      setCargando(false)
      return
    }
    setCargando(true)
    setError(null)
    try {
      if (tipo === 'comprobacion') {
        setComprobacion(await obtenerBalanceComprobacion(empresaId, fechaDesde, fechaHasta))
      } else if (tipo === 'general') {
        setEstado(await obtenerBalanceGeneral(empresaId, fechaHasta))
      } else if (tipo === 'generalNiif') {
        setNiif(await obtenerBalanceGeneralNiif(empresaId, fechaHasta))
      } else if (tipo === 'generalComparativo') {
        setComparativo(await obtenerBalanceGeneralComparativo(empresaId, fechaHasta))
      } else if (tipo === 'resultados') {
        setEstado(await obtenerEstadoResultados(empresaId, fechaDesde, fechaHasta))
      } else if (tipo === 'resultadosNiif') {
        setResultadosNiif(await obtenerEstadoResultadosNiif(empresaId, fechaDesde, fechaHasta))
      } else if (tipo === 'resultadosComparativo') {
        setComparativo(await obtenerEstadoResultadosComparativo(empresaId, fechaDesde, fechaHasta))
      } else {
        setFlujo(await obtenerFlujoEfectivo(empresaId, fechaDesde, fechaHasta))
      }
    } catch {
      setError('No se pudo consultar el reporte contable.')
    } finally {
      setCargando(false)
    }
  }, [empresaId, fechaDesde, fechaHasta, tipo])

  useEffect(() => {
    consultar()
  }, [consultar])

  const filas: FilaTabla[] = comprobacion
    ? comprobacion.cuentas.map((cuenta) => ({
        id: cuenta.codigo,
        celdas: {
          grupo: cuenta.tipo,
          codigo: cuenta.codigo,
          nombre: cuenta.nombre,
          saldoInicial: money(cuenta.saldoInicial),
          debito: money(cuenta.debito),
          credito: money(cuenta.credito),
          saldoFinal: money(cuenta.saldoFinal),
        },
      }))
    : (estado?.grupos ?? niif?.grupos ?? resultadosNiif?.grupos ?? []).flatMap((grupo) =>
        grupo.cuentas.map((cuenta) => ({
          id: `${grupo.nombre}-${cuenta.codigo}`,
          celdas: {
            grupo: grupo.nombre,
            codigo: cuenta.codigo,
            nombre: cuenta.nombre,
            saldoInicial: money(cuenta.saldoInicial),
            debito: money(cuenta.debito),
            credito: money(cuenta.credito),
            saldoFinal: money(cuenta.saldoFinal),
          },
        })),
      )

  const filasComparativo: FilaTabla[] = (comparativo?.grupos ?? []).flatMap((grupo) =>
    grupo.cuentas.map((cuenta) => ({
      id: `${grupo.nombre}-${cuenta.codigo}`,
      celdas: {
        grupo: grupo.nombre,
        codigo: cuenta.codigo,
        nombre: cuenta.nombre,
        saldoActual: money(cuenta.saldoActual),
        saldoComparativo: money(cuenta.saldoComparativo),
        variacion: money(cuenta.saldoActual - cuenta.saldoComparativo),
      },
    })),
  )

  const filasFlujo: FilaTabla[] = (flujo?.movimientos ?? []).map((movimiento) => ({
    id: `${movimiento.numeroAsiento}-${movimiento.codigoCuenta}-${movimiento.fecha}`,
    celdas: {
      fecha: movimiento.fecha,
      codigoCuenta: movimiento.codigoCuenta,
      numeroAsiento: movimiento.numeroAsiento,
      descripcion: movimiento.descripcion ?? '—',
      debito: money(movimiento.debito),
      credito: money(movimiento.credito),
      saldo: money(movimiento.saldo),
    },
  }))

  const filasDetalle = tipo === 'flujo'
    ? filasFlujo
    : esComparativo(tipo)
      ? filasComparativo
      : filas

  const columnas = tipo === 'flujo'
    ? COLUMNAS_FLUJO
    : esComparativo(tipo)
      ? COLUMNAS_COMPARATIVO
      : COLUMNAS_SALDOS

  const total = tipo === 'comprobacion'
    ? (comprobacion?.totalSaldoFinal ?? 0)
    : tipo === 'generalNiif'
      ? (niif?.totalActivo ?? 0)
      : tipo === 'resultadosNiif'
        ? (resultadosNiif?.resultadoEjercicio ?? 0)
        : esComparativo(tipo)
        ? (comparativo?.totalActual ?? 0)
        : (estado?.total ?? flujo?.neto ?? 0)

  const subtituloDetalle = esComparativo(tipo) && comparativo
    ? `Actual: ${comparativo.desdeActual} → ${comparativo.hastaActual} · Anterior: ${comparativo.desdeComparativo} → ${comparativo.hastaComparativo}`
    : 'Saldos por cuenta del reporte seleccionado'

  return (
    <Box component="section" sx={{ display: 'grid', gap: 3 }}>
      {error && <Alert severity="error">{error}</Alert>}
      {errorExportacion && <Alert severity="error">{errorExportacion}</Alert>}
      <SectionCard title="Filtros" subtitle="Tipo de reporte y periodo">
        <Grid container spacing={2}>
          <Grid size={{ xs: 12, md: 4 }}>
            <FormControl fullWidth size="small">
              <InputLabel id="tipo-balance-label">Reporte</InputLabel>
              <Select
                labelId="tipo-balance-label"
                value={tipo}
                onChange={(event) => setTipo(event.target.value as TipoBalance)}
              >
                <MenuItem value="comprobacion">Balance de comprobación</MenuItem>
                <MenuItem value="general">Balance general</MenuItem>
                <MenuItem value="generalNiif">Balance general NIIF</MenuItem>
                <MenuItem value="generalComparativo">Balance general comparativo</MenuItem>
                <MenuItem value="resultados">Estado de resultados</MenuItem>
                <MenuItem value="resultadosNiif">Estado de resultados NIIF</MenuItem>
                <MenuItem value="resultadosComparativo">Estado de resultados comparativo</MenuItem>
                <MenuItem value="flujo">Flujo de efectivo</MenuItem>
              </Select>
            </FormControl>
          </Grid>
          {!esFechaCorte(tipo) && (
            <Grid size={{ xs: 12, md: 2 }}>
              <TextField
                fullWidth
                size="small"
                type="date"
                label="Desde"
                slotProps={{ inputLabel: { shrink: true } }}
                value={fechaDesde}
                onChange={(event) => setFechaDesde(event.target.value)}
              />
            </Grid>
          )}
          <Grid size={{ xs: 12, md: 2 }}>
            <TextField
              fullWidth
              size="small"
              type="date"
              label={esFechaCorte(tipo) ? 'Fecha de corte' : 'Hasta'}
              slotProps={{ inputLabel: { shrink: true } }}
              value={fechaHasta}
              onChange={(event) => setFechaHasta(event.target.value)}
            />
          </Grid>
          <Grid size={{ xs: 12, md: 6 }}>
            <Stack direction="row" spacing={1}>
              <Button fullWidth variant="contained" onClick={consultar} disabled={empresaId == null}>
                Consultar
              </Button>
              <Button
                fullWidth
                variant="outlined"
                startIcon={<FileDownloadOutlinedIcon />}
                onClick={() => exportar('xlsx')}
                disabled={empresaId == null || exportando !== null}
              >
                Excel
              </Button>
              <Button
                fullWidth
                variant="outlined"
                startIcon={<FileDownloadOutlinedIcon />}
                onClick={() => exportar('pdf')}
                disabled={empresaId == null || exportando !== null}
              >
                PDF
              </Button>
            </Stack>
          </Grid>
        </Grid>
        {esComparativo(tipo) && (
          <Alert severity="info" sx={{ mt: 2 }}>
            El periodo comparativo se calcula automáticamente contra el mismo rango del año anterior.
          </Alert>
        )}
      </SectionCard>

      {tipo === 'generalNiif' && niif ? (
        <>
          <Grid container spacing={2}>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard tone="primary" label="Activo" value={money(niif.totalActivo)} icon={<BalanceOutlinedIcon />} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard tone="warning" label="Pasivo" value={money(niif.totalPasivo)} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard tone="info" label="Patrimonio" value={money(niif.totalPatrimonio)} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard tone="success" label="Resultado del ejercicio" value={money(niif.resultadoEjercicio)} />
            </Grid>
          </Grid>
          <Alert severity={niif.ecuacionCuadra ? 'success' : 'warning'}>
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
              <span>Activo = Pasivo + Patrimonio + Resultado</span>
              <Chip
                size="small"
                color={niif.ecuacionCuadra ? 'success' : 'warning'}
                label={niif.ecuacionCuadra ? 'Ecuación cuadra' : 'Ecuación no cuadra'}
              />
            </Stack>
          </Alert>
        </>
      ) : tipo === 'resultadosNiif' && resultadosNiif ? (
        <>
          <Grid container spacing={2}>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard tone="primary" label="Ingresos operacionales" value={money(resultadosNiif.totalIngresosOperacionales)} icon={<BalanceOutlinedIcon />} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard tone="warning" label="Utilidad bruta" value={money(resultadosNiif.utilidadBruta)} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard tone="info" label="Utilidad operacional" value={money(resultadosNiif.utilidadOperacional)} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard tone="success" label="Resultado del ejercicio" value={money(resultadosNiif.resultadoEjercicio)} />
            </Grid>
          </Grid>
          <Alert severity="info">
            Utilidad bruta = ingresos operacionales − costo de ventas · Utilidad operacional = utilidad bruta − gastos operacionales
          </Alert>
        </>
      ) : (
        <Grid container spacing={2}>
          {esComparativo(tipo) && comparativo ? (
            <>
              <Grid size={{ xs: 12, md: 4 }}>
                <StatCard label="Total actual" value={money(comparativo.totalActual)} icon={<BalanceOutlinedIcon />} />
              </Grid>
              <Grid size={{ xs: 12, md: 4 }}>
                <StatCard tone="warning" label="Total anterior" value={money(comparativo.totalComparativo)} />
              </Grid>
              <Grid size={{ xs: 12, md: 4 }}>
                <StatCard
                  tone={comparativo.totalActual - comparativo.totalComparativo >= 0 ? 'success' : 'error'}
                  label="Variación"
                  value={money(comparativo.totalActual - comparativo.totalComparativo)}
                />
              </Grid>
            </>
          ) : (
            <Grid size={{ xs: 12, md: 4 }}>
              <StatCard label="Total del reporte" value={money(total)} icon={<BalanceOutlinedIcon />} />
            </Grid>
          )}
        </Grid>
      )}

      <SectionCard title="Detalle" subtitle={subtituloDetalle} padded={false}>
        <Box sx={{ p: { xs: 2, md: 3 } }}>
          <TablaDatos
            ariaLabel="Detalle del balance"
            columnas={columnas}
            filas={filasDetalle}
            cargando={cargando || cargandoEmpresa}
            iconoVacio={<BalanceOutlinedIcon />}
            tituloVacio="Sin saldos para el periodo"
            descripcionVacio="Asiente la facturación para generar movimientos contables."
          />
        </Box>
      </SectionCard>
    </Box>
  )
}
