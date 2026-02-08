export class Bytes {
  static toMB(bytes: number) {
    return Math.round(bytes / (1024 * 1024));
  }
}
