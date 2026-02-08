---
desc: "Delineate values with brackets ([]) in operational messages. In production, use strongly typed [Val] classes—don't embed values in strings."
---

## Use Brackets for Values in Operational Messages

When crafting operational messages such as build messages or logs, use brackets (`[]`) around values to enhance readability and avoid ambiguity.

## In Production Code: Use Strongly Typed [Val] Data Classes

In production, do NOT embed raw values directly in string messages. Instead, use strongly typed data classes (e.g., a `[Val]` class) to encapsulate values. This approach ensures type safety and allows proper handling of sensitive user data.