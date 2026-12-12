import { useMemo, useState, type ReactNode } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Checkbox from '@mui/material/Checkbox'
import FormControlLabel from '@mui/material/FormControlLabel'
import IconButton from '@mui/material/IconButton'
import Menu from '@mui/material/Menu'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TablePagination from '@mui/material/TablePagination'
import TableRow from '@mui/material/TableRow'
import TableSortLabel from '@mui/material/TableSortLabel'
import TextField from '@mui/material/TextField'
import Tooltip from '@mui/material/Tooltip'
import FileDownloadOutlinedIcon from '@mui/icons-material/FileDownloadOutlined'
import ViewColumnOutlinedIcon from '@mui/icons-material/ViewColumnOutlined'
import EmptyState from './EmptyState'
import TableSkeleton from './TableSkeleton'
import { descargarBlob } from '../../utils/descargarArchivo'

export type DireccionOrden = 'asc' | 'desc'

export type ColumnaDataTable<T> = {
  id: string
  label: string
  render?: (fila: T) => ReactNode
  align?: 'left' | 'right' | 'center'
  sortable?: boolean
  ocultaPorDefecto?: boolean
  noExportar?: boolean
  valorOrden?: (fila: T) => string | number | null | undefined
  valorTexto?: (fila: T) => string
}

type DataTableProps<T> = {
  ariaLabel: string
  columnas: ColumnaDataTable<T>[]
  filas: T[]
  clave: (fila: T) => string | number
  cargando?: boolean
  error?: string | null
  minWidth?: number
  tituloVacio?: string
  descripcionVacio?: string
  iconoVacio?: ReactNode
  paginar?: boolean
  filasPorPagina?: number
  total?: number
  paginaServidor?: number
  tamanoServidor?: number
  cargandoServidor?: boolean
  onPaginaServidorChange?: (pagina: number) => void
  onTamanoServidorChange?: (tamano: number) => void
  onSeleccionar?: (fila: T) => void
  seleccionado?: string | number | null
  exportar?: boolean
  nombreExportacion?: string
  placeholderBusqueda?: string
}

const OPCIONES_FILAS = [10, 25, 50]

function valorOrdenable<T>(columna: ColumnaDataTable<T>, fila: T): string | number {
  if (columna.valorOrden) {
    const valor = columna.valorOrden(fila)
    return valor == null ? '' : valor
  }
  const valor = (fila as unknown as Record<string, unknown>)[columna.id]
  return typeof valor === 'string' || typeof valor === 'number' ? valor : ''
}

function valorExportable<T>(columna: ColumnaDataTable<T>, fila: T): string {
  if (columna.valorTexto) return columna.valorTexto(fila)
  if (columna.valorOrden) {
    const valor = columna.valorOrden(fila)
    return valor == null ? '' : String(valor)
  }
  const valor = (fila as unknown as Record<string, unknown>)[columna.id]
  return valor == null ? '' : String(valor)
}

