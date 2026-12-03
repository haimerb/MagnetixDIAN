import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import { listarAsientosContables, listarCuentasPuc, listarPeriodosContables } from '../api/client'
import type { PeriodoContable } from '../api/client'
import PageHeader from '../components/ui/PageHeader'
import { useEmpresaActiva } from '../features/auth/useEmpresaActiva'

const MODULOS_CONTABLES = [
  { key: 'asientos', label: 'Asientos' },
  { key: 'periodos', label: 'Periodos' },
  { key: 'cuentasPuc', label: 'Plan de Cuentas' },
]

export default function DashboardPage() {
  const { empresaId, cargando: cargandoEmpresa } = useEmpresaActiva()
  const [asientos, setAsientos] = useState(0)
  const [periodosAbiertos, setPeriodosAbiertos] = useState(0)
  const [periodosCerrados, setPeriodosCerrados] = useState(0)
  const [cuentasPuc, setCuentasPuc] = useState(0)
  const [cargandoContabilidad, setCargandoContabilidad] = useState(true)
  const [errorContabilidad, setErrorContabilidad] = useState<string | null>(null)

  useEffect(() => {
    let cancelado = false
    async function cargarDatos() {
      if (cargandoEmpresa) return
      if (empresaId == null) {
        if (!cancelado) {
          setAsientos(0)
          setPeriodosAbiertos(0)
          setPeriodosCerrados(0)
          setCuentasPuc(0)
          setCargandoContabilidad(false)
        }
        return
      }
      setCargandoContabilidad(true)
      setErrorContabilidad(null)
      const [asientosRes, periodosRes, pucRes] = await Promise.allSettled([
        listarAsientosContables(empresaId),
        listarPeriodosContables(empresaId),
        listarCuentasPuc(empresaId),
      ])
      if (cancelado) return
      let huboError = false
      if (asientosRes.status === 'fulfilled') {
        setAsientos(Array.isArray(asientosRes.value) ? asientosRes.value.length : 0)
      } else {
        huboError = true
        setAsientos(0)
      }
      if (periodosRes.status === 'fulfilled') {
        const periodos: PeriodoContable[] = Array.isArray(periodosRes.value) ? periodosRes.value : []
        setPeriodosAbiertos(periodos.filter((p) => p.estado === 'ABIERTO').length)
        setPeriodosCerrados(periodos.filter((p) => p.estado === 'CERRADO').length)
      } else {
        huboError = true
        setPeriodosAbiertos(0)
        setPeriodosCerrados(0)
      }
      if (pucRes.status === 'fulfilled') {
        setCuentasPuc(Array.isArray(pucRes.value) ? pucRes.value.length : 0)
      } else {
        huboError = true
        setCuentasPuc(0)
      }
      setErrorContabilidad(huboError ? 'No se pudieron cargar los indicadores contables.' : null)
      setCargandoContabilidad(false)
    }
    cargarDatos()
    return () => {
      cancelado = true
    }
  }, [empresaId, cargandoEmpresa])

  return (
    <section>
      <PageHeader title="Panel Principal" />
      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
        {MODULOS_CONTABLES.map((modulo) => (
          <div key={modulo.key} style={{ padding: 2, borderRadius: 2, background: '#fff', boxShadow: '0 1px 2px 0 rgba(0,0,0,0.1)', minHeight: 120, flex: 1, minWidth: 180, display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center' }}>
            <span style={{ fontWeight: 600, marginBottom: 4, textAlign: 'center' }}>{modulo.label}</span>
            <span style={{ textAlign: 'center' }}>
              {cargandoContabilidad
                ? 'Cargando…'
                : modulo.key === 'asientos'
                  ? `Asientos contables: ${asientos}`
                  : modulo.key === 'periodos'
                    ? `Periodos abiertos: ${periodosAbiertos}, cerrados: ${periodosCerrados}`
                    : `Plan de Cuentas: ${cuentasPuc} cuentas`}
            </span>
          </div>
        ))}
      </div>
      {!cargandoEmpresa && empresaId == null && (
        <p>No tiene una empresa asignada. Contacte al administrador para vincular su cuenta a una empresa.</p>
      )}
      {errorContabilidad && <Alert severity="error">{errorContabilidad}</Alert>}
    </section>
  )
}
