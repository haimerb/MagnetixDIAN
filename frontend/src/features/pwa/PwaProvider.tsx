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
  pushSupported: boolean
  pushSubscribed: boolean
}

export interface PwaActions {
  install: () => Promise<void>
  update: () => void
  requestNotificationPermission: () => Promise<NotificationPermission>
  showNotification: (title: string, options?: NotificationOptions) => void
  subscribePush: () => Promise<void>
  unsubscribePush: () => Promise<void>
}

const VAPID_PUBLIC_KEY = import.meta.env.VITE_VAPID_PUBLIC_KEY

function urlBase64ToUint8Array(base64String: string): Uint8Array {
  const padding = '='.repeat((4 - (base64String.length % 4)) % 4)
  const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/')
  const rawData = window.atob(base64)
  const outputArray = new Uint8Array(rawData.length)
  for (let i = 0; i < rawData.length; ++i) {
    outputArray[i] = rawData.charCodeAt(i)
  }
  return outputArray
}

export function PwaProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<PwaState>({
    online: typeof navigator !== 'undefined' ? navigator.onLine : true,
    installable: false,
    updateAvailable: false,
    notificationPermission: typeof Notification !== 'undefined' ? Notification.permission : 'default',
    installing: false,
    pushSupported: typeof navigator !== 'undefined' && 'serviceWorker' in navigator && 'PushManager' in window,
    pushSubscribed: false,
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
      checkPushSubscription()
    },
    onRegisterError(error) {
      console.error('SW registration error:', error)
    },
  })

  async function checkPushSubscription() {
    if (!state.pushSupported) return
    try {
      const registration = await navigator.serviceWorker.ready
      const subscription = await registration.pushManager.getSubscription()
      setState((prev) => ({ ...prev, pushSubscribed: !!subscription }))
    } catch {
      // ignore
    }
  }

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

  const subscribePush = useCallback(async () => {
    if (!state.pushSupported || !VAPID_PUBLIC_KEY) return
    try {
      const registration = await navigator.serviceWorker.ready
      const subscription = await registration.pushManager.subscribe({
        userVisibleOnly: true,
        applicationServerKey: urlBase64ToUint8Array(VAPID_PUBLIC_KEY),
      })
      await fetch('/api/push/subscribe', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(subscription.toJSON()),
      })
      setState((prev) => ({ ...prev, pushSubscribed: true }))
    } catch (error) {
      console.error('Push subscription failed:', error)
    }
  }, [state.pushSupported])

  const unsubscribePush = useCallback(async () => {
    if (!state.pushSupported) return
    try {
      const registration = await navigator.serviceWorker.ready
      const subscription = await registration.pushManager.getSubscription()
      if (subscription) {
        await subscription.unsubscribe()
        await fetch('/api/push/unsubscribe', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ endpoint: subscription.endpoint }),
        })
        setState((prev) => ({ ...prev, pushSubscribed: false }))
      }
    } catch (error) {
      console.error('Push unsubscription failed:', error)
    }
  }, [state.pushSupported])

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

  const value: PwaContextValue = { state, actions: { install, update, requestNotificationPermission, showNotification, subscribePush, unsubscribePush } }

  return <PwaContext.Provider value={value}>{children}</PwaContext.Provider>
}