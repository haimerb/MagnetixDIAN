import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Grid from '@mui/material/Grid2'
import MenuItem from '@mui/material/MenuItem'
import Skeleton from '@mui/material/Skeleton'
import TextField from '@mui/material/TextField'
import AccountTreeOutlinedIcon from '@mui/icons-material/AccountTreeOutlined'
import AccountBalanceWalletOutlinedIcon from '@mui/icons-material/AccountBalanceWalletOutlined'
import EventAvailableOutlinedIcon from '@mui/icons-material/EventAvailableOutlined'
import MenuBookOutlinedIcon from '@mui/icons-material/MenuBookOutlined'
import PercentOutlinedIcon from '@mui/icons-material/PercentOutlined'
import SavingsOutlinedIcon from '@mui/icons-material/SavingsOutlined'
import TrendingUpOutlinedIcon from '@mui/icons-material/TrendingUpOutlined'
import {
  listarAsientosContables,
  listarCuentasPuc,
  listarPeriodosContables,
  listarTarifasImpuesto,
  listarCalendarioTributario,
  obtenerArApAging,
  obtenerBalanceComprobacion,
  obtenerEstadoResultados,
  obtenerFlujoEfectivo,
} from '../api/client'
import type {
  AsientoContable,
  ArApAging,
  BalanceComprobacion,
  CalendarioTributario,
  EstadoFinanciero,
  FlujoEfectivo,
  PeriodoContable,
} from '../api/client'
import GraficoBarras, { type TonoGrafico } from '../components/ui/GraficoBarras'
import PageHeader from '../components/ui/PageHeader'
import StatCard from '../components/ui/StatCard'
import OnboardingContable, {
  type ResumenOnboarding,
} from '../features/contabilidad/OnboardingContable'
import { useEmpresaActiva } from '../features/auth/useEmpresaActiva'
import { usePermisos } from '../features/auth/usePermisos'
import { money } from '../features/facturacion/calculos'

const RESUMEN_VACIO: ResumenOnboarding = {
  cuentasPuc: 0,
  periodosAbiertos: 0,
  periodosCerrados: 0,
  asientos: 0,
  tarifas: 0,
}

type Kpis = {
  caja: number | null
  flujoNeto: number | null
  ingresos: number | null
  egresos: number | null
  utilidad: number | null
  arApAging: ArApAging | null
}

const KPIS_VACIOS: Kpis = {
  caja: null,
  flujoNeto: null,
  ingresos: null,
  egresos: null,
  utilidad: null,
  arApAging: null,
}

function totalPorPatron(resultados: EstadoFinanciero | null, patron: RegExp): number | null {
  if (!resultados || !Array.isArray(resultados.grupos)) return null
  const grupos = resultados.grupos.filter((grupo) => patron.test(grupo.nombre))
  if (grupos.length === 0) return null
  return grupos.reduce((total, grupo) => total + grupo.total, 0)
}

const TONOS_RESUMEN: TonoGrafico[] = ['success', 'error', 'info', 'primary']

function saldoCaja(balance: BalanceComprobacion | null) {
  if (!balance || !Array.isArray(balance.cuentas)) return null
  const cuentas = balance.cuentas.filter((cuenta) => {
    const codigo = cuenta.codigo.toLowerCase()
    const nombre = cuenta.nombre.toLowerCase()
    return codigo.startsWith('1105') || codigo.startsWith('1110') || nombre.includes('caja') || nombre.includes('bancos')
  })
  if (cuentas.length === 0) return null
  return cuentas.reduce((total, cuenta) => total + cuenta.saldoFinal, 0)
}

function enPeriodo(asiento: AsientoContable, fechaDesde: string | null, fechaHasta: string | null) {
  const fecha = String(asiento.fecha ?? '').slice(0, 10)
  if (!fecha) return true
  return (!fechaDesde || fecha >= fechaDesde) && (!fechaHasta || fecha <= fechaHasta)
}

