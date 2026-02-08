import { describe, it, expect } from 'vitest';
import { com } from '@thorg/kotlin-core-shared';
import { SseEventTypeValues } from './ThorgSSEClient';

/**
 * Verifies TypeScript SseEventTypeValues match Kotlin SseEventTypes.
 *
 * WHY THIS TEST EXISTS:
 * SseEventTypeValues duplicates Kotlin's SseEventTypes because Kotlin/JS exports
 * constants as `string` type, not TypeScript literal types. We need literals for
 * type-safe discriminated unions and exhaustive switch checking.
 *
 * This test ensures the duplicated values stay in sync with the Kotlin source of truth.
 */
describe('SseEventTypeValues', () => {
  // Kotlin source of truth
  const KotlinSseEventTypes = com.thorg.core.shared.sse.SseEventTypes;

  describe('GIVEN TypeScript SseEventTypeValues WHEN compared to Kotlin SseEventTypes', () => {
    it('THEN NOTE_IN_FOCUS matches', () => {
      expect(SseEventTypeValues.NOTE_IN_FOCUS).toBe(KotlinSseEventTypes.NOTE_IN_FOCUS);
    });

    it('THEN ERROR matches', () => {
      expect(SseEventTypeValues.ERROR).toBe(KotlinSseEventTypes.ERROR);
    });

    it('THEN CONNECTED matches', () => {
      expect(SseEventTypeValues.CONNECTED).toBe(KotlinSseEventTypes.CONNECTED);
    });

    it('THEN SSE_INTEG_TEST_EVENT matches', () => {
      expect(SseEventTypeValues.SSE_INTEG_TEST_EVENT).toBe(KotlinSseEventTypes.SSE_INTEG_TEST_EVENT);
    });

    it('THEN MARKDOWN_CONTENT_CHANGED matches', () => {
      expect(SseEventTypeValues.MARKDOWN_CONTENT_CHANGED).toBe(KotlinSseEventTypes.MARKDOWN_CONTENT_CHANGED);
    });
  });
});
