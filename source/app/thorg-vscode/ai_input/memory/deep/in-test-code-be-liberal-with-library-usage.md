---
desc: "In test code, be liberal with library usage, especially for OS-specific functionality"  
---

In test code, don't worry about library weight—prefer existing solutions over reinventing the wheel.

This is especially important for operating system-specific code such as:
- Process management
- File system operations
- System calls

Use well-tested libraries rather than implementing OS-specific functionality from scratch.