/**
 * Common props for all icons.
 */
export interface IconBaseProps {
  /** Icon size in pixels. Defaults to 24. */
  readonly size?: number
  /** Additional CSS class names. */
  readonly className?: string
  /** Accessible label for screen readers. */
  readonly 'aria-label'?: string
}
