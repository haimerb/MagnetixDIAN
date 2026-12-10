import { useEffect, useState, useCallback } from 'react'
import {
  Box,
  Grid,
  Card,
  CardContent,
  CardHeader,
  Typography,
  Select,
  MenuItem,
  FormControl,
  InputLabel,
  Button,
  IconButton,
  Divider,
  Chip,
  Alert,
  Skeleton,
  TextField,
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  Checkbox,
  FormControlLabel,
  Tabs,
  Tab,
} from '@mui/material'
import {
  BarChart as BarChartIcon,
  Download as DownloadIcon,
  Refresh as RefreshIcon,
  Settings as SettingsIcon,
  ShowChart as ShowChartIcon,
  TableChart as TableChartIcon,
  Delete as DeleteIcon,
  Add as AddIcon,
  PieChart as PieChartIcon,
} from '@mui/icons-material'
import PageHeader from '../components/ui/PageHeader'
import { useEmpresaActiva } from '../features/auth/useEmpresaActiva'
import { usePermisos } from '../features/auth/usePermisos'
import {
  obtenerKpisDashboard,
  obtenerWidgetsDisponibles,
  obtenerConfiguracionDashboard,
  guardarConfiguracionDashboard,
  listarReportesProgramados,
  crearReporteProgramado,
  eliminarReporteProgramado,
  toggleReporteProgramado,
  obtenerSerieFacturacion,
  exportarReporteAnalytics,
  type AnalyticsKpi,
  type AnalyticsWidget,
  type DashboardConfig,
  type ReporteProgramado,
  type ReporteProgramadoRequest,
  type AnalyticsWidgetDataPoint,
} from '../api/client'
import {
  BarChart,
  Bar,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip as RechartsTooltip,
  Legend,
  ResponsiveContainer,
  Area,
  Pie,
  PieChart as RechartsPieChart,
  Cell,
  ComposedChart,
} from 'recharts'

const COLORS = ['#22c55e', '#3b82f6', '#f59e0b', '#ef4444', '#8b5cf6', '#06b6d4', '#f97316', '#84cc16']

function formatNumber(value: number): string {
  if (value >= 1e9) return (value / 1e9).toFixed(1) + 'B'
  if (value >= 1e6) return (value / 1e6).toFixed(1) + 'M'
  if (value >= 1e3) return (value / 1e3).toFixed(1) + 'K'
  return value.toLocaleString()
}

function CustomTooltip({ active, payload, label }: { active?: boolean; payload?: Array<{ value: number; name: string; color: string; dataKey: string }>; label?: string }) {
  if (active && payload && payload.length) {
    return (
      <Box sx={{ bgcolor: 'background.paper', border: '1px solid', borderColor: 'divider', borderRadius: 1, p: 1.5, boxShadow: 3 }}>
        <Typography variant="caption" color="text.secondary" sx={{ mb: 1 }}>
          {label}
        </Typography>
        {payload.map((entry, index) => (
          <Box key={index} sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 0.5 }}>
            <Box sx={{ width: 8, height: 8, borderRadius: '50%', bgcolor: entry.color }} />
            <Typography variant="body2">
              <strong>{entry.name}:</strong> {entry.value.toLocaleString()}
            </Typography>
          </Box>
        ))}
      </Box>
    )
  }
  return null
}

