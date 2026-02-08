export function hoursAgoISO8601(updatedAgoHoursFilter: number) {
  // Convert hours ago to milliseconds ago to align with Date.now() time units.
  const millisAgo = updatedAgoHoursFilter * 60 * 60 * 1000;

  const fromDate = new Date(Date.now() - millisAgo); // Initialize date with calculated time
  let fromInclusive = fromDate.toISOString();
  return fromInclusive;
}
