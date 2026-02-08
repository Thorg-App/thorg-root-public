/**
 * Main use case for this is within test code, build code (supporting code).
 *
 * In production code we should be using [Val] constructs while doing verifications
 * and should NOT be putting values into messages.
 *
 * @see Val */
export function verifySimple(condition: boolean, msg: string): void {
  if (!condition) {
    throw new Error(msg);
  }
}
