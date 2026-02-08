import { ValType } from './ValType';
import { ValSerialized } from './ValSerialized';

/**
 * Like [kotlin-mp/.../Val.kt](https://gitlab.com/vintrin/thorg-root/blob/master/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/data/Val.kt)
 * */
export class Val {
  value: any;
  valType: ValType;
  description?: string;
  name?: string;

  constructor(value: any, valType: ValType, description?: string, name?: string) {
    this.value = value;
    this.valType = valType;
    this.description = description;
    this.name = name;
  }

  toString(): string {
    return JSON.stringify(this.toJson());
  }

  toUserString(): string {
    let string = `${this.value}`;
    if (this.description) {
      string += `: ${this.description}`;
    }
    if (this.name) {
      string += ` (${this.name})`;
    }
    if (this.valType) {
      string += ` (${this.valType.name})`;
    }
    return string;
  }

  /**
   * Returns the Val as a serializable object (not a JSON string).
   *
   * Note: This returns an object to allow Winston's JSON formatter to handle
   * the final serialization, avoiding double stringification. Use toString()
   * if you need a JSON string representation.
   */
  toJson(): ValSerialized {
    return {
      value: this.value,
      // Only add isUndefined if [value] is undefined, so that its clear in the logs why
      // the value is missing when the value is undefined. Without polluting the
      // logs with isUndefined: false.
      ...(this.value === undefined ? { isUndefined: true } : {}),
      type: this.valType.name,
      user_specificity: this.valType.userSpecificity,
      description: this.description,
      name: this.name,
    };
  }
}

export function value(value: any, valType: ValType, description?: string, name?: string): Val {
  return new Val(value, valType, description, name);
}
