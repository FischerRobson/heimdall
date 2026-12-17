import { createContext, useContext } from 'react'

export type Features = Record<string, boolean>

export const FeaturesContext = createContext<Features>({})

export function useFeature(key: string): boolean {
  return useContext(FeaturesContext)[key] ?? true
}
