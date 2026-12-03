import Grid from '@mui/material/Grid2'

const MODULOS_CONTABLES = [
  { key: 'asientos', label: 'Asientos' },
  { key: 'periodos', label: 'Periodos' },
  { key: 'cuentasPuc', label: 'Plan de Cuentas' },
]

export default function DashboardPage() {
  return (
    <Grid container spacing={2}>
      {MODULOS_CONTABLES.map((modulo) => (
        <Grid key={modulo.key} component="div" xs={12} md={3}>
          <div style={{
            padding: 2,
            borderRadius: 2,
            background: '#fff',
            boxShadow: '0 1px 2px 0 rgba(0,0,0,0.1)',
            minHeight: '120px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}>
            <span style={{ fontWeight: 600, textAlign: 'center' }}>{modulo.label}</span>
            <span style={{ textAlign: 'center' }}>
              {modulo.key === 'cuentasPuc' ? 'Módulo activo' : modulo.key === 'asientos' ? '10 asientos' : '3 periodos abiertos, 2 cerrados'}
            </span>
          </div>
        </Grid>
      ))}
    </Grid>
  )
}