function KpiCard({ kpi, loading }: { kpi: AnalyticsKpi | null; loading: boolean }) {
  if (loading) {
    return <Skeleton variant="rectangular" width="100%" height={120} />
  }
  if (!kpi) return <Skeleton variant="rectangular" width="100%" height={120} />

  return (
    <Card sx={{ height: '100%', minHeight: 140 }}>
      <CardContent>
        <Box sx={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between' }}>
          <Box sx={{ flex: 1 }}>
            <Typography variant="caption" color="text.secondary" sx={{ mb: 0.5 }}>
              {kpi.nombre}
            </Typography>
            <Typography
              variant="h5"
              sx={{ fontWeight: 700, color: kpi.color, mb: 1 }}
            >
              {kpi.valor?.toLocaleString() ?? '—'}
            </Typography>
            {kpi.subtitulo && (
              <Typography variant="caption" color="text.secondary">
                {kpi.subtitulo}
              </Typography>
            )}
          </Box>
          <Box
            sx={{
              width: 48,
              height: 48,
              borderRadius: 2,
              bgcolor: kpi.color + '15',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Box
              sx={{
                fontSize: 24,
                color: kpi.color,
                fontWeight: 700,
              }}
            >
              {kpi.icono}
            </Box>
          </Box>
        </Box>
      </CardContent>
    </Card>
  )
}

function ChartCard({
  title,
  children,
  loading,
  actions,
}: { title: string; children?: React.ReactNode; loading: boolean; actions?: React.ReactNode }) {
  return (
    <Card sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
      <CardHeader
        title={title}
        action={
          <Box sx={{ display: 'flex', gap: 0.5, alignItems: 'center' }}>
            {actions}
          </Box>
        }
      />
      <CardContent sx={{ flex: 1, minHeight: 300 }}>
        {loading ? (
          <Skeleton variant="rectangular" width="100%" height={280} />
        ) : (
          <Box sx={{ width: '100%', height: 280 }}>{children}</Box>
        )}
      </CardContent>
    </Card>
  )
}

function KpiChart({ data, title, colors = COLORS }: { data: AnalyticsKpi[]; title: string; colors?: typeof COLORS }) {
  if (!data.length) return null
  return (
    <ChartCard title={title} loading={false}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} layout="vertical">
          <CartesianGrid strokeDasharray="3 3" vertical={false} />
          <XAxis type="number" tickFormatter={formatNumber} />
          <YAxis
            dataKey="nombre"
            type="category"
            width={100}
            tick={{ fontSize: 11 }}
            interval={0}
          />
          <RechartsTooltip content={<CustomTooltip />} />
          <Legend />
          <Bar
            dataKey="valor"
            name="Valor"
            radius={[0, 4, 4, 0]}
            maxBarSize={40}
          >
            {data.map((_, index) => (
              <Cell key={index} fill={colors[index % colors.length]} />
            ))}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </ChartCard>
  )
}

function SerieFacturacionChart({ data, loading }: { data: Record<string, AnalyticsWidgetDataPoint[]>; loading: boolean }) {
  const facturacion = data.facturacion ?? []
  const cuentasCobrar = data.cuentas_cobrar ?? []
  const cuentasPagar = data.cuentas_pagar ?? []

  if (loading) {
    return <ChartCard title="Facturación, Cartera y Cuentas por Pagar" loading={true} />
  }
  if (!facturacion.length && !cuentasCobrar.length && !cuentasPagar.length) return null

  return (
    <ChartCard title="Facturación, Cartera y Cuentas por Pagar (12 meses)" loading={false}>
      <ResponsiveContainer width="100%" height="100%">
        <ComposedChart data={facturacion}>
          <CartesianGrid strokeDasharray="3 3" />
          <XAxis dataKey="label" tick={{ fontSize: 11 }} />
          <YAxis tickFormatter={formatNumber} />
          <RechartsTooltip content={<CustomTooltip />} />
          <Legend />
          <Bar
            dataKey="valor"
            name="Facturación"
            yAxisId="left"
            fill="#22c55e"
            radius={[4, 4, 0, 0]}
            maxBarSize={30}
          />
          <Line
            type="monotone"
            dataKey="valor"
            name="Por cobrar"
            yAxisId="left"
            stroke="#3b82f6"
            strokeWidth={2}
            dot={{ r: 4 }}
            activeDot={{ r: 6 }}
          >
            <Cell fill="#3b82f6" />
          </Line>
          <Area
            type="monotone"
            dataKey="valor"
            name="Por pagar"
            yAxisId="left"
            stroke="#f59e0b"
            fill="#f59e0b20"
            strokeWidth={2}
          >
            <Cell fill="#f59e0b" />
          </Area>
        </ComposedChart>
      </ResponsiveContainer>
    </ChartCard>
  )
}

function ArApPieChart({ data, loading }: { data: AnalyticsKpi | null; loading: boolean }) {
  if (loading || !data) {
    return <ChartCard title="Distribución AR/AP" loading={true} />
  }
  const aging = data as unknown as { totalesAr?: { d0a30: number; d31a60: number; d61a90: number; d90mas: number; sinVencimiento: number; total: number }; totalesAp?: { d0a30: number; d31a60: number; d61a90: number; d90mas: number; sinVencimiento: number; total: number } }
  if (!aging.totalesAr && !aging.totalesAp) return null

  const ar = aging.totalesAr
  const ap = aging.totalesAp

  const pieData = [
    { name: 'AR 0-30', value: ar?.d0a30 ?? 0, color: '#22c55e', group: 'AR' },
    { name: 'AR 31-60', value: ar?.d31a60 ?? 0, color: '#4ade80', group: 'AR' },
    { name: 'AR 61-90', value: ar?.d61a90 ?? 0, color: '#86efac', group: 'AR' },
    { name: 'AR 90+', value: ar?.d90mas ?? 0, color: '#bbf7d0', group: 'AR' },
    { name: 'AP 0-30', value: ap?.d0a30 ?? 0, color: '#3b82f6', group: 'AP' },
    { name: 'AP 31-60', value: ap?.d31a60 ?? 0, color: '#60a5fa', group: 'AP' },
    { name: 'AP 61-90', value: ap?.d61a90 ?? 0, color: '#93c5fd', group: 'AP' },
    { name: 'AP 90+', value: ap?.d90mas ?? 0, color: '#dbeafe', group: 'AP' },
  ].filter(d => d.value > 0)

  if (!pieData.length) return null

  return (
    <ChartCard title="Distribución AR / AP por vencimiento" loading={false}>
      <ResponsiveContainer width="100%" height="100%">
        <RechartsPieChart>
          <Pie
            data={pieData}
            cx="50%"
            cy="50%"
            innerRadius={60}
            outerRadius={100}
            paddingAngle={2}
            dataKey="value"
            nameKey="name"
            label={({ name, value, percent }) => `${name}: ${formatNumber(value)} (${((percent ?? 0) * 100).toFixed(1)}%)`}
            labelLine={false}
          >
            {pieData.map((_, index) => (
              <Cell key={index} fill={pieData[index].color} />
            ))}
          </Pie>
          <Legend />
        </RechartsPieChart>
      </ResponsiveContainer>
    </ChartCard>
  )
}


function ReportesProgramadosPanel({
  reportes,
  loading,
  onCrear,
  onEliminar,
  onToggle,
}: { reportes: ReporteProgramado[]; loading: boolean; onCrear: (r: ReporteProgramadoRequest) => void; onEliminar: (id: string) => void; onToggle: (id: string, activo: boolean) => void }) {
  const [open, setOpen] = useState(false)
  const [form, setForm] = useState<ReporteProgramadoRequest>({
    nombre: '',
    reporte: 'balance-comprobacion',
    formato: 'xlsx',
    frecuencia: 'MENSUAL',
    diaSemana: 1,
    diaMes: 1,
    hora: '08:00',
    destinatarios: [],
    filtros: {},
  })
  const [destinatarioInput, setDestinatarioInput] = useState('')

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    if (!form.nombre || !form.destinatarios.length) return
    onCrear(form)
    setOpen(false)
    setForm({
      nombre: '',
      reporte: 'balance-comprobacion',
      formato: 'xlsx',
      frecuencia: 'MENSUAL',
      diaSemana: 1,
      diaMes: 1,
      hora: '08:00',
      destinatarios: [],
      filtros: {},
    })
    setDestinatarioInput('')
  }

  const agregarDestinatario = () => {
    const email = destinatarioInput.trim()
    if (email && !form.destinatarios.includes(email)) {
      setForm(prev => ({ ...prev, destinatarios: [...prev.destinatarios, email] }))
      setDestinatarioInput('')
    }
  }

  return (
    <Card>
      <CardHeader
        title="Reportes Programados"
        action={
          <Button startIcon={<AddIcon />} onClick={() => setOpen(true)}>Crear</Button>
        }
      />
      <CardContent>
        {(
          loading ? (
            <Skeleton variant="rectangular" width="100%" height={200} />
          ) : (
            <Box>
              {reportes.length === 0 && <Typography color="text.secondary">No hay reportes programados. Crea uno para recibir reportes automáticos.</Typography>}
              {reportes.map(r => (
                <Box key={r.id} sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', p: 1, borderBottom: '1px solid', borderColor: 'divider' }}>
                  <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, flex: 1 }}>
                    <Chip label={r.frecuencia} size="small" color={r.activo ? 'success' : 'default'} />
                    <Box>
                      <Typography variant="body2" fontWeight={500}>{r.nombre}</Typography>
                      <Typography variant="caption" color="text.secondary">
                        {r.reporte} · {r.formato.toUpperCase()} · {r.hora} · {r.destinatarios.join(', ')}
                      </Typography>
                    </Box>
                  </Box>
                  <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                    <FormControlLabel
                      control={
                        <Checkbox checked={r.activo} onChange={() => onToggle(r.id, !r.activo)} />
                      }
                      label={r.activo ? 'Activo' : 'Inactivo'}
                    />
                    <IconButton size="small" onClick={() => onEliminar(r.id)} color="error">
                      <DeleteIcon fontSize="small" />
                    </IconButton>
                  </Box>
                </Box>
              ))}
            </Box>
          )
        )}
      </CardContent>
      <Dialog open={open} onClose={() => setOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>Nuevo Reporte Programado</DialogTitle>
        <form onSubmit={handleSubmit}>
          <DialogContent>
            <Grid container spacing={2} sx={{ pt: 1 }}>
              <Grid item xs={12} sm={6}>
                <TextField label="Nombre" value={form.nombre} onChange={e => setForm(prev => ({ ...prev, nombre: e.target.value }))} fullWidth required />
              </Grid>
              <Grid item xs={12} sm={6}>
                <FormControl fullWidth>
                  <InputLabel>Reporte</InputLabel>
                  <Select value={form.reporte} label="Reporte" onChange={e => setForm(prev => ({ ...prev, reporte: e.target.value }))}>
                    <MenuItem value="libro-diario">Libro Diario</MenuItem>
                    <MenuItem value="libro-mayor">Libro Mayor</MenuItem>
                    <MenuItem value="auxiliares">Auxiliares</MenuItem>
                    <MenuItem value="balance-comprobacion">Balance de Comprobación</MenuItem>
                    <MenuItem value="balance-general">Balance General</MenuItem>
                    <MenuItem value="estado-resultados">Estado de Resultados</MenuItem>
                    <MenuItem value="flujo-efectivo">Flujo de Efectivo</MenuItem>
                  </Select>
                </FormControl>
              </Grid>
              <Grid item xs={12} sm={6}>
                <FormControl fullWidth>
                  <InputLabel>Formato</InputLabel>
                  <Select value={form.formato} label="Formato" onChange={e => setForm(prev => ({ ...prev, formato: e.target.value }))}>
                    <MenuItem value="xlsx">XLSX</MenuItem>
                    <MenuItem value="pdf">PDF</MenuItem>
                  </Select>
                </FormControl>
              </Grid>
              <Grid item xs={12} sm={6}>
                <FormControl fullWidth>
                  <InputLabel>Frecuencia</InputLabel>
                  <Select value={form.frecuencia} label="Frecuencia" onChange={e => setForm(prev => ({ ...prev, frecuencia: e.target.value }))}>
                    <MenuItem value="DIARIA">Diaria</MenuItem>
                    <MenuItem value="SEMANAL">Semanal</MenuItem>
                    <MenuItem value="MENSUAL">Mensual</MenuItem>
                  </Select>
                </FormControl>
              </Grid>
              <Grid item xs={12} sm={6}>
                <FormControl fullWidth>
                  <InputLabel>Día de la semana</InputLabel>
                  <Select value={form.diaSemana ?? 1} label="Día semana" onChange={e => setForm(prev => ({ ...prev, diaSemana: Number(e.target.value) }))}>
                    {[1, 2, 3, 4, 5, 6, 7].map(d => <MenuItem key={d} value={d}>{['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'][d - 1]}</MenuItem>)}
                  </Select>
                </FormControl>
              </Grid>
              <Grid item xs={12} sm={6}>
                <FormControl fullWidth>
                  <InputLabel>Día del mes</InputLabel>
                  <Select value={form.diaMes ?? 1} label="Día mes" onChange={e => setForm(prev => ({ ...prev, diaMes: Number(e.target.value) }))}>
                    {Array.from({ length: 28 }, (_, i) => <MenuItem key={i + 1} value={i + 1}>{i + 1}</MenuItem>)}
                  </Select>
                </FormControl>
              </Grid>
              <Grid item xs={12} sm={6}>
                <TextField type="time" label="Hora" value={form.hora} onChange={e => setForm(prev => ({ ...prev, hora: e.target.value }))} fullWidth inputProps={{ step: 300 }} />
              </Grid>
              <Grid item xs={12}>
                <Box sx={{ display: 'flex', gap: 1, alignItems: 'center', flexWrap: 'wrap' }}>
                  <TextField
                    label="Agregar destinatario (email)"
                    value={destinatarioInput}
                    onChange={e => setDestinatarioInput(e.target.value)}
                    onKeyDown={e => e.key === 'Enter' && (e.preventDefault(), agregarDestinatario())}
                    sx={{ flex: 1, minWidth: 200 }}
                  />
                  <Button onClick={agregarDestinatario} disabled={!destinatarioInput.trim()}>Agregar</Button>
                </Box>
                <Box sx={{ display: 'flex', gap: 0.5, flexWrap: 'wrap', mt: 1 }}>
                  {form.destinatarios.map((d, i) => (
                    <Chip key={i} label={d} onDelete={() => setForm(prev => ({ ...prev, destinatarios: prev.destinatarios.filter((_, j) => j !== i) }))} size="small" />
                  ))}
                </Box>
              </Grid>
            </Grid>
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setOpen(false)}>Cancelar</Button>
            <Button type="submit" variant="contained">Crear</Button>
          </DialogActions>
        </form>
      </Dialog>
    </Card>
  )
}

