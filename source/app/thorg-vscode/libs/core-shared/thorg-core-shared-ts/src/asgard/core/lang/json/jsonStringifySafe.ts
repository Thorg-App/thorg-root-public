export function jsonStringifySafe<T>(obj: T) {
  let objectStr: string;

  try {
    objectStr = JSON.stringify(obj);
  } catch (error) {
    objectStr = '[Unable to stringify object]';
  }

  return objectStr;
}
