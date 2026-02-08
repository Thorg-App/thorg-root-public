---
desc: "Do NOT log and throw. The only exception is top most layer."
---

🚫 Please STOP writing code that logs and throws.🚫 

<bad_code>
This code is BAD as it LOGS within the logic layer and then THROWS an error. This results in duplicate logging at higher layers.
```ts
      this.out.errorNoWaiting(
        'configured_port_occupied_by_another_process',
        new Val(configuredPort, ValType.COUNT, 'configuredPort'),
        new ValError(error)
      );

      throw new PortConflictError(configuredPort, error as Error);
```
</bad_code>

INSTEAD: just allow the exception to bubble up and be logged at the top-most layer.