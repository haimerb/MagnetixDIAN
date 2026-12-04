import { useMemo } from 'react'
import { Link as RouterLink, useLocation } from 'react-router-dom'
import Breadcrumbs from '@mui/material/Breadcrumbs'
import Link from '@mui/material/Link'
import Typography from '@mui/material/Typography'
import { construirMigas } from './migas'

export default function MigasPan() {
  const location = useLocation()
  const migas = useMemo(() => construirMigas(location.pathname), [location.pathname])

  if (migas.length === 0) return null

  return (
    <Breadcrumbs
      aria-label="Ruta de navegación"
      separator="›"
      sx={{ mb: 2, '& .MuiBreadcrumbs-ol': { flexWrap: 'wrap' } }}
    >
      {migas.map((miga, indice) => {
        const actual = indice === migas.length - 1
        return actual ? (
          <Typography key={miga.to} color="text.primary" variant="body2" aria-current="page">
            {miga.label}
          </Typography>
        ) : (
          <Link
            key={miga.to}
            component={RouterLink}
            to={miga.to}
            underline="hover"
            color="text.secondary"
            variant="body2"
          >
            {miga.label}
          </Link>
        )
      })}
    </Breadcrumbs>
  )
}
