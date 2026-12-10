import { useContext } from 'react'
import { PwaContext } from './PwaContext'
import type { PwaContextValue } from './PwaContext'

export function usePwa(): PwaContextValue {
  const context = useContext(PwaContext)
  if (!context) {
    throw new Error('usePwa must be used within PwaProvider')
  }
  return context
}