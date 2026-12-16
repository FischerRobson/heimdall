import { createContext, useContext } from 'react'

/** Feature switches reported by /heimdall/api/features, by configuration key. */
export type Features = Record<string, boolean>

export const FeaturesContext = createContext<Features>({})

/**
 * Whether a feature is on. Unknown keys count as on, so a dashboard talking to an older
 * backend without the switch keeps showing the feature; the server refuses it anyway
 * when it's really off.
 */
export function useFeature(key: string): boolean {
  return useContext(FeaturesContext)[key] ?? true
}
