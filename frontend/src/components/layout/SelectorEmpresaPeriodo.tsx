import Box from '@mui/material/Box'
import MenuItem from '@mui/material/MenuItem'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { useEmpresaOperacion } from '../../features/auth/useEmpresaOperacion'

const MESES = ['Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic']

function etiquetaPeriodo(mes: number, anio: number) {
  return `${MESES[mes - 1] ?? mes} ${anio}`
}

export default function SelectorEmpresaPeriodo({ enDrawer = false }: { enDrawer?: boolean }) {
  const {
    empresaId,
    empresas,
    cargando,
    seleccionarEmpresa,
    periodos,
    periodoId,
    cargandoPeriodos,
    seleccionarPeriodo,
  } = useEmpresaOperacion()

  if (!cargando && empresas.length === 0) {
    return (
      <Typography variant="caption" color="text.secondary">
        Sin empresa activa
      </Typography>
    )
  }

  return (
    <Box
      sx={
        enDrawer
          ? { display: 'flex', flexDirection: 'column', gap: 1.5 }
          : { display: { xs: 'none', md: 'flex' }, alignItems: 'center', gap: 1 }
      }
    >
      <TextField
        select
        size="small"
        label="Empresa"
        value={empresaId ?? ''}
        onChange={(event) =>
          seleccionarEmpresa(event.target.value === '' ? null : Number(event.target.value))
        }
        disabled={cargando || empresas.length === 0}
        fullWidth={enDrawer}
        sx={enDrawer ? undefined : { minWidth: 190, maxWidth: 260 }}
        inputProps={{ 'aria-label': 'Empresa activa' }}
      >
        {empresas.map((empresa) => (
          <MenuItem key={empresa.id} value={empresa.id}>
            {empresa.nombre}
            {empresa.nit ? ` · ${empresa.nit}` : ''}
          </MenuItem>
        ))}
      </TextField>

      <TextField
        select
        size="small"
        label="Periodo"
        value={periodoId ?? ''}
        onChange={(event) =>
          seleccionarPeriodo(event.target.value === '' ? null : Number(event.target.value))
        }
        disabled={cargandoPeriodos || periodos.length === 0}
        fullWidth={enDrawer}
        sx={enDrawer ? undefined : { minWidth: 150 }}
        inputProps={{ 'aria-label': 'Periodo contable activo' }}
      >
        {periodos.length === 0 && <MenuItem value="">Sin periodos</MenuItem>}
        {periodos.map((periodo) => (
          <MenuItem key={periodo.id} value={periodo.id}>
            {etiquetaPeriodo(periodo.mes, periodo.anio)}
            {periodo.estado === 'CERRADO' ? ' · cerrado' : ''}
          </MenuItem>
        ))}
      </TextField>
    </Box>
  )
}
