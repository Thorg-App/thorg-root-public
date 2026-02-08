function _manuallyFormatDateInLocalISO(date: Date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  const hour = String(date.getHours()).padStart(2, '0');
  const minute = String(date.getMinutes()).padStart(2, '0');
  const second = String(date.getSeconds()).padStart(2, '0');
  const ms = String(date.getMilliseconds()).padStart(3, '0');

  const offset = -date.getTimezoneOffset();
  const sign = offset >= 0 ? '+' : '-';
  const absOffset = Math.abs(offset);
  const hours = String(Math.floor(absOffset / 60)).padStart(2, '0');
  const minutes = String(absOffset % 60).padStart(2, '0');

  return `${year}-${month}-${day}T${hour}:${minute}:${second}.${ms}${sign}${hours}:${minutes}`;
}

/**
 * [dateToISOButLocal](thorg://notes/hsvs720nqmml68pzloby2vs)
 *
 * Converts the date to ISO8601 but with local timezone offset.
 *
 * We do this manually as widely used libraries to do this like date-fns are HEAVY.
 * (date-fns is 20+MB when unpacked). We use date-fns to validate our implementation
 * while avoiding bringing date-fns into final bundle.
 *
 * ⚠️Check whether this function is ok performance wise for you as it use pad start
 *   at this time which can be a bit of a time suck.
 *   See [dateToISOButLocal](thorg://notes/hsvs720nqmml68pzloby2vs) for more info. ⚠️
 *
 * @AnchorPoint("anchor_point.jNroLIPgOPl0o0w4J6ijyDQZ.E")
 * */
export function dateToISOButLocal(date: Date): string {
  try {
    // Check if date is valid before attempting to format
    if (isNaN(date.getTime())) {
      return 'Invalid Date';
    }
    return _manuallyFormatDateInLocalISO(date);
  } catch (e: unknown) {
    // If there is an error we will fall back to default UTC formatting.
    // Default UTC formatting:
    //  - would be detectable by humans.
    //  - would be correctly parseable by machines.
    try {
      return date.toISOString();
    } catch {
      return 'Invalid Date';
    }
  }
}
