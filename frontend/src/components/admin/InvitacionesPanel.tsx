import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import IconButton from '@mui/material/IconButton'
import MenuItem from '@mui/material/MenuItem'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TablePagination from '@mui/material/TablePagination'
import TableRow from '@mui/material/TableRow'
import TextField from '@mui/material/TextField'
import Tooltip from '@mui/material/Tooltip'
import PeopleAltOutlinedIcon from '@mui/icons-material/PeopleAltOutlined'
import PersonAddAlt1OutlinedIcon from '@mui/icons-material/PersonAddAlt1Outlined'
import SendOutlinedIcon from '@mui/icons-material/SendOutlined'
import CancelOutlinedIcon from '@mui/icons-material/CancelOutlined'
import VisibilityOutlinedIcon from '@mui/icons-material/VisibilityOutlined'
import { api, type Invitacion } from '../../api/client'
import SectionCard from '../ui/SectionCard'
import TableSkeleton from '../ui/TableSkeleton'
import EmptyState from '../ui/EmptyState'
import { useEmpresaActiva } from '../../features/auth/useEmpresaActiva'

const ROLES = ['ROLE_ADMIN', 'ROLE_CONTADOR', 'ROLE_VENDEDOR', 'ROLE_LECTOR']

const FORM_INICIAL = { email: '', nombre: '', rol: 'ROLE_CONTADOR' }

const COLOR_ESTADO: Record<string, 'success' | 'warning' | 'error' | 'default'> = {
  PENDING: 'warning',
  ACCEPTED: 'success',
  EXPIRED: 'error',
  CANCELLED: 'default',
}

function formatoFecha(fecha: string | null | undefined) {
  if (!fecha) return '—'
  try {
    return new Date(fecha).toLocaleString('es-CO', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    })
  } catch {
    return fecha
  }
}

