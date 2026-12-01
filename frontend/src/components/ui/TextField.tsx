import { useId, type ComponentPropsWithRef } from 'react'

type TextFieldProps = ComponentPropsWithRef<'input'> & {
  label: string
  error?: string
  hint?: string
}

/**
 * Champ de formulaire accessible : label relié, aide et erreur annoncées par les lecteurs d'écran.
 * Compatible avec `register()` de React Hook Form (le `ref` est transmis à l'input).
 */
export function TextField({
  label,
  error,
  hint,
  id,
  className = '',
  ...inputProps
}: TextFieldProps) {
  const generatedId = useId()
  const inputId = id ?? generatedId
  const hintId = `${inputId}-hint`
  const errorId = `${inputId}-error`
  const describedBy = [hint ? hintId : null, error ? errorId : null].filter(Boolean).join(' ')

  return (
    <div className={className}>
      <label htmlFor={inputId} className="mb-1 block text-sm font-medium text-slate-700">
        {label}
      </label>
      <input
        id={inputId}
        aria-invalid={error ? true : undefined}
        aria-describedby={describedBy || undefined}
        className={`block w-full rounded-lg border bg-white px-3 py-2 text-sm shadow-sm transition outline-none focus:ring-2 ${
          error
            ? 'border-red-400 focus:border-red-500 focus:ring-red-100'
            : 'focus:border-brand-500 focus:ring-brand-100 border-slate-300'
        }`}
        {...inputProps}
      />
      {hint && !error && (
        <p id={hintId} className="mt-1 text-xs text-slate-500">
          {hint}
        </p>
      )}
      {error && (
        <p id={errorId} className="mt-1 text-xs font-medium text-red-600">
          {error}
        </p>
      )}
    </div>
  )
}
