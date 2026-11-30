import { useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Chip from '@mui/material/Chip'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import TableFooter from '@mui/material/TableFooter'
import TablePagination from '@mui/material/TablePagination'
import TableSortLabel from '@mui/material/TableSortLabel'
import TextField from '@mui/material/TextField'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import VisibilityIcon from '@mui/icons-material/Visibility'
import EditIcon from '@mui/icons-material/Edit'
import CodeIcon from '@mui/icons-material/Code'
import DownloadIcon from '@mui/icons-material/Download'
import CheckCircleIcon from '@mui/icons-material/CheckCircle'
import CancelIcon from '@mui/icons-material/Cancel'
import PageHeader from '../ui/PageHeader'
import SectionCard from '../ui/SectionCard'
import EmptyState from '../ui/EmptyState'
import { listarFormatosExogena, type FormatoExogena } from '../../api/client'
import { useEmpresaActiva } from '../../features/auth/useEmpresaActiva'
import { useRecursoEmpresa } from '../../features/erp/useRecursoEmpresa'

type Orden = 'asc' | 'desc'

type Columna = keyof FormatoExogena | 'acciones'

const COLUMNAS: { key: Columna; label: string; sortable: boolean }[] = [
  { key: 'codigo', label: 'Código', sortable: true },
  { key: 'descripcion', label: 'Descripción', sortable: true },
  { key: 'version', label: 'Versión', sortable: true },
  { key: 'estado', label: 'Estado', sortable: true },
  { key: 'activo', label: 'Activo', sortable: true },
  { key: 'validacion', label: 'Validación', sortable: false },
  { key: 'acciones', label: 'Acciones', sortable: false },
]

export default function ExogenaAdminPanel({ onError: _onError }: { onError?: (msg: string) => void }) {
  const { empresaId } = useEmpresaActiva()
  const formatos = useRecursoEmpresa(empresaId, listarFormatosExogena)

  const [orden, setOrden] = useState<Orden>('asc')
  const [columnaOrden, setColumnaOrden] = useState<Columna>('codigo')
  const [pagina, setPagina] = useState(0)
  const [filasPorPagina, setFilasPorPagina] = useState(10)
  const [busqueda, setBusqueda] = useState('')
  const [formatoSeleccionado, setFormatoSeleccionado] = useState<FormatoExogena | null>(null)

  const manejarSolicitudOrden = (propiedad: Columna) => {
    if (!COLUMNAS.find((c) => c.key === propiedad)?.sortable) return
    const esAsc = columnaOrden === propiedad && orden === 'asc'
    setOrden(esAsc ? 'desc' : 'asc')
    setColumnaOrden(propiedad)
  }

  const datosFiltrados = formatos.datos
    .filter((item) =>
      [item.codigo, item.descripcion, item.estado, item.version ?? '']
        .some((v) => v.toLowerCase().includes(busqueda.toLowerCase())),
    )
    .sort((a, b) => {
      if (columnaOrden === 'acciones') return 0
      const va = a[columnaOrden] ?? ''
      const vb = b[columnaOrden] ?? ''
      return orden === 'asc' ? String(va).localeCompare(String(vb)) : String(vb).localeCompare(String(va))
    })

  const datosPaginados = datosFiltrados.slice(pagina * filasPorPagina, (pagina + 1) * filasPorPagina)

  const chipEstado = (estado: string) => {
    const colores: Record<string, 'success' | 'warning' | 'error' | 'default'> = {
      ACTIVO: 'success',
      INACTIVO: 'default',
      DEPRECADO: 'warning',
      EXPERIMENTAL: 'warning',
    }
    return <Chip label={estado} size="small" color={colores[estado] ?? 'default'} variant="outlined" />
  }

  const chipActivo = (activo: boolean) => (
    <Chip
      label={activo ? 'Sí' : 'No'}
      size="small"
      icon={activo ? <CheckCircleIcon fontSize="small" /> : <CancelIcon fontSize="small" />}
      color={activo ? 'success' : 'default'}
      variant="outlined"
    />
  )

  const verXsd = (formato: FormatoExogena) => {
    setFormatoSeleccionado(formato)
  }

  const descargarXsd = (formato: FormatoExogena) => {
    if (!formato.xsd) return
    const blob = new Blob([formato.xsd], { type: 'application/xml' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `${formato.codigo}.xsd`
    a.click()
    URL.revokeObjectURL(url)
  }

  if (empresaId == null) {
    return (
      <Box component="section" sx={{ display: 'grid', gap: 3 }}>
        <PageHeader
          overline="Administración"
          title="Formatos Exógena"
          subtitle="Gestione los formatos oficiales DIAN disponibles para la empresa."
        />
        <Alert severity="info">Seleccione una empresa para ver los formatos exógenos.</Alert>
      </Box>
    )
  }

  if (formatos.cargando) {
    return (
      <Box component="section" sx={{ display: 'grid', gap: 3 }}>
        <PageHeader
          overline="Administración"
          title="Formatos Exógena"
          subtitle="Gestione los formatos oficiales DIAN disponibles para la empresa."
        />
        <SectionCard title="Formatos oficiales">
          <EmptyState title="Cargando formatos exógenos…" />
        </SectionCard>
      </Box>
    )
  }

  return (
    <Box component="section" sx={{ display: 'grid', gap: 3 }}>
      <PageHeader
        overline="Administración"
        title="Formatos Exógena"
        subtitle="Gestione los formatos oficiales DIAN disponibles para la empresa. Versiones XSD DIAN 2025."
      />

      <SectionCard title={`Formatos oficiales (${formatos.datos.length})`}>
        <Box sx={{ display: 'flex', gap: 2, flexWrap: 'wrap', mb: 2, alignItems: 'center' }}>
          <TextField
            placeholder="Buscar por código, descripción, estado…"
            value={busqueda}
            onChange={(e) => { setBusqueda(e.target.value); setPagina(0); }}
            size="small"
            sx={{ minWidth: 280 }}
            InputProps={{
              startAdornment: (
                <Stack direction="row" spacing={0.5} sx={{ pl: 1 }}>
                  <CodeIcon fontSize="small" color="action" />
                </Stack>
              ),
            }}
          />
        </Box>

        <TableContainer sx={{ maxHeight: 520 }}>
          <Table stickyHeader>
            <TableHead>
              <TableRow>
                {COLUMNAS.map((columna) => (
                  <TableCell
                    key={columna.key}
                    sortDirection={columnaOrden === columna.key ? orden : false}
                    onClick={() => manejarSolicitudOrden(columna.key)}
                    style={{ cursor: columna.sortable ? 'pointer' : 'default', userSelect: 'none' }}
                  >
                    <TableSortLabel
                      active={columnaOrden === columna.key}
                      direction={orden}
                      disabled={!columna.sortable}
                    >
                      {columna.label}
                    </TableSortLabel>
                  </TableCell>
                ))}
              </TableRow>
            </TableHead>
            <TableBody>
              {datosPaginados.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={COLUMNAS.length} align="center" sx={{ py: 4 }}>
                    <EmptyState
                      title={busqueda ? 'Sin coincidencias' : 'Sin formatos disponibles'}
                      description={busqueda ? 'Intente con otro término de búsqueda.' : 'No hay formatos exógenos configurados para esta empresa.'}
                    />
                  </TableCell>
                </TableRow>
              ) : (
                datosPaginados.map((item) => (
                  <TableRow key={item.codigo} hover>
                    <TableCell>{item.codigo}</TableCell>
                    <TableCell>{item.descripcion}</TableCell>
                    <TableCell>{item.version ?? '—'}</TableCell>
                    <TableCell>{chipEstado(item.estado)}</TableCell>
                    <TableCell align="center">{chipActivo(item.activo)}</TableCell>
                    <TableCell>
                      {item.validacion ? (
                        <Chip label={item.validacion} size="small" variant="outlined" color="info" />
                      ) : (
                        <Typography variant="body2" color="text.secondary">—</Typography>
                      )}
                    </TableCell>
                    <TableCell>
                      <Tooltip title="Ver XSD">
                        <IconButton
                          size="small"
                          onClick={() => verXsd(item)}
                          disabled={!item.xsd}
                          aria-label={`Ver XSD de ${item.codigo}`}
                        >
                          <VisibilityIcon />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Descargar XSD">
                        <IconButton
                          size="small"
                          onClick={() => descargarXsd(item)}
                          disabled={!item.xsd}
                          aria-label={`Descargar XSD de ${item.codigo}`}
                        >
                          <DownloadIcon />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Ver encabezados">
                        <IconButton
                          size="small"
                          onClick={() => setFormatoSeleccionado(item)}
                          aria-label={`Ver encabezados de ${item.codigo}`}
                        >
                          <EditIcon />
                        </IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
            <TableFooter>
              <TableRow>
                <TablePagination
                  colSpan={COLUMNAS.length}
                  component="div"
                  count={datosFiltrados.length}
                  page={pagina}
                  onPageChange={(_: unknown, p: number) => setPagina(p)}
                  rowsPerPage={filasPorPagina}
                  onRowsPerPageChange={(e) => { setFilasPorPagina(Number(e.target.value)); setPagina(0); }}
                  rowsPerPageOptions={[5, 10, 25, 50]}
                />
              </TableRow>
            </TableFooter>
          </Table>
        </TableContainer>
      </SectionCard>

      {formatoSeleccionado && (
        <SectionCard title={`Detalle: ${formatoSeleccionado.codigo} · ${formatoSeleccionado.descripcion}`} subtitle={`Versión ${formatoSeleccionado.version ?? '—'} · Estado: ${formatoSeleccionado.estado} · ${formatoSeleccionado.activo ? 'Activo' : 'Inactivo'}`}>
          <Box sx={{ display: 'grid', gap: 2 }}>
            <Box>
              <Typography variant="subtitle2" gutterBottom>Encabezados ({formatoSeleccionado.encabezados.length})</Typography>
              <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1 }}>
                {formatoSeleccionado.encabezados.map((encabezado) => (
                  <Chip key={encabezado} label={encabezado} size="small" variant="outlined" />
                ))}
              </Box>
            </Box>

            {formatoSeleccionado.xsd && (
              <Box>
                <Typography variant="subtitle2" gutterBottom>Contenido XSD</Typography>
                <Box
                  component="pre"
                  sx={{
                    m: 0,
                    p: 2,
                    maxHeight: 400,
                    overflow: 'auto',
                    borderRadius: 2,
                    bgcolor: 'action.hover',
                    fontSize: '0.7rem',
                    fontFamily: 'monospace',
                    whiteSpace: 'pre-wrap',
                    wordBreak: 'break-word',
                  }}
                >
                  {formatoSeleccionado.xsd}
                </Box>
              </Box>
            )}

            {formatoSeleccionado.generadorXml && (
              <Box>
                <Typography variant="subtitle2" gutterBottom>Generador XML (clase Java)</Typography>
                <Box
                  component="pre"
                  sx={{
                    m: 0,
                    p: 2,
                    maxHeight: 300,
                    overflow: 'auto',
                    borderRadius: 2,
                    bgcolor: 'action.hover',
                    fontSize: '0.7rem',
                    fontFamily: 'monospace',
                    whiteSpace: 'pre-wrap',
                    wordBreak: 'break-word',
                  }}
                >
                  {formatoSeleccionado.generadorXml}
                </Box>
              </Box>
            )}
          </Box>
        </SectionCard>
      )}
    </Box>
  )
}