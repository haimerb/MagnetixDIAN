import { openDB, DBSchema, IDBPDatabase } from 'idb'

interface QueuedRequest {
  id: string
  url: string
  method: string
  headers: Record<string, string>
  body?: string
  timestamp: number
  retries: number
}

interface CachedDataEntry {
  key: string
  data: unknown
  timestamp: number
  expiresAt: number
}

interface OfflineFormEntry {
  formId: string
  formType: string
  data: unknown
  timestamp: number
  synced: 'true' | 'false'
}

interface OfflineQueueDB extends DBSchema {
  queuedRequests: {
    key: string
    value: QueuedRequest
    indexes: { 'by-timestamp': number }
  }
  cachedData: {
    key: string
    value: CachedDataEntry
  }
  offlineForms: {
    key: string
    value: OfflineFormEntry
    indexes: { 'by-type': string; 'by-synced': 'true' | 'false' }
  }
}

let dbInstance: IDBPDatabase<OfflineQueueDB> | null = null

function isIndexedDBAvailable(): boolean {
  try {
    return typeof window !== 'undefined' && 'indexedDB' in window && window.indexedDB !== null
  } catch {
    return false
  }
}

export async function getDB(): Promise<IDBPDatabase<OfflineQueueDB>> {
  if (dbInstance) return dbInstance

  if (!isIndexedDBAvailable()) {
    throw new Error('IndexedDB not available in this environment')
  }

  dbInstance = await openDB<OfflineQueueDB>('magnetixdian-offline', 1, {
    upgrade(db) {
      const requestStore = db.createObjectStore('queuedRequests', { keyPath: 'id' })
      requestStore.createIndex('by-timestamp', 'timestamp')

      db.createObjectStore('cachedData', { keyPath: 'key' })

      const formStore = db.createObjectStore('offlineForms', { keyPath: 'formId' })
      formStore.createIndex('by-type', 'formType')
      formStore.createIndex('by-synced', 'synced')
    },
  })

  return dbInstance
}

export async function clearAllData() {
  if (!isIndexedDBAvailable()) return
  const db = await getDB()
  await Promise.all([
    db.clear('queuedRequests'),
    db.clear('cachedData'),
    db.clear('offlineForms'),
  ])
}