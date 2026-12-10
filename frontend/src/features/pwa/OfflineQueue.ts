interface QueuedRequest {
  id: string
  url: string
  method: string
  headers: Record<string, string>
  body?: string
  timestamp: number
  retries: number
}

const QUEUE_KEY = 'magnetixdian_offline_queue'
const MAX_RETRIES = 3
const MAX_QUEUE_SIZE = 50

function getQueue(): QueuedRequest[] {
  try {
    const stored = localStorage.getItem(QUEUE_KEY)
    return stored ? JSON.parse(stored) : []
  } catch {
    return []
  }
}

function saveQueue(queue: QueuedRequest[]) {
  localStorage.setItem(QUEUE_KEY, JSON.stringify(queue))
}

export function enqueueRequest(
  url: string,
  method: string,
  headers: Record<string, string>,
  body?: unknown
): string {
  const queue = getQueue()
  if (queue.length >= MAX_QUEUE_SIZE) {
    queue.shift()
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

  queue.push(request)
  saveQueue(queue)

  if ('serviceWorker' in navigator && 'sync' in window.ServiceWorkerRegistration.prototype) {
    navigator.serviceWorker.ready.then((reg) => {
      (reg as unknown as { sync: { register: (tag: string) => Promise<void> } }).sync.register('offline-api-sync').catch(console.error)
    })
  }

  return request.id
}

export async function processOfflineQueue(): Promise<number> {
  const queue = getQueue()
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

  saveQueue(remaining)
  return processed
}

export function getPendingCount(): number {
  return getQueue().length
}

export function clearQueue() {
  localStorage.removeItem(QUEUE_KEY)
}

export function getQueuedRequests(): QueuedRequest[] {
  return getQueue()
}

if ('serviceWorker' in navigator) {
  navigator.serviceWorker.addEventListener('message', (event) => {
    if (event.data === 'SYNC_OFFLINE_QUEUE') {
      processOfflineQueue()
    }
  })
}