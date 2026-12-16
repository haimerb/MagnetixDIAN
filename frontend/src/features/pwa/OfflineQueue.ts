import { getDB } from './indexedDB'

interface QueuedRequest {
  id: string
  url: string
  method: string
  headers: Record<string, string>
  body?: string
  timestamp: number
  retries: number
}

const MAX_RETRIES = 3
const MAX_QUEUE_SIZE = 100

const MEMORY_QUEUE: QueuedRequest[] = []

async function getQueue(): Promise<QueuedRequest[]> {
  try {
    const db = await getDB()
    return db.getAllFromIndex('queuedRequests', 'by-timestamp')
  } catch {
    return [...MEMORY_QUEUE].sort((a, b) => a.timestamp - b.timestamp)
  }
}

async function saveQueue(queue: QueuedRequest[]) {
  try {
    const db = await getDB()
    const tx = db.transaction('queuedRequests', 'readwrite')
    await Promise.all([
      tx.store.clear(),
      ...queue.map((req) => tx.store.put(req)),
      tx.done,
    ])
    MEMORY_QUEUE.length = 0
    MEMORY_QUEUE.push(...queue)
  } catch {
    MEMORY_QUEUE.length = 0
    MEMORY_QUEUE.push(...queue)
  }
}

export async function enqueueRequest(
  url: string,
  method: string,
  headers: Record<string, string>,
  body?: unknown
): Promise<string> {
  const queue = await getQueue()
  if (queue.length >= MAX_QUEUE_SIZE) {
    await saveQueue(queue.slice(1))
  }

  const request: QueuedRequest = {
    id: crypto.randomUUID(),
    url,
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
    timestamp: Date.now(),
    retries: 0,
  }

  const updatedQueue = [...queue, request]
  await saveQueue(updatedQueue)

  if ('serviceWorker' in navigator && 'sync' in window.ServiceWorkerRegistration.prototype) {
    navigator.serviceWorker.ready.then((reg) => {
      (reg as unknown as { sync: { register: (tag: string) => Promise<void> } }).sync.register('offline-api-sync').catch(console.error)
    })
  }

  return request.id
}

export async function processOfflineQueue(): Promise<number> {
  const queue = await getQueue()
  if (queue.length === 0) return 0

  let processed = 0
  const remaining: QueuedRequest[] = []

  for (const request of queue) {
    try {
      const response = await fetch(request.url, {
        method: request.method,
        headers: request.headers,
        body: request.body,
      })

      if (response.ok) {
        processed++
      } else if (response.status >= 500 && request.retries < MAX_RETRIES) {
        remaining.push({ ...request, retries: request.retries + 1 })
      } else {
        processed++
      }
    } catch {
      if (request.retries < MAX_RETRIES) {
        remaining.push({ ...request, retries: request.retries + 1 })
      } else {
        processed++
      }
    }
  }

  await saveQueue(remaining)
  return processed
}

export async function getPendingCount(): Promise<number> {
  const queue = await getQueue()
  return queue.length
}

export async function clearQueue() {
  try {
    const db = await getDB()
    await db.clear('queuedRequests')
  } catch {
    // Ignore if IndexedDB not available
  }
  MEMORY_QUEUE.length = 0
}

export async function getQueuedRequests(): Promise<QueuedRequest[]> {
  return getQueue()
}

export async function cacheOfflineForm(formId: string, formType: string, data: unknown) {
  try {
    const db = await getDB()
    await db.put('offlineForms', {
      formId,
      formType,
      data,
      timestamp: Date.now(),
      synced: 'false',
    })
  } catch {
    // Ignore if IndexedDB not available
  }
}

export async function getOfflineForms(formType?: string) {
  try {
    const db = await getDB()
    if (formType) {
      return db.getAllFromIndex('offlineForms', 'by-type', formType)
    }
    return db.getAll('offlineForms')
  } catch {
    return []
  }
}

export async function markFormSynced(formId: string) {
  try {
    const db = await getDB()
    const form = await db.get('offlineForms', formId)
    if (form) {
      form.synced = 'true'
      await db.put('offlineForms', form)
    }
  } catch {
    // Ignore if IndexedDB not available
  }
}

export async function getUnsyncedForms() {
  try {
    const db = await getDB()
    return db.getAllFromIndex('offlineForms', 'by-synced', 'false')
  } catch {
    return []
  }
}

if ('serviceWorker' in navigator) {
  navigator.serviceWorker.addEventListener('message', (event) => {
    if (event.data === 'SYNC_OFFLINE_QUEUE') {
      processOfflineQueue()
    }
  })
}