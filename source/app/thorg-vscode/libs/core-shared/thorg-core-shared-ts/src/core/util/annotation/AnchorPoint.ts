/**
 * [Anchor Point](thorg://notes/2qsy1nd578d1e9np9wmptxe)
 *
 * A decorator to mark an anchor point in the code.
 *
 * The external tool searches for the string literal passed to this decorator.
 * @param id The unique anchor point ID (e.g., "anchor_point.R63h7Ffg9VnzihVyiedY2tES")
 */
export function AnchorPoint(id: string): MethodDecorator & ClassDecorator & PropertyDecorator {
  return function (
    target: any, // Class constructor or prototype
    propertyKey?: string | symbol, // Name of the method/property/accessor
    descriptor?: PropertyDescriptor // Property descriptor for methods/accessors
  ): void {
    // This decorator doesn't need to modify the target for your use case.
    // Its main purpose is to embed the 'id' string in the code in a structured way.
  };
}
