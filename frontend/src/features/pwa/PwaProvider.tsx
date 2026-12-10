import { useEffect, useState, useCallback, useRef } from 'react'
import type { ReactNode } from 'react'
import { registerSW } from 'virtual:pwa-register'
import { PwaContext, type PwaContextValue } from './PwaContext'

interface BeforeInstallPromptEvent extends Event {
  readonly platforms: string[]
  readonly userChoice: Promise<{ outcome: 'accepted' | 'dismissed'; platform: string }>
  prompt(): Promise<void>
}

export interface PwaState {
  online: boolean
  installable: boolean
  updateAvailable: boolean
  notificationPermission: NotificationPermission
  installing: boolean
}

export interface PwaActions {
  install: () => Promise<void>
  update: () => void
  requestNotificationPermission: () => Promise<NotificationPermission>
  showNotification: (title: string, options?: NotificationOptions) => void
}

export function PwaProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<PwaState>({
    online: typeof navigator !== 'undefined' ? navigator.onLine : true,
    installable: false,
    updateAvailable: false,
    notificationPermission: typeof Notification !== 'undefined' ? Notification.permission : 'default',
    installing: false,
  })

  const deferredPromptRef = useRef<BeforeInstallPromptEvent | null>(null)

  const updateServiceWorker = registerSW({
    onNeedRefresh() {
      setState((prev) => ({ ...prev, updateAvailable: true }))
    },
    onOfflineReady() {
      setState((prev) => ({ ...prev, updateAvailable: false }))
    },
    onRegisteredSW() {
      // SW registered successfully
    },
    onRegisterError(error) {
      console.error('SW registration error:', error)
    },
  })

  const install = useCallback(async () => {
    const deferredPrompt = deferredPromptRef.current
    if (!deferredPrompt) return
    setState((prev) => ({ ...prev, installing: true }))
    try {
      await deferredPrompt.prompt()
      const { outcome } = await deferredPrompt.userChoice
      if (outcome === 'accepted') {
        deferredPromptRef.current = null
        setState((prev) => ({ ...prev, installable: false }))
      }
    } finally {
      setState((prev) => ({ ...prev, installing: false }))
    }
  }, [])

  const update = useCallback(() => {
    updateServiceWorker(true)
    setState((prev) => ({ ...prev, updateAvailable: false }))
  }, [updateServiceWorker])

  const requestNotificationPermission = useCallback(async () => {
    if (!('Notification' in window)) return 'denied'
    const permission = await Notification.requestPermission()
    setState((prev) => ({ ...prev, notificationPermission: permission }))
    return permission
  }, [])

  const showNotification = useCallback((title: string, options?: NotificationOptions) => {
    if (state.notificationPermission !== 'granted') return
    new Notification(title, {
      icon: '/icon.svg',
      badge: '/icon.svg',
      ...options,
    })
  }, [state.notificationPermission])

  useEffect(() => {
    const handleOnline = () => setState((prev) => ({ ...prev, online: true }))
    const handleOffline = () => setState((prev) => ({ ...prev, online: false }))
    const handleBeforeInstallPrompt = (e: Event) => {
      e.preventDefault()
      deferredPromptRef.current = e as BeforeInstallPromptEvent
      setState((prev) => ({ ...prev, installable: true }))
    }
    const handleAppInstalled = () => {
      deferredPromptRef.current = null
      setState((prev) => ({ ...prev, installable: false }))
    }

    window.addEventListener('online', handleOnline)
    window.addEventListener('offline', handleOffline)
    window.addEventListener('beforeinstallprompt', handleBeforeInstallPrompt)
    window.addEventListener('appinstalled', handleAppInstalled)

    return () => {
      window.removeEventListener('online', handleOnline)
      window.removeEventListener('offline', handleOffline)
      window.removeEventListener('beforeinstallprompt', handleBeforeInstallPrompt)
      window.removeEventListener('appinstalled', handleAppInstalled)
    }
  }, [])

  const value: PwaContextValue = { state, actions: { install, update, requestNotificationPermission, showNotification } }

  return <PwaContext.Provider value={value}>{children}</PwaContext.Provider>
}