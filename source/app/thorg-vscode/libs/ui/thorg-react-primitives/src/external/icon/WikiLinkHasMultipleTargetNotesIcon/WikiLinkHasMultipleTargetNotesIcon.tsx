import type { IconBaseProps } from '../../../internal/icon'
import { PapersOverlaidOnEachOtherHasNumber } from '../../../internal/icon'

const MINIMUM_TARGET_COUNT = 2

/**
 * Scale factor to make papers render at the requested size.
 *
 * Typography-inspired sizing: The icon uses a 24x24 viewBox where papers occupy
 * 16 SVG units (like typographic x-height). The badge extends ~5 units below
 * (like a descender). When size=14 is requested, we want the papers to be 14px,
 * with the badge extending below.
 *
 * Math: effectiveSize = requestedSize * (viewBoxSize / papersHeight) = size * (24/16) = size * 1.5
 */
const SIZE_SCALE_FACTOR = 24 / 16

/**
 * Props for WikiLinkHasMultipleTargetNotesIcon.
 */
export interface WikiLinkHasMultipleTargetNotesIconProps extends Omit<IconBaseProps, 'aria-label'> {
  /** Number of target notes. REQUIRED. Must be >= 2. */
  readonly targetCount: number
}

/**
 * Generates a semantic aria-label for the given target count.
 *
 * @param targetCount - The number of target notes
 * @returns Aria-label string like "2 target notes"
 */
function generateAriaLabel(targetCount: number): string {
  return `${targetCount} target notes`
}

/**
 * Icon indicating that a wiki link has multiple target notes.
 *
 * This is a semantic wrapper around PapersOverlaidOnEachOtherHasNumber,
 * providing Thorg-specific meaning to the visual icon.
 *
 * @example
 * ```tsx
 * <WikiLinkHasMultipleTargetNotesIcon targetCount={3} />
 * <WikiLinkHasMultipleTargetNotesIcon targetCount={10} size={32} />
 * ```
 */
export function WikiLinkHasMultipleTargetNotesIcon({
  targetCount,
  size,
  className,
}: WikiLinkHasMultipleTargetNotesIconProps) {
  if (targetCount < MINIMUM_TARGET_COUNT) {
    console.warn(
      `WikiLinkHasMultipleTargetNotesIcon: targetCount must be >= ${MINIMUM_TARGET_COUNT}, received [${targetCount}]`
    )
  }

  const ariaLabel = generateAriaLabel(targetCount)

  // Scale up so papers render at requested size, with badge extending below
  const effectiveSize = size !== undefined ? size * SIZE_SCALE_FACTOR : undefined

  return (
    <PapersOverlaidOnEachOtherHasNumber
      count={targetCount}
      size={effectiveSize}
      className={className}
      aria-label={ariaLabel}
    />
  )
}
