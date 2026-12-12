import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import SyncOutlinedIcon from '@mui/icons-material/SyncOutlined'
import CloudOffOutlinedIcon from '@mui/icons-material/CloudOffOutlined'
import { listarEnvios, reintentarEnvio, type EnvioFactura } from '../../api/client'
import DataTable, { type ColumnaDataTable } from '../ui/DataTable'
import EstadoChip from '../ui/EstadoChip'
import SectionCard from '../ui/SectionCard'

const FILAS = [10, 25, 50]
const ESTADOS = [
  { value: '', label: 'Todos' },
  { value: 'PENDIENTE', label: 'Pendientes' },
  { value: 'AGOTADO', label: 'Agotados' },
  { value: 'EXITOSO', label: 'Enviados' },
]

export default function EnviosPanel() {
  const [envios, setEnvios] = useState<EnvioFactura[]>([])
  const [total, setTotal] = useState(0)
  const [pagina, setPagina] = useState(0)
  const [tamano, setTamano] = useState(FILAS[0])
  const [estado, setEstado] = useState('')
  const [cargando, setCargando] = useState(true)
  const [reintentando, setReintentando] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)

  const cargar = () => {
    setCargando(true)
    listarEnvios(estado || undefined, pagina, tamano)
      .then((r) => {
        setEnvios(r.contenido)
        setTotal(r.total)
      })
      .catch(() => setError('No se pudo cargar la cola de envíos.'))
      .finally(() => setCargando(false))
  }

  useEffect(() => {
    let activo = true
    setCargando(true)
    listarEnvios(estado || undefined, pagina, tamano)
      .then((r) => {
        if (!activo) return
        setEnvios(r.contenido)
        setTotal(r.total)
      })
      .catch(() => activo && setError('No se pudo cargar la cola de envíos.'))
      .finally(() => activo && setCargando(false))
    return () => {
      activo = false
    }
  }, [estado, pagina, tamano])

  const reintentar = async (id: number) => {
    setReintentando(id)
    setError(null)
    setAviso(null)
    try {
      const actualizado = await reintentarEnvio(id)
      setAviso(
        actualizado.estado === 'EXITOSO'
          ? `Documento ${actualizado.numeroCompleto} enviado correctamente.`
          : `Reintento ${actualizado.intentos}/${actualizado.maxIntentos}: ${actualizado.ultimoError ?? 'sin respuesta'}`,
      )
      cargar()
    } catch {
      setError('No se pudo reintentar el envío.')
    } finally {
      setReintentando(null)
    }
  }

  const columnas: ColumnaDataTable<EnvioFactura>[] = [
    { id: 'numeroCompleto', label: 'Factura' },
    { id: 'canal', label: 'Canal' },
    { id: 'estado', label: 'Estado', render: (envio) => <EstadoChip estado={envio.estado} /> },
    {
      id: 'intentos',
      label: 'Intentos',
      align: 'right',
      valorOrden: (envio) => envio.intentos,
      render: (envio) => `${envio.intentos}/${envio.maxIntentos}`,
    },
    {
      id: 'proximoIntento',
      label: 'Próximo intento',
      valorOrden: (envio) => envio.proximoIntento,
      render: (envio) => new Date(envio.proximoIntento).toLocaleString('es-CO'),
    },
    {
      id: 'ultimoError',
      label: 'Último error',
      render: (envio) => (
        <span style={{ display: 'inline-block', maxWidth: 260, overflow: 'hidden', textOverflow: 'ellipsis' }}>
          {envio.ultimoError ?? '—'}
        </span>
      ),
    },
    {
      id: 'accion',
      label: 'Acción',
      align: 'right',
      sortable: false,
      noExportar: true,
      render: (envio) => (
        <Button
          size="small"
          disabled={envio.estado === 'EXITOSO' || reintentando === envio.id}
          onClick={(event) => {
            event.stopPropagation()
            void reintentar(envio.id)
          }}
        >
          {reintentando === envio.id ? 'Enviando…' : 'Reintentar'}
        </Button>
      ),
    },
  ]

  return (
    <SectionCard title="Reintentos de transmisión" padded={!cargando && envios.length === 0}>
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ p: 2, alignItems: { sm: 'center' } }}>
        <TextField
          select
          label="Estado"
          size="small"
          value={estado}
          onChange={(e) => {
            setEstado(e.target.value)
            setPagina(0)
          }}
          sx={{ minWidth: 180 }}
        >
          {ESTADOS.map((opcion) => (
            <MenuItem key={opcion.value} value={opcion.value}>{opcion.label}</MenuItem>
          ))}
        </TextField>
        <Button variant="outlined" startIcon={<SyncOutlinedIcon />} onClick={cargar}>Actualizar</Button>
      </Stack>
      {error && <Alert severity="error" sx={{ m: 2 }} onClose={() => setError(null)}>{error}</Alert>}
      {aviso && <Alert severity="info" sx={{ m: 2 }} onClose={() => setAviso(null)}>{aviso}</Alert>}
      <DataTable
        ariaLabel="Envíos de transmisión"
        columnas={columnas}
        filas={envios}
        clave={(envio) => envio.id}
        cargando={cargando}
        total={total}
        paginaServidor={pagina}
        tamanoServidor={tamano}
        onPaginaServidorChange={setPagina}
        onTamanoServidorChange={(nuevo) => {
          setTamano(nuevo)
          setPagina(0)
        }}
        tituloVacio="Sin envíos en este estado"
        descripcionVacio="Los documentos rechazados aparecerán aquí para reintentar su transmisión."
        iconoVacio={<CloudOffOutlinedIcon />}
        nombreExportacion="envios-transmision"
      />
    </SectionCard>
  )
}