export default function DashboardPage() {
  const { empresaId, cargando: cargandoEmpresa } = useEmpresaActiva()
  const { isAdmin, hasRole, sesion } = usePermisos()
  const [resumen, setResumen] = useState<ResumenOnboarding>(RESUMEN_VACIO)
  const [kpis, setKpis] = useState<Kpis>(KPIS_VACIOS)
  const [periodos, setPeriodos] = useState<PeriodoContable[]>([])
  const [periodoSeleccionado, setPeriodoSeleccionado] = useState<number | null>(null)
  const [calendario, setCalendario] = useState<CalendarioTributario[]>([])
  const [cargandoContabilidad, setCargandoContabilidad] = useState(true)
  const [errorContabilidad, setErrorContabilidad] = useState<string | null>(null)

  const esContador = hasRole('ROLE_CONTADOR')
  const rolDashboard = isAdmin ? 'Administración' : esContador ? 'Contabilidad' : 'Empresa'
  const mostrarContabilidad = isAdmin || esContador || sesion == null

  useEffect(() => {
    let cancelado = false
    async function cargarDatos() {
      if (cargandoEmpresa) return
      if (empresaId == null) {
        if (!cancelado) {
          setResumen(RESUMEN_VACIO)
          setKpis(KPIS_VACIOS)
          setPeriodos([])
          setCalendario([])
          setPeriodoSeleccionado(null)
          setCargandoContabilidad(false)
        }
        return
      }
      setCargandoContabilidad(true)
      setErrorContabilidad(null)

      let periodosEmpresa: PeriodoContable[] = []
      let huboError = false
      try {
        const respuesta = await listarPeriodosContables(empresaId)
        periodosEmpresa = Array.isArray(respuesta) ? respuesta : []
      } catch {
        huboError = true
      }
      if (cancelado) return

      const periodoElegido =
        periodosEmpresa.find((p) => p.id === periodoSeleccionado) ??
        periodosEmpresa.find((p) => p.estado === 'ABIERTO') ??
        periodosEmpresa[0] ??
        null
      const anioPeriodo = periodoElegido?.anio ?? new Date().getFullYear()
      const fechaDesde = periodoElegido?.fechaDesde ?? `${anioPeriodo}-01-01`
      const fechaHasta = periodoElegido?.fechaHasta ?? `${anioPeriodo}-12-31`
      setPeriodos(periodosEmpresa)

      const [
        asientosRes,
        pucRes,
        tarifasRes,
        calendarioRes,
        balanceRes,
        flujoRes,
        resultadosRes,
        arApAgingRes,
      ] = await Promise.allSettled([
        listarAsientosContables(empresaId),
        listarCuentasPuc(empresaId),
        listarTarifasImpuesto(empresaId, anioPeriodo),
        listarCalendarioTributario(empresaId, anioPeriodo),
        obtenerBalanceComprobacion(empresaId, fechaDesde, fechaHasta),
        obtenerFlujoEfectivo(empresaId, fechaDesde, fechaHasta),
        obtenerEstadoResultados(empresaId, fechaDesde, fechaHasta),
        obtenerArApAging(empresaId),
      ])
      if (cancelado) return

      let asientos: AsientoContable[] = []
      let cuentasPuc = 0
      let tarifas = 0
      let balance: BalanceComprobacion | null = null
      let flujo: FlujoEfectivo | null = null
      let resultados: EstadoFinanciero | null = null
      let arApAging: ArApAging | null = null

      if (asientosRes.status === 'fulfilled') {
        asientos = Array.isArray(asientosRes.value) ? asientosRes.value : []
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
      if (calendarioRes.status === 'fulfilled') {
        setCalendario(Array.isArray(calendarioRes.value) ? calendarioRes.value : [])
      } else {
        setCalendario([])
        huboError = true
      }
      if (balanceRes.status === 'fulfilled') {
        balance = balanceRes.value
      } else {
        huboError = true
      }
      if (flujoRes.status === 'fulfilled') {
        flujo = flujoRes.value
      } else {
        huboError = true
      }
      if (resultadosRes.status === 'fulfilled') {
        resultados = resultadosRes.value
      } else {
        huboError = true
      }
      if (arApAgingRes.status === 'fulfilled') {
        arApAging = arApAgingRes.value
      } else {
        huboError = true
      }

      const asientosFiltrados = asientos.filter((asiento) => enPeriodo(asiento, fechaDesde, fechaHasta))
      setResumen({
        asientos: asientosFiltrados.length,
        periodosAbiertos: periodosEmpresa.filter((p) => p.estado === 'ABIERTO').length,
        periodosCerrados: periodosEmpresa.filter((p) => p.estado === 'CERRADO').length,
        cuentasPuc,
        tarifas,
      })
      setKpis({
        caja: saldoCaja(balance),
        flujoNeto: flujo?.neto ?? null,
        ingresos: totalPorPatron(resultados, /ingreso/i),
        egresos: totalPorPatron(resultados, /costo|gasto/i),
        utilidad: resultados?.total ?? null,
        arApAging,
      })
      setErrorContabilidad(huboError ? 'No se pudieron cargar los indicadores contables.' : null)
      setCargandoContabilidad(false)
    }
    cargarDatos()
    return () => {
      cancelado = true
    }
  }, [empresaId, cargandoEmpresa, periodoSeleccionado])

  const valorCargando = <Skeleton width={48} height={40} />
  const valor = (numero: number | null) => (numero == null ? '—' : money(numero))
  const datosAging =
    kpis.arApAging?.totalesAr && kpis.arApAging?.totalesAp ? kpis.arApAging : null

  return (
    <Box component="section" sx={{ display: 'grid', gap: 3 }}>
      <PageHeader
        overline={rolDashboard}
        title="Panel Principal"
        subtitle={
          mostrarContabilidad
            ? 'KPIs reales, calendario tributario y primeros pasos de la empresa activa.'
            : 'Resumen de la empresa activa.'
        }
      />
      {empresaId != null && (
        <TextField
          select
          label="Periodo"
          value={periodoSeleccionado ?? ''}
          onChange={(evento) => setPeriodoSeleccionado(evento.target.value === '' ? null : Number(evento.target.value))}
          size="small"
          sx={{ maxWidth: 240 }}
        >
          <MenuItem value="">Sin filtro</MenuItem>
          {periodos.map((p) => (
            <MenuItem key={p.id} value={p.id}>
              {p.anio ?? ''}-{String(p.mes ?? '').padStart(2, '0')}
            </MenuItem>
          ))}
        </TextField>
      )}
      {empresaId != null && mostrarContabilidad && (
        <OnboardingContable resumen={resumen} cargando={cargandoContabilidad} />
      )}
      <Grid container spacing={2}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Caja"
            value={cargandoContabilidad ? valorCargando : valor(kpis.caja)}
            icon={<SavingsOutlinedIcon />}
            tone="success"
            hint="Cuentas de caja/bancos · dato real"
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Flujo de efectivo"
            value={cargandoContabilidad ? valorCargando : valor(kpis.flujoNeto)}
            icon={<AccountBalanceWalletOutlinedIcon />}
            tone="info"
            hint="Neto del periodo"
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Utilidad"
            value={cargandoContabilidad ? valorCargando : valor(kpis.utilidad)}
            icon={<TrendingUpOutlinedIcon />}
            tone={kpis.utilidad != null && kpis.utilidad < 0 ? 'warning' : 'success'}
            hint="Estado de resultados · periodo"
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            label="Tarifas de impuestos"
            value={cargandoContabilidad ? valorCargando : resumen.tarifas}
            icon={<PercentOutlinedIcon />}
            tone="warning"
            hint="Vigentes en el año"
          />
        </Grid>
      </Grid>
      {mostrarContabilidad && (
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
              label="AR aging"
              value={cargandoContabilidad ? valorCargando : valor(kpis.arApAging?.totalesAr?.total ?? null)}
              hint={`0-30 ${money(kpis.arApAging?.totalesAr?.d0a30 ?? 0)} · 31-60 ${money(kpis.arApAging?.totalesAr?.d31a60 ?? 0)} · 61-90 ${money(kpis.arApAging?.totalesAr?.d61a90 ?? 0)} · 90+ ${money(kpis.arApAging?.totalesAr?.d90mas ?? 0)}`}
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6, md: 3 }}>
            <StatCard
              label="AP aging"
              value={cargandoContabilidad ? valorCargando : valor(kpis.arApAging?.totalesAp?.total ?? null)}
              hint={`0-30 ${money(kpis.arApAging?.totalesAp?.d0a30 ?? 0)} · 31-60 ${money(kpis.arApAging?.totalesAp?.d31a60 ?? 0)} · 61-90 ${money(kpis.arApAging?.totalesAp?.d61a90 ?? 0)} · 90+ ${money(kpis.arApAging?.totalesAp?.d90mas ?? 0)}`}
            />
          </Grid>
        </Grid>
      )}
      {mostrarContabilidad && !cargandoContabilidad && kpis.ingresos != null && (
        <GraficoBarras
          titulo="Ingresos, egresos, utilidad y caja"
          ariaLabel="Resumen financiero del periodo"
          etiquetas={['Ingresos', 'Egresos', 'Utilidad', 'Caja']}
          series={[
            {
              nombre: 'Periodo',
              tono: 'primary',
              valores: [kpis.ingresos, kpis.egresos ?? 0, kpis.utilidad ?? 0, kpis.caja ?? 0],
            },
          ]}
          tonosPorEtiqueta={TONOS_RESUMEN}
          formatearValor={(valor) => money(Math.round(valor))}
        />
      )}
      {mostrarContabilidad && !cargandoContabilidad && datosAging && (
        <GraficoBarras
          titulo="Cartera por vencimiento"
          ariaLabel="Cartera por cobrar y por pagar por rango de vencimiento"
          etiquetas={['0-30', '31-60', '61-90', '90+', 'Sin vencimiento']}
          series={[
            {
              nombre: 'Por cobrar',
              tono: 'info',
              valores: [
                datosAging.totalesAr.d0a30,
                datosAging.totalesAr.d31a60,
                datosAging.totalesAr.d61a90,
                datosAging.totalesAr.d90mas,
                datosAging.totalesAr.sinVencimiento,
              ],
            },
            {
              nombre: 'Por pagar',
              tono: 'warning',
              valores: [
                datosAging.totalesAp.d0a30,
                datosAging.totalesAp.d31a60,
                datosAging.totalesAp.d61a90,
                datosAging.totalesAp.d90mas,
                datosAging.totalesAp.sinVencimiento,
              ],
            },
          ]}
          formatearValor={(valor) => money(Math.round(valor))}
        />
      )}
      {mostrarContabilidad && calendario.length > 0 && (
        <Alert severity="info">
          Calendario tributario:{' '}
          {calendario
            .slice(0, 3)
            .map((evento) => `${evento.impuestoCodigo} ${evento.periodo} ${evento.fechaLimite}`)
            .join(' · ')}
        </Alert>
      )}
      {!cargandoEmpresa && empresaId == null && (
        <Alert severity="info">
          No tiene una empresa asignada. Contacte al administrador para vincular su cuenta a una
          empresa.
        </Alert>
      )}
      {errorContabilidad && <Alert severity="error">{errorContabilidad}</Alert>}
      {cargandoContabilidad && <Alert severity="info">Cargando indicadores…</Alert>}
    </Box>
  )
}
