import { render, screen } from '@testing-library/react'
import { describe, it, expect } from 'vitest'
import { PapersOverlaidOnEachOtherHasNumber } from './PapersOverlaidOnEachOtherHasNumber'

describe('PapersOverlaidOnEachOtherHasNumber', () => {
  describe('GIVEN a PapersOverlaidOnEachOtherHasNumber icon', () => {
    it('WHEN rendered with required count prop THEN renders an SVG', () => {
      const { container } = render(<PapersOverlaidOnEachOtherHasNumber count={3} />)

      const svg = container.querySelector('svg')
      expect(svg).toBeInTheDocument()
    })

    it('WHEN rendered THEN applies base CSS class', () => {
      const { container } = render(<PapersOverlaidOnEachOtherHasNumber count={3} />)

      const svg = container.querySelector('svg')
      expect(svg).toHaveClass('papers-overlaid-icon')
    })
  })

  describe('GIVEN count edge cases', () => {
    it.each([
      [0, '0'],
      [1, '1'],
      [5, '5'],
      [9, '9'],
      [10, '9+'],
      [99, '9+'],
      [-1, '0'],
      [-10, '0'],
    ])('WHEN count is %s THEN displays "%s"', (count, expectedDisplay) => {
      const { container } = render(<PapersOverlaidOnEachOtherHasNumber count={count} />)

      const textElement = container.querySelector('text')
      expect(textElement).toHaveTextContent(expectedDisplay)
    })
  })

  describe('GIVEN size prop', () => {
    it('WHEN size is not specified THEN defaults to 24', () => {
      const { container } = render(<PapersOverlaidOnEachOtherHasNumber count={3} />)

      const svg = container.querySelector('svg')
      expect(svg).toHaveAttribute('width', '24')
      expect(svg).toHaveAttribute('height', '24')
    })

    it('WHEN size is specified THEN uses custom size', () => {
      const { container } = render(<PapersOverlaidOnEachOtherHasNumber count={3} size={32} />)

      const svg = container.querySelector('svg')
      expect(svg).toHaveAttribute('width', '32')
      expect(svg).toHaveAttribute('height', '32')
    })
  })

  describe('GIVEN className prop', () => {
    it('WHEN custom className is provided THEN appends it to base class', () => {
      const { container } = render(
        <PapersOverlaidOnEachOtherHasNumber count={3} className="custom-class" />
      )

      const svg = container.querySelector('svg')
      expect(svg).toHaveClass('papers-overlaid-icon')
      expect(svg).toHaveClass('custom-class')
    })

    it('WHEN className is not provided THEN only has base class', () => {
      const { container } = render(<PapersOverlaidOnEachOtherHasNumber count={3} />)

      const svg = container.querySelector('svg')
      expect(svg).toHaveClass('papers-overlaid-icon')
      expect(svg).toHaveAttribute('class', 'papers-overlaid-icon')
    })
  })

  describe('GIVEN aria-label prop', () => {
    it('WHEN aria-label is provided THEN SVG has aria-label and role="img"', () => {
      render(<PapersOverlaidOnEachOtherHasNumber count={3} aria-label="3 items" />)

      const svg = screen.getByRole('img', { name: '3 items' })
      expect(svg).toBeInTheDocument()
    })

    it('WHEN aria-label is not provided THEN SVG has no role', () => {
      const { container } = render(<PapersOverlaidOnEachOtherHasNumber count={3} />)

      const svg = container.querySelector('svg')
      expect(svg).not.toHaveAttribute('role')
    })
  })

  describe('GIVEN badge CSS classes', () => {
    it('WHEN rendered THEN badge circle has correct class', () => {
      const { container } = render(<PapersOverlaidOnEachOtherHasNumber count={3} />)

      const badge = container.querySelector('circle')
      expect(badge).toHaveClass('papers-overlaid-icon__badge')
    })

    it('WHEN rendered THEN badge text has correct class', () => {
      const { container } = render(<PapersOverlaidOnEachOtherHasNumber count={3} />)

      const badgeText = container.querySelector('text')
      expect(badgeText).toHaveClass('papers-overlaid-icon__badge-text')
    })
  })
})
