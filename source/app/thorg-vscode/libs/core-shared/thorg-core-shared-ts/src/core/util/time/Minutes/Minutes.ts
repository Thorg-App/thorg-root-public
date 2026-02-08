/** Abstraction of Time Duration in minutes. */
export class Minutes {
  private constructor(private readonly minutes: number) {}

  static fromMinutes(minutes: number): Minutes {
    return new Minutes(minutes);
  }

  toMillisRaw(): number {
    return this.minutes * 60 * 1000;
  }
}
