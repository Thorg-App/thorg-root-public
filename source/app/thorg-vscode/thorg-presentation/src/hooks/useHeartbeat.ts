import { useEffect } from 'react';
import { Heartbeat, Out } from '@thorg/core-shared';

/**
 * React hook that manages the lifecycle of a Heartbeat instance.
 *
 * The heartbeat starts when the component mounts and is disposed when the component unmounts.
 * Logs a timestamped message at regular intervals (default: 1 minute) using the provided Out instance.
 *
 * @param out - The logging interface to use for heartbeat messages.
 * @param intervalMs - Optional interval in milliseconds. Defaults to 60000 (1 minute).
 *
 * @example
 * ```tsx
 * const MyComponent = ({ outFactory }) => {
 *   const out = useMemo(() => outFactory.getOutForClass('MyComponent'), [outFactory]);
 *   useHeartbeat(out);
 *   return <div>My Component</div>;
 * };
 * ```
 */
export function useHeartbeat(out: Out, intervalMs?: number): void {
  useEffect(() => {
    const heartbeat = intervalMs !== undefined ? new Heartbeat(out, intervalMs) : new Heartbeat(out);
    heartbeat.start();

    return () => {
      heartbeat.dispose();
    };
  }, [out, intervalMs]);
}
