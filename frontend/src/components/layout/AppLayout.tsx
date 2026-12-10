import { useEffect, useState } from 'react'
import { Outlet, useNavigate } from 'react-router-dom'
import AppBar from '@mui/material/AppBar'
import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import Divider from '@mui/material/Divider'
import Drawer from '@mui/material/Drawer'
import IconButton from '@mui/material/IconButton'
import Menu from '@mui/material/Menu'
import MenuItem from '@mui/material/MenuItem'
import Toolbar from '@mui/material/Toolbar'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import CloseIcon from '@mui/icons-material/Close'
import DarkModeOutlinedIcon from '@mui/icons-material/DarkModeOutlined'
import LightModeOutlinedIcon from '@mui/icons-material/LightModeOutlined'
import LockResetIcon from '@mui/icons-material/LockReset'
import LogoutIcon from '@mui/icons-material/Logout'
import MenuIcon from '@mui/icons-material/Menu'
import MenuOpenIcon from '@mui/icons-material/MenuOpen'
import SearchOutlinedIcon from '@mui/icons-material/SearchOutlined'
import { alpha } from '@mui/material/styles'
import Logo from '../ui/Logo'
import { useAuth } from '../../features/auth/useAuth'
import { useThemeMode } from '../../theme/useThemeMode'
import MigasPan from './MigasPan'
import NavegacionLateral from './NavegacionLateral'
import PaletaComandos from './PaletaComandos'
import SelectorEmpresaPeriodo from './SelectorEmpresaPeriodo'
import OfflineIndicator from './OfflineIndicator'

const ANCHO_EXPANDIDO = 264
const ANCHO_COLAPSADO = 80

const ROL_LABEL: Record<string, string> = {
  ROLE_ADMIN: 'Administrador',
  ROLE_CONTADOR: 'Contador',
  ROLE_CLIENTE: 'Cliente',
}

