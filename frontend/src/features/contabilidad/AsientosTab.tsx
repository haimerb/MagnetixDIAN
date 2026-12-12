import { useCallback, useEffect, useMemo, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Checkbox from '@mui/material/Checkbox'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import FormControlLabel from '@mui/material/FormControlLabel'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import {
  cambiarEstadoAsientoContable,
  conciliarContabilidad,
  crearAsientoContable,
  listarAsientosContables,
  listarCuentasPuc,
  reversarAsientoContable,
  type AsientoContable,
  type FiltrosConciliacion,
  type ResultadoConciliacion,
  type SolicitudLineaAsiento,
} from '../../api/client'
import EstadoChip from '../../components/ui/EstadoChip'
import SectionCard from '../../components/ui/SectionCard'
import SelectorCuenta from '../erp/SelectorCuenta'
import { useRecursoEmpresa } from '../erp/useRecursoEmpresa'
import { money } from '../facturacion/calculos'
import ConciliacionTab from './ConciliacionTab'
import TablaDatos, { type ColumnaTabla, type FilaTabla } from './TablaDatos'

type AsientosTabProps = {
  empresaId: number | null
  cargandoEmpresa: boolean
}

const COLUMNAS: ColumnaTabla[] = [
  { id: 'numero', label: 'Asiento' },
  { id: 'fecha', label: 'Fecha' },
  { id: 'estado', label: 'Estado' },
  { id: 'tipoEvento', label: 'Evento' },
  { id: 'cuenta', label: 'Cuenta' },
  { id: 'descripcion', label: 'Descripción' },
  { id: 'debito', label: 'Débito', align: 'right' },
  { id: 'credito', label: 'Crédito', align: 'right' },
]

function lineaVacia(): SolicitudLineaAsiento {
  return { codigoCuenta: '', descripcion: '', debito: 0, credito: 0 }
}

export default function AsientosTab({ empresaId, cargandoEmpresa }: AsientosTabProps) {
  const [asientos, setAsientos] = useState<AsientoContable[]>([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [conciliacion, setConciliacion] = useState<ResultadoConciliacion | null>(null)
  const [conciliando, setConciliando] = useState(false)
  const [errorConciliacion, setErrorConciliacion] = useState<string | null>(null)
  const [seleccionado, setSeleccionado] = useState<number | null>(null)
  const [dialogo, setDialogo] = useState(false)
  const [guardando, setGuardando] = useState(false)
  const [fecha, setFecha] = useState(new Date().toISOString().slice(0, 10))
  const [descripcion, setDescripcion] = useState('')
  const [tipoEvento, setTipoEvento] = useState('MANUAL')
  const [guardarBorrador, setGuardarBorrador] = useState(false)
  const [lineas, setLineas] = useState<SolicitudLineaAsiento[]>([lineaVacia(), lineaVacia()])
  const cuentasPuc = useRecursoEmpresa(empresaId, listarCuentasPuc)

  const asientoSeleccionado = useMemo(
    () => asientos.find((asiento) => asiento.id === seleccionado) ?? null,
    [asientos, seleccionado],
  )

  const cargarAsientos = useCallback(() => {
    if (empresaId == null) {
      setCargando(false)
      return
    }
    setCargando(true)
    setError(null)
    listarAsientosContables(empresaId)
      .then((datos) => setAsientos(datos))
      .catch(() => setError('No se pudieron cargar los asientos contables.'))
      .finally(() => setCargando(false))
  }, [empresaId])

  useEffect(() => {
    cargarAsientos()
  }, [cargarAsientos])

  const filas = useMemo<FilaTabla[]>(
    () =>
      asientos.flatMap((asiento) =>
        asiento.lineas.length > 0
          ? asiento.lineas.map((linea, indice) => ({
              id: `${asiento.id}-${linea.id}`,
              celdas: {
                numero: indice === 0 ? asiento.numero : '',
                fecha: asiento.fecha,
                estado: indice === 0 ? <EstadoChip estado={asiento.estado} /> : '',
                tipoEvento: asiento.tipoEvento,
                cuenta: linea.codigoCuenta,
                descripcion: linea.descripcion ?? linea.nombreCuenta,
                debito: money(linea.debito),
                credito: money(linea.credito),
              },
            }))
          : [
              {
                id: String(asiento.id),
                celdas: {
                  numero: asiento.numero,
                  fecha: asiento.fecha,
                  estado: <EstadoChip estado={asiento.estado} />,
                  tipoEvento: asiento.tipoEvento,
                  cuenta: '—',
                  descripcion: asiento.descripcion,
                  debito: money(asiento.totalDebito),
                  credito: money(asiento.totalCredito),
                },
              },
            ],
      ),
    [asientos],
  )

  const totales = useMemo(
    () =>
      asientos.reduce(
        (acumulado, asiento) => ({
          debito: acumulado.debito + (asiento.totalDebito ?? 0),
          credito: acumulado.credito + (asiento.totalCredito ?? 0),
        }),
        { debito: 0, credito: 0 },
      ),
    [asientos],
  )

  const onConciliar = useCallback(
    async (filtros: FiltrosConciliacion) => {
      if (empresaId == null) return
      setConciliando(true)
      setErrorConciliacion(null)
      try {
        setConciliacion(await conciliarContabilidad(empresaId, filtros))
      } catch {
        setErrorConciliacion('No se pudo ejecutar la conciliación contable.')
      } finally {
        setConciliando(false)
      }
    },
    [empresaId],
  )

  const crear = useCallback(async () => {
    if (empresaId == null) return
    setGuardando(true)
    setError(null)
    try {
      await crearAsientoContable(empresaId, {
        fecha,
        descripcion,
        tipoEvento,
        lineas: lineas.map((l) => ({ ...l, debito: Number(l.debito) || 0, credito: Number(l.credito) || 0 })),
        estado: guardarBorrador ? 'BORRADOR' : 'CONTABILIZADO',
      })
      setDialogo(false)
      setDescripcion('')
      setGuardarBorrador(false)
      setLineas([lineaVacia(), lineaVacia()])
      cargarAsientos()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo crear el asiento.')
    } finally {
      setGuardando(false)
    }
  }, [empresaId, fecha, descripcion, tipoEvento, lineas, guardarBorrador, cargarAsientos])

  const cambiarEstado = useCallback(
    async (estado: string) => {
      if (empresaId == null || seleccionado == null) return
      setGuardando(true)
      setError(null)
      try {
        await cambiarEstadoAsientoContable(empresaId, seleccionado, estado)
        setSeleccionado(null)
        cargarAsientos()
      } catch (e) {
        setError(e instanceof Error ? e.message : 'No se pudo cambiar el estado del asiento.')
      } finally {
        setGuardando(false)
      }
    },
    [empresaId, seleccionado, cargarAsientos],
  )

  const reversar = useCallback(async () => {
    if (empresaId == null || seleccionado == null) return
    setGuardando(true)
    setError(null)
    try {
      await reversarAsientoContable(empresaId, seleccionado)
      setSeleccionado(null)
      cargarAsientos()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo reversar el asiento.')
    } finally {
      setGuardando(false)
    }
  }, [empresaId, seleccionado, cargarAsientos])

  return (
    <Box component="section" sx={{ display: 'grid', gap: 3 }}>
      {error && <Alert severity="error">{error}</Alert>}
      <SectionCard
        title="Libro diario"
        subtitle="Asientos generados desde documentos DIAN y operaciones ERP"
        actions={
          <Stack direction="row" spacing={1}>
            <Button variant="contained" onClick={() => setDialogo(true)} disabled={empresaId == null}>Nuevo asiento</Button>
            {asientoSeleccionado?.estado === 'BORRADOR' && (
              <Button variant="outlined" onClick={() => void cambiarEstado('CONTABILIZADO')} disabled={guardando}>
                Contabilizar
              </Button>
            )}
            {asientoSeleccionado?.estado === 'CONTABILIZADO' && (
              <Button variant="outlined" onClick={() => void cambiarEstado('APROBADO')} disabled={guardando}>
                Aprobar
              </Button>
            )}
            {asientoSeleccionado?.estado === 'APROBADO' && (
              <Button variant="outlined" onClick={() => void cambiarEstado('CONTABILIZADO')} disabled={guardando}>
                Devolver
              </Button>
            )}
            <Button
              variant="outlined"
              onClick={() => void reversar()}
              disabled={empresaId == null || seleccionado == null || guardando
                || asientoSeleccionado?.estado === 'BORRADOR' || asientoSeleccionado?.estado === 'ANULADO'}
            >
              Reversar
            </Button>
          </Stack>
        }
        padded={false}
      >
        <TablaDatos
          ariaLabel="Asientos contables"
          columnas={COLUMNAS}
          filas={filas}
          cargando={cargando || cargandoEmpresa}
          minWidth={1040}
          tituloVacio="Sin asientos contables"
          descripcionVacio="Todavía no hay asientos generados para esta empresa."
          paginar
          filasPorPagina={25}
          onSeleccionar={(id) => setSeleccionado(Number(String(id).split('-')[0]))}
          seleccionado={seleccionado}
        />
      </SectionCard>
      <Alert severity="info">
        {asientos.length} asiento(s) · Débitos {money(totales.debito)} · Créditos {money(totales.credito)}
      </Alert>
      <Typography component="h2" variant="h6">
        Conciliación detallada
      </Typography>
      {conciliacion && <Alert severity="success">Conciliación contable completada.</Alert>}
      <ConciliacionTab
        empresaId={empresaId}
        cargandoEmpresa={cargandoEmpresa}
        conciliacion={conciliacion}
        conciliando={conciliando}
        error={errorConciliacion}
        onConciliar={onConciliar}
      />
      <Dialog open={dialogo} onClose={() => setDialogo(false)} maxWidth="md" fullWidth>
        <DialogTitle>Nuevo asiento manual</DialogTitle>
        <DialogContent sx={{ display: 'grid', gap: 2, pt: 2 }}>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ mt: 1 }}>
            <TextField label="Fecha" type="date" value={fecha} onChange={(e) => setFecha(e.target.value)} slotProps={{ inputLabel: { shrink: true } }} />
            <TextField label="Tipo evento" value={tipoEvento} onChange={(e) => setTipoEvento(e.target.value)} />
            <TextField label="Descripción" value={descripcion} onChange={(e) => setDescripcion(e.target.value)} fullWidth />
          </Stack>
          <FormControlLabel
            control={<Checkbox checked={guardarBorrador} onChange={(e) => setGuardarBorrador(e.target.checked)} />}
            label="Guardar como borrador"
          />
          {lineas.map((linea, i) => (
            <Stack key={i} direction={{ xs: 'column', md: 'row' }} spacing={1}>
              <SelectorCuenta
                empresaId={empresaId}
                opciones={cuentasPuc.datos}
                value={linea.codigoCuenta}
                onChange={(codigo) => setLineas(lineas.map((l, idx) => idx === i ? { ...l, codigoCuenta: codigo } : l))}
                size="small"
              />
              <TextField label="Descripción" value={linea.descripcion ?? ''} onChange={(e) => setLineas(lineas.map((l, idx) => idx === i ? { ...l, descripcion: e.target.value } : l))} size="small" fullWidth />
              <TextField label="Débito" type="number" value={linea.debito} onChange={(e) => setLineas(lineas.map((l, idx) => idx === i ? { ...l, debito: Number(e.target.value) } : l))} size="small" />
              <TextField label="Crédito" type="number" value={linea.credito} onChange={(e) => setLineas(lineas.map((l, idx) => idx === i ? { ...l, credito: Number(e.target.value) } : l))} size="small" />
            </Stack>
          ))}
          <Button onClick={() => setLineas([...lineas, lineaVacia()])}>Agregar línea</Button>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogo(false)}>Cancelar</Button>
          <Button variant="contained" onClick={() => void crear()} disabled={guardando || empresaId == null}>Crear asiento</Button>
        </DialogActions>
      </Dialog>
    </Box>
  )
}
