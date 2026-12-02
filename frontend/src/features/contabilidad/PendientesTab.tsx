import { useCallback, useEffect, useMemo, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import {
  listarAsientosPendientes,
  reintentarAsientoPendiente,
  type AsientoPendiente,
} from '../../api/client'
import EstadoChip from '../../components/ui/EstadoChip'
import SectionCard from '../../components/ui/SectionCard'
import TablaDatos, { type ColumnaTabla, type FilaTabla } from './TablaDatos'

type PendientesTabProps = {
  empresaId: number | null
  cargandoEmpresa: boolean
}

const COLUMNAS: ColumnaTabla[] = [
  { id: 'origen', label: 'Origen' },
  { id: 'origenId', label: 'Documento', align: 'right' },
  { id: 'tipoEvento', label: 'Evento' },
  { id: 'fecha', label: 'Fecha' },
  { id: 'estado', label: 'Estado' },
  { id: 'intentos', label: 'Intentos', align: 'right' },
  { id: 'ultimoError', label: 'Último error' },
]

const ESTADOS = [
  { value: 'PENDIENTE', label: 'Pendientes' },
  { value: 'FALLIDO', label: 'Fallidos' },
] as const

export default function PendientesTab({ empresaId, cargandoEmpresa }: PendientesTabProps) {
  const [estado, setEstado] = useState<string>('PENDIENTE')
  const [pendientes, setPendientes] = useState<AsientoPendiente[]>([])
  const [seleccionado, setSeleccionado] = useState<number | null>(null)
  const [cargando, setCargando] = useState(true)
  const [procesando, setProcesando] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const cargar = useCallback(() => {
    if (empresaId == null) {
      setCargando(false)
      return
    }
    setCargando(true)
    setError(null)
    listarAsientosPendientes(empresaId, estado)
      .then((datos) => {
        setPendientes(datos)
        setSeleccionado((actual) => (actual != null && datos.some((p) => p.id === actual) ? actual : null))
      })
      .catch(() => setError('No se pudieron cargar los asientos pendientes.'))
      .finally(() => setCargando(false))
  }, [empresaId, estado])

  useEffect(() => {
    cargar()
  }, [cargar])

  const filas = useMemo<FilaTabla[]>(
    () =>
      pendientes.map((pendiente) => ({
        id: pendiente.id,
        celdas: {
          origen: pendiente.origen,
          origenId: pendiente.origenId,
          tipoEvento: pendiente.tipoEvento,
          fecha: pendiente.fecha,
          estado: <EstadoChip estado={pendiente.estado} />,
          intentos: pendiente.intentos,
          ultimoError: pendiente.ultimoError ?? '—',
        },
      })),
    [pendientes],
  )

  const reintentar = useCallback(async () => {
    if (empresaId == null || seleccionado == null) return
    setProcesando(true)
    setError(null)
    try {
      await reintentarAsientoPendiente(empresaId, seleccionado)
      setSeleccionado(null)
      cargar()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo reintentar el asiento pendiente.')
    } finally {
      setProcesando(false)
    }
  }, [empresaId, seleccionado, cargar])

  return (
    <Box component="section" sx={{ display: 'grid', gap: 3 }}>
      {error && <Alert severity="error">{error}</Alert>}
      <SectionCard
        title="Asientos pendientes"
        subtitle="Reintenta la contabilización de eventos ERP que fallaron."
        actions={
          <Stack direction="row" spacing={1} alignItems="center">
            <TextField
              select
              size="small"
              label="Estado"
              value={estado}
              onChange={(e) => {
                setEstado(e.target.value)
                setSeleccionado(null)
              }}
              sx={{ minWidth: 150 }}
            >
              {ESTADOS.map((opcion) => (
                <MenuItem key={opcion.value} value={opcion.value}>{opcion.label}</MenuItem>
              ))}
            </TextField>
            <Button
              variant="contained"
              onClick={() => void reintentar()}
              disabled={seleccionado == null || procesando}
            >
              Reintentar
            </Button>
          </Stack>
        }
        padded={false}
      >
        <TablaDatos
          ariaLabel="Asientos pendientes"
          columnas={COLUMNAS}
          filas={filas}
          cargando={cargando || cargandoEmpresa}
          minWidth={960}
          tituloVacio="Sin asientos pendientes"
          descripcionVacio="No hay eventos contables en el estado seleccionado."
          onSeleccionar={(id) => setSeleccionado(Number(id))}
          seleccionado={seleccionado}
        />
      </SectionCard>
      <Alert severity="info">
        {pendientes.length} asiento(s) pendiente(s) en estado {estado.toLowerCase()}.
      </Alert>
    </Box>
  )
}
