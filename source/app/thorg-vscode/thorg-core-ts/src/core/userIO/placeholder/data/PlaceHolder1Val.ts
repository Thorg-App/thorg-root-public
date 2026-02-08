/** Place-holder that expects 1 value.
 *
 *  Formatting the output as `{prefix}{value}{suffix}` */
export class PlaceHolder1Val {
  constructor(
    readonly prefix: string,
    readonly suffix: string
  ) {}

  /** Affix is prefix or suffix in linguistics. */
  affixesLength(): number {
    return this.prefix.length + this.suffix.length;
  }

  format(valueToAffix: string) {
    return `${this.prefix}${valueToAffix}${this.suffix}`;
  }
}
