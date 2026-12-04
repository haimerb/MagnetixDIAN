import { useEffect, useState } from 'react'
import { Link as RouterLink, useLocation } from 'react-router-dom'
import { hasRole, useAuth } from '../../features/auth/useAuth'
import Box from '@mui/material/Box'
import Collapse from '@mui/material/Collapse'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemIcon from '@mui/material/ListItemIcon'
import ListItemText from '@mui/material/ListItemText'
import Tooltip from '@mui/material/Tooltip'
import ExpandMoreOutlinedIcon from '@mui/icons-material/ExpandMoreOutlined'
import { esRutaActiva, iconoNavegacion, NAVEGACION } from './navegacion'

type Props = {
  colapsado?: boolean
  onNavegar?: () => void
  onExpandir?: () => void
}

export default function NavegacionLateral({ colapsado = false, onNavegar, onExpandir }: Props) {
  const { sesion } = useAuth()
  const location = useLocation()
  const [erpAbierto, setErpAbierto] = useState(() =>
    location.pathname.startsWith('/app/erp'),
  )

  const items = NAVEGACION.filter((elemento) => {
    if (!elemento.rol) return true
    return hasRole(sesion, elemento.rol)
  })

  useEffect(() => {
    setErpAbierto(location.pathname.startsWith('/app/erp'))
  }, [location.pathname])

  return (
    <Box component="nav" aria-label="Navegación lateral" sx={{ px: colapsado ? 1 : 1.5, py: 2 }}>
      <List disablePadding>
        {items.map((elemento) => {
          const activo = esRutaActiva(elemento.to, location.pathname)
          const tieneHijos = Boolean(elemento.children?.length)
          const contenido = (
            <ListItemButton
              key={elemento.to}
              component={tieneHijos ? 'button' : RouterLink}
              {...(tieneHijos ? { type: 'button' } : { to: elemento.to })}
              selected={activo}
              aria-current={!tieneHijos && activo ? 'page' : undefined}
              aria-label={colapsado ? elemento.label : undefined}
              aria-expanded={tieneHijos ? erpAbierto : undefined}
              aria-controls={tieneHijos ? 'erp-submenu-lateral' : undefined}
              onClick={() => {
                if (!tieneHijos) {
                  onNavegar?.()
                  return
                }
                if (colapsado) onExpandir?.()
                setErpAbierto((abierto) => !abierto)
              }}
              sx={{
                borderRadius: 2,
                mb: 0.5,
                minHeight: 44,
                justifyContent: colapsado ? 'center' : 'flex-start',
                px: colapsado ? 1 : 1.5,
              }}
            >
              <ListItemIcon
                sx={{
                  minWidth: colapsado ? 0 : 36,
                  justifyContent: 'center',
                  color: activo ? 'primary.main' : 'text.secondary',
                }}
              >
                {elemento.icon}
              </ListItemIcon>
              {!colapsado && (
                <ListItemText
                  primary={elemento.label}
                  primaryTypographyProps={{ fontSize: 14, fontWeight: activo ? 700 : 500 }}
                />
              )}
              {!colapsado && tieneHijos && (
                <ExpandMoreOutlinedIcon
                  fontSize="small"
                  sx={{
                    transform: erpAbierto ? 'rotate(180deg)' : 'none',
                    transition: 'transform 150ms ease',
                  }}
                />
              )}
            </ListItemButton>
          )

          return (
            <Box key={elemento.to}>
              {colapsado ? (
                <Tooltip title={elemento.label} placement="right">
                  {contenido}
                </Tooltip>
              ) : (
                contenido
              )}
              {tieneHijos && !colapsado && (
                <Collapse in={erpAbierto}>
                  <List
                    id="erp-submenu-lateral"
                    disablePadding
                    aria-label="Submenú ERP"
                    sx={{ pl: 1.5 }}
                  >
                    {elemento.children?.map((hijo) => {
                      const hijoActivo = esRutaActiva(hijo.to, location.pathname)
                      return (
                        <ListItemButton
                          key={hijo.to}
                          component={RouterLink}
                          to={hijo.to}
                          selected={hijoActivo}
                          aria-current={hijoActivo ? 'page' : undefined}
                          onClick={onNavegar}
                          sx={{ borderRadius: 2, mb: 0.5, minHeight: 40 }}
                        >
                          <ListItemIcon
                            sx={{
                              minWidth: 32,
                              color: hijoActivo ? 'primary.main' : 'text.secondary',
                            }}
                          >
                            {iconoNavegacion(hijo.to)}
                          </ListItemIcon>
                          <ListItemText
                            primary={hijo.label}
                            primaryTypographyProps={{ fontSize: 13.5 }}
                          />
                        </ListItemButton>
                      )
                    })}
                  </List>
                </Collapse>
              )}
            </Box>
          )
        })}
      </List>
    </Box>
  )
}
