import type { ReactNode } from 'react'

type Tone = 'success' | 'error' | 'info'

const TONES: Record<Tone, string> = {
  success: 'border-green-200 bg-green-50 text-green-800',
  error: 'border-red-200 bg-red-50 text-red-800',
  info: 'border-blue-200 bg-blue-50 text-blue-800',
}

/** Message en tête de formulaire ; les erreurs sont annoncées immédiatement aux lecteurs d'écran. */
export function Alert({ tone, children }: { tone: Tone; children: ReactNode }) {
  return (
    <div
      role={tone === 'error' ? 'alert' : 'status'}
      className={`rounded-lg border px-3 py-2 text-sm ${TONES[tone]}`}
    >
      {children}
    </div>
  )
}
