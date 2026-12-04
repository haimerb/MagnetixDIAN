import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Box from '@mui/material/Box'
import Dialog from '@mui/material/Dialog'
import DialogTitle from '@mui/material/DialogTitle'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemText from '@mui/material/ListItemText'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import SearchOutlinedIcon from '@mui/icons-material/SearchOutlined'
import { hasRole, useAuth } from '../../features/auth/useAuth'
import { comandosNavegacion } from './navegacion'

type Props = {
  abierto: boolean
  onCerrar: () => void
}

export default function PaletaComandos({ abierto, onCerrar }: Props) {
  const navigate = useNavigate()
  const { sesion } = useAuth()
  const [busqueda, setBusqueda] = useState('')
  const comandos = useMemo(
    () => comandosNavegacion().filter((comando) => !comando.rol || hasRole(sesion, comando.rol)),
    [sesion],
  )

  useEffect(() => {
    if (abierto) setBusqueda('')
  }, [abierto])

  const filtrados = useMemo(() => {
    const termino = busqueda.trim().toLowerCase()
    if (!termino) return comandos
    return comandos.filter((comando) => comando.label.toLowerCase().includes(termino))
  }, [busqueda, comandos])

  const ejecutar = (to: string) => {
    navigate(to)
    onCerrar()
  }

  return (
    <Dialog
      open={abierto}
      onClose={onCerrar}
      fullWidth
      maxWidth="sm"
      aria-labelledby="paleta-titulo"
    >
      <DialogTitle id="paleta-titulo" sx={{ pb: 1 }}>
        Buscar en MagnetixDIAN
      </DialogTitle>
      <Box sx={{ px: 3, pb: 2 }}>
        <TextField
          autoFocus
          fullWidth
          size="small"
          placeholder="Escribe un módulo, p. ej. facturación"
          value={busqueda}
          onChange={(event) => setBusqueda(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === 'Enter' && filtrados[0]) ejecutar(filtrados[0].to)
          }}
          InputProps={{
            startAdornment: <SearchOutlinedIcon fontSize="small" sx={{ mr: 1, color: 'text.secondary' }} />,
          }}
          inputProps={{ 'aria-label': 'Buscar módulo' }}
        />
      </Box>
      <List aria-label="Resultados de navegación" sx={{ pt: 0, pb: 1 }}>
        {filtrados.map((comando) => (
          <ListItemButton key={comando.to} onClick={() => ejecutar(comando.to)}>
            <ListItemText primary={comando.label} />
          </ListItemButton>
        ))}
        {filtrados.length === 0 && (
          <Box sx={{ px: 3, py: 2 }}>
            <Typography color="text.secondary" variant="body2">
              Sin resultados para “{busqueda}”.
            </Typography>
          </Box>
        )}
      </List>
      <Box
        sx={{
          borderTop: '1px solid',
          borderColor: (t) => t.palette.divider,
          px: 3,
          py: 1.5,
        }}
      >
        <Typography variant="caption" color="text.secondary">
          Enter abre el primer resultado · Esc cierra
        </Typography>
      </Box>
    </Dialog>
  )
}
