import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Grid from '@mui/material/Grid2'
import Skeleton from '@mui/material/Skeleton'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import AccountBalanceOutlinedIcon from '@mui/icons-material/AccountBalanceOutlined'
import CheckCircleOutlineIcon from '@mui/icons-material/CheckCircleOutline'
import DescriptionOutlinedIcon from '@mui/icons-material/DescriptionOutlined'
import InboxOutlinedIcon from '@mui/icons-material/InboxOutlined'
import ReceiptLongOutlinedIcon from '@mui/icons-material/ReceiptLongOutlined'
import { api, listarAsientosContables, listarCuentasPuc, listarPeriodosContables } from '../api/client'
import type { MedioMagnetico } from '../api/client'
import EstadoChip from '../components/ui/EstadoChip'
import EmptyState from '../components/ui/EmptyState'
import PageHeader from '../components/ui/PageHeader'
import SectionCard from '../components/ui/SectionCard'
import StatCard from '../components/ui/StatCard'
import { srOnly } from '../components/ui/srOnly'
import { useEmpresaActiva } from '../features/auth/useEmpresaActiva'

const ACCESOS_PRINCIPALES = [
  {
    to: '/app/facturacion/nueva',
    etiqueta: 'Facturar',
    descripcion: 'Emita una factura electrónica desde cero.',
    icono: <ReceiptLongOutlinedIcon />,
  },
  {
    to: '/app/contabilidad?tab=asientos',
    etiqueta: 'Asientos',
    descripcion: 'Revise y registre movimientos contables.',
    icono: <AccountBalanceOutlinedIcon />,
  },
  {
    to: '/app/contabilidad?tab=periodos',
    etiqueta: 'Periodos',
    descripcion: 'Abra, cierre y audite periodos contables.',
    icono: <CheckCircleOutlineIcon />,
  },
  {
    to: '/app/contabilidad?tab=exogena',
    etiqueta: 'Exógena',
    descripcion: 'Genere y valide la información exógena.',
    icono: <DescriptionOutlinedIcon />,
  },
]

const ACCESOS_PRINCIPALES = [
  {
    to: '/app/facturacion/nueva',
    etiqueta: 'Facturar',
    descripcion: 'Emita una factura electrónica desde cero.',
    icono: <ReceiptLongOutlinedIcon />,
  },
  {
    to: '/app/contabilidad?tab=asientos',
    etiqueta: 'Asientos',
    descripcion: 'Revise y registre movimientos contables.',
    icono: <AccountBalanceOutlinedIcon />,
  },
  {
    to: '/app/contabilidad?tab=periodos',
    etiqueta: 'Periodos',
    descripcion: 'Abra, cierre y audite periodos contables.',
    icono: <CheckCircleOutlineIcon />,
  },
  {
    to: '/app/contabilidad?tab=exogena',
    etiqueta: 'Exógena',
    descripcion: 'Genere y valide la información exógena.',
    icono: <DescriptionOutlinedIcon />,
  },
]

const ONBOARDING_CHECKLIST = [
  { id: 1, titulo: 'Plan de Cuentas creado', descripcion: 'Tiene ${cuentasPuc} cuentas PUC', completado: cuentasPuc > 0, icono: <FileTextOutlinedIcon /> },
  { id: 2, titulo: 'Periodo contable creado', descripcion: '${periodosAbiertos} periodos abiertos de ${periodosAbiertos + periodosCerrados}', completado: periodosAbiertos > 0, icono: <CalendarOutlinedIcon /> },
  { id: 3, titulo: 'Primer asiento contabilizado', descripcion: '${asientos} asientos registrados', completado: asientos > 0, icono: <LayoutOutlinedIcon /> },
]

const MODULOS_CONTABLES = [
  { to: '/app/contabilidad?tab=asientos', etiqueta: 'Asientos' },
  { to: '/app/contabilidad?tab=puc', etiqueta: 'Plan de Cuentas' },
  { to: '/app/contabilidad?tab=periodos', etiqueta: 'Periodos' },
  { to: '/app/contabilidad?tab=activos', etiqueta: 'Activos fijos' },
  { to: '/app/contabilidad?tab=exogena', etiqueta: 'Exógena' },
  { to: '/app/contabilidad?tab=libros', etiqueta: 'Libros' },
  { to: '/app/contabilidad?tab=balances', etiqueta: 'Balances' },
  { to: '/app/contabilidad?tab=impuestos', etiqueta: 'Impuestos' },
]

