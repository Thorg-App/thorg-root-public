import type { IconBaseProps } from '../types'
import './PapersOverlaidOnEachOtherHasNumber.css'

const DEFAULT_SIZE = 24

/**
 * Props for PapersOverlaidOnEachOtherHasNumber icon.
 */
export interface PapersOverlaidOnEachOtherHasNumberProps extends IconBaseProps {
  /** Count to display in badge. REQUIRED. */
  readonly count: number
}

/**
 * Formats a count for display in the badge.
 *
 * @param count - The numeric count value
 * @returns Formatted string: "0" for <=0, "9+" for >9, otherwise the number as-is
 */
function formatBadgeCount(count: number): string {
  if (count <= 0) return '0'
  if (count > 9) return '9+'
  return String(count)
}

/**
 * Icon showing multiple papers overlaid on each other with a count badge.
 *
 * Visual description: Three stacked document rectangles with a circular badge
 * in the bottom-right corner displaying a number.
 *
 * @example
 * ```tsx
 * <PapersOverlaidOnEachOtherHasNumber count={3} />
 * <PapersOverlaidOnEachOtherHasNumber count={15} size={32} />
 * ```
 */
export function PapersOverlaidOnEachOtherHasNumber({
  count,
  size = DEFAULT_SIZE,
  className,
  'aria-label': ariaLabel,
}: PapersOverlaidOnEachOtherHasNumberProps) {
  const baseClass = 'papers-overlaid-icon'
  const combinedClassName = className
    ? `${baseClass} ${className}`
    : baseClass

  const displayCount = formatBadgeCount(count)

  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox="0 0 24 24"
      width={size}
      height={size}
      fill="none"
      stroke="currentColor"
      strokeWidth={1.5}
      strokeLinecap="round"
      strokeLinejoin="round"
      className={combinedClassName}
      aria-label={ariaLabel}
      role={ariaLabel ? 'img' : undefined}
    >
      {/* Back note */}
      <rect x="9" y="2" width="9" height="12" rx="1" opacity="0.3" />
      {/* Middle note */}
      <rect x="7" y="4" width="9" height="12" rx="1" opacity="0.5" />
      {/* Front note */}
      <rect x="5" y="6" width="9" height="12" rx="1" />
      {/* Text lines */}
      <line x1="7" y1="10" x2="12" y2="10" opacity="0.6" />
      <line x1="7" y1="13" x2="11" y2="13" opacity="0.6" />
      {/* Count badge */}
      <circle
        cx="17"
        cy="19"
        r="4"
        className="papers-overlaid-icon__badge"
        stroke="none"
      />
      <text
        x="17"
        y="21.5"
        textAnchor="middle"
        fontSize="6"
        fontWeight="bold"
        className="papers-overlaid-icon__badge-text"
        fontFamily="system-ui"
        stroke="none"
      >
        {displayCount}
      </text>
    </svg>
  )
}
