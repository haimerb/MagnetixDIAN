import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Grid from '@mui/material/Grid2'
import Skeleton from '@mui/material/Skeleton'
import AccountTreeOutlinedIcon from '@mui/icons-material/AccountTreeOutlined'
import EventAvailableOutlinedIcon from '@mui/icons-material/EventAvailableOutlined'
import MenuBookOutlinedIcon from '@mui/icons-material/MenuBookOutlined'
import PercentOutlinedIcon from '@mui/icons-material/PercentOutlined'
import {
  listarAsientosContables,
  listarCuentasPuc,
  listarPeriodosContables,
  listarTarifasImpuesto,
} from '../api/client'
import type { PeriodoContable } from '../api/client'
import PageHeader from '../components/ui/PageHeader'
import StatCard from '../components/ui/StatCard'
import OnboardingContable, {
  type ResumenOnboarding,
} from '../features/contabilidad/OnboardingContable'
import { useEmpresaActiva } from '../features/auth/useEmpresaActiva'

const RESUMEN_VACIO: ResumenOnboarding = {
  cuentasPuc: 0,
  periodosAbiertos: 0,
  periodosCerrados: 0,
  asientos: 0,
  tarifas: 0,
}

export default function DashboardPage() {
  const { empresaId, cargando: cargandoEmpresa } = useEmpresaActiva()
  const [resumen, setResumen] = useState<ResumenOnboarding>(RESUMEN_VACIO)
  const [cargandoContabilidad, setCargandoContabilidad] = useState(true)
  const [errorContabilidad, setErrorContabilidad] = useState<string | null>(null)

  useEffect(() => {
    let cancelado = false
    async function cargarDatos() {
      if (cargandoEmpresa) return
      if (empresaId == null) {
        if (!cancelado) {
          setResumen(RESUMEN_VACIO)
          setCargandoContabilidad(false)
        }
        return
      }
      setCargandoContabilidad(true)
      setErrorContabilidad(null)
      const anio = new Date().getFullYear()
      const [asientosRes, periodosRes, pucRes, tarifasRes] = await Promise.allSettled([
        listarAsientosContables(empresaId),
        listarPeriodosContables(empresaId),
        listarCuentasPuc(empresaId),
        listarTarifasImpuesto(empresaId, anio),
      ])
      if (cancelado) return
      let huboError = false
      let asientos = 0
      let periodosAbiertos = 0
      let periodosCerrados = 0
      let cuentasPuc = 0
      let tarifas = 0
      if (asientosRes.status === 'fulfilled') {
        asientos = Array.isArray(asientosRes.value) ? asientosRes.value.length : 0
      } else {
        huboError = true
      }
      if (periodosRes.status === 'fulfilled') {
        const periodos: PeriodoContable[] = Array.isArray(periodosRes.value) ? periodosRes.value : []
        periodosAbiertos = periodos.filter((p) => p.estado === 'ABIERTO').length
        periodosCerrados = periodos.filter((p) => p.estado === 'CERRADO').length
      } else {
        huboError = true
      }
      if (pucRes.status === 'fulfilled') {
        cuentasPuc = Array.isArray(pucRes.value) ? pucRes.value.length : 0
      } else {
        huboError = true
      }
      if (tarifasRes.status === 'fulfilled') {
        tarifas = Array.isArray(tarifasRes.value) ? tarifasRes.value.length : 0
      } else {
        huboError = true
      }
      setResumen({ asientos, periodosAbiertos, periodosCerrados, cuentasPuc, tarifas })
      setErrorContabilidad(huboError ? 'No se pudieron cargar los indicadores contables.' : null)
      setCargandoContabilidad(false)
    }
    cargarDatos()
    return () => {
      cancelado = true
    }
  }, [empresaId, cargandoEmpresa])

  const valorCargando = <Skeleton width={48} height={40} />

  return (
    <Box component="section" sx={{ display: 'grid', gap: 3 }}>
      <PageHeader
        title="Panel Principal"
        subtitle="Resumen contable y primeros pasos de la empresa activa."
      />
      {empresaId != null && (
        <OnboardingContable resumen={resumen} cargando={cargandoContabilidad} />
      )}
      <Grid container spacing={2}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Asientos contables"
            value={cargandoContabilidad ? valorCargando : resumen.asientos}
            icon={<MenuBookOutlinedIcon />}
            hint="Movimientos registrados"
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Periodos abiertos"
            value={cargandoContabilidad ? valorCargando : resumen.periodosAbiertos}
            icon={<EventAvailableOutlinedIcon />}
            tone="info"
            hint={`${resumen.periodosCerrados} ${resumen.periodosCerrados === 1 ? 'cerrado' : 'cerrados'}`}
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Plan de Cuentas"
            value={cargandoContabilidad ? valorCargando : resumen.cuentasPuc}
            icon={<AccountTreeOutlinedIcon />}
            tone="success"
            hint="Cuentas del PUC"
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Tarifas de impuestos"
            value={cargandoContabilidad ? valorCargando : resumen.tarifas}
            icon={<PercentOutlinedIcon />}
            tone="warning"
            hint="Vigentes en el año actual"
          />
        </Grid>
      </Grid>
      {!cargandoEmpresa && empresaId == null && (
        <Alert severity="info">
          No tiene una empresa asignada. Contacte al administrador para vincular su cuenta a una
          empresa.
        </Alert>
      )}
      {errorContabilidad && <Alert severity="error">{errorContabilidad}</Alert>}
    </Box>
  )
}
