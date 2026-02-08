import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, it, expect, vi } from 'vitest'
import { Button } from './Button'

describe('Button', () => {
  describe('GIVEN a Button component', () => {
    it('WHEN rendered with children THEN displays the children', () => {
      render(<Button>Click me</Button>)

      expect(screen.getByRole('button', { name: 'Click me' })).toBeInTheDocument()
    })

    it('WHEN variant is not specified THEN defaults to primary', () => {
      render(<Button>Primary</Button>)

      const button = screen.getByRole('button')
      expect(button).toHaveClass('button--primary')
    })
  })

  describe('GIVEN a Button with variant prop', () => {
    it.each([
      ['primary', 'button--primary'],
      ['secondary', 'button--secondary'],
      ['ghost', 'button--ghost'],
    ] as const)('WHEN variant is "%s" THEN applies class "%s"', (variant, expectedClass) => {
      render(<Button variant={variant}>Button</Button>)

      const button = screen.getByRole('button')
      expect(button).toHaveClass(expectedClass)
    })
  })

  describe('GIVEN a Button with onClick handler', () => {
    it('WHEN clicked THEN calls the onClick handler', async () => {
      const user = userEvent.setup()
      const handleClick = vi.fn()

      render(<Button onClick={handleClick}>Click</Button>)

      await user.click(screen.getByRole('button'))

      expect(handleClick).toHaveBeenCalledTimes(1)
    })
  })

  describe('GIVEN a disabled Button', () => {
    it('WHEN rendered THEN has disabled attribute', () => {
      render(<Button disabled>Disabled</Button>)

      expect(screen.getByRole('button')).toBeDisabled()
    })

    it('WHEN clicked THEN does not call onClick handler', async () => {
      const user = userEvent.setup()
      const handleClick = vi.fn()

      render(<Button disabled onClick={handleClick}>Disabled</Button>)

      await user.click(screen.getByRole('button'))

      expect(handleClick).not.toHaveBeenCalled()
    })
  })

  describe('GIVEN a Button with custom className', () => {
    it('WHEN rendered THEN includes both default and custom classes', () => {
      render(<Button className="custom-class">Custom</Button>)

      const button = screen.getByRole('button')
      expect(button).toHaveClass('button')
      expect(button).toHaveClass('button--primary')
      expect(button).toHaveClass('custom-class')
    })
  })
})
