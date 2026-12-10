import { createContext } from 'react'
import type { PwaState, PwaActions } from './PwaProvider'

export type PwaContextValue = { state: PwaState; actions: PwaActions }

export const PwaContext = createContext<PwaContextValue | null>(null)