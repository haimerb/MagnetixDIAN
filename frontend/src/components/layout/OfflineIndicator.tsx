import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Tooltip from '@mui/material/Tooltip'
import WifiOffIcon from '@mui/icons-material/WifiOff'
import WifiIcon from '@mui/icons-material/Wifi'
import SyncIcon from '@mui/icons-material/Sync'
import { useOnlineStatus, useOfflineIndicator } from '../../features/pwa/useOfflineIndicator'

const spinStyle = {
  animation: 'spin 1s linear infinite',
  '@keyframes spin': {
    from: { transform: 'rotate(0deg)' },
    to: { transform: 'rotate(360deg)' },
  },
}

export default function OfflineIndicator() {
  const online = useOnlineStatus()
  const { pendingCount, processing, retry } = useOfflineIndicator()

  if (online && pendingCount === 0) return null

  return (
    <Tooltip
      title={
        online
          ? pendingCount > 0
            ? `${pendingCount} solicitud${pendingCount > 1 ? 'es' : ''} pendiente${pendingCount > 1 ? 's' : ''} de sincronizar`
            : 'En línea'
          : 'Sin conexión a internet'
      }
    >
      <Box
        sx={{
          display: 'inline-flex',
          alignItems: 'center',
          gap: 0.5,
          px: 1,
          py: 0.5,
          borderRadius: 1,
          bgcolor: online ? (pendingCount > 0 ? 'warning.light' : 'success.light') : 'error.light',
          color: online ? (pendingCount > 0 ? 'warning.dark' : 'success.dark') : 'error.dark',
          fontSize: '0.75rem',
          fontWeight: 500,
          transition: 'all 0.2s ease',
        }}
      >
        {online ? (
          pendingCount > 0 ? (
            <>
              <SyncIcon sx={spinStyle} fontSize="inherit" />
              <Button
                size="small"
                variant="text"
                onClick={retry}
                disabled={processing}
                sx={{ minWidth: 0, px: 0.5, textTransform: 'none', fontSize: '0.7rem' }}
              >
                Reintentar
              </Button>
            </>
          ) : (
            <WifiIcon fontSize="small" />
          )
        ) : (
          <>
            <WifiOffIcon fontSize="small" />
            <span>Sin conexión</span>
          </>
        )}
      </Box>
    </Tooltip>
  )
}