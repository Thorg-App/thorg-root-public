---
desc: "'ValType' in Out logging is VERY specific, and must logically fit." 
---

❌ Just because something has same data type does NOT mean it's ok to re-use the type
```ts
// BAD: using some other val type that only has the same data type.
// WITHOUT a value match. 
// BAD: description used for type
new Val(port, ValType.COUNT, 'port')
```

INSTEAD: have specific value types:
```ts
// GOOD: specific ValType
// GOOD: Description being used for description of value. 
new Val(port, ValType.PORT, 'taken_by_someone_else')
```