export default function DashboardPage() {
  const navigate = useNavigate()
  const { empresaId, cargando: cargandoEmpresa } = useEmpresaActiva()
  const [medios, setMedios] = useState<MedioMagnetico[]>([])
  const [asientos, setAsientos] = useState<number>(0)
  const [periodosAbiertos, setPeriodosAbiertos] = useState<number>(0)
  const [periodosCerrados, setPeriodosCerrados] = useState<number>(0)
  const [cuentasPuc, setCuentasPuc] = useState<number>(0)
  const [cargando, setCargando] = useState(true)
  const [cargandoContabilidad, setCargandoContabilidad] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [errorContabilidad, setErrorContabilidad] = useState<string | null>(null)
  const [recarga, setRecarga] = useState(0)

  useEffect(() => {
    if (empresaId == null) {
      setMedios([])
      setCargando(false)
      setAsientos(0)
      setPeriodosAbiertos(0)
      setPeriodosCerrados(0)
      setCuentasPuc(0)
      setCargandoContabilidad(false)
      return
    }
    setCargando(true)
    setError(null)
    api
      .get<MedioMagnetico[]>(`/mediomagnetico/empresa/${empresaId}`)
      .then((res) => setMedios(res.data))
      .catch(() => setError('No se pudieron cargar los medios magnéticos.'))
      .finally(() => setCargando(false))
  }, [empresaId, recarga])

  useEffect(() => {
    if (empresaId == null) {
      setCargandoContabilidad(false)
      return
    }
    setCargandoContabilidad(true)
    setErrorContabilidad(null)
    Promise.allSettled([
      listarAsientosContables(empresaId),
      listarPeriodosContables(empresaId),
      listarCuentasPuc(empresaId),
    ]).then(([asientosRes, periodosRes, pucRes]) => {
      if (asientosRes.status === 'fulfilled') setAsientos(asientosRes.value.length)
      if (periodosRes.status === 'fulfilled') {
        setPeriodosAbiertos(periodosRes.value.filter((periodo) => periodo.estado === 'ABIERTO').length)
        setPeriodosCerrados(periodosRes.value.filter((periodo) => periodo.estado === 'CERRADO').length)
      }
      if (pucRes.status === 'fulfilled') setCuentasPuc(pucRes.value.length)
      if (asientosRes.status === 'rejected' || periodosRes.status === 'rejected' || pucRes.status === 'rejected') {
        setErrorContabilidad('No se pudieron cargar los indicadores contables.')
      }
    })
      .catch(() => setErrorContabilidad('No se pudieron cargar los indicadores contables.'))
      .finally(() => setCargandoContabilidad(false))
  }, [empresaId, recarga, asientos, periodosAbiertos, cuentasPuc])

  const valorMetrica = (valor: number, cargandoValor: boolean) =>
    cargandoValor ? <Skeleton variant="text" width={64} height={44} /> : error ? '—' : valor

  return (
    <Box component="section" sx={{ display: 'grid', gap: { xs: 3, md: 4 } }}>
      <PageHeader
        overline="Inicio"
        title="Contabilidad que cierra el ciclo"
        subtitle="Asiente, concilie y cumpla con la DIAN desde un solo lugar."
        actions={
          <>
            <Button variant="contained" onClick={() => navigate('/app/facturacion/nueva')}>
              Facturar ahora
            </Button>
            <Button variant="outlined" onClick={() => navigate('/app/contabilidad?tab=asientos')}>
              Ir a contabilidad
            </Button>
          </>
        }
      />

      <SectionCard title="Contabilidad, paso a paso" subtitle="Accesos directos para cerrar el ciclo de cada operación.">
        <Grid container spacing={2}>
          {ACCESOS_PRINCIPALES.map(({ to, etiqueta, descripcion, icono }) => (
            <Grid key={to} size={{ xs: 12, md: 3 }}>
              <Button
                fullWidth
                variant="outlined"
                onClick={() => navigate(to)}
                startIcon={icono}
                sx={{
                  height: '100%',
                  justifyContent: 'flex-start',
                  px: 2.5,
                  py: 2,
                  textAlign: 'left',
                  whiteSpace: 'normal',
                }}
              >
                <Box sx={{ display: 'grid', gap: 0.25 }}>
                  <Typography variant="subtitle2">{etiqueta}</Typography>
                  <Typography variant="caption" color="text.secondary">
                    {descripcion}
                  </Typography>
                </Box>
              </Button>
            </Grid>
          ))}
        </Grid>
      </SectionCard>

      <Grid container spacing={2}>
          <StatCard
            label="Asientos contables"
            value={valorMetrica(asientos, cargandoContabilidad)}
            tone="primary"
            icon={<AccountBalanceOutlinedIcon />}
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Periodos abiertos"
            value={valorMetrica(periodosAbiertos, cargandoContabilidad)}
            tone="warning"
            icon={<CheckCircleOutlineIcon />}
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Periodos cerrados"
            value={valorMetrica(periodosCerrados, cargandoContabilidad)}
            tone="success"
            icon={<CheckCircleOutlineIcon />}
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Cuentas P
UC"
            value={valorMetrica(cuentasPuc, cargandoContabilidad)}
            tone="primary"
            icon={<DescriptionOutlinedIcon />}
          />
        </Grid>
      </Grid>

      {!cargandoEmpresa && empresaId == null && (
        <p>No tiene una empresa asignada. Contacte al administrador para vincular su cuenta a una empresa.</p>
      )}

      {errorContabilidad && (
        <Alert severity="error">
          {errorContabilidad}
        </Alert>
      )}

      {error && (
        <Alert
          severity="error"
          action={
            <Button color="inherit" size="small" onClick={() => setRecarga((n) => n + 1)}>
              Reintentar
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      <SectionCard title="Módulos contables" subtitle="Entre directamente a cada área de la contabilidad.">
        <Grid container spacing={1.5}>
          {MODULOS_CONTABLES.map(({ to, etiqueta }) => (
            <Grid key={to} size={{ xs: 6, sm: 4, md: 3 }}>
              <Button fullWidth variant="text" onClick={() => navigate(to)}>
                {etiqueta}
              </Button>
            </Grid>
          ))}
        </Grid>
      </SectionCard>

      {error && (
        <Alert
          severity="error"
          action={
            <Button color="inherit" size="small" onClick={() => setRecarga((n) => n + 1)}>
              Reintentar
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      <SectionCard title="Medios magnéticos" subtitle="Seleccione un reporte para validarlo o ver su detalle.">
        {cargando && (
          <Box role="status" aria-live="polite" aria-busy="true">
            <Box sx={srOnly}>Cargando medios magnéticos…</Box>
            <Stack spacing={1.5} aria-hidden="true">
              {[0, 1, 2].map((fila) => (
                <Box
                  key={fila}
                  sx={{
                    display: 'flex',
                    flexWrap: 'wrap',
                    gap: 2,
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    p: 2,
                    borderRadius: 2,
                    border: '1px solid',
                    borderColor: (t) => t.palette.divider,
                  }}
                >
                  <Box sx={{ display: 'grid', gap: 0.5, flex: 1, minWidth: 180 }}>
                    <Skeleton variant="text" width="45%" />
                    <Skeleton variant="text" width="65%" />
                  </Box>
                  <Skeleton variant="rounded" width={92} height={34} />
                </Box>
              ))}
            </Stack>
          </Box>
        )}

        {!cargando && !error && medios.length === 0 && (
          <EmptyState
            icon={<InboxOutlinedIcon />}
            title="Sin reportes cargados"
            description="Aún no hay medios magnéticos para esta empresa. Cargue un archivo Excel para comenzar."
            action={
              <Button variant="contained" onClick={() => navigate('/app/carga')}>
                Cargar datos
              </Button>
            }
          />
        )}

        {!cargando && medios.length > 0 && (
          <Stack spacing={1.5}>
            {medios.map((m) => (
              <Box
                key={m.id}
                sx={{
                  display: 'flex',
                  flexWrap: 'wrap',
                  gap: 2,
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  p: 2,
                  borderRadius: 2,
                  border: '1px solid',
                  borderColor: (t) => t.palette.divider,
                  transition: 'border-color 180ms ease, background-color 180ms ease',
                  '&:hover': {
                    borderColor: (t) => t.palette.primary.main,
                    bgcolor: (t) => t.palette.action.hover,
                  },
                }}
              >
                <Box sx={{ minWidth: 0 }}>
                  <Typography variant="subtitle1">
                    Formato {m.formato} · Año gravable {m.anioGravable}
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    {m.empresaRazonSocial} — NIT {m.empresaNit}
                  </Typography>
                </Box>
                <Stack direction="row" spacing={1} alignItems="center">
                  <EstadoChip estado={m.estado} />
                  <Button size="small" onClick={() => navigate(`/app/validacion/${m.id}`)}>
                    Validar
                  </Button>
                  <Button size="small" onClick={() => navigate(`/app/reporte/${m.id}`)}>
                    Reporte
                  </Button>
                </Stack>
              </Box>
            ))}
          </Stack>
        )}
      </SectionCard>
    </Box>
  )
}
