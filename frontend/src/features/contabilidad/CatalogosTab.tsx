import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { useCallback, useEffect, useState } from 'react'
import { crearCuentaPuc, listarCuentasPuc } from '../../api/client'
import type { CuentaPuc } from '../../api/client'
import SectionCard from '../../components/ui/SectionCard'
import TablaDatos, { type ColumnaTabla, type FilaTabla } from './TablaDatos'

type CatalogosTabProps = {
  empresaId: number | null
  cargandoEmpresa: boolean
  titulo: string
  descripcion: string
}

const COLUMNAS: ColumnaTabla[] = [
  { id: 'codigo', label: 'Código' },
  { id: 'nombre', label: 'Nombre' },
  { id: 'tipo', label: 'Tipo' },
  { id: 'naturaleza', label: 'Naturaleza' },
  { id: 'nivel', label: 'Nivel', align: 'right' },
]

export default function CatalogosTab({ empresaId, cargandoEmpresa, titulo, descripcion }: CatalogosTabProps) {
  const [cuentas, setCuentas] = useState<CuentaPuc[]>([])
  const [buscando, setBuscando] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [filtrando, setFiltrando] = useState('')
  const [codigo, setCodigo] = useState('')
  const [nombre, setNombre] = useState('')
  const [tipo, setTipo] = useState('ACTIVO')
  const [naturaleza, setNaturaleza] = useState('DEUDORA')
  const [guardando, setGuardando] = useState(false)

  const cargar = useCallback(async () => {
    if (empresaId == null) {
      setCuentas([])
      return
    }
    setBuscando(true)
    setError(null)
    try {
      setCuentas(await listarCuentasPuc(empresaId))
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudieron cargar las cuentas contables.')
    } finally {
      setBuscando(false)
    }
  }, [empresaId])

  useEffect(() => {
    void cargar()
  }, [cargar])

  const crear = useCallback(async () => {
    if (empresaId == null || !codigo.trim() || !nombre.trim()) {
      setError('Código y nombre son obligatorios.')
      return
    }
    setGuardando(true)
    setError(null)
    try {
      await crearCuentaPuc(empresaId, { codigo: codigo.trim(), nombre: nombre.trim(), tipo, naturaleza, activa: true })
      setCodigo('')
      setNombre('')
      await cargar()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo crear la cuenta contable.')
    } finally {
      setGuardando(false)
    }
  }, [empresaId, codigo, nombre, tipo, naturaleza, cargar])

  const cuentasFiltradas = cuentas.filter((c) =>
    c.codigo.toLowerCase().includes(filtrando.toLowerCase()) ||
    c.nombre.toLowerCase().includes(filtrando.toLowerCase())
  )

  const filas: FilaTabla[] = cuentasFiltradas.map((c) => ({
    id: c.codigo,
    celdas: { codigo: c.codigo, nombre: c.nombre, tipo: c.tipo, naturaleza: c.naturaleza, nivel: c.nivel ?? '—' },
  }))

  return (
    <Box component="section" sx={{ display: 'grid', gap: 3 }}>
      {empresaId == null && !cargandoEmpresa && <Alert severity="info">No hay una empresa asociada.</Alert>}
      {error && <Alert severity="error">{error}</Alert>}
      <SectionCard title={titulo} subtitle={descripcion}>
        <Stack spacing={2}>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2}>
            <TextField label="Código" value={codigo} onChange={(e) => setCodigo(e.target.value)} size="small" />
            <TextField label="Nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} size="small" fullWidth />
            <TextField label="Tipo" value={tipo} onChange={(e) => setTipo(e.target.value)} size="small" />
            <TextField label="Naturaleza" value={naturaleza} onChange={(e) => setNaturaleza(e.target.value)} size="small" />
            <Button variant="contained" onClick={() => void crear()} disabled={guardando || empresaId == null}>Crear</Button>
          </Stack>
          <TextField label="Buscar cuenta" variant="outlined" value={filtrando} onChange={(e) => setFiltrando(e.target.value)} size="small" />
        </Stack>
      </SectionCard>
      <SectionCard title="Cuentas" subtitle={`${cuentasFiltradas.length} de ${cuentas.length} cuentas`} padded={false}>
        <TablaDatos ariaLabel="Plan único de cuentas" columnas={COLUMNAS} filas={filas} cargando={buscando || cargandoEmpresa} minWidth={760} tituloVacio="Sin cuentas" descripcionVacio="No hay cuentas para la empresa activa." paginar filasPorPagina={25} />
      </SectionCard>
    </Box>
  )
}
