import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import Chip from '@mui/material/Chip'
import Grid from '@mui/material/Grid2'
import LinearProgress from '@mui/material/LinearProgress'
import Typography from '@mui/material/Typography'
import CheckCircleOutlineIcon from '@mui/icons-material/CheckCircleOutline'
import RadioButtonUncheckedIcon from '@mui/icons-material/RadioButtonUnchecked'
import { Link as RouterLink } from 'react-router-dom'
import LoadingState from '../../components/ui/LoadingState'
import SectionCard from '../../components/ui/SectionCard'

export type ResumenOnboarding = {
  cuentasPuc: number
  periodosAbiertos: number
  periodosCerrados: number
  asientos: number
  tarifas: number
}

type OnboardingContableProps = {
  resumen: ResumenOnboarding
  cargando: boolean
}

type PasoOnboarding = {
  key: string
  tab: string
  titulo: string
  descripcion: string
  detalle: string
  accion: string
  completado: boolean
}

function construirPasos(resumen: ResumenOnboarding): PasoOnboarding[] {
  return [
    {
      key: 'puc',
      tab: 'puc',
      titulo: 'Plan de cuentas',
      descripcion: 'Revise las cuentas del PUC disponibles para registrar movimientos.',
      detalle: `${resumen.cuentasPuc} cuentas cargadas`,
      accion: 'Revisar PUC',
      completado: resumen.cuentasPuc > 0,
    },
    {
      key: 'periodo',
      tab: 'periodos',
      titulo: 'Periodo contable',
      descripcion: 'Debe existir al menos un periodo abierto para causar asientos.',
      detalle: `${resumen.periodosAbiertos} abiertos · ${resumen.periodosCerrados} cerrados`,
      accion: 'Abrir periodo',
      completado: resumen.periodosAbiertos > 0,
    },
    {
      key: 'asiento',
      tab: 'asientos',
      titulo: 'Primer asiento',
      descripcion: 'Registre o cause el primer movimiento contable de la empresa.',
      detalle: `${resumen.asientos} asientos registrados`,
      accion: 'Registrar asiento',
      completado: resumen.asientos > 0,
    },
    {
      key: 'impuestos',
      tab: 'impuestos',
      titulo: 'Impuestos',
      descripcion: 'Verifique las tarifas y causaciones tributarias configuradas.',
      detalle: `${resumen.tarifas} tarifas disponibles`,
      accion: 'Configurar impuestos',
      completado: resumen.tarifas > 0,
    },
  ]
}

export default function OnboardingContable({ resumen, cargando }: OnboardingContableProps) {
  const pasos = construirPasos(resumen)
  const completados = pasos.filter((paso) => paso.completado).length
  const porcentaje = Math.round((completados / pasos.length) * 100)

  return (
    <SectionCard
      title="Primeros pasos"
      subtitle="Complete la configuración contable básica de la empresa."
      actions={
        !cargando && (
          <Chip
            label={`${completados} de ${pasos.length} completados`}
            color={completados === pasos.length ? 'success' : 'default'}
            size="small"
          />
        )
      }
    >
      {cargando ? (
        <LoadingState label="Cargando primeros pasos…" compacto />
      ) : (
        <Box sx={{ display: 'grid', gap: 2 }}>
          <LinearProgress
            variant="determinate"
            value={porcentaje}
            aria-label={`Progreso de configuración: ${porcentaje}%`}
          />
          {completados === pasos.length && (
            <Alert severity="success">
              Onboarding completo. La empresa está lista para operar su contabilidad.
            </Alert>
          )}
          <Grid container spacing={2}>
            {pasos.map((paso) => (
              <Grid key={paso.key} size={{ xs: 12, sm: 6 }}>
                <Card
                  variant="outlined"
                  sx={{
                    height: '100%',
                    borderColor: paso.completado ? 'success.main' : 'divider',
                  }}
                >
                  <CardContent sx={{ display: 'grid', gap: 1 }}>
                    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                      {paso.completado ? (
                        <CheckCircleOutlineIcon color="success" fontSize="small" />
                      ) : (
                        <RadioButtonUncheckedIcon color="disabled" fontSize="small" />
                      )}
                      <Typography variant="subtitle1" component="h3" sx={{ flex: 1 }}>
                        {paso.titulo}
                      </Typography>
                      <Chip
                        label={paso.completado ? 'Completado' : 'Pendiente'}
                        color={paso.completado ? 'success' : 'default'}
                        size="small"
                      />
                    </Box>
                    <Typography variant="body2" color="text.secondary">
                      {paso.descripcion}
                    </Typography>
                    <Typography variant="caption" color="text.secondary">
                      {paso.detalle}
                    </Typography>
                    <Box sx={{ mt: 1 }}>
                      <Button
                        component={RouterLink}
                        to={`/app/contabilidad?tab=${paso.tab}`}
                        size="small"
                        variant={paso.completado ? 'text' : 'outlined'}
                      >
                        {paso.completado ? 'Revisar' : paso.accion}
                      </Button>
                    </Box>
                  </CardContent>
                </Card>
              </Grid>
            ))}
          </Grid>
        </Box>
      )}
    </SectionCard>
  )
}