export default function InvitacionesPanel({ onError }: { onError: (mensaje: string) => void }) {
  const { empresaId } = useEmpresaActiva()
  const [invitaciones, setInvitaciones] = useState<Invitacion[]>([])
  const [pagina, setPagina] = useState(0)
  const [tamano, setTamano] = useState(10)
  const [total, setTotal] = useState(0)
  const [cargando, setCargando] = useState(true)
  const [dialogAbierto, setDialogAbierto] = useState(false)
  const [guardando, setGuardando] = useState(false)
  const [form, setForm] = useState(FORM_INICIAL)

  const cargar = () => {
    if (!empresaId) {
      setInvitaciones([])
      setTotal(0)
      setCargando(false)
      return
    }
    setCargando(true)
    api
      .get<Invitacion[]>(`/empresas/${empresaId}/invitaciones`, { skipGlobalError: true })
      .then((r) => {
        setInvitaciones(r.data)
        setTotal(r.data.length)
      })
      .catch(() => onError('No se pudieron cargar las invitaciones.'))
      .finally(() => setCargando(false))
  }

  useEffect(() => {
    cargar()
  }, [empresaId, pagina, tamano])

  const crear = async () => {
    if (!empresaId) return
    setGuardando(true)
    try {
      await api.post(`/empresas/${empresaId}/invitaciones`, {
        email: form.email,
        nombre: form.nombre,
        rol: form.rol,
      }, { skipGlobalError: true })
      setDialogAbierto(false)
      setForm(FORM_INICIAL)
      cargar()
    } catch (e: unknown) {
      onError((e as { response?: { data?: { message?: string } } }).response?.data?.message ?? 'Error al enviar la invitación.')
    } finally {
      setGuardando(false)
    }
  }

  const reenviar = async (id: number) => {
    if (!empresaId) return
    try {
      await api.post(`/empresas/${empresaId}/invitaciones/${id}/reenviar`, {}, { skipGlobalError: true })
      cargar()
    } catch {
      onError('No se pudo reenviar la invitación.')
    }
  }

  const cancelar = async (id: number) => {
    if (!empresaId) return
    if (!window.confirm('¿Cancelar esta invitación? La acción no se puede deshacer.')) return
    try {
      await api.delete(`/empresas/${empresaId}/invitaciones/${id}`, { skipGlobalError: true })
      cargar()
    } catch {
      onError('No se pudo cancelar la invitación.')
    }
  }

  return (
    <>
      <SectionCard
        title="Invitaciones de empresa"
        actions={
          !empresaId ? null : (
            <Button variant="outlined" startIcon={<PersonAddAlt1OutlinedIcon />} onClick={() => setDialogAbierto(true)}>
              Invitar usuario
            </Button>
          )
        }
        padded={!cargando && invitaciones.length === 0}
      >
        {cargando ? (
          <TableSkeleton filas={6} columnas={7} label="Cargando invitaciones…" />
        ) : invitaciones.length === 0 ? (
          <EmptyState
            icon={<PeopleAltOutlinedIcon />}
            title="Sin invitaciones"
            description="Invite usuarios a esta empresa para que colaboren en la gestión contable y fiscal."
          />
        ) : (
          <TableContainer>
            <Table size="small" aria-label="Invitaciones">
              <TableHead>
                <TableRow>
                  <TableCell>Email</TableCell>
                  <TableCell>Nombre</TableCell>
                  <TableCell>Rol</TableCell>
                  <TableCell>Estado</TableCell>
                  <TableCell>Creada</TableCell>
                  <TableCell>Expira</TableCell>
                  <TableCell align="right">Acciones</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {invitaciones.map((inv) => (
                  <TableRow key={inv.id} hover>
                    <TableCell>{inv.email}</TableCell>
                    <TableCell>{inv.nombre ?? '—'}</TableCell>
                    <TableCell>{inv.rol.replace('ROLE_', '')}</TableCell>
                    <TableCell>
                      <Chip size="small" color={COLOR_ESTADO[inv.estado] ?? 'default'} label={inv.estado} />
                    </TableCell>
                    <TableCell>{formatoFecha(inv.createdAt)}</TableCell>
                    <TableCell>{formatoFecha(inv.expiraEn)}</TableCell>
                    <TableCell align="right">
                      <Tooltip title="Ver detalles">
                        <IconButton
                          size="small"
                          onClick={() => {
                            // TODO: dialogo de detalles
                          }}
                          aria-label={`Ver invitación de ${inv.email}`}
                        >
                          <VisibilityOutlinedIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      {inv.estado === 'PENDING' && (
                        <>
                          <Tooltip title="Reenviar invitación">
                            <IconButton
                              size="small"
                              onClick={() => reenviar(inv.id)}
                              aria-label={`Reenviar invitación a ${inv.email}`}
                              color="primary"
                            >
                              <SendOutlinedIcon fontSize="small" />
                            </IconButton>
                          </Tooltip>
                          <Tooltip title="Cancelar invitación">
                            <IconButton
                              size="small"
                              onClick={() => cancelar(inv.id)}
                              aria-label={`Cancelar invitación de ${inv.email}`}
                              color="error"
                            >
                              <CancelOutlinedIcon fontSize="small" />
                            </IconButton>
                          </Tooltip>
                        </>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        )}
        {total > 0 && (
          <TablePagination
            component="div"
            count={total}
            page={pagina}
            onPageChange={(_, nueva) => setPagina(nueva)}
            rowsPerPage={tamano}
            onRowsPerPageChange={e => { setTamano(parseInt(e.target.value, 10)); setPagina(0) }}
            rowsPerPageOptions={[10, 25, 50]}
            labelRowsPerPage="Filas por página"
            labelDisplayedRows={({ from, to, count }) => `${from}–${to} de ${count}`}
          />
        )}
      </SectionCard>

      <Dialog open={dialogAbierto} onClose={() => { if (!guardando) setDialogAbierto(false) }} maxWidth="sm" fullWidth>
        <DialogTitle>Invitar usuario a la empresa</DialogTitle>
        <DialogContent sx={{ display: 'grid', gap: 2, pt: '16px !important' }}>
          <Alert severity="info">
            El invitado recibirá un correo para definir su contraseña. No necesita clave inicial.
          </Alert>
          <TextField label="Correo" type="email" required value={form.email}
            onChange={(e) => setForm((p) => ({ ...p, email: e.target.value }))} />
          <TextField label="Nombre completo" required value={form.nombre}
            onChange={(e) => setForm((p) => ({ ...p, nombre: e.target.value }))} />
          <TextField label="Rol" select value={form.rol}
            onChange={(e) => setForm((p) => ({ ...p, rol: e.target.value }))}>
            {ROLES.map((r) => <MenuItem key={r} value={r}>{r.replace('ROLE_', '')}</MenuItem>)}
          </TextField>
          {error && <Alert severity="error">{error}</Alert>}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogAbierto(false)} disabled={guardando}>Cancelar</Button>
          <Button
            variant="contained"
            onClick={crear}
            disabled={guardando || !form.email || !form.nombre}
            loading={guardando}
          >
            Enviar invitación
          </Button>
        </DialogActions>
      </Dialog>
    </>
  )
}

import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import IconButton from '@mui/material/IconButton'
import MenuItem from '@mui/material/MenuItem'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TablePagination from '@mui/material/TablePagination'
import TableRow from '@mui/material/TableRow'
import TextField from '@mui/material/TextField'
import Tooltip from '@mui/material/Tooltip'
import PeopleAltOutlinedIcon from '@mui/icons-material/PeopleAltOutlined'
import PersonAddAlt1OutlinedIcon from '@mui/icons-material/PersonAddAlt1Outlined'
import SendOutlinedIcon from '@mui/icons-material/SendOutlined'
import CancelOutlinedIcon from '@mui/icons-material/CancelOutlined'
import VisibilityOutlinedIcon from '@mui/icons-material/VisibilityOutlined'
import { api, type Invitacion } from '../../api/client'
import SectionCard from '../ui/SectionCard'
import TableSkeleton from '../ui/TableSkeleton'
import EmptyState from '../ui/EmptyState'
import { useEmpresaActiva } from '../../features/auth/useEmpresaActiva'

const ROLES = ['ROLE_ADMIN', 'ROLE_CONTADOR', 'ROLE_VENDEDOR', 'ROLE_LECTOR']

const FORM_INICIAL = { email: '', nombre: '', rol: 'ROLE_CONTADOR' }

const COLOR_ESTADO: Record<string, 'success' | 'warning' | 'error' | 'default'> = {
  PENDING: 'warning',
  ACCEPTED: 'success',
  EXPIRED: 'error',
  CANCELLED: 'default',
}

function formatoFecha(fecha: string | null | undefined) {
  if (!fecha) return '—'
  try {
    return new Date(fecha).toLocaleString('es-CO', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    })
  } catch {
    return fecha
  }
}

export default function InvitacionesPanel({ onError }: { onError: (mensaje: string) => void }) {
  const { empresaId } = useEmpresaActiva()
  const [invitaciones, setInvitaciones] = useState<Invitacion[]>([])
  const [pagina, setPagina] = useState(0)
  const [tamano, setTamano] = useState(10)
  const [total, setTotal] = useState(0)
  const [cargando, setCargando] = useState(true)
  const [dialogAbierto, setDialogAbierto] = useState(false)
  const [guardando, setGuardando] = useState(false)
  const [form, setForm] = useState(FORM_INICIAL)

  const cargar = () => {
    if (!empresaId) {
      setInvitaciones([])
      setTotal(0)
      setCargando(false)
      return
    }
    setCargando(true)
    api
      .get<Invitacion[]>(`/empresas/${empresaId}/invitaciones`, { skipGlobalError: true })
      .then((r) => {
        setInvitaciones(r.data)
        setTotal(r.data.length)
      })
      .catch(() => onError('No se pudieron cargar las invitaciones.'))
      .finally(() => setCargando(false))
  }

  useEffect(() => {
    cargar()
  }, [empresaId, pagina, tamano])

  const crear = async () => {
    if (!empresaId) return
    setGuardando(true)
    try {
      await api.post(`/empresas/${empresaId}/invitaciones`, {
        email: form.email,
        nombre: form.nombre,
        rol: form.rol,
      }, { skipGlobalError: true })
      setDialogAbierto(false)
      setForm(FORM_INICIAL)
      cargar()
    } catch (e: unknown) {
      onError((e as { response?: { data?: { message?: string } } }).response?.data?.message ?? 'Error al enviar la invitación.')
    } finally {
      setGuardando(false)
    }
  }

  const reenviar = async (id: number) => {
    if (!empresaId) return
    try {
      await api.post(`/empresas/${empresaId}/invitaciones/${id}/reenviar`, {}, { skipGlobalError: true })
      cargar()
    } catch {
      onError('No se pudo reenviar la invitación.')
    }
  }

  const cancelar = async (id: number) => {
    if (!empresaId) return
    if (!window.confirm('¿Cancelar esta invitación? La acción no se puede deshacer.')) return
    try {
      await api.delete(`/empresas/${empresaId}/invitaciones/${id}`, { skipGlobalError: true })
      cargar()
    } catch {
      onError('No se pudo cancelar la invitación.')
    }
  }

  return (
    <>
      <SectionCard
        title="Invitaciones de empresa"
        actions={
          !empresaId ? null : (
            <Button variant="outlined" startIcon={<PersonAddAlt1OutlinedIcon />} onClick={() => setDialogAbierto(true)}>
              Invitar usuario
            </Button>
          )
        }
        padded={!cargando && invitaciones.length === 0}
      >
        {cargando ? (
          <TableSkeleton filas={6} columnas={7} label="Cargando invitaciones…" />
        ) : invitaciones.length === 0 ? (
          <EmptyState
            icon={<PeopleAltOutlinedIcon />}
            title="Sin invitaciones"
            description="Invite usuarios a esta empresa para que colaboren en la gestión contable y fiscal."
          />
        ) : (
          <TableContainer>
            <Table size="small" aria-label="Invitaciones">
              <TableHead>
                <TableRow>
                  <TableCell>Email</TableCell>
                  <TableCell>Nombre</TableCell>
                  <TableCell>Rol</TableCell>
                  <TableCell>Estado</TableCell>
                  <TableCell>Creada</TableCell>
                  <TableCell>Expira</TableCell>
                  <TableCell align="right">Acciones</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {invitaciones.map((inv) => (
                  <TableRow key={inv.id} hover>
                    <TableCell>{inv.email}</TableCell>
                    <TableCell>{inv.nombre ?? '—'}</TableCell>
                    <TableCell>{inv.rol.replace('ROLE_', '')}</TableCell>
                    <TableCell>
                      <Chip size="small" color={COLOR_ESTADO[inv.estado] ?? 'default'} label={inv.estado} />
                    </TableCell>
                    <TableCell>{formatoFecha(inv.createdAt)}</TableCell>
                    <TableCell>{formatoFecha(inv.expiraEn)}</TableCell>
                    <TableCell align="right">
                      <Tooltip title="Ver detalles">
                        <IconButton
                          size="small"
                          onClick={() => {
                            // TODO: dialogo de detalles
                          }}
                          aria-label={`Ver invitación de ${inv.email}`}
                        >
                          <VisibilityOutlinedIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      {inv.estado === 'PENDING' && (
                        <>
                          <Tooltip title="Reenviar invitación">
                            <IconButton
                              size="small"
                              onClick={() => reenviar(inv.id)}
                              aria-label={`Reenviar invitación a ${inv.email}`}
                              color="primary"
                            >
                              <SendOutlinedIcon fontSize="small" />
                            </IconButton>
                          </Tooltip>
                          <Tooltip title="Cancelar invitación">
                            <IconButton
                              size="small"
                              onClick={() => cancelar(inv.id)}
                              aria-label={`Cancelar invitación de ${inv.email}`}
                              color="error"
                            >
                              <CancelOutlinedIcon fontSize="small" />
                            </IconButton>
                          </Tooltip>
                        </>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        )}
        {total > 0 && (
          <TablePagination
            component="div"
            count={total}
            page={pagina}
            onPageChange={(_, nueva) => setPagina(nueva)}
            rowsPerPage={tamano}
            onRowsPerPageChange={e => { setTamano(parseInt(e.target.value, 10)); setPagina(0) }}
            rowsPerPageOptions={[10, 25, 50]}
            labelRowsPerPage="Filas por página"
            labelDisplayedRows={({ from, to, count }) => `${from}–${to} de ${count}`}
          />
        )}
      </SectionCard>

      <Dialog open={dialogAbierto} onClose={() => { if (!guardando) setDialogAbierto(false) }} maxWidth="sm" fullWidth>
        <DialogTitle>Invitar usuario a la empresa</DialogTitle>
        <DialogContent sx={{ display: 'grid', gap: 2, pt: '16px !important' }}>
          <Alert severity="info">
            El invitado recibirá un correo para definir su contraseña. No necesita clave inicial.
          </Alert>
          <TextField label="Correo" type="email" required value={form.email}
            onChange={(e) => setForm((p) => ({ ...p, email: e.target.value }))} />
          <TextField label="Nombre completo" required value={form.nombre}
            onChange={(e) => setForm((p) => ({ ...p, nombre: e.target.value }))} />
          <TextField label="Rol" select value={form.rol}
            onChange={(e) => setForm((p) => ({ ...p, rol: e.target.value }))}>
            {ROLES.map((r) => <MenuItem key={r} value={r}>{r.replace('ROLE_', '')}</MenuItem>)}
          </TextField>
          {error && <Alert severity="error">{error}</Alert>}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogAbierto(false)} disabled={guardando}>Cancelar</Button>
          <Button
            variant="contained"
            onClick={crear}
            disabled={guardando || !form.email || !form.nombre}
            loading={guardando}
          >
            Enviar invitación
          </Button>
        </DialogActions>
      </Dialog>
    </>
  )
}