export default function AnalyticsDashboardPage() {
  const { empresaId, cargando: cargandoEmpresa } = useEmpresaActiva()
  usePermisos()
  const [kpis, setKpis] = useState<AnalyticsKpi[]>([])
  const [widgets, setWidgets] = useState<AnalyticsWidget[]>([])
  const [dashboardConfig, setDashboardConfig] = useState<DashboardConfig | null>(null)
  const [reportes, setReportes] = useState<ReporteProgramado[]>([])
  const [serieData, setSerieData] = useState<Record<string, AnalyticsWidgetDataPoint[]>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [activeTab, setActiveTab] = useState(0)
  const [selectedWidgets, setSelectedWidgets] = useState<string[]>([])

  const cargarDatos = useCallback(async () => {
    if (!empresaId || cargandoEmpresa) return
    setLoading(true)
    setError(null)
    try {
      const [kpisRes, widgetsRes, configRes, reportesRes, serieRes] = await Promise.allSettled([
        obtenerKpisDashboard(empresaId),
        obtenerWidgetsDisponibles(empresaId),
        obtenerConfiguracionDashboard(empresaId),
        listarReportesProgramados(empresaId),
        obtenerSerieFacturacion(empresaId, 12),
      ])
      if (kpisRes.status === 'fulfilled') setKpis(kpisRes.value)
      if (widgetsRes.status === 'fulfilled') setWidgets(widgetsRes.value)
      if (configRes.status === 'fulfilled') {
        setDashboardConfig(configRes.value)
        setSelectedWidgets(configRes.value.widgetsActivos)
      }
      if (reportesRes.status === 'fulfilled') setReportes(reportesRes.value)
      if (serieRes.status === 'fulfilled') setSerieData(serieRes.value)
    } catch {
      setError('Error cargando datos de analytics')
    } finally {
      setLoading(false)
    }
  }, [empresaId, cargandoEmpresa])

  useEffect(() => {
    cargarDatos()
  }, [cargarDatos])

  const handleGuardarDashboard = async () => {
    if (!empresaId) return
    try {
      await guardarConfiguracionDashboard(empresaId, selectedWidgets)
      setDashboardConfig(prev => prev ? { ...prev, widgetsActivos: selectedWidgets } : null)
    } catch {
      // error handled
    }
  }

  const handleCrearReporte = (r: ReporteProgramadoRequest) => {
    if (!empresaId) return
    crearReporteProgramado(empresaId, r).then(() => cargarDatos())
  }

  const handleEliminarReporte = (id: string) => {
    if (!empresaId) return
    if (!window.confirm('¿Eliminar este reporte programado?')) return
    eliminarReporteProgramado(empresaId, id).then(() => cargarDatos())
  }

  const handleToggleReporte = (id: string, activo: boolean) => {
    if (!empresaId) return
    toggleReporteProgramado(empresaId, id, activo).then(() => cargarDatos())
  }

  const handleExportar = async (reporte: string, formato: string) => {
    if (!empresaId) return
    try {
      const blob = await exportarReporteAnalytics(empresaId, {
        reporte,
        formato,
        fechaDesde: new Date(new Date().getFullYear(), 0, 1).toISOString().split('T')[0],
        fechaHasta: new Date().toISOString().split('T')[0],
      })
      const url = window.URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `${reporte}_${new Date().toISOString().split('T')[0]}.${formato}`
      a.click()
      window.URL.revokeObjectURL(url)
    } catch {
      // error handled
    }
  }

  if (cargandoEmpresa) return <Alert severity="info">Cargando empresa activa...</Alert>
  if (!empresaId) return <Alert severity="info">No hay empresa activa seleccionada.</Alert>

  return (
    <Box component="section" sx={{ display: 'grid', gap: 3 }}>
      <PageHeader
        overline="Analytics / BI"
        title="Dashboard Ejecutivo"
        subtitle="KPIs, gráficos, reportes programados y exportación"
      />
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 2 }}>
        <Box sx={{ display: 'flex', gap: 1 }}>
          <Button variant="outlined" startIcon={<RefreshIcon />} onClick={cargarDatos} disabled={loading}>Actualizar</Button>
        </Box>
        <Box sx={{ display: 'flex', gap: 1 }}>
          <Button startIcon={<DownloadIcon />} onClick={() => handleExportar('balance-comprobacion', 'xlsx')}>Exportar XLSX</Button>
          <Button startIcon={<DownloadIcon />} variant="outlined" onClick={() => handleExportar('balance-comprobacion', 'pdf')}>Exportar PDF</Button>
        </Box>
      </Box>

      {loading && <Alert severity="info">Cargando analytics...</Alert>}
      {error && <Alert severity="error">{error}</Alert>}

      <Tabs value={activeTab} onChange={(_, v) => setActiveTab(v)} sx={{ mb: 3 }}>
        <Tab label="KPIs & Gráficos" icon={<ShowChartIcon />} />
        <Tab label="Distribución AR/AP" icon={<PieChartIcon />} />
        <Tab label="Serie Temporal" icon={<BarChartIcon />} />
        <Tab label="Reportes Programados" icon={<TableChartIcon />} />
        <Tab label="Configuración" icon={<SettingsIcon />} />
      </Tabs>

      {activeTab === 0 && (
        <>
          <Grid container spacing={2} sx={{ mb: 3 }}>
            {kpis.map((kpi, _index) => (
              <Grid item xs={12} sm={6} md={3} key={kpi.id}>
                <KpiCard kpi={kpi} loading={loading} />
              </Grid>
            ))}
          </Grid>
          <Grid container spacing={3}>
            <Grid item xs={12} md={8}>
              <KpiChart data={kpis} title="KPIs Principales" />
            </Grid>
            <Grid item xs={12} md={4}>
              <ArApPieChart data={kpis.find(k => k.id === 'cuentas_cobrar' || k.id === 'cuentas_pagar') ?? null} loading={loading} />
            </Grid>
          </Grid>
        </>
      )}

      {activeTab === 1 && (
        <ArApPieChart data={kpis.find(k => k.id === 'cuentas_cobrar' || k.id === 'cuentas_pagar') ?? null} loading={loading} />
      )}

      {activeTab === 2 && (
        <SerieFacturacionChart data={serieData} loading={loading} />
      )}

      {activeTab === 3 && (
        <ReportesProgramadosPanel
          reportes={reportes}
          loading={loading}
          onCrear={handleCrearReporte}
          onEliminar={handleEliminarReporte}
          onToggle={handleToggleReporte}
        />
      )}

      {activeTab === 4 && (
        <Card>
          <CardHeader title="Configuración del Dashboard" />
          <CardContent>
            <Divider sx={{ mb: 2 }} />
            <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
              Widgets disponibles ({widgets.length}):
            </Typography>
            <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1 }}>
              {widgets.map(w => (
                <Chip
                  key={w.id}
                  label={w.nombre}
                  icon={
                    w.tipo === 'KPI' ? <BarChartIcon fontSize="small" /> :
                    w.tipo === 'CHART' ? <ShowChartIcon fontSize="small" /> :
                    <TableChartIcon fontSize="small" />
                  }
                  color={selectedWidgets.includes(w.id) ? 'primary' : 'default'}
                  variant={selectedWidgets.includes(w.id) ? 'filled' : 'outlined'}
                  onClick={() => setSelectedWidgets(prev =>
                    prev.includes(w.id)
                      ? prev.filter(x => x !== w.id)
                      : [...prev, w.id]
                  )}
                  sx={{ cursor: 'pointer' }}
                />
              ))}
            </Box>
            <Box sx={{ mt: 3 }}>
              <Button variant="contained" onClick={handleGuardarDashboard} disabled={!dashboardConfig}>
                Guardar Configuración
              </Button>
            </Box>
          </CardContent>
        </Card>
      )}
    </Box>
  )
}

