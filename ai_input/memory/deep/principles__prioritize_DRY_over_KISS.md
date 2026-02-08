---
desc: "If there is contention between DRY (Don't Repeat Yourself) and KISS (Keep It Simple, Stupid), prioritize: DRY."
---

Many times DRY & KISS can co-exist, as by extracting functionality you can both avoid duplication and enhance clarity.

At times there could be contention between the principles of DRY (Don't Repeat Yourself) and KISS (Keep It Simple, Stupid). In such cases, prioritize DRY to ensure maintainability and consistency across the codebase.

For example doing things inline could be simpler. But if the same logic is needed in multiple places, it's better to encapsulate it in a function or module to avoid duplication.

