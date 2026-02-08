export function stackTrace(): string {
  let stack = new Error().stack;

  stack = stack || '';

  // Remove "Error: " or "Error:\n" from the beginning
  stack = stack.replace(/^Error:\s*/, '');

  return stack;
}
