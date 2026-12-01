/** Indicateur de chargement d'une page entière. */
export function PageLoader() {
  return (
    <div role="status" className="flex justify-center py-16">
      <span
        aria-hidden="true"
        className="border-brand-600 h-8 w-8 animate-spin rounded-full border-4 border-t-transparent"
      />
      <span className="sr-only">Chargement…</span>
    </div>
  )
}
