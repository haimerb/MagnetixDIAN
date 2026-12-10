import { useEffect, useState } from 'react'
import { getPendingCount, processOfflineQueue } from './OfflineQueue'

export function useOfflineIndicator() {
  const [pendingCount, setPendingCount] = useState(0)
  const [processing, setProcessing] = useState(false)

  useEffect(() => {
    const updateCount = () => setPendingCount(getPendingCount())
    updateCount()

    const handleOnline = () => {
      updateCount()
      if (!processing && getPendingCount() > 0) {
        setProcessing(true)
        processOfflineQueue().then(() => {
          setProcessing(false)
          updateCount()
        })
      }
    }

    window.addEventListener('online', handleOnline)
    return () => window.removeEventListener('online', handleOnline)
  }, [processing])

  const retry = async () => {
    setProcessing(true)
    await processOfflineQueue()
    setProcessing(false)
    setPendingCount(getPendingCount())
  }

  return { pendingCount, processing, retry }
}

export function useOnlineStatus() {
  const [online, setOnline] = useState(typeof navigator !== 'undefined' ? navigator.onLine : true)

  useEffect(() => {
    const handleOnline = () => setOnline(true)
    const handleOffline = () => setOnline(false)
    window.addEventListener('online', handleOnline)
    window.addEventListener('offline', handleOffline)
    return () => {
      window.removeEventListener('online', handleOnline)
      window.removeEventListener('offline', handleOffline)
    }
  }, [])

  return online
}