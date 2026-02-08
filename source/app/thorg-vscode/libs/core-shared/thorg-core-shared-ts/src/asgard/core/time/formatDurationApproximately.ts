/**
 * Formats a duration in milliseconds as a human-readable string.
 *
 * The function applies standard rounding (< 30 seconds rounds down, >= 30 seconds rounds up)
 * with a 1-minute minimum for any duration >= 1 second.
 *
 * The word "approximately" is included ONLY when rounding has occurred (i.e., when the input
 * duration cannot be exactly represented by the formatted output).
 *
 * For durations < 1 hour: returns "[approximately] X minute(s)"
 * For durations >= 1 hour: returns "[approximately] X hour(s) Y minute(s)"
 *
 * Examples:
 * - 0ms → "approximately 1 minute" (0 != 60000, approximation)
 * - 60,000ms (1 min) → "1 minute" (exact)
 * - 120,000ms (2 min) → "2 minutes" (exact)
 * - 90,000ms (1.5 min) → "approximately 2 minutes" (rounds up)
 * - 3,600,000ms (1 hour) → "1 hour 0 minutes" (exact)
 * - 7m 29s → "approximately 7 minutes" (rounds down)
 * - 7m 31s → "approximately 8 minutes" (rounds up)
 *
 * @param durationMillis - Duration in milliseconds
 * @returns Human-readable formatted duration string
 */
export function formatDurationApproximately(durationMillis: number): string {
  // Convert to seconds
  const totalSeconds = Math.floor(durationMillis / 1000);

  // Apply standard rounding: < 30s down, >= 30s up
  const remainder = durationMillis % 1000;
  const roundedSeconds = remainder >= 500 ? totalSeconds + 1 : totalSeconds;

  // Convert to minutes with standard rounding
  const totalMinutes = Math.round(roundedSeconds / 60);

  // Enforce 1-minute minimum if duration >= 1 second
  const displayMinutes = Math.max(1, totalMinutes);

  // Determine if the formatted duration is exact
  // The exact input duration would be displayMinutes * 60 * 1000 milliseconds
  const exactDurationMillis = displayMinutes * 60 * 1000;
  const isExact = durationMillis === exactDurationMillis;

  // Format based on whether we have hours
  if (displayMinutes < 60) {
    // Less than an hour: show minutes only
    const minuteWord = displayMinutes === 1 ? 'minute' : 'minutes';
    const prefix = isExact ? '' : 'approximately ';
    return `${prefix}${displayMinutes} ${minuteWord}`;
  } else {
    // One hour or more: show hours and minutes
    const hours = Math.floor(displayMinutes / 60);
    const minutes = displayMinutes % 60;
    const hourWord = hours === 1 ? 'hour' : 'hours';
    const minuteWord = minutes === 1 ? 'minute' : 'minutes';
    const prefix = isExact ? '' : 'approximately ';
    return `${prefix}${hours} ${hourWord} ${minutes} ${minuteWord}`;
  }
}
