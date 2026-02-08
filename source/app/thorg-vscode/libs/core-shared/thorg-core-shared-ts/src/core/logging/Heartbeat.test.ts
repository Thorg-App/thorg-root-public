import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { Heartbeat } from './Heartbeat';
import { Out } from './Out';
import { Val } from './data/Val';
import { ValType } from './data/ValType';

describe('Heartbeat', () => {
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

  describe('start', () => {
    it('GIVEN heartbeat is started WHEN interval elapses THEN log is called', () => {
      // GIVEN
      const heartbeat = new Heartbeat(mockOut);
      heartbeat.start();

      // WHEN
      vi.advanceTimersByTime(60000);

      // THEN
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1);
      expect(infoNoWaitingSpy).toHaveBeenCalledWith('Heartbeat', expect.any(Val));
    });

    it('GIVEN heartbeat is started WHEN multiple intervals elapse THEN log is called for each', () => {
      // GIVEN
      const heartbeat = new Heartbeat(mockOut);
      heartbeat.start();

      // WHEN
      vi.advanceTimersByTime(180000); // 3 minutes

      // THEN
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(3);
    });

    it('GIVEN heartbeat with custom interval WHEN started THEN uses custom interval', () => {
      // GIVEN
      const customInterval = 5000;
      const heartbeat = new Heartbeat(mockOut, customInterval);
      heartbeat.start();

      // WHEN
      vi.advanceTimersByTime(5000);

      // THEN
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1);

      // AND WHEN another custom interval passes
      vi.advanceTimersByTime(5000);

      // THEN
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(2);
    });

    it('GIVEN heartbeat already started WHEN start called again THEN no duplicate intervals (idempotent)', () => {
      // GIVEN
      const heartbeat = new Heartbeat(mockOut);
      heartbeat.start();
      heartbeat.start(); // Call start again

      // WHEN
      vi.advanceTimersByTime(60000);

      // THEN - Should only have one log, not two
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1);
    });

    it('GIVEN heartbeat is started WHEN logging THEN uses EPOCH_MILLIS ValType', () => {
      // GIVEN
      const heartbeat = new Heartbeat(mockOut);
      heartbeat.start();

      // WHEN
      vi.advanceTimersByTime(60000);

      // THEN
      const capturedVal = infoNoWaitingSpy.mock.calls[0][1] as Val;
      expect(capturedVal.valType).toBe(ValType.EPOCH_MILLIS);
      expect(typeof capturedVal.value).toBe('number');
    });
  });

  describe('dispose', () => {
    it('GIVEN heartbeat is started WHEN disposed THEN no more logs are called', () => {
      // GIVEN
      const heartbeat = new Heartbeat(mockOut);
      heartbeat.start();
      vi.advanceTimersByTime(60000);
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1);

      // WHEN
      heartbeat.dispose();
      vi.advanceTimersByTime(120000);

      // THEN
      expect(infoNoWaitingSpy).toHaveBeenCalledTimes(1); // No additional calls
    });

    it('GIVEN heartbeat not started WHEN disposed THEN no error', () => {
      // GIVEN
      const heartbeat = new Heartbeat(mockOut);

      // WHEN/THEN - Should not throw
      expect(() => heartbeat.dispose()).not.toThrow();
    });

    it('GIVEN heartbeat already disposed WHEN dispose called again THEN no error (idempotent)', () => {
      // GIVEN
      const heartbeat = new Heartbeat(mockOut);
      heartbeat.start();
      heartbeat.dispose();

      // WHEN/THEN - Should not throw
      expect(() => heartbeat.dispose()).not.toThrow();
    });
  });

  describe('interval behavior', () => {
    it('GIVEN heartbeat is started WHEN less than interval time passes THEN no log yet', () => {
      // GIVEN
      const heartbeat = new Heartbeat(mockOut);
      heartbeat.start();

      // WHEN
      vi.advanceTimersByTime(59999); // Just under 1 minute

      // THEN
      expect(infoNoWaitingSpy).not.toHaveBeenCalled();
    });
  });
});
