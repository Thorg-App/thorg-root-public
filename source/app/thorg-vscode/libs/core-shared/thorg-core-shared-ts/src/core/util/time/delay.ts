/**
 * Make sure to await it for delay to actually work.
 *
 * ```ts
 * await delay(millisToDelay)
 * ```*/
export async function delay(millis: number) {
  await new Promise((res) => setTimeout(res, millis));
}
