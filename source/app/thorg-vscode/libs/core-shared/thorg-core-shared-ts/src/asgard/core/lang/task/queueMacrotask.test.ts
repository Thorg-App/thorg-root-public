import { describe, it, expect } from 'vitest';
import { queueMacrotask } from './queueMacrotask';

describe('queueMacrotask.test', () => {
  it('MicroTasks SHOULD have higher priority than MacroTasks', async () => {
    let counter = 0;
    let capturedInMacroTask: number | null = null;
    let capturedInMicroTask: number | null = null;

    // Even though we scheduled macroTaskComplete first micro task will have priority.
    const macroTaskComplete = new Promise<void>((resolve) => {
      queueMacrotask(() => {
        counter++;
        capturedInMacroTask = counter;
        resolve();
      });
    });

    const microTaskComplete = new Promise<void>((resolve) => {
      queueMicrotask(() => {
        counter++;
        capturedInMicroTask = counter;
        resolve();
      });
    });

    await Promise.all([macroTaskComplete, microTaskComplete]);

    expect(capturedInMicroTask).toBe(1);
    expect(capturedInMacroTask).toBe(2);
  });
});
