// Disable RTL's auto-cleanup - we need to control cleanup timing
import '@testing-library/react/dont-cleanup-after-each'

import '@testing-library/jest-dom'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'
import { MILKDOWN_LISTENER_DEBOUNCE_MS } from '../internal/constants/MilkdownListenerConstants'

/**
 * FLAKY TEST FIX: "Context 'editorView' not found" error
 *
 * History: Tests using Milkdown editor components would intermittently fail with:
 *   MilkdownError: Context "editorView" not found, do you forget to inject it?
 *
 * Root Cause: @milkdown/plugin-listener (line 126-142) has a design flaw where each
 * document transaction creates a NEW debounced callback via `debounce(() => {...}, 200)`.
 * These callbacks are never cancelled when the editor is destroyed. The sequence is:
 *   1. Test ends, document changes trigger debounced callbacks
 *   2. RTL cleanup destroys the editor, removing editorViewCtx from context
 *   3. Debounced callbacks fire AFTER cleanup, call ctx.get(editorViewCtx), throw
 *
 * Fix: Wait for debounced callbacks to complete BEFORE destroying the editor.
 * We use MILKDOWN_LISTENER_DEBOUNCE_MS + 50ms buffer to ensure all pending callbacks settle.
 *
 * Optimization: Only apply delay when Milkdown (.milkdown) is in the DOM.
 * Pure unit tests without Milkdown run without delay.
 */
afterEach(async () => {
  if (typeof document === 'undefined') return

  const hasMilkdown = document.querySelector('.milkdown') !== null
  if (hasMilkdown) {
    await new Promise(resolve => setTimeout(resolve, MILKDOWN_LISTENER_DEBOUNCE_MS + 50))
  }
  cleanup()
})
