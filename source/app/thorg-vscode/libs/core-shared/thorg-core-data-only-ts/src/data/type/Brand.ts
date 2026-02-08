declare const __brand: unique symbol;

type Brand<B> = { [__brand]: B };

/** [Branded Types in TypeScript](http://www.glassthought.com/notes/sbhkldvzby5juczm3vmsupt)
 *
 * ### When to use Branded<T, B> vs inline brands
 *
 * **Use Branded<T, B> for simple type aliases** (string, number, etc.):
 * ```ts
 * type NoteId = Branded<string, 'NoteId'>
 * type UserId = Branded<string, 'UserId'>
 * ```
 *
 * **Use inline brands for interfaces** that need to be extended or have properties:
 * ```ts
 * export interface HomeThorgDirectory extends IDirectory {
 *   readonly __brand: 'HomeThorgDirectory';
 *   // ... other properties
 * }
 * ```
 *
 * ### Example usage of Branded<T, B>
 * ```ts
 * type UserId   = Branded<string, "UserId">
 * type OrderId  = Branded<string, "OrderId">
 *
 * function fetchUser(id: UserId) {}
 *
 * // ❌ Error: Argument of type 'string' is not assignable to parameter of type 'UserId'
 * fetchUser("alice")
 *
 * // ✅ Good: you explicitly brand it
 * fetchUser("alice" as UserId)
 *
 * // ❌ Error: 'OrderId' ≠ 'UserId'
 * const oid: OrderId = "123" as OrderId
 * fetchUser(oid)
 * ```
 * */
export type Branded<T, B> = T & Brand<B>;