export default function AppLayout() {
  const navigate = useNavigate()
  const { sesion, logout } = useAuth()
  const { mode, alternar, branding } = useThemeMode()
  const [drawerMovilAbierto, setDrawerMovilAbierto] = useState(false)
  const [sidebarColapsado, setSidebarColapsado] = useState(false)
  const [paletaAbierta, setPaletaAbierta] = useState(false)
  const [menuAnchor, setMenuAnchor] = useState<HTMLElement | null>(null)

  useEffect(() => {
    const manejarAtajo = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        setPaletaAbierta(true)
      }
    }
    window.addEventListener('keydown', manejarAtajo)
    return () => window.removeEventListener('keydown', manejarAtajo)
  }, [])

  const iniciales = (sesion?.username ?? '?').slice(0, 2).toUpperCase()
  const roles = (sesion?.roles ?? []).map((rol) => ROL_LABEL[rol] ?? rol).join(' · ')
  const anchoSidebar = sidebarColapsado ? ANCHO_COLAPSADO : ANCHO_EXPANDIDO

  const onLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <Box
        component="a"
        href="#main-content"
        sx={{
          position: 'absolute',
          left: 8,
          top: -64,
          zIndex: (t) => t.zIndex.tooltip,
          bgcolor: 'primary.main',
          color: 'primary.contrastText',
          px: 2,
          py: 1,
          borderRadius: 1,
          transition: 'top 150ms ease',
          '&:focus': { top: 8 },
        }}
      >
        Saltar al contenido principal
      </Box>

      <AppBar
        position="sticky"
        elevation={0}
        sx={{
          bgcolor: (t) => alpha(t.palette.background.paper, 0.9),
          backdropFilter: 'blur(8px)',
          color: 'text.primary',
          borderBottom: '1px solid',
          borderColor: (t) => t.palette.divider,
        }}
      >
        <Toolbar sx={{ gap: { xs: 0.5, md: 1.5 }, minHeight: 64, px: { xs: 1.5, md: 2.5 } }}>
          <IconButton
            edge="start"
            onClick={() => setDrawerMovilAbierto(true)}
            aria-label="Abrir menú de navegación"
            sx={{ display: { xs: 'inline-flex', md: 'none' } }}
          >
            <MenuIcon />
          </IconButton>

          <Tooltip title={sidebarColapsado ? 'Expandir menú lateral' : 'Contraer menú lateral'}>
            <IconButton
              edge="start"
              onClick={() => setSidebarColapsado((valor) => !valor)}
              aria-label={sidebarColapsado ? 'Expandir menú lateral' : 'Contraer menú lateral'}
              sx={{ display: { xs: 'none', md: 'inline-flex' } }}
            >
              {sidebarColapsado ? <MenuIcon /> : <MenuOpenIcon />}
            </IconButton>
          </Tooltip>

          <Box
            role="button"
            tabIndex={0}
            aria-label="Ir al panel"
            onClick={() => navigate('/app')}
            onKeyDown={(event) => {
              if (event.key === 'Enter' || event.key === ' ') {
                event.preventDefault()
                navigate('/app')
              }
            }}
            sx={{
              cursor: 'pointer',
              borderRadius: 1,
              outlineOffset: 4,
              display: 'inline-flex',
              '&:focus-visible': { outline: '2px solid', outlineColor: 'primary.main' },
            }}
          >
            <Logo size={32} branding={branding} />
          </Box>

          <Box sx={{ flexGrow: 1 }} />

          <Button
            color="inherit"
            startIcon={<SearchOutlinedIcon />}
            onClick={() => setPaletaAbierta(true)}
            sx={{ display: { xs: 'none', md: 'inline-flex' }, color: 'text.secondary' }}
          >
            Buscar
          </Button>
          <IconButton
            onClick={() => setPaletaAbierta(true)}
            aria-label="Buscar módulo"
            sx={{ display: { xs: 'inline-flex', md: 'none' } }}
          >
            <SearchOutlinedIcon />
          </IconButton>

          <SelectorEmpresaPeriodo />

          <OfflineIndicator />

          <Tooltip title={mode === 'dark' ? 'Tema claro' : 'Tema oscuro'}>
            <IconButton
              onClick={alternar}
              aria-label={mode === 'dark' ? 'Activar tema claro' : 'Activar tema oscuro'}
              size="small"
            >
              {mode === 'dark' ? <LightModeOutlinedIcon /> : <DarkModeOutlinedIcon />}
            </IconButton>
          </Tooltip>

          <IconButton
            onClick={(event) => setMenuAnchor(event.currentTarget)}
            aria-label="Menú de usuario"
            size="small"
          >
            <Avatar
              sx={{
                width: 34,
                height: 34,
                bgcolor: 'primary.main',
                fontSize: 13,
                fontWeight: 700,
              }}
            >
              {iniciales}
            </Avatar>
          </IconButton>
        </Toolbar>
      </AppBar>

      <Menu
        anchorEl={menuAnchor}
        open={Boolean(menuAnchor)}
        onClose={() => setMenuAnchor(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
        transformOrigin={{ vertical: 'top', horizontal: 'right' }}
      >
        <Box sx={{ px: 2, py: 1, minWidth: 200 }}>
          <Typography variant="subtitle2">{sesion?.username}</Typography>
          <Typography variant="caption" color="text.secondary">
            {roles || 'Sin rol'}
          </Typography>
        </Box>
        <Divider />
        <MenuItem
          onClick={() => {
            setMenuAnchor(null)
            navigate('/app/cuenta')
          }}
        >
          <LockResetIcon fontSize="small" sx={{ mr: 1 }} />
          Cambiar contraseña
        </MenuItem>
        <MenuItem onClick={onLogout}>
          <LogoutIcon fontSize="small" sx={{ mr: 1 }} />
          Salir
        </MenuItem>
      </Menu>

      <Box sx={{ display: 'flex', flexGrow: 1, minWidth: 0 }}>
        <Drawer
          variant="permanent"
          open
          sx={{
            display: { xs: 'none', md: 'block' },
            width: anchoSidebar,
            flexShrink: 0,
            transition: 'width 180ms ease',
            '& .MuiDrawer-paper': {
              width: anchoSidebar,
              boxSizing: 'border-box',
              position: 'sticky',
              top: 64,
              height: 'calc(100vh - 64px)',
              borderRight: '1px solid',
              borderColor: 'divider',
              bgcolor: 'background.paper',
              overflowX: 'hidden',
              transition: 'width 180ms ease',
            },
          }}
        >
          <NavegacionLateral
            colapsado={sidebarColapsado}
            onExpandir={() => setSidebarColapsado(false)}
          />
        </Drawer>

        <Box
          component="main"
          id="main-content"
          sx={{ flexGrow: 1, minWidth: 0, py: { xs: 3, md: 4 } }}
        >
          <Container maxWidth="lg">
            <MigasPan />
            <Outlet />
          </Container>
        </Box>
      </Box>

      <Box
        component="footer"
        sx={{ borderTop: '1px solid', borderColor: (t) => t.palette.divider, py: 3 }}
      >
        <Container maxWidth="lg">
          <Box
            sx={{
              display: 'flex',
              justifyContent: 'space-between',
              flexWrap: 'wrap',
              gap: 1,
            }}
          >
            <Typography variant="caption" color="text.secondary">
              MagnetixDIAN · ERP contable y facturación electrónica · Exógena DIAN
            </Typography>
            <Box sx={{ display: 'flex', gap: 2 }}>
              <Typography component="a" href="/terminos" variant="caption" color="text.secondary">
                Términos
              </Typography>
              <Typography component="a" href="/privacidad" variant="caption" color="text.secondary">
                Privacidad
              </Typography>
            </Box>
          </Box>
        </Container>
      </Box>

      <Drawer
        anchor="left"
        open={drawerMovilAbierto}
        onClose={() => setDrawerMovilAbierto(false)}
      >
        <Box sx={{ width: 288, p: 2, display: 'flex', flexDirection: 'column', height: '100%' }}>
          <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
            <Logo size={30} branding={branding} />
            <IconButton onClick={() => setDrawerMovilAbierto(false)} aria-label="Cerrar menú">
              <CloseIcon />
            </IconButton>
          </Box>
          <Box sx={{ mt: 2 }}>
            <SelectorEmpresaPeriodo enDrawer />
          </Box>
          <Divider sx={{ my: 2 }} />
          <Box sx={{ flexGrow: 1, overflowY: 'auto', mx: -1 }}>
            <NavegacionLateral onNavegar={() => setDrawerMovilAbierto(false)} />
          </Box>
          <Divider sx={{ my: 1 }} />
          <Box sx={{ px: 1, pb: 1 }}>
            <Typography variant="subtitle2">{sesion?.username}</Typography>
            <Typography variant="caption" color="text.secondary">
              {roles || 'Sin rol'}
            </Typography>
          </Box>
          <Button
            color="inherit"
            startIcon={<LockResetIcon />}
            onClick={() => {
              setDrawerMovilAbierto(false)
              navigate('/app/cuenta')
            }}
            sx={{ justifyContent: 'flex-start' }}
          >
            Cambiar contraseña
          </Button>
          <Button
            color="inherit"
            startIcon={<LogoutIcon />}
            onClick={onLogout}
            sx={{ justifyContent: 'flex-start' }}
          >
            Salir
          </Button>
        </Box>
      </Drawer>

      <PaletaComandos abierto={paletaAbierta} onCerrar={() => setPaletaAbierta(false)} />
    </Box>
  )
}
