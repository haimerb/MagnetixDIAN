import Box from '@mui/material/Box'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import PageHeader from '../components/ui/PageHeader'
import { useSearchParams } from 'react-router-dom'
import ActivosTab from '../features/contabilidad/ActivosTab'
import AsientosTab from '../features/contabilidad/AsientosTab'
import BalancesTab from '../features/contabilidad/BalancesTab'
import CatalogosTab from '../features/contabilidad/CatalogosTab'
import ExogenaTab from '../features/contabilidad/ExogenaTab'
import ImpuestosTab from '../features/contabilidad/ImpuestosTab'
import LibrosTab from '../features/contabilidad/LibrosTab'
import PendientesTab from '../features/contabilidad/PendientesTab'
import PeriodosTab from '../features/contabilidad/PeriodosTab'
import { useEmpresaActiva } from '../features/auth/useEmpresaActiva'

const SECCIONES = [
  { value: 'asientos', label: 'Asientos', titulo: 'Asientos contables' },
  { value: 'pendientes', label: 'Pendientes', titulo: 'Asientos pendientes' },
  { value: 'puc', label: 'PUC', titulo: 'Plan único de cuentas' },
  { value: 'periodos', label: 'Periodos', titulo: 'Periodos contables' },
  { value: 'activos', label: 'Activos fijos', titulo: 'Activos fijos y depreciación' },
  { value: 'exogena', label: 'Exógena', titulo: 'Información exógena' },
  { value: 'libros', label: 'Libros', titulo: 'Libros contables' },
  { value: 'balances', label: 'Balances', titulo: 'Balances contables' },
  { value: 'impuestos', label: 'Impuestos', titulo: 'Impuestos' },
] as const

type Seccion = (typeof SECCIONES)[number]['value']

const VALORES = new Set<string>(SECCIONES.map((seccion) => seccion.value))

export default function ContabilidadPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const { empresaId, cargando: cargandoEmpresa } = useEmpresaActiva()
  const valorSolicitado = searchParams.get('tab') ?? 'asientos'
  const tab: Seccion = VALORES.has(valorSolicitado) ? (valorSolicitado as Seccion) : 'asientos'
  const titulo = SECCIONES.find((seccion) => seccion.value === tab)?.titulo ?? 'Asientos contables'

  return (
    <Box component="section" sx={{ display: 'grid', gap: 3 }}>
      <PageHeader title={titulo} subtitle="Asientos, pendientes, PUC, periodos, activos, exógena, libros, balances e impuestos." />
      <Tabs
        value={tab}
        onChange={(_, valor) => setSearchParams({ tab: String(valor) })}
        variant="scrollable"
        allowScrollButtonsMobile
        aria-label="Secciones de contabilidad"
      >
        {SECCIONES.map((seccion) => (
          <Tab key={seccion.value} value={seccion.value} label={seccion.label} />
        ))}
      </Tabs>
      {tab === 'asientos' && <AsientosTab empresaId={empresaId} cargandoEmpresa={cargandoEmpresa} />}
      {tab === 'pendientes' && <PendientesTab empresaId={empresaId} cargandoEmpresa={cargandoEmpresa} />}
      {tab === 'puc' && (
        <CatalogosTab
          empresaId={empresaId}
          cargandoEmpresa={cargandoEmpresa}
          titulo="Plan único de cuentas"
          descripcion="Cuentas contables de la empresa activa"
        />
      )}
      {tab === 'periodos' && <PeriodosTab empresaId={empresaId} cargandoEmpresa={cargandoEmpresa} />}
      {tab === 'activos' && <ActivosTab empresaId={empresaId} cargandoEmpresa={cargandoEmpresa} />}
      {tab === 'exogena' && <ExogenaTab empresaId={empresaId} cargandoEmpresa={cargandoEmpresa} />}
      {tab === 'libros' && <LibrosTab empresaId={empresaId} cargandoEmpresa={cargandoEmpresa} />}
      {tab === 'balances' && <BalancesTab empresaId={empresaId} cargandoEmpresa={cargandoEmpresa} />}
      {tab === 'impuestos' && <ImpuestosTab empresaId={empresaId} cargandoEmpresa={cargandoEmpresa} />}
    </Box>
  )
}
