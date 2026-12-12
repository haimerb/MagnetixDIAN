import { useEffect, useState, useCallback } from 'react'
import { getPendingCount, processOfflineQueue } from './OfflineQueue'

export function useOfflineIndicator() {
  const [pendingCount, setPendingCount] = useState(0)
  const [processing, setProcessing] = useState(false)

  const updateCount = useCallback(async () => {
    setPendingCount(await getPendingCount())
  }, [])

  useEffect(() => {
    updateCount()

    const handleOnline = async () => {
      updateCount()
      if (!processing && (await getPendingCount()) > 0) {
        setProcessing(true)
        await processOfflineQueue()
        setProcessing(false)
        updateCount()
      }
    }

    window.addEventListener('online', handleOnline)
    return () => window.removeEventListener('online', handleOnline)
  }, [processing, updateCount])

  const retry = useCallback(async () => {
    setProcessing(true)
    await processOfflineQueue()
    setProcessing(false)
    updateCount()
  }, [updateCount])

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