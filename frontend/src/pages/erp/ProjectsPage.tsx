import Box from '@mui/material/Box'
import EmptyState from '../../components/ui/EmptyState'
import PageHeader from '../../components/ui/PageHeader'

export default function ProjectsPage() {
  return (
    <Box sx={{ display: 'grid', gap: 2 }}>
      <PageHeader title="Proyectos" subtitle="Gestión de proyectos." overline="ERP" />
      <EmptyState title="Sin proyectos registrados" description="No hay proyectos para la empresa activa." />
    </Box>
  )
}