function escaparCsv(valor: string): string {
  return /[",\n;]/.test(valor) ? `"${valor.replace(/"/g, '""')}"` : valor
}

function nombreArchivo(etiqueta: string): string {
  const base = etiqueta
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/(^-|-$)/g, '')
  return `${base || 'datos'}.csv`
}

export default function DataTable<T>({
  ariaLabel,
  columnas,
  filas,
  clave,
  cargando = false,
  error = null,
  minWidth = 640,
  tituloVacio = 'Sin información',
  descripcionVacio,
  iconoVacio,
  paginar = false,
  filasPorPagina = 10,
  total,
  paginaServidor = 0,
  tamanoServidor,
  cargandoServidor = false,
  onPaginaServidorChange,
  onTamanoServidorChange,
  onSeleccionar,
  seleccionado,
  exportar = true,
  nombreExportacion,
  placeholderBusqueda = 'Buscar…',
}: DataTableProps<T>) {
  const modoServidor = onPaginaServidorChange != null
  const [orden, setOrden] = useState<{ id: string; direccion: DireccionOrden } | null>(null)
  const [filtro, setFiltro] = useState('')
  const [pagina, setPagina] = useState(0)
  const [tamano, setTamano] = useState(filasPorPagina)
  const [ocultas, setOcultas] = useState<string[]>(
    columnas.filter((c) => c.ocultaPorDefecto).map((c) => c.id),
  )
  const [anclaColumnas, setAnclaColumnas] = useState<HTMLElement | null>(null)

  const columnasVisibles = columnas.filter((c) => !ocultas.includes(c.id))

  const filtradas = useMemo(() => {
    if (modoServidor) return filas
    const termino = filtro.trim().toLowerCase()
    if (!termino) return filas
    return filas.filter((fila) =>
      columnas.some((columna) => valorExportable(columna, fila).toLowerCase().includes(termino)),
    )
  }, [filas, filtro, columnas, modoServidor])

  const ordenadas = useMemo(() => {
    if (!orden) return filtradas
    const columna = columnas.find((c) => c.id === orden.id)
    if (!columna) return filtradas
    return [...filtradas].sort((a, b) => {
      const va = valorOrdenable(columna, a)
      const vb = valorOrdenable(columna, b)
      const comparacion =
        typeof va === 'number' && typeof vb === 'number'
          ? va - vb
          : String(va).localeCompare(String(vb), 'es', { sensitivity: 'base', numeric: true })
      return orden.direccion === 'asc' ? comparacion : -comparacion
    })
  }, [filtradas, orden, columnas])

  const totalRegistros = modoServidor ? (total ?? filas.length) : ordenadas.length
  const tamanoActual = modoServidor ? (tamanoServidor ?? tamano) : tamano
  const paginaActual = modoServidor ? paginaServidor : pagina
  const visibles = modoServidor
    ? ordenadas
    : ordenadas.slice(paginaActual * tamanoActual, paginaActual * tamanoActual + tamanoActual)

  const hayPaginacion = modoServidor || paginar

  const alternarOrden = (columna: ColumnaDataTable<T>) => {
    if (columna.sortable === false) return
    setPagina(0)
    setOrden((actual) => {
      if (!actual || actual.id !== columna.id) return { id: columna.id, direccion: 'asc' }
      return { id: columna.id, direccion: actual.direccion === 'asc' ? 'desc' : 'asc' }
    })
  }

  const alternarColumna = (id: string) => {
    setOcultas((actual) =>
      actual.includes(id) ? actual.filter((valor) => valor !== id) : [...actual, id],
    )
  }

  const exportarCsv = () => {
    const columnasExport = columnas.filter((c) => !ocultas.includes(c.id) && !c.noExportar)
    const cabecera = columnasExport.map((c) => escaparCsv(c.label)).join(',')
    const cuerpo = (modoServidor ? filas : ordenadas).map((fila) =>
      columnasExport.map((c) => escaparCsv(valorExportable(c, fila))).join(','),
    )
    const contenido = `\uFEFF${[cabecera, ...cuerpo].join('\r\n')}`
    descargarBlob(
      new Blob([contenido], { type: 'text/csv;charset=utf-8;' }),
      nombreArchivo(nombreExportacion ?? ariaLabel),
    )
  }

  if (cargando) {
    return <TableSkeleton filas={5} columnas={Math.max(columnasVisibles.length, 1)} label="Cargando información…" />
  }

  if (error) {
    return <Alert severity="error">{error}</Alert>
  }

  const mostrarToolbar = columnas.length > 0
  const sinResultados = ordenadas.length === 0

  return (
    <Box>
      {mostrarToolbar && (
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          spacing={1}
          sx={{ mb: 1, alignItems: { sm: 'center' }, justifyContent: 'space-between' }}
        >
          {!modoServidor ? (
            <TextField
              size="small"
              label="Buscar"
              placeholder={placeholderBusqueda}
              value={filtro}
              onChange={(event) => {
                setFiltro(event.target.value)
                setPagina(0)
              }}
              sx={{ minWidth: 220 }}
            />
          ) : (
            <Box />
          )}
          <Stack direction="row" spacing={1}>
            <Tooltip title="Columnas visibles">
              <IconButton
                aria-label="Columnas visibles"
                onClick={(event) => setAnclaColumnas(event.currentTarget)}
              >
                <ViewColumnOutlinedIcon />
              </IconButton>
            </Tooltip>
            <Menu
              anchorEl={anclaColumnas}
              open={Boolean(anclaColumnas)}
              onClose={() => setAnclaColumnas(null)}
            >
              {columnas.map((columna) => (
                <MenuItem key={columna.id} dense>
                  <FormControlLabel
                    control={
                      <Checkbox
                        size="small"
                        checked={!ocultas.includes(columna.id)}
                        onChange={() => alternarColumna(columna.id)}
                      />
                    }
                    label={columna.label}
                  />
                </MenuItem>
              ))}
            </Menu>
            {exportar && (
              <Button
                variant="outlined"
                size="small"
                startIcon={<FileDownloadOutlinedIcon />}
                onClick={exportarCsv}
                disabled={filas.length === 0}
              >
                CSV
              </Button>
            )}
          </Stack>
        </Stack>
      )}

      {sinResultados ? (
        <EmptyState
          icon={iconoVacio}
          title={filtro ? 'Sin resultados' : tituloVacio}
          description={filtro ? 'Ajusta el término de búsqueda.' : descripcionVacio}
        />
      ) : (
        <TableContainer>
          <Table size="small" aria-label={ariaLabel} sx={{ minWidth }}>
            <TableHead>
              <TableRow>
                {columnasVisibles.map((columna) => {
                  const activa = orden?.id === columna.id
                  return (
                    <TableCell
                      key={columna.id}
                      align={columna.align ?? 'left'}
                      sortDirection={activa ? orden?.direccion : false}
                    >
                      {columna.sortable === false ? (
                        columna.label
                      ) : (
                        <TableSortLabel
                          active={Boolean(activa)}
                          direction={activa ? orden?.direccion : 'asc'}
                          onClick={() => alternarOrden(columna)}
                        >
                          {columna.label}
                        </TableSortLabel>
                      )}
                    </TableCell>
                  )
                })}
              </TableRow>
            </TableHead>
            <TableBody>
              {visibles.map((fila) => {
                const id = clave(fila)
                const seleccionable = onSeleccionar != null
                return (
                  <TableRow
                    key={id}
                    hover={seleccionable}
                    selected={seleccionado === id}
                    tabIndex={seleccionable ? 0 : undefined}
                    onClick={seleccionable ? () => onSeleccionar(fila) : undefined}
                    onKeyDown={
                      seleccionable
                        ? (event) => {
                            if (event.key === 'Enter' || event.key === ' ') {
                              event.preventDefault()
                              onSeleccionar(fila)
                            }
                          }
                        : undefined
                    }
                    sx={seleccionable ? { cursor: 'pointer' } : undefined}
                  >
                    {columnasVisibles.map((columna) => (
                      <TableCell key={columna.id} align={columna.align ?? 'left'}>
                        {columna.render
                          ? columna.render(fila)
                          : (fila as unknown as Record<string, ReactNode>)[columna.id] ?? '—'}
                      </TableCell>
                    ))}
                  </TableRow>
                )
              })}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {hayPaginacion && (
        <TablePagination
          component="div"
          count={totalRegistros}
          page={paginaActual}
          onPageChange={(_, nueva) => {
            if (modoServidor) onPaginaServidorChange?.(nueva)
            else setPagina(nueva)
          }}
          rowsPerPage={tamanoActual}
          onRowsPerPageChange={(event) => {
            const nuevo = Number(event.target.value)
            if (modoServidor) onTamanoServidorChange?.(nuevo)
            else {
              setTamano(nuevo)
              setPagina(0)
            }
          }}
          rowsPerPageOptions={OPCIONES_FILAS}
          labelRowsPerPage="Filas"
          labelDisplayedRows={({ from, to, count }) => `${from}–${to} de ${count}`}
          disabled={cargandoServidor}
        />
      )}
    </Box>
  )
}
