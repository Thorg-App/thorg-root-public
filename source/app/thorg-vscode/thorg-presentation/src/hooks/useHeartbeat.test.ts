import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { renderHook } from '@testing-library/react';
import { useHeartbeat } from './useHeartbeat';
import { Out } from '@thorg/core-shared';

describe('useHeartbeat', () => {
  let mockOut: Out;
  let infoNoWaitingSpy: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    vi.useFakeTimers();

    infoNoWaitingSpy = vi.fn();
    mockOut = {
      debugNoWaiting: vi.fn(),
      infoNoWaiting: infoNoWaitingSpy,
      infoHighlightNoWaiting: vi.fn(),
      dataErrorNoWaiting: vi.fn(),
      warnNoWaiting: vi.fn(),
      errorNoWaiting: vi.fn(),
    };
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  describe('lifecycle', () => {
    it('GIVEN hook renders WHEN mounted THEN heartbeat starts and logs after interval', () => {
      // GIVEN/WHEN
      renderHook(() => useHeartbeat(mockOut));

      // THEN - Initially no logs
      expect(infoNoWaitingSpy).not.toHaveBeenCalled();

      // AND WHEN interval elapses
      vi.advanceTimersByTime(60000);

      // THEN
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1);
      expect(infoNoWaitingSpy).toHaveBeenCalledWith('Heartbeat', expect.anything());
    });

    it('GIVEN hook renders WHEN unmounted THEN heartbeat stops logging', () => {
      // GIVEN
      const { unmount } = renderHook(() => useHeartbeat(mockOut));
      vi.advanceTimersByTime(60000);
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1);

      // WHEN
      unmount();
      vi.advanceTimersByTime(120000);

      // THEN - No additional logs after unmount
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1);
    });
  });

  describe('configuration', () => {
    it('GIVEN custom interval WHEN hook renders THEN uses custom interval', () => {
      // GIVEN
      const customInterval = 5000;

      // WHEN
      renderHook(() => useHeartbeat(mockOut, customInterval));

      // THEN - No log before custom interval
      vi.advanceTimersByTime(4999);
      expect(infoNoWaitingSpy).not.toHaveBeenCalled();

      // AND WHEN custom interval elapses
      vi.advanceTimersByTime(1);

      // THEN
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1);
    });
  });

  describe('stability', () => {
    it('GIVEN same out reference WHEN component re-renders THEN heartbeat not recreated', () => {
      // GIVEN
      const { rerender } = renderHook(({ out }) => useHeartbeat(out), {
        initialProps: { out: mockOut },
      });

      // WHEN - Advance time partially
      vi.advanceTimersByTime(30000);
      expect(infoNoWaitingSpy).not.toHaveBeenCalled();

      // AND WHEN re-render with same out
      rerender({ out: mockOut });

      // AND advance remaining time
      vi.advanceTimersByTime(30000);

      // THEN - Should have logged once (interval preserved)
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1);
    });
  });
});
