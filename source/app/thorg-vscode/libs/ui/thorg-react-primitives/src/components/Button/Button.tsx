import type { ButtonHTMLAttributes, ReactNode } from 'react'
import './Button.css'

/**
 * Button visual variant.
 *
 * - `primary`: Main action button with prominent styling
 * - `secondary`: Alternative action with subdued styling
 * - `ghost`: Minimal styling, appears as text until hovered
 */
export type ButtonVariant = 'primary' | 'secondary' | 'ghost'

/**
 * Props for the Button component.
 */
export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  /** Button visual variant. Defaults to 'primary'. */
  readonly variant?: ButtonVariant
  /** Button content (text, icons, etc.) */
  readonly children: ReactNode
}

/**
 * A versatile button component with multiple visual variants.
 *
 * @example
 * ```tsx
 * <Button variant="primary" onClick={handleClick}>
 *   Save Changes
 * </Button>
 * ```
 */
export function Button({
  variant = 'primary',
  children,
  className,
  ...props
}: ButtonProps) {
  const variantClass = `button--${variant}`
  const combinedClassName = className
    ? `button ${variantClass} ${className}`
    : `button ${variantClass}`

  return (
    <button className={combinedClassName} {...props}>
      {children}
    </button>
  )
}
