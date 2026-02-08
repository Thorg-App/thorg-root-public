export function runWithDelayOrRightAway(functionToRun: () => void, delay: number) {
  if (delay > 0) {
    setTimeout(functionToRun, delay);
  } else {
    functionToRun();
  }
}
