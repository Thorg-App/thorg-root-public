---
desc: "In tests: Use GIVEN/WHEN/THEN (with AND for branching) when writing tests. Avoid duplicating GIVEN or WHEN statements."
---

#### Structure
- Single GIVEN for each precondition
- Single WHEN for each action
- Use AND blocks to branch variations
- Each AND branch has its own THEN assertions

#### Anti-pattern
```
GIVEN port file exists
  AND valid port
    WHEN called → THEN result A  // ❌ Duplicate WHEN
  AND stale port
    WHEN called → THEN result B  // ❌ Duplicate WHEN
```

#### Correct pattern
```
GIVEN port file exists
  WHEN ensureServerReady() is called
    AND valid port
      THEN result A
    AND stale port
      THEN result B
```

#### Implementation
- **Kotlin**: Use Kotest `DescribeSpec` with nested `describe` blocks
- **TypeScript**: Use `describe` blocks with `beforeAll` for setup