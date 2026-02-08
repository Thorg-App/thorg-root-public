import { render, screen } from '@testing-library/react'
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { WikiLinkHasMultipleTargetNotesIcon } from './WikiLinkHasMultipleTargetNotesIcon'

describe('WikiLinkHasMultipleTargetNotesIcon', () => {
  describe('GIVEN a WikiLinkHasMultipleTargetNotesIcon', () => {
    it('WHEN rendered with valid targetCount THEN renders the internal icon with correct count', () => {
      const { container } = render(<WikiLinkHasMultipleTargetNotesIcon targetCount={3} />)

      const textElement = container.querySelector('text')
      expect(textElement).toHaveTextContent('3')
    })

    it('WHEN rendered THEN generates semantic aria-label based on targetCount', () => {
      render(<WikiLinkHasMultipleTargetNotesIcon targetCount={5} />)

      const icon = screen.getByRole('img', { name: '5 target notes' })
      expect(icon).toBeInTheDocument()
    })
  })

  describe('GIVEN aria-label generation', () => {
    it.each([
      [2, '2 target notes'],
      [5, '5 target notes'],
      [10, '10 target notes'],
      [99, '99 target notes'],
    ])('WHEN targetCount is %s THEN aria-label is "%s"', (targetCount, expectedLabel) => {
      render(<WikiLinkHasMultipleTargetNotesIcon targetCount={targetCount} />)

      const icon = screen.getByRole('img', { name: expectedLabel })
      expect(icon).toBeInTheDocument()
    })
  })

  describe('GIVEN size prop', () => {
    /**
     * Typography-inspired sizing: The icon uses a scale factor of 1.5 (24/16)
     * so that the papers render at the requested size, with the badge extending below.
     * See CLAUDE.md in external/icon for full documentation.
     */
    const SIZE_SCALE_FACTOR = 1.5

    it('WHEN size is provided THEN applies scale factor for typography-style sizing', () => {
      const requestedSize = 32
      const expectedEffectiveSize = requestedSize * SIZE_SCALE_FACTOR // 48

      const { container } = render(
        <WikiLinkHasMultipleTargetNotesIcon targetCount={3} size={requestedSize} />
      )

      const svg = container.querySelector('svg')
      expect(svg).toHaveAttribute('width', String(expectedEffectiveSize))
      expect(svg).toHaveAttribute('height', String(expectedEffectiveSize))
    })

    it('WHEN size is not provided THEN internal icon uses its default (no scaling applied)', () => {
      const { container } = render(<WikiLinkHasMultipleTargetNotesIcon targetCount={3} />)

      // When size is undefined, no scaling is applied, internal icon uses default of 24
      const svg = container.querySelector('svg')
      expect(svg).toHaveAttribute('width', '24')
      expect(svg).toHaveAttribute('height', '24')
    })

    it('WHEN size=14 THEN papers render at 14px with badge extending below', () => {
      const requestedSize = 14
      const expectedEffectiveSize = requestedSize * SIZE_SCALE_FACTOR // 21

      const { container } = render(
        <WikiLinkHasMultipleTargetNotesIcon targetCount={3} size={requestedSize} />
      )

      const svg = container.querySelector('svg')
      expect(svg).toHaveAttribute('width', String(expectedEffectiveSize))
      expect(svg).toHaveAttribute('height', String(expectedEffectiveSize))
    })
  })

  describe('GIVEN className prop', () => {
    it('WHEN className is provided THEN forwards to internal icon', () => {
      const { container } = render(
        <WikiLinkHasMultipleTargetNotesIcon targetCount={3} className="custom-class" />
      )

      const svg = container.querySelector('svg')
      expect(svg).toHaveClass('custom-class')
    })
  })

  describe('GIVEN targetCount validation', () => {
    let consoleWarnSpy: ReturnType<typeof vi.spyOn>

    beforeEach(() => {
      consoleWarnSpy = vi.spyOn(console, 'warn').mockImplementation(() => {})
    })

    afterEach(() => {
      consoleWarnSpy.mockRestore()
    })

    it('WHEN targetCount is less than 2 THEN logs warning', () => {
      render(<WikiLinkHasMultipleTargetNotesIcon targetCount={1} />)

      expect(consoleWarnSpy).toHaveBeenCalledWith(
        'WikiLinkHasMultipleTargetNotesIcon: targetCount must be >= 2, received [1]'
      )
    })

    it('WHEN targetCount is 0 THEN logs warning', () => {
      render(<WikiLinkHasMultipleTargetNotesIcon targetCount={0} />)

      expect(consoleWarnSpy).toHaveBeenCalledWith(
        'WikiLinkHasMultipleTargetNotesIcon: targetCount must be >= 2, received [0]'
      )
    })

    it('WHEN targetCount is negative THEN logs warning', () => {
      render(<WikiLinkHasMultipleTargetNotesIcon targetCount={-5} />)

      expect(consoleWarnSpy).toHaveBeenCalledWith(
        'WikiLinkHasMultipleTargetNotesIcon: targetCount must be >= 2, received [-5]'
      )
    })

    it('WHEN targetCount is 2 or greater THEN no warning is logged', () => {
      render(<WikiLinkHasMultipleTargetNotesIcon targetCount={2} />)

      expect(consoleWarnSpy).not.toHaveBeenCalled()
    })

    it('WHEN targetCount is less than 2 THEN still renders the icon', () => {
      const { container } = render(<WikiLinkHasMultipleTargetNotesIcon targetCount={1} />)

      const svg = container.querySelector('svg')
      expect(svg).toBeInTheDocument()
    })
  })
})